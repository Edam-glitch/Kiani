package com.example.ui.components

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min

/**
 * Deterministic numerical preflight, NOT a visual approval or device frame-time test.
 * Each sample represents about one 60Hz frame in the clip's authored timeline.
 */
internal data class MochiMotionAuditResult(
    val samples: Int,
    val warnings: List<String>,
    val largestRotationStep: Float,
    val largestLiftStep: Float
)

internal object MochiMotionAudit {
    fun inspect(id: String): MochiMotionAuditResult {
        val duration = MochiEmoteMotion.duration(id)
        if (duration <= 0) return MochiMotionAuditResult(0, listOf("Emote no encontrado"), 0f, 0f)
        val count = ceil(duration / 16.667).toInt().coerceAtLeast(2)
        val warnings = linkedSetOf<String>()
        var previous = MochiEmoteMotion.pose(id, 0f)
        var maxRotate = 0f
        var maxLift = 0f
        for (frame in 1..count) {
            val pose = MochiEmoteMotion.pose(id, frame.toFloat() / count)
            val spinDelta = abs(pose.spin - previous.spin)
            // 360 and 0 degrees are equivalent for a visual seam.
            val rotation = min(spinDelta % 360f, 360f - spinDelta % 360f)
            maxRotate = maxOf(maxRotate, rotation)
            val liftDelta = abs(pose.lift - previous.lift)
            maxLift = maxOf(maxLift, liftDelta)
            if (rotation > 24f) warnings.add("Giro demasiado brusco")
            if (abs(pose.lean - previous.lean) > 6f) warnings.add("Inclinación brusca")
            if (abs(pose.shift - previous.shift) > 3.5f) warnings.add("Desplazamiento lateral brusco")
            if (liftDelta > 4.2f) warnings.add("Salto con cambio de altura brusco")
            if (abs(pose.arm - previous.arm) > .40f ||
                abs(pose.leftArm - previous.leftArm) > .40f)
                warnings.add("Brazos con cambios rápidos")
            if (abs(pose.squash - previous.squash) > .45f)
                warnings.add("Compresión brusca")
            if (abs(pose.mouth - previous.mouth) > .45f ||
                abs(pose.blink - previous.blink) > .55f ||
                abs(pose.wink - previous.wink) > .55f)
                warnings.add("Expresión con cambio brusco")
            previous = pose
        }
        if (MochiEmoteMotion.pose(id, 0f) != EmotePose() ||
            MochiEmoteMotion.pose(id, 1f) != EmotePose()) {
            warnings.add("No retorna a la posición neutral")
        }
        return MochiMotionAuditResult(count, warnings.toList(), maxRotate, maxLift)
    }
}
