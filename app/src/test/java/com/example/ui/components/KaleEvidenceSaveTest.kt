package com.example.ui.components

import kotlinx.coroutines.runBlocking
import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.*
import org.junit.Test

class KaleEvidenceSaveTest {
    @Test fun shortPracticeRequiresConfirmationUntilRetrySucceeds() = runBlocking {
        val firstSaved = saveKaleEvidence { Result.failure(IllegalStateException()) }
        assertTrue(needsEvidenceConfirmation(3, 2, true, if (firstSaved) "saved" else "error"))
        assertTrue(needsEvidenceConfirmation(3, 2, true, "saving"))
        val saved = saveKaleEvidence { Result.success(Unit) }
        assertFalse(needsEvidenceConfirmation(3, 2, true, if (saved) "saved" else "error"))
    }

    @Test fun failedWritesNeedExplicitRetry() = runBlocking {
        var calls = 0
        assertFalse(saveKaleEvidence { calls++; error("write failed") })
        assertEquals(1, calls)
        assertFalse(saveKaleEvidence { Result.failure(IllegalStateException()) })
        assertTrue(saveKaleEvidence { Result.success(Unit) })
    }

    @Test fun cancellationIsNeverShownAsStorageFailure() = runBlocking {
        val cancellation = CancellationException("recreation")
        assertSame(cancellation, runCatching { saveKaleEvidence { throw cancellation } }.exceptionOrNull())
        assertSame(cancellation, runCatching { saveKaleEvidence { Result.failure(cancellation) } }.exceptionOrNull())
    }

    @Test fun onlyCompletedUnconfirmedWritesNeedAnExitWarning() {
        for (state in listOf("idle", "saving", "error")) {
            assertTrue(needsEvidenceConfirmation(4, 3, true, state))
            assertFalse(needsEvidenceConfirmation(3, 3, true, state))
            assertFalse(needsEvidenceConfirmation(4, 3, false, state))
        }
        assertFalse(needsEvidenceConfirmation(4, 3, true, "saved"))
    }
}
