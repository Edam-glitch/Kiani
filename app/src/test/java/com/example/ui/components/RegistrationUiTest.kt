package com.example.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.DisposableEffect
import android.os.Looper
import org.robolectric.Shadows.shadowOf
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.KianiAccessContent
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

    @Test fun comenzarDoesNotRequireGoogleConfiguration() {
        var started = 0
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                AuthScreen(onAuthSuccess = { error("Google not expected") },
                    onBeginLocal = { started++ }, googleAvailable = false)
            }
        }
        compose.onNodeWithTag("google_sign_in_button").assertDoesNotExist()
        compose.onNodeWithTag("begin_local").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, started) }
    }

    @Test fun unifiedWelcomeKeepsRecoveryAndHistoricalAccessOptional() {
        var start=0;var recover=0;var legacy=0
        compose.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                AuthScreen(onAuthSuccess={error("Unexpected Google exchange")},onBeginLocal={start++},
                    googleAvailable=false,onRecoverKiani={recover++},onLegacyAccess={legacy++})
            }
        }
        compose.onNodeWithText("Declaro que tengo 18 años o más").assertDoesNotExist()
        compose.onNodeWithTag("google_sign_in_button").assertDoesNotExist()
        compose.onNodeWithTag("recover_kiani").performScrollTo().performClick()
        compose.onNodeWithTag("legacy_access").performScrollTo().performClick()
        compose.onNodeWithTag("begin_local").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(1,1,1),listOf(start,recover,legacy)) }
    }

    @Test fun recoveryOffersSingleKeyWithoutCloudAndRequiresConsentAndKey() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,KianiDatabase::class.java).build()
        var model:LocalMentiViewModel?=null
        try {
            compose.setContent {
                val owner=remember{ViewModelStore()}
                val m=remember{LocalMentiViewModel(KianiEducationRepository(db),portableStore=
                    com.example.data.sync.KianiRoomSyncStore(db,com.example.data.sync.KeystoreSyncVault())).also{owner.put("local",it);model=it}}
                DisposableEffect(owner){onDispose{owner.clear()}}
                var route by remember{mutableStateOf("welcome")}
                MentiTheme(accessibility=AccessibilitySettings()){
                    KianiAccessContent(m,AccessibilitySettings(),AccessibilityPreferences(context),route,onRoute={route=it})
                }
            }
            compose.waitUntil(30000){shadowOf(Looper.getMainLooper()).idle();model?.busy?.value==false}
            compose.onNodeWithTag("recover_kiani").performScrollTo().performClick()
            compose.onNodeWithTag("kiani_portable_restore").performScrollTo().assertIsNotEnabled()
            compose.onNodeWithTag("kiani_portable_consent").performScrollTo().performClick()
            val clipboard=context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            compose.runOnIdle{clipboard.setPrimaryClip(android.content.ClipData.newPlainText("test","bad"))}
            compose.onNodeWithTag("kiani_paste_key").performScrollTo().performClick()
            compose.onNodeWithTag("kiani_portable_restore").performScrollTo().assertIsNotEnabled()
            val source=Room.inMemoryDatabaseBuilder(context,KianiDatabase::class.java).build()
            val (id,code)=try{kotlinx.coroutines.runBlocking {
                val id=KianiEducationRepository(source).register("Luz Ágil","primaria")
                val raw=com.example.data.sync.KianiRoomSyncStore(source,com.example.data.sync.KeystoreSyncVault()).snapshot(id)
                id to com.example.data.sync.PortableRecoveryKey.seal(raw)
            }}finally{source.close()}
            compose.runOnIdle{clipboard.setPrimaryClip(android.content.ClipData.newPlainText("test",code))}
            compose.onNodeWithTag("kiani_paste_key").performScrollTo().performClick()
            compose.onNodeWithTag("kiani_portable_restore").performScrollTo().assertIsEnabled().performClick()
            compose.waitUntil(30000){shadowOf(Looper.getMainLooper()).idle();model?.dashboard?.value?.profile?.userId==id && model?.busy?.value==false}
            compose.onNodeWithTag("kiani_copy_key").assertDoesNotExist()
            compose.onNodeWithTag("kiani_portable_prepare").assertDoesNotExist()
            compose.runOnIdle{clipboard.clearPrimaryClip()}
        }finally{db.close()}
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

    @Test fun comenzarRequiresTwoFieldsThenResumesDiagnosticAndClassicWithRealRoom() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,KianiDatabase::class.java).build()
        val epoch=mutableStateOf(0)
        var current:LocalMentiViewModel?=null
        try {
            compose.setContent {
                key(epoch.value) {
                    val owner=remember { ViewModelStore() }
                    val model=remember { LocalMentiViewModel(KianiEducationRepository(db),portableStore=
                        com.example.data.sync.KianiRoomSyncStore(db,com.example.data.sync.KeystoreSyncVault())).also { owner.put("local",it);current=it } }
                    DisposableEffect(owner){onDispose{owner.clear()}}
                    var route by remember { mutableStateOf("welcome") }
                    MentiTheme(accessibility=AccessibilitySettings()) {
                        KianiAccessContent(model,AccessibilitySettings(),AccessibilityPreferences(context),route,onRoute={route=it})
                    }
                }
            }
            fun await(condition:()->Boolean) {
                compose.waitUntil(timeoutMillis=30000) { shadowOf(Looper.getMainLooper()).idle();condition() }
            }
            fun model()=requireNotNull(current)
            await{current?.busy?.value==false}
            compose.onNodeWithTag("begin_local").performScrollTo().performClick()
            compose.onNodeWithTag("local_register").performScrollTo().assertIsNotEnabled()
            compose.onNodeWithTag("local_nickname").performScrollTo().performTextReplacement("luz@example.com")
            compose.onNodeWithTag("local_grade").performScrollTo().performClick()
            compose.onNodeWithTag("local_grade_primaria").performClick()
            compose.onNodeWithTag("local_register").performScrollTo().assertIsNotEnabled()
            compose.onNodeWithTag("local_nickname").performTextReplacement("Luz Ágil")
            compose.onNodeWithTag("local_register").performScrollTo().performClick()
            await{model().dashboard.value?.profile!=null && model().diagnostic.value.currentQuestion!=null}
            compose.onNodeWithTag("kiani_diagnostic_entry").assertIsDisplayed()
            compose.onNodeWithText("Volver a bienvenida").assertDoesNotExist()
            compose.onNodeWithTag("nav_tab_home").assertDoesNotExist()
            compose.onNodeWithTag("local_nickname").assertDoesNotExist()
            val id=requireNotNull(model().dashboard.value?.profile?.userId)
            assertEquals("Luz Ágil",model().dashboard.value?.profile?.nickname)
            assertEquals("primaria",model().dashboard.value?.profile?.grade)
            compose.runOnIdle { model().submit(requireNotNull(model().diagnostic.value.currentQuestion).options.first()) }
            await{model().diagnostic.value.answers.size==1 && !model().diagnostic.value.loading}
            val saved=model().diagnostic.value.answers
            // Recreate the model and composition while retaining the same Room database.
            val previous=model()
            compose.runOnIdle { epoch.value++ }
            await{current!==previous && current?.busy?.value==false && current?.dashboard?.value?.profile!=null}
            compose.onNodeWithTag("begin_local").performScrollTo().performClick()
            await{model().diagnostic.value.currentQuestion!=null && !model().diagnostic.value.loading}
            assertEquals(saved,model().diagnostic.value.answers)
            assertEquals(id,model().dashboard.value?.profile?.userId)
            compose.onNodeWithTag("local_nickname").assertDoesNotExist()
            // Drive the existing diagnostic callbacks; this is routing coverage, not a new test engine.
            repeat(20) {
                if(model().dashboard.value?.profile?.testCompleted==true)return@repeat
                val size=model().diagnostic.value.answers.size
                compose.runOnIdle { model().submit(requireNotNull(model().diagnostic.value.currentQuestion).options.first()) }
                await{model().dashboard.value?.profile?.testCompleted==true ||
                    (model().diagnostic.value.answers.size>size && !model().diagnostic.value.loading && !model().diagnostic.value.analyzing)}
            }
            await{model().dashboard.value?.profile?.testCompleted==true}
            compose.onNodeWithTag("nav_tab_home").assertIsDisplayed()
            compose.onNodeWithTag("nav_tab_learn").assertIsDisplayed()
            compose.onNodeWithTag("nav_tab_pet").assertIsDisplayed()
            compose.onNodeWithTag("nav_tab_profile").assertIsDisplayed()
            val completed=model()
            compose.runOnIdle { epoch.value++ }
            await{current!==completed && current?.busy?.value==false && current?.dashboard?.value?.profile?.testCompleted==true}
            compose.onNodeWithTag("begin_local").performScrollTo().performClick()
            compose.onNodeWithTag("nav_tab_home").assertIsDisplayed()
            compose.onNodeWithTag("kiani_registration_form").assertDoesNotExist()
            compose.onNodeWithTag("kiani_diagnostic_entry").assertDoesNotExist()
            assertEquals(id,model().dashboard.value?.profile?.userId)
            assertEquals("Luz Ágil",model().dashboard.value?.profile?.nickname)
            compose.onNodeWithTag("nav_tab_profile").performClick()
            compose.onNodeWithTag("manage_kiani_sync").assertIsDisplayed()
            compose.onNodeWithText("Copia de seguridad").assertIsDisplayed()
            compose.onNodeWithTag("manage_kiani_sync").performClick()
            compose.onNodeWithTag("kiani_copy_key").assertIsDisplayed()
            compose.onNodeWithTag("kiani_copy_key").assertIsNotEnabled()
            compose.onNodeWithTag("kiani_paste_key").assertDoesNotExist()
            compose.onNodeWithTag("kiani_show_restore").performClick()
            compose.onNodeWithTag("kiani_paste_key").performScrollTo().assertIsNotEnabled()
            assertEquals(id,model().dashboard.value?.profile?.userId)
        }finally{db.close()}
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
        compose.onNodeWithText("Biblioteca sin conexión").assertDoesNotExist()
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
