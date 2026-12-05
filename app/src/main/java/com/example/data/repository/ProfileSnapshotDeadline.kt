package com.example.data.repository

import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

// A listener can keep retrying offline without delivering an error or a usable snapshot.
internal fun <T> Flow<T>.withFirstProfileDeadline(timeoutMillis: Long = 15_000): Flow<T> = channelFlow {
    val deadline = launch {
        delay(timeoutMillis)
        throw FirebaseFirestoreException(
            "No usable profile snapshot before the deadline.",
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
        )
    }
    collect { snapshot ->
        deadline.cancel()
        send(snapshot)
    }
    deadline.cancel()
}
