package com.example.data.ai

import android.content.Context
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.BuildConfig
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.single
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opt-in physical-device smoke test. Uses the production adapter with real weights,
 * no mocked engine, no account, no network fallback or automatic download.
 * A missing model is a failure when the operator explicitly requests this test.
 */
@RunWith(AndroidJUnit4::class)
class RealLocalInferenceTest {
    @Test fun installedModelGeneratesTwoEducationalAnswers() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        assumeTrue("Opt in using -e kianiRealInference true",
            InstrumentationRegistry.getArguments().getString("kianiRealInference") == "true")
        check(BuildConfig.DEBUG) { "Private debug build only" }
        val context: Context = instrumentation.targetContext.applicationContext
        val model = requireNotNull(createExperimentalLocalTutor(context,remoteConfigured=false)) {
            "Compile with -PkianiLocalAi=true."
        }
        assertTrue("Install a verified model first and free sufficient RAM. No model download is performed by the test.",model.shouldUseLocal())
        val questions = listOf(
            "Explica en español cómo la luz ayuda a una planta a producir materia orgánica. Da un ejemplo breve.",
            "Explica en español por qué verificar una fuente antes de compartir una noticia es importante."
        )
        val history = mutableListOf<LearningTextGateway.Message>()
        for (question in questions) {
            val start = SystemClock.elapsedRealtime()
            // Timeout is cooperative; native cancellation must be verified separately on device.
            val answer = withTimeout(180_000L) { model.answer(22,"Ciencias y ciudadanía",history.toList(),question).single() }
            assertTrue("Empty or very short terminal response",answer.length >= 20)
            assertTrue("Output exceeded adapter budget",answer.length <= LocalGenerationBoundary.MAX_ANSWER_CHARS)
            assertFalse("Unexpected generic safety refusal",answer.contains("No puedo completar esta consulta"))
            // Record only metrics. Do not log the student's data or generated text.
            android.util.Log.i("KianiRealInference","terminal chars=${answer.length}; elapsedMs=${SystemClock.elapsedRealtime()-start}")
            history.add(LearningTextGateway.Message("user",question))
            history.add(LearningTextGateway.Message("assistant",answer))
        }
    }
}
