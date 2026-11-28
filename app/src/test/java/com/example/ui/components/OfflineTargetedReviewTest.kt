package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.theme.MentiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineTargetedReviewTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun retriesOnlyMissedQuestionAndUsesItsOriginalAnswer() {
        var completions = 0
        composeRule.setContent {
            MentiTheme {
                OfflineLessonReader("fractions", onExit = {}, modifier = Modifier.fillMaxSize(), onCompleted = { completions++ })
            }
        }
        fun next() { composeRule.onNodeWithTag("offline_next").performClick() }
        fun answer(index: Int) {
            composeRule.onNodeWithTag("offline_option_$index").performScrollTo().performClick()
            next()
            next()
        }
        next()
        answer(1)
        answer(0) // Only the second question is incorrect.
        answer(2)
        composeRule.onNodeWithText("2 de 3 respuestas correctas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("offline_targeted_review").performScrollTo().performClick()
        composeRule.onNodeWithText("Repaso 1 de 1").performScrollTo().assertIsDisplayed()
        answer(3)
        composeRule.onNodeWithText("1 de 1 respuestas correctas").performScrollTo().assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(1, completions) }
    }
}
