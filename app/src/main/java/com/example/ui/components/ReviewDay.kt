package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.domain.pedagogy.PracticeSchedule

/** Refresh even when Android resumes an unchanged screen after midnight UTC. */
@Composable
internal fun currentReviewDay(readDay: () -> Long = PracticeSchedule::today): Long {
    val day = remember { mutableLongStateOf(readDay()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        day.longValue = readDay()
    }
    return day.longValue
}
