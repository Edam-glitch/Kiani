package com.example.ui.pedagogy.profile

import androidx.annotation.MainThread
import com.example.data.local.KianiDatabase
import com.example.domain.pedagogy.KaleProfileAdvice
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.profile.LearningProfileOutput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Local ViewModel owns these routes. Idle also covers a voluntary exit with a saved draft. */
sealed interface ProfileRoute {
    data object Idle : ProfileRoute
    data object Welcome : ProfileRoute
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
    protection: SnapshotProtection? = null,
    private val beforeHome: suspend (ProfileOwner, ProfileEntry) -> Unit = { _, _ -> }
) {
    @Volatile private var active: ProfileLease? = null
    private val store = if (protection == null) RoomProfileStore.forInstallation(database) { active }
        else RoomProfileStore(database, protection) { active }
    internal var homeEntry: ProfileEntry? = null
        private set

    @MainThread internal fun belongsTo(owner: ProfileOwner) = active?.owner == owner
    private var lookup: Job? = null
    private val current = MutableStateFlow<ProfileRoute>(ProfileRoute.Idle)
    val route = current.asStateFlow()

    @MainThread
    internal suspend fun recommendedMethodKey(owner: ProfileOwner, courseId: String): String? =
        recommendedAdvice(owner, courseId)?.strategy?.key

    @MainThread
    internal suspend fun recommendedAdvice(owner: ProfileOwner, courseId: String): KaleProfileAdvice? {
        val lease = active ?: return null
        if (lease.owner != owner || current.value != ProfileRoute.Home || homeEntry?.p1Completed != true) return null
        val course = PracticeCourse.entries.firstOrNull { it.id == courseId } ?: return null
        val snapshot = store.read(lease)
        if (active !== lease || current.value != ProfileRoute.Home) return null
        return snapshot.confirmedAdvice(course)
    }

    @MainThread fun open(
        owner: ProfileOwner,
        enableNew: Boolean = false,
        retake: Boolean = false,
        afterExit: Boolean = false
    ) {
        clear()
        val lease = ProfileLease(owner)
        active = lease
        current.value = ProfileRoute.Checking
        lookup = scope.launch {
            try {
                val entry = store.entry(lease, enableNew, retake)
                if (active !== lease) return@launch
                val target = entry.destination()
                // Leaving a first attempt goes to welcome. A paused retake may return to the
                // previous result's home without discarding its draft or immediately reopening it.
                val next = when {
                    target == ProfileDestination.HOLD -> ProfileRoute.Hold
                    afterExit && !entry.legacyCompleted && !entry.p1Completed -> ProfileRoute.Welcome
                    afterExit || target == ProfileDestination.HOME -> {
                        beforeHome(owner, entry)
                        if (active !== lease) return@launch
                        homeEntry = entry
                        ProfileRoute.Home
                    }
                    target == ProfileDestination.CLASSIC -> ProfileRoute.Classic
                    else -> ProfileRoute.Diagnostic(ProfileSession(lease, store))
                }
                if (active === lease) current.value = next
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (active === lease) current.value = ProfileRoute.Hold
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
        homeEntry = null
        lookup?.cancel()
        lookup = null
        (current.value as? ProfileRoute.Diagnostic)?.release()
        current.value = ProfileRoute.Idle
    }
}
