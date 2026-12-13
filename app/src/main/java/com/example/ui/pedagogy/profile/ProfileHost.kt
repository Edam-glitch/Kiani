package com.example.ui.pedagogy.profile

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.domain.pedagogy.profile.LearningProfileOutput

/**
 * Mount only for a P1 entry or an explicit result review. The caller owns the active lease,
 * storage and routing. A new lease replaces the entire composition, including pending speech.
 * Results are observations for the host, never an instruction to set classic testCompleted.
 */
@Composable
fun ProfileHost(
    lease: ProfileLease,
    store: AsyncProfileStore,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = true,
    reader: ActivityReader? = null,
    onResult: (LearningProfileOutput) -> Unit = {}
) {
    key(lease, store) {
        var route by remember { mutableStateOf<ProfileRoute.Diagnostic?>(null) }
        DisposableEffect(Unit) {
            val opened = ProfileRoute.Diagnostic(ProfileSession(lease, store))
            route = opened
            onDispose { opened.release() }
        }
        route?.let { ProfileHost(it, onExit, modifier, reduceMotion, reader, onResult) }
    }
}

/** Retained host. The local ViewModel releases the route, even if Compose is absent. */
@Composable
fun ProfileHost(
    route: ProfileRoute.Diagnostic,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = true,
    reader: ActivityReader? = null,
    onResult: (LearningProfileOutput) -> Unit = {}
) {
    key(route) {
        val notify by rememberUpdatedState(onResult)
        val leave by rememberUpdatedState(onExit)
        val frame by route.session.frames.collectAsState()
        val rendered = frame
        fun exitOnce() {
            if (route.release()) leave()
        }
        LaunchedEffect(rendered) {
            when (rendered.page) {
                is ProfilePage.Result -> route.result(rendered)?.let(notify)
                ProfilePage.Closed -> exitOnce()
                else -> Unit
            }
        }
        ProfileExperience(route.session, { exitOnce() }, modifier, reduceMotion, reader)
    }
}
