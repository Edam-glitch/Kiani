package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.DisposableEffect
import android.os.Looper
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.test.assertTextContains
import com.example.ui.screens.ProgressScreen
import com.example.ui.pedagogy.profile.ProfileOwner
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.KaleMethod
import kotlinx.coroutines.runBlocking
import org.robolectric.Shadows.shadowOf
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiEducationRepository
import com.example.data.preferences.AccessibilityPreferences
import com.example.ui.viewmodel.LocalMentiViewModel
import androidx.lifecycle.ViewModelStore
import com.example.ClassicEntry
import com.example.entryStep
import com.example.data.model.StudentProfile
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.MentiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class RegistrationUiTest {
    @get:Rule val compose = createComposeRule()

    @Config(qualifiers = "w640dp-h360dp-land")
    @Test fun enlargedOfflineNoticeScrollsInShortLandscapeWindow() {
        var online by mutableStateOf(false)
        compose.setContent {
            MentiTheme(AccessibilitySettings(fontScale = 1.35f, highContrast = true)) {
                Box(Modifier.height(168.dp)) {
                    com.example.KianiOnlineGate(online) {
                        androidx.compose.material3.Text("Práctica disponible")
                    }
                }
            }
        }
        compose.onNodeWithText("Necesitas Internet").assertIsDisplayed()
        compose.onNodeWithText("Para volver a escuchar", substring = true)
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Práctica disponible").assertDoesNotExist()
        compose.onNodeWithText("Necesitas Internet").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { online = true }
        compose.onNodeWithTag("kiani_online_gate").assertDoesNotExist()
        compose.onNodeWithText("Práctica disponible").assertIsDisplayed()
    }

    @Test fun privateEntryRequiresInternetAndAdultConfirmationBeforeOpeningProfile() {
        val online = mutableStateOf<Boolean?>(null)
        val prefs = AccessibilityPreferences(ApplicationProvider.getApplicationContext<Context>())
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                com.example.KianiOnlineGate(online.value) {
                    com.example.PrivateEntry(AccessibilitySettings(), prefs)
                }
            }
        }
        compose.onNodeWithTag("private_adult").assertDoesNotExist()
        compose.runOnIdle { online.value = true }
        compose.onNodeWithTag("private_adult").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("google_sign_in_button").assertDoesNotExist()
        compose.onNodeWithTag("kiani_registration_form").assertDoesNotExist()
        compose.runOnIdle { online.value = false }
        compose.onNodeWithTag("private_adult").assertDoesNotExist()
        compose.onNodeWithText("Necesitas Internet").assertIsDisplayed()
    }

    @Test fun onlineLoginHasNoIndependentAccessOption() {
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                AuthScreen(onAuthSuccess = {})
            }
        }
        compose.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("begin_local").assertDoesNotExist()
        compose.onNodeWithTag("recover_kiani").assertDoesNotExist()
        compose.onNodeWithTag("legacy_access").assertDoesNotExist()
    }

    @Test fun internetLossBlocksAppAndReconnectRestoresIt() {
        val online = mutableStateOf<Boolean?>(false)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                com.example.KianiOnlineGate(online.value) {
                    androidx.compose.material3.Text("Contenido de Kiani")
                }
            }
        }
        compose.onNodeWithText("Necesitas Internet").assertIsDisplayed()
        compose.onNodeWithText("Contenido de Kiani").assertDoesNotExist()
        compose.runOnIdle { online.value = true }
        compose.onNodeWithText("Contenido de Kiani").assertIsDisplayed()
        compose.runOnIdle { online.value = false }
        compose.onNodeWithText("Contenido de Kiani").assertDoesNotExist()
        compose.onNodeWithText("Necesitas Internet").assertIsDisplayed()
    }

    @Test fun solvingEquationsOnScreenUnlocksColorsAfterReturningToMochi() {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        val repo = KianiEducationRepository(db)
        val store = ViewModelStore()
        try {
            val id = runBlocking {
                val account = repo.register("Luz", "primaria")
                repo.saveDiagnostic(account, com.example.data.model.LearningProfileAnalysis(
                    "experiencial", emptyList(), emptyMap(), emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(account, "Mochi")
                repo.addTopics(account, "Ecuaciones de primer grado, El ciclo del agua")
                account
            }
            val owner = ProfileOwner(id, "student", "primaria")
            val model = compose.runOnIdle { LocalMentiViewModel(repo).also { store.put("local", it) } }
            compose.waitUntil(30000) {
                shadowOf(Looper.getMainLooper()).idle()
                model.dashboard.value?.pet != null && !model.busy.value
            }
            runBlocking {
                model.recordVerifiedPractice(owner, PracticeCourse.WATER, KaleMethod.DOMINIO, 3, 3,
                    "00000000-0000-4000-8000-000000000001").getOrThrow()
            }
            val practicing = mutableStateOf(true)
            compose.setContent {
                val data by model.dashboard.collectAsState()
                MentiTheme(accessibility = AccessibilitySettings()) {
                    if (practicing.value) {
                        VerifiedMathPractice(id, com.example.domain.pedagogy.PedagogicalStrategy.CONSTRUCTIVISMO,
                            data?.pet, { practicing.value = false }, PracticeCourse.EQUATIONS,
                            onRecordEvidence = { course, method, correct, total, attempt ->
                                model.recordVerifiedPractice(owner, course, method, correct, total, attempt)
                            })
                    } else {
                        data?.let { com.example.ui.screens.PetWorldScreen(it, { _, _ -> }, {}, {}, {}, {}) }
                    }
                }
            }
            fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
            click("verified_math_start")
            for ((field, answer) in listOf("verified_math_answer" to "6", "verified_math_answer" to "-4",
                "verified_open_answer" to "Resto tres a ambos lados y mantengo la igualdad.")) {
                compose.onNodeWithTag(field).performScrollTo().performTextInput(answer)
                click("verified_math_check")
                click("verified_math_next")
            }
            compose.waitUntil(30000) {
                shadowOf(Looper.getMainLooper()).idle()
                model.dashboard.value?.evaluations?.size == 2
            }
            compose.onNodeWithTag("kale_evidence_saved").assertExists()
            click("verified_math_exit")
            click("pet_room_sala_juegos")
            compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
            compose.onNodeWithTag("arcade_learning_progress").assertTextContains("Clases completadas: 2 · Nivel 1")
            compose.onNodeWithTag("arcade_color_sort").assertIsEnabled()
            assertEquals(0L, model.dashboard.value?.profile?.eduCoins)
        } finally {
            compose.runOnIdle { store.clear() }
            db.close()
        }
    }

    @Test fun verifiedLessonsRefreshTheOpenArcadeWithoutRestarting() {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        val repo = KianiEducationRepository(db)
        val store = ViewModelStore()
        try {
            val id = runBlocking {
                val account = repo.register("Luz", "primaria")
                repo.saveDiagnostic(account, com.example.data.model.LearningProfileAnalysis(
                    "experiencial", emptyList(), emptyMap(), emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(account, "Mochi")
                repo.addTopics(account, "Ecuaciones de primer grado, El ciclo del agua")
                account
            }
            val owner = ProfileOwner(id, "student", "primaria")
            val model = compose.runOnIdle { LocalMentiViewModel(repo).also { store.put("local", it) } }
            compose.waitUntil(30000) {
                shadowOf(Looper.getMainLooper()).idle()
                model.dashboard.value?.pet != null && !model.busy.value
            }
            compose.setContent {
                val data by model.dashboard.collectAsState()
                data?.let { com.example.ui.screens.PetWorldScreen(it, { _, _ -> }, {}, {}, {}, {}) }
            }
            compose.onNodeWithTag("pet_room_sala_juegos").performScrollTo().performClick()
            compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
            fun verify(count: Int) {
                compose.onNodeWithTag("arcade_learning_progress")
                    .assertTextContains("Clases completadas: $count · Nivel 1")
                val colors = compose.onNodeWithTag("arcade_color_sort")
                if (count < 2) colors.assertIsNotEnabled() else colors.assertIsEnabled()
            }
            fun save(course: PracticeCourse, score: Int, number: Int) = runBlocking {
                model.recordVerifiedPractice(owner, course, KaleMethod.DOMINIO, score, 3,
                    "00000000-0000-4000-8000-00000000000$number").getOrThrow()
            }
            verify(0)
            save(PracticeCourse.EQUATIONS, 3, 1)
            verify(1)
            save(PracticeCourse.WATER, 0, 2)
            verify(1)
            save(PracticeCourse.WATER, 3, 3)
            verify(2)
            assertEquals(0L, model.dashboard.value?.profile?.eduCoins)
        } finally {
            compose.runOnIdle { store.clear() }
            db.close()
        }
    }

    @Test fun latePracticeCannotWriteIntoNewLevel() {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        val repo = KianiEducationRepository(db)
        val store = ViewModelStore()
        try {
            val id = runBlocking { repo.register("Luz", "primaria") }
            val original = ProfileOwner(id, "student", "primaria")
            val model = compose.runOnIdle { LocalMentiViewModel(repo).also { store.put("local", it) } }
            fun awaitGrade(grade: String) = compose.waitUntil(30000) {
                shadowOf(Looper.getMainLooper()).idle()
                model.dashboard.value?.profile?.grade == grade && !model.busy.value
            }
            awaitGrade(original.grade)
            compose.runOnIdle { model.settings("Luz", "secundaria", 2, 3.0) }
            awaitGrade("secundaria")
            runBlocking {
                val late = model.recordVerifiedPractice(original, PracticeCourse.PERCENTAGE,
                    KaleMethod.DOMINIO, 3, 3, "00000000-0000-4000-8000-000000000001")
                org.junit.Assert.assertTrue(late.exceptionOrNull() is IllegalStateException)
                assertEquals(0, repo.learning(id).second.size)
            }
            compose.setContent {
                val data by model.dashboard.collectAsState()
                MentiTheme(accessibility = AccessibilitySettings()) {
                    data?.let { ProgressScreen(it, onOpenPractice = {}) }
                }
            }
            val resultTag = "practice_progress_percent"
            fun checkProgress() {
                compose.onNodeWithTag("progress_scroll").performScrollToNode(hasTestTag(resultTag))
                compose.onNodeWithTag(resultTag).assertTextContains("Último resultado: 2 de 3 aciertos · 1 intento")
            }
            runBlocking {
                model.recordVerifiedPractice(original.copy(grade = "secundaria"), PracticeCourse.PERCENTAGE,
                    KaleMethod.DOMINIO, 2, 3, "00000000-0000-4000-8000-000000000002").getOrThrow()
            }
            checkProgress()
            compose.runOnIdle { model.settings("Luz", original.grade, 2, 3.0) }
            awaitGrade(original.grade)
            assertEquals(0, runBlocking { repo.learning(id).second.size })
            compose.onNodeWithTag(resultTag).assertDoesNotExist()
            compose.runOnIdle { model.settings("Luz", "secundaria", 2, 3.0) }
            awaitGrade("secundaria")
            checkProgress()
        } finally {
            compose.runOnIdle { store.clear() }
            db.close()
        }
    }

    @Test fun copyKeyFromExistingProfileUsesSensitiveClipboardAndPreservesRoom() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,KianiDatabase::class.java).build()
        val id=kotlinx.coroutines.runBlocking{KianiEducationRepository(db).register("Luz Ágil","primaria")}
        var model:LocalMentiViewModel?=null
        val clipboard=context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        try {
            compose.setContent {
                val owner=remember{ViewModelStore()}
                val m=remember{LocalMentiViewModel(KianiEducationRepository(db),portableStore=
                    com.example.data.sync.KianiRoomSyncStore(db,com.example.data.sync.KeystoreSyncVault())).also{owner.put("local",it);model=it}}
                DisposableEffect(owner){onDispose{owner.clear()}}
                MentiTheme(accessibility=AccessibilitySettings()){
                    com.example.KianiSyncPanel(m,hasProfile=true,onClose={})
                }
            }
            compose.waitUntil(30000){shadowOf(Looper.getMainLooper()).idle();model?.dashboard?.value?.profile?.userId==id && model?.busy?.value==false}
            compose.onNodeWithTag("kiani_copy_key").performScrollTo().assertIsNotEnabled()
            compose.onNodeWithTag("kiani_portable_consent").performScrollTo().performClick()
            compose.onNodeWithTag("kiani_copy_key").performScrollTo().assertIsEnabled().performClick()
            compose.waitUntil(30000){shadowOf(Looper.getMainLooper()).idle();model?.syncStatus?.value?.startsWith("Llave copiada.")==true && model?.busy?.value==false}
            val code=compose.runOnIdle{
                val clip=requireNotNull(clipboard.primaryClip)
                org.junit.Assert.assertTrue(clip.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE")==true)
                requireNotNull(clip.getItemAt(0).text).toString()
            }
            val raw=com.example.data.sync.PortableRecoveryKey.open(code)
            assertEquals(id,org.json.JSONObject(raw).getString("localId"))
            assertEquals(id,kotlinx.coroutines.runBlocking{KianiEducationRepository(db).activeAccount()})
            compose.onNodeWithTag("kiani_portable_prepare").assertDoesNotExist()
        }finally{compose.runOnIdle{clipboard.clearPrimaryClip()};db.close()}
    }

    @Test fun verifiesInputAndAllowsChangingAccountBeforeAnError() {
        var signOuts = 0
        var submitted: List<Any>? = null
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OnboardingScreen(false, { nickname, age, gender, grade ->
                    submitted = listOf(nickname, age, gender, grade)
                },
                    onChangeAccount = { signOuts++ })
            }
        }
        compose.onNodeWithText("Cambiar cuenta").assertIsDisplayed().performClick()
        assertEquals(1, signOuts)
        val next = compose.onNodeWithTag("onboarding_next_button")
        next.performClick()
        compose.onNodeWithTag("onboarding_nickname_input").performScrollTo().performTextReplacement("luz@example.com")
        next.assertIsNotEnabled()
        compose.onNodeWithTag("onboarding_nickname_input").performTextReplacement("Luz Ágil")
        next.performClick()
        compose.onNodeWithTag("onboarding_age_input").performScrollTo().performTextReplacement("9")
        next.assertIsNotEnabled()
        compose.onNodeWithTag("onboarding_age_input").performTextReplacement("10")
        compose.onNodeWithText("El registro de menores requiere autorización. La IA en línea está desactivada.")
            .performScrollTo().assertIsDisplayed()
        next.performClick()
        next.performClick()
        next.assertIsNotEnabled()
        compose.onNodeWithTag("grade_primaria").performScrollTo().performClick()
        next.performClick()
        compose.runOnIdle {
            assertEquals(listOf("Luz Ágil", 10, "prefiero_no_responder", "primaria"), submitted)
        }
    }

    @Test fun retriesRegistrationWithoutAnAdministrativeRequest() {
        var submissions = 0
        val message = mutableStateOf<String?>(null)
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OnboardingScreen(
                    hapticsEnabled = false,
                    draft = StudentProfile(userId = "student", nickname = "Luz Ágil", age = 22, grade = "universitario"),
                    saveError = message.value,
                    onComplete = { nickname, age, _, grade ->
                        assertEquals(listOf("Luz Ágil", 22, "universitario"), listOf(nickname, age, grade))
                        submissions++
                        message.value = "REG-PERM"
                    }
                )
            }
        }
        val next = compose.onNodeWithTag("onboarding_next_button")
        repeat(5) { next.performClick() }
        compose.onNodeWithTag("onboarding_save_error").assertIsDisplayed()
        compose.onNodeWithText("Solicitar revisión").assertDoesNotExist()
        compose.onNodeWithText("Aprender sin conexión").assertDoesNotExist()
        compose.onNodeWithText("Biblioteca de repaso").assertDoesNotExist()
        next.performClick()
        compose.runOnIdle {
            assertEquals(2, submissions)
        }
    }

    @Test fun classicEntryResumesOnlyTheStepsStillPending() {
        val newProfile: StudentProfile? = null
        val completedRegistration = StudentProfile(onboardingCompleted = true)
        val returningStudent = completedRegistration.copy(testCompleted = true)
        assertEquals(ClassicEntry.REGISTRATION, newProfile.entryStep())
        assertEquals(ClassicEntry.REGISTRATION, StudentProfile(testCompleted = true).entryStep())
        assertEquals(ClassicEntry.DIAGNOSTIC, completedRegistration.entryStep())
        assertEquals(ClassicEntry.HOME, returningStudent.entryStep())
        assertEquals(ClassicEntry.DIAGNOSTIC, returningStudent.entryStep(retakingTest = true))
    }
}
