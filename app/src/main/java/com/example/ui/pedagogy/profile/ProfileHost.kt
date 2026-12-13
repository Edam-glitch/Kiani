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
        var session by remember { mutableStateOf<ProfileSession?>(null) }
        DisposableEffect(Unit) {
            val opened = ProfileSession(lease, store)
            session = opened
            onDispose { opened.detach() }
        }
        val notify by rememberUpdatedState(onResult)
        val leave by rememberUpdatedState(onExit)
        session?.let { opened ->
            val frame by opened.frames.collectAsState()
            var exited by remember { mutableStateOf(false) }
            fun exitOnce() {
                if (!exited) {
                    exited = true
                    leave()
                }
            }
            val rendered = frame
            LaunchedEffect(rendered) {
                when (rendered.page) {
                    is ProfilePage.Result -> opened.confirmedOutput(rendered)?.let(notify)
                    ProfilePage.Closed -> exitOnce()
                    else -> Unit
                }
            }
            ProfileExperience(opened, { exitOnce() }, modifier, reduceMotion, reader)
        }
    }
}
