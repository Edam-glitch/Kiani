package com.example.ui.components
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

private data class HairStyle(val cut:String,val color:Color)
private val styles = listOf(
    HairStyle("sweep",Color(0xFF795B49)),
    HairStyle("tuft",Color(0xFF936D51)),
    HairStyle("curl",Color(0xFF503B37)),
    HairStyle("longcurl",Color(0xFF69493F)),
    HairStyle("fringe",Color(0xFF443447)),
    HairStyle("sweep",Color(0xFFAA795A)),
    HairStyle("pony",Color(0xFF795348)),
    HairStyle("twintail",Color(0xFF694C80)),
    HairStyle("spike",Color(0xFF454B72)),
    HairStyle("wave",Color(0xFFB88656)),
    HairStyle("braid",Color(0xFF73513F)),
    HairStyle("bun",Color(0xFF523A35)),
    HairStyle("mohawk",Color(0xFFB95076)),
    HairStyle("bowl",Color(0xFF795843)),
    HairStyle("curl",Color(0xFFE5DDF2)),
    HairStyle("spike",Color(0xFFE97D40)),
    HairStyle("spike",Color(0xFF83CDEB)),
    HairStyle("star",Color(0xFFE8BD62)),
    HairStyle("spike",Color(0xFFD9A94C)),
    HairStyle("rainbow",Color(0xFFC6A0E6)),
    HairStyle("mane",Color(0xFFB87548)),
    HairStyle("doublebraid",Color(0xFF705080)),
    HairStyle("crystal",Color(0xFF83CBDD)),
    HairStyle("moon",Color(0xFFB9B6E8)),
    HairStyle("wave",Color(0xFF52427F))
)
/** Optional visual layer; does not grant or persist equipment. */
internal fun DrawScope.drawMochiHair(id:String?,u:Float,top:Float,motion:Float) {
    val index=id?.takeIf{it.startsWith("v2_cabello_")}?.substringAfterLast('_')?.toIntOrNull()?.minus(1) ?: return
    val h=styles.getOrNull(index) ?: return
    val sway=motion.coerceIn(-1f,1f)*3f
    val dark=lerp(h.color,Color(0xFF30253C),.35f)
    fun p(x:Float,y:Float)=Offset(x*u,(top+y)*u)
    fun lock(x:Float,y:Float,w:Float,height:Float,c:Color=h.color) {
        drawOval(Brush.linearGradient(listOf(lerp(c,Color.White,.42f),c,lerp(c,dark,.5f)),start=p(x,y),end=p(x+w,y+height)),topLeft=p(x,y),size=Size(w*u,height*u))
    }
    fun shape(block:Path.()->Unit) {
        val path=Path().apply(block)
        drawPath(path,Brush.linearGradient(listOf(lerp(h.color,Color.White,.45f),h.color,dark),start=p(25f,-14f),end=p(75f,18f)))
        drawPath(path,dark,style=Stroke(.55f*u))
    }
    when(h.cut) {
        "curl","longcurl","rainbow","mane" -> {
            val palette=listOf(Color(0xFFECA1AD),Color(0xFFEBC58C),Color(0xFF9BD7B5),Color(0xFF9CBFE9),Color(0xFFC6A0E6))
            for(i in 0..6) lock(19f+i*8f+sway,-6f-kotlin.math.sin(i*3.14159/6).toFloat()*7f,16f,17f,if(h.cut=="rainbow")palette[i%5] else h.color)
            if(h.cut in listOf("longcurl","mane")) for(i in 0..3) {lock(12f+sway,4f+i*6f,14f,13f);lock(74f+sway,4f+i*6f,14f,13f)}
        }
        "spike","crystal","mohawk","star" -> shape {
            moveTo(p(22f,10f).x,p(22f,10f).y)
            for(i in 0..4){val x=27f+i*11f;lineTo(p(x+sway,-8f-(if(i==2)9f else 0f)).x,p(x+sway,-8f-(if(i==2)9f else 0f)).y);lineTo(p(x+6f,1f).x,p(x+6f,1f).y)}
            quadraticBezierTo(p(86f,4f).x,p(86f,4f).y,p(78f,13f).x,p(78f,13f).y)
            quadraticBezierTo(p(50f,5f).x,p(50f,5f).y,p(22f,10f).x,p(22f,10f).y);close()
        }
        else -> {
            if(h.cut=="bun")lock(39f+sway,-21f,23f,23f)
            if(h.cut in listOf("pony","twintail"))lock(72f+sway,-5f,19f,33f)
            if(h.cut=="twintail")lock(9f+sway,-5f,19f,33f)
            if(h.cut in listOf("braid","doublebraid"))for(i in 0..4){lock(75f+sway+i*.4f,3f+i*5f,10f,9f);if(h.cut=="doublebraid")lock(15f+sway-i*.4f,3f+i*5f,10f,9f)}
            shape {
                moveTo(p(17f,12f).x,p(17f,12f).y)
                cubicTo(p(16f,-13f).x,p(16f,-13f).y,p(65f+sway,-18f).x,p(65f+sway,-18f).y,p(80f,8f).x,p(80f,8f).y)
                quadraticBezierTo(p(65f,if(h.cut in listOf("fringe","bowl"))15f else 1f).x,p(65f,if(h.cut in listOf("fringe","bowl"))15f else 1f).y,p(48f,7f).x,p(48f,7f).y)
                quadraticBezierTo(p(32f,17f).x,p(32f,17f).y,p(17f,12f).x,p(17f,12f).y);close()
            }
        }
    }
}
