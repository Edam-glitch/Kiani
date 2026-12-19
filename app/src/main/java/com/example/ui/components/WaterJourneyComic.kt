package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Original illustrated episode, authored locally. Not an assessment or bank replacement. */
internal object WaterJourneyComic {
    const val correctId = "condensation"
    val content = MangaDiagnosticContent(
        activityId = "local-comic-water-cycle",
        activityVersion = "1.0.0",
        title = "El viaje de una gota",
        instructions = "Acompaña a Mochi y descubre cómo el agua cambia de lugar y de estado.",
        panels = listOf(
            MangaPanelUi(1, "Un lago recibe la luz del sol. Flechas claras ascienden desde el agua.",
                "Mochi observa la superficie del lago.", "Una mañana, el sol calienta el agua del lago.",
                listOf(MangaDialogueUi("Mochi", "Parte del agua líquida se transforma en vapor y sube. ¡Es la evaporación!")),
                imageKey = "water-evaporation"),
            MangaPanelUi(2, "En el aire frío, pequeñas gotas se agrupan formando una nube.",
                "Mochi observa las gotas de la nube.", "Al ascender, el vapor de agua se enfría.",
                listOf(MangaDialogueUi("Mochi", "El vapor se transforma en gotitas líquidas. Eso es condensación.")),
                imageKey = "water-condensation"),
            MangaPanelUi(3, "La lluvia cae de la nube a las montañas y al lago.",
                "Mochi ve que el agua regresa a la superficie.", "Las gotas crecen y, cuando pueden caer, llega la lluvia.",
                listOf(MangaDialogueUi("Mochi", "La precipitación devuelve agua a la superficie. ¡El ciclo continúa!")),
                imageKey = "water-rain")
        ),
        question = "¿Qué proceso convierte el vapor de agua en gotitas líquidas?",
        questionContext = "Recuerda lo que ocurrió cuando el vapor se enfrió.",
        options = listOf(MangaOptionUi("evaporation", "Evaporación"), MangaOptionUi(correctId, "Condensación"),
            MangaOptionUi("precipitation", "Precipitación")),
        phase = MangaPhase.LEARN_THEN_QUESTION
    )
}

@Composable
internal fun WaterJourneyArt(panel: MangaPanelUi) {
    Canvas(Modifier.fillMaxWidth().aspectRatio(1.45f).clip(RoundedCornerShape(16.dp))
        .semantics { contentDescription = panel.sceneDescription }) {
        val w = size.width
        val h = size.height
        val u = w/100f
        fun p(x:Float,y:Float) = Offset(x*u,y*h/70f)
        val rain = panel.number == 3
        val sky = if(rain) Color(0xFF405879) else Color(0xFF92CCE8)
        drawRect(Brush.verticalGradient(listOf(sky, if(rain) Color(0xFFBCCBD9) else Color(0xFFF6EBD5))))
        fun hill(color:Color, points:List<Pair<Float,Float>>) {
            val path=Path().apply {
                moveTo(0f,h)
                points.forEach { (x,y) -> lineTo(p(x,y).x,p(x,y).y) }
                lineTo(w,h);close()
            }
            drawPath(path,color)
        }
        fun cloud(x:Float,y:Float,s:Float, dark:Boolean=false) {
            val base=if(dark) Color(0xFF8195B5) else Color(0xFFE0EBF4)
            val light=if(dark) Color(0xFFB8C9DC) else Color.White
            for ((dx,dy,r) in listOf(Triple(-12f,2f,10f),Triple(-4f,-4f,13f),Triple(9f,0f,12f),Triple(18f,4f,8f))) {
                val c=p(x+dx*s,y+dy*s)
                drawCircle(Brush.radialGradient(listOf(light,base),center=c-Offset(0f,r*s*u*.2f),radius=r*s*u*1.4f),r*s*u,c)
            }
        }
        if(panel.number==1) {
            val sun=p(78f,15f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFEAB0),Color(0x00FFEAB0)),sun,19*u),19*u,sun)
            drawCircle(Color(0xFFFFD36F),8*u,sun)
            cloud(20f,12f,.50f)
        } else cloud(50f,18f,1.25f,rain)
        hill(Color(0xFF799AAE),listOf(0f to 43f,17f to 25f,35f to 44f,55f to 30f,75f to 43f,90f to 24f,100f to 40f))
        hill(Color(0xFF6BA69A),listOf(0f to 48f,22f to 38f,45f to 50f,70f to 38f,100f to 48f))
        val lake=Path().apply {
            moveTo(0f,p(0f,52f).y);quadraticBezierTo(w*.5f,p(0f,43f).y,w,p(0f,52f).y)
            lineTo(w,h);lineTo(0f,h);close()
        }
        drawPath(lake,Brush.verticalGradient(listOf(Color(0xFF8DDCE0),Color(0xFF3685A3)),startY=h*.65f,endY=h))
        repeat(8) { i ->
            val x=(i*19%91).toFloat()
            val y=56f+(i%3)*5f
            drawLine(Color.White.copy(alpha=.4f),p(x,y),p(x+7f,y),.5f*u,StrokeCap.Round)
        }
        if(panel.number==1) {
            for(x in listOf(34f,48f,62f)) {
                val path=Path().apply { moveTo(p(x,49f).x,p(x,49f).y);cubicTo(p(x-6f,43f).x,p(x-6f,43f).y,p(x+6f,36f).x,p(x+6f,36f).y,p(x,27f).x,p(x,27f).y) }
                drawPath(path,Color.White.copy(alpha=.85f),style=Stroke(1.4f*u,cap=StrokeCap.Round))
                drawLine(Color.White,p(x,27f),p(x-3f,31f),1.3f*u,StrokeCap.Round)
                drawLine(Color.White,p(x,27f),p(x+3f,31f),1.3f*u,StrokeCap.Round)
            }
        } else if(panel.number==2) {
            for(i in 0..12) {
                val x=29f+(i*11%43)
                val y=11f+(i*7%19)
                drawCircle(Color(0xFF75BBD3),1.35f*u,p(x,y))
                drawCircle(Color.White,.42f*u,p(x-.3f,y-.3f))
            }
        } else {
            repeat(22) { i ->
                val x=18f+(i*13%65);val y=28f+(i*7%26)
                drawLine(Color(0xFFCCEEFF),p(x,y),p(x-2f,y+5f),.85f*u,StrokeCap.Round)
            }
        }
        // Original plush character in the foreground; silhouette and eyes are consistent between panels.
        val cx=16f;val cy=55f
        drawOval(Color(0x22443551),p(cx-10f,cy+9f),Size(20f*u,3f*u))
        drawOval(Color(0xFFB79CCF),p(cx-10f,cy+2f),Size(7f*u,8f*u))
        drawOval(Color(0xFFB79CCF),p(cx+3f,cy+2f),Size(7f*u,8f*u))
        drawOval(Brush.radialGradient(listOf(Color(0xFFFFF1F9),Color(0xFFD7C0F0),Color(0xFFB39AD4)),p(cx-3f,cy-6f),20*u),
            p(cx-10f,cy-10f),Size(20f*u,19f*u))
        for(dx in listOf(-3.5f,3.5f)) {
            drawOval(Color(0xFF443651),p(cx+dx-1.15f,cy-3f),Size(2.3f*u,3.6f*u))
            drawCircle(Color.White,.55f*u,p(cx+dx-.3f,cy-2f))
        }
        drawCircle(Color(0xFFF6B1CB),1.65f*u,p(cx-6f,cy+1f))
        drawCircle(Color(0xFFF6B1CB),1.65f*u,p(cx+6f,cy+1f))
        drawArc(Color(0xFF443651),0f,180f,false,p(cx-1.6f,cy+.5f),Size(3.2f*u,2f*u),style=Stroke(.5f*u,cap=StrokeCap.Round))
    }
}
