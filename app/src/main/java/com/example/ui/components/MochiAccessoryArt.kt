package com.example.ui.components
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** Accessory drafts, split into rear and front passes for correct occlusion. */
internal fun DrawScope.drawCatalogAccessory(id:String?,u:Float,lift:Float,motion:Float,rear:Boolean) {
    val n=id?.takeIf{it.startsWith("v2_accesorio_")}?.substringAfterLast('_')?.toIntOrNull() ?: return
    if(n !in 1..40 || n==2 || n==15) return
    val back=n in listOf(23,24,25,26,39)
    if(back!=rear)return
    val colors=listOf(0xFF9A7654,0xFF7766B4,0xFF48445D,0xFF34384C,0xFF6488B5,0xFFD3B480,0xFFAF7496,0xFFF0A9BC,0xFFE8BA58,0xFFBCA4E6,0xFF9B7895,0xFFF2DBE6,0xFFAD675E,0xFFF6D889,0xFF71C49D,0xFF73B5AA,0xFF52637B,0xFFC6D9EE,0xFF68528E,0xFF514356,0xFFE98DAE,0xFFD39C65,0xFF7295C3,0xFFBAC9DE,0xFFB9D9EE,0xFF8B6BA3,0xFFEAC768,0xFFAA6E8B,0xFF546C99,0xFF8278BC,0xFF615473,0xFFD2AC66,0xFF82B7A0,0xFFBC9DC9,0xFFF3EEE3,0xFFEAA7C4,0xFF9CD9EB,0xFFC5B7EE,0xFFF2E9D8,0xFF8270C5)
    val c=Color(colors[n-1]);val dark=lerp(c,Color(0xFF30253C),.45f)
    fun p(x:Float,y:Float)=Offset(x*u,(y-lift)*u)
    fun oval(x:Float,y:Float,w:Float,h:Float,col:Color=c) {
        drawOval(Brush.linearGradient(listOf(lerp(col,Color.White,.55f),col,lerp(col,dark,.4f)),start=p(x,y),end=p(x+w,y+h)),topLeft=p(x,y),size=Size(w*u,h*u))
        drawOval(dark,topLeft=p(x,y),size=Size(w*u,h*u),style=Stroke(.65f*u))
    }
    fun line(x:Float,y:Float,x2:Float,y2:Float,w:Float=1.4f,col:Color=dark)=drawLine(col,p(x,y),p(x2,y2),w*u,StrokeCap.Round)
    fun poly(vararg xy:Float) {
        val path=Path().apply{moveTo(p(xy[0],xy[1]).x,p(xy[0],xy[1]).y);for(i in 2 until xy.size step 2)lineTo(p(xy[i],xy[i+1]).x,p(xy[i],xy[i+1]).y);close()}
        drawPath(path,Brush.linearGradient(listOf(lerp(c,Color.White,.5f),c,dark),start=p(20f,5f),end=p(75f,80f)))
        drawPath(path,dark,style=Stroke(.7f*u))
    }
    when(n) {
        1,22 -> {oval(19f,64f,62f,10f);poly(59f,70f,72f,69f,75f+motion*3f,86f,62f,82f);line(64f,80f,72f,82f)}
        3,4,31 -> {for(x in listOf(25f,53f)){if(n==3){poly(x,43f,x+22f,43f,x+22f,57f,x,57f)}else oval(x,42f,22f,15f);line(x+4f,46f,x+9f,44f,1f,Color.White)};line(47f,49f,53f,49f)}
        5,6,7,33,34 -> {oval(25f,10f,50f,23f);oval(18f,27f,64f,7f);if(n==34)oval(44f,3f,12f,12f);if(n==5||n==33)oval(49f,28f,36f,6f)}
        8 -> for(i in 0..6){val x=22f+i*9f;oval(x,20f,10f,10f,if(i%2==0)c else Color(0xFFF5D58B));drawCircle(Color(0xFFFFF1CC),1.7f*u,p(x+5f,25f))}
        9,37,38,40 -> {poly(23f,29f,20f,12f,35f,21f,50f,5f,65f,21f,80f,12f,77f,29f);for(x in listOf(35f,50f,65f))oval(x-2f,23f,4f,4f,Color(0xFFF8E8C8))}
        10 -> {oval(22f,19f,56f,7f);oval(65f,15f,13f,12f)}
        11,12,13 -> {val h=if(n==12)29f else 17f;for(x in listOf(22f,64f)){if(n==12)oval(x,23f-h,14f,h+5f)else poly(x,28f,x+5f,28f-h,x+17f,28f)}}
        14 -> drawOval(c,topLeft=p(30f,7f),size=Size(40f*u,10f*u),style=Stroke(2.6f*u))
        16,17,18 -> {oval(15f,12f,70f,38f);if(n==18){drawOval(Color(0x3385CFFF),topLeft=p(18f,25f),size=Size(64f*u,43f*u));drawOval(dark,topLeft=p(18f,25f),size=Size(64f*u,43f*u),style=Stroke(1.5f*u))}else oval(20f,34f,60f,9f,Color(0xFF4C5268))}
        19,20,36 -> {poly(24f,28f,50f,if(n==20)10f else 0f,76f,28f);oval(17f,27f,66f,7f)}
        21,28 -> {val y=if(n==21)23f else 73f;poly(50f,y,34f,y-7f,34f,y+7f);poly(50f,y,66f,y-7f,66f,y+7f);oval(46f,y-4f,8f,8f)}
        23,24 -> {oval(9f,48f,20f,35f);oval(71f,48f,20f,35f);if(n==24){poly(8f,75f,18f,91f,26f,75f);poly(74f,75f,82f,91f,92f,75f)}}
        25,26,39 -> {val flap=motion*5f;poly(25f,62f,4f,35f+flap,8f,65f,2f,76f,28f,78f);poly(75f,62f,96f,35f+flap,92f,65f,98f,76f,72f,78f);line(9f,48f+flap,25f,71f);line(91f,48f+flap,75f,71f)}
        27 -> {line(26f,64f,50f,77f);line(74f,64f,50f,77f);poly(50f,72f,54f,77f,50f,82f,46f,77f)}
        29 -> poly(46f,69f,54f,69f,55f,83f,50f,88f,45f,83f)
        30 -> {drawArc(c,180f,180f,false,topLeft=p(19f,15f),size=Size(62f*u,55f*u),style=Stroke(4f*u));oval(13f,43f,12f,23f);oval(75f,43f,12f,23f)}
        32 -> {drawCircle(c,10f*u,p(64f,50f),style=Stroke(1.7f*u));line(73f,54f,78f,72f)}
        35 -> {for(x in listOf(28f,40f,52f))oval(x,5f,21f,22f);poly(29f,18f,71f,18f,68f,31f,32f,31f)}
    }
}
