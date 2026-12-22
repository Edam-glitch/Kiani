package com.example.ui.viewmodel

import kotlinx.coroutines.runBlocking
import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.*
import org.junit.Test

class LocalPracticeCommitTest {
    @Test fun reloadFailureDoesNotRepeatTheWrite() = runBlocking {
        val events = mutableListOf<String>()
        val result = commitLocalPractice(
            { events.add("write") },
            { events.add("reload"); error("read failed") },
            { events.add("notice") }
        )
        assertTrue(result.isSuccess)
        assertEquals(listOf("write", "reload", "notice"), events)
    }

    @Test fun failedTransactionKeepsOriginalFailureAndSkipsReload() = runBlocking {
        val failure = java.io.IOException()
        val result = commitLocalPractice({ throw failure }, { fail() }, { fail() })
        assertSame(failure, result.exceptionOrNull())
    }

    @Test fun successfulReloadNeedsNoNotice() = runBlocking {
        assertTrue(commitLocalPractice({}, {}, { fail() }).isSuccess)
    }

    @Test fun cancellationPropagatesAtEitherStage() = runBlocking {
        val stop = CancellationException()
        assertSame(stop, runCatching { commitLocalPractice({ throw stop }, { fail() }, { fail() }) }.exceptionOrNull())
        assertSame(stop, runCatching { commitLocalPractice({}, { throw stop }, { fail() }) }.exceptionOrNull())
    }
}
