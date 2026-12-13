package com.example.ui.pedagogy.profile

import androidx.annotation.MainThread
import com.example.data.local.KianiDatabase
import com.example.domain.pedagogy.profile.LearningProfileOutput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Local ViewModel owns these routes. Idle also covers a voluntary exit with a saved draft. */
sealed interface ProfileRoute {
    data object Idle : ProfileRoute
    data object Checking : ProfileRoute
    data object Hold : ProfileRoute
    data object Classic : ProfileRoute
    data object Home : ProfileRoute

    class Diagnostic internal constructor(internal val session: ProfileSession) : ProfileRoute {
        private var released = false
        private var observed: ProfileFrame? = null

        // Configuration changes must not deliver a second exit or publish a stale profile.
        @MainThread internal fun result(frame: ProfileFrame): LearningProfileOutput? {
            if (released || observed === frame) return null
            return session.confirmedOutput(frame)?.also { observed = frame }
        }

        @MainThread internal fun release(): Boolean {
            if (released) return false
            released = true
            observed = null
            session.detach()
            return true
        }
    }
}

/**
 * Construct once with viewModelScope. Resolve only after local registration. Call clear before
 * replacing the owner, recovering data or clearing the ViewModel. Never store a route in a Bundle.
 */
class ProfileNavigation(
    private val scope: CoroutineScope,
    database: KianiDatabase,
    protection: SnapshotProtection
) {
    @Volatile private var active: ProfileLease? = null
    private val store = RoomProfileStore(database, protection) { active }
    private var lookup: Job? = null
    private val current = MutableStateFlow<ProfileRoute>(ProfileRoute.Idle)
    val route = current.asStateFlow()

    @MainThread fun open(owner: ProfileOwner, enableNew: Boolean = false, retake: Boolean = false) {
        clear()
        val lease = ProfileLease(owner)
        active = lease
        current.value = ProfileRoute.Checking
        lookup = scope.launch {
            val target = store.destination(lease, enableNew, retake)
            if (active !== lease) return@launch
            current.value = when (target) {
                ProfileDestination.CLASSIC -> ProfileRoute.Classic
                ProfileDestination.HOME -> ProfileRoute.Home
                ProfileDestination.HOLD -> ProfileRoute.Hold
                ProfileDestination.P1_E1 -> ProfileRoute.Diagnostic(ProfileSession(lease, store))
            }
        }
    }

    /** An exit from an old composition must not close a newer student's route. */
    @MainThread fun leave(screen: ProfileRoute.Diagnostic): Boolean {
        if (current.value !== screen) return false
        clear()
        return true
    }

    @MainThread fun clear() {
        active = null
        lookup?.cancel()
        lookup = null
        (current.value as? ProfileRoute.Diagnostic)?.release()
        current.value = ProfileRoute.Idle
    }
}
