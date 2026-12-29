package com.example.ui.components

import androidx.room.Room
import com.example.ui.viewmodel.evaluateOnce
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiEducationRepository
import com.example.ui.viewmodel.finishPrivateSave
import com.example.ui.viewmodel.retrySave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.everydayCase
import com.example.data.model.GeneratedLesson
import com.example.data.model.EvaluationType
import com.example.ui.screens.LessonPlayerScreen
import com.example.ui.screens.MinigameScreen
import com.example.ui.viewmodel.privateGame
import com.example.ui.viewmodel.privateSession
import com.example.ui.viewmodel.RoundSubmission
import com.example.data.model.LearningTopic
import com.example.data.model.MasteryStatus
import com.example.data.repository.AssessmentOutcome
import com.example.ui.viewmodel.MinigameUiState
import com.example.ui.viewmodel.LessonSessionUiState
import com.example.ui.viewmodel.privateActivities
import com.example.domain.pedagogy.forPracticeSpeech
import com.example.domain.pedagogy.narration
import org.junit.Assert.assertEquals
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class NarrationFallbackUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun networkLossClosesMochiAndRequiresExplicitReplayAtSelectedSpeed() {
        val online = mutableStateOf<Boolean?>(true)
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val task = PracticeCourse.FIRST_AID.openResponse()
        val draft = "Desde un lugar seguro conozco el número de emergencia. Describiría la ubicación y el peligro."
        val script = task.narration(task.evaluate(draft), task.partialHintIndex(draft))
        check(script.text.contains(com.example.domain.pedagogy.FirstAidFocus.CALL.prompt))
        check(!script.text.contains("conozco el número"))
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                com.example.KianiOnlineGate(online.value) {
                    NarrationControl(text = script.text, label = script.label)
                }
            }
        }
        compose.onNodeWithTag("narration_speed").performClick()
        compose.onNodeWithTag("narration_control").performClick()
        val played = "1.15 ${script.text}"
        compose.runOnIdle {
            assertEquals(listOf(played), events)
            online.value = false
        }
        compose.onNodeWithTag("kiani_online_gate").assertIsDisplayed()
        compose.onNodeWithTag("narration_control").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(listOf(played, "closed"), events)
            online.value = null
        }
        compose.onNodeWithText("Comprobando conexión").assertExists()
        compose.runOnIdle { online.value = true }
        compose.onNodeWithTag("narration_speed").assertTextEquals("1,15×")
        compose.runOnIdle { assertEquals(listOf(played, "closed"), events) }
        compose.onNodeWithTag("narration_control").performClick()
        compose.runOnIdle { assertEquals(listOf(played, "closed", played), events) }
    }

    @Test fun guidedEquationStopsTheExampleAndQuestionWhenReturningToAnswer() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events, trackStops = true)
        val questions = requireNotNull(OfflineLearningLibrary.open("equations")).questions
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                OfflineLessonReader("equations", onExit = {}, modifier = androidx.compose.ui.Modifier.fillMaxSize())
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun next() = compose.onNodeWithTag("offline_next").performClick()
        next()
        questions.forEachIndexed { index, q ->
            val choice = if (index == 0) (q.correctIndex + 1) % q.choices.size else q.correctIndex
            click("offline_option_$choice")
            next()
            next()
        }
        click("lesson_teacher_review")
        click("ticket_control")
        click("lesson_toggle_concept")
        compose.runOnIdle { assertEquals(listOf("stopped"), events.drop(1)) }
        click("narration_control")
        click("offline_option_${questions.first().correctIndex}")
        compose.runOnIdle {
            assertEquals(4, events.size)
            assertEquals("stopped", events.last())
        }
        next()
        next()
        compose.onNodeWithText("1 de 1 respuestas correctas").assertExists()
    }

    @Test fun narratedExampleTracksVisibleOrderAndTranscriptEvenWithVoiceAvailable() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val lesson = requireNotNull(OfflineLearningLibrary.open("fractions"))
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                OfflineLessonReader("fractions", onExit = {},
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    preferredMedia = com.example.domain.pedagogy.KaleMediaMode.NARRATED_EXAMPLE)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun checkOrder(exampleFirst: Boolean) {
            val sample = compose.onNodeWithText("Un ejemplo cercano").getUnclippedBoundsInRoot().top
            val concept = compose.onNodeWithText("El concepto").getUnclippedBoundsInRoot().top
            assertEquals(exampleFirst, sample < concept)
            val expected = (if (exampleFirst) "${lesson.example}\n${lesson.intro}"
                else "${lesson.intro}\n${lesson.example}").forPracticeSpeech()
            click("narration_read")
            compose.onNodeWithTag("narration_script").assertTextEquals(expected)
            compose.onNodeWithText("Cerrar").performClick()
            click("narration_control")
            compose.runOnIdle { assertEquals("0.95 $expected", events.last()) }
        }
        checkOrder(true)
        click("lesson_swap_order")
        checkOrder(false)
        click("lesson_restore_order")
        checkOrder(true)
    }

    @Test fun restoringPracticeKeepsSpeedAndChallengeOnlyForTheOriginalLearner() {
        val restoration = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        // Change the owner only when the composition is recreated.
        var learner = "restore-a"
        restoration.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                VerifiedMathPractice(learner,
                    com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                    course = PracticeCourse.READING,
                    preferredMedia = com.example.domain.pedagogy.KaleMediaMode.VOICE)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("narration_speed")
        click("verified_math_start")
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("verified_choice_1").assertExists()
        compose.onNodeWithTag("narration_speed").assertTextContains("1,15×", substring = true)
        click("narration_read")
        compose.onNodeWithTag("narration_script").assertExists()
        learner = "restore-b"
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("narration_script").assertDoesNotExist()
        compose.onNodeWithTag("verified_choice_1").assertDoesNotExist()
        compose.onNodeWithTag("verified_math_start").assertExists()
        compose.onNodeWithTag("narration_speed").assertTextContains("Normal", substring = true)
        compose.runOnIdle { check(events.isEmpty()) }
    }

    @Test fun restoringAnotherCourseKeepsSpeedButStartsWithItsOwnContent() {
        val restoration = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        var course = PracticeCourse.BUDGET
        restoration.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                VerifiedMathPractice("restore-finance",
                    com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                    course = course, preferredMedia = com.example.domain.pedagogy.KaleMediaMode.VOICE)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("narration_speed")
        click("verified_math_start")
        click("verified_choice_1")
        click("verified_math_check")
        click("narration_read")
        compose.onNodeWithTag("narration_script").assertExists()
        course = PracticeCourse.SAVINGS
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("narration_script").assertDoesNotExist()
        compose.onNodeWithTag("verified_math_next").assertDoesNotExist()
        click("verified_math_start")
        click("narration_control")
        compose.runOnIdle {
            assertEquals("1.15 ${course.first(null).narration(null).text}", events.single())
        }
    }

    @Test fun switchingLearnersClosesOpeningChallengeAndResultAudio() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val learner = mutableStateOf("audio-opening")
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                VerifiedMathPractice(learner.value,
                    com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                    course = PracticeCourse.READING,
                    preferredMedia = com.example.domain.pedagogy.KaleMediaMode.VOICE)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun switchDuringPlayback(next: String, transcript: Boolean) {
            click("narration_control")
            if (transcript) {
                click("narration_read")
                compose.onNodeWithTag("narration_script").assertExists()
            }
            val count = compose.runOnIdle {
                check(events.last() != "closed")
                learner.value = next
                events.size
            }
            compose.onNodeWithTag("narration_script").assertDoesNotExist()
            compose.onNodeWithTag("verified_math_start").assertExists()
            compose.runOnIdle {
                assertEquals(count + 1, events.size)
                assertEquals("closed", events.last())
            }
        }
        switchDuringPlayback("audio-question", true)
        click("verified_math_start")
        switchDuringPlayback("audio-result", true)
        click("verified_math_start")
        for (option in listOf(1, 2)) {
            click("verified_choice_$option")
            click("verified_math_check")
            click("verified_math_next")
        }
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextInput("La inferencia usa pistas del texto y la suposición añade algo sin respaldo.")
        click("verified_math_check")
        click("verified_math_next")
        compose.onNodeWithTag("kale_adaptive_evaluation").assertExists()
        switchDuringPlayback("audio-next", true)
    }

    @Test fun voiceResultsTranscribeOnlyTheSelectedFeedback() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val course = PracticeCourse.BUDGET
        val active = mutableStateOf(course)
        val learner = mutableStateOf("budget-transcript")
        val scenario = requireNotNull(course.everydayCase())
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                VerifiedMathPractice(learner.value,
                    com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                    course = active.value, onRelatedPractice = { active.value = it },
                    preferredMedia = com.example.domain.pedagogy.KaleMediaMode.VOICE)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun compareTranscript(): String {
            click("narration_control")
            val script = compose.runOnIdle { events.last().substringAfter(' ') }
            click("narration_read")
            compose.onNodeWithTag("narration_script").assertTextEquals(script)
            compose.onNodeWithText("Cerrar").performClick()
            return script
        }
        click("verified_math_start")
        for (option in listOf(1, 2)) {
            click("verified_choice_$option")
            click("verified_math_check")
            click("verified_math_next")
        }
        compose.onNodeWithTag("verified_open_answer").performScrollTo()
            .performTextInput("Comparo gastos e ingresos para mi viaje ficticio.")
        click("verified_math_check")
        click("verified_math_next")
        click("narration_speed")
        click("narration_speed")
        val result = compareTranscript()
        check(scenario.question.forPracticeSpeech() in result && "Solución." !in result)
        click("kale_toggle_corrections")
        val correction = compareTranscript()
        check("Corrección." in correction && "Caso cotidiano" !in correction)
        click("kale_case_toggle")
        assertEquals("Caso cotidiano sin nota. ${scenario.question} Solución. ${scenario.explanation}".forPracticeSpeech(),
            compareTranscript())
        click("kale_case_toggle")
        assertEquals(result, compareTranscript())
        click("kale_related_practice")
        compose.onNodeWithTag("kale_case").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(PracticeCourse.SAVINGS, active.value)
            assertEquals("closed", events.last())
            check(events.none { "viaje ficticio" in it })
        }
        click("verified_math_start")
        val question = PracticeCourse.SAVINGS.first(null).narration(null).text
        assertEquals(question, compareTranscript())
        compose.runOnIdle {
            assertEquals("0.8 $question", events.last())
            learner.value = "another-finance-learner"
        }
        compose.onNodeWithTag("narration_speed").assertTextContains("Normal", substring = true)
    }

    @Test fun identicalSafetyScriptsClosePlaybackAndTranscriptOnProfileChange() {
        val course = PracticeCourse.DIGITAL_SAFETY
        val focus = com.example.domain.pedagogy.SafetyFocus.CHANNEL
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val preferences = context.getSharedPreferences(
            com.example.domain.pedagogy.PracticeSchedule.PREFERENCES, android.content.Context.MODE_PRIVATE)
        val first = "safety-audio-a"
        val second = "safety-audio-b"
        preferences.edit()
            .putString("${course.progressScope(first)}:safety_focus", focus.name)
            .putString("${course.progressScope(second)}:safety_focus", focus.name)
            .apply()
        val learner = mutableStateOf(first)
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val speed = mutableStateOf(0.8f)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                VerifiedMathPractice(learner.value,
                    com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                    course = course, retryGuidance = "Nota privada de ${learner.value}", sharedSpeed = speed)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("safety_retry_control")
        click("safety_retry_read")
        compose.onNodeWithTag("safety_retry_script").assertTextEquals(focus.prompt)
        compose.runOnIdle { learner.value = second }
        compose.onNodeWithTag("safety_retry_script").assertDoesNotExist()
        compose.onNodeWithTag("safety_retry_focus").assertTextEquals(focus.prompt)
        compose.runOnIdle { assertEquals(listOf("0.8 ${focus.prompt}", "closed"), events) }
        click("safety_retry_toggle")
        click("safety_retry_control")
        compose.runOnIdle { learner.value = first }
        compose.onNodeWithTag("safety_retry_example").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(listOf("0.8 ${focus.prompt}", "closed",
                "0.8 ${focus.prompt} ${focus.example}", "closed"), events)
        }
    }

    @Test fun waterRetryRestoresOnlyOwnFocusAndReadsOnlyVisibleExample() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val speed = mutableStateOf(0.8f)
        val learner = mutableStateOf("water-a")
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                androidx.compose.runtime.key(learner.value) {
                    VerifiedMathPractice(learner.value,
                        com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                        course = PracticeCourse.WATER, retryGuidance = "Repasa el agua.", sharedSpeed = speed)
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun listen(script: String) {
            click("water_retry_control")
            compose.runOnIdle { assertEquals("0.8 $script", events.last()) }
            click("water_retry_read")
            compose.onNodeWithTag("water_retry_script").assertTextEquals(script)
            compose.onNodeWithText("Cerrar").performClick()
        }
        click("verified_math_start")
        for (option in listOf(0, 2)) {
            click("verified_choice_$option")
            click("verified_math_check")
            click("verified_math_next")
        }
        compose.onNodeWithTag("verified_open_answer").performScrollTo().performTextInput("El vapor forma gotas.")
        click("verified_math_check")
        click("verified_math_next")
        compose.runOnIdle { learner.value = "water-b" }
        compose.onNodeWithTag("water_retry_focus").assertDoesNotExist()
        compose.onNodeWithTag("water_retry_control").assertDoesNotExist()
        compose.runOnIdle { learner.value = "water-a" }
        val prompt = com.example.domain.pedagogy.WaterFocus.COOLING.prompt
        val example = OpenMaicVerifiedWaterCycle.lesson().example
        compose.onNodeWithTag("water_retry_focus").assertTextEquals(prompt)
        compose.onNodeWithTag("water_retry_example").assertDoesNotExist()
        listen(prompt)
        click("water_retry_toggle")
        compose.runOnIdle { assertEquals("closed", events.last()) }
        compose.onNodeWithTag("water_retry_example").assertTextEquals(example)
        listen("$prompt $example")
        click("water_retry_toggle")
        compose.runOnIdle { assertEquals("closed", events.last()) }
        compose.onNodeWithTag("water_retry_example").assertDoesNotExist()
        listen(prompt)
        click("verified_math_start")
        compose.runOnIdle { assertEquals(3, events.count { it == "closed" }) }
    }

    @Test fun readingRetryNarratesOnlyVisibleChoicesAndFeedback() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val speed = mutableStateOf(0.8f)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                VerifiedMathPractice("reading-retry-audio",
                    com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                    course = PracticeCourse.READING, retryGuidance = "Repasa la lectura.", sharedSpeed = speed)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun listen() {
            click("reading_retry_control")
            val script = compose.runOnIdle { events.last().removePrefix("0.8 ") }
            click("reading_retry_read")
            compose.onNodeWithTag("reading_retry_script").assertTextEquals(script)
            compose.onNodeWithText("Cerrar").performClick()
        }
        listen()
        compose.runOnIdle {
            val initial = events.single()
            check(initial.startsWith("0.8 Al salir"))
            check(initial.endsWith("Opción uno. Inés olvidó devolver un libro. Opción dos. Es probable que haya llovido."))
            check("Busca dos pistas" !in initial && "apuntan a la lluvia" !in initial)
        }
        click("reading_retry_guess")
        compose.runOnIdle { assertEquals("closed", events.last()) }
        listen()
        compose.runOnIdle { check("Busca dos pistas" in events.last() && "apuntan a la lluvia" !in events.last()) }
        click("reading_retry_evidence")
        listen()
        compose.runOnIdle { check("apuntan a la lluvia" in events.last() && "Opción uno" !in events.last()) }
        click("verified_math_start")
        compose.onNodeWithTag("reading_retry_control").assertDoesNotExist()
        compose.runOnIdle { assertEquals(3, events.count { it == "closed" }) }
    }

    @Test fun choiceAndPrivateCorrectionReadOnlyReviewedContent() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val course = PracticeCourse.READING
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                VerifiedMathPractice("private-reading", com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                    null, {}, course = course, preferredMedia = com.example.domain.pedagogy.KaleMediaMode.VOICE)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun read(expected: String) {
            click("narration_read")
            compose.onNodeWithTag("narration_script").assertTextEquals(expected)
            compose.onNodeWithText("Cerrar").performClick()
        }
        click("verified_math_start")
        val question = course.first(null).narration(null).text
        read(question)
        click("verified_choice_1")
        read(question)
        click("verified_math_check")
        click("verified_math_next")
        click("verified_choice_2")
        click("verified_math_check")
        click("verified_math_next")
        val field = compose.onNodeWithTag("verified_open_answer")
        field.performScrollTo().performTextInput("privado@example.org")
        click("verified_math_check")
        assertEquals("", field.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text)
        val task = course.openResponse()
        val notice = "Borramos tu respuesta porque detectamos posibles datos personales. "
        val correction = notice + "${task.correctionHint} ${task.prompt}".forPracticeSpeech()
        read(correction)
        click("narration_control")
        compose.runOnIdle { assertEquals(correction, events.single().substringAfter(' ')) }
        field.performScrollTo().performTextInput("Una inferencia usa pistas del texto.")
        read(task.prompt.forPracticeSpeech())
    }

    @Test fun activeRecallTranscriptFollowsOnlyTheCurrentChallengeWithoutPlayback() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val course = PracticeCourse.PERCENTAGE
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                VerifiedMathPractice("silent-recall",
                    com.example.domain.pedagogy.PedagogicalStrategy.RECUPERACION_ACTIVA, null, {},
                    preferredMedia = com.example.domain.pedagogy.KaleMediaMode.VOICE)
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun read(expected: String) {
            click("narration_read")
            compose.onNodeWithTag("narration_script").assertTextEquals(expected.forPracticeSpeech())
            compose.onNodeWithText("Cerrar").performClick()
        }
        compose.onNodeWithTag("kale_reveal_example").assertExists()
        compose.onNodeWithTag("narration_read").assertDoesNotExist()
        click("verified_math_start")
        val first = course.first(null)
        read(first.prompt)
        compose.onNodeWithTag("verified_math_answer").performScrollTo().performTextInput("999")
        read(first.prompt)
        click("verified_math_check")
        read("Respuesta incorrecta. ${first.explanation}")
        click("verified_math_next")
        compose.onNodeWithTag("narration_script").assertDoesNotExist()
        read(course.next(false).prompt)
        compose.runOnIdle { assertEquals(emptyList<String>(), events) }
    }

    @Test fun narratedExampleCanBeReadBeforePlaybackAndAfterVoiceFailure() {
        val course = PracticeCourse.PERCENTAGE
        val failure = mutableStateOf<String?>(null)
        val attempts = mutableListOf<String>()
        val factory: (android.content.Context) -> NarrationPlayer = {
            object : NarrationPlayer {
                override val preparing = false
                override val playing = false
                override val message get() = failure.value
                override fun play(text: String, speed: Float) {
                    attempts.add(text)
                    failure.value = "Voz no disponible"
                }
                override fun stop() = Unit
                override fun close() = Unit
            }
        }
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                VerifiedMathPractice("silent-example",
                    com.example.domain.pedagogy.PedagogicalStrategy.APRENDIZAJE_DOMINIO, null, {},
                    preferredMedia = com.example.domain.pedagogy.KaleMediaMode.NARRATED_EXAMPLE)
            }
        }
        fun read() {
            compose.onNodeWithTag("narration_read").performScrollTo().performClick()
            compose.onNodeWithTag("narration_script").assertIsDisplayed()
                .assertTextContains(course.exampleExplanation.forPracticeSpeech(), substring = true)
                .assertTextContains(course.rule.forPracticeSpeech(), substring = true)
            compose.onNodeWithText("Cerrar").performClick()
        }
        read()
        compose.runOnIdle { assertEquals(0, attempts.size) }
        compose.onNodeWithTag("narration_control").performScrollTo().performClick()
        compose.onNodeWithText("Voz no disponible").performScrollTo().assertIsDisplayed()
        read()
        compose.onNodeWithTag("verified_math_start").performScrollTo().performClick()
        compose.onNodeWithTag("verified_math_answer").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, attempts.size) }
    }

    @Test fun resultNarrationOnlyIncludesMissedOriginalChallengesAndRounds() {
        val result = AssessmentOutcome(3.5, true, 1L, 1L, emptyList(),
            MasteryStatus.COMPRENDIDO, 1, 0L, null)
        val content = requireNotNull(OfflineLearningLibrary.open("fractions"))
        val topic = LearningTopic(id = "fractions", localReviewIndices = listOf(1, 2))
        val lesson = content.privateSession(topic, EvaluationType.MINITEST_ADAPTATIVO)
            .copy(showingIntro = false, outcome = result, missedIndices = listOf(2))
        val game = content.privateGame(topic).copy(outcome = result, missedIndices = listOf(0))
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val playing = mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                if (playing.value) MinigameScreen(game, null, 3.0, false, {}, {})
                else LessonPlayerScreen(lesson, null, 0L, 3.0, false, {}, {}, {}, {}, { _, _, _ -> },
                    { playing.value = true })
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("narration_control")
        click("lesson_outcome_done_button")
        click("narration_control")
        val start = "0.95 Tu nota es 3 coma 5 sobre 5. Aprobaste. Ganaste 1 punto de experiencia y 1"
        val reminder = "Próximo repaso mañana. Para recordar."
        compose.runOnIdle {
            assertEquals(listOf(
                "$start Koin. $reminder Corregiste 1 de 2 retos pendientes. Repasa estos retos según su número original. Reto 3. ${content.questions[2].reviewHint}",
                "closed",
                "$start EduCoin. $reminder Ronda 1. ${content.questions[0].reviewHint}"
            ), events)
        }
    }

    @Test fun transcriptKeepsRelativeProgressAcrossReflow() {
        val position = TranscriptPosition()
        val compact = mutableStateOf(false)
        compose.setContent {
            val density = androidx.compose.ui.platform.LocalDensity.current.density
            val scale = if (compact.value) 1.6f else 1f
            CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density, scale)
            ) {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.size(if (compact.value) 180.dp else 320.dp, if (compact.value) 100.dp else 240.dp)
                ) {
                    TranscriptBody("Divide la hoja en cuatro partes iguales.\n".repeat(40), position, "test")
                }
            }
        }
        val scroll = position.scroll
        val original = compose.runOnIdle { scroll.maxValue }
        check(original in 2 until Int.MAX_VALUE)
        compose.runOnIdle { scroll.dispatchRawDelta(original * 0.6f) }
        compose.runOnIdle { compact.value = true }
        compose.runOnIdle {
            check(scroll.maxValue > original)
            assertEquals(0.6f, scroll.value.toFloat() / scroll.maxValue, 0.01f)
            compact.value = false
        }
        compose.runOnIdle {
            assertEquals(original, scroll.maxValue)
            assertEquals(0.6f, scroll.value.toFloat() / original, 0.01f)
        }
    }

    @Test fun longTranscriptResumesOnlyWhileReadingTheSameScript() {
        val restoration = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        var script = "Una hoja dividida en cuatro partes iguales.\n".repeat(60)
        restoration.setContent { NarrationFallback(null, script) }
        fun open() = compose.onNodeWithTag("narration_read").performClick()
        fun dialog() = compose.onNodeWithTag("narration_script")
        fun offset() = dialog().fetchSemanticsNode().config[
            androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange
        ].value()
        fun advance(): Float {
            dialog().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) {
                it(0f, 180f)
            }
            compose.waitForIdle()
            return offset().also { check(it > 0f) }
        }
        open()
        val previous = advance()
        restoration.emulateSavedInstanceStateRestore()
        assertEquals(previous, offset(), 0f)
        script = "Otra actividad. " + script
        restoration.emulateSavedInstanceStateRestore()
        dialog().assertDoesNotExist()
        open()
        assertEquals(0f, offset(), 0f)
        advance()
        compose.onNodeWithText("Cerrar").performClick()
        open()
        assertEquals(0f, offset(), 0f)
    }

    @Test fun transcriptRestoresOnlyForTheSameScriptAndControl() {
        val restoration = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        var script = "Primera pregunta"
        var prefix = "recall"
        restoration.setContent { NarrationFallback(null, script, tagPrefix = prefix) }
        fun open() = compose.onNodeWithTag("${prefix}_read").performClick()
        fun dialog() = compose.onNodeWithTag("${prefix}_script")
        open()
        restoration.emulateSavedInstanceStateRestore()
        dialog().assertTextContains(script)
        compose.onNodeWithText("Cerrar").performClick()
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        dialog().assertDoesNotExist()
        open()
        dialog().assertExists()
        script = "Segunda pregunta"
        restoration.emulateSavedInstanceStateRestore()
        dialog().assertDoesNotExist()
        open()
        dialog().assertTextContains(script)
        prefix = "review"
        restoration.emulateSavedInstanceStateRestore()
        dialog().assertDoesNotExist()
    }

    @Test fun fractionTranscriptFollowsVisibleSheetsWithoutVoice() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events, unavailable = true)
        val prompt = OpenMaicVerifiedFractions.card.recall
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    RecallPrompt(prompt, "fractions")
                }
            }
        }
        fun read(expected: String) {
            compose.onNodeWithTag("narration_read").performScrollTo().performClick()
            compose.onNodeWithTag("narration_script").assertTextContains(expected)
            compose.onNodeWithText("Cerrar").performClick()
        }
        compose.onNodeWithText("Voz no disponible").assertExists()
        read(prompt.question)
        compose.onNodeWithTag("lesson_toggle_hint").performScrollTo().performClick()
        val separate = "${prompt.question} Pista. Imagina dos hojas del mismo tamaño. " +
            "Colorea un medio de una y dos cuartos de la otra. ¿Qué observas al superponerlas?"
        read(separate)
        compose.onNodeWithText("Superponer hojas").performScrollTo().performClick()
        read("${prompt.question} Hojas superpuestas. Las zonas marcadas coinciden. " +
            "Dos cuartos cubren la misma superficie que un medio.")
        compose.onNodeWithText("Separar hojas").performScrollTo().performClick()
        read(separate)
        compose.onNodeWithTag("lesson_toggle_hint").performScrollTo().performClick()
        read(prompt.question)
        compose.runOnIdle { assertEquals(emptyList<String>(), events) }
    }

    @Test fun spacedRecallPrecedesExplanationWithoutSpendingHintsOrScoring() {
        val content = requireNotNull(OfflineLearningLibrary.open("fractions"))
        val topic = LearningTopic(id = "fractions")
        val state = mutableStateOf(content.privateSession(topic, EvaluationType.REPASO_ESPACIADO))
        var starts = 0
        val restoration = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        restoration.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                LessonPlayerScreen(state.value, null, 1L, 3.0, false, { starts++ },
                    { error("Paid hint") }, {}, { error("Grading") },
                    { _, _, _ -> error("Scoring") }, {})
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onNodeWithText(content.card.recall.question).assertExists()
        compose.onNodeWithTag("lesson_start_practice_button").assertDoesNotExist()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("lesson_hint").assertDoesNotExist()
        compose.onNodeWithText("Superponer hojas").assertDoesNotExist()
        click("lesson_toggle_hint")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText(content.card.recall.question).assertExists()
        compose.onNodeWithText(content.card.recall.hint).assertExists()
        compose.onNodeWithTag("narration_read").assertExists()
        compose.onNodeWithText("Hoja 1 · 1/2").assertExists()
        compose.onNodeWithText("Hoja 2 · 2/4").assertExists()
        compose.onNodeWithText("Superponer hojas").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Las zonas marcadas coinciden.", substring = true)
            .performScrollTo().assertIsDisplayed()
        val stacked = "0.95 ${content.card.recall.question} Hojas superpuestas. " +
            "Las zonas marcadas coinciden. Dos cuartos cubren la misma superficie que un medio."
        val separate = "0.95 ${content.card.recall.question} Pista. Imagina dos hojas del mismo tamaño. " +
            "Colorea un medio de una y dos cuartos de la otra. ¿Qué observas al superponerlas?"
        compose.runOnIdle { assertEquals(emptyList<String>(), events) }
        click("narration_control")
        compose.onNodeWithText("Separar hojas").performScrollTo().performClick()
        compose.onNodeWithText("Hoja 2 · 2/4").assertExists()
        compose.runOnIdle { assertEquals(listOf(stacked, "closed"), events) }
        click("narration_control")
        compose.onNodeWithText("Superponer hojas").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(stacked, "closed", separate, "closed"), events) }
        click("lesson_toggle_hint")
        click("lesson_toggle_hint")
        compose.onNodeWithText("Hoja 1 · 1/2").assertExists()
        click("recall_show_lesson")
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("lesson_recall").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, starts) }
        click("lesson_start_practice_button")
        compose.runOnIdle {
            assertEquals(1, starts)
            state.value = content.privateSession(topic, EvaluationType.REPASO_ESPACIADO)
        }
        compose.onNodeWithTag("lesson_recall").assertExists()
        compose.onNodeWithTag("lesson_hint").assertDoesNotExist()
    }

    @Test fun lessonShowsAndReadsFirstRewardAndReviewWithoutRepeatingAmounts() {
        val first = "Recibiste 75 Koins por aprobar este tema por primera vez."
        val review = "Ya recibiste los Koins de este tema. Puedes seguir practicando sin cambiar tu saldo."
        val result = mutableStateOf(AssessmentOutcome(5.0, true, 75L, 30L, listOf(first),
            MasteryStatus.COMPRENDIDO, 1, 0L, null))
        val lesson = requireNotNull(OfflineLearningLibrary.open("fractions"))
            .privateSession(LearningTopic(id = "fractions"), EvaluationType.QUIZ_LECCION)
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                LessonPlayerScreen(lesson.copy(showingIntro = false, outcome = result.value),
                    null, 0L, 3.0, false, {}, {}, {}, {}, { _, _, _ -> }, {})
            }
        }
        for (notice in listOf(first, review)) {
            if (notice == review) compose.runOnIdle {
                result.value = result.value.copy(coinsEarned = 0L, rewardDetails = listOf(review))
            }
            compose.onNodeWithText(notice).performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("narration_control").performScrollTo().performClick()
            compose.runOnIdle {
                assertEquals("0.95 Tu nota es 5 sobre 5. Aprobaste. Ganaste 30 puntos de experiencia. $notice",
                    events.last().substringBefore(" Próximo repaso"))
            }
        }
    }

    @Test fun optionalResultSpeechFollowsGradeRewardsAndNextReview() {
        val result = AssessmentOutcome(3.5, true, 75L, 10L, emptyList(),
            MasteryStatus.COMPRENDIDO, 1, 0L, null)
        val lesson = requireNotNull(OfflineLearningLibrary.open("fractions"))
            .privateSession(LearningTopic(id = "fractions"), EvaluationType.QUIZ_LECCION)
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        val game = mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                if (!game.value) LessonPlayerScreen(lesson.copy(showingIntro = false, outcome = result,
                    lesson = requireNotNull(lesson.lesson).copy(reviewSummary = "1/2 equivale a 2/4.")),
                    null, 0L, 4.0, false, {}, {}, {}, {}, { _, _, _ -> }, { game.value = true })
                else MinigameScreen(MinigameUiState(outcome = result.copy(grade = 2.0, passed = false,
                    coinsEarned = 0L, xpEarned = 0L, nextReviewDays = 3)),
                    null, 3.0, false, {}, {})
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.onNodeWithText("Próximo repaso mañana").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(emptyList<String>(), events) }
        click("narration_control")
        compose.onNode(SemanticsMatcher.expectValue(
            androidx.compose.ui.semantics.SemanticsProperties.StateDescription, "Aprobado")).assertExists()
        click("lesson_outcome_done_button")
        compose.onNodeWithText("Próximo repaso en 3 días").performScrollTo().assertIsDisplayed()
        click("narration_control")
        compose.runOnIdle {
            assertEquals(listOf(
                "0.95 Tu nota es 3 coma 5 sobre 5. Aprobaste. Ganaste 10 puntos de experiencia y 75 Koins. Próximo repaso mañana. Para recordar. un medio equivale a dos cuartos.",
                "closed",
                "0.95 Tu nota es 2 sobre 5. Puedes seguir practicando. Ganaste 0 puntos de experiencia y 0 EduCoins. Próximo repaso en 3 días."
            ), events)
        }
        assertEquals("Próximo repaso hoy", result.copy(nextReviewDays = 0).reviewTiming())
    }

    @Test fun retryHintCanBeReadSilentlyBeforeCheckingOnlyMissedQuestions() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events, unavailable = true)
        val questions = OpenMaicVerifiedSavings.lesson().questions
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                OfflineLessonReader("savings", onExit = {}, modifier = androidx.compose.ui.Modifier.fillMaxSize())
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun next() = compose.onNodeWithTag("offline_next").performClick()
        next()
        questions.forEachIndexed { index, q ->
            compose.onNodeWithTag("retry_hint_${index}_read").assertDoesNotExist()
            val choice = if (index == 0) q.correctIndex else (q.correctIndex + 1) % q.choices.size
            click("offline_option_$choice")
            next()
            next()
        }
        click("lesson_retry_missed")
        for (index in 1..2) {
            val q = questions[index]
            click("retry_hint_${index}_read")
            compose.onNodeWithTag("retry_hint_${index}_script").assertTextEquals(requireNotNull(q.reviewHint))
            compose.onNodeWithText(q.explanation).assertDoesNotExist()
            compose.onNodeWithText("Cerrar").performClick()
            click("offline_option_${q.correctIndex}")
            next()
            compose.onNodeWithTag("retry_hint_${index}_read").assertDoesNotExist()
            next()
        }
        compose.runOnIdle { check(events.isEmpty()) }
    }

    @Test fun evaluationErrorKeepsEditableDraftAndRetryGradesOnlyOnce() {
        val content = requireNotNull(OfflineLearningLibrary.open("equations"))
        val topic = LearningTopic(id = content.card.id, title = content.card.title)
        val session = content.privateSession(topic, EvaluationType.QUIZ_LECCION)
        val lesson = requireNotNull(session.lesson)
        val question = lesson.activities.first().copy(
            kind = com.example.data.model.ActivityKind.OPEN_ENDED, correctAnswer = ""
        )
        val state = MutableStateFlow(session.copy(showingIntro = false, attemptId = "first",
            lesson = lesson.copy(activities = listOf(question))))
        val submissions = mutableListOf<String>()
        val grade = com.example.data.model.OpenAnswerGrade(true, 5.0, "Bien", "Comprueba", "Ejemplo")
        compose.setContent {
            val current = state.collectAsState().value
            LessonPlayerScreen(current, null, 0L, 3.0, false, {}, {}, {}, { answer ->
                runBlocking {
                    repeat(2) {
                        state.evaluateOnce(current) {
                            submissions.add(answer)
                            if (submissions.size == 1) error("Simulated failure")
                            grade
                        }
                    }
                }
            }, { _, _, _ -> }, {}, onRetrySave = { error("Unexpected save") })
        }
        val draft = "Sumo tres a ambos lados."
        val input = compose.onNodeWithTag("open_ended_input")
        val submit = compose.onNodeWithTag("lesson_check_button")
        input.performScrollTo().performTextReplacement(draft)
        submit.performScrollTo().performClick()
        input.assertTextContains(draft)
        compose.onNodeWithText("Reintentar evaluación").assertExists()
        val edited = "$draft Después divido entre cuatro."
        input.performScrollTo().performTextReplacement(edited)
        submit.performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf(draft, edited), submissions)
            assertEquals(grade, state.value.latestOpenGrade)
            check(state.value.evaluationError == null && !state.value.evaluatingOpenAnswer)
        }
    }

    @Test fun openDraftSurvivesSilentHintAndRestorationButNotAnotherAttempt() {
        val content = requireNotNull(OfflineLearningLibrary.open("equations"))
        val topic = LearningTopic(id = content.card.id, title = content.card.title)
        val session = content.privateSession(topic, EvaluationType.QUIZ_LECCION)
        val lesson = requireNotNull(session.lesson)
        val question = lesson.activities.first().copy(
            kind = com.example.data.model.ActivityKind.OPEN_ENDED, correctAnswer = ""
        )
        val state = mutableStateOf(session.copy(showingIntro = false, attemptId = "first",
            lesson = lesson.copy(activities = listOf(question))))
        val events = mutableListOf<String>()
        val factory = recordingFactory(events, unavailable = true)
        val restoration = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        restoration.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                LessonPlayerScreen(state.value, null, 0L, 3.0, false, {},
                    { state.value = state.value.copy(showHint = true) }, {},
                    { error("Reading must not submit") }, { _, _, _ -> }, {})
            }
        }
        val draft = "Primero sumo tres a ambos lados."
        fun input() = compose.onNodeWithTag("open_ended_input")
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        input().performScrollTo().performTextReplacement(draft)
        click("lesson_hint_button")
        click("narration_read")
        compose.onNodeWithTag("narration_script").assertTextContains("Pista.", substring = true)
        compose.onNodeWithText("Cerrar").performClick()
        input().assertTextContains(draft)
        restoration.emulateSavedInstanceStateRestore()
        input().assertTextContains(draft)
        compose.runOnIdle { state.value = state.value.copy(attemptId = "second") }
        input().assert(hasText(draft).not())
        compose.runOnIdle { check(events.isEmpty()) }
    }

    @Test fun pendingHintLocksCloseAndPreventsAnotherDebit() {
        val content = requireNotNull(OfflineLearningLibrary.open("equations"))
        val topic = LearningTopic(id = content.card.id, title = content.card.title)
        val state = mutableStateOf(content.privateSession(topic, EvaluationType.QUIZ_LECCION)
            .copy(showingIntro = false, showHint = true))
        val factory = recordingFactory(mutableListOf<String>())
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                LessonPlayerScreen(state.value, null, 2L, 3.0, false, {}, {}, {}, {},
                    { _, _, _ -> error("Advance") }, { error("Close") },
                    onExtraHint = { state.value = state.value.copy(extraHintPending = true) })
            }
        }
        compose.onNodeWithTag("lesson_extra_hint").performScrollTo().performClick()
        compose.onNodeWithTag("lesson_close_button").assertIsNotEnabled()
        compose.onNodeWithTag("lesson_extra_hint").assertDoesNotExist()
        compose.runOnIdle { state.value = state.value.copy(extraHintPending = false, showExtraHint = true) }
        compose.onNodeWithTag("lesson_close_button").assertIsEnabled()
        compose.onNodeWithTag("lesson_extra_hint").assertDoesNotExist()
    }

    @Test fun equationSpeechIncludesVisibleHelpAndExplainsOnlyAfterChecking() {
        val content = requireNotNull(OfflineLearningLibrary.open("equations"))
        val topic = LearningTopic(id = content.card.id, title = content.card.title)
        val state = mutableStateOf(content.privateSession(topic, EvaluationType.QUIZ_LECCION)
            .copy(showingIntro = false, currentActivityIndex = 1))
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                LessonPlayerScreen(state.value, null, 0L, 3.0, false, {},
                    { state.value = state.value.copy(showHint = true) },
                    { state.value = state.value.copy(showAlternativeExample = true) },
                    {}, { _, _, _ -> state.value = state.value.copy(currentActivityIndex = 2,
                        showHint = false, showAlternativeExample = false) }, {})
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("narration_control")
        click("lesson_hint_button")
        click("narration_read")
        compose.onNodeWithTag("narration_script")
            .assertTextContains("Pista. ${content.questions[1].reviewHint}", substring = true)
            .assert(hasText("Explicación.", substring = true).not())
        compose.onNodeWithText("Cerrar").performClick()
        click("narration_control")
        click("lesson_alt_example_button")
        click("narration_control")
        click("activity_option_0")
        click("lesson_check_button")
        click("narration_control")
        click("lesson_next_button")
        click("narration_control")
        compose.runOnIdle {
            val prompt = "0.95 ¿Qué valor de equis satisface 4 por equis menos 3 igual a 17?\n\n3 coma 5. 20. 5"
            val hint = "$prompt\n\nPista. ${content.questions[1].reviewHint}"
            val example = "\n\nOtro ejemplo. " + content.example.spokenNotation()
            val solution = "\n\nExplicación. Suma 3 a ambos lados y obtienes 4 por equis igual a 20. Divide entre 4. Al sustituir, 4 por 5 menos 3 igual a 17."
            val next = "0.95 ${content.questions[2].prompt}\n\n2 por 9 más 4 igual a 22. 2 por abre paréntesis 9 más 4 cierra paréntesis igual a 26. 9 más 4 igual a 13"
            assertEquals(listOf(prompt, "closed", hint, "closed", hint + example, "closed",
                hint + solution + example, "closed", next), events)
        }
    }

    @Test fun fractionGameSpeaksUnsimplifiedChoicesAndOnlyRevealsFeedbackAfterAnswer() {
        val content = requireNotNull(OfflineLearningLibrary.open("fractions"))
        val topic = LearningTopic(id = content.card.id, title = content.card.title)
        val state = mutableStateOf(content.privateGame(topic))
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                MinigameScreen(state.value, null, 3.0, false, { won ->
                    state.value = requireNotNull(RoundSubmission(state.value, won).claim(MutableStateFlow(state.value)))
                }, {})
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("narration_control")
        compose.onNodeWithText("2/4").performScrollTo().assertIsDisplayed()
        click("minigame_option_1")
        click("narration_control")
        click("minigame_next_button")
        click("narration_control")
        click("minigame_option_3")
        click("narration_control")
        compose.runOnIdle {
            val first = "0.95 ¿Cuál representa la misma cantidad que un medio?\n\nun cuarto. dos cuartos. tres cuartos. dos tercios"
            val second = "0.95 Si multiplicas el numerador y el denominador de dos tercios por 3, ¿qué obtienes?\n\ndos novenos. cinco sextos. seis tercios. seis novenos"
            assertEquals(listOf(first, "closed",
                "$first\n\ndos cuartos equivale a un medio porque ambos números se obtienen multiplicando por 2.",
                "closed", second, "closed",
                "$second\n\n2 por 3 igual a 6 y 3 por 3 igual a 9. La cantidad representada se conserva."), events)
        }
    }

    @Test fun gameNarrationStopsOnPauseAnswerAndAdvanceAndReadsOnlyVisibleFeedback() {
        val content = requireNotNull(OfflineLearningLibrary.open("main-idea"))
        val topic = LearningTopic(id = content.card.id, title = content.card.title)
        val state = mutableStateOf(content.privateGame(topic))
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                MinigameScreen(state.value, null, 3.0, false, { won ->
                    state.value = requireNotNull(RoundSubmission(state.value, won).claim(MutableStateFlow(state.value)))
                }, {})
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun script(index: Int): String {
            val q = content.questions[index]
            return "0.95 " + listOfNotNull(q.passage, q.prompt, q.choices.joinToString(". ")).joinToString("\n\n")
        }
        val first = content.questions.first()
        click("narration_control")
        compose.onNodeWithText("Pausar").performClick()
        compose.onNodeWithTag("narration_control").assertDoesNotExist()
        compose.onNodeWithText("Reanudar partida").performClick()
        click("narration_control")
        click("minigame_option_${(first.correctIndex + 1) % first.choices.size}")
        click("narration_control")
        click("minigame_next_button")
        click("narration_control")
        compose.runOnIdle {
            val explained = script(0) + "\n\n" + first.explanation + "\n\n" + requireNotNull(first.reviewHint)
            assertEquals(listOf(script(0), "closed", script(0), "closed", explained, "closed", script(1)), events)
        }
    }

    @Test fun refreshRetryKeepsRoomRewardAndOriginalOutcome() {
        val content = requireNotNull(OfflineLearningLibrary.open("fractions"))
        val activities = content.privateActivities()
        val lesson = GeneratedLesson(
            topicId = content.card.id, topicTitle = content.card.title, lessonIndex = 0,
            lessonTitle = content.card.title, evaluationType = EvaluationType.QUIZ_LECCION,
            approachUsed = "lectura", estimatedMinutes = 5, microIntroTitle = content.card.title,
            microIntroBody = content.intro, colombianExample = content.example,
            petEncouragement = "Vamos", activities = activities
        )
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), KianiDatabase::class.java
        ).build()
        try {
            val repo = KianiEducationRepository(db)
            val id = runBlocking { repo.register("Estudiante", "autodidacta") }
            val pending = LessonSessionUiState(lesson = lesson, showingIntro = false,
                currentActivityIndex = activities.lastIndex, correctCount = activities.size,
                loading = true, attemptId = "retry")
            val failed = runBlocking {
                repo.addTopics(id, "Matematicas")
                pending.finishPrivateSave({
                    repo.recordPractice(id, "retry", "fractions", lesson.evaluationType,
                        activities.size, activities.size)
                }, { error("Fallo de lectura tras confirmar Room") })
            }
            val flow = MutableStateFlow(failed)
            compose.setContent {
                LessonPlayerScreen(failed, null, 0L, 3.0, false, {}, {}, {}, {},
                    { _, _, _ -> }, {}, onRetrySave = { failed.retrySave(flow) })
            }
            compose.onNodeWithText("Práctica guardada").assertExists()
            compose.onNodeWithText("Actualizar progreso").performClick()
            compose.waitForIdle()
            assertEquals(true, flow.value.loading)
            runBlocking {
                val done = flow.value.finishPrivateSave({ error("Segunda escritura") },
                    { repo.dashboard(id) })
                assertEquals(75L, requireNotNull(done.outcome).coinsEarned)
                assertEquals(75L, repo.offlineWallet(id).balance)
                assertEquals(1, repo.learning(id).second.size)
            }
        } finally { db.close() }
    }

    @Test fun lessonSpeechTracksOnlyVisibleHelpAndStopsOldAudio() {
        val content = requireNotNull(OfflineLearningLibrary.open("main-idea"))
        val activities = content.privateActivities()
        val lesson = GeneratedLesson(
            topicId = content.card.id, topicTitle = content.card.title, lessonIndex = 0,
            lessonTitle = content.card.title, evaluationType = EvaluationType.QUIZ_LECCION,
            approachUsed = "lectura", estimatedMinutes = 5, microIntroTitle = content.card.title,
            microIntroBody = content.intro, colombianExample = content.example,
            petEncouragement = "Vamos", activities = activities
        )
        val state = mutableStateOf(LessonSessionUiState(lesson = lesson, showingIntro = false))
        val events = mutableListOf<String>()
        val factory = recordingFactory(events)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                LessonPlayerScreen(state.value, null, 0L, 3.0, false, {},
                    { state.value = state.value.copy(showHint = true) },
                    { state.value = state.value.copy(showAlternativeExample = !state.value.showAlternativeExample) },
                    {}, { _, _, _ -> }, {})
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        val activity = activities.first()
        val prompt = listOf(activity.prompt, activity.contextCard, activity.options.joinToString(". "))
            .joinToString("\n\n")
        val hinted = "$prompt\n\nPista. ${activity.hint}"
        click("narration_control")
        click("lesson_hint_button")
        compose.onNodeWithTag("lesson_hint_button").assertIsNotEnabled()
        click("narration_control")
        click("lesson_alt_example_button")
        click("narration_control")
        click("lesson_alt_example_button")
        click("narration_control")
        compose.runOnIdle {
            assertEquals(listOf("0.95 $prompt", "closed", "0.95 $hinted", "closed",
                "0.95 $hinted\n\nOtro ejemplo. ${content.example}", "closed", "0.95 $hinted"), events)
        }
    }

    @Test fun balancesRemainReadableWithoutStartingSpeech() = checkBalances(false)

    @Test fun balancesRemainReadableWhenVoiceFails() = checkBalances(true)

    private fun checkBalances(unavailable: Boolean) {
        val course = mutableStateOf("budget")
        val events = mutableListOf<String>()
        val factory = recordingFactory(events, unavailable)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                androidx.compose.runtime.key(course.value) {
                    OfflineLessonReader(course.value, onExit = {})
                }
            }
        }
        fun read(label: String, expected: String) {
            compose.onNodeWithTag("balance_read").assertTextEquals(label).performScrollTo().performClick()
            compose.onNodeWithTag("balance_script").assertTextEquals(expected)
            compose.onNodeWithText("Cerrar").performClick()
            compose.onNodeWithTag("balance_script").assertDoesNotExist()
        }
        read("Leer reparto", "Después de los gastos quedan 220. Reservas 70 y tienes 150 disponibles.")
        compose.onNodeWithText("Reservar 50 más").performScrollTo().performClick()
        read("Leer reparto", "Después de los gastos quedan 220. Reservas 120 y tienes 100 disponibles.")
        compose.runOnIdle { course.value = "savings" }
        read("Leer ahorro", "Ahorro inicial. Llevas 70 de 200. Te faltan 130.")
        repeat(5) { compose.onNodeWithText("Avanzar una semana").performScrollTo().performClick() }
        read("Leer ahorro", "Semana 5. Aportaste 10. Llevas 200 de 200. ¡Meta alcanzada!")
        compose.runOnIdle { assertEquals(emptyList<String>(), events) }
    }

    @Test fun financeAudioTracksChangesAndStopsObsoleteBalances() {
        val events = mutableListOf<String>()
        val course = mutableStateOf("budget")
        val factory = recordingFactory(events)
        val rate = mutableStateOf(.8f)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                androidx.compose.runtime.key(course.value) {
                    OfflineLessonReader(course.value, onExit = {}, narrationSpeed = rate)
                }
            }
        }
        fun click(label: String) = compose.onNodeWithText(label, substring = true).performScrollTo().performClick()
        click("Escuchar reparto")
        click("Reservar 50 más")
        compose.onNodeWithTag("balance_speed").assertTextContains("0,8×")
        click("Escuchar reparto")
        compose.runOnIdle { course.value = "savings" }
        repeat(4) { click("Avanzar una semana") }
        click("Escuchar ahorro")
        click("Avanzar una semana")
        click("Escuchar ahorro")
        compose.runOnIdle {
            assertEquals(listOf(
                "0.8 Después de los gastos quedan 220. Reservas 70 y tienes 150 disponibles.",
                "closed",
                "0.8 Después de los gastos quedan 220. Reservas 120 y tienes 100 disponibles.",
                "closed",
                "0.8 Semana 4. Aportaste 30. Llevas 190 de 200. Te faltan 10.",
                "closed",
                "0.8 Semana 5. Aportaste 10. Llevas 200 de 200. ¡Meta alcanzada!"
            ), events)
        }
    }

    @Test fun changingResourceClosesPreviousTranscript() {
        val script = mutableStateOf("Una gota de agua. ".repeat(90))
        compose.setContent {
            androidx.compose.foundation.layout.Column {
                NarrationFallback("Voz no disponible", script.value)
            }
        }
        compose.onNodeWithTag("narration_read").performClick()
        compose.onNodeWithTag("narration_script").assertTextEquals(script.value)
        compose.runOnIdle { script.value = "El agua se evapora." }
        compose.onNodeWithTag("narration_script").assertDoesNotExist()
        compose.onNodeWithTag("narration_read").performClick()
        compose.onNodeWithTag("narration_script").assertTextEquals(script.value)
        compose.onNodeWithText("Cerrar").performClick()
        compose.onNodeWithTag("narration_script").assertDoesNotExist()
    }

    @Test fun fractionAndLessonShareSpeedAndStopBeforeSwitchingAudio() {
        val events = mutableListOf<String>()
        val factory = recordingFactory(events, trackStops = true)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                OfflineLessonReader("fractions", onExit = {}, modifier = androidx.compose.ui.Modifier.fillMaxSize())
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        val lesson = requireNotNull(OfflineLearningLibrary.open("fractions")).speech()
        click("narration_control")
        click("arepa_speed")
        compose.runOnIdle { assertEquals(listOf("0.95 $lesson", "stopped"), events) }
        compose.onNodeWithTag("narration_speed").assertTextEquals("1,15×")
        click("arepa_control")
        click("narration_control")
        compose.runOnIdle {
            assertEquals(listOf("1.15 Una de dos partes está marcada. Es la mitad de la arepa.",
                "stopped", "1.15 $lesson"), events.takeLast(3))
        }
        click("arepa_control")
        compose.runOnIdle { assertEquals("stopped", events[events.lastIndex - 1]) }
        compose.onNodeWithText("Dividir en cuatro partes").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("closed", events.last()) }
        click("arepa_control")
        compose.runOnIdle {
            assertEquals("1.15 Dos de cuatro partes están marcadas. Dos cuartos equivalen a una mitad.", events.last())
        }
    }

    private fun recordingFactory(events: MutableList<String>, unavailable: Boolean = false, trackStops: Boolean = false):
        (android.content.Context) -> NarrationPlayer = {
            object : NarrationPlayer {
                override val preparing = false
                override var playing = false
                override val message: String? = if (unavailable) "Voz no disponible" else null
                override fun play(text: String, speed: Float) {
                    events.add("$speed $text")
                    playing = true
                }
                override fun stop() {
                    if (trackStops && playing) events.add("stopped")
                    playing = false
                }
                override fun close() {
                    if (playing) events.add("closed")
                    playing = false
                }
            }
        }

    private fun mountRecovery(course: PracticeCourse, unavailable: Boolean = false): List<String> {
        val events = mutableListOf<String>()
        val rate = mutableStateOf(.8f)
        val factory = recordingFactory(events, unavailable)
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                    RecoveryExplanation(course, rate)
                }
            }
        }
        return events
    }

    @Test fun reflectionReturnsToPendingChallengesWithoutChangingWalletOrHistory() {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), KianiDatabase::class.java
        ).build()
        try {
            val repo = KianiEducationRepository(db)
            val type = EvaluationType.MINITEST_ADAPTATIVO
            val id = runBlocking {
                val owner = repo.register("Estudiante", "autodidacta")
                repo.addTopics(owner, "Matematicas")
                repo.saveFinalPractice(owner, "prior", "fractions", type, 1, 3, listOf(1, 2))
                owner
            }
            val content = requireNotNull(OfflineLearningLibrary.open("fractions"))
            fun topic() = runBlocking { repo.learning(id).first.single { it.id == "fractions" } }
            val balance = runBlocking { repo.offlineWallet(id).balance }
            val state = mutableStateOf(content.privateSession(topic(), type))
            val factory = recordingFactory(mutableListOf(), unavailable = true)
            compose.setContent {
                CompositionLocalProvider(LocalNarrationFactory provides factory) {
                    LessonPlayerScreen(state.value, null, 0L, 3.0, false,
                        { state.value = state.value.copy(showingIntro = false) },
                        { error("Unexpected paid hint") }, {}, { error("Unexpected submission") },
                        { _, _, _ -> error("Unexpected result") }, {})
                }
            }
            fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
            click("recovery_toggle")
            compose.onNodeWithTag("recovery_draft").performScrollTo()
                .performTextReplacement("Dos cuartos forman la mitad.")
            click("recovery_check")
            compose.onNodeWithTag("recovery_feedback").assertExists()
            click("recovery_toggle")
            compose.onNodeWithTag("lesson_pending_order").assertTextContains("(2, 3)", substring = true)
            click("lesson_start_practice_button")
            compose.onNodeWithText(content.questions[1].prompt).assertExists()
            compose.onNodeWithTag("recovery_draft").assertDoesNotExist()
            assertEquals(listOf("local_1", "local_2", "local_0"),
                requireNotNull(state.value.lesson).activities.map { it.id })
            assertEquals(listOf(1, 2), topic().localReviewIndices)
            runBlocking {
                assertEquals(balance, repo.offlineWallet(id).balance)
                assertEquals(1, repo.learning(id).second.size)
            }
        } finally {
            db.close()
        }
    }

    @Test fun privateIntroReviewsAnExplanationWithoutSubmittingOrSpeakingTheDraft() {
        val content = requireNotNull(OfflineLearningLibrary.open("citizenship"))
        val topic = LearningTopic(id = content.card.id, title = content.card.title)
        val session = content.privateSession(topic, EvaluationType.QUIZ_LECCION)
        val events = mutableListOf<String>()
        val factory = recordingFactory(events, unavailable = true)
        var started = false
        compose.setContent {
            CompositionLocalProvider(LocalNarrationFactory provides factory) {
                LessonPlayerScreen(session, null, 0L, 3.0, false, { started = true },
                    {}, {}, { error("Unexpected submission") }, { _, _, _ -> error("Unexpected score") }, {})
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("recovery_toggle")
        val draft = "Escucharía y propondría un acuerdo pero ignoraría sus derechos."
        compose.onNodeWithTag("recovery_draft").performScrollTo().performTextReplacement(draft)
        click("recovery_check")
        val hint = requireNotNull(PracticeCourse.CITIZENSHIP.openResponse().partialHint(draft))
        compose.onNodeWithTag("recovery_feedback").assertTextEquals(hint)
        click("lesson_reflection_read")
        compose.onNodeWithTag("lesson_reflection_script").assertTextEquals(hint.forPracticeSpeech())
        compose.onNodeWithText("Cerrar").performClick()
        click("recovery_toggle")
        click("recovery_toggle")
        compose.onNodeWithTag("recovery_draft").assert(hasText(draft).not())
        compose.onNodeWithTag("recovery_feedback").assertDoesNotExist()
        compose.runOnIdle { check(!started && events.isEmpty()) }
        click("lesson_start_practice_button")
        compose.runOnIdle { check(started) }
    }

    @Test fun citizenshipCorrectsContradictionsBeforeShowingTheExample() {
        val course = PracticeCourse.CITIZENSHIP
        val events = mountRecovery(course)
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("recovery_toggle")
        val unsafe = "Escucharía y propondría un acuerdo pero ignoraría sus derechos."
        for (draft in listOf(unsafe, unsafe.replace("pero", "pero no"))) {
            compose.onNodeWithTag("recovery_draft").performScrollTo().performTextReplacement(draft)
            click("recovery_check")
            click("narration_control")
        }
        click("recovery_toggle")
        val task = course.openResponse()
        compose.runOnIdle {
            assertEquals(listOf("0.8 ${requireNotNull(task.partialHint(unsafe)).forPracticeSpeech()}", "closed",
                "0.8 ${task.explanation.forPracticeSpeech()}", "closed"), events)
        }
    }

    @Test fun problemSolvingUpdatesTheHintAsThePlanDevelops() {
        val events = mountRecovery(PracticeCourse.PROBLEM_SOLVING, unavailable = true)
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("recovery_toggle")
        val goal = "Mi objetivo es llegar a clase a tiempo."
        val plan = "$goal Comparo dos opciones de transporte."
        for ((draft, expected) in listOf(goal to "Compara dos opciones", plan to "comprobarías el resultado")) {
            compose.onNodeWithTag("recovery_draft").performScrollTo().performTextReplacement(draft)
            click("recovery_check")
            compose.onNodeWithTag("recovery_feedback").assertTextContains(expected, substring = true)
            click("narration_read")
            compose.onNodeWithTag("narration_script").assertTextContains(expected, substring = true)
            compose.onNodeWithText("Cerrar").performClick()
        }
        compose.runOnIdle { assertEquals(emptyList<String>(), events) }
    }

    @Test fun safetyNarrationDropsDigitsAndReturnsToPrompt() {
        val course = PracticeCourse.DIGITAL_SAFETY
        val task = course.openResponse()
        val events = mountRecovery(course)
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("recovery_toggle")
        val partial = "No compartiría el código."
        for (draft in listOf(partial, "$partial 12 34")) {
            compose.onNodeWithTag("recovery_draft").performScrollTo().performTextReplacement(draft)
            click("recovery_check")
            click("narration_control")
        }
        compose.onNodeWithTag("recovery_feedback").assertTextContains("Borramos el borrador", substring = true)
        click("recovery_toggle")
        compose.runOnIdle {
            assertEquals(listOf("0.8 ${requireNotNull(task.partialHint(partial)).forPracticeSpeech()}", "closed",
                "0.8 ${task.prompt.forPracticeSpeech()}", "closed"), events)
        }
    }

    @Test fun budgetDraftAdvancesFromExpensesToBalanceWithoutReadingAmounts() {
        val events = mountRecovery(PracticeCourse.BUDGET)
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("recovery_toggle")
        val drafts = listOf("Ingresos de 850", "Ingresos de 850 y gastos de 600")
        for (draft in drafts) {
            compose.onNodeWithTag("recovery_draft").performScrollTo().performTextReplacement(draft)
            click("recovery_check")
            click("narration_control")
        }
        click("recovery_toggle")
        compose.runOnIdle {
            val task = PracticeCourse.BUDGET.openResponse()
            assertEquals(drafts.flatMap {
                listOf("0.8 ${requireNotNull(task.partialHint(it)).forPracticeSpeech()}", "closed")
            }, events)
        }
    }

    @Test fun unavailableVoiceShowsOnlyCurrentReadingMaterial() {
        val course = PracticeCourse.READING
        val task = course.openResponse()
        val events = mountRecovery(course, unavailable = true)
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun read(label: String, expected: String) {
            compose.onNodeWithTag("narration_read").assertTextEquals(label)
            click("narration_read")
            compose.onNodeWithTag("narration_script").assertTextEquals(expected.forPracticeSpeech())
            compose.onNodeWithText("Cerrar").performClick()
        }
        fun edit(value: String) {
            compose.onNodeWithTag("recovery_draft").performScrollTo().performTextReplacement(value)
            compose.onNodeWithTag("recovery_feedback").assertDoesNotExist()
            read("Leer la consigna de Mochi", task.prompt)
            click("recovery_check")
        }
        click("recovery_toggle")
        val clue = "Mi respuesta privada usa pistas del texto."
        val guess = "Una suposición agrega algo sin respaldo."
        for (draft in listOf(clue, guess)) {
            edit(draft)
            read("Leer la pista de Mochi", requireNotNull(task.partialHint(draft)))
        }
        edit("$clue $guess")
        read("Leer el ejemplo de Mochi", task.explanation)
        edit("privado@example.org")
        read("Leer la consigna de Mochi", task.prompt)
        compose.runOnIdle { assertEquals(emptyList<String>(), events) }
    }

    @Test fun readingNarratesOnlyCatalogHintsAndDiscardsPrivateInput() {
        val course = PracticeCourse.READING
        val task = course.openResponse()
        val events = mountRecovery(course)
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun review(draft: String) {
            compose.onNodeWithTag("recovery_draft").performScrollTo().performTextReplacement(draft)
            click("recovery_check")
            click("narration_control")
        }
        click("recovery_toggle")
        val clue = "Mi borrador A menciona pistas del texto."
        val guess = "Mi borrador B menciona una suposición."
        review(clue)
        review(guess)
        review("$clue $guess")
        review("Mi correo privado es ejemplo@example.org")
        compose.onNodeWithTag("recovery_feedback").assertTextContains("Borramos el borrador", substring = true)
        click("recovery_toggle")
        compose.runOnIdle {
            val catalog = listOf(requireNotNull(task.partialHint(clue)), requireNotNull(task.partialHint(guess)),
                task.explanation, task.prompt)
            assertEquals(catalog.flatMap { listOf("0.8 ${it.forPracticeSpeech()}", "closed") }, events)
        }
    }

    @Test fun recoveryReadsOnlyCatalogTextAndClosesActivePlayback() {
        val course = PracticeCourse.PERCENTAGE
        val task = course.openResponse()
        val events = mountRecovery(course)
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("recovery_toggle")
        compose.onNodeWithTag("recovery_draft").performScrollTo().performTextReplacement("Mi borrador privado")
        click("narration_control")
        click("recovery_check")
        click("narration_control")
        click("recovery_toggle")
        compose.runOnIdle {
            assertEquals(listOf("0.8 ${task.prompt.forPracticeSpeech()}", "closed",
                "0.8 ${task.explanation.forPracticeSpeech()}", "closed"), events)
        }
    }

    @Test fun backgroundStopsSpeechAndRequiresANewForegroundClick() {
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry(this)
        }
        val events = mutableListOf<String>()
        val player = object : NarrationPlayer {
            override val preparing = false
            override var playing = false
            override val message: String? = null
            override fun play(text: String, speed: Float) {
                events.add(text)
                playing = true
            }
            override fun stop() {
                if (playing) events.add("stop")
                playing = false
            }
            override fun close() = stop()
        }
        val factory: (android.content.Context) -> NarrationPlayer = { player }
        fun move(state: Lifecycle.State) = compose.runOnIdle { owner.lifecycle.currentState = state }
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalNarrationFactory provides factory) {
                NarrationControl("Consigna")
            }
        }
        move(Lifecycle.State.RESUMED)
        val button = compose.onNodeWithTag("narration_control")
        button.performClick()
        move(Lifecycle.State.STARTED)
        compose.runOnIdle { assertEquals(listOf("Consigna", "stop"), events) }
        button.performClick()
        move(Lifecycle.State.CREATED)
        button.performClick()
        move(Lifecycle.State.RESUMED)
        compose.runOnIdle { assertEquals(listOf("Consigna", "stop"), events) }
        button.performClick()
        compose.runOnIdle { assertEquals(listOf("Consigna", "stop", "Consigna"), events) }
    }
}
