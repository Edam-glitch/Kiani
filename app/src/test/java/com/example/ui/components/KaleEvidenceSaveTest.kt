package com.example.ui.components

import kotlinx.coroutines.runBlocking
import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.*
import org.junit.Test

class KaleEvidenceSaveTest {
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
}
