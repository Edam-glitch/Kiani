package com.example
import com.example.domain.pedagogy.KaleMethod

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.ActivityKind
import com.example.data.model.CoinTransaction
import com.example.data.model.EvaluationRecord
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.LearningTopic
import com.example.data.model.LessonActivity
import com.example.data.model.MasteryStatus
import com.example.data.model.PetStage
import com.example.data.model.StudentProfile
import com.example.data.model.VirtualPet
import com.example.data.preferences.AccessibilitySettings
import com.example.data.repository.AssessmentOutcome
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.DashboardData
import com.example.ui.viewmodel.LessonSessionUiState
import com.example.ui.viewmodel.MinigameUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric + Jetpack Compose UI Critical User Journey (CUJ) tests verifying:
 * 1. Navigation across the remaining main tabs
 * 2. State conservation across tab switches and overlay open/close
 * 3. Opening, advancing, and closing interactive lessons
 * 4. Accessing the Mochi Pet World, rooms, care actions, and returning cleanly
 * 5. Viewing real academic progress (Colombian grades 0.0-5.0, streak, badges, EduCoins ledger)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KianiNavigationAndStateTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleDashboardData(): DashboardData {
        val profile = StudentProfile(
            userId = "student_10",
            nickname = "Valentina",
            age = 16,
            gender = "femenino",
            grade = "decimo",
            onboardingCompleted = true,
            testCompleted = true,
            primaryApproach = "experiencial",
            approachScores = mapOf("experiencial" to 86L, "problemas" to 74L),
            xp = 240L,
            level = 2L,
            eduCoins = 125L,
            streakDays = 5L,
            longestStreak = 8L,
            streakProtectors = 1L,
            passingGrade = 3.0,
            unlockedBadges = listOf("primer_paso", "primera_leccion")
        )
        val pet = VirtualPet(
            userId = "student_10",
            name = "Kiani",
            hatched = true,
            stage = PetStage.INFANCIA.key,
            food = 80L,
            happiness = 90L,
            energy = 85L,
            hygiene = 88L,
            fitness = 72L,
            education = 79L,
            rest = 84L,
            affection = 92L,
            petXp = 180L,
            lastDialogue = "¡Lista para aprender contigo hoy!"
        )
        val topic = LearningTopic(
            id = "topic_tutela",
            userId = "student_10",
            title = "Qué es una acción de tutela",
            subject = "Derecho",
            summary = "Mecanismo constitucional colombiano para proteger derechos fundamentales.",
            masteryStatus = MasteryStatus.EN_APRENDIZAJE.key,
            recommendedApproach = "experiencial",
            totalLessons = 3L,
            completedLessons = 1L,
            lessonTitles = listOf("¿Qué protege?", "Cuándo procede", "Caso práctico"),
            bestGrade = 4.6,
            averageGrade = 4.6,
            attemptsCount = 1L,
            difficultyLevel = 2L,
            reviewIntervalDays = 3L
        )
        val evaluation = EvaluationRecord(
            id = "eval_1",
            userId = "student_10",
            topicId = "topic_tutela",
            topicTitle = "Qué es una acción de tutela",
            subject = "Derecho",
            evaluationType = EvaluationType.QUIZ_LECCION.key,
            approachUsed = "experiencial",
            strategyUsed = "kolb_experiencial",
            grade = 4.6,
            passed = true,
            correctCount = 4L,
            totalCount = 5L
        )
        val transaction = CoinTransaction(
            id = "tx_lesson_topic_tutela_0",
            userId = "student_10",
            txType = "earn",
            amount = 15L,
            reason = "Lección completada",
            referenceKey = "tx_lesson_topic_tutela_0",
            balanceAfter = 125L
        )
        return DashboardData(
            profile = profile,
            pet = pet,
            topics = listOf(topic),
            evaluations = listOf(evaluation),
            transactions = listOf(transaction),
            inventory = emptyList(),
        )
    }

    private fun sampleLesson(topic: LearningTopic): GeneratedLesson = GeneratedLesson(
        topicId = topic.id,
        topicTitle = topic.title,
        lessonIndex = 0,
        lessonTitle = "¿Qué protege?",
        evaluationType = EvaluationType.QUIZ_LECCION,
        approachUsed = "experiencial",
        strategyUsed = "kolb_experiencial",
        estimatedMinutes = 4,
        microIntroTitle = "Artículo 86 de la Constitución",
        microIntroBody = "La tutela protege de manera inmediata los derechos fundamentales cuando están vulnerados o amenazados.",
        colombianExample = "Cuando una EPS niega un medicamento urgente a un estudiante.",
        petEncouragement = "¡Vamos paso a paso!",
        activities = listOf(
            LessonActivity(
                id = "act_1",
                kind = ActivityKind.MULTIPLE_CHOICE,
                prompt = "¿Qué tipo de derechos protege la acción de tutela?",
                contextCard = "Constitución Política de Colombia",
                options = listOf("Derechos fundamentales", "Solo contratos privados"),
                correctAnswer = "Derechos fundamentales",
                hint = "Piensa en el artículo 86: salud, vida, educación.",
                explanation = "La acción de tutela salvaguarda derechos fundamentales de forma rápida.",
                alternativeExample = "Ejemplo: derecho a la educación oportuna."
            )
        )
    )

    @Test
    fun `navigation across all 5 main tabs works cleanly and preserves state`() {
        val data = sampleDashboardData()
        composeRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            MentiTheme(accessibility = AccessibilitySettings()) {
                KianiMainShell(
                    data = data,
                    pet = data.pet!!,
                    lessonState = LessonSessionUiState(),
                    minigameState = MinigameUiState(),
                    accessibility = AccessibilitySettings(),
                    generatingTopics = false,
                    surpriseDismissed = true,
                    snackbarHostState = snackbarHostState,
                    onGenerateTopics = { _, _ -> },
                    onStartLesson = { _, _, _ -> },
                    onStartMinigame = {},
                    onDeleteTopic = {},
                    onDismissEvolution = {},
                    onPostponeSurprise = {},
                    onBeginLessonActivities = {},
                    onRequestLessonHint = {},
                    onToggleAlternativeExample = {},
                    onEvaluateOpenAnswer = {},
                    onAdvanceLessonActivity = { _, _, _ -> },
                    onCloseLesson = {},
                    onAdvanceMinigameRound = {},
                    onCloseMinigame = {},
                    onCareForPet = { _, _ -> },
                    onBuyShopItem = {},
                    onEquipItem = {},
                    onSetThemeMode = {},
                    onSetHighContrast = {},
                    onSetFontStyle = {},
                    onSetFontScale = {},
                    onSetHaptics = {},
                    onSetAccentTheme = {},
                    onSaveProfileSettings = { _, _, _, _ -> },
                    onRetakeTest = {},
                    onSignOut = {}
                )
            }
        }

        composeRule.waitForIdle()
        // 1. Starts on Home tab
        composeRule.onNodeWithText("¡Hola, Valentina!").assertIsDisplayed()
        composeRule.onNodeWithText("Hablar").assertDoesNotExist()

        // Navigate to Learn tab
        composeRule.onNodeWithTag("nav_tab_learn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tu ruta de aprendizaje").assertIsDisplayed()

        // Open chat must not be reachable from navigation.
        composeRule.onNodeWithTag("nav_tab_tutor").assertDoesNotExist()
        composeRule.onNodeWithTag("tutor_message_input").assertDoesNotExist()

        // Navigate to the dedicated Mochi tab
        composeRule.onNodeWithTag("nav_tab_pet").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Mundo de Kiani").assertIsDisplayed()

        // Navigate to Profile tab
        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Perfil y accesibilidad").assertIsDisplayed()
        composeRule.onAllNodes(hasScrollToNodeAction()).onLast()
            .performScrollToNode(hasTestTag("profile_save_button"))
        composeRule.onNodeWithTag("profile_save_button").performScrollTo().assertIsDisplayed()

        // Navigate back to Home tab
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("¡Hola, Valentina!").assertIsDisplayed()
    }

    @Test
    fun `opening and closing a lesson from Learn tab preserves Learn tab and advances from intro to practice`() {
        val data = sampleDashboardData().copy(pet = null)
        val topic = data.topics.first()
        var startedCount = 0
        var closedCount = 0

        composeRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            var lessonState by remember { mutableStateOf(LessonSessionUiState()) }

            MentiTheme(accessibility = AccessibilitySettings()) {
                KianiMainShell(
                    data = data,
                    pet = data.pet,
                    lessonState = lessonState,
                    minigameState = MinigameUiState(),
                    accessibility = AccessibilitySettings(),
                    generatingTopics = false,
                    surpriseDismissed = true,
                    snackbarHostState = snackbarHostState,
                    onGenerateTopics = { _, _ -> },
                    onStartLesson = { t, _, _ ->
                        startedCount += 1
                        lessonState = LessonSessionUiState(
                            loading = false,
                            lesson = sampleLesson(t),
                            showingIntro = true
                        )
                    },
                    onStartMinigame = {},
                    onDeleteTopic = {},
                    onDismissEvolution = {},
                    onPostponeSurprise = {},
                    onBeginLessonActivities = {
                        lessonState = lessonState.copy(showingIntro = false)
                    },
                    onRequestLessonHint = {},
                    onToggleAlternativeExample = {},
                    onEvaluateOpenAnswer = {},
                    onAdvanceLessonActivity = { _, _, _ -> },
                    onCloseLesson = {
                        closedCount += 1
                        lessonState = LessonSessionUiState()
                    },
                    onAdvanceMinigameRound = {},
                    onCloseMinigame = {},
                    onCareForPet = { _, _ -> },
                    onBuyShopItem = {},
                    onEquipItem = {},
                    onSetThemeMode = {},
                    onSetHighContrast = {},
                    onSetFontStyle = {},
                    onSetFontScale = {},
                    onSetHaptics = {},
                    onSetAccentTheme = {},
                    onSaveProfileSettings = { _, _, _, _ -> },
                    onRetakeTest = {},
                    onSignOut = {}
                )
            }
        }

        // The classic shell remains usable while the secondary pet record is missing.
        composeRule.onNodeWithText("¡Hola, Valentina!").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_pet").performClick()
        composeRule.onNodeWithText("Mochi todavía no está disponible.").assertIsDisplayed()

        // Go to Learn tab
        composeRule.onNodeWithTag("nav_tab_learn").performClick()
        composeRule.onNodeWithTag("learn_open_practice_library").performClick()
        composeRule.onNodeWithText("Laboratorio Kiani").assertIsDisplayed()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasTestTag("practice_library_scroll")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("bank_import").assertDoesNotExist()
        composeRule.onNodeWithTag("practice_library_scroll").performScrollToNode(hasTestTag("local_comic_water_cycle"))
        composeRule.onNodeWithTag("local_comic_water_cycle").performClick()
        composeRule.onNodeWithText("Viñeta 1 de 3").assertIsDisplayed()
        composeRule.onNodeWithTag("manga_next").performClick()
        composeRule.onNodeWithText("Viñeta 2 de 3").assertIsDisplayed()
        composeRule.onNodeWithText("Volver").performClick()
        composeRule.onNodeWithText("Volver").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tu ruta de aprendizaje").assertIsDisplayed()

        composeRule.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("learn_open_water"))
        composeRule.onNodeWithTag("learn_open_water").performScrollTo().performClick()
        composeRule.onNodeWithText("Leer El viaje de una gota").performScrollTo().performClick()
        composeRule.onNodeWithText("Viñeta 2 de 3").assertIsDisplayed()
        composeRule.onNodeWithTag("manga_next").performClick()
        composeRule.onNodeWithTag("manga_next").performClick()
        composeRule.onNodeWithTag("manga_question").assertIsDisplayed()
        composeRule.onNodeWithText("Volver").performClick()
        composeRule.onNodeWithTag("kale_review_ecosystem").performScrollTo().performClick()
        composeRule.onNodeWithTag("offline_next").performClick()
        composeRule.onNodeWithTag("lesson_return").performClick()
        composeRule.onNodeWithText("Leer El viaje de una gota").performScrollTo().performClick()
        composeRule.onNodeWithTag("manga_question").assertIsDisplayed()
        composeRule.onNodeWithTag("manga_review_panels").performScrollTo().performClick()
        composeRule.onNodeWithText("Viñeta 3 de 3").assertIsDisplayed()
        composeRule.onNodeWithText("Volver").performClick()
        composeRule.onNodeWithTag("kale_review_ecosystem").performScrollTo().performClick()
        composeRule.onNodeWithTag("lesson_passage").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("lesson_return").performClick()
        composeRule.onNodeWithText("Ciclo del agua con Mochi").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("verified_math_exit").performScrollTo().performClick()

        // Open lesson node 0
        composeRule.onNodeWithTag("learn_scroll").performScrollToNode(hasTestTag("lesson_node_topic_tutela_0"))
        composeRule.onNodeWithTag("lesson_node_topic_tutela_0").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, startedCount)
        composeRule.onNodeWithText("Artículo 86 de la Constitución").assertIsDisplayed()

        // Advance from micro-intro to interactive activity
        composeRule.onNodeWithTag("lesson_start_practice_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("¿Qué tipo de derechos protege la acción de tutela?").assertIsDisplayed()

        // Close lesson -> must return directly to Learn tab with exact scroll position conserved!
        composeRule.onNodeWithTag("lesson_close_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, closedCount)
        composeRule.onNodeWithTag("lesson_node_topic_tutela_0").assertIsDisplayed()
        composeRule.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToIndex(0)
        composeRule.onNodeWithText("Tu ruta de aprendizaje").assertIsDisplayed()
    }

    @Test
    fun `accessing mochi pet world renders rooms and care actions and returning preserves underlying tab`() {
        val data = sampleDashboardData()
        val recordedCareActions = mutableListOf<String>()

        composeRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }

            MentiTheme(accessibility = AccessibilitySettings()) {
                KianiMainShell(
                    data = data,
                    pet = data.pet!!,
                    lessonState = LessonSessionUiState(),
                    minigameState = MinigameUiState(),
                    accessibility = AccessibilitySettings(),
                    generatingTopics = false,
                    surpriseDismissed = true,
                    snackbarHostState = snackbarHostState,
                    onGenerateTopics = { _, _ -> },
                    onStartLesson = { _, _, _ -> },
                    onStartMinigame = {},
                    onDeleteTopic = {},
                    onDismissEvolution = {},
                    onPostponeSurprise = {},
                    onBeginLessonActivities = {},
                    onRequestLessonHint = {},
                    onToggleAlternativeExample = {},
                    onEvaluateOpenAnswer = {},
                    onAdvanceLessonActivity = { _, _, _ -> },
                    onCloseLesson = {},
                    onAdvanceMinigameRound = {},
                    onCloseMinigame = {},
                    onCareForPet = { action, _ -> recordedCareActions.add(action) },
                    onBuyShopItem = {},
                    onEquipItem = {},
                    onSetThemeMode = {},
                    onSetHighContrast = {},
                    onSetFontStyle = {},
                    onSetFontScale = {},
                    onSetHaptics = {},
                    onSetAccentTheme = {},
                    onSaveProfileSettings = { _, _, _, _ -> },
                    onRetakeTest = {},
                    onSignOut = {}
                )
            }
        }

        // Switch to Learn tab and open Mochi Pet World from Learn screen pill
        composeRule.onNodeWithTag("nav_tab_learn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("learn_open_pet_world_button").performClick()
        composeRule.waitForIdle()

        // Verify Pet World header and scroll LazyColumn to care action
        composeRule.onNodeWithText("Mundo de Kiani").assertIsDisplayed()
        composeRule.onNodeWithTag("pet_room_scroll").performScrollToIndex(0)
        composeRule.onNodeWithTag("pet_feed_free_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pet_feed_free_button").performClick()
        composeRule.waitForIdle()
        assertTrue("Selecting the fruit must not feed Mochi yet", "feed_free" !in recordedCareActions)
        // The accessible second step is the behavior this navigation test verifies.
        // The decorative draggable fruit is inside a clipped canvas; its touch
        // hit target must be verified separately on an actual device.
        composeRule.onNodeWithTag("pet_room_scroll").performScrollToIndex(0)
        composeRule.onNodeWithTag("mochi_feed_accessible").performScrollTo()
        composeRule.onNodeWithTag("mochi_feed_accessible").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue("Expected exactly one feed_free action", recordedCareActions.count { it == "feed_free" } == 1)

        composeRule.onNodeWithTag("pet_room_escuela").performScrollTo().performClick()
        composeRule.onNodeWithTag("pet_room_scroll").performScrollToNode(hasText("Estudiar juntos (+8 Int)"))
        composeRule.onNodeWithText("Preguntar").assertDoesNotExist()
        composeRule.onNodeWithText("Hablar").assertDoesNotExist()
        composeRule.onNodeWithText("Estudiar juntos (+8 Int)").performScrollTo().performClick()
        assertTrue("Expected the school care action", "study_school" in recordedCareActions)

        // Switch room inside Pet World (Tienda)
        composeRule.onNodeWithTag("pet_room_tienda").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Close Pet World -> must return directly to Learn tab!
        composeRule.onNodeWithTag("pet_world_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tu ruta de aprendizaje").assertIsDisplayed()
    }

    @Test
    fun historyUsesOnlyTheLatestVerifiedGuidanceForThisProfileAndTopic() {
        val record = EvaluationRecord(id = "pending", userId = "student_10", topicId = "equations",
            topicTitle = "Ecuaciones", grade = 1.0, correctCount = 1, totalCount = 5, passed = false)
        val method = KaleMethod.MICROAPRENDIZAJE
        val partial = record.copy(id = "partial", topicId = "verified_equations",
            strategyUsed = method.strategy.key, localMethodKey = method.key)
        val attempts = mutableStateOf(listOf(partial.copy(userId = "other", correctCount = 5),
            partial.copy(topicId = "verified_water", correctCount = 5), partial, record))
        val dashboard = sampleDashboardData()
        composeRule.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                com.example.ui.screens.ProgressScreen(dashboard.copy(evaluations = attempts.value)) {}
            }
        }
        val scroll = composeRule.onNodeWithTag("progress_scroll")
        scroll.performScrollToNode(hasTestTag("history_practice_pending"))
        val advice = composeRule.onNodeWithTag("history_guidance_pending", useUnmergedTree = true)
        advice.assertExists()
        composeRule.onNodeWithText("Mochi Profesor · Ecuaciones", substring = true,
            useUnmergedTree = true).assertExists()
        composeRule.runOnIdle {
            attempts.value = listOf(partial.copy(id = "perfect", correctCount = 5)) + attempts.value
        }
        scroll.performScrollToNode(hasTestTag("history_practice_pending"))
        composeRule.onNodeWithTag("history_feedback_pending", useUnmergedTree = true).assertExists()
        advice.assertDoesNotExist()
    }

    @Test
    fun historyOpensPendingPracticeAndChecksPassesAcrossPages() {
        val attempt = EvaluationRecord(id = "pending", userId = "student_10", topicId = "equations",
            topicTitle = "Ecuaciones", grade = 1.0, correctCount = 1, totalCount = 5, passed = false)
        val firstPage = List(8) { attempt.copy(id = "water$it", topicId = "water",
            topicTitle = "Ciclo del agua", passed = true, grade = 5.0, correctCount = 5) }
        val dashboard = sampleDashboardData().copy(evaluations = firstPage + listOf(attempt,
            attempt.copy(id = "done", topicId = "water"), attempt.copy(id = "unknown", topicId = "other"),
            attempt.copy(id = "foreign", userId = "other", passed = true)))
        val opened = mutableListOf<String>()
        composeRule.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                com.example.ui.screens.ProgressScreen(dashboard, onOpenPractice = { opened.add(it) })
            }
        }
        val scroll = composeRule.onNodeWithTag("progress_scroll")
        scroll.performScrollToNode(hasTestTag("history_next"))
        composeRule.onNodeWithTag("history_next").performClick()
        scroll.performScrollToNode(hasTestTag("history_practice_pending"))
        composeRule.onNodeWithTag("history_practice_done").assertDoesNotExist()
        composeRule.onNodeWithTag("history_practice_unknown").assertDoesNotExist()
        composeRule.onNodeWithTag("history_practice_pending").performClick()
        composeRule.runOnIdle { assertEquals(listOf("equations"), opened) }
    }

    @Test
    fun academicHistoryPagesExcludeOtherProfilesAndVerifiedPractice() {
        val records = (1..17).map { n ->
            EvaluationRecord(id = "attempt$n", userId = "student_10", topicId = "equations",
                topicTitle = "Intento $n", grade = 5.0, correctCount = 3, totalCount = 3, passed = true)
        }
        val excluded = listOf(records.first().copy(userId = "other"),
            records.first().copy(topicId = "verified_water"))
        val dashboard = sampleDashboardData().copy(evaluations = excluded + records)
        composeRule.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                com.example.ui.screens.ProgressScreen(dashboard) {}
            }
        }
        val scroll = composeRule.onNodeWithTag("progress_scroll")
        fun show(start: Int, end: Int) {
            scroll.performScrollToNode(hasText("Evaluaciones $start a $end de 17"))
            composeRule.onNodeWithText("Intento $start").assertExists()
            composeRule.onNodeWithText("Intento $end").assertExists()
            composeRule.onNodeWithText("Intento ${end + 1}").assertDoesNotExist()
        }
        val next = composeRule.onNodeWithTag("history_next")
        val previous = composeRule.onNodeWithTag("history_previous")
        show(1, 8)
        previous.assertIsNotEnabled()
        scroll.performScrollToNode(hasTestTag("history_next"))
        next.performClick()
        show(9, 16)
        scroll.performScrollToNode(hasTestTag("history_next"))
        next.performClick()
        show(17, 17)
        next.assertIsNotEnabled()
        scroll.performScrollToNode(hasTestTag("history_previous"))
        previous.performClick()
        show(9, 16)
    }

    @Test
    fun historyGroupsEachGradeWithItsOriginalDecision() {
        val dashboard = sampleDashboardData()
        val attempt = EvaluationRecord(id = "one", userId = "student_10", topicId = "equations",
            topicTitle = "Ecuaciones", grade = 10.0 / 3, correctCount = 2, totalCount = 3, passed = true)
        composeRule.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                com.example.ui.screens.ProgressScreen(dashboard.copy(
                    evaluations = listOf(attempt, attempt.copy(id = "two", passed = false)))) {}
            }
        }
        for (decision in listOf("Aprobado", "Por reforzar")) {
            val row = hasText("Ecuaciones") and hasText("3.3 / 5.0") and hasText(decision)
            composeRule.onNodeWithTag("progress_scroll").performScrollToNode(row)
            composeRule.onNode(row).assertIsDisplayed()
        }
    }

    @Test
    fun progressRecommendsTheNextWeakestCourseUntilAllLatestAttemptsArePerfect() {
        val dashboard = sampleDashboardData()
        val water = EvaluationRecord(userId = "student_10", topicId = "verified_water",
            correctCount = 2, totalCount = 3)
        val equations = water.copy(topicId = "verified_equations", correctCount = 1)
        val history = mutableStateOf(listOf(water, equations))
        val opened = mutableListOf<String>()
        composeRule.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                com.example.ui.screens.ProgressScreen(dashboard.copy(evaluations = history.value)) {
                    opened.add(it)
                }
            }
        }
        fun show(tag: String) {
            composeRule.onNodeWithTag("progress_scroll").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }
        show("progress_review_equations")
        composeRule.onNodeWithTag("progress_review_equations").performClick()
        composeRule.runOnIdle {
            history.value = listOf(equations.copy(correctCount = 3)) + history.value
        }
        show("progress_review_water")
        composeRule.onNodeWithTag("progress_review_equations").assertDoesNotExist()
        composeRule.onNodeWithTag("progress_review_water").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf("equations", "water"), opened)
            history.value = listOf(water.copy(correctCount = 3)) + history.value
        }
        show("progress_review_complete")
        composeRule.onNodeWithTag("progress_review_water").assertDoesNotExist()
        composeRule.onNodeWithTag("progress_review_reason").assertDoesNotExist()
        composeRule.runOnIdle { history.value = listOf(equations) + history.value }
        show("progress_review_equations")
        composeRule.onNodeWithTag("progress_review_complete").assertDoesNotExist()
    }

    @Test
    fun `academic progress tab displays real Colombian grades, streak, badges, and EduCoins ledger`() {
        val original = sampleDashboardData()
        val practice = EvaluationRecord(userId = "student_10", topicId = "verified_water",
            topicTitle = "Ciclo del agua", correctCount = 0, totalCount = 3, grade = 0.0)
        val recent = practice.copy(correctCount = 1, totalCount = 2,
            strategyUsed = KaleMethod.MICROAPRENDIZAJE.strategy.key,
            localMethodKey = KaleMethod.MICROAPRENDIZAJE.key)
        val data = original.copy(evaluations = listOf(
            recent, recent.copy(userId = "otro", localMethodKey = KaleMethod.AUDITIVO.key),
            practice.copy(strategyUsed = recent.strategyUsed)
        ) + original.evaluations)

        composeRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            MentiTheme(accessibility = AccessibilitySettings()) {
                KianiMainShell(
                    data = data,
                    pet = data.pet!!,
                    lessonState = LessonSessionUiState(),
                    minigameState = MinigameUiState(),
                    accessibility = AccessibilitySettings(),
                    generatingTopics = false,
                    surpriseDismissed = true,
                    snackbarHostState = snackbarHostState,
                    onGenerateTopics = { _, _ -> },
                    onStartLesson = { _, _, _ -> },
                    onStartMinigame = {},
                    onDeleteTopic = {},
                    onDismissEvolution = {},
                    onPostponeSurprise = {},
                    onBeginLessonActivities = {},
                    onRequestLessonHint = {},
                    onToggleAlternativeExample = {},
                    onEvaluateOpenAnswer = {},
                    onAdvanceLessonActivity = { _, _, _ -> },
                    onCloseLesson = {},
                    onAdvanceMinigameRound = {},
                    onCloseMinigame = {},
                    onCareForPet = { _, _ -> },
                    onBuyShopItem = {},
                    onEquipItem = {},
                    onSetThemeMode = {},
                    onSetHighContrast = {},
                    onSetFontStyle = {},
                    onSetFontScale = {},
                    onSetHaptics = {},
                    onSetAccentTheme = {},
                    onSaveProfileSettings = { _, _, _, _ -> },
                    onRetakeTest = {},
                    onSignOut = {}
                )
            }
        }

        // Open academic progress through Profile
        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_open_progress").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Tu progreso académico").assertIsDisplayed()
        composeRule.onNodeWithText("5 días de racha").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_scroll")
            .performScrollToNode(hasTestTag("practice_progress_water"))
        composeRule.onNodeWithText("Último resultado: 1 de 2 aciertos · 2 intentos").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_scroll")
            .performScrollToNode(hasTestTag("practice_previous_water"))
        composeRule.onNodeWithText("Último método · ${KaleMethod.MICROAPRENDIZAJE.label}").assertIsDisplayed()
        composeRule.onNodeWithText("Intento anterior · 0 de 3 aciertos").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_scroll")
            .performScrollToNode(hasText("Qué es una acción de tutela"))
        composeRule.onNodeWithText("Qué es una acción de tutela").assertIsDisplayed()
        // Both the original grade and the average must stay at 4.6.
        composeRule.onAllNodesWithText("4.6 / 5.0").assertCountEquals(2)
        composeRule.onNodeWithTag("progress_scroll")
            .performScrollToNode(hasText("Historial de EduCoins"))
        composeRule.onNodeWithText("Historial de EduCoins").assertIsDisplayed()
        composeRule.onNodeWithText("Lección completada").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("+15").assertIsDisplayed()
    }

    @Test
    fun `completing a lesson outcome returns cleanly to Home and preserves dashboard`() {
        val data = sampleDashboardData()
        val topic = data.topics.first()

        composeRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            var lessonState by remember {
                mutableStateOf(
                    LessonSessionUiState(
                        lesson = sampleLesson(topic),
                        showingIntro = false,
                        outcome = AssessmentOutcome(
                            grade = 4.8,
                            passed = true,
                            coinsEarned = 40L,
                            xpEarned = 78L,
                            rewardDetails = listOf("+15 EduCoins · Lección completada"),
                            newMasteryStatus = MasteryStatus.COMPRENDIDO,
                            nextReviewDays = 7,
                            streakUpdatedTo = 6L,
                            petEvolvedTo = null
                        )
                    )
                )
            }

            MentiTheme(accessibility = AccessibilitySettings()) {
                KianiMainShell(
                    data = data,
                    pet = data.pet!!,
                    lessonState = lessonState,
                    minigameState = MinigameUiState(),
                    accessibility = AccessibilitySettings(),
                    generatingTopics = false,
                    surpriseDismissed = true,
                    snackbarHostState = snackbarHostState,
                    onGenerateTopics = { _, _ -> },
                    onStartLesson = { _, _, _ -> },
                    onStartMinigame = {},
                    onDeleteTopic = {},
                    onDismissEvolution = {},
                    onPostponeSurprise = {},
                    onBeginLessonActivities = {},
                    onRequestLessonHint = {},
                    onToggleAlternativeExample = {},
                    onEvaluateOpenAnswer = {},
                    onAdvanceLessonActivity = { _, _, _ -> },
                    onCloseLesson = { lessonState = LessonSessionUiState() },
                    onAdvanceMinigameRound = {},
                    onCloseMinigame = {},
                    onCareForPet = { _, _ -> },
                    onBuyShopItem = {},
                    onEquipItem = {},
                    onSetThemeMode = {},
                    onSetHighContrast = {},
                    onSetFontStyle = {},
                    onSetFontScale = {},
                    onSetHaptics = {},
                    onSetAccentTheme = {},
                    onSaveProfileSettings = { _, _, _, _ -> },
                    onRetakeTest = {},
                    onSignOut = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lesson_outcome_done_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("¡Hola, Valentina!").assertIsDisplayed()
    }
}
