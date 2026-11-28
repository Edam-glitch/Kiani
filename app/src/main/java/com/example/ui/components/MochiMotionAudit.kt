package com.example.ui.components

import kotlin.math.abs
import kotlin.math.ceil

/**
 * Deterministic motion preflight, NOT visual approval or a physical device frame-time test.
 * Sampling is performed on the authored clip timeline at approximately 60 Hz.
 */
internal data class MochiMotionAuditResult(
    val samples: Int,
    val warnings: List<String>,
    val largestRotationStep: Float,
    val largestLiftStep: Float,
    /** Normalized position of the strongest discontinuity; null when no warning exists. */
    val worstFrameProgress: Float? = null,
    val severity: Float = 0f
)

internal object MochiMotionAudit {
    fun inspect(id: String): MochiMotionAuditResult {
        val duration = MochiEmoteMotion.duration(id)
        if (duration <= 0) {
            return MochiMotionAuditResult(0, listOf("Emote no encontrado"), 0f, 0f)
        }
        val count = ceil(duration / 16.667).toInt().coerceAtLeast(2)
        val warnings = linkedSetOf<String>()
        var previous = MochiEmoteMotion.pose(id, 0f)
        var maxRotate = 0f
        var maxLift = 0f
        var worstFrame: Float? = null
        var highestSeverity = 0f
        for (frame in 1..count) {
            val progress = frame.toFloat() / count
            val pose = MochiEmoteMotion.pose(id, progress)
            val spinDelta = abs(pose.spin - previous.spin)
            // The final neutral-pose seam may reset 360° to 0° without a
            // visible jump. Inside the clip, a full turn in one frame is unsafe
            // even though the two rendered angles happen to be equivalent.
            val rotation = if (frame == count && spinDelta >= 359f) 0f else spinDelta
            val liftDelta = abs(pose.lift - previous.lift)
            val leanDelta = abs(pose.lean - previous.lean)
            val shiftDelta = abs(pose.shift - previous.shift)
            val armDelta = maxOf(abs(pose.arm - previous.arm), abs(pose.leftArm - previous.leftArm))
            val footDelta = maxOf(abs(pose.leftStep - previous.leftStep), abs(pose.rightStep - previous.rightStep))
            val squeezeDelta = abs(pose.squash - previous.squash)
            val faceDelta = maxOf(
                abs(pose.mouth - previous.mouth),
                abs(pose.blink - previous.blink),
                abs(pose.wink - previous.wink),
                abs(pose.smile - previous.smile),
                abs(pose.tongue - previous.tongue),
                abs(pose.eyeWide - previous.eyeWide)
            )
            maxRotate = maxOf(maxRotate, rotation)
            maxLift = maxOf(maxLift, liftDelta)
            if (rotation > 24f) warnings.add("Giro demasiado brusco")
            if (leanDelta > 6f) warnings.add("Inclinación brusca")
            if (shiftDelta > 3.5f) warnings.add("Desplazamiento lateral brusco")
            if (liftDelta > 4.2f) warnings.add("Salto con cambio de altura brusco")
            if (armDelta > .40f) warnings.add("Brazos con cambios rápidos")
            if (footDelta > 3f) warnings.add("Pies con cambios rápidos")
            if (squeezeDelta > .45f) warnings.add("Compresión brusca")
            if (faceDelta > .55f) warnings.add("Expresión con cambio brusco")

            val severity = maxOf(
                rotation / 24f, leanDelta / 6f, shiftDelta / 3.5f,
                liftDelta / 4.2f, armDelta / .40f, footDelta / 3f,
                squeezeDelta / .45f, faceDelta / .55f
            )
            if (severity > 1f && severity > highestSeverity) {
                highestSeverity = severity
                worstFrame = progress
            }
            previous = pose
        }
        if (MochiEmoteMotion.pose(id, 0f) != EmotePose() ||
            MochiEmoteMotion.pose(id, 1f) != EmotePose()) {
            warnings.add("No retorna a la posición neutral")
            if (worstFrame == null) worstFrame = 1f
            highestSeverity = maxOf(1f, highestSeverity)
        }
        return MochiMotionAuditResult(
            count, warnings.toList(), maxRotate, maxLift,
            worstFrameProgress = worstFrame, severity = highestSeverity
        )
    }
}
