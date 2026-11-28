package com.example

import com.example.ui.components.EmotePose
import com.example.ui.components.MochiEmoteMotion
import com.example.ui.components.MochiMotionAudit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MochiEmoteMotionTest {
    private fun id(number: Int) = "v2_emote_" + number.toString().padStart(2, '0')

    @Test
    fun allThirtyEmotesHaveDurationsAndReturnToNeutral() {
        for (number in 1..30) {
            val clip = id(number)
            assertTrue("Missing duration for $clip", MochiEmoteMotion.duration(clip) > 0)
            assertEquals("Start must be neutral: $clip", EmotePose(), MochiEmoteMotion.pose(clip, 0f))
            assertEquals("Finish must be neutral: $clip", EmotePose(), MochiEmoteMotion.pose(clip, 1f))
        }
        assertEquals(0, MochiEmoteMotion.duration("v2_emote_31"))
        assertEquals(EmotePose(), MochiEmoteMotion.pose("v2_emote_31", .5f))
    }

    @Test
    fun everySampledPoseHasFiniteValues() {
        for (number in 1..30) {
            val clip = id(number)
            for (frame in 0..120) {
                val pose = MochiEmoteMotion.pose(clip, frame / 120f)
                val channels = listOf(
                    pose.lift, pose.lean, pose.shift, pose.squash,
                    pose.arm, pose.leftArm, pose.stretch, pose.smile,
                    pose.blink, pose.mouth, pose.eyeWide, pose.heart,
                    pose.wink, pose.tongue, pose.blush, pose.spin,
                    pose.leftStep, pose.rightStep
                )
                assertTrue("Non-finite pose for $clip at $frame", channels.all { it.isFinite() })
            }
        }
    }

    @Test
    fun robotAlternatesHandsWithoutOneFrameSnaps() {
        val clip = id(6)
        var previous = MochiEmoteMotion.pose(clip, 0f)
        var maxArmStep = 0f
        var sawLeft = false
        var sawRight = false
        val frames = (MochiEmoteMotion.duration(clip) / 16.667).toInt()
        for (frame in 1..frames) {
            val pose = MochiEmoteMotion.pose(clip, frame.toFloat() / frames)
            maxArmStep = maxOf(maxArmStep,
                abs(pose.arm - previous.arm),
                abs(pose.leftArm - previous.leftArm))
            sawLeft = sawLeft || pose.leftArm > pose.arm + .25f
            sawRight = sawRight || pose.arm > pose.leftArm + .25f
            previous = pose
        }
        assertTrue("Robot should alternate hands", sawLeft && sawRight)
        assertTrue("Robot arm motion snaps too fast: $maxArmStep", maxArmStep < .40f)
    }

    @Test
    fun spinsReachFullCircleWithNoPrematureNeutralReset() {
        for (number in listOf(7, 18, 30)) {
            val clip = id(number)
            val beforeFinish = MochiEmoteMotion.pose(clip, .95f)
            assertTrue("Expected a full spin in $clip", beforeFinish.spin >= 359f)
            assertEquals("Neutral finish for $clip", 0f, MochiEmoteMotion.pose(clip, 1f).spin)
        }
    }

    @Test
    fun allAuditsSampleValidClipsAndReportMeasurements() {
        for (number in 1..30) {
            val result = MochiMotionAudit.inspect(id(number))
            assertTrue("Missing audit samples: ${id(number)}", result.samples > 40)
            assertTrue(result.largestRotationStep.isFinite())
            assertTrue(result.largestLiftStep.isFinite())
            assertTrue(result.severity.isFinite())
            assertTrue(result.worstFrameProgress == null ||
                result.worstFrameProgress in 0f..1f)
        }
        assertFalse(MochiMotionAudit.inspect("v2_emote_31").warnings.isEmpty())
    }
}
