/*
 * Copyright 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

// Modified for Kiani: persisted single-question survey, Material 3 Expressive, Spanish labels.
package com.example.ui.components.jetsurvey

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Adapted from SurveyQuestionsScreen, SurveyTopAppBar and SurveyBottomBar. */
@Composable
internal fun SurveyQuestionsScreen(
    questionIndex: Int,
    totalQuestionsCount: Int,
    isNextEnabled: Boolean,
    onClosePressed: (() -> Unit)?,
    onPreviousPressed: (() -> Unit)?,
    onNextPressed: () -> Unit,
    willFinish: Boolean,
    content: @Composable () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { SurveyTopAppBar(questionIndex, totalQuestionsCount, onClosePressed) },
        bottomBar = {
            SurveyBottomBar(willFinish || questionIndex + 1 >= totalQuestionsCount, isNextEnabled,
                onPreviousPressed, onNextPressed)
        }
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
            content()
        }
    }
}

@Composable
internal fun SurveyTopAppBar(questionIndex: Int, totalQuestionsCount: Int, onClosePressed: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Pregunta ${questionIndex + 1} · hasta $totalQuestionsCount",
                style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            if (onClosePressed != null) IconButton(onClick = onClosePressed) {
                Icon(Icons.Filled.Close, contentDescription = "Volver al inicio")
            }
        }
        val animatedProgress by animateFloatAsState(
            targetValue = questionIndex.toFloat() / totalQuestionsCount.coerceAtLeast(1),
            animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
            label = "survey progress"
        )
        LinearWavyProgressIndicator(progress = { animatedProgress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant)
    }
}

@Composable
internal fun SurveyBottomBar(
    shouldShowDoneButton: Boolean,
    isNextButtonEnabled: Boolean,
    onPreviousPressed: (() -> Unit)?,
    onNextPressed: () -> Unit
) {
    Surface(tonalElevation = 2.dp) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onPreviousPressed != null) OutlinedButton(
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                onClick = onPreviousPressed
            ) { Text("Anterior") }
            Button(
                modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag("guest_diagnostic_next"),
                onClick = onNextPressed,
                enabled = isNextButtonEnabled,
                shapes = ButtonDefaults.shapes()
            ) { Text(if (shouldShowDoneButton) "Finalizar" else "Siguiente") }
        }
    }
}
