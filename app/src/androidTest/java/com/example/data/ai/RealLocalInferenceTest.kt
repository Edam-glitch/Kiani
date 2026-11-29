package com.example.data.ai

import android.os.Build
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/** Opt-in test of the debug app adapter and verified, preinstalled GGUF weights. */
@RunWith(AndroidJUnit4::class)
class RealLocalInferenceTest {
    private data class Case(val id: String, val evidence: List<Regex>)

    @Test fun installedModelGeneratesCurriculumDrafts() = runBlocking {
        val arguments = InstrumentationRegistry.getArguments()
        assumeTrue("Opt in using -e kianiRealInference true", arguments.getString("kianiRealInference") == "true")
        check(BuildConfig.DEBUG) { "Private debug build only" }
        val context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
        val latest = AtomicReference<LocalInferenceRun>()
        val model = requireNotNull(createExperimentalLocalTutor(context, remoteConfigured = false, onGeneration = latest::set)) {
            "Compile with -PkianiLocalAi=true."
        }
        assertTrue("Install a verified model and free sufficient RAM.", model.shouldUseLocal())
        assertNull(AdaptiveLessonDraft.generate(model, 17, "fractions", "example"))
        assertNull(AdaptiveLessonDraft.generate(model, null, "fractions", "example"))
        assertNull(latest.get())

        val cases = listOf(
            Case("fractions", listOf(Regex("numerador", RegexOption.IGNORE_CASE), Regex("denominador", RegexOption.IGNORE_CASE))),
            Case("ecosystem", listOf(Regex("productor", RegexOption.IGNORE_CASE), Regex("consumidor", RegexOption.IGNORE_CASE))),
            Case("sources", listOf(Regex("fuentes?", RegexOption.IGNORE_CASE), Regex("evidencia|autor|fecha", RegexOption.IGNORE_CASE))),
            Case("percent", listOf(Regex("precio", RegexOption.IGNORE_CASE), Regex("cien|100|%", RegexOption.IGNORE_CASE)))
        )
        val evidence = File(context.cacheDir, "kiani-inference-evidence.txt")
        evidence.writeText("Android ${Build.VERSION.SDK_INT} ${Build.SUPPORTED_ABIS.joinToString()} ${Build.MODEL}\n")
        val failures = mutableListOf<String>()
        val requestedModel = arguments.getString("kianiExpectedModel")
        for ((index, case) in (cases + cases).withIndex()) {
            latest.set(null)
            val baselinePss = Debug.getPss()
            val peakPss = AtomicLong(baselinePss)
            val sampler = launch(Dispatchers.IO) {
                while (true) {
                    peakPss.accumulateAndGet(Debug.getPss(), ::maxOf)
                    delay(100)
                }
            }
            val start = SystemClock.elapsedRealtime()
            val draft = try {
                withTimeoutOrNull(180_000L) { AdaptiveLessonDraft.generate(model, 22, case.id, "example") }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                failures.add("${case.id}: ${exception.javaClass.simpleName}")
                null
            } finally {
                sampler.cancelAndJoin()
            }
            val run = latest.get()
            val elapsed = SystemClock.elapsedRealtime() - start
            val evidenceHits = draft?.let {
                val material = "${it.explanation} ${it.example}"
                case.evidence.count { marker -> marker.containsMatchIn(material) }
            } ?: 0
            val line = "run=${index + 1} case=${case.id} model=${run?.modelId} tokens=${run?.tokens} " +
                "loadMs=${run?.loadMs} prefillMs=${run?.prefillMs} decodeMs=${run?.decodeMs} totalMs=$elapsed " +
                "context=${run?.contextTokens} batch=${run?.batchSize} threads=${run?.threads} " +
                "baselinePssKiB=$baselinePss peakPssKiB=${peakPss.get()} afterPssKiB=${Debug.getPss()} " +
                "valid=${draft != null} curriculumTerms=$evidenceHits/${case.evidence.size}"
            Log.i("KianiRealInference", line)
            evidence.appendText("$line\n${draft ?: "Sin borrador válido"}\n")
            if (run == null || draft == null) failures.add("${case.id}: no native five-section draft")
            if (requestedModel != null) assertEquals(requestedModel, run?.modelId)
        }

        val cancelled = launch { AdaptiveLessonDraft.generate(model, 22, "fractions", "example") }
        delay(300)
        cancelled.cancelAndJoin()
        latest.set(null)
        val recovered = withTimeout(180_000L) { AdaptiveLessonDraft.generate(model, 22, "fractions", "example") }
        assertTrue("No native draft after cancellation.", recovered != null && latest.get() != null)
        assertTrue(failures.joinToString(), failures.isEmpty())
    }
}
