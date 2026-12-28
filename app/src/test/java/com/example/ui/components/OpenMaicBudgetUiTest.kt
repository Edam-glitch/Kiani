package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.domain.pedagogy.KaleMediaMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.preferences.AccessibilitySettings
import com.example.ui.theme.MentiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class OpenMaicBudgetUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun budgetGuideRebalancesSavingsAndHandsOffSpeech() {
        checkGuide("budget", listOf(2, 1, 1), "balance_control", "separa la reserva", 0)
    }

    @Test fun equationGuideHandsOffSpeechBetweenStepAndConcept() {
        checkGuide("equations", listOf(1, 1, 0), "ticket_control", "cuatro veces", 2)
    }

    @Test fun savingsGuideRestoresReducedContributionAndHandsOffSpeech() {
        checkGuide("savings", listOf(0, 0, 2), "balance_control", "última semana completa", 1)
    }

    @Test fun safetyGuideRestoresReportingDecisionAndHandsOffSpeech() {
        checkGuide("digital_safety", listOf(1, 1, 2), "decision_control", "¿Quién eligió ese teléfono?", 0)
    }

    @Test fun citizenshipGuideRestoresLibraryDecisionAndHandsOffSpeech() {
        checkGuide("citizenship", listOf(0, 2, 2), "decision_control", "sin visitar la biblioteca", 1)
    }

    @Test fun firstAidGuideRestoresUnsafeChoiceAndHandsOffSpeech() {
        checkGuide("first_aid", listOf(0, 2, 0), "decision_control", "aunque no veas chispas", 1)
    }

    @Test fun waterGuideStartsAtMissedProcessAndRestoresNextPanel() {
        checkGuide("water_cycle", listOf(1, 2, 2), "water_panel_control", "cambio inverso", 0)
    }

    @Test fun gardenGuideExplainsHeatAndRestoresSelectedOrganism() {
        checkGuide("ecosystem", listOf(2, 0, 2), "garden_control", "al ambiente", 1)
    }

    @Test fun readingGuideRestoresEvidenceAndSuppliesPassageForSummary() {
        checkGuide("main-idea", listOf(0, 1, 0), "evidence_control", "Omite la clasificación", 2)
    }

    @Test fun routeGuideRestoresTransferAndStrictArrivalLimit() {
        checkGuide("problem_solving", listOf(2, 0, 0), "routes_control", "retraso de diez minutos", 1)
    }

    @Test fun resultAndIndividualReviewsStopBeforeNextVoiceAndOnRetry() {
        val events = mutableListOf<String>()
        openWithVoice("savings", events) { it }
        compose.onNodeWithTag("offline_next").performClick()
        for (answer in listOf(1, 1, 0)) {
            compose.onNodeWithTag("offline_option_$answer").performScrollTo().performClick()
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        fun listen(label: String) = compose.onNodeWithText(label, substring = true).performScrollTo().performClick()
        listen("Escuchar resultado y progreso")
        listen("Escuchar repaso del reto 1")
        listen("Escuchar repaso del reto 3")
        listen("Escuchar resultado y progreso")
        compose.onNodeWithTag("lesson_teacher_review").performScrollTo().performClick()
        compose.runOnIdle {
            val questions = OpenMaicVerifiedSavings.lesson().questions
            val summary = events.first()
            org.junit.Assert.assertTrue(summary.contains("Mochi Evaluador"))
            org.junit.Assert.assertEquals(listOf(summary, "stop", questions[0].reviewSpeech(), "stop",
                questions[2].reviewSpeech(), "stop", summary, "stop"), events)
        }
    }

    @Test fun introductionAndArepaStopBeforeEachOtherAndOnChallenge() {
        val events = mutableListOf<String>()
        openWithVoice("fractions", events) { if (it.startsWith("Una de dos")) "arepa" else "lesson" }
        for (tag in listOf("narration_control", "arepa_control", "narration_control")) {
            compose.onNodeWithTag(tag).performScrollTo().performClick()
        }
        compose.onNodeWithTag("offline_next").performClick()
        compose.runOnIdle {
            org.junit.Assert.assertEquals(listOf("lesson", "stop", "arepa", "stop", "lesson", "stop"), events)
        }
    }

    @Test fun routeIntroductionSharesVoiceWithoutGuidedTransfer() {
        val events = mutableListOf<String>()
        openWithVoice("problem_solving", events) { if (it.startsWith("Retraso de")) "routes" else "lesson" }
        compose.onNodeWithText("Añadir transbordo", substring = true).assertDoesNotExist()
        for (tag in listOf("routes_control", "narration_control", "routes_control")) {
            compose.onNodeWithTag(tag).performScrollTo().performClick()
        }
        compose.onNodeWithTag("offline_next").performClick()
        compose.runOnIdle {
            org.junit.Assert.assertEquals(listOf("routes", "stop", "lesson", "stop", "routes", "stop"), events)
        }
    }

    @Test fun independentRetryAlternatesHintAndQuestionAndStopsOnCheck() {
        val events = mutableListOf<String>()
        val hint = requireNotNull(OpenMaicVerifiedSavings.lesson().questions[1].reviewHint)
        openWithVoice("savings", events) { if (it == hint) "hint" else "question" }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun next() = compose.onNodeWithTag("offline_next").performClick()
        next()
        for (choice in listOf(0, 0, 2)) {
            click("offline_option_$choice")
            next()
            next()
        }
        click("lesson_retry_missed")
        click("retry_hint_1_speed")
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×")
        click("retry_hint_1_control")
        click("narration_control")
        click("retry_hint_1_control")
        click("offline_option_1")
        next()
        compose.onNodeWithTag("retry_hint_1_control").assertDoesNotExist()
        compose.runOnIdle {
            org.junit.Assert.assertEquals(listOf("hint", "stop", "question", "stop", "hint", "stop"), events)
        }
    }

    private fun openWithVoice(id: String, events: MutableList<String>, describe: (String) -> String): StateRestorationTester {
        val factory: (android.content.Context) -> NarrationPlayer = {
            object : NarrationPlayer {
                override val preparing = false
                override var playing = false
                override val message: String? = null
                override fun play(text: String, speed: Float) {
                    events.add(describe(text))
                    playing = true
                }
                override fun stop() {
                    if (playing) events.add("stop")
                    playing = false
                }
                override fun close() = stop()
            }
        }
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            androidx.compose.runtime.CompositionLocalProvider(LocalNarrationFactory provides factory) {
                MentiTheme(accessibility = AccessibilitySettings()) {
                    OfflineLessonReader(id, onExit = {}, modifier = Modifier.fillMaxSize())
                }
            }
        }
        return restoration
    }

    private fun checkGuide(id: String, answers: List<Int>, audio: String, hint: String, correction: Int) {
        val events = mutableListOf<String>()
        val restoration = openWithVoice(id, events) { if (it.startsWith("Repaso.")) "concept" else "example" }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun answer(option: Int) {
            click("offline_option_$option")
            repeat(2) { compose.onNodeWithTag("offline_next").performClick() }
        }
        compose.onNodeWithTag("offline_next").performClick()
        answers.forEach { answer(it) }
        val questions = requireNotNull(OfflineLearningLibrary.open(id)).questions
        val firstMiss = answers.indices.first { answers[it] != questions[it].correctIndex }
        compose.onNodeWithTag("lesson_evaluator_recommendation")
            .assertTextContains("reto ${firstMiss + 1} con Mochi Profesor", substring = true)
        click("lesson_teacher_review")
        compose.onNodeWithTag("lesson_retry_hint").assertTextContains(hint, substring = true)
        if (id == "budget") {
            compose.onNodeWithText("Reservar 50 más").performScrollTo().performClick()
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithText("Disponible: 100").performScrollTo().assertIsDisplayed()
        }
        if (id == "savings") {
            fun advance() = compose.onNodeWithText("Avanzar una semana").performScrollTo().performClick()
            repeat(4) { advance() }
            compose.onNodeWithText("Semana 4 · Aporte: 30").assertTextContains("Faltan 10")
            compose.onNodeWithText("Reiniciar con 20 por semana").performScrollTo().performClick()
            repeat(6) { advance() }
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithText("Semana 6 · Aporte: 20").assertTextContains("Faltan 10")
            advance()
            compose.onNodeWithText("Semana 7 · Aporte: 10").assertTextContains("Ahorrado: 200 de 200")
        }
        fun choose(label: String) = compose.onNodeWithText(label).performScrollTo().performClick()
        if (id == "ecosystem") {
            compose.onNodeWithText("Ave. Consumidora secundaria", substring = true)
                .assertTextContains("se disipa como calor", substring = true)
            choose("Explorar Oruga")
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithText("Oruga. Consumidora primaria", substring = true).assertExists()
            choose("Explorar Planta")
            compose.onNodeWithText("Planta. Productora", substring = true).assertExists()
        }
        if (id == "main-idea") {
            compose.onNodeWithTag("lesson_passage").assertTextContains("clasificaron materiales", substring = true)
            choose("Compraron herramientas")
            choose("Comprobar evidencias")
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithText("El texto no dice", substring = true).assertExists()
            choose("Compraron herramientas")
            choose("Organizaron una jornada de limpieza")
            choose("Recogieron residuos")
            choose("Cuidaron las zonas verdes")
            choose("Comprobar evidencias")
            compose.onNodeWithText("Repetir lectura").assertExists()
        }
        if (id == "problem_solving") {
            val transfer = "Añadir transbordo de 3 a la primera ruta sin cambiar la hora"
            choose(transfer)
            compose.onNodeWithText("Solo la segunda sirve", substring = true).assertExists()
            choose("Retraso de 10 minutos")
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithText("Ninguna sirve", substring = true)
                .assertTextContains("nueve en punto", substring = true)
            choose(transfer)
            compose.onNodeWithText("Solo la primera llega", substring = true).assertExists()
        }
        if (id == "water_cycle") {
            compose.onNodeWithText("Viñeta 2 de 3").assertTextContains("condensación", substring = true)
            choose("Siguiente viñeta")
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithText("Viñeta 3 de 3").assertTextContains("precipitación", substring = true)
            choose("Repetir recorrido")
            compose.onNodeWithText("Viñeta 1 de 3").assertTextContains("evaporación", substring = true)
        }
        if (id == "first_aid") {
            choose("Esperar a que alguien más avise")
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithText("Evita demoras.", substring = true).assertExists()
            compose.onNodeWithText("Siguiente decisión").assertDoesNotExist()
            choose("Avisar a emergencias desde una zona segura")
            choose("Siguiente decisión")
            choose("Solo el nombre del barrio")
            compose.onNodeWithText("Repetir caso").assertDoesNotExist()
            choose("Ubicación precisa, persona en el suelo y cable caído")
            compose.onNodeWithText("Repetir caso").assertExists()
        }
        if (id == "citizenship") {
            choose("Votar solo entre asistentes")
            compose.onNodeWithText("Siguiente decisión").assertDoesNotExist()
            choose("Aceptar propuestas por escrito")
            choose("Siguiente decisión")
            choose("Ambos horarios y sus costos")
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithText("Decisión 2 de 3").assertExists()
            choose("Siguiente decisión")
            choose("Contar los votos iniciales")
            compose.onNodeWithText("Repetir caso").assertDoesNotExist()
            choose("Revisar la asistencia tras un mes")
            compose.onNodeWithText("Repetir caso").assertExists()
        }
        if (id == "digital_safety") {
            choose("Responder al remitente")
            compose.onNodeWithText("Siguiente decisión").assertDoesNotExist()
            choose("Consultar el portal habitual")
            choose("Siguiente decisión")
            choose("Reenviarlo al grupo")
            restoration.emulateSavedInstanceStateRestore()
            compose.onNodeWithText("Decisión 2 de 2").assertExists()
            compose.onNodeWithText("Repetir caso").assertDoesNotExist()
            choose("Reportar fraude y bloquear")
            compose.onNodeWithText("Repetir caso").assertExists()
        }
        click(audio)
        click("narration_control")
        click(audio)
        answer(correction)
        compose.runOnIdle {
            org.junit.Assert.assertEquals(listOf("example", "stop", "concept", "stop", "example", "stop"), events)
        }
        compose.onNodeWithTag("lesson_evaluator_recommendation").assertDoesNotExist()
        compose.onNodeWithTag("lesson_teacher_review").assertDoesNotExist()
        compose.onNodeWithText("1 de 1 respuestas correctas").assertExists()
    }

    @Test fun weeklySavingsRestoreAndStopAtGoal() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("savings", onExit = {}, modifier = Modifier.fillMaxSize(),
                    preferredMedia = KaleMediaMode.EXAMPLE)
            }
        }
        fun advance() = compose.onNodeWithText("Avanzar una semana").performScrollTo().performClick()
        repeat(4) { advance() }
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Semana 4 · Aporte: 30").assertTextContains("Faltan 10")
        advance()
        compose.onNodeWithText("Semana 5 · Aporte: 10").assertTextContains("Ahorrado: 200 de 200")
            .assertTextContains("¡Meta alcanzada!")
        compose.onNodeWithText("Volver al inicio del ahorro").performScrollTo().performClick()
        compose.onNodeWithText("Ahorro inicial").assertTextContains("Ahorrado: 70 de 200")
    }

    @Test fun reserveChangesAvailableBalanceAndSurvivesRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MentiTheme(accessibility = AccessibilitySettings()) {
                OfflineLessonReader("budget", onExit = {}, modifier = Modifier.fillMaxSize(),
                    preferredMedia = KaleMediaMode.EXAMPLE)
            }
        }
        fun balance(reserve: Int, available: Int) {
            compose.onNodeWithText("Reserva: $reserve").performScrollTo()
                .assertIsDisplayed().assertTextContains("Disponible: $available")
        }
        balance(70, 150)
        compose.onNodeWithText("Reservar 50 más").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        balance(120, 100)
        compose.onNodeWithText("Volver al ejemplo").performScrollTo().performClick()
        balance(70, 150)
    }
}
