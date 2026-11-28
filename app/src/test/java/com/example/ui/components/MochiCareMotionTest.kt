package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class MochiCareMotionTest {
    @Test fun actionsReturnToNeutralAndHaveMotion() {
        for (action in listOf("feed_free", "hug", "sleep", "bathe", "train_gym", "play_park", "study_school", "preview_play", "touch")) {
            assertTrue(MochiCareMotion.duration(action) > 0)
            assertEquals(EmotePose(), MochiCareMotion.pose(action, 0f))
            assertEquals(EmotePose(), MochiCareMotion.pose(action, 1f))
            assertNotEquals(EmotePose(), MochiCareMotion.pose(action, .5f))
        }
    }

    @Test fun gymRaisesBothArmsAndCyclesThroughRepetitions() {
        val low = MochiCareMotion.pose("train_gym", 1f/3f)
        val high = MochiCareMotion.pose("train_gym", .5f)
        assertTrue(high.arm > low.arm)
        assertEquals(high.arm, high.leftArm, .001f)
    }

    @Test fun eatingMovesMouthAndSleepClosesEyes() {
        assertTrue(MochiCareMotion.pose("feed_free", .5f).mouth > .6f)
        assertTrue(MochiCareMotion.pose("sleep", .5f).blink > .9f)
    }

    @Test fun allCareClipsPassFrameContinuityAudit() {
        for (action in listOf("feed_free", "hug", "sleep", "bathe", "train_gym", "play_park", "study_school", "preview_play", "touch")) {
            val report = MochiMotionAudit.inspectCare(action)
            assertTrue("$action: ${report.warnings}", report.warnings.isEmpty())
            assertTrue(report.samples >= 60)
        }
    }

    @Test fun unknownAndInvalidInputStayNeutral() {
        assertEquals(0, MochiCareMotion.duration("unknown"))
        assertEquals(EmotePose(), MochiCareMotion.pose("unknown", .5f))
        assertEquals(EmotePose(), MochiCareMotion.pose("sleep", Float.NaN))
    }
}
