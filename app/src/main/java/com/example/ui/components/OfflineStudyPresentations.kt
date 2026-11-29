package com.example.ui.components

import androidx.compose.foundation.layout.*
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
        "comic" -> if (StudioLibrary.forLesson(lesson.card.id) != null) {
            Button(onClick = onOpenComic, modifier = Modifier.fillMaxWidth().testTag("open_manga_studio_lesson")) {
                Text("Leer capítulo en Manga Studio")
            }
        }
    }
}
