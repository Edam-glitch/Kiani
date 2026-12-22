package com.example.ui.components

import kotlinx.coroutines.runBlocking
import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.*
import org.junit.Test

class KaleEvidenceSaveTest {
    @Test fun shortPracticeRequiresConfirmationUntilRetrySucceeds() = runBlocking {
        val firstSaved = saveKaleEvidence { Result.failure(IllegalStateException()) }
        assertTrue(needsEvidenceConfirmation(3, 2, true, firstSaved))
        assertTrue(needsEvidenceConfirmation(3, 2, true, "saving"))
        val saved = saveKaleEvidence { Result.success(Unit) }
        assertFalse(needsEvidenceConfirmation(3, 2, true, saved))
    }

    @Test fun failedWritesNeedExplicitRetry() = runBlocking {
        var calls = 0
        assertEquals("error", saveKaleEvidence { calls++; error("write failed") })
        assertEquals(1, calls)
        assertEquals("error", saveKaleEvidence { Result.failure(IllegalStateException()) })
        assertEquals("saved", saveKaleEvidence { Result.success(Unit) })
    }

    @Test fun connectionFailuresAllowRetryWithoutRepeatingPractice() = runBlocking {
        assertEquals("io_error", saveKaleEvidence { throw java.net.SocketTimeoutException() })
        assertEquals("io_error", saveKaleEvidence { Result.failure(java.net.UnknownHostException()) })
        assertEquals("saved", saveKaleEvidence { Result.success(Unit) })
    }

    @Test fun cancellationIsNeverShownAsStorageFailure() = runBlocking {
        val cancellation = CancellationException("recreation")
        assertSame(cancellation, runCatching { saveKaleEvidence { throw cancellation } }.exceptionOrNull())
        assertSame(cancellation, runCatching { saveKaleEvidence { Result.failure(cancellation) } }.exceptionOrNull())
    }

    @Test fun onlyCompletedUnconfirmedWritesNeedAnExitWarning() {
        for (state in listOf("idle", "saving", "error", "io_error")) {
            assertTrue(needsEvidenceConfirmation(4, 3, true, state))
            assertFalse(needsEvidenceConfirmation(3, 3, true, state))
            assertFalse(needsEvidenceConfirmation(4, 3, false, state))
        }
        assertFalse(needsEvidenceConfirmation(4, 3, true, "saved"))
    }
}
