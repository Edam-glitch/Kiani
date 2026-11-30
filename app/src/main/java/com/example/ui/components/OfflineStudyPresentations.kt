package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.ui.components.manga.StudioLibrary
import org.json.JSONArray
import org.json.JSONObject

/** Teaching presentations only; assessments remain in OfflineLessonReader. */
internal object OfflineStudyPresentations {
    fun available(id: String): List<Triple<String, String, String>> = buildList {
        if (OfflineLearningLibrary.cards.any { it.id == id }) {
            add(Triple("reading", "Lectura inmersiva", "Lee por secciones y reflexiona a tu ritmo."))
        }
        if (id == "arguments-evidence") add(Triple("debate", "Debate guiado", "Contrasta argumentos y evidencias."))
        if (id == "ecosystem") add(Triple("visual", "Exploración visual", "Explora las relaciones de una cadena alimentaria."))
        if (BuildConfig.DEBUG) when (id) {
            "matter-changes" -> {
                add(Triple("game", "Juego de secuencias", "Ordena etapas de un cambio de estado y comprueba tu secuencia."))
                add(Triple("audiovisual", "Secuencia audiovisual", "Recorre el ciclo del agua con ilustraciones y narración local."))
            }
            "water" -> add(Triple("case", "Caso práctico", "Contrasta evidencias para priorizar una intervención de ahorro."))
        }
        if (StudioLibrary.forLesson(id) != null) add(Triple("comic", "Manga educativo", "Explora el tema en un capítulo ilustrado con decisiones."))
    }

    private fun obj(vararg fields: Pair<String, Any>): JSONObject =
        JSONObject().apply { fields.forEach { (key, value) -> put(key, value) } }
    private fun array(vararg values: Any): JSONArray = JSONArray().apply { values.forEach { put(it) } }

    fun reading(lesson: OfflineLearningLibrary.Lesson): JSONObject = obj(
        "organizador_previo" to lesson.card.summary,
        "secciones_lectura" to array(
            obj("subtitulo" to "Comprende la idea", "texto_narrativo" to lesson.intro,
                "pausa_reflexiva" to "¿Cómo explicarías esta idea con tus palabras?"),
            obj("subtitulo" to "Aplica el concepto", "texto_narrativo" to lesson.example,
                "pausa_reflexiva" to "Piensa en otro ejemplo de tu vida cotidiana.")
        ),
        "glosario_contextual" to array(obj("termino" to lesson.card.title, "definicion" to lesson.intro))
    )

    fun debate(): JSONObject = obj(
        "contexto_debate" to obj("escenario" to "La biblioteca escolar",
            "situacion_detonante" to "Un grupo propone ampliar el horario. El caso es ficticio.",
            "pregunta_central_debate" to "¿Qué evidencia necesitamos para tomar una decisión?"),
        "personajes_debate" to array(obj("id_personaje" to "ana", "nombre" to "Ana"),
            obj("id_personaje" to "leo", "nombre" to "Leo")),
        "intercambios_debate" to array(
            obj("hablante_id" to "ana", "contenido" to "Propongo ampliar el horario porque algunos estudiantes necesitan un lugar para estudiar."),
            obj("hablante_id" to "leo", "contenido" to "Antes de decidir, revisemos los registros de asistencia y el personal disponible."),
            obj("hablante_id" to "ana", "contenido" to "Podemos preguntar a estudiantes y comparar alternativas. Si los datos contradicen mi idea, la revisaré.")
        ),
        "evidencias_y_escenarios" to array(
            obj("tipo" to "Registro hipotético", "enunciado" to "Consultar asistencia por hora permite estimar la demanda.",
                "fuente_o_condicion" to "Ejemplo ficticio: no representa datos de una biblioteca real."),
            obj("tipo" to "Restricción", "enunciado" to "También hay que comprobar si existe personal disponible.",
                "fuente_o_condicion" to "Información que falta verificar.")
        ),
        "preguntas_socraticas" to array(obj("pregunta" to "¿Qué información podría cambiar tu conclusión?")),
        "turnos_participacion_estudiante" to array(obj("consigna_participacion" to "Escribe una razón y una evidencia que buscarías."))
    )

    fun game(): JSONObject = obj(
        "contexto_juego" to "Reconstruye el recorrido de una gota desde el suelo hasta que vuelve en forma de lluvia.",
        "rondas_practica" to array(obj(
            "modo" to "order", "consigna" to "Ordena los estados desde el agua del charco.",
            "cartas" to array(
                obj("id" to "rain", "texto" to "Las gotas crecen y precipitan."),
                obj("id" to "sun", "texto" to "El Sol aporta energía al agua del charco."),
                obj("id" to "cloud", "texto" to "El aire se enfría y el vapor se condensa."),
                obj("id" to "gas", "texto" to "Parte del agua líquida pasa al aire como vapor.")
            ),
            "solucion_ids" to array("sun", "gas", "cloud", "rain"),
            "retroalimentacion" to "Empieza por el charco. El cambio a vapor ocurre antes de la formación de las gotas en las nubes."
        ))
    )

    fun case(): JSONObject = obj(
        "rol_estudiante" to "Equipo ambiental escolar",
        "situacion" to "El consumo de agua subió en una escuela ficticia. El equipo debe distinguir una fuga de un aumento de uso.",
        "evidencias" to array(
            obj("id" to "A", "texto" to "El medidor avanzó durante la noche, cuando no había estudiantes.", "origen" to "Registro nocturno simulado."),
            obj("id" to "B", "texto" to "La asistencia se mantuvo estable durante las tres últimas semanas.", "origen" to "Registro escolar ficticio."),
            obj("id" to "C", "texto" to "Hay un sanitario que sigue descargando agua después de cerrar.", "origen" to "Observación de mantenimiento simulada.")
        ),
        "tarea_previa" to "Elige la primera intervención y justifícala con dos piezas de evidencia."
    )

    fun audiovisual(): JSONObject = obj(
        "escenas" to array(
            obj("inicio_segundos" to 0, "fin_segundos" to 12, "descripcion_visual" to "El recorrido del agua comienza al recibir energía.",
                "narracion" to "El agua de la superficie absorbe energía del Sol. Parte del agua pasa a vapor y se mezcla con el aire."),
            obj("inicio_segundos" to 12, "fin_segundos" to 24, "descripcion_visual" to "Enfriamiento, condensación y regreso a la superficie.",
                "narracion" to "Cuando el aire se enfría, el vapor puede formar gotas. Si crecen lo suficiente precipitan y vuelven a la superficie.")
        )
    )

    fun visual(): JSONObject {
        fun node(id: String, label: String, description: String, x: Double): JSONObject = obj(
            "id_elemento" to id, "etiqueta" to label, "descripcion_accesible" to description,
            "tipo_elemento" to "nodo", "coordenadas_normalizadas" to obj("x" to x, "y" to 0.35, "ancho" to 0.22, "alto" to 0.30))
        fun edge(from: String, to: String, label: String): JSONObject = obj(
            "origen_id" to from, "destino_id" to to, "descripcion_accesible" to label)
        return obj(
            "instrucciones_exploracion" to array("De izquierda a derecha: planta, oruga y ave. Selecciona cada organismo para explorar su función."),
            "elementos_visuales" to array(
                node("plant", "Planta", "Productor: transforma energía luminosa en materia orgánica.", 0.04),
                node("caterpillar", "Oruga", "Consumidor: obtiene energía al comer hojas.", 0.39),
                node("bird", "Ave", "Consumidor: obtiene energía al alimentarse de la oruga.", 0.74)),
            "conexiones_y_relaciones" to array(
                edge("plant", "caterpillar", "La oruga obtiene energía al comer la planta."),
                edge("caterpillar", "bird", "El ave obtiene energía al comer la oruga.")),
            "interacciones_disponibles" to array()
        )
    }
}

@Composable
internal fun OfflineStudyPresentation(lesson: OfflineLearningLibrary.Lesson, format: String, onOpenComic: () -> Unit) {
    val key = "local-study:${lesson.card.id}:$format"
    when (format) {
        "reading" -> ReadingStudy(remember(key) { OfflineStudyPresentations.reading(lesson) }, key)
        "debate" -> if (lesson.card.id == "arguments-evidence") DebateStudy(remember(key) { OfflineStudyPresentations.debate() }, key)
        "visual" -> if (lesson.card.id == "ecosystem") VisualStudy(remember(key) { OfflineStudyPresentations.visual() }, key)
        "game" -> if (BuildConfig.DEBUG && lesson.card.id == "matter-changes")
            GameStudy(remember(key) { OfflineStudyPresentations.game() }, key) {}
        "case" -> if (BuildConfig.DEBUG && lesson.card.id == "water")
            CaseStudy(remember(key) { OfflineStudyPresentations.case() }, key)
        "audiovisual" -> if (BuildConfig.DEBUG && lesson.card.id == "matter-changes")
            AudiovisualStudy(remember(key) { OfflineStudyPresentations.audiovisual() }, key) { index, description ->
                val context = LocalContext.current
                val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, context, index) {
                    value = withContext(Dispatchers.IO) {
                        context.assets.open("manga/agua/page-${index + 1}-low.webp").use {
                            BitmapFactory.decodeStream(it)?.asImageBitmap()
                        }
                    }
                }
                bitmap?.let {
                    Image(it, description, Modifier.fillMaxWidth().height(250.dp), contentScale = ContentScale.Fit)
                }
            }
        "comic" -> if (StudioLibrary.forLesson(lesson.card.id) != null) {
            Button(onClick = onOpenComic, modifier = Modifier.fillMaxWidth().testTag("open_manga_studio_lesson")) {
                Text("Leer capítulo en Manga Studio")
            }
        }
    }
}
