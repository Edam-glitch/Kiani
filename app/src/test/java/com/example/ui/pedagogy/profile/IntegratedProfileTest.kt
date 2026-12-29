package com.example.ui.pedagogy.profile

import android.os.Looper
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.currentReviewDay
import androidx.lifecycle.ViewModelStore
import com.example.KianiAccessContent
import com.example.resolveKianiAccessRoute
import com.example.data.local.KianiEducationRepository
import com.example.data.repository.VerifiedPracticeEvidence
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.kaleSnapshot
import com.example.domain.pedagogy.PracticeSchedule
import com.example.domain.pedagogy.PracticeCourse
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.preferences.AccessibilityPreferences
import com.example.data.preferences.AccessibilitySettings
import com.example.data.sync.KianiAutoBackup
import com.example.data.sync.KianiRoomSyncStore
import com.example.domain.pedagogy.profile.LegacyDiagnostic
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.LocalMentiViewModel
import com.example.ui.viewmodel.MentiViewModel
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

/** Historical educational-profile storage regression via a test-only access fixture. Not a production mode. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-port-mdpi")
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IntegratedProfileTest {
    @get:Rule val ui = createComposeRule()
    private var mounted by mutableStateOf<LocalMentiViewModel?>(null)
    private lateinit var owner: ViewModelStore
    private lateinit var back: OnBackPressedDispatcher
    private val model get() = requireNotNull(mounted)
    private val navigation get() = requireNotNull(model.education)

    @Test fun reviewBecomesAvailableWhileScreenStaysOpen() {
        var utcDay = 20000L
        ui.setContent {
            val day = currentReviewDay(untilMidnight = { 1000L }) { utcDay }
            androidx.compose.material3.Text(requireNotNull(PracticeSchedule.notice(20001L, day)))
        }
        ui.onNodeWithText("Próximo repaso sugerido", substring = true).assertExists()
        ui.runOnIdle { utcDay++ }
        ui.mainClock.advanceTimeBy(1100L)
        ui.onNodeWithText("Tu repaso está disponible.").assertExists()
    }

    @Test fun reviewBecomesAvailableAfterResumeWithoutRemounting() {
        val screen = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry(this)
        }
        var utcDay = 20000L
        ui.runOnIdle { screen.lifecycle.currentState = Lifecycle.State.RESUMED }
        ui.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides screen) {
                val day = currentReviewDay { utcDay }
                androidx.compose.material3.Text(requireNotNull(PracticeSchedule.notice(20001L, day)))
            }
        }
        ui.onNodeWithText("Próximo repaso sugerido", substring = true).assertExists()
        ui.runOnIdle {
            screen.lifecycle.currentState = Lifecycle.State.STARTED
            utcDay++
            screen.lifecycle.currentState = Lifecycle.State.RESUMED
        }
        ui.onNodeWithText("Tu repaso está disponible.").assertExists()
    }

    private fun host(fx: ProfileRoomFixture, connected: () -> Boolean = { true }) {
        val prefs = AccessibilityPreferences(fx.context)
        ui.setContent {
            val active = mounted ?: return@setContent
            key(active) {
                val dispatcher = requireNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
                SideEffect { back = dispatcher }
                val dashboard by active.dashboard.collectAsState()
                val busy by active.busy.collectAsState()
                var request by remember { mutableStateOf("auto") }
                val route = resolveKianiAccessRoute(request, dashboard?.profile != null, busy)
                LaunchedEffect(route) { if (request == "auto" && route != "loading") request = route }
                val settings = AccessibilitySettings()
                MentiTheme(accessibility = settings) {
                    com.example.KianiOnlineGate(connected()) {
                        KianiAccessContent(active, settings, prefs, route, onRoute = { request = it })
                    }
                }
            }
        }
    }

    private fun mount(fx: ProfileRoomFixture, transport: File? = null) {
        val db = fx.db.protectEducationWith(fx.vault)
        val store = KianiRoomSyncStore(db, fx.vault)
        ui.runOnIdle {
            owner = ViewModelStore()
            mounted = MentiViewModel.independent(db, portableStore = store,
                autoBackup = transport?.let { KianiAutoBackup(it, store) }).also { owner.put("local", it) }
        }
    }

    private fun unmount() {
        ui.runOnIdle { mounted = null; owner.clear() }
        ui.waitForIdle()
    }

    private fun await(condition: () -> Boolean) {
        ui.waitUntil(20000) {
            shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    }

    private fun find(tag: String): SemanticsNodeInteraction {
        await { ui.onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1 }
        return ui.onNodeWithTag(tag)
    }

    private fun click(tag: String) = find(tag).performScrollTo().performClick()

    private fun begin(): String {
        click("begin_local")
        find("local_nickname").performScrollTo().performTextReplacement("Luz Ágil")
        click("local_grade")
        find("local_grade_primaria").performClick()
        click("local_register")
        click("start")
        find("narration_control").assertHasClickAction()
        ui.onNodeWithContentDescription("Pausar el recorrido").assertHasClickAction()
        ui.onNodeWithTag("nav_tab_home").assertDoesNotExist()
        val profile = requireNotNull(model.dashboard.value?.profile)
        assertEquals("primaria", profile.grade)
        return profile.userId
    }

    private fun answer(step: Int, preference: Int = 0) {
        await { ui.onAllNodesWithText("Actividad ${step + 1}", useUnmergedTree = true).fetchSemanticsNodes().size == 1 }
        val card = ui.runOnIdle { (navigation.route.value as ProfileRoute.Diagnostic).session.question.activity }
        assertEquals(step, card.step)
        val choice = if (card.multiple) preference else card.challenge().key
        click("option-${card.options.indexOfFirst { it.id == choice }}")
        click("submit")
    }

    private fun finish() {
        find("finish")
        ui.onNodeWithTag("nav_tab_home").assertDoesNotExist()
        click("finish")
        find("section-0").assertExists()
        ui.onNodeWithTag("nav_tab_home").assertDoesNotExist()
        click("exit")
        find("nav_tab_home").assertIsDisplayed()
    }

    private fun openProfile() {
        find("nav_tab_profile").performClick()
        find("profile_scroll").performScrollToNode(hasTestTag("profile_retake_test_button"))
        val entry = requireNotNull(navigation.homeEntry)
        val action = find("profile_retake_test_button")
        if (entry.p1InProgress) action.assertTextContains("Reanudar diagnóstico")
        else if (entry.p1Completed) action.assertTextContains("Ver mi perfil educativo o repetir")
        if (!entry.legacyCompleted) find("profile_share_card_button").assertIsNotEnabled()
        action.performClick()
    }

    private fun read(fx: ProfileRoomFixture, id: String): ProfileSnapshot = runBlocking {
        val lease = ProfileLease(ProfileOwner(id, "student", "primaria"))
        RoomProfileStore.forInstallation(fx.db) { lease }.read(lease)
    }

    @Test fun privateEntryRestoresDraftAfterNetworkLossAndReopensExistingProfile() {
        ProfileRoomFixture().use { fx ->
            val prefs = AccessibilityPreferences(fx.context)
            var online by mutableStateOf(true)
            ui.setContent {
                val active = mounted ?: return@setContent
                val settings = AccessibilitySettings()
                MentiTheme(accessibility = settings) {
                    com.example.KianiOnlineGate(online) {
                        com.example.PrivateEntry(settings, prefs) { active }
                    }
                }
            }
            mount(fx)
            click("private_adult")
            find("local_nickname").performScrollTo().performTextReplacement("Luz Ágil")
            click("local_grade")
            find("local_grade_primaria").performClick()
            ui.runOnIdle { online = false }
            find("kiani_online_gate").assertIsDisplayed()
            ui.onNodeWithTag("local_register").assertDoesNotExist()
            assertNull(runBlocking { KianiEducationRepository(fx.db).activeAccount() })
            ui.runOnIdle { online = true }
            find("local_nickname").assertTextContains("Luz Ágil")
            find("local_register").assertIsEnabled()
            ui.onNodeWithText("Recuperar cuenta Kiani").assertDoesNotExist()
            click("local_register")
            find("start")
            val id = requireNotNull(model.dashboard.value?.profile).userId
            assertEquals("primaria", model.dashboard.value?.profile?.grade)
            unmount()
            fx.reopen()
            mount(fx)
            click("private_adult")
            find("start")
            assertEquals(id, model.dashboard.value?.profile?.userId)
            ui.onNodeWithTag("kiani_registration_form").assertDoesNotExist()
            click("start")
            repeat(11) { answer(it) }
            finish()
            val course = PracticeCourse.PROBLEM_SOLVING
            find("home_first_practice")
            val advice = runBlocking {
                requireNotNull(navigation.recommendedAdvice(ProfileOwner(id, "student", "primaria"), course.id))
            }
            val expected = KaleMethod.fromStrategy(requireNotNull(advice.strategy), course, false)
            find("home_first_method").assertTextContains(expected.label, substring = true)
            ui.runOnIdle { online = false }
            find("kiani_online_gate").assertIsDisplayed()
            ui.onNodeWithTag("home_first_practice").assertDoesNotExist()
            ui.runOnIdle { online = true }
            find("home_first_method").assertTextContains(expected.label, substring = true)
            click("home_first_practice")
            find("verified_math_start")
            await { ui.onAllNodes(hasTestTag("kale_method_picker") and hasText(expected.label))
                .fetchSemanticsNodes().size == 1 }
            val chosen = if (expected == KaleMethod.EXPERIENCIAL) KaleMethod.GAMIFICACION else KaleMethod.EXPERIENCIAL
            click("kale_method_picker")
            ui.onNodeWithText(chosen.label).performScrollTo().performClick()
            find("kale_method_picker").assertTextContains(chosen.label)
            ui.runOnIdle { online = false }
            find("kiani_online_gate").assertIsDisplayed()
            ui.onNodeWithTag("verified_math_start").assertDoesNotExist()
            ui.runOnIdle { online = true }
            find("kale_method_picker").assertTextContains(chosen.label)
            find("kale_method_auto").assertExists()
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            click("verified_math_start")
            find("verified_choice_1")
            val repo = KianiEducationRepository(fx.db)
            assertTrue(runBlocking { repo.learning(id).second.isEmpty() })
            fun reconnect() {
                ui.runOnIdle { online = false }
                find("kiani_online_gate").assertIsDisplayed()
                ui.onNodeWithTag("verified_math_next").assertDoesNotExist()
                ui.runOnIdle { online = true }
            }
            for ((index, option) in listOf(1, 2).withIndex()) {
                click("verified_choice_$option")
                click("verified_math_check")
                val progress = "Reto ${index + 1} de 2 · Aciertos hasta ahora: 1"
                find("kale_checked_progress").assertTextEquals(progress)
                reconnect()
                find("kale_checked_progress").assertTextEquals(progress)
                ui.onNodeWithTag("verified_math_check").assertDoesNotExist()
                assertTrue(runBlocking { repo.learning(id).second.isEmpty() })
                click("verified_math_next")
            }
            find("kale_evidence_saved")
            val beforeReconnect = runBlocking { repo.learning(id).second.single() }
            reconnect()
            find("kale_evidence_saved")
            find("kale_traditional_result").assertTextContains("1 de 2", substring = true)
            assertEquals(beforeReconnect, runBlocking { repo.learning(id).second.single() })
            find("kale_completed_method").assertTextContains(chosen.label, substring = true)
            val saved = runBlocking { repo.learning(id).second.single() }
            assertEquals("verified_${course.id}", saved.topicId)
            assertEquals(chosen, saved.kaleSnapshot().recordedMethod)
            unmount()
        }
    }

    @Test fun homeOpensOnlyTheRestoredReviewForTheActiveGrade() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            val dates = org.json.JSONObject()
                .put(PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, "$id:grade:primaria"), 2L)
                .put(PracticeSchedule.dueKey(PracticeCourse.WATER, "$id:grade:secundaria"), 1L)
            com.example.data.sync.ScopedPracticeBackup(fx.context).restore(id,
                org.json.JSONObject().put("math", dates).put("manga", org.json.JSONObject()))
            repeat(11) { answer(it) }
            finish()
            find("home_scroll").performScrollToNode(hasTestTag("home_due_heading"))
            find("home_due_heading").assertTextEquals("1 repaso pendiente · Primaria")
            find("home_scroll").performScrollToNode(hasTestTag("home_due_percent"))
            ui.onNodeWithTag("home_due_water").assertDoesNotExist()
            click("home_due_percent")
            find("lesson_recall").assertTextContains("fracciones", substring = true)
            find("lesson_return").performClick()
            find("verified_math_start").assertExists()
            assertEquals(0, requireNotNull(model.dashboard.value).evaluations.size)
            unmount()
        }
    }

    @Test fun restoredProgressOpensWithoutHistoryAndMovesToNextDateAfterPractice() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            val dates = org.json.JSONObject()
                .put(PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, "$id:grade:primaria"), 2L)
                .put(PracticeSchedule.dueKey(PracticeCourse.WATER, "$id:grade:secundaria"), 1L)
            com.example.data.sync.ScopedPracticeBackup(fx.context).restore(id,
                org.json.JSONObject().put("math", dates).put("manga", org.json.JSONObject()))
            repeat(11) { answer(it) }
            finish()
            fun progress(tag: String) {
                find("nav_tab_profile").performClick()
                find("profile_scroll").performScrollToNode(hasTestTag("profile_open_progress"))
                click("profile_open_progress")
                find("progress_scroll").performScrollToNode(hasTestTag(tag))
            }
            progress("progress_due_percent")
            ui.onNodeWithTag("practice_progress_percent").assertDoesNotExist()
            ui.onNodeWithTag("progress_due_water").assertDoesNotExist()
            click("progress_due_percent")
            find("lesson_recall").assertTextContains("fracciones", substring = true)
            find("lesson_return").performClick()
            assertEquals(0, requireNotNull(model.dashboard.value).evaluations.size)
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            click("verified_math_start")
            val start = PracticeSchedule.today()
            for (response in listOf("14", "102")) {
                find("verified_math_answer").performScrollTo().performTextReplacement(response)
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            click("kale_finish")
            progress("progress_schedule_percent")
            val prefs = fx.context.getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
            val owner = PracticeSchedule.owner(prefs, id, "primaria")
            val due = prefs.getLong(PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, owner), 0L)
            assertTrue(due in (start + 3)..(PracticeSchedule.today() + 3))
            find("progress_schedule_percent").assertTextEquals(requireNotNull(PracticeSchedule.notice(due, PracticeSchedule.today())))
            ui.onNodeWithTag("progress_due_percent").assertDoesNotExist()
            unmount()
        }
    }

    @Test fun readingDraftNarratesOnlyTheMissingConceptAndPreservesGrades() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            repeat(11) { answer(it) }
            finish()
            unmount()
            val original = runBlocking {
                val repo = KianiEducationRepository(fx.db)
                for (score in listOf(1, 2)) {
                    repo.recordVerified(id, VerifiedPracticeEvidence(
                        PracticeCourse.READING, KaleMethod.VISUAL, score, 2, java.util.UUID.randomUUID().toString()
                    ))
                }
                repo.learning(id).second
            }
            fx.reopen()
            mount(fx)
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_reading"))
            click("home_repeat_reading")
            click("recovery_toggle")
            fun review(text: String, expected: String) {
                find("recovery_draft").performScrollTo().performTextReplacement(text)
                ui.onNodeWithTag("recovery_feedback").assertDoesNotExist()
                ui.onNodeWithText("Escuchar la consigna de Mochi", substring = true).assertExists()
                click("recovery_check")
                find("recovery_feedback").assertTextContains(expected, substring = true)
            }
            val evidence = "La inferencia usa pistas del texto."
            val guess = "La suposición agrega algo sin respaldo."
            review(evidence, "¿Qué sería una suposición?")
            ui.onNodeWithText("Escuchar la pista de Mochi", substring = true).assertExists()
            review(guess, "¿Qué pista del texto")
            ui.onNodeWithText("Escuchar la pista de Mochi", substring = true).assertExists()
            review("$evidence $guess", "Incluiste las ideas clave")
            ui.onNodeWithText("Escuchar el ejemplo de Mochi", substring = true).assertExists()
            unmount()
            val after = runBlocking { KianiEducationRepository(fx.db).learning(id).second }
            assertEquals(original.map { it.id to it.grade }, after.map { it.id to it.grade })
        }
    }

    @Test fun waterAssessmentReschedulesBothScenesAcrossHomeAndLearn() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            val prefs = fx.context.getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
            val key = PracticeSchedule.dueKey(PracticeCourse.WATER, id)
            prefs.edit().putLong(key, 1L).apply()
            repeat(11) { answer(it) }
            finish()
            find("home_scroll").performScrollToNode(hasTestTag("home_due_water_cycle"))
            find("home_due_water").assertTextContains("ecosistema", substring = true)
            find("nav_tab_learn").performClick()
            find("learn_scroll").performScrollToNode(hasTestTag("learn_due_water_cycle"))
            find("learn_due_water").assertTextContains("ecosistema", substring = true)
            click("learn_due_water_cycle")
            find("lesson_return").performClick()
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            val start = PracticeSchedule.today()
            click("verified_math_start")
            for (choice in listOf(1, 0)) {
                click("verified_choice_$choice")
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            find("kale_traditional_result").assertTextContains("1 de 2", substring = true)
            val due = prefs.getLong(key, 0L)
            assertTrue(due in (start + 1)..(PracticeSchedule.today() + 1))
            val notice = requireNotNull(PracticeSchedule.notice(due, PracticeSchedule.today()))
            click("kale_finish")
            find("nav_tab_home").performClick()
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_water"))
            find("home_review_date").assertTextEquals(notice)
            ui.onNodeWithTag("home_due_water").assertDoesNotExist()
            ui.onNodeWithTag("home_due_water_cycle").assertDoesNotExist()
            find("nav_tab_learn").performClick()
            find("learn_scroll").performScrollToNode(hasTestTag("learn_upcoming_review"))
            find("learn_reviews_current").assertIsDisplayed()
            find("learn_review_date").assertTextEquals(notice)
            find("learn_review_courses").assertTextEquals(PracticeCourse.WATER.title)
            ui.onNodeWithTag("learn_due_water").assertDoesNotExist()
            ui.onNodeWithTag("learn_due_water_cycle").assertDoesNotExist()
            unmount()
        }
    }

    @Test fun overduePracticeFromHomeAdvancesScheduleAndSurvivesReopening() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            val prefs = fx.context.getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
            val key = PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, id)
            prefs.edit().putLong(key, 1L).putString("$id:level", "invalid").apply()
            repeat(11) { answer(it) }
            finish()
            find("home_scroll").performScrollToNode(hasTestTag("home_due_percent"))
            click("home_due_percent")
            find("lesson_recall").assertTextContains("fracciones", substring = true)
            click("lesson_toggle_hint")
            find("lesson_hint").assertTextContains("hojas", substring = true)
            find("lesson_return").performClick()
            assertEquals(1L, prefs.getLong(key, 0L))
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            click("verified_math_start")
            val start = PracticeSchedule.today()
            // Level zero asks for 20% of 70, followed by the discounted price.
            for (response in listOf("14", "102")) {
                find("verified_math_answer").performScrollTo().performTextReplacement(response)
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            find("kale_traditional_result").assertTextContains("2 de 2", substring = true)
            val due = prefs.getLong(key, 0L)
            assertTrue(due in (start + 3)..(PracticeSchedule.today() + 3))
            assertEquals(1, prefs.getInt("$id:level", -1))
            assertTrue(PracticeSchedule.dueCourses(id, prefs.all, PracticeSchedule.today(), emptySet()).isEmpty())
            click("kale_finish")
            find("nav_tab_home").performClick()
            repeat(2) { pass ->
                if (pass == 1) {
                    unmount()
                    fx.reopen()
                    mount(fx)
                }
                find("home_scroll").performScrollToNode(hasTestTag("home_repeat_percent"))
                val notice = requireNotNull(PracticeSchedule.notice(due, PracticeSchedule.today()))
                find("home_review_date").assertTextEquals(notice)
                ui.onNodeWithTag("home_due_percent").assertDoesNotExist()
                find("nav_tab_learn").performClick()
                find("learn_scroll").performScrollToNode(hasTestTag("learn_upcoming_review"))
                find("learn_reviews_current").assertIsDisplayed()
                find("learn_review_date").assertTextEquals(notice)
                find("learn_review_courses").assertTextEquals(PracticeCourse.PERCENTAGE.title)
                ui.onNodeWithTag("learn_due_percent").assertDoesNotExist()
                assertEquals(due, prefs.getLong(key, 0L))
                find("nav_tab_home").performClick()
            }
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_percent"))
            click("home_repeat_percent")
            find("verified_math_start").performScrollTo().assertIsDisplayed()
            ui.onNodeWithTag("lesson_recall").assertDoesNotExist()
            unmount()
        }
    }

    @Test fun incompleteEmergencyReportReturnsWithCallExampleAfterDiagnosis() {
        ProfileRoomFixture().use { fx ->
            var online by mutableStateOf(true)
            host(fx) { online }
            mount(fx)
            val id = begin()
            repeat(11) { answer(it) }
            finish()
            find("nav_tab_home").performClick()
            find("home_scroll").performScrollToNode(hasTestTag("home_topic_search"))
            find("home_topic_search").performTextReplacement("Primeros auxilios")
            click("home_practice_first_aid")
            click("kale_pace_picker")
            ui.onNodeWithText("Completo").performClick()
            fun savedReports() = runBlocking {
                KianiEducationRepository(fx.db).learning(id).second.filter {
                    it.topicId == "verified_first_aid" && it.userId == id
                }.sortedBy { it.id }
            }
            fun completeAndReopen(answer: String, attempt: Int) {
                click("verified_math_start")
                // Keep a choice incorrect so general guidance remains after correcting the report.
                for (option in listOf(1, 2)) {
                    click("verified_choice_$option")
                    click("verified_math_check")
                    click("verified_math_next")
                }
                fun reconnectWithoutText() {
                    ui.runOnIdle { online = false }
                    find("kiani_online_gate").assertIsDisplayed()
                    ui.onNodeWithTag("verified_open_answer").assertDoesNotExist()
                    ui.runOnIdle { online = true }
                    find("verified_open_answer").assert(hasText(answer).not())
                }
                find("verified_open_answer").performScrollTo().performTextReplacement(answer)
                if (attempt == 1) {
                    reconnectWithoutText()
                    find("open_privacy_notice").assertTextContains("borrador", substring = true)
                    find("verified_math_check").assertIsNotEnabled()
                    find("verified_open_answer").performScrollTo().performTextReplacement(answer)
                    ui.onNodeWithTag("open_privacy_notice").assertDoesNotExist()
                }
                click("verified_math_check")
                if (attempt == 1) {
                    val callHint = com.example.domain.pedagogy.FirstAidFocus.CALL.prompt
                    fun verifyScript() {
                        click("narration_read")
                        find("narration_script").assertTextContains(callHint, substring = true)
                            .assert(hasText("conozco el número", substring = true).not())
                        ui.onNodeWithText("Cerrar").performClick()
                    }
                    find("open_partial_hint").assertTextEquals(callHint)
                    verifyScript()
                    val progress = find("kale_checked_progress").fetchSemanticsNode()
                        .config[androidx.compose.ui.semantics.SemanticsProperties.Text].single().text
                    reconnectWithoutText()
                    find("open_partial_hint").assertTextEquals(callHint)
                    verifyScript()
                    find("open_privacy_notice").assertTextContains("ya está evaluada", substring = true)
                    find("kale_checked_progress").assertTextEquals(progress)
                    ui.onNodeWithTag("verified_math_check").assertDoesNotExist()
                    assertTrue(savedReports().isEmpty())
                }
                click("verified_math_next")
                find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
                val reports = savedReports()
                assertEquals(attempt, reports.size)
                if (attempt == 2) {
                    fun grade() = find("kale_traditional_result").fetchSemanticsNode()
                        .config[androidx.compose.ui.semantics.SemanticsProperties.Text].single().text
                    fun shopState() = requireNotNull(model.dashboard.value).let {
                        Triple(requireNotNull(it.profile).eduCoins, it.inventory, it.transactions)
                    }
                    val shopBefore = shopState()
                    val before = grade()
                    find("kale_game_reason").performScrollTo().assertIsDisplayed()
                        .assertTextContains("Parejas de Mochi", substring = true)
                        .assertTextContains("Jugar es opcional y no cambia tu nota", substring = true)
                    click("kale_practice_game")
                    click("memory_tile_0")
                    ui.onNodeWithText("Pausar").performScrollTo().performClick()
                    find("kale_practice_game").assertTextContains("Reanudar", substring = true)
                    click("kale_practice_game")
                    find("memory_tile_0").assertIsNotEnabled()
                    ui.onNodeWithText("Pausar").performScrollTo().performClick()
                    assertEquals(before, grade())
                    assertEquals(shopBefore, shopState())
                    assertEquals(reports, savedReports())
                }
                click("kale_finish")
                find("nav_tab_home").performClick()
                find("home_scroll").performScrollToNode(hasTestTag("home_repeat_first_aid"))
                unmount()
                fx.reopen()
                mount(fx)
                find("home_scroll").performScrollToNode(hasTestTag("home_repeat_first_aid"))
                assertEquals(reports, savedReports())
                click("home_repeat_first_aid")
                find("mochi_retry_guidance").assertExists()
            }
            completeAndReopen("Desde un lugar seguro conozco el número de emergencia. Describiría la ubicación y el peligro.", 1)
            val focus = com.example.domain.pedagogy.FirstAidFocus.CALL
            find("first_aid_retry_focus").assertTextEquals(focus.prompt)
            click("first_aid_retry_toggle")
            find("first_aid_retry_example").assertTextEquals(focus.example)
            completeAndReopen("Desde un lugar seguro llamaré al número de emergencia. Describiría la ubicación y el peligro.", 2)
            ui.onNodeWithTag("first_aid_retry_focus").assertDoesNotExist()
            ui.onNodeWithTag("first_aid_retry_toggle").assertDoesNotExist()
            ui.onNodeWithTag("first_aid_retry_example").assertDoesNotExist()
        }
    }

    @Test fun firstEverydayPracticeReplacesHomeSuggestionWithScoreAndReview() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            repeat(11) { answer(it) }
            finish()
            click("home_first_practice")
            find("verified_math_start")
            ui.onNodeWithText("${PracticeCourse.PROBLEM_SOLVING.title} con Mochi").assertExists()
            val course = PracticeCourse.PROBLEM_SOLVING
            val repeatTag = "home_repeat_${course.id}"
            fun complete(secondChoice: Int, expected: String) {
                click("kale_pace_picker")
                ui.onNodeWithText("Breve").performClick()
                click("verified_math_start")
                for (option in listOf(1, secondChoice)) {
                    click("verified_choice_$option")
                    click("verified_math_check")
                    click("verified_math_next")
                }
                find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
                find("kale_traditional_result").assertTextContains(expected, substring = true)
                click("kale_finish")
                find("nav_tab_home").performClick()
                val home = find("home_scroll")
                home.performScrollToIndex(0)
                ui.onNodeWithTag("home_first_practice").assertDoesNotExist()
                home.performScrollToNode(hasTestTag(repeatTag))
                find("home_recent_score").assertTextEquals("Aciertos: $expected")
            }
            fun savedAttempts() = runBlocking {
                KianiEducationRepository(fx.db).learning(id).second.count {
                    it.topicId == "verified_${course.id}" && it.userId == id
                }
            }
            complete(2, "1 de 2")
            find(repeatTag).assertTextContains("Repasar ${course.title} con Mochi")
            ui.onNodeWithTag("home_review_date").assertDoesNotExist()
            assertEquals(1, savedAttempts())
            val start = PracticeSchedule.today()
            click(repeatTag)
            complete(0, "2 de 2")
            val prefs = fx.context.getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
            val due = prefs.getLong(PracticeSchedule.dueKey(course, id), 0L)
            assertTrue(due in (start + 1)..(PracticeSchedule.today() + 1))
            find("home_review_date").assertTextEquals(requireNotNull(PracticeSchedule.notice(due, PracticeSchedule.today())))
            assertEquals(2, savedAttempts())
        }
    }

    @Test fun privatePracticeUpdatesHomeAndRecommendsReviewWithoutRestart() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            val prefs = fx.context.getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
            val key = PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE, id)
            prefs.edit().putLong(key, 1L).putInt("$id:level", 2).apply()
            val start = PracticeSchedule.today()
            repeat(11) { answer(it) }
            finish()
            ui.onNodeWithTag("home_first_practice").assertDoesNotExist()
            find("home_scroll").performScrollToNode(hasTestTag("home_topic_search"))
            find("home_topic_search").performTextReplacement("Porcentajes")
            click("home_practice_percent")
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            click("verified_math_start")
            ui.onNodeWithTag("mochi_retry_guidance").assertDoesNotExist()
            // Miss the opening question, then solve the adaptive 25% of 40.
            for (response in listOf("0", "10")) {
                find("verified_math_answer").performScrollTo().performTextReplacement(response)
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            find("kale_traditional_result").assertTextContains("1 de 2", substring = true)
            click("kale_review_example_toggle")
            find("kale_review_example").assertTextContains(PracticeCourse.PERCENTAGE.exampleExplanation, substring = true)
            find("kale_review_example").assertTextContains(PracticeCourse.PERCENTAGE.rule, substring = true)
            click("kale_review_example_toggle")
            ui.onNodeWithTag("kale_review_example").assertDoesNotExist()
            click("kale_finish")
            find("nav_tab_home").performClick()
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_percent"))
            find("home_recent_score").assertTextEquals("Aciertos: 1 de 2")
            find("home_repeat_percent").assertTextContains("Repasar Porcentajes con Mochi")
            val nextDay = prefs.getLong(key, 0L)
            assertTrue(nextDay in (start + 1)..(PracticeSchedule.today() + 1))
            assertEquals(0, prefs.getInt("$id:level", -1))
            find("home_review_date").assertTextEquals(requireNotNull(PracticeSchedule.notice(nextDay, PracticeSchedule.today())))
            find("home_review_now").assertExists()
            val saved = runBlocking { KianiEducationRepository(fx.db).learning(id).second }
            assertEquals(1, saved.count { it.topicId == "verified_percent" && it.userId == id })
            fun openProgressAt(tag: String) {
                find("nav_tab_profile").performClick()
                find("profile_scroll").performScrollToNode(hasTestTag("profile_open_progress"))
                click("profile_open_progress")
                find("progress_scroll").performScrollToNode(hasTestTag(tag))
            }
            openProgressAt("progress_review_percent")
            find("progress_review_reason").assertTextContains("1 de 2", substring = true)
            ui.onNodeWithTag("practice_recovered_percent").assertDoesNotExist()
            find("nav_tab_home").performClick()
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_percent"))
            click("home_repeat_percent")
            find("kale_method_picker").performScrollTo().assertTextContains("Práctica de recuperación")
            find("mochi_retry_guidance").performScrollTo()
                .assertTextContains("Mochi Evaluador · Porcentajes", substring = true)
            assertEquals(nextDay, prefs.getLong(key, 0L))
            click("verified_math_start")
            ui.onNodeWithTag("mochi_retry_guidance").assertDoesNotExist()
            // 25% of 60, then the price after a 15% discount on 120.
            for (response in listOf("15", "102")) {
                find("verified_math_answer").performScrollTo().performTextReplacement(response)
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            find("kale_traditional_result").assertTextContains("2 de 2", substring = true)
            val schedule = find("kale_review_date").fetchSemanticsNode()
                .config[androidx.compose.ui.semantics.SemanticsProperties.Text].single().text
            click("kale_finish")
            find("nav_tab_home").performClick()
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_percent"))
            find("home_recent_score").assertTextEquals("Aciertos: 2 de 2")
            find("home_review_date").assertTextEquals(schedule)
            find("home_previous_score").assertTextEquals("Intento anterior en este tema: 1 de 2")
            find("home_repeat_percent").assertTextContains("Volver a practicar con Mochi")
            unmount()
            fx.reopen()
            mount(fx)
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_percent"))
            click("home_repeat_percent")
            find("mochi_recovered").performScrollTo().assertIsDisplayed()
            click("recovery_toggle")
            fun checkNarration(example: Boolean) {
                ui.onNodeWithText("Escuchar la consigna de Mochi", substring = true).apply {
                    if (example) assertDoesNotExist() else assertExists()
                }
                ui.onNodeWithText("Escuchar el ejemplo de Mochi", substring = true).apply {
                    if (example) assertExists() else assertDoesNotExist()
                }
            }
            checkNarration(false)
            fun draftText() = find("recovery_draft").fetchSemanticsNode()
                .config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text
            for (privateText in listOf("alumno@example.org", "555-010-1234")) {
                find("recovery_draft").performScrollTo().performTextReplacement(privateText)
                click("recovery_check")
                find("recovery_feedback").assertTextContains("Borramos el borrador", substring = true)
                assertEquals("", draftText())
                checkNarration(false)
            }
            val partial = "Primero calculo el descuento."
            find("recovery_draft").performScrollTo().performTextReplacement(partial)
            click("recovery_check")
            find("recovery_feedback").assertTextContains("Revisa tu explicación", substring = true)
            assertEquals(partial, draftText())
            checkNarration(true)
            find("recovery_draft").performScrollTo().performTextReplacement("Con el 25 % pago 60.")
            click("recovery_check")
            find("recovery_feedback").assertTextContains("entre cuatro", substring = true)
            ui.onNodeWithText("Escuchar la pista de Mochi", substring = true).assertExists()
            find("recovery_draft").performScrollTo().performTextReplacement("El 25 % de 80 es 20 y al restarlo quedan 60.")
            ui.onNodeWithTag("recovery_feedback").assertDoesNotExist()
            checkNarration(false)
            click("recovery_check")
            find("recovery_feedback").performScrollTo().assertTextContains("Incluiste las ideas clave", substring = true)
            checkNarration(true)
            click("recovery_toggle")
            ui.onNodeWithTag("recovery_draft").assertDoesNotExist()
            click("recovery_toggle")
            assertEquals("", draftText())
            ui.onNodeWithTag("recovery_feedback").assertDoesNotExist()
            checkNarration(false)
            click("recovery_toggle")
            ui.onNodeWithTag("mochi_retry_guidance").assertDoesNotExist()
            click("verified_math_exit")
            find("nav_tab_home").performClick()
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_percent"))
            find("home_review_date").assertTextEquals(schedule)
            val attempts = runBlocking { KianiEducationRepository(fx.db).learning(id).second }
                .filter { it.topicId == "verified_percent" && it.userId == id }
            assertEquals(listOf(2L, 1L), attempts.map { it.correctCount })
            assertEquals(2, attempts.map { it.id }.distinct().size)
            openProgressAt("progress_review_complete")
            ui.onNodeWithTag("progress_review_percent").assertDoesNotExist()
            find("progress_scroll").performScrollToNode(hasTestTag("practice_recovered_percent"))
            find("practice_recovered_percent").assertIsDisplayed()
            find("practice_progress_percent").assertTextContains("2 de 2 aciertos · 2 intentos", substring = true)
            find("practice_previous_percent").assertTextContains("1 de 2", substring = true)
            find("practice_method_percent").assertTextContains(KaleMethod.RECUPERACION.label, substring = true)
            find("progress_schedule_percent").assertTextEquals(schedule)
            ui.onNodeWithTag("progress_due_percent").assertDoesNotExist()
            find("nav_tab_home").performClick()
            find("home_scroll").assertExists()
            prefs.edit().putLong(key, 1L).apply()
            openProgressAt("progress_due_percent")
            click("progress_due_percent")
            find("lesson_recall").assertTextContains("fracciones", substring = true)
            find("lesson_return").performClick()
            assertEquals(1L, prefs.getLong(key, 0L))
            val after = runBlocking { KianiEducationRepository(fx.db).learning(id).second }
            assertEquals(2, after.count { it.topicId == "verified_percent" })
            val reviewStart = PracticeSchedule.today()
            click("verified_math_start")
            for (response in listOf("14", "102")) {
                find("verified_math_answer").performScrollTo().performTextReplacement(response)
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            find("kale_review_completed").assertTextContains("Porcentajes", substring = true)
            val newDay = prefs.getLong(key, 0L)
            assertTrue(newDay in (reviewStart + 3)..(PracticeSchedule.today() + 3))
            assertEquals(1, prefs.getInt("$id:level", -1))
            val notice = requireNotNull(PracticeSchedule.notice(newDay, PracticeSchedule.today()))
            find("kale_review_date").assertTextEquals(notice)
            click("kale_finish")
            find("nav_tab_home").performClick()
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_percent"))
            find("home_review_date").assertTextEquals(notice)
            openProgressAt("progress_schedule_percent")
            find("progress_schedule_percent").assertTextEquals(notice)
            ui.onNodeWithTag("progress_due_percent").assertDoesNotExist()
            val updated = runBlocking { KianiEducationRepository(fx.db).learning(id).second }
                .filter { it.topicId == "verified_percent" }
            assertEquals(listOf(2L, 2L, 1L), updated.map { it.correctCount })
            assertEquals(attempts.map { it.id }, updated.drop(1).map { it.id })
            assertEquals(3, updated.map { it.id }.distinct().size)
            unmount()
        }
    }

    @Test fun waterComicReturnsToSavedAssessmentWithoutAnotherAttempt() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            repeat(11) { answer(it) }
            finish()
            find("home_scroll").performScrollToNode(hasTestTag("home_topic_search"))
            find("home_topic_search").performTextReplacement("Ciclo del agua")
            click("home_practice_water")
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            click("verified_math_start")
            for (choice in listOf(1, 0)) {
                click("verified_choice_$choice")
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            fun savedAttempt() = runBlocking {
                KianiEducationRepository(fx.db).learning(id).second.single {
                    it.topicId == "verified_water" && it.userId == id
                }.id
            }
            val attempt = savedAttempt()
            click("kale_review_example_toggle")
            click("kale_result_review_ecosystem")
            find("offline_next").performClick()
            find("lesson_return").performClick()
            find("kale_review_example").assertExists()
            find("kale_traditional_result").assertTextContains("1 de 2", substring = true)
            assertEquals(attempt, savedAttempt())
            click("kale_review_manga")
            find("manga_next").performClick()
            ui.onNodeWithText("Viñeta 2 de 3").assertIsDisplayed()
            ui.onNodeWithText("Volver").performClick()
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            find("kale_traditional_result").assertTextContains("1 de 2", substring = true)
            find("kale_review_example").assertExists()
            assertEquals(attempt, savedAttempt())
            click("kale_result_review_water_cycle")
            find("lesson_recall").assertTextContains("charco", substring = true)
            ui.onNodeWithText("En un patio impermeable", substring = true).assertDoesNotExist()
            click("lesson_toggle_hint")
            find("lesson_hint").assertTextContains("energía del Sol", substring = true)
            find("lesson_return").performClick()
            click("kale_result_review_water_cycle")
            find("lesson_hint").assertExists()
            find("offline_next").performClick()
            ui.onNodeWithText("En un patio impermeable", substring = true).assertExists()
            find("lesson_return").performClick()
            find("kale_traditional_result").assertTextContains("1 de 2", substring = true)
            click("kale_finish")
            find("nav_tab_learn").performClick()
            find("learn_scroll").performScrollToNode(hasTestTag("learn_open_practice_library"))
            click("learn_open_practice_library")
            find("practice_library_scroll").performScrollToNode(hasTestTag("offline_lesson_water_cycle"))
            click("offline_lesson_water_cycle")
            find("offline_next").performClick()
            for (choice in listOf(1, 0, 2)) {
                click("offline_option_$choice")
                find("offline_next").performClick()
                find("offline_next").performClick()
            }
            click("lesson_practice_mochi")
            find("verified_math_start")
            unmount()
            fx.reopen()
            fx.db.protectEducationWith(fx.vault)
            assertEquals(attempt, savedAttempt())
            val original = runBlocking { KianiEducationRepository(fx.db).learning(id).second }
                .single { it.id == attempt }
            assertEquals(1L, original.correctCount)
            assertEquals(2L, original.totalCount)
        }
    }

    @Test fun historyPracticeReturnsToSecondPageWithSeparateVerifiedFeedback() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            repeat(11) { answer(it) }
            finish()
            unmount()
            val original = runBlocking {
                val repo = KianiEducationRepository(fx.db)
                repo.addTopics(id, com.example.ui.components.OfflineLearningLibrary.cards.single { it.id == "equations" }.title)
                repeat(9) {
                    repo.recordPractice(id, "history-$it", "equations",
                        com.example.data.model.EvaluationType.QUIZ_LECCION, 0, 3)
                }
                repo.learning(id).second.map { it.id to it.grade }
            }
            fx.reopen()
            mount(fx)
            fun history() {
                find("nav_tab_profile").performClick()
                find("profile_scroll").performScrollToNode(hasTestTag("profile_open_progress"))
                click("profile_open_progress")
                find("progress_scroll").performScrollToNode(hasTestTag("history_next"))
            }
            history()
            click("history_next")
            val attempt = original.last().first
            click("history_practice_$attempt")
            find("verified_math_start")
            ui.onNodeWithText("Ecuaciones con Mochi").assertExists()
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            click("verified_math_start")
            for (response in listOf("6", "-4")) {
                find("verified_math_answer").performScrollTo().performTextReplacement(response)
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            click("verified_math_exit")
            history()
            find("history_practice_$attempt")
            ui.onNodeWithTag("history_feedback_$attempt", useUnmergedTree = true)
                .assertTextContains("2 de 2 aciertos", substring = true)
            val saved = runBlocking { KianiEducationRepository(fx.db).learning(id).second }
            assertEquals(original, saved.filter { it.topicId == "equations" }.map { it.id to it.grade })
        }
    }

    @Test fun progressMovesToNextWeakCourseAfterSuccessfulReview() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            repeat(11) { answer(it) }
            finish()
            unmount()
            runBlocking {
                val repo = KianiEducationRepository(fx.db)
                repo.recordVerified(id, VerifiedPracticeEvidence(
                    PracticeCourse.EQUATIONS, KaleMethod.DOMINIO, 1, 3, java.util.UUID.randomUUID().toString()
                ))
                repo.recordVerified(id, VerifiedPracticeEvidence(
                    PracticeCourse.WATER, KaleMethod.VISUAL, 2, 3, java.util.UUID.randomUUID().toString()
                ))
            }
            fx.reopen()
            mount(fx)
            fun openProgressAt(tag: String) {
                find("nav_tab_profile").performClick()
                find("profile_scroll").performScrollToNode(hasTestTag("profile_open_progress"))
                click("profile_open_progress")
                find("progress_scroll").performScrollToNode(hasTestTag(tag))
            }
            openProgressAt("progress_review_equations")
            find("progress_review_reason").assertTextContains("1 de 3", substring = true)
            click("progress_review_equations")
            find("verified_math_start")
            ui.onNodeWithText("Ecuaciones con Mochi").assertExists()
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            click("verified_math_start")
            // 2x + 4 = 16, then 3x + 5 = -7.
            for (response in listOf("6", "-4")) {
                find("verified_math_answer").performScrollTo().performTextReplacement(response)
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            click("verified_math_exit")
            openProgressAt("progress_review_water")
            find("progress_review_transition").assertTextContains("Ecuaciones", substring = true)
            find("progress_review_reason").assertTextContains("Ciclo del agua acertaste 2 de 3", substring = true)
            ui.onNodeWithTag("progress_review_equations").assertDoesNotExist()
            find("progress_scroll").performScrollToNode(hasTestTag("practice_recovered_equations"))
            find("practice_progress_equations").assertTextContains("2 de 2 aciertos · 2 intentos", substring = true)
            find("practice_previous_equations").assertTextContains("1 de 3", substring = true)
            unmount()
            fx.reopen()
            mount(fx)
            openProgressAt("progress_review_water")
            click("progress_review_water")
            find("verified_math_start")
            ui.onNodeWithText("Ciclo del agua con Mochi").assertExists()
            val prefs = fx.context.getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
            fun due(course: PracticeCourse) = prefs.getLong(PracticeSchedule.dueKey(course, id), 0L)
            val equationsDue = due(PracticeCourse.EQUATIONS)
            check(equationsDue > PracticeSchedule.today())
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            click("verified_math_start")
            for (choice in listOf(0, 2)) {
                click("verified_choice_$choice")
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            click("verified_math_exit")
            openProgressAt("progress_review_complete")
            find("progress_future_reviews").assertTextContains("2 repasos", substring = true)
            ui.onNodeWithTag("progress_review_water").assertDoesNotExist()
            ui.onNodeWithTag("progress_review_transition").assertDoesNotExist()
            find("practice_progress_water").assertTextContains("2 de 2 aciertos · 2 intentos", substring = true)
            val waterDue = due(PracticeCourse.WATER)
            check(waterDue > PracticeSchedule.today())
            unmount()
            fx.reopen()
            mount(fx)
            openProgressAt("progress_review_complete")
            find("progress_schedule_water").assertExists()
            find("progress_schedule_equations").assertExists()
            assertEquals(equationsDue, due(PracticeCourse.EQUATIONS))
            assertEquals(waterDue, due(PracticeCourse.WATER))
            ui.onNodeWithTag("progress_available_reviews").assertDoesNotExist()
            find("nav_tab_home").performClick()
            find("home_scroll").assertExists()
            val yesterday = PracticeSchedule.today() - 1
            prefs.edit().putLong(PracticeSchedule.dueKey(PracticeCourse.WATER, id), yesterday).apply()
            openProgressAt("progress_due_water")
            find("progress_available_reviews").assertTextContains("un repaso programado", substring = true)
            find("progress_future_reviews").assertTextContains("un repaso programado", substring = true)
            ui.onNodeWithTag("progress_due_equations").assertDoesNotExist()
            click("progress_due_water")
            find("lesson_recall").assertTextContains("energía", substring = true)
            find("lesson_return").performClick()
            find("verified_math_start")
            ui.onNodeWithText("Ciclo del agua con Mochi").assertExists()
            assertEquals(yesterday, due(PracticeCourse.WATER))
            assertEquals(equationsDue, due(PracticeCourse.EQUATIONS))
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            val reviewDay = PracticeSchedule.today()
            click("verified_math_start")
            // Miss condensation, then identify evaporation in the support question.
            repeat(2) {
                click("verified_choice_0")
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            click("verified_math_exit")
            openProgressAt("progress_review_water")
            find("progress_review_reason").assertTextContains("Ciclo del agua acertaste 1 de 2", substring = true)
            find("progress_review_tomorrow").assertTextContains("mañana", substring = true)
            ui.onNodeWithTag("progress_due_water").assertDoesNotExist()
            ui.onNodeWithTag("progress_review_complete").assertDoesNotExist()
            find("practice_progress_water").assertTextContains("3 intentos", substring = true)
            find("practice_previous_water").assertTextContains("2 de 2", substring = true)
            assertEquals(reviewDay + 1, due(PracticeCourse.WATER))
            assertEquals(equationsDue, due(PracticeCourse.EQUATIONS))
            click("progress_review_water")
            find("verified_math_start")
            ui.onNodeWithTag("lesson_recall").assertDoesNotExist()
            click("kale_pace_picker")
            ui.onNodeWithText("Breve").performClick()
            click("verified_math_start")
            for (choice in listOf(0, 2)) {
                click("verified_choice_$choice")
                click("verified_math_check")
                click("verified_math_next")
            }
            find("kale_evidence_saved").performScrollTo().assertIsDisplayed()
            click("verified_math_exit")
            unmount()
            fx.reopen()
            mount(fx)
            openProgressAt("practice_recovered_water")
            find("practice_recovered_water").assertTextContains("Mañana", substring = true)
            find("practice_progress_water").assertTextContains("2 de 2 aciertos · 4 intentos", substring = true)
            find("practice_previous_water").assertTextContains("1 de 2", substring = true)
            find("progress_future_reviews").assertTextContains("2 repasos", substring = true)
            ui.onNodeWithTag("progress_review_water").assertDoesNotExist()
            ui.onNodeWithTag("progress_due_water").assertDoesNotExist()
            assertEquals(reviewDay + 1, due(PracticeCourse.WATER))
            assertEquals(equationsDue, due(PracticeCourse.EQUATIONS))
            unmount()
        }
    }

    @Test fun privateHomeSearchOpensMatchingPracticeWithConfirmedProfile() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            repeat(11) { answer(it) }
            finish()
            find("home_scroll").performScrollToNode(hasTestTag("home_topic_search"))
            find("home_topic_search").performTextReplacement("  ECUACIONES  ")
            ui.onNodeWithTag("home_practice_water").assertDoesNotExist()
            click("home_practice_equations")
            click("kale_review_equations")
            find("offline_next").performClick()
            find("lesson_return").performClick()
            find("verified_math_start")
            ui.onNodeWithText("Ecuaciones con Mochi").assertExists()
            click("verified_math_exit")
            find("learn_scroll").performScrollToNode(hasTestTag("learn_open_practice_library"))
            click("learn_open_practice_library")
            find("practice_library_scroll").performScrollToNode(hasTestTag("offline_lesson_fractions"))
            click("offline_lesson_fractions")
            find("offline_next").performClick()
            repeat(3) {
                click("offline_option_0")
                find("offline_next").performClick()
                find("offline_next").performClick()
            }
            click("lesson_practice_mochi")
            find("verified_math_start")
            ui.onNodeWithText("Porcentajes con Mochi").assertExists()
            click("verified_math_exit")
            find("learn_scroll").assertIsDisplayed()
            unmount()
            runBlocking {
                val repo = KianiEducationRepository(fx.db)
                repo.recordVerified(id, VerifiedPracticeEvidence(
                    PracticeCourse.EQUATIONS, KaleMethod.DOMINIO, 1, 3, java.util.UUID.randomUUID().toString()
                ))
                repo.recordVerified(id, VerifiedPracticeEvidence(
                    PracticeCourse.WATER, KaleMethod.VISUAL, 2, 3, java.util.UUID.randomUUID().toString()
                ))
            }
            fx.reopen()
            mount(fx)
            find("nav_tab_profile").performClick()
            find("profile_scroll").performScrollToNode(hasTestTag("profile_open_progress"))
            click("profile_open_progress")
            find("progress_scroll").performScrollToNode(hasTestTag("progress_review_equations"))
            ui.onNodeWithTag("progress_review_water").assertDoesNotExist()
            click("progress_review_equations")
            find("verified_math_start")
            ui.onNodeWithText("Ecuaciones con Mochi").assertExists()
            click("verified_math_exit")
            unmount()
            fx.reopen()
            fx.context.getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
                .edit()
                .putLong(PracticeSchedule.dueKey(PracticeCourse.FIRST_AID, id), 1L)
                .putLong(PracticeSchedule.dueKey(PracticeCourse.WATER, id), 2L)
                .putLong(PracticeSchedule.dueKey(PracticeCourse.EQUATIONS, id), 3L)
                .apply()
            mount(fx)
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_water"))
            find("home_recent_score").assertTextEquals("Aciertos: 2 de 3")
            find("home_scroll").performScrollToNode(hasTestTag("home_review_equations"))
            find("home_scroll").performScrollToNode(hasTestTag("home_due_water"))
            find("home_due_water").assertIsDisplayed()
            find("home_scroll").performScrollToNode(hasTestTag("home_due_water_cycle"))
            click("home_due_water_cycle")
            find("lesson_recall").assertTextContains("charco", substring = true)
            click("lesson_toggle_hint")
            find("lesson_return").performClick()
            click("home_due_water_cycle")
            find("lesson_hint").assertTextContains("energía del Sol", substring = true)
            find("lesson_return").performClick()
            find("home_scroll").performScrollToNode(hasTestTag("home_due_water"))
            find("home_due_water").assertTextContains("ecosistema", substring = true)
            find("home_scroll").performScrollToNode(hasTestTag("home_due_equations"))
            find("home_due_equations").assertIsDisplayed()
            find("home_scroll").performScrollToNode(hasTestTag("home_due_first_aid"))
            find("home_due_first_aid").assertIsDisplayed()
            find("home_scroll").performScrollToNode(hasTestTag("home_review_equations"))
            find("home_scroll").performScrollToNode(hasTestTag("home_reinforce_equations"))
            click("home_reinforce_equations")
            click("narration_speed")
            find("narration_speed").assertTextEquals("1,15×")
            find("offline_next").performClick()
            find("offline_option_0").assertExists()
            find("lesson_return").performClick()
            find("home_review_score").assertTextEquals("En tu último intento acertaste 1 de 3.")
            click("home_reinforce_equations")
            find("offline_option_0").assertExists()
            ui.onNodeWithTag("lesson_practice_mochi").assertDoesNotExist()
            for (choice in listOf(1, 2, 1)) {
                click("offline_option_$choice")
                find("offline_next").performClick()
                find("offline_next").performClick()
            }
            click("lesson_practice_mochi")
            find("verified_math_start")
            ui.onNodeWithText("Ecuaciones con Mochi").assertExists()
            val history = runBlocking { KianiEducationRepository(fx.db).learning(id).second }
            assertEquals(1, history.count { it.topicId == "verified_equations" })
            click("verified_math_exit")
            find("learn_scroll").performScrollToNode(hasTestTag("learn_open_practice_library"))
            click("learn_open_practice_library")
            find("practice_library_scroll").performScrollToNode(hasTestTag("offline_lesson_equations"))
            find("offline_lesson_equations").assertTextContains("Mochi recomienda este repaso", substring = true)
            click("offline_lesson_equations")
            find("narration_speed").assertTextEquals("1,15×")
            ui.onNodeWithText("Volver").performClick()
            find("practice_library_scroll").assertExists()
            ui.onNodeWithText("Volver").performClick()
            find("nav_tab_home").performClick()
            ui.onNodeWithTag("lesson_return").assertDoesNotExist()
            ui.onNodeWithTag("lesson_practice_mochi").assertDoesNotExist()
            val resume = "home_resume_lesson_equations"
            find("home_scroll").performScrollToNode(hasTestTag(resume))
            click(resume)
            click("lesson_teacher_review")
            find("lesson_teacher_step").assertTextContains("Mochi Profesor", substring = true)
            find("lesson_return").performClick()
            find("nav_tab_learn").performClick()
            find("learn_scroll")
            find("nav_tab_home").performClick()
            find("home_scroll").performScrollToNode(hasTestTag(resume))
            find(resume).assertTextContains("Continuar con Mochi Profesor · Reto 1 de 1", substring = true)
            click(resume)
            find("lesson_teacher_step").assertExists()
            click("offline_option_0")
            repeat(2) { find("offline_next").performClick() }
            find("lesson_initial_result").assertTextEquals(
                "En la primera ronda acertaste 2 de 3. El repaso no cambia tu nota ni tus Koins.")
            ui.onNodeWithText("1 de 1 respuestas correctas").assertExists()
            find("lesson_retry_progress").assertExists()
            find("offline_next").performClick()
            find("home_scroll")
            ui.onNodeWithTag(resume).assertDoesNotExist()
            val afterReview = runBlocking { KianiEducationRepository(fx.db).learning(id).second }
            assertEquals(history.filter { it.topicId == "verified_equations" },
                afterReview.filter { it.topicId == "verified_equations" })
            find("home_scroll").performScrollToNode(hasTestTag("home_repeat_water"))
            click("home_repeat_water")
            find("verified_math_start")
            ui.onNodeWithTag("lesson_recall").assertDoesNotExist()
            click("verified_math_exit")
            find("nav_tab_home").performClick()
            find("home_scroll").performScrollToNode(hasTestTag("home_due_water"))
            click("home_due_water")
            find("lesson_recall").assertTextContains("energía", substring = true)
            find("lesson_return").performClick()
            find("verified_math_start")
            ui.onNodeWithText("Ciclo del agua con Mochi").assertExists()
            click("verified_math_exit")
            find("learn_scroll").performScrollToNode(hasTestTag("learn_due_water_cycle"))
            find("learn_due_water").assertTextContains("ecosistema", substring = true)
            click("learn_due_water_cycle")
            find("lesson_recall").assertTextContains("charco", substring = true)
            find("lesson_return").performClick()
            find("verified_math_start")
            val schedule = fx.context.getSharedPreferences(PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
            assertEquals(2L, schedule.getLong(PracticeSchedule.dueKey(PracticeCourse.WATER, id), 0L))
            unmount()
        }
    }

    @Test fun waterLibraryCorrectsOnlyCondensationAndReturnsWithoutGrading() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            repeat(11) { answer(it) }
            finish()
            find("nav_tab_learn").performClick()
            find("learn_scroll").performScrollToNode(hasTestTag("learn_open_practice_library"))
            click("learn_open_practice_library")
            find("practice_library_scroll").performScrollToNode(hasTestTag("offline_lesson_water_cycle"))
            click("offline_lesson_water_cycle")
            find("offline_next").performClick()
            fun respond(choice: Int) {
                click("offline_option_$choice")
                find("offline_next").performClick()
                find("offline_next").performClick()
            }
            respond(1)
            respond(1)
            respond(2)
            click("lesson_retry_missed")
            find("offline_option_0").assertTextContains("Condensación", substring = true)
            respond(0)
            find("lesson_retry_progress").assertTextContains("3 de 3", substring = true)
            ui.onNodeWithTag("lesson_retry_missed").assertDoesNotExist()
            click("lesson_practice_mochi")
            find("verified_math_start").performScrollTo().assertIsDisplayed()
            ui.onNodeWithText("${PracticeCourse.WATER.title} con Mochi").assertExists()
            val history = runBlocking { KianiEducationRepository(fx.db).learning(id).second }
            assertTrue(history.none { it.topicId == "verified_water" })
            unmount()
        }
    }

    @Test fun waterReaderUsesNewVoicePreferenceFromHomeAfterRetake() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            begin()
            repeat(11) { answer(it) }
            finish()
            fun openWater(format: String) {
                find("nav_tab_home").performClick()
                find("home_scroll").performScrollToNode(hasTestTag("home_topic_search"))
                find("home_topic_search").performTextReplacement("Ciclo del agua")
                click("home_practice_water")
                find("kale_media_recommendation").performScrollTo().assertTextContains(format, substring = true)
            }
            openWater("Manga visual")
            click("verified_math_exit")
            openProfile()
            click("repeat")
            answer(0, preference = 2)
            for (step in 1..10) answer(step)
            finish()
            openWater("Voz y audio")
            click("kale_review_water_cycle")
            ui.onNodeWithText("En un patio impermeable", substring = true).assertExists()
            val waterVoice = find("narration_control").getUnclippedBoundsInRoot().top
            assertTrue(waterVoice < ui.onNodeWithText("El concepto").getUnclippedBoundsInRoot().top)
            find("lesson_return").performClick()
            click("kale_review_ecosystem")
            val voice = find("narration_control").getUnclippedBoundsInRoot().top
            val concept = ui.onNodeWithText("El concepto").getUnclippedBoundsInRoot().top
            assertTrue(voice < concept)
            find("lesson_return").performClick()
            find("kale_media_recommendation").assertTextContains("Voz y audio", substring = true)
            unmount()
        }
    }

    @Test fun registerFinishVisitHomeAndResumeVoluntaryRetake() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            repeat(11) { answer(it) }
            finish()
            val first = requireNotNull(read(fx, id).current)
            assertFalse(requireNotNull(model.dashboard.value?.profile).testCompleted)
            assertNotNull(model.dashboard.value?.pet)
            assertNull(runBlocking { fx.db.records().get(id, "diagnostic", "analysis") })
            find("nav_tab_profile").performClick()
            find("profile_scroll").performScrollToNode(hasTestTag("profile_sign_out_button"))
            find("profile_sign_out_button").assertTextContains("Volver a la bienvenida")
            ui.onNodeWithText("cuenta de Google", substring = true).assertDoesNotExist()
            ui.onNodeWithText("Cerrar sesión").assertDoesNotExist()
            click("profile_sign_out_button")
            click("begin_local")
            find("nav_tab_home").assertIsDisplayed()
            assertEquals(id, model.dashboard.value?.profile?.userId)
            assertEquals(first.checkpoint, read(fx, id).current?.checkpoint)
            find("nav_tab_pet").performClick()
            find("mystery_egg_tap_target")
            ui.onNodeWithTag("receive_mystery_egg_button").assertDoesNotExist()
            openProfile()
            click("repeat")
            answer(0)
            find("saved-steps").assertTextEquals("1 actividad guardada")
            ui.runOnIdle { back.onBackPressed() }
            click("exit")
            find("nav_tab_home").assertIsDisplayed()
            val paused = read(fx, id)
            assertTrue(paused.revision > first.binding.revision)
            assertEquals(first.checkpoint, paused.current?.checkpoint)
            assertNotNull(paused.draft)
            openProfile()
            click("resume")
            for (step in 1..10) answer(step)
            finish()
            val next = read(fx, id)
            assertEquals(first.checkpoint, next.previous?.checkpoint)
            assertEquals(ProfileSlot.PREVIOUS, next.previous?.binding?.slot)
            assertEquals(first.binding.attempt + 1, next.current?.binding?.attempt)
            assertNotNull(next.current)
            assertNull(next.draft)
            unmount()
        }
    }

    @Test fun firstExitCannotSkipDiagnosisAndRestoredDraftSurvivesKeyChangeAndReopen() {
        val dir = Files.createTempDirectory("kiani-integrated").toFile()
        try {
            ProfileRoomFixture().use { fx ->
                host(fx)
                mount(fx)
                val id = begin()
                answer(0)
                find("saved-steps")
                click("pause")
                click("exit")
                click("begin_local")
                click("resume")
                answer(1)
                find("saved-steps").assertTextEquals("2 actividades guardadas")
                unmount()
                assertTrue(runBlocking { KianiAutoBackup(dir, KianiRoomSyncStore(fx.db, fx.vault)).prepare() })
                ProfileRoomFixture(31).use { target ->
                    mount(target, dir)
                    click("resume")
                    assertEquals(id, model.dashboard.value?.profile?.userId)
                    for (step in 2..10) answer(step)
                    finish()
                    unmount()
                    target.reopen()
                    mount(target)
                    find("nav_tab_home").assertIsDisplayed()
                    ui.onNodeWithTag("start").assertDoesNotExist()
                    assertNotNull(read(target, id).current)
                    unmount()
                }
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test fun incompatibleProfileCannotBeOverwrittenByRetryOrRegistration() {
        ProfileRoomFixture().use { fx ->
            host(fx)
            mount(fx)
            val id = begin()
            answer(0)
            find("saved-steps")
            unmount()
            val altered = runBlocking {
                val dao = fx.db.records()
                val row = dao.snapshot(id).single { it.category == RoomProfileStore.CATEGORY }
                assertEquals(1, dao.update(id, row.category, row.recordId, "invalid", row.revision))
                requireNotNull(dao.get(id, row.category, row.recordId))
            }
            fx.reopen()
            mount(fx)
            click("retry_profile")
            find("profile_hold")
            ui.onNodeWithTag("local_register").assertDoesNotExist()
            ui.onNodeWithTag("start").assertDoesNotExist()
            ui.onNodeWithTag("nav_tab_home").assertDoesNotExist()
            assertEquals(altered, runBlocking { fx.db.records().get(id, altered.category, altered.recordId) })
            unmount()
        }
    }

    @Test fun switchingGradeIsolatesResultsAndKeepsTheSamePet() {
        ProfileRoomFixture().use { fx ->
            val id = runBlocking {
                val id = KianiEducationRepository(fx.db).register("Estudiante", "primaria")
                val lease = ProfileLease(ProfileOwner(id, "student", "primaria"))
                val session = ProfileSession(lease, RoomProfileStore(fx.db, fx.protection) { lease })
                    .settled().act(ProfileEvent.Command.START)
                repeat(11) { session.answer(); session.settled() }
                session.act(ProfileEvent.Command.FINISH).detach()
                id
            }
            host(fx)
            mount(fx)
            find("nav_tab_home")
            val first = read(fx, id)
            val pet = requireNotNull(model.dashboard.value?.pet)
            await { !model.busy.value }
            ui.runOnIdle { model.settings("Estudiante", "secundaria", 2, 3.0) }
            find("start")
            assertEquals("secundaria", (navigation.route.value as ProfileRoute.Diagnostic).session.grade)
            ui.onNodeWithTag("section-0").assertDoesNotExist()
            await { !model.busy.value }
            ui.runOnIdle { model.settings("Estudiante", "primaria", 2, 3.0) }
            find("nav_tab_home")
            assertEquals(first, read(fx, id))
            assertEquals(pet, model.dashboard.value?.pet)
            unmount()
        }
    }

    @Test fun pendingClassicAnswersTakePriorityAndNewAttemptNeverDeletesClassicResult() {
        ProfileRoomFixture().use { fx ->
            val repo = KianiEducationRepository(fx.db)
            val id = runBlocking {
                val id = repo.register("Estudiante", "primaria")
                val q = (LegacyDiagnostic.resume("primaria", emptyList()) as LegacyDiagnostic.State.Continue).question
                val o = q.options.first()
                repo.saveAnswers(id, listOf(DiagnosticAnswerRecord(0, q.categoryLabel, q.questionText,
                    o.text, o.approachTag, o.correctForMiniTask)))
                id
            }
            host(fx)
            mount(fx)
            fun awaitClassicStep(count: Int) {
                await {
                    val state = model.diagnostic.value
                    check(state.error == null) { "Error de diagnóstico al recuperar $count respuestas" }
                    navigation.route.value == ProfileRoute.Classic && !state.loading &&
                        !state.analyzing && state.currentQuestion?.stepIndex == count
                }
                assertEquals(count, model.diagnostic.value.answers.size)
            }
            awaitClassicStep(1)
            val checkpoint = runBlocking { repo.loadAnswers(id) }
            assertEquals(checkpoint, model.diagnostic.value.answers)
            val sql = fx.db.openHelper.writableDatabase
            sql.execSQL("""CREATE TRIGGER reject_answer BEFORE UPDATE ON kiani_records
                WHEN NEW.category = 'diagnostic' AND NEW.recordId = 'checkpoint'
                BEGIN SELECT RAISE(ABORT, 'test write failure'); END""")
            val option = requireNotNull(model.diagnostic.value.currentQuestion).options.first()
            try {
                ui.runOnIdle {
                    model.submit(option)
                    model.submit(option)
                }
                find("diagnostic_retry_button")
                assertEquals(option, model.diagnostic.value.pendingOption)
                assertEquals(checkpoint, runBlocking { repo.loadAnswers(id) })
            } finally {
                sql.execSQL("DROP TRIGGER reject_answer")
            }
            click("diagnostic_retry_button")
            awaitClassicStep(2)
            assertTrue(model.diagnostic.value.pendingOption == null)
            assertEquals(option.text, model.diagnostic.value.answers.last().selectedOptionText)
            val saved = runBlocking { repo.loadAnswers(id) }
            assertEquals(checkpoint, saved.take(1))
            assertEquals(model.diagnostic.value.answers, saved)
            unmount()
            fx.reopen()
            mount(fx)
            awaitClassicStep(2)
            assertEquals(saved, model.diagnostic.value.answers)
            val reopened = fx.db.openHelper.writableDatabase
            reopened.execSQL("""CREATE TRIGGER reject_analysis AFTER INSERT ON kiani_records
                WHEN NEW.category = 'diagnostic' AND NEW.recordId = 'analysis'
                BEGIN SELECT RAISE(ABORT, 'test analysis failure'); END""")
            val finalAnswers = try {
                for (size in 2 until 12) {
                    ui.runOnIdle { model.submit(requireNotNull(model.diagnostic.value.currentQuestion).options.first()) }
                    await {
                        val state = model.diagnostic.value
                        !state.loading && !state.analyzing && (state.error != null ||
                            state.currentQuestion?.stepIndex == size + 1)
                    }
                    if (model.diagnostic.value.error != null) break
                }
                find("diagnostic_retry_button")
                val failed = model.diagnostic.value
                assertTrue(failed.error.orEmpty().contains("sin repetir las preguntas"))
                assertTrue(failed.pendingOption == null && failed.completedAnalysis == null)
                runBlocking {
                    assertEquals(failed.answers, KianiEducationRepository(fx.db).loadAnswers(id))
                    assertTrue(fx.db.records().get(id, "diagnostic", "analysis") == null)
                    assertTrue(!KianiEducationRepository(fx.db).dashboard(id).first.testCompleted)
                }
                failed.answers
            } finally {
                reopened.execSQL("DROP TRIGGER reject_analysis")
            }
            fx.vault.rejectAnalysisRead = true
            val committed = try {
                click("diagnostic_retry_button")
                await { model.diagnostic.value.savedAnalysisAwaitingRefresh != null }
                assertTrue(model.diagnostic.value.error.orEmpty().contains("ya está guardado"))
                assertEquals(finalAnswers, model.diagnostic.value.answers)
                runBlocking {
                    assertTrue(KianiEducationRepository(fx.db).loadAnswers(id).isEmpty())
                    requireNotNull(fx.db.records().get(id, "diagnostic", "analysis"))
                }
            } finally {
                fx.vault.rejectAnalysisRead = false
            }
            click("diagnostic_retry_button")
            await { model.diagnostic.value.completedAnalysis != null }
            assertEquals(committed, runBlocking { fx.db.records().get(id, "diagnostic", "analysis") })
            assertEquals(finalAnswers, model.diagnostic.value.answers)
            assertNotNull(model.diagnostic.value.completedAnalysis)
            await { navigation.route.value == ProfileRoute.Home }
            assertTrue(runBlocking { KianiEducationRepository(fx.db).loadAnswers(id).isEmpty() })
            find("nav_tab_home")
            val before = runBlocking { requireNotNull(fx.db.records().get(id, "diagnostic", "analysis")) }
            openProfile()
            click("start")
            repeat(11) { answer(it) }
            finish()
            assertEquals(before, runBlocking { fx.db.records().get(id, "diagnostic", "analysis") })
            assertTrue(requireNotNull(model.dashboard.value?.profile).testCompleted)
            assertNotNull(read(fx, id).current)
            unmount()
        }
    }
}
