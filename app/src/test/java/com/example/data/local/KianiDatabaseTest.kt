package com.example.data.local

import com.example.domain.pedagogy.kaleSnapshot
import android.content.Context
import com.example.ui.components.OfflineLearningLibrary
import com.example.ui.viewmodel.privateSession
import com.example.ui.viewmodel.requestExtraHint
import com.example.ui.viewmodel.resultReview
import com.example.ui.viewmodel.submitActivity
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.data.repository.VerifiedPracticeEvidence
import com.example.domain.pedagogy.KaleVerifiedEvidenceSnapshot
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.PracticeCourse
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import com.example.data.model.*
import com.example.data.repository.LocalDiagnosticQuestions
import com.example.domain.pedagogy.DynamicDiagnosticController
import com.example.domain.pedagogy.LocalLearningRecommendation
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class KianiDatabaseTest {
    @Test fun permanentMissionPassSurvivesRetryWithoutAnotherDebit() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Luz", "secundaria")
            repo.addTopics(owner, "Matematicas")
            for (topic in listOf("fractions", "equations")) {
                val total = requireNotNull(OfflineLearningLibrary.open(topic)).questions.size
                repo.recordPractice(owner, topic, topic, EvaluationType.QUIZ_LECCION, total, total)
            }
            val item = "ventaja_mision_especial"
            val before = repo.offlineWallet(owner)
            val latest = before.transactions.first().id
            assertEquals(before.balance - 100L, repo.buyOffline(owner, item, latest))
            val paid = repo.offlineWallet(owner)
            assertEquals(item, paid.inventory.single().catalogId)
            assertEquals(1L, paid.inventory.single().quantity)
            assertNull(repo.buyOffline(owner, item, latest))
            assertTrue(runCatching { repo.buyOffline(owner, item) }.isFailure)
            assertEquals(paid, KianiEducationRepository(db).offlineWallet(owner))
        } finally { db.close() }
    }

    @Test fun streakProtectorBridgesOneMissedDayOnlyOnceAcrossRetries() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val clock = java.util.Calendar.getInstance().apply {
                clear()
                set(2028, java.util.Calendar.FEBRUARY, 25, 12, 0)
            }
            fun repo() = KianiEducationRepository(db) { clock.timeInMillis }
            val owner = repo().register("Luz", "secundaria")
            repo().addTopics(owner, "Matematicas")
            suspend fun practice(id: String, topic: String = "fractions", pass: Boolean = true) {
                val total = requireNotNull(OfflineLearningLibrary.open(topic)).questions.size
                repo().recordPractice(owner, id, topic, EvaluationType.QUIZ_LECCION,
                    if (pass) total else 0, total)
            }
            practice("first")
            practice("second", "equations")
            repo().buyOffline(owner, "ventaja_protector_racha")
            val bought = repo().offlineWallet(owner)
            assertEquals(1L, bought.protectors)
            assertEquals(1L, bought.streak)
            clock.add(java.util.Calendar.DATE, 3)
            practice("long-gap")
            val reset = repo().offlineWallet(owner)
            assertEquals(1L, reset.streak)
            assertEquals(1L, reset.protectors)
            clock.add(java.util.Calendar.DATE, 2)
            practice("failed", pass = false)
            assertEquals(reset, repo().offlineWallet(owner))
            practice("return")
            val saved = repo().offlineWallet(owner)
            assertEquals("2028-03-01", saved.day)
            assertEquals(2L, saved.streak)
            assertEquals(0L, saved.protectors)
            assertEquals(bought.balance, saved.balance)
            practice("return")
            assertEquals(saved, repo().offlineWallet(owner))
            clock.add(java.util.Calendar.DATE, 2)
            practice("unprotected")
            assertEquals(1L, repo().offlineWallet(owner).streak)
        } finally { db.close() }
    }

    @Test fun onlyThreePassedLessonsConsumeTheXpPackAcrossRetries() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Luz", "secundaria")
            repo.addTopics(owner, "Matematicas")
            val lesson = EvaluationType.QUIZ_LECCION
            repo.recordPractice(owner, "initial", "fractions", lesson, 3, 3)
            assertEquals(0L, repo.buyOffline(owner, "ventaja_xp_2x"))
            val purchased = repo.offlineWallet(owner)
            assertEquals(3L, purchased.multipliers)
            assertEquals(0L, repo.recordPractice(owner, "failed", "fractions", lesson, 0, 3).xpEarned)
            assertEquals(purchased, repo.offlineWallet(owner))
            for (type in listOf(EvaluationType.MINIJUEGO, EvaluationType.MINITEST_ADAPTATIVO)) {
                assertEquals(30L, repo.recordPractice(owner, type.name, "fractions", type, 3, 3).xpEarned)
                assertEquals(3L, repo.offlineWallet(owner).multipliers)
            }
            for (n in 1..4) {
                val attempt = "lesson-$n"
                val result = repo.recordPractice(owner, attempt, "fractions", lesson, 3, 3)
                assertEquals(if (n <= 3) 60L else 30L, result.xpEarned)
                val wallet = repo.offlineWallet(owner)
                assertEquals((3L - n).coerceAtLeast(0L), wallet.multipliers)
                assertEquals(0L, wallet.balance)
                val retry = KianiEducationRepository(db)
                assertEquals(0L, retry.recordPractice(owner, attempt, "fractions", lesson, 3, 3).xpEarned)
                assertEquals(wallet, retry.offlineWallet(owner))
            }
            val grades = repo.learning(owner).second.map { it.grade }
            assertEquals(listOf(0.0) + List(7) { 5.0 }, grades.sorted())
            assertEquals(purchased.xp + 270L, repo.offlineWallet(owner).xp)
        } finally { db.close() }
    }

    @Test fun hintReceiptRetryAfterReopeningDoesNotRestoreSpentHints() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "hints-" + java.util.UUID.randomUUID()
        fun open() = Room.databaseBuilder(context, KianiDatabase::class.java, name).build()
        var db = open()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Luz", "secundaria")
            repo.addTopics(owner, "Matematicas")
            repo.recordPractice(owner, "game", "fractions", EvaluationType.MINIJUEGO, 3, 3)
            val before = repo.offlineWallet(owner)
            val latest = before.transactions.first().id
            val item = "ventaja_pistas"
            assertEquals(60L, repo.buyOffline(owner, item, latest))
            val paid = repo.offlineWallet(owner)
            assertEquals(3L, paid.hints)
            assertTrue(paid.inventory.isEmpty())
            assertEquals(before.xp, paid.xp)
            assertEquals(2, paid.transactions.size)
            val content = requireNotNull(OfflineLearningLibrary.open("fractions"))
            val topic = repo.learning(owner).first.single { it.id == "fractions" }
            val shown = content.privateSession(topic, EvaluationType.QUIZ_LECCION)
                .copy(showingIntro = false, showHint = true)
            val flow = MutableStateFlow(shown)
            assertTrue(runCatching {
                shown.requestExtraHint(flow) { error("Simulated write failure") }
            }.isFailure)
            assertEquals(shown, flow.value)
            shown.requestExtraHint(flow) {
                assertTrue(flow.value.extraHintPending)
                assertNull(flow.value.submitActivity(flow, true, 1.0, null))
                shown.requestExtraHint(flow) { error("Duplicate debit") }
                repo.useOfflineHint(owner)
            }
            assertEquals(shown.copy(showExtraHint = true), flow.value)
            db.close()
            db = open()
            val reopened = KianiEducationRepository(db)
            assertEquals(paid.copy(hints = 2L), reopened.offlineWallet(owner))
            assertNull(reopened.buyOffline(owner, item, latest))
            assertEquals(paid.copy(hints = 2L), reopened.offlineWallet(owner))
            assertEquals(45L, reopened.buyOffline(owner, item, paid.transactions.first().id))
            assertEquals(5L, reopened.offlineWallet(owner).hints)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun duplicateConsumableConfirmationCannotDebitTwice() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Luz", "secundaria")
            repo.addTopics(owner, "Matematicas")
            repo.recordPractice(owner, "game", "fractions", EvaluationType.MINIJUEGO, 3, 3)
            val shown = repo.offlineWallet(owner)
            val latest = shown.transactions.first().id
            val item = "fruta_lulo"
            val price = requireNotNull(ShopCatalog.byId(item)).price
            val requests = List(2) {
                async(kotlinx.coroutines.Dispatchers.IO) { repo.buyOffline(owner, item, latest) }
            }
            assertEquals(listOf(shown.balance - price), requests.mapNotNull { it.await() })
            val paid = repo.offlineWallet(owner)
            assertEquals(1L, paid.inventory.single().quantity)
            assertEquals(2, paid.transactions.size)
            val retry = KianiEducationRepository(db)
            assertNull(retry.buyOffline(owner, item, latest))
            assertEquals(paid, retry.offlineWallet(owner))
            assertEquals(paid.balance - price, retry.buyOffline(owner, item, paid.transactions.first().id))
            assertEquals(2L, retry.offlineWallet(owner).inventory.single().quantity)
        } finally { db.close() }
    }

    @Test fun restoringOnlyEnablesTheSelectedHiddenRecordOfTheActiveProfile() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Luz", "secundaria")
            repo.addTopics(owner, "Matematicas")
            repo.hideTopic(owner, "fractions")
            repo.hideTopic(owner, "equations")
            val foreign = KianiRecord("other", "local_topic", "fractions", """{"enabled":false}""", 1)
            db.records().insert(foreign)
            assertTrue(runCatching { repo.restoreTopic("other", "fractions") }.exceptionOrNull()
                is IllegalArgumentException)
            assertFalse(repo.restoreTopic(owner, "Matematicas"))
            assertTrue(repo.restoreTopic(owner, "fractions"))
            assertFalse(repo.restoreTopic(owner, "fractions"))
            val snapshot = repo.learningSnapshot(owner)
            assertEquals(setOf("equations"), snapshot.hiddenTopics.keys)
            assertTrue(snapshot.topics.any { it.id == "fractions" })
            assertEquals(foreign, db.records().get("other", "local_topic", "fractions"))
        } finally { db.close() }
    }

    @Test fun recoveredMistakesKeepOriginalIndicesAcrossReorderedReviews() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val id = repo.register("Estudiante", "autodidacta")
            repo.addTopics(id, "Matematicas")
            val type = EvaluationType.MINITEST_ADAPTATIVO
            repo.stagePractice(id, "first", "fractions", type, 1, 3, listOf(1, 2))
            repo.recoverPractices(id)
            suspend fun topic() = repo.learning(id).first.single { it.id == "fractions" }
            val content = requireNotNull(OfflineLearningLibrary.open("fractions"))
            val session = content.privateSession(topic(), type)
            assertEquals(listOf("local_1", "local_2", "local_0"),
                requireNotNull(session.lesson).activities.map { it.id })
            val flow = MutableStateFlow(session.copy(showingIntro = false))
            for (won in listOf(true, false, false)) {
                requireNotNull(flow.value.submitActivity(flow, won, if (won) 1.0 else 0.0, null))
            }
            assertEquals(listOf(2, 0), flow.value.missedIndices)
            assertEquals(content.intro, session.resultReview())
            val review = flow.value.resultReview()
            assertTrue(review.contains("Reto 1. ${content.questions[0].reviewHint}"))
            assertTrue(review.contains("Reto 3. ${content.questions[2].reviewHint}"))
            assertFalse(review.contains("Reto 2."))
            repo.saveFinalPractice(id, "second", "fractions", type, 1, 3, flow.value.missedIndices)
            assertEquals(listOf(2, 0), topic().localReviewIndices)
            val reopened = content.privateSession(topic(), type)
            val reviewLesson = requireNotNull(reopened.lesson)
            assertEquals(listOf("local_0", "local_2", "local_1"), reviewLesson.activities.map { it.id })
            assertEquals("${content.questions[0].reviewHint} ${content.questions[2].reviewHint}",
                reviewLesson.microIntroBody)
            val retry = MutableStateFlow(reopened.copy(showingIntro = false))
            repeat(3) { requireNotNull(retry.value.submitActivity(retry, true, 1.0, null)) }
            val saved = repo.saveFinalPractice(id, "third", "fractions", type,
                retry.value.correctCount, 3, retry.value.missedIndices)
            assertEquals("Corregiste 2 de 2 retos pendientes. ${content.intro}",
                retry.value.copy(outcome = saved).resultReview())
            assertTrue(topic().localReviewIndices.isEmpty())
            val cleared = content.privateSession(topic(), type)
            assertTrue(cleared.initialReviewIndices.isEmpty())
            val fresh = requireNotNull(cleared.lesson)
            assertEquals(content.intro, fresh.microIntroBody)
            assertEquals(listOf("local_0", "local_1", "local_2"), fresh.activities.map { it.id })
        } finally { db.close() }
    }

    @Test fun recoveredLowScoreOffersSupportUntilSuccessfulReview() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val id = repo.register("Estudiante", "autodidacta")
            repo.addTopics(id, "Matematicas")
            suspend fun suggested() = LocalLearningRecommendation.reviewTopic(repo.learning(id).first)?.id
            assertNull(suggested())
            repo.stagePractice(id, "low", "fractions", EvaluationType.MINIJUEGO, 0, 3)
            assertEquals(1, repo.recoverPractices(id).recovered)
            assertEquals("fractions", suggested())
            repo.hideTopic(id, "fractions")
            assertNull(suggested())
            repo.addTopics(id, "Fracciones equivalentes")
            assertEquals("fractions", suggested())
            repo.saveFinalPractice(id, "review", "fractions", EvaluationType.MINITEST_ADAPTATIVO, 3, 3)
            assertNull(suggested())
        } finally { db.close() }
    }

    @Test fun damagedScoresDoNotBlockLaterAttemptsOrEarnRewards() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val id = repo.register("Estudiante", "autodidacta")
            repo.addTopics(id, "Matematicas")
            val broken = listOf(
                KianiRecord(id, "pending_practice", "truncated", "{", 1),
                KianiRecord(id, "pending_practice", "fractional",
                    """{"topic":"fractions","type":"MINIJUEGO","correct":3.5,"total":3}""", 1)
            )
            for (row in broken) db.records().insert(row)
            repo.stagePractice(id, "valid", "fractions", EvaluationType.MINIJUEGO, 3, 3)
            assertEquals(KianiEducationRepository.Recovery(1, 2), repo.recoverPractices(id))
            assertEquals(KianiEducationRepository.Recovery(0, 2), repo.recoverPractices(id))
            assertEquals(broken, db.records().pendingPractices(id))
            assertEquals(75L, repo.offlineWallet(id).balance)
            assertEquals(1, repo.learning(id).second.size)
        } finally { db.close() }
    }

    @Test fun guidedReviewSurvivesDiskReopenAndRejectsCorruptIndices() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "review-" + java.util.UUID.randomUUID()
        fun open() = Room.databaseBuilder(context, KianiDatabase::class.java, name).build()
        val type = EvaluationType.MINITEST_ADAPTATIVO
        val malformed = listOf("[1,1]", "[2,3]", "[1]", "[1.5,2]", """["1",2]""", "null")
        var db = open()
        try {
            val repo = KianiEducationRepository(db)
            val id = repo.register("Estudiante", "autodidacta")
            repo.addTopics(id, "Matematicas")
            repo.stagePractice(id, "review", "fractions", type, 1, 3, listOf(2, 1))
            malformed.forEachIndexed { i, indices ->
                val payload = """{"topic":"fractions","type":"${type.name}","correct":1,"total":3,"missed":$indices}"""
                db.records().insert(KianiRecord(id, "pending_practice", "bad-$i", payload, 1))
            }
            val balance = repo.offlineWallet(id).balance
            repeat(2) { pass ->
                db.close()
                db = open()
                val restored = KianiEducationRepository(db)
                assertEquals(KianiEducationRepository.Recovery(1 - pass, malformed.size),
                    restored.recoverPractices(id))
                val (topics, history) = restored.learning(id)
                val topic = topics.single { it.id == "fractions" }
                assertEquals(listOf(2, 1), topic.localReviewIndices)
                val session = requireNotNull(OfflineLearningLibrary.open(topic.id)).privateSession(topic, type)
                assertEquals(listOf(1, 2), session.initialReviewIndices)
                assertEquals(listOf("local_1", "local_2", "local_0"),
                    requireNotNull(session.lesson).activities.map { it.id })
                assertEquals(1, history.size)
                assertEquals(balance, restored.offlineWallet(id).balance)
            }
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun reopeningDiskRecoversFinalScoresOnlyOnce() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "practice-" + java.util.UUID.randomUUID()
        fun open() = Room.databaseBuilder(context, KianiDatabase::class.java, name).build()
        var db = open()
        try {
            val repo = KianiEducationRepository(db)
            val id = repo.register("Estudiante", "autodidacta")
            repo.addTopics(id, "Matematicas")
            repo.stagePractice(id, "game", "fractions", EvaluationType.MINIJUEGO, 3, 3)
            repo.stagePractice(id, "lesson", "fractions", EvaluationType.QUIZ_LECCION, 2, 3)
            assertEquals(0L, repo.offlineWallet(id).balance)
            db.close()
            db = open()
            val restored = KianiEducationRepository(db)
            assertEquals(KianiEducationRepository.Recovery(2, 0), restored.recoverPractices(id))
            assertEquals(KianiEducationRepository.Recovery(0, 0), restored.recoverPractices(id))
            assertEquals(0L, restored.saveFinalPractice(id, "game", "fractions",
                EvaluationType.MINIJUEGO, 3, 3).coinsEarned)
            assertEquals(75L, restored.offlineWallet(id).balance)
            assertEquals(2, restored.learning(id).second.size)
            assertEquals(KianiEducationRepository.Recovery(0, 0), restored.recoverPractices(id))
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun concurrentMinigameResultsCreditOneAttemptAndOneReward() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val id = repo.register("Estudiante", "autodidacta")
            repo.addTopics(id, "Matematicas")
            val writes = List(4) {
                async(kotlinx.coroutines.Dispatchers.IO) {
                    repo.recordPractice(id, "same-game", "fractions", EvaluationType.MINIJUEGO, 3, 3)
                }
            }
            val outcomes = writes.map { it.await() }
            assertEquals(listOf(0L, 0L, 0L, 75L), outcomes.map { it.coinsEarned }.sorted())
            assertEquals(1, outcomes.count { it.xpEarned > 0 })
            val reopened = KianiEducationRepository(db)
            assertEquals(75L, reopened.offlineWallet(id).balance)
            val (topics, results) = reopened.learning(id)
            assertEquals(1L, topics.single { it.id == "fractions" }.attemptsCount)
            assertEquals(5.0, results.single().grade, 0.0)
        } finally { db.close() }
    }

    @Test fun verifiedCompletionIsLevelScopedAndDoesNotDuplicateLocalLessons() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Luz", "primaria")
            val library = com.example.ui.components.OfflineLearningLibrary
            val card = library.cards.first { it.id == "equations" }
            repo.addTopics(owner, card.title)
            suspend fun completed() = repo.learning(owner).first.single().completedLessons
            val failed = VerifiedPracticeEvidence(PracticeCourse.EQUATIONS, KaleMethod.VISUAL, 0, 3,
                "00000000-0000-4000-8000-000000000001")
            repo.recordVerified(owner, failed)
            assertEquals(0L, completed())
            val passed = failed.copy(correct = 3, attemptId = "00000000-0000-4000-8000-000000000002")
            repo.recordVerified(owner, passed)
            repo.recordVerified(owner, passed)
            assertEquals(1L, completed())
            assertEquals(0L, repo.offlineWallet(owner).balance)
            repo.updateSettings(owner, "Luz", "secundaria", 2, 3.0)
            assertEquals(0L, completed())
            repo.updateSettings(owner, "Luz", "primaria", 2, 3.0)
            assertEquals(1L, completed())
            val total = requireNotNull(library.open(card.id)).questions.size
            repo.recordPractice(owner, "local-equations", card.id, EvaluationType.QUIZ_LECCION, total, total)
            assertEquals(1L, completed())
            assertEquals(3, repo.learning(owner).second.size)
            assertTrue(repo.offlineWallet(owner).balance > 0)
        } finally { db.close() }
    }

    @Test fun arcadeRequiresTheActiveLocalStudentAndRejectsOrphanedPointers() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val dao = db.records()
            assertFalse(dao.isActiveStudent("unknown"))
            val owner = KianiRegistration(db).begin("Luz", "primaria")
            assertTrue(dao.isActiveStudent(owner))
            dao.insert(KianiRecord("other", "profile", "student", "{}", 1))
            assertFalse(dao.isActiveStudent("other"))
            dao.delete(owner, "profile", "student")
            assertFalse(dao.isActiveStudent(owner))
            assertFalse(dao.isActiveStudent("other"))
        } finally { db.close() }
    }

    @Test fun sharedStrategyKeepsDistinctMethodsAfterClosingRoom() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "methods-${java.util.UUID.randomUUID()}.db"
        suspend fun <T> withRepo(block: suspend (KianiEducationRepository) -> T): T {
            val database = Room.databaseBuilder(context, KianiDatabase::class.java, name).build()
            return try { block(KianiEducationRepository(database)) } finally { database.close() }
        }
        try {
            val first = VerifiedPracticeEvidence(PracticeCourse.PERCENTAGE, KaleMethod.AUDITIVO,
                1, 3, java.util.UUID.randomUUID().toString())
            val second = first.copy(method = KaleMethod.MICROAPRENDIZAJE, total = 2,
                attemptId = java.util.UUID.randomUUID().toString())
            val owner = withRepo { repo ->
                val id = repo.register("Luz", "primaria")
                repo.recordVerified(id, first)
                repo.recordVerified(id, second)
                id
            }
            withRepo { repo ->
                repo.recordVerified(owner, first)
                val rows = repo.learning(owner).second.map { it.kaleSnapshot() }
                assertEquals(listOf(second.method, first.method), rows.map { it.recordedMethod })
                assertEquals(listOf(2L, 3L), rows.map { it.total })
                assertEquals(1, rows.map { it.strategyKey }.distinct().size)
                assertNull(rows.first().copy(methodKey = "").recordedMethod)
                assertNull(rows.first().copy(strategyKey = "unknown").recordedMethod)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test fun verifiedResultsFollowTheSelectedLevelAcrossRoundTrips() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Luz", "primaria")
            val first = VerifiedPracticeEvidence(PracticeCourse.PERCENTAGE, KaleMethod.DOMINIO, 3, 3,
                "00000000-0000-4000-8000-000000000001")
            repo.recordVerified(owner, first)
            suspend fun scores(level: String): List<Long> {
                repo.updateSettings(owner, "Luz", level, 2, 3.0)
                return repo.learning(owner).second.map { it.kaleSnapshot().correct }
            }
            assertTrue(scores("secundaria").isEmpty())
            assertTrue(runCatching { repo.recordVerified(owner, first) }.exceptionOrNull() is IllegalArgumentException)
            val delayed = first.copy(attemptId = "00000000-0000-4000-8000-000000000003")
            assertTrue(runCatching { repo.recordVerified(owner, delayed, "primaria") }.exceptionOrNull() is IllegalArgumentException)
            repo.recordVerified(owner, first.copy(correct = 1, attemptId = "00000000-0000-4000-8000-000000000002"))
            assertEquals(listOf(3L), scores("primaria"))
            assertEquals(listOf(1L), scores("secundaria"))
        } finally { db.close() }
    }

    @Test fun legacyAttemptKeepsOriginalLevelAndOnlyRetriesThere() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Luz", "primaria")
            val attempt = VerifiedPracticeEvidence(PracticeCourse.PERCENTAGE, KaleMethod.DOMINIO, 2, 3,
                "00000000-0000-4000-8000-000000000001")
            val legacy = org.json.JSONObject().put("course", attempt.course.id).put("method", attempt.method.key)
                .put("correct", 2).put("total", 3).put("sequence", 1).put("passed", true)
            db.records().insert(KianiRecord(owner, "verified_practice", attempt.attemptId, legacy.toString(), 1))
            assertEquals(2L, repo.learning(owner).second.single().correctCount)
            for (level in listOf("secundaria", "decimo")) {
                repo.updateSettings(owner, "Luz", level, 2, 3.0)
                assertTrue(repo.learning(owner).second.isEmpty())
                assertTrue(runCatching { repo.recordVerified(owner, attempt) }.exceptionOrNull() is IllegalArgumentException)
            }
            repo.updateSettings(owner, "Luz", "primaria", 2, 3.0)
            repo.recordVerified(owner, attempt)
            assertEquals(2L, repo.learning(owner).second.single().correctCount)
        } finally { db.close() }
    }

    @Test fun verifiedRetriesPreserveOrderAndWalletAcrossRepositoryReopen() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Luz", "primaria")
            val before = repo.offlineWallet(owner)
            val first = VerifiedPracticeEvidence(PracticeCourse.PERCENTAGE, KaleMethod.VISUAL, 1, 3,
                "00000000-0000-4000-8000-000000000002")
            val second = first.copy(correct = 3, attemptId = "00000000-0000-4000-8000-000000000001")
            repo.recordVerified(owner, first)
            val attempts = repo.learning(owner).second.map { it.kaleSnapshot() }
            assertEquals(first.method.strategy.key, attempts.single().strategyKey)
            val review = requireNotNull(KaleVerifiedEvidenceSnapshot.nextReview(owner, attempts))
            assertEquals(first.course, review.course)
            assertEquals(1L, review.correct)
            assertNull(KaleVerifiedEvidenceSnapshot.nextReview("otro", attempts))
            repo.recordVerified(owner, second)
            val reopened = KianiEducationRepository(db)
            reopened.recordVerified(owner, first)
            assertTrue(runCatching { reopened.recordVerified(owner, first.copy(correct = 2)) }.isFailure)
            assertTrue(runCatching { reopened.recordVerified(owner, first.copy(method = KaleMethod.EXPERIENCIAL)) }.isFailure)
            assertTrue(runCatching { reopened.recordVerified("otro", first) }.isFailure)
            val results = reopened.learning(owner).second
            assertNull(KaleVerifiedEvidenceSnapshot.nextReview(owner, results.map { it.kaleSnapshot() }))
            assertEquals(listOf(second.documentId, first.documentId), results.map { it.id })
            assertEquals(listOf(3L, 1L), results.map { it.correctCount })
            assertTrue(results.all { it.topicId == "verified_percent" && it.userId == owner })
            assertEquals(before, reopened.offlineWallet(owner))
        } finally { db.close() }
    }

    @Test fun comenzarCreatesOneOwnIdentityAndPreservesHistoricalRows() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),KianiDatabase::class.java).build()
        try {
            val dao=db.records()
            val history=KianiRecord("legacy-google","history","ledger","historical",1)
            dao.insert(history)
            val registration=KianiRegistration(db)
            assertTrue(KianiEducationRepository(db).registrationAvailable())
            assertTrue(runCatching { registration.begin("a@b.com","primaria") }.isFailure)
            assertTrue(runCatching { registration.begin("Luz","invalid") }.isFailure)
            assertTrue(dao.profileAccounts().isEmpty())
            val id=registration.begin("Luz","primaria")
            val repo=KianiEducationRepository(db)
            assertEquals("Luz",repo.dashboard(id).first.nickname)
            assertEquals("primaria",repo.dashboard(id).first.grade)
            assertFalse(repo.registrationAvailable())
            assertFalse(repo.dashboard(id).first.testCompleted)
            assertEquals(0,repo.dashboard(id).first.age)
            assertEquals(0L,repo.dashboard(id).first.eduCoins)
            repo.updateSettings(id,"Mi apodo","primaria",2,3.0)
            assertEquals(id,KianiRegistration(db).begin("Otro","autodidacta"))
            val both=kotlinx.coroutines.coroutineScope {
                listOf(async { registration.begin("Otro","autodidacta") },async { registration.begin("Otro","autodidacta") }).map { it.await() }
            }
            assertEquals(listOf(id,id),both)
            assertEquals("Mi apodo",repo.dashboard(id).first.nickname)
            assertEquals(listOf(history),dao.snapshot("legacy-google"))
            assertEquals(listOf(id),dao.profileAccounts())
            dao.delete("installation","identity","active")
            assertFalse(repo.registrationAvailable())
            assertTrue(runCatching { registration.begin("Otro","autodidacta") }.isFailure)
            assertEquals(listOf(id),dao.profileAccounts())
            assertEquals(listOf(history),dao.snapshot("legacy-google"))
        } finally {db.close()}
    }

    @Test fun localPracticeCreditsTheDeviceOncePerTopic() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val id = repo.register("Estudiante", "autodidacta")
            assertEquals(2, repo.addTopics(id, "Matematicas"))
            assertEquals(0, repo.addTopics(id, "Tema inexistente"))
            val outcome = repo.recordPractice(id, "attempt", "fractions", EvaluationType.QUIZ_LECCION, 3, 3)
            val duplicate = repo.recordPractice(id, "attempt", "fractions", EvaluationType.QUIZ_LECCION, 3, 3)
            assertEquals(75L, outcome.coinsEarned)
            assertEquals(0L, duplicate.coinsEarned)
            assertEquals(75L, repo.offlineWallet(id).balance)
            assertEquals(0L, repo.dashboard(id).first.eduCoins)
            val (topics, results) = KianiEducationRepository(db).learning(id)
            assertEquals(mapOf("fractions" to 1L, "equations" to 0L), topics.associate { it.id to it.attemptsCount })
            assertEquals(5.0, results.single().grade, 0.0)
            repo.hideTopic(id, "fractions")
            assertEquals("equations", repo.learning(id).first.single().id)
            assertEquals(1, repo.learning(id).second.size)
            repo.addTopics(id, "Fracciones equivalentes")
            assertEquals(1L, repo.learning(id).first.single { it.id == "fractions" }.attemptsCount)
            assertEquals(0L, repo.recordPractice(id, "second-attempt", "fractions", EvaluationType.QUIZ_LECCION, 3, 3).coinsEarned)
            assertEquals(75L, repo.offlineWallet(id).balance)
        } finally { db.close() }
    }

    @Test fun registrationDiagnosticAndPetPersistInRoom() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val id = repo.register("Estudiante", "autodidacta")
            assertEquals(id, repo.register("Otro", "primaria"))
            assertFalse(repo.dashboard(id).first.testCompleted)
            assertNull(repo.dashboard(id).second)
            val controller = DynamicDiagnosticController()
            var answers = emptyList<DiagnosticAnswerRecord>()
            while (!controller.evaluateNextStep(answers).shouldFinalize) {
                val question = requireNotNull(LocalDiagnosticQuestions.select(0, "autodidacta",
                    controller.evaluateNextStep(answers), answers, emptyList()))
                val option = question.options.first()
                answers = requireNotNull(controller.appendAnswerSafely(answers, DiagnosticAnswerRecord(
                    question.stepIndex, question.categoryLabel, question.questionText, option.text,
                    option.approachTag, option.correctForMiniTask)))
                repo.saveAnswers(id, answers)
            }
            assertEquals(11, answers.size)
            assertEquals(answers, KianiEducationRepository(db).loadAnswers(id))
            val analysis = LocalLearningRecommendation.analyze(answers)
            repo.saveDiagnostic(id, analysis)
            val reopened = KianiEducationRepository(db)
            assertTrue(reopened.dashboard(id).first.testCompleted)
            assertEquals(analysis.explanation, reopened.dashboard(id).first.profileExplanation)
            assertTrue(reopened.loadAnswers(id).isEmpty())
            assertFalse(requireNotNull(reopened.dashboard(id).second).hatched)
            reopened.hatch(id, "Mochi")
            reopened.care(id, "feed_free")
            assertTrue(requireNotNull(reopened.dashboard(id).second).hatched)
            assertTrue(requireNotNull(reopened.dashboard(id).second).petXp > 1L)
            assertEquals(0L, reopened.dashboard(id).first.eduCoins)
        } finally { db.close() }
    }

    @Test fun isolatesAccountsAndRejectsStaleUpdates() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KianiDatabase::class.java).build()
        try {
            val dao = db.records()
            dao.insert(KianiRecord("a", "progress", "lesson", "first", 1))
            dao.insert(KianiRecord("b", "progress", "lesson", "other", 1))
            assertNull(dao.get("c", "progress", "lesson"))
            assertEquals(1, dao.update("a", "progress", "lesson", "second", 1))
            assertEquals(0, dao.update("a", "progress", "lesson", "stale", 1))
            assertEquals("second", dao.snapshot("a").single().payload)
            assertEquals("other", dao.snapshot("b").single().payload)
            assertEquals(2L, dao.snapshot("a").single().revision)
        } finally {
            db.close()
        }
    }
}
