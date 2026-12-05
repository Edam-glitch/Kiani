package com.example

import com.example.data.ai.AiModelFallbackPolicy
import com.example.data.ai.AiResponseValidator
import com.example.data.ai.GeminiModelRegistry
import com.example.data.model.ActivityKind
import com.example.data.model.DiagnosticOption
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.EduCoinRewards
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.LessonActivity
import com.example.data.model.ShopCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.resilience.EduCoinLedgerGuard
import com.example.data.resilience.PendingCoinReward
import com.example.data.resilience.RequestDeduplicator
import com.example.data.security.PrivacySanitizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResilienceAndValidationTest {

    @Test
    fun `privacy sanitizer redacts emails phones and ids before AI prompts`() {
        val raw = "Mi correo es estudiante@colegio.edu.co, mi cel es +57 310 555 1234 y mi TI 1029384756."
        val clean = PrivacySanitizer.redactPersonalData(raw)
        assertFalse(clean.contains("estudiante@colegio.edu.co"))
        assertFalse(clean.contains("310 555 1234"))
        assertFalse(clean.contains("1029384756"))
        assertTrue(clean.contains("[correo protegido]"))
    }

    @Test
    fun `ai validator rejects an unkeyed activity and preserves a valid answer`() {
        val rawLesson = GeneratedLesson(
            topicId = "t1",
            topicTitle = "Derecho Constitucional",
            lessonIndex = 0,
            lessonTitle = "Tutela",
            evaluationType = EvaluationType.QUIZ_LECCION,
            approachUsed = "experiencial",
            estimatedMinutes = 99,
            microIntroTitle = "Artículo 86",
            microIntroBody = "Protege derechos fundamentales.",
            colombianExample = "Acceso oportuno a salud.",
            petEncouragement = "¡Tú puedes!",
            activities = listOf(
                LessonActivity(
                    id = "a1",
                    kind = ActivityKind.MULTIPLE_CHOICE,
                    prompt = "¿Qué protege la tutela?",
                    contextCard = "Caso constitucional",
                    options = listOf("Derechos fundamentales", "Contratos comerciales"),
                    correctAnswer = "Texto no coincidente",
                    hint = "",
                    explanation = "",
                    alternativeExample = ""
                )
            )
        )

        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            AiResponseValidator.validateLesson(rawLesson)
        }
        val keyed = rawLesson.activities.single().copy(correctAnswer = "Derechos fundamentales")
        val validated = AiResponseValidator.validateLesson(rawLesson.copy(activities = listOf(keyed)))
        assertEquals(7, validated.estimatedMinutes)
        assertEquals("Derechos fundamentales", validated.activities.first().correctAnswer)
        assertTrue(validated.activities.first().hint.isNotBlank())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `ai validator rejects diagnostic question with fewer than 2 options`() {
        val invalid = DiagnosticQuestion(
            stepIndex = 0,
            totalSteps = 7,
            categoryLabel = "Reto",
            questionText = "¿Pregunta?",
            scenarioContext = "",
            liveInsightBanner = "",
            options = listOf(DiagnosticOption("1", "Única", "experiencial", true))
        )
        AiResponseValidator.validateDiagnosticQuestion(invalid)
    }

    @Test
    fun `request deduplicator blocks concurrent duplicate calls on same key`() = runBlocking {
        val deduplicator = RequestDeduplicator()
        val first = async {
            deduplicator.runExclusive("submit_q1") {
                delay(120)
                "first_done"
            }
        }
        delay(25)
        val duplicate = async {
            deduplicator.runExclusive("submit_q1") {
                "duplicate_should_not_run"
            }
        }
        assertEquals("first_done", first.await())
        assertEquals(null, duplicate.await())

        // After completion, same key is allowed again
        val subsequent = deduplicator.runExclusive("submit_q1") { "second_done" }
        assertEquals("second_done", subsequent)
        assertEquals(0, deduplicator.activeKeyCount())
    }

    @Test
    fun `request deduplicator releases lock immediately when coroutine is cancelled mid-flight`() = runBlocking {
        val deduplicator = RequestDeduplicator()
        val entered = CompletableDeferred<Unit>()

        val job = launch {
            deduplicator.runExclusive("cancel_key") {
                entered.complete(Unit)
                delay(10_000)
                "never_reached"
            }
        }

        entered.await()
        assertTrue(deduplicator.isInFlight("cancel_key"))
        assertEquals(1, deduplicator.activeKeyCount())

        // Cancel coroutine while holding key — non-suspending finally must still release key
        job.cancelAndJoin()

        assertFalse(deduplicator.isInFlight("cancel_key"))
        assertEquals(0, deduplicator.activeKeyCount())

        // Subsequent invocation on the exact same key must succeed cleanly
        val recovered = deduplicator.runExclusive("cancel_key") { "recovered_ok" }
        assertEquals("recovered_ok", recovered)
    }

    @Test
    fun `request deduplicator releases lock when block throws exception`() = runBlocking {
        val deduplicator = RequestDeduplicator()
        var caught = false
        try {
            deduplicator.runExclusive("boom_key") {
                throw IllegalStateException("Simulated AI error")
            }
        } catch (_: IllegalStateException) {
            caught = true
        }
        assertTrue(caught)
        assertFalse(deduplicator.isInFlight("boom_key"))
        assertEquals(0, deduplicator.activeKeyCount())

        val retryResult = deduplicator.runExclusive("boom_key") { "retry_ok" }
        assertEquals("retry_ok", retryResult)
    }

    @Test
    fun `ai model fallback policy uses primary model when healthy and falls back on error or timeout`() = runBlocking {
        // 1. Primary healthy -> fallback NOT called
        val callsHealthy = mutableListOf<String>()
        val healthyResult = AiModelFallbackPolicy.executeWithFallback(
            operationName = "test_healthy",
            primaryModel = GeminiModelRegistry.PRIMARY_FLASH,
            fallbackModel = GeminiModelRegistry.FAST_LITE
        ) { model ->
            callsHealthy.add(model)
            "ok_from_$model"
        }
        assertEquals("ok_from_${GeminiModelRegistry.PRIMARY_FLASH}", healthyResult)
        assertEquals(listOf(GeminiModelRegistry.PRIMARY_FLASH), callsHealthy)

        // 2. Primary throws 503/unavailable -> falls back to FAST_LITE
        val callsOnError = mutableListOf<String>()
        val recoveredError = AiModelFallbackPolicy.executeWithFallback(
            operationName = "test_error_fallback",
            primaryModel = GeminiModelRegistry.PRIMARY_FLASH,
            fallbackModel = GeminiModelRegistry.FAST_LITE
        ) { model ->
            callsOnError.add(model)
            if (model == GeminiModelRegistry.PRIMARY_FLASH) {
                throw RuntimeException("503 Service Unavailable")
            }
            "fallback_ok"
        }
        assertEquals("fallback_ok", recoveredError)
        assertEquals(listOf(GeminiModelRegistry.PRIMARY_FLASH, GeminiModelRegistry.FAST_LITE), callsOnError)

        // 3. Primary times out -> falls back to FAST_LITE
        val callsOnTimeout = mutableListOf<String>()
        val recoveredTimeout = AiModelFallbackPolicy.executeWithFallback(
            operationName = "test_timeout_fallback",
            primaryModel = GeminiModelRegistry.PRIMARY_FLASH,
            fallbackModel = GeminiModelRegistry.FAST_LITE,
            timeoutMs = 60L
        ) { model ->
            callsOnTimeout.add(model)
            if (model == GeminiModelRegistry.PRIMARY_FLASH) {
                delay(500L)
            }
            "timeout_fallback_ok"
        }
        assertEquals("timeout_fallback_ok", recoveredTimeout)
        assertEquals(listOf(GeminiModelRegistry.PRIMARY_FLASH, GeminiModelRegistry.FAST_LITE), callsOnTimeout)
    }

    @Test
    fun `ai model fallback policy propagates genuine coroutine cancellation without calling fallback`() = runBlocking {
        val invokedModels = mutableListOf<String>()
        var cancelledCaught = false
        try {
            AiModelFallbackPolicy.executeWithFallback(
                operationName = "test_cancellation",
                primaryModel = GeminiModelRegistry.PRIMARY_FLASH,
                fallbackModel = GeminiModelRegistry.FAST_LITE
            ) { model ->
                invokedModels.add(model)
                throw CancellationException("User navigated away")
            }
        } catch (_: CancellationException) {
            cancelledCaught = true
        }
        assertTrue(cancelledCaught)
        assertEquals(listOf(GeminiModelRegistry.PRIMARY_FLASH), invokedModels)
    }

    @Test
    fun `ai model fallback stream switches before first chunk and does not duplicate after partial stream`() = runBlocking {
        // Fails before first chunk -> switches cleanly to fallback
        val fallbackChunks = AiModelFallbackPolicy.streamWithFallback(
            operationName = "stream_pre_chunk_fail",
            primaryModel = GeminiModelRegistry.PRIMARY_FLASH,
            fallbackModel = GeminiModelRegistry.FAST_LITE
        ) { model ->
            flow {
                if (model == GeminiModelRegistry.PRIMARY_FLASH) {
                    throw RuntimeException("429 Quota exceeded")
                }
                emit("Hola ")
                emit("Kiani")
            }
        }.toList()
        assertEquals(listOf("Hola ", "Kiani"), fallbackChunks)

        // Fails AFTER first chunk -> propagates error instead of duplicating partial response
        val invokedModels = mutableListOf<String>()
        val received = mutableListOf<String>()
        var failedMidStream = false
        try {
            AiModelFallbackPolicy.streamWithFallback(
                operationName = "stream_mid_fail",
                primaryModel = GeminiModelRegistry.PRIMARY_FLASH,
                fallbackModel = GeminiModelRegistry.FAST_LITE
            ) { model ->
                invokedModels.add(model)
                flow {
                    emit("Primer bloque ")
                    throw RuntimeException("Socket reset mid-stream")
                }
            }.collect { received.add(it) }
        } catch (_: RuntimeException) {
            failedMidStream = true
        }
        assertTrue(failedMidStream)
        assertEquals(listOf("Primer bloque "), received)
        assertEquals(listOf(GeminiModelRegistry.PRIMARY_FLASH), invokedModels)
    }

    @Test
    fun `educoin ledger guard prevents duplicate rewards and enforces session and transaction bounds`() {
        val tx1 = EduCoinLedgerGuard.deterministicTxId("lesson_topic1_0")
        val tx1Duplicate = EduCoinLedgerGuard.deterministicTxId("lesson_topic1_0")
        assertEquals(tx1, tx1Duplicate)

        val candidates = listOf(
            PendingCoinReward(tx1, EduCoinRewards.COMPLETE_LESSON, "Lección"),
            PendingCoinReward(tx1Duplicate, EduCoinRewards.COMPLETE_LESSON, "Lección duplicada"),
            PendingCoinReward("tx_already_paid", 25L, "Ya pagado"),
            PendingCoinReward("tx_negative", -10L, "Inválido"),
            PendingCoinReward("tx_inflated", 9999L, "Inflado"),
            PendingCoinReward("tx_quiz_1", 25L, "Quiz")
        )

        val accepted = EduCoinLedgerGuard.filterNewRewards(
            candidates = candidates,
            existingTxIds = setOf("tx_already_paid")
        )
        assertEquals(2, accepted.size)
        assertEquals(40L, accepted.sumOf { it.amount })

        // Enforce normal session cap (400L)
        val overCap = EduCoinLedgerGuard.filterNewRewards(
            candidates = listOf(
                PendingCoinReward("tx_a", 300L, "A"),
                PendingCoinReward("tx_b", 200L, "B")
            ),
            existingTxIds = emptySet()
        )
        assertEquals(1, overCap.size)
        assertEquals(300L, overCap.sumOf { it.amount })

        // Legitimate 100-day streak milestone allowed when milestone cap is passed
        val milestoneAccepted = EduCoinLedgerGuard.filterNewRewards(
            candidates = listOf(
                PendingCoinReward("tx_streak_100", EduCoinRewards.STREAK_100_DAYS, "100 días"),
                PendingCoinReward("tx_lesson_today", EduCoinRewards.COMPLETE_LESSON, "Lección")
            ),
            existingTxIds = emptySet(),
            maxSessionDelta = EduCoinLedgerGuard.MAX_MILESTONE_100_SESSION_EARN_DELTA
        )
        assertEquals(2, milestoneAccepted.size)
        assertEquals(2515L, milestoneAccepted.sumOf { it.amount })
    }

    @Test
    fun `educoin ledger guard validates shop purchases against live balance and non-consumable ownership`() {
        val consumable = ShopItem(
            catalogId = "fruta_lulo",
            name = "Lulo fresco",
            category = ShopCategory.COMIDA,
            price = 15L,
            description = "Snack saludable",
            effectSummary = "+15 comida",
            consumable = true
        )
        val uniqueHouse = ShopItem(
            catalogId = "ampliacion_vivienda",
            name = "Observatorio Estelar",
            category = ShopCategory.VIVIENDA,
            price = 2000L,
            description = "Expande el hogar",
            effectSummary = "Hogar ampliado",
            consumable = false
        )

        // Insufficient live balance rejected
        assertNotNull(EduCoinLedgerGuard.validatePurchase(liveEduCoins = 10L, item = consumable, liveOwnedQuantity = 0L))
        // Consumable restock allowed even when already owned
        assertNull(EduCoinLedgerGuard.validatePurchase(liveEduCoins = 50L, item = consumable, liveOwnedQuantity = 3L))
        // Non-consumable high-tier item (2000 coins) allowed when not yet owned
        assertNull(EduCoinLedgerGuard.validatePurchase(liveEduCoins = 2000L, item = uniqueHouse, liveOwnedQuantity = 0L))
        // Duplicate non-consumable rejected
        assertNotNull(EduCoinLedgerGuard.validatePurchase(liveEduCoins = 5000L, item = uniqueHouse, liveOwnedQuantity = 1L))
    }
    @Test
    fun `wardrobe purchase rejects a modified offer and validates confirmed balance and stack limits`() {
        val jacket = requireNotNull(ShopCatalog.byId("ropa_basica"))
        val food = requireNotNull(ShopCatalog.byId("fruta_lulo"))
        assertTrue(EduCoinLedgerGuard.isCanonicalOffer(jacket))
        assertFalse(EduCoinLedgerGuard.isCanonicalOffer(jacket.copy(price = 1L)))
        assertFalse(EduCoinLedgerGuard.isCanonicalOffer(jacket.copy(consumable = true)))
        assertNull(EduCoinLedgerGuard.validatePurchase(jacket.price, jacket, 0L))
        assertNotNull(EduCoinLedgerGuard.validatePurchase(jacket.price - 1L, jacket, 0L))
        assertNotNull(EduCoinLedgerGuard.validatePurchase(jacket.price, jacket, 1L))
        assertNull(EduCoinLedgerGuard.validatePurchase(food.price, food, 998L))
        assertNotNull(EduCoinLedgerGuard.validatePurchase(food.price, food, 999L))
    }

}
