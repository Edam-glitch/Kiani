package com.example.ui.components.atelier

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.min

/** Original editable art. Coordinates describe one furniture silhouette in a 128-unit stage. */
@Composable
internal fun AtelierFurniture(id: String, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val unit = min(size.width, size.height) / 128f
        withTransform({
            translate((size.width - 128f * unit) / 2, (size.height - 128f * unit) / 2)
            scale(unit, unit, Offset.Zero)
        }) { drawStudioProp(id) }
    }
}

private val outline = Color(0xFF302C46)
private val brass = Color(0xFFE7BF7A)
private val wood = Color(0xFF9D665D)
private val woodDark = Color(0xFF603F52)
private val mint = Color(0xFF80C9B1)
private val blue = Color(0xFF779CCD)

private fun DrawScope.fillShape(color: Color, shape: Path.() -> Unit) {
    val path = Path().apply(shape)
    drawPath(path, color)
    drawPath(path, outline, style = Stroke(1.5f))
}

private fun DrawScope.panel(x: Float, y: Float, w: Float, h: Float, tint: Color, corner: Float = 4f) {
    val origin = Offset(x, y)
    val region = Size(w, h)
    drawRoundRect(Brush.verticalGradient(listOf(tint, Color(0xFF38314C)), y, y + h),
        origin, region, CornerRadius(corner))
    drawRoundRect(outline, origin, region, CornerRadius(corner), style = Stroke(1.25f))
}

private fun DrawScope.thread(x: Float, y: Float, endX: Float, endY: Float, color: Color = brass, width: Float = 1f) {
    drawLine(color, Offset(x, y), Offset(endX, endY), width, StrokeCap.Round)
}

private fun DrawScope.drawStudioProp(id: String) {
    drawOval(outline.copy(alpha = .25f), Offset(13f, 105f), Size(103f, 12f))
    when (id) {
        "v2_mueble_02" -> {
            panel(12f, 46f, 26f, 53f, Color(0xFF8D93C1), 9f)
            panel(18f, 92f, 94f, 11f, woodDark)
            panel(17f, 98f, 9f, 15f, wood)
            panel(99f, 98f, 9f, 15f, wood)
            fillShape(Color(0xFFFFE2D3)) {
                moveTo(19f, 82f); cubicTo(18f, 64f, 31f, 60f, 39f, 72f)
                cubicTo(44f, 55f, 67f, 59f, 75f, 77f); cubicTo(82f, 64f, 106f, 72f, 109f, 88f)
                lineTo(108f, 95f); lineTo(19f, 95f); close()
            }
            panel(21f, 77f, 30f, 12f, Color(0xFFFFE4B3), 6f)
            fillShape(blue) {
                moveTo(54f, 79f); cubicTo(81f, 74f, 100f, 75f, 112f, 85f)
                lineTo(109f, 98f); quadraticTo(81f, 104f, 51f, 96f); close()
            }
            for (x in 62..100 step 13) thread(x.toFloat(), 83f, x - 2f, 95f, Color(0xFFB7D7EB))
        }
        "v2_mueble_04" -> {
            panel(21f, 64f, 11f, 47f, wood)
            panel(91f, 64f, 13f, 47f, wood)
            panel(16f, 58f, 96f, 11f, wood)
            panel(65f, 69f, 37f, 25f, woodDark)
            thread(74f, 78f, 93f, 78f, brass, 2f)
            thread(74f, 87f, 93f, 87f, brass, 2f)
            thread(39f, 54f, 49f, 38f, brass, 3f)
            thread(49f, 38f, 39f, 30f, brass, 3f)
            fillShape(Color(0xFF7BB5A9)) {
                moveTo(27f, 35f); quadraticTo(22f, 18f, 44f, 21f); lineTo(49f, 25f); close()
            }
            panel(24f, 53f, 25f, 4f, brass)
            panel(69f, 51f, 28f, 6f, blue)
            panel(65f, 44f, 27f, 7f, mint)
        }
        "v2_mueble_06" -> {
            panel(27f, 18f, 76f, 90f, wood)
            panel(34f, 24f, 61f, 76f, woodDark)
            for (y in listOf(49f, 74f, 99f)) {
                for ((column, tone) in listOf(mint, brass, blue, Color(0xFFDC8E8D)).withIndex()) {
                    val left = 38f + column * 10f + (if (y == 74f) 9 else 0)
                    panel(left, y - 20f + column % 3f, 8f, 19f - column % 3f, tone, 1f)
                    thread(left + 2, y - 8, left + 6, y - 8, Color(0xFFE9DCD4))
                }
                panel(31f, y, 68f, 4f, wood, 1f)
            }
            panel(24f, 16f, 82f, 7f, brass)
            panel(31f, 104f, 9f, 7f, wood)
            panel(91f, 104f, 9f, 7f, wood)
        }
        "v2_mueble_08" -> {
            thread(66f, 80f, 65f, 31f, Color(0xFF408A78), 4f)
            val leaves = listOf(42f to 37f, 91f to 41f, 31f to 56f, 101f to 57f, 59f to 17f)
            leaves.forEachIndexed { i, (tipX, tipY) ->
                val baseY = tipY + 25f
                fillShape(if (i % 2 == 0) Color(0xFF74C39D) else Color(0xFFA9D78D)) {
                    moveTo(65f, baseY)
                    quadraticTo(tipX - 13f, tipY + 3f, tipX, tipY)
                    quadraticTo(tipX + 17f, tipY - 2f, 65f, baseY); close()
                }
                thread(65f, baseY, tipX + 2, tipY + 4, Color(0xFF377E68))
            }
            fillShape(Color(0xFFC47F71)) {
                moveTo(42f, 79f); lineTo(89f, 79f); lineTo(81f, 106f)
                quadraticTo(66f, 115f, 49f, 105f); close()
            }
            panel(38f, 76f, 55f, 9f, Color(0xFFF1A28B), 4f)
            for (x in 48..84 step 9) thread(x.toFloat(), 88f, x * .82f + 12, 104f, Color(0xFFE2A389))
        }
        "v2_mueble_23" -> {
            thread(62f, 68f, 42f, 111f, wood, 6f)
            thread(65f, 68f, 86f, 111f, wood, 6f)
            thread(64f, 69f, 65f, 109f, brass, 4f)
            panel(54f, 56f, 23f, 18f, brass)
            withTransform({ rotate(-29f, Offset(63f, 49f)) }) {
                panel(27f, 42f, 75f, 16f, blue, 4f)
                panel(23f, 45f, 13f, 10f, brass)
                panel(55f, 40f, 6f, 20f, brass, 2f)
                panel(95f, 37f, 16f, 26f, mint, 5f)
                thread(100f, 41f, 100f, 52f, Color.White, 2f)
            }
        }
        "v2_mueble_34" -> {
            panel(28f, 98f, 74f, 11f, blue, 6f)
            fillShape(Color(0xFF8EA4C5)) {
                moveTo(64f, 101f); cubicTo(104f, 90f, 103f, 49f, 74f, 38f)
                lineTo(69f, 51f); cubicTo(93f, 67f, 80f, 85f, 60f, 90f); close()
            }
            withTransform({ rotate(22f, Offset(57f, 50f)) }) {
                panel(44f, 27f, 31f, 14f, mint, 5f)
                panel(47f, 37f, 25f, 27f, blue)
                panel(51f, 62f, 16f, 12f, brass)
            }
            drawCircle(brass, 8f, Offset(83f, 58f))
            drawCircle(outline, 4f, Offset(83f, 58f), style = Stroke(1.7f))
            panel(31f, 79f, 45f, 6f, Color(0xFF9B88C7))
            panel(44f, 76f, 15f, 4f, Color(0xFFDEF6E7), 1f)
        }
    }
}
