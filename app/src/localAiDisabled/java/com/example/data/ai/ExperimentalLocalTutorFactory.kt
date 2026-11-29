package com.example.data.ai

import android.content.Context

internal fun createExperimentalLocalTutor(
    context: Context,
    remoteConfigured: Boolean,
    onGeneration: (LocalInferenceRun) -> Unit = {}
): ExperimentalLocalTutor? = null
