package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val mochiParticleColors = listOf(
    Color(0xFFE9A5CB), Color(0xFFBAA4E9), Color(0xFFF6CB75),
    Color(0xFF80CDB8), Color(0xFF94C5EB)
)

/**
 * Deterministic, camera-space particle passes for specific celebratory emotes.
 * No random allocations or timers: paused frames always render identically.
 */
internal fun DrawScope.drawMochiEmoteParticles(emoteId: String?, progress: Float, u: Float) {
    if (!progress.isFinite() || progress <= 0f || progress >= 1f) return
    val id = emoteId?.removePrefix("v2_emote_")?.toIntOrNull() ?: return
    if (emoteId?.startsWith("v2_emote_") != true) return
    if (id != 4 && id != 9 && id != 22 && id != 23 && id != 30) return

    val t = progress.coerceIn(0f,1f)
    val envelope = (sin(PI*t).toFloat()*2.2f).coerceIn(0f,1f)
    val warm = mochiParticleColors
    // Reuse one scratch path for all particles in this draw pass.
    val p = Path()
    val outline = Stroke(.35f*u)
    val outlineColor = Color.White.copy(alpha=.5f*envelope)
    fun diamond(x:Float,y:Float,r:Float,c:Color) {
        p.reset()
        p.apply {
            moveTo((x)*u,(y-r)*u)
            lineTo((x+r*.65f)*u,y*u)
            lineTo(x*u,(y+r)*u)
            lineTo((x-r*.65f)*u,y*u)
            close()
        }
        drawPath(p,c)
        drawPath(p,outlineColor,style=outline)
    }
    fun heart(x:Float,y:Float,r:Float,c:Color) {
        p.reset()
        p.apply {
            moveTo(x*u,(y+r)*u)
            cubicTo((x-r*2)*u,(y-.1f*r)*u,(x-r)*u,(y-r)*u,x*u,(y-.38f*r)*u)
            cubicTo((x+r)*u,(y-r)*u,(x+r*2)*u,(y-.1f*r)*u,x*u,(y+r)*u)
            close()
        }
        drawPath(p,c)
    }
    when (id) {
        4 -> {
            for (i in 0..4) {
                val x=23f+i*13f+sin((t*2+i)*PI).toFloat()*3f
                val y=37f-25f*t-(i%2)*6f
                heart(x,y,3.4f,Color(0xFFF2A1BA).copy(alpha=envelope*.72f))
            }
        }
        9, 30 -> {
            val count=if (id==9) 10 else 8
            for (i in 0 until count) {
                val angle=2*PI*i/count + t*(if(id==9) 1.8 else -.7)
                val radius=if (id==9) 25f+9f*t else 34f+4f*sin(t*PI).toFloat()
                val x=50f+cos(angle).toFloat()*radius
                val y=54f+sin(angle).toFloat()*radius*.83f
                diamond(x,y,if (i%3==0)3.5f else 2.2f,warm[i%warm.size].copy(alpha=envelope*.75f))
            }
        }
        22 -> {
            // Gravity-like confetti flight, staggered but reproducible at every timestamp.
            for (i in 0..15) {
                val delay=(i%5)*.045f
                val q=((t-delay)/(.9f-delay)).coerceIn(0f,1f)
                val angle=((i*137)%360)*PI/180
                val spread=18f+((i*17)%21)
                val x=50f+cos(angle).toFloat()*spread*q
                val y=24f-24f*q+48f*q*q+sin(i.toDouble()*2).toFloat()*4f
                val fade=envelope*(1f-q*.7f)
                diamond(x,y,1.8f+(i%3)*.5f,warm[i%warm.size].copy(alpha=fade))
            }
        }
        23 -> {
            for (i in 0..7) {
                val a=2*PI*i/8
                val radius=14f+27f*t
                val x=50f+cos(a).toFloat()*radius
                val y=50f+sin(a).toFloat()*radius
                diamond(x,y,2.2f,warm[(i+2)%warm.size].copy(alpha=envelope*.8f))
            }
        }
    }
}
