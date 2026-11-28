package com.example.ui.components

import org.json.JSONArray
import org.json.JSONObject

/**
 * Maps a validated, versioned manga item to a presentation-only contract.
 * Does not select activities, grade answers, determine retention eligibility,
 * or write Firebase. Those responsibilities remain with the diagnostic engine.
 *
 * For deferred retrieval the caller must verify prior exposure and eligibility
 * against server time, then pass authorizedDeferredRetrieval=true.
 */
object MangaBankPresentation {
    fun fromActivity(
        item: JSONObject,
        authorizedDeferredRetrieval: Boolean = false
    ): MangaDiagnosticContent {
        require(item.getString("formato") == "manga_narrativa")
        val dimension = item.getString("dimension_evaluada")
        val isDeferred = dimension == "retencion_diferida"
        require(isDeferred == (item.getString("tipo_evaluacion") == "diferida"))
        require(!isDeferred || authorizedDeferredRetrieval) { "Deferred retrieval is not yet eligible." }
        val id = item.getString("id")
        val version = item.getString("version")
        val educational = item.getJSONObject("contenido_educativo")
        val question = item.getJSONObject("pregunta")
        val preference = dimension == "preferencias_personales"
        val panels = if (isDeferred) emptyList() else {
            val names = educational.getJSONArray("personajes").objects().associate {
                it.getString("id_personaje") to it.getString("nombre")
            }
            educational.getJSONArray("vinetas").objects().map { panel ->
                val number = panel.getInt("numero_vineta")
                MangaPanelUi(
                    number = number,
                    sceneDescription = panel.getString("descripcion_visual"),
                    action = panel.getString("accion"),
                    narration = if (panel.isNull("narracion")) null else panel.getString("narracion"),
                    dialogues = panel.getJSONArray("dialogos").objects().map { line ->
                        val speaker = line.getString("personaje_id")
                        MangaDialogueUi(
                            speaker = names[speaker] ?: when (speaker) {
                                "NARRADOR" -> "Narrador"
                                "VOZ_OFF" -> "Voz en off"
                                else -> throw IllegalArgumentException("Unknown manga speaker: $speaker")
                            },
                            text = line.getString("texto"),
                            kind = line.getString("tipo_globo")
                        )
                    },
                    soundEffects = panel.getJSONArray("onomatopeyas").let { a ->
                        (0 until a.length()).map { a.getString(it) }
                    },
                    imageKey = "$id/$version/panel-$number"
                )
            }
        }
        return MangaDiagnosticContent(
            activityId = id,
            activityVersion = version,
            title = educational.getString("titulo"),
            instructions = if (isDeferred) "Recupera lo aprendido sin consultar el episodio anterior. Responde a tu ritmo." else item.getString("instrucciones"),
            panels = panels,
            question = question.getString("enunciado"),
            questionContext = question.getString("contexto_pregunta"),
            options = item.getJSONArray("opciones").objects().map {
                MangaOptionUi(id = it.getString("id"), text = it.getString("texto"))
            },
            phase = if (isDeferred) MangaPhase.QUESTION_ONLY else MangaPhase.LEARN_THEN_QUESTION,
            isPreference = preference
        )
    }

    private fun JSONArray.objects(): List<JSONObject> =
        (0 until length()).map { getJSONObject(it) }
}
