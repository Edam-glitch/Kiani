package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp

/** Articulated shoulder sleeve pass. Body layer hides inner shoulders for natural occlusion. */
internal fun DrawScope.drawMochiSleeves(
    outfit: String?,
    u: Float,
    lift: Float,
    leftRaise: Float,
    rightRaise: Float
) {
    val palette = mochiSleevePalette(outfit) ?: return
    val fabric = palette.first
    val cuff = palette.second
    val shadow = lerp(fabric, Color(0xFF45364F), .28f)
    fun drawSide(left: Boolean, raised: Float) {
        val x = if (left) 8f else 74f
        val center = if (left) 24f else 76f
        val direction = if (left) 1f else -1f
        withTransform({
            rotate(direction * raised.coerceIn(0f, 1f) * 56f,
                pivot = Offset(center*u, (56f-lift)*u))
        }) {
            drawOval(
                Brush.linearGradient(
                    listOf(lerp(fabric, Color.White, .38f), fabric, shadow),
                    start=Offset(x*u,(55f-lift)*u),
                    end=Offset((x+20f)*u,(73f-lift)*u)
                ),
                topLeft=Offset(x*u,(55f-lift)*u),
                size=Size(20f*u,18f*u)
            )
            drawOval(
                shadow.copy(alpha=.65f),
                topLeft=Offset(x*u,(55f-lift)*u),
                size=Size(20f*u,18f*u),
                style=Stroke(.55f*u)
            )
            drawLine(
                color=cuff,
                start=Offset((x+3f)*u,(69f-lift)*u),
                end=Offset((x+17f)*u,(69f-lift)*u),
                strokeWidth=1.55f*u,
                cap=StrokeCap.Round
            )
            drawLine(
                color=Color.White.copy(alpha=.27f),
                start=Offset((x+7f)*u,(58f-lift)*u),
                end=Offset((x+9f)*u,(62f-lift)*u),
                strokeWidth=.75f*u,
                cap=StrokeCap.Round
            )
        }
    }
    drawSide(left=true,raised=leftRaise)
    drawSide(left=false,raised=rightRaise)
}
