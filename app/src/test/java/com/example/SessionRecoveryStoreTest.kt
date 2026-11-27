package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.LearningApproach
import com.example.data.preferences.SessionRecoveryStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SessionRecoveryStoreTest {

    private lateinit var store: SessionRecoveryStore

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        store = SessionRecoveryStore(context)
        store.clearDiagnosticCheckpoint()
    }

    @Test
    fun `checkpoint saves, reloads, isolates by userId, sanitizes invalid steps, and clears cleanly`() = runBlocking {
        val rawAnswers = listOf(
            // Out-of-order, duplicate stepIndex=1, out-of-range steps (-1, 99), unknown approach
            DiagnosticAnswerRecord(
                stepIndex = 2,
                categoryLabel = "Razonamiento",
                questionText = "Pregunta 3",
                selectedOptionText = "Opción C",
                approachTag = "problemas",
                solvedCorrectly = true
            ),
            DiagnosticAnswerRecord(
                stepIndex = 0,
                categoryLabel = "Caso práctico",
                questionText = "Pregunta 1",
                selectedOptionText = "Opción A",
                approachTag = "experiencial",
                solvedCorrectly = true
            ),
            DiagnosticAnswerRecord(
                stepIndex = 1,
                categoryLabel = "Memoria",
                questionText = "Pregunta 2",
                selectedOptionText = "Opción B",
                approachTag = "enfoque_invalido_xyz",
                solvedCorrectly = false
            ),
            DiagnosticAnswerRecord(
                stepIndex = 1,
                categoryLabel = "Duplicada",
                questionText = "Duplicada",
                selectedOptionText = "Duplicada",
                approachTag = "visual",
                solvedCorrectly = true
            ),
            DiagnosticAnswerRecord(
                stepIndex = -1,
                categoryLabel = "Inválida",
                questionText = "Negativa",
                selectedOptionText = "X",
                approachTag = "visual",
                solvedCorrectly = true
            ),
            DiagnosticAnswerRecord(
                stepIndex = 99,
                categoryLabel = "Inválida",
                questionText = "Fuera de rango",
                selectedOptionText = "Y",
                approachTag = "visual",
                solvedCorrectly = true
            )
        )

        store.saveDiagnosticCheckpoint(
            userId = "alice_uid_10",
            answers = rawAnswers,
            latestInsight = "¡Genial! Estamos descubriendo cómo aprende tu cerebro."
        )

        // UID isolation: another student MUST NOT see Alice's diagnostic checkpoint
        assertNull(store.loadDiagnosticCheckpoint("bob_uid_11"))

        // Reload for Alice returns sanitized, deduplicated, sorted records
        val restored = store.loadDiagnosticCheckpoint("alice_uid_10")
        assertNotNull(restored)
        assertEquals("alice_uid_10", restored!!.userId)
        assertEquals(3, restored.answers.size)
        assertEquals(listOf(0, 1, 2), restored.answers.map { it.stepIndex })
        assertEquals(LearningApproach.EXPERIENCIAL.key, restored.answers[1].approachTag)
        assertEquals("¡Genial! Estamos descubriendo cómo aprende tu cerebro.", restored.latestInsight)

        // Clear removes snapshot
        store.clearDiagnosticCheckpoint()
        assertNull(store.loadDiagnosticCheckpoint("alice_uid_10"))
    }
}
