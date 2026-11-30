package com.example.domain.manga

import kotlin.math.min
import kotlin.math.roundToInt

/** Guidance and gutter rules adapted from PanelView (MIT). See assets/licenses/panelview-mit.txt. */
internal object StudioGeometry {
    data class Pose(val scale: Float, val x: Float, val y: Float)

    fun pose(width: Float, height: Float, viewportW: Float, viewportH: Float, panel: PanelRect, pad: Float): Pose {
        val scale = min(viewportW / (width * panel.width * (1f + pad * 2f)),
            viewportH / (height * panel.height * (1f + pad * 2f)))
        return Pose(scale, viewportW / 2f - width * (panel.x + panel.width / 2f) * scale,
            viewportH / 2f - height * (panel.y + panel.height / 2f) * scale)
    }

    fun detect(pixels: IntArray, width: Int, height: Int): List<PanelRect> {
        require(width in 1..640 && height in 1..2048 && pixels.size == width * height)
        val luma = FloatArray(pixels.size) { i ->
            val pixel = pixels[i]
            .299f * (pixel shr 16 and 255) + .587f * (pixel shr 8 and 255) + .114f * (pixel and 255)
        }
        fun gutter(first: Int, count: Int, stride: Int): Boolean {
            var sum = 0.0
            var squared = 0.0
            repeat(count) {
                val value = luma[first + it * stride].toDouble()
                sum += value
                squared += value * value
            }
            val mean = sum / count
            return squared / count - mean * mean < 220 && (mean > 216 || mean < 40)
        }
        val bands = runs(BooleanArray(height) { gutter(it * width, width, 1) }, (height * .04).roundToInt())
        val frames = bands.flatMap { (top, bottom) ->
            val columns = runs(BooleanArray(width) { gutter(top * width + it, bottom - top, width) },
                (width * .06).roundToInt())
            columns.mapNotNull { (left, right) ->
                val w = (right - left).toFloat() / width
                val h = (bottom - top).toFloat() / height
                if (w < .02f || h < .02f) null
                else PanelRect(left.toFloat() / width, top.toFloat() / height, w, h)
            }
        }
        return frames.takeIf { it.size in 1..12 && it.sumOf { r -> (r.width * r.height).toDouble() } >= .35 }
            ?: listOf(PanelRect.Full)
    }

    private fun runs(gutters: BooleanArray, minimum: Int): List<Pair<Int, Int>> = buildList {
        var start = -1
        for (i in 0..gutters.size) {
            if (i < gutters.size && !gutters[i]) {
                if (start < 0) start = i
            } else if (start >= 0) {
                if (i - start >= minimum) add(start to i)
                start = -1
            }
        }
    }
}
