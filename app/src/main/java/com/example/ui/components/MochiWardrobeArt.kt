package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

private data class Garment(val cut: String, val fabric: Color, val trim: Color, val detail: String)
private val garments = listOf(
    Garment("tee", Color(0xFFE8B9A6), Color(0xFFFFF2D8), "stripe"),
    Garment("sleep", Color(0xFFA9C9E8), Color(0xFFFFFFFF), "cloud"),
    Garment("hood", Color(0xFF65C5A5), Color(0xFFE0FFF1), "pocket"),
    Garment("jacket", Color(0xFF8274CC), Color(0xFFFFF3D9), "buttons"),
    Garment("jacket", Color(0xFF405879), Color(0xFFF2D7A0), "tie"),
    Garment("robe", Color(0xFFD88EA8), Color(0xFFFCE4BC), "flower"),
    Garment("robe", Color(0xFF393A50), Color(0xFFB44F64), "belt"),
    Garment("cape", Color(0xFF567D65), Color(0xFFD5B47A), "clasp"),
    Garment("coat", Color(0xFFB4C9E5), Color(0xFFFFFFFF), "buttons"),
    Garment("overalls", Color(0xFF6286B5), Color(0xFFF4C68B), "pocket"),
    Garment("tee", Color(0xFF4BAE91), Color(0xFFFFFFFF), "stripe"),
    Garment("shorts", Color(0xFF527EAD), Color(0xFFF5E4C3), "stripe"),
    Garment("armor", Color(0xFFE4EAF4), Color(0xFF699ACB), "panel"),
    Garment("jacket", Color(0xFF303044), Color(0xFFF8E4BD), "tie"),
    Garment("dress", Color(0xFFE8A7C7), Color(0xFFFFF2C5), "flower"),
    Garment("cape", Color(0xFFC98655), Color(0xFFF4D29C), "stripe"),
    Garment("coat", Color(0xFFE8BE55), Color(0xFFFFF4D0), "buttons"),
    Garment("sleep", Color(0xFF635BA5), Color(0xFFF8DC8A), "star"),
    Garment("overalls", Color(0xFF7C9264), Color(0xFFD6C099), "pocket"),
    Garment("armor", Color(0xFF8295B2), Color(0xFF70E5DF), "panel"),
    Garment("tee", Color(0xFFF0F0E8), Color(0xFF345B8C), "tie"),
    Garment("dress", Color(0xFFD47DB9), Color(0xFFF9D078), "star"),
    Garment("cape", Color(0xFF6C78B7), Color(0xFFD9E8FF), "moon"),
    Garment("coat", Color(0xFF927A65), Color(0xFFE7CBA0), "belt"),
    Garment("coat", Color(0xFFF0F2F5), Color(0xFF8ABFC5), "pocket"),
    Garment("overalls", Color(0xFFF3E8D6), Color(0xFFB95E62), "pocket"),
    Garment("robe", Color(0xFF8D414E), Color(0xFFE6BF72), "belt"),
    Garment("cape", Color(0xFF64428D), Color(0xFFF3CF75), "star"),
    Garment("armor", Color(0xFF793D51), Color(0xFFD9B16A), "belt"),
    Garment("hood", Color(0xFF555D77), Color(0xFFB4D8F3), "pocket"),
    Garment("hood", Color(0xFFE2A8C4), Color(0xFFFFF1DC), "cat"),
    Garment("sleep", Color(0xFF77B68A), Color(0xFFF3D88A), "spikes"),
    Garment("jacket", Color(0xFF517BA9), Color(0xFFD5E4F1), "buttons"),
    Garment("overalls", Color(0xFF7DAB70), Color(0xFFF8D68E), "flower"),
    Garment("armor", Color(0xFFD8A84F), Color(0xFFFFF2C7), "panel"),
    Garment("armor", Color(0xFF8CCBE0), Color(0xFFE8FCFF), "crystal"),
    Garment("jacket", Color(0xFF6654A5), Color(0xFFF7D583), "clasp"),
    Garment("dress", Color(0xFFC18CCF), Color(0xFFFBE2A0), "flower"),
    Garment("cape", Color(0xFF383866), Color(0xFFC6A5FF), "star"),
    Garment("robe", Color(0xFFD9D7F5), Color(0xFFF5D58A), "moon")
)

/** Match the articulated arms to the actual outfit material. */
internal fun mochiSleevePalette(id: String?): Pair<Color,Color>? {
    if (id == "ropa_basica" || id == "v2_ropa_04") {
        return Color(0xFFFFF3D9) to Color(0xFF51428D)
    }
    val index = id?.takeIf { it.startsWith("v2_ropa_") }
        ?.substringAfterLast('_')?.toIntOrNull()?.minus(1) ?: return null
    val g = garments.getOrNull(index) ?: return null
    if (g.cut !in setOf("tee","sleep","hood","jacket","coat","armor","robe")) return null
    return g.fabric to g.trim
}

/** Procedural wardrobe draft: distinct palettes, cuts and motifs; not final asset QA. */
internal fun DrawScope.drawCatalogGarment(id: String?, u: Float, lift: Float, motion: Float) {
    val index = id?.takeIf { it.startsWith("v2_ropa_") }?.substringAfterLast('_')?.toIntOrNull()?.minus(1) ?: return
    val g = garments.getOrNull(index) ?: return
    if (index == 3) return // dedicated varsity artwork
    // Shift the whole garment as one cloth layer; never stretch it while Mochi jumps.
    withTransform({ translate(top = -lift*u) }) {
    fun p(x: Float,y: Float) = Offset(x*u,y*u)
    val neck = 64f
    val sway = (motion-.5f)*2f
    val dark = lerp(g.fabric, Color(0xFF30283D), .38f)
    val light = lerp(g.fabric, Color.White, .35f)
    fun piece(color: Color = g.fabric, block: Path.() -> Unit) {
        val path = Path().apply(block)
        drawPath(path, Brush.verticalGradient(listOf(lerp(color,Color.White,.35f),color,lerp(color,Color(0xFF30283D),.3f)),startY=(neck-6f)*u,endY=91f*u))
        drawPath(path,dark,style=Stroke(.65f*u))
    }
    fun line(x:Float,y:Float,x2:Float,y2:Float,c:Color=g.trim,w:Float=1f) = drawLine(c,p(x,y),p(x2,y2),w*u,StrokeCap.Round)
    val wide = if(g.cut in listOf("cape","dress","robe")) 9f else 0f
    val hem = if(g.cut=="shorts") 86f else 84f
    piece {
        moveTo(19f*u,neck*u)
        quadraticBezierTo(50f*u,(neck+12f)*u,81f*u,neck*u)
        quadraticBezierTo((87f+wide+sway)*u,78f*u,(78f+wide+sway)*u,hem*u)
        quadraticBezierTo(50f*u,91f*u,(22f-wide+sway)*u,hem*u)
        quadraticBezierTo((13f-wide+sway)*u,78f*u,19f*u,neck*u);close()
    }
    // The articulated avatar rig now draws sleeves at the real arm pivots.
    when(g.cut) {
        "jacket","coat" -> { line(50f,neck+9f,50f,86f);line(28f,77f,39f,79f);line(61f,79f,72f,77f) }
        "robe" -> {line(29f,neck+3f,57f,83f,g.trim,2f);line(72f,neck+3f,43f,83f,g.trim,2f)}
        "hood" -> {line(40f,neck+7f,43f,78f);line(60f,neck+7f,57f,78f)}
        "overalls" -> {line(28f,neck,36f,79f,g.trim,4f);line(72f,neck,64f,79f,g.trim,4f)}
        "armor" -> {line(27f,neck+5f,38f,80f,g.trim,2f);line(73f,neck+5f,62f,80f,g.trim,2f)}
        "cape","dress" -> {line(27f,neck+4f,22f+sway,83f,g.trim);line(73f,neck+4f,78f+sway,83f,g.trim)}
        "shorts" -> line(50f,80f,50f,88f,dark,1.6f)
    }
    when(g.detail) {
        "buttons" -> for(y in listOf(76f,80f,84f)) drawCircle(g.trim,1.1f*u,p(53f,y))
        "stripe","belt" -> line(23f,80f,77f,80f,g.trim,2.4f)
        "pocket" -> {piece(g.trim){moveTo(40f*u,77f*u);lineTo(60f*u,77f*u);quadraticBezierTo(60f*u,87f*u,50f*u,87f*u);quadraticBezierTo(40f*u,87f*u,40f*u,77f*u);close()}}
        "tie" -> {piece(g.trim){moveTo(47f*u,73f*u);lineTo(53f*u,73f*u);lineTo(55f*u,82f*u);lineTo(50f*u,86f*u);lineTo(45f*u,82f*u);close()}}
        "panel","crystal" -> {piece(g.trim){moveTo(50f*u,73f*u);lineTo(60f*u,79f*u);lineTo(50f*u,86f*u);lineTo(40f*u,79f*u);close()};line(50f,74f,50f,85f,light)}
        "flower" -> for(x in listOf(33f,50f,67f)) {for(k in 0..4){val a=k*6.283185/5;drawCircle(g.trim,1.7f*u,p(x+2.4f*kotlin.math.cos(a).toFloat(),79f+2.4f*kotlin.math.sin(a).toFloat()))};drawCircle(light,1.4f*u,p(x,79f))}
        "moon" -> {drawCircle(g.trim,4f*u,p(50f,79f));drawCircle(g.fabric,3.4f*u,p(52f,77.5f))}
        "cloud" -> for(x in listOf(43f,49f,55f)) drawCircle(g.trim,3.5f*u,p(x,79f))
        "star" -> for(x in listOf(34f,50f,66f)){line(x-3f,79f,x+3f,79f);line(x,76f,x,82f)}
        "cat" -> {drawCircle(g.trim,4f*u,p(50f,80f));line(46f,77f,46f,74f);line(54f,77f,54f,74f)}
        "spikes" -> for(x in listOf(35f,45f,55f,65f)) piece(g.trim){moveTo((x-3f)*u,82f*u);lineTo(x*u,75f*u);lineTo((x+3f)*u,82f*u);close()}
        else -> drawCircle(g.trim,3f*u,p(50f,76f))
    }
    }
}
