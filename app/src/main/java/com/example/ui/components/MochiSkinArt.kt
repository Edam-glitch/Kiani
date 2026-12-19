package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.sin
import kotlin.math.cos

/** Skin material layer clipped to the body; face and clothing remain separate. */
internal fun DrawScope.drawMochiSkin(id:String?,body:Path,u:Float,top:Float,phase:Float) {
    val n=when(id) {
        "skin_especial" -> 11
        "skin_epica" -> 12
        "skin_legendaria" -> 13
        else -> id?.takeIf{it.startsWith("v2_skin_")}?.substringAfterLast('_')?.toIntOrNull() ?: return
    }
    if(n !in 1..15)return
    fun p(x:Float,y:Float)=Offset(x*u,(top+y)*u)
    fun star(x:Float,y:Float,r:Float,c:Color) {
        val path=Path().apply{
            for(i in 0..7){val a=i*Math.PI/4-Math.PI/2;val rr=if(i%2==0)r else r*.24f;val q=p(x+cos(a).toFloat()*rr,y+sin(a).toFloat()*rr);if(i==0)moveTo(q.x,q.y)else lineTo(q.x,q.y)};close()
        }
        drawPath(path,c)
    }
    fun facet(x:Float,y:Float,w:Float,h:Float,c:Color) {
        val path=Path().apply{moveTo(p(x,y-h).x,p(x,y-h).y);lineTo(p(x+w,y).x,p(x+w,y).y);lineTo(p(x,y+h).x,p(x,y+h).y);lineTo(p(x-w,y).x,p(x-w,y).y);close()}
        drawPath(path,Brush.linearGradient(listOf(Color.White.copy(alpha=.7f),c.copy(alpha=.6f),c.copy(alpha=.1f)),start=p(x-w,y-h),end=p(x+w,y+h)))
    }
    clipPath(body) {
        when(n) {
            1 -> {for(x in listOf(20f,80f)) {drawLine(Color(0xFFB7A1D8),p(x-3f,38f),p(x+3f,38f),1.5f*u);drawLine(Color(0xFFB7A1D8),p(x,35f),p(x,41f),1.5f*u)}}
            2,9,10,13 -> {
                val palette=when(n){9->listOf(Color(0xFFE8E1FF),Color(0xFFFFD98C));10->listOf(Color(0xFFBBA6FF),Color(0xFF8EE6F1));13->listOf(Color(0xFFFFE3A1),Color(0xFFB9AAFF));else->listOf(Color(0xFFF5E8FF),Color(0xFFADD9FF))}
                drawOval(Brush.radialGradient(listOf(palette[0].copy(alpha=.45f),Color.Transparent),center=p(72f,42f),radius=35f*u),topLeft=p(37f,7f),size=Size(70f*u,70f*u))
                for(i in 0..9){val x=18f+(i*19%65);val y=5f+(i*13%53);if(y !in 18f..38f || x<25f || x>75f)star(x,y,1.5f+phase*(i%3),palette[i%2].copy(alpha=.55f+phase*.35f))}
            }
            3 -> for(i in 0..11){val x=18f+i*6f;val y=8f+(i*7%12);drawCircle(listOf(Color(0xFFE7A4B6),Color(0xFFB8A4E8),Color(0xFFE8C775))[i%3],1.5f*u,p(x,y))}
            4,6,11 -> {val c=when(n){4->Color(0xFF9ACBE5);6->Color(0xFFB7EDFF);else->Color(0xFF57BFA1)};for(x in listOf(19f,30f,70f,81f))facet(x,40f,5f,11f,c);facet(50f,8f,9f,6f,c)}
            5 -> {for(i in 0..5){val x=18f+i*12f;val y=51f+sin(i+phase*3f)*3f;val flame=Path().apply{moveTo(p(x-7f,60f).x,p(x-7f,60f).y);quadraticBezierTo(p(x-10f,y).x,p(x-10f,y).y,p(x,y-12f).x,p(x,y-12f).y);quadraticBezierTo(p(x+9f,y).x,p(x+9f,y).y,p(x+7f,60f).x,p(x+7f,60f).y);close()};drawPath(flame,Brush.verticalGradient(listOf(Color(0xFFFFD58A),Color(0xFFE86E55)),startY=(top+y-12f)*u,endY=(top+60f)*u))}}
            7 -> drawOval(Brush.radialGradient(listOf(Color.White.copy(alpha=.8f),Color(0xFFB7D8E9).copy(alpha=.1f),Color.Transparent),center=p(50f,52f),radius=38f*u),topLeft=p(12f,14f),size=Size(76f*u,76f*u))
            8 -> for(i in 0..3)for(j in 0..2){val x=15f+i*6f;val y=37f+j*7f;facet(x,y,3f,4f,Color(0xFF579E81));facet(100f-x,y,3f,4f,Color(0xFF579E81))}
            12 -> {facet(50f,8f,8f,6f,Color(0xFFE9AF45));for(x in listOf(19f,81f))star(x,42f,5f,Color(0xFFFFE6A1))}
            14 -> {val path=Path().apply{moveTo(p(10f,15f).x,p(10f,15f).y);cubicTo(p(30f,0f).x,p(30f,0f).y,p(65f,25f).x,p(65f,25f).y,p(90f,8f).x,p(90f,8f).y)};drawPath(path,Brush.horizontalGradient(listOf(Color(0xFF8BE7D0),Color(0xFFBDA7FF),Color(0xFFF1B6D5)),startX=10f*u,endX=90f*u),style=Stroke((4f+phase*2f)*u,cap=StrokeCap.Round))}
            15 -> {drawCircle(Color(0xFFFFE7B2),6f*u,p(50f,9f));drawCircle(Color(0xFFB9B7E4),5f*u,p(53f,7f));for(x in listOf(20f,80f))star(x,38f,3f,Color(0xFFFFF0C8))}
        }
    }
}
