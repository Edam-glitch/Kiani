package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** Original vector artwork in the avatar's 100-unit coordinate system. */
internal fun DrawScope.drawMochiWearables(u: Float, lift: Float, outfit: String?, accessory: String?, motion: Float) {
    fun p(x: Float, y: Float) = Offset(x*u,y*u)
    val navy = Color(0xFF39345E)
    val ivory = Color(0xFFFFF3D9)
    fun shape(fill: Brush, outline: Color, build: Path.() -> Unit) {
        val path = Path().apply(build)
        drawPath(path, fill)
        drawPath(path, outline, style = Stroke(.65f*u))
    }
    fun seam(x: Float,y: Float,x2: Float,y2: Float,color: Color,width: Float=.6f) {
        drawLine(color,p(x,y),p(x2,y2),width*u,StrokeCap.Round)
    }
    if (outfit == "ropa_basica" || outfit == "v2_ropa_04") {
        val hem = 84f
        val neck = 64f-lift*.35f
        shape(Brush.verticalGradient(listOf(Color(0xFF9D8CE5),Color(0xFF51428D)),startY=neck*u,endY=hem*u),navy) {
            moveTo(18f*u,neck*u)
            cubicTo(27f*u,(neck+3f)*u,38f*u,(neck+7f)*u,50f*u,(neck+8f)*u)
            cubicTo(62f*u,(neck+7f)*u,73f*u,(neck+3f)*u,82f*u,neck*u)
            quadraticBezierTo(88f*u,78f*u,76f*u,82f*u)
            quadraticBezierTo(50f*u,89f*u,24f*u,82f*u)
            quadraticBezierTo(12f*u,78f*u,18f*u,neck*u); close()
        }
        shape(Brush.linearGradient(listOf(ivory,Color(0xFFC7B8D8)),start=p(17f,neck),end=p(34f,81f)),navy) {
            moveTo(18f*u,neck*u); quadraticBezierTo(8f*u,(neck+2f)*u,10f*u,75f*u)
            quadraticBezierTo(15f*u,81f*u,25f*u,77f*u); lineTo(28f*u,(neck+4f)*u); close()
        }
        shape(Brush.linearGradient(listOf(ivory,Color(0xFFC7B8D8)),start=p(72f,neck),end=p(90f,81f)),navy) {
            moveTo(82f*u,neck*u); quadraticBezierTo(92f*u,(neck+2f)*u,90f*u,75f*u)
            quadraticBezierTo(85f*u,81f*u,75f*u,77f*u); lineTo(72f*u,(neck+4f)*u); close()
        }
        seam(50f,neck+8f,50f,85f,ivory,1.2f)
        seam(30f,77f,38f,79f,ivory,1.2f)
        seam(62f,79f,70f,77f,ivory,1.2f)
        for(y in listOf(76f,80f,84f)) drawCircle(ivory,.85f*u,p(53f,y))
        drawCircle(Color(0xFFF6CE83),3f*u,p(65f,neck+9f))
        seam(63.5f,neck+9f,66.5f,neck+9f,navy)
    }
    when(accessory) {
        "accesorio_gafas_estudio", "v2_accesorio_02" -> {
            val y = 50.5f-lift
            for(x in listOf(36f,64f)) {
                drawCircle(Color(0x1AABDFFF),10f*u,p(x,y))
                drawCircle(navy,10f*u,p(x,y),style=Stroke(1.4f*u))
                seam(x-6f,y-4f,x-2f,y-8f,Color.White.copy(alpha=.7f),1.1f)
            }
            seam(46f,y,54f,y,navy,1.4f)
            seam(26f,y,19f,y-2f,navy,1.2f)
            seam(74f,y,81f,y-2f,navy,1.2f)
        }
        "accesorio_brote_mochi", "v2_accesorio_15" -> {
            val y = 25f-lift
            val sway = (motion-.5f)*4f
            seam(50f,y+2f,50f+sway,y-10f,Color(0xFF43866A),2f)
            shape(Brush.linearGradient(listOf(Color(0xFFDBFFD0),Color(0xFF4DAD80)),start=p(35f,y-17f),end=p(50f,y)),Color(0xFF43866A)) {
                moveTo((50f+sway)*u,(y-7f)*u)
                quadraticBezierTo(33f*u,(y-6f)*u,35f*u,(y-18f)*u)
                quadraticBezierTo(49f*u,(y-20f)*u,(50f+sway)*u,(y-7f)*u); close()
            }
            shape(Brush.linearGradient(listOf(Color(0xFFD8FFC5),Color(0xFF62BC8D)),start=p(51f,y-18f),end=p(65f,y)),Color(0xFF43866A)) {
                moveTo((50f+sway)*u,(y-10f)*u)
                quadraticBezierTo(52f*u,(y-24f)*u,66f*u,(y-20f)*u)
                quadraticBezierTo(67f*u,(y-8f)*u,(50f+sway)*u,(y-10f)*u); close()
            }
        }
    }
}
