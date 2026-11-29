package com.example.domain.manga

import org.json.JSONArray
import org.json.JSONObject

internal data class PanelRect(val x: Float, val y: Float, val width: Float, val height: Float) {
    init {
        require(listOf(x, y, width, height).all { it.isFinite() })
        require(x >= 0f && y >= 0f && width >= .02f && height >= .02f &&
            x + width <= 1.00001f && y + height <= 1.00001f) { "Encuadre fuera de la página" }
    }
    companion object { val Full = PanelRect(0f, 0f, 1f, 1f) }
}

internal enum class StudioEffect { STILL, DRIFT, RAIN, GLOW }
internal enum class StudioMode(val label: String) { GUIDED("Cine"), VERTICAL("Vertical"), PAGE("Páginas") }
internal enum class StudioLineKind { SPEECH, THOUGHT, CAPTION }

internal data class StudioCharacter(val id: String, val name: String, val description: String)
internal data class StudioPlace(val id: String, val name: String, val description: String)
internal data class StudioLine(val speaker: String?, val kind: StudioLineKind, val text: String)
internal data class StudioChoice(val id: String, val label: String, val target: String)
internal data class StudioAnswer(val id: String, val text: String)
internal data class StudioQuestion(
    val id: String, val prompt: String, val options: List<StudioAnswer>,
    val correct: String, val feedback: String, val hint: String,
)
internal data class StudioPanel(
    val id: String, val page: Int, val place: String, val description: String,
    val rect: PanelRect?, val focus: PanelRect?, val effect: StudioEffect,
    val lines: List<StudioLine>, val question: StudioQuestion?,
    val choices: List<StudioChoice>, val next: String?,
)
internal data class StudioChapter(
    val id: String, val title: String, val subject: String, val topic: String, val synopsis: String,
    val level: String, val objectives: List<String>, val strategies: List<String>,
    val characters: List<StudioCharacter>, val places: List<StudioPlace>, val pages: Int,
    val start: String, val panels: List<StudioPanel>, val assessment: List<StudioQuestion>,
) {
    val byId = panels.associateBy { it.id }
    val questions = (panels.mapNotNull { it.question } + assessment).associateBy { it.id }
}

/** The bundled stories and future authoring tools share this bounded V1 contract. */
internal object StudioChapterJson {
    private val identifier = Regex("[a-z][a-z0-9-]{0,47}")

    fun parse(text: String): StudioChapter {
        require(text.length in 1..100_000) { "Tamaño de capítulo inválido" }
        val root = JSONObject(text)
        require(root.get("version") == 1) { "Versión de capítulo no admitida" }
        val pages = root.get("pages") as? Int ?: error("Páginas inválidas")
        require(pages in 1..20)
        val characters = root.objects("characters", 1..12).map {
            StudioCharacter(it.id("id"), it.text("name", 64), it.text("description", 320))
        }.unique { it.id }
        val places = root.objects("scenarios", 1..12).map {
            StudioPlace(it.id("id"), it.text("name", 64), it.text("description", 320))
        }.unique { it.id }
        val panels = root.objects("panels", 1..48).map { panel ->
            val page = panel.get("page") as? Int ?: error("Número de página inválido")
            require(page in 1..pages)
            val place = panel.id("scenario")
            require(places.any { it.id == place }) { "Escenario desconocido" }
            val lines = panel.objects("dialogue", 1..5).map {
                val kind = StudioLineKind.valueOf(it.getString("kind"))
                val speaker = it.optionalId("speaker")
                require(if (kind == StudioLineKind.CAPTION) speaker == null else characters.any { c -> c.id == speaker })
                StudioLine(speaker, kind, it.text("text", 360))
            }
            val choices = panel.objects("choices", 0..4).map {
                StudioChoice(it.id("id"), it.text("label", 105), it.id("target"))
            }.unique { it.id }.unique { it.label }.unique { it.target }
            val next = panel.optionalId("next")
            require(choices.size != 1 && (choices.isEmpty() || next == null)) { "Transición ambigua" }
            StudioPanel(panel.id("id"), page, place, panel.text("description", 360),
                panel.rect("rect"), panel.rect("camera"), StudioEffect.valueOf(panel.getString("effect")),
                lines, if (panel.isNull("activity")) null else question(panel.getJSONObject("activity")), choices, next)
        }.unique { it.id }
        val assessment = root.objects("assessment", 2..8).map(::question)
        (panels.mapNotNull { it.question } + assessment).unique { it.id }
        val start = root.id("start")
        validateGraph(start, panels)
        return StudioChapter(root.id("id"), root.text("title", 90), root.text("subject", 65),
            root.text("topic", 100), root.text("synopsis", 300), root.text("level", 48),
            root.strings("objectives", 1..5, 200), root.strings("strategies", 1..8, 70),
            characters, places, pages, start, panels, assessment)
    }

    private fun validateGraph(start: String, panels: List<StudioPanel>) {
        val remaining = panels.associateBy { it.id }
        val active = mutableSetOf<String>()
        val completed = mutableSetOf<String>()
        fun visit(id: String) {
            if (id in completed) return
            require(active.add(id)) { "El capítulo contiene un ciclo" }
            val panel = requireNotNull(remaining[id]) { "Destino inexistente: $id" }
            (panel.choices.map { it.target } + listOfNotNull(panel.next)).forEach(::visit)
            active.remove(id)
            completed.add(id)
        }
        visit(start)
        require(completed.size == panels.size) { "Hay viñetas inalcanzables" }
    }

    private fun question(value: JSONObject): StudioQuestion {
        val options = value.objects("options", 2..5).map {
            StudioAnswer(it.id("id"), it.text("text", 160))
        }.unique { it.id }.unique { it.text }
        val correct = value.id("correct")
        require(options.any { it.id == correct }) { "Respuesta correcta desconocida" }
        return StudioQuestion(value.id("id"), value.text("prompt", 220), options, correct,
            value.text("feedback", 320), value.text("hint", 260))
    }

    private fun JSONObject.rect(key: String): PanelRect? {
        if (isNull(key)) return null
        val a = getJSONArray(key)
        require(a.length() == 4)
        val values = (0..3).map { (a.get(it) as Number).toFloat() }
        return PanelRect(values[0], values[1], values[2], values[3])
    }

    private fun JSONObject.text(key: String, max: Int): String =
        validText(get(key) as? String ?: error("Campo de texto inválido: $key"), max)

    private fun validText(value: String, max: Int) = value.trim().also {
        require(it.length in 1..max && it.none(Char::isISOControl)) { "Texto inválido" }
    }

    private fun JSONObject.id(key: String): String = text(key, 48).also { require(identifier.matches(it)) }
    private fun JSONObject.optionalId(key: String): String? = if (isNull(key)) null else id(key)
    private fun JSONObject.objects(key: String, size: IntRange) =
        getJSONArray(key).elements(size) { getJSONObject(it) }
    private fun JSONObject.strings(key: String, size: IntRange, max: Int) =
        getJSONArray(key).elements(size) { validText(get(it) as String, max) }.unique { it }
    private fun <T> JSONArray.elements(size: IntRange, read: JSONArray.(Int) -> T): List<T> {
        require(length() in size)
        return (0 until length()).map { read(it) }
    }
    private fun <T, K> List<T>.unique(key: (T) -> K) = also {
        require(distinctBy(key).size == size) { "Identificador o valor duplicado" }
    }
}
