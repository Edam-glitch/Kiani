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
import com.example.data.preferences.DiagnosticRestoreResult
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
        store.clearDiagnosticCheckpoint("alice_uid_10")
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
        store.clearDiagnosticCheckpoint("alice_uid_10")
        assertNull(store.loadDiagnosticCheckpoint("alice_uid_10"))
    }

    @Test
    fun `different accounts and levels retain their own drafts and scoped clear`() = runBlocking {
        val answer = DiagnosticAnswerRecord(0, "Reto", "Pregunta", "Opción", "visual", true)
        store.saveDiagnosticCheckpoint("alice_uid_10", listOf(answer), "A", "primaria")
        store.saveDiagnosticCheckpoint("alice_uid_10", listOf(answer), "B", "secundaria")
        store.saveDiagnosticCheckpoint("bob_uid_11", listOf(answer), "C", "primaria")
        assertEquals("A", store.loadDiagnosticCheckpoint("alice_uid_10", "primaria")?.latestInsight)
        assertEquals("B", store.loadDiagnosticCheckpoint("alice_uid_10", "secundaria")?.latestInsight)
        assertEquals("C", store.loadDiagnosticCheckpoint("bob_uid_11", "primaria")?.latestInsight)
        store.clearDiagnosticCheckpoint("alice_uid_10", "primaria")
        assertNull(store.loadDiagnosticCheckpoint("alice_uid_10", "primaria"))
        assertEquals("B", store.loadDiagnosticCheckpoint("alice_uid_10", "secundaria")?.latestInsight)
        assertEquals("C", store.loadDiagnosticCheckpoint("bob_uid_11", "primaria")?.latestInsight)
    }

    @Test
    fun `encrypted recovery refuses another owner and preserves existing draft`() = runBlocking {
        val answer = DiagnosticAnswerRecord(0, "Reto", "Pregunta", "Opción", "visual", true)
        store.saveDiagnosticCheckpoint("owner_backup", listOf(answer), "Original", "primaria")
        val key = requireNotNull(store.exportKey("owner_backup", "primaria"))
        val fileKey = com.example.data.sync.PortableBackup.createKey()
        val archive = requireNotNull(store.exportFile("owner_backup", "primaria", fileKey))
        assertEquals(DiagnosticRestoreResult.WRONG_ACCOUNT, store.restoreKey("other_backup", "primaria", key))
        assertEquals(DiagnosticRestoreResult.WRONG_ACCOUNT, store.restoreKey("owner_backup", "secundaria", key))
        assertEquals(DiagnosticRestoreResult.UNCHANGED, store.restoreKey("owner_backup", "primaria", key))
        store.saveDiagnosticCheckpoint("owner_backup", listOf(answer), "Más reciente", "primaria")
        assertEquals(DiagnosticRestoreResult.CONFLICT, store.restoreKey("owner_backup", "primaria", key))
        assertEquals("Más reciente", store.loadDiagnosticCheckpoint("owner_backup", "primaria")?.latestInsight)
        store.clearDiagnosticCheckpoint("owner_backup", "primaria")
        assertEquals(DiagnosticRestoreResult.INVALID, store.restoreFile("owner_backup", "primaria", com.example.data.sync.PortableBackup.createKey(), archive))
        assertEquals(DiagnosticRestoreResult.RESTORED, store.restoreFile("owner_backup", "primaria", fileKey, archive))
        assertEquals("Original", store.loadDiagnosticCheckpoint("owner_backup", "primaria")?.latestInsight)
    }
}
