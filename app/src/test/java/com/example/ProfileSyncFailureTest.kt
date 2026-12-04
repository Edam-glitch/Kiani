package com.example

import com.example.data.repository.withFirstProfileDeadline
import com.example.ui.viewmodel.ProfileSyncFailure
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProfileSyncFailureTest {
    @Test
    fun distinguishesPermissionsAuthNetworkAndConfiguration() {
        val cases = mapOf(
            Code.PERMISSION_DENIED to ProfileSyncFailure.PERMISSION,
            Code.UNAUTHENTICATED to ProfileSyncFailure.AUTH,
            Code.UNAVAILABLE to ProfileSyncFailure.NETWORK,
            Code.DEADLINE_EXCEEDED to ProfileSyncFailure.NETWORK,
            Code.NOT_FOUND to ProfileSyncFailure.CONFIGURATION,
            Code.INTERNAL to ProfileSyncFailure.OTHER
        )
        cases.forEach { (code, failure) ->
            val wrapped = IllegalStateException(FirebaseFirestoreException("internal data", code))
            assertEquals(failure, ProfileSyncFailure.from(wrapped))
            assertFalse(failure.message.contains("internal data"))
        }
        assertEquals(ProfileSyncFailure.NETWORK, ProfileSyncFailure.from(FirebaseNetworkException("offline")))
        assertTrue(ProfileSyncFailure.AUTH.invalidatesCachedProfile)
        assertTrue(ProfileSyncFailure.PERMISSION.invalidatesCachedProfile)
        assertFalse(ProfileSyncFailure.NETWORK.invalidatesCachedProfile)
    }

    @Test
    fun reportsAnInitialListenerThatNeverDeliversAProfileAsNetworkFailure() = runTest {
        val result = runCatching {
            flow<String?> { awaitCancellation() }.withFirstProfileDeadline(100).toList()
        }
        val error = result.exceptionOrNull() as FirebaseFirestoreException
        assertEquals(Code.DEADLINE_EXCEEDED, error.code)
    }

    @Test
    fun serverConfirmedMissingProfileOpensRegistrationAndKeepsTheListenerAlive() = runTest {
        val readings = flow {
            emit(null)
            delay(200)
            emit("new profile")
        }.withFirstProfileDeadline(100).toList()
        assertEquals(listOf(null, "new profile"), readings)
    }
}
