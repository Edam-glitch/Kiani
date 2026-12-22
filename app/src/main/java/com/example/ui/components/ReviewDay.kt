package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import com.example.domain.pedagogy.PracticeSchedule

/** Refresh on resume and at midnight UTC while the screen stays visible. */
@Composable
internal fun currentReviewDay(
    untilMidnight: () -> Long = { PracticeSchedule.millisUntilNextDay() },
    readDay: () -> Long = PracticeSchedule::today
): Long {
    val day = remember { mutableLongStateOf(readDay()) }
    val clock = rememberUpdatedState(readDay)
    val remaining = rememberUpdatedState(untilMidnight)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val waitMillis = remaining.value()
                day.longValue = clock.value()
                delay(waitMillis.coerceAtLeast(1L))
            }
        }
    }
    return day.longValue
}
