package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.draw.clip
import kotlin.math.roundToInt
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.rows(key: String): List<JSONObject> =
    optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } } ?: emptyList()
private fun JSONObject.words(key: String): List<String> =
    optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
private fun JSONObject.value(key: String): String = if (isNull(key)) "" else optString(key)
private fun JSONObject.fields(): List<Pair<String, String>> =
    keys().asSequence().map { it to get(it).toString() }.toList()

val bankFormatLabels = linkedMapOf(
    "manga_narrativa" to "Manga y narrativa",
    "lectura_inmersiva" to "Lectura inmersiva",
    "debate_conversacion" to "Debate y conversación",
    "simulacion" to "Simulación",
    "exploracion_visual" to "Exploración visual",
    "juegos_educativos" to "Juegos educativos",
    "casos_practicos" to "Casos prácticos",
    "audiovisual" to "Audiovisual"
)

/**
 * Reusable presentation route. The official engine owns scheduling, grading,
 * persistence and duplicate protection. It must authorize delayed retrieval
 * from real previous exposure and trusted time, not from a local UI timer.
 * The callback accepts the stable option ID, not its label or position.
 */
@Composable
fun AdaptiveBankReader(
    activity: JSONObject,
    sessionId: String,
    onSubmit: (activityId: String, version: String, optionId: String) -> Boolean,
    modifier: Modifier = Modifier,
    authorizedDeferred: Boolean = false,
    submitting: Boolean = false,
    retryRevision: Int = 0,
    narrationSpeed: MutableState<Float>? = null
) {
    val id = activity.getString("id")
    val version = activity.getString("version")
    val format = activity.getString("formato")
    val dimension = activity.getString("dimension_evaluada")
    val deferred = dimension == "retencion_diferida"
    val preference = dimension == "preferencias_personales"
    require(bankFormatLabels.containsKey(format))
    require(deferred == (activity.getString("tipo_evaluacion") == "diferida"))
    if (deferred && !authorizedDeferred) {
        Text("Este repaso aún no está habilitado.", modifier.padding(24.dp))
        return
    }
    val speed = narrationSpeed ?: rememberSaveable(sessionId) { mutableStateOf(.95f) }
    if (format == "manga_narrativa") {
        MangaDiagnosticReader(
            content = MangaBankPresentation.fromActivity(activity, authorizedDeferred),
            sessionId = sessionId,
            onSubmit = { onSubmit(id, version, it) },
            modifier = modifier,
            submitting = submitting,
            narrationSpeed = speed,
            retryRevision = retryRevision
        )
        return
    }

    val educational = activity.getJSONObject("contenido_educativo")
    val body = educational.getJSONObject("cuerpo_contenido")
    val prompt = activity.getJSONObject("pregunta")
    val key = "$sessionId:$id:$version"
    var questionVisible by rememberSaveable(key) { mutableStateOf(deferred || preference) }
    var selected by rememberSaveable(key) { mutableStateOf<String?>(null) }
    var accepted by rememberSaveable(key, retryRevision) { mutableStateOf(false) }
    var explorationReady by rememberSaveable(key) { mutableStateOf(format != "juegos_educativos") }

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(bankFormatLabels.getValue(format), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Text(educational.getString("titulo"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("A tu ritmo · sin límite de tiempo", style = MaterialTheme.typography.labelMedium)
        if (questionVisible) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (preference) Text("No hay una respuesta correcta o incorrecta.", color = MaterialTheme.colorScheme.primary)
                if (deferred) Text("Recuerda lo aprendido sin consultar el material anterior.")
                Text(prompt.getString("enunciado"), style = MaterialTheme.typography.titleLarge)
                Text(prompt.getString("contexto_pregunta"), style = MaterialTheme.typography.bodyMedium)
                NarrationControl(
                    text = listOf(prompt.getString("enunciado"), prompt.getString("contexto_pregunta"))
                        .plus(activity.rows("opciones").map { it.getString("texto") }).joinToString(". "),
                    speedState = speed,
                    label = "Escuchar reto"
                )
                activity.rows("opciones").forEach { option ->
                    val optionId = option.getString("id")
                    Surface(
                        onClick = { selected = optionId },
                        enabled = !accepted && !submitting,
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected == optionId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().testTag("bank_option_$optionId")
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selected == optionId, onClick = null)
                            Spacer(Modifier.width(10.dp))
                            Text(option.getString("texto"))
                        }
                    }
                }
            }
            Button(
                onClick = {
                    val option = selected
                    if (option != null && !accepted && !submitting) {
                        accepted = true
                        if (!onSubmit(id, version, option)) accepted = false
                    }
                },
                enabled = selected != null && !accepted && !submitting,
                modifier = Modifier.fillMaxWidth().testTag("bank_submit")
            ) { Text(if (accepted || submitting) "Registrando…" else "Confirmar respuesta") }
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(activity.getString("instrucciones"), style = MaterialTheme.typography.bodyMedium)
                when (format) {
                    "lectura_inmersiva" -> ReadingStudy(body, key, speed)
                    "debate_conversacion" -> DebateStudy(body, key, speed)
                    "simulacion" -> SimulationStudy(body, key, speed)
                    "exploracion_visual" -> VisualStudy(body, key, speed)
                    "juegos_educativos" -> GameStudy(body, key, speed) { explorationReady = it }
                    "casos_practicos" -> CaseStudy(body, key, speed)
                    "audiovisual" -> AudiovisualStudy(body, key, speed)
                }
            }
            Button(
                onClick = { questionVisible = true },
                enabled = explorationReady,
                modifier = Modifier.fillMaxWidth().testTag("bank_open_question")
            ) { Text("Ir al reto") }
        }
    }
}

@Composable
private fun StudyCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun PageControls(index: Int, count: Int, onPage: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { onPage(index - 1) }, enabled = index > 0) { Text("Anterior") }
        Text("${index + 1}/$count", style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = { onPage(index + 1) }, enabled = index < count - 1) { Text("Siguiente") }
    }
}

@Composable
private fun ReadingStudy(body: JSONObject, key: String, speed: MutableState<Float>) {
    val sections = body.rows("secciones_lectura")
    var index by rememberSaveable(key) { mutableIntStateOf(0) }
    val intro = body.value("organizador_previo")
    var glossary by rememberSaveable(key) { mutableStateOf(false) }
    val terms = body.rows("glosario_contextual")
    Text(intro)
    sections.getOrNull(index)?.let { section ->
        val title = section.getString("subtitulo")
        val narrative = section.getString("texto_narrativo")
        val example = section.value("ejemplo_contextualizado")
        val pause = section.value("pausa_reflexiva")
        val spoken = buildList {
            add("Sección ${index + 1} de ${sections.size}")
            if (index == 0) add(intro)
            addAll(listOf(title, narrative, example, pause))
            if (glossary) {
                add("Glosario")
                terms.forEach { add(it.getString("termino") + ". " + it.getString("definicion")) }
            }
        }.filter { it.isNotBlank() }.joinToString(". ")
        NarrationControl(text = spoken, speedState = speed,
            label = if (glossary) "Escuchar sección y glosario" else "Escuchar sección")
        StudyCard(title) {
            Text(narrative, style = MaterialTheme.typography.bodyLarge)
            Text(example)
            Text(pause, color = MaterialTheme.colorScheme.primary)
        }
        PageControls(index, sections.size) { index = it }
    }
    if (terms.isNotEmpty()) {
        TextButton(onClick = { glossary = !glossary }) { Text(if (glossary) "Ocultar glosario" else "Abrir glosario") }
        if (glossary) terms.forEach {
            StudyCard(it.getString("termino")) { Text(it.getString("definicion")) }
        }
    }
}

@Composable
private fun DebateStudy(body: JSONObject, key: String, speed: MutableState<Float>) {
    val context = body.getJSONObject("contexto_debate")
    val names = body.rows("personajes_debate").associate { it.getString("id_personaje") to it.getString("nombre") }
    StudyCard(context.value("escenario")) {
        Text(context.value("situacion_detonante"))
        Text(context.value("pregunta_central_debate"), fontWeight = FontWeight.Bold)
    }
    val exchanges = body.rows("intercambios_debate")
    var visible by rememberSaveable(key) { mutableIntStateOf(1) }
    var evidence by rememberSaveable(key) { mutableStateOf(false) }
    val sources = body.rows("evidencias_y_escenarios")
    val questions = body.rows("preguntas_socraticas").map { it.value("pregunta") }
    val prompts = body.rows("turnos_participacion_estudiante").map { it.value("consigna_participacion") }
    val debate = DebatePresentation(
        listOf(context.value("escenario"), context.value("situacion_detonante"), context.value("pregunta_central_debate")),
        exchanges.map {
            val speaker = it.getString("hablante_id")
            DebateArgument(names[speaker] ?: speaker, it.getString("contenido"))
        },
        visible,
        sources.map { DebateEvidence(it.value("tipo"), it.value("enunciado"), it.value("fuente_o_condicion")) },
        evidence, questions + prompts
    )
    debate.turns.forEach { turn ->
        StudyCard(turn.speaker) { Text(turn.statement) }
    }
    if (visible < exchanges.size) Button(onClick = { visible++ }) { Text("Ver siguiente argumento") }
    if (sources.isNotEmpty()) {
        TextButton(onClick = { evidence = !evidence }) { Text(if (evidence) "Cerrar evidencias" else "Contrastar evidencias") }
    }
    debate.sources.forEach {
        StudyCard(it.kind) { Text(it.statement); Text(it.source, style = MaterialTheme.typography.bodySmall) }
    }
    NarrationControl(text = debate.speech, label = "Escuchar debate", speedState = speed)
    questions.forEach { Text(it, color = MaterialTheme.colorScheme.primary) }
    prompts.forEachIndexed { index, prompt ->
        var reflection by remember(key, index) { mutableStateOf("") }
        OutlinedTextField(
            value = reflection, onValueChange = { reflection = it.take(600) },
            label = { Text(prompt) },
            supportingText = { Text("Reflexión local, sin calificación ni envío.") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SimulationStudy(body: JSONObject, key: String, speed: MutableState<Float>) {
    Text(body.value("supuestos_modelo"))
    Text(body.value("actividad_exploracion"))
    val states = body.rows("estados")
    val initial = body.value("estado_inicial")
    var stateId by rememberSaveable(key) { mutableStateOf(initial) }
    val current = states.firstOrNull { it.getString("id") == stateId } ?: states.firstOrNull()
    if (current != null) {
        val controls = body.rows("controles")
        controls.forEach { control ->
            val id = control.getString("id")
            Text(control.getString("etiqueta") + " (" + control.value("unidad") + ")", fontWeight = FontWeight.Bold)
            val values = control.getJSONArray("valores")
            for (index in 0 until values.length()) {
                val value = values.get(index)
                val match = states.firstOrNull { candidate ->
                    val entries = candidate.getJSONObject("entradas")
                    current.getJSONObject("entradas").fields().all { (field, oldValue) ->
                        entries.opt(field)?.toString() == if (field == id) value.toString() else oldValue
                    }
                }
                FilterChip(
                    selected = current.getJSONObject("entradas").opt(id)?.toString() == value.toString(),
                    onClick = { if (match != null) stateId = match.getString("id") },
                    enabled = match != null,
                    label = { Text(value.toString()) }
                )
            }
        }
        val outputs = current.getJSONObject("salidas").fields()
        NarrationControl(
            text = simulationSpeech(body.value("supuestos_modelo"), body.value("actividad_exploracion"),
                controls, current.getJSONObject("entradas"), outputs),
            label = "Escuchar simulación", speedState = speed
        )
        StudyCard("Resultado del modelo") {
            outputs.forEach { (name, value) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name.replace('_', ' '), modifier = Modifier.weight(1f))
                    Text(value, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VisualStudy(body: JSONObject, key: String, speed: MutableState<Float>) {
    body.words("instrucciones_exploracion").forEach { Text(it) }
    val elements = body.rows("elementos_visuales")
    val byId = elements.associateBy { it.getString("id_elemento") }
    val layers = body.rows("interacciones_disponibles").filter { it.value("tipo_interaccion") == "alternar_capa" }
    var enabledLayers by rememberSaveable(key) {
        mutableStateOf(ArrayList(layers.filter { it.optJSONObject("parametros_control")?.optBoolean("valor_inicial") == true }.map { it.getString("id_interaccion") }))
    }
    val activeTargets = layers.filter { it.getString("id_interaccion") in enabledLayers }.flatMap { it.words("elementos_objetivo") }.toSet()
    val layerTargets = layers.flatMap { it.words("elementos_objetivo") }.toSet()
    val visible = elements.filter { it.getString("id_elemento") !in layerTargets || it.getString("id_elemento") in activeTargets }
    var selected by rememberSaveable(key) { mutableStateOf<String?>(null) }
    layers.forEach { layer ->
        val id = layer.getString("id_interaccion")
        FilterChip(selected = id in enabledLayers, onClick = {
            enabledLayers = ArrayList(if (id in enabledLayers) enabledLayers - id else enabledLayers + id)
        }, label = { Text(layer.value("etiqueta_accion")) })
    }
    val parameter = body.rows("interacciones_disponibles").firstOrNull { it.value("tipo_interaccion") == "deslizar_parametro" }
    val parameterControl = parameter?.optJSONObject("parametros_control")
    var parameterValue by rememberSaveable(key) { mutableIntStateOf(parameterControl?.optInt("valor_inicial",1) ?: 1) }
    if (parameterControl != null) {
        Text(parameter!!.value("etiqueta_accion") + " · " + parameterValue)
        Slider(
            value = parameterValue.toFloat(),
            onValueChange = { parameterValue = it.roundToInt() },
            valueRange = parameterControl.getInt("min").toFloat()..parameterControl.getInt("max").toFloat(),
            steps = (parameterControl.getInt("max") - parameterControl.getInt("min") - 1).coerceAtLeast(0)
        )
    }
    val chosen = visible.firstOrNull { it.getString("id_elemento") == selected }
    val details = buildList {
        chosen?.let { node ->
            add(node.value("descripcion_accesible"))
            node.optJSONObject("datos_dominio")?.fields()?.forEach { (name, value) ->
                add(name.replace('_',' ') + ": " + value)
            }
        }
    }
    val diagram = VisualStudyPresentation(
        visible.associate { it.getString("id_elemento") to it.getString("etiqueta") },
        body.rows("conexiones_y_relaciones").map {
            DiagramLink(it.getString("origen_id"), it.getString("destino_id"), it.value("descripcion_accesible"))
        },
        selected, body.words("instrucciones_exploracion"), parameterControl?.let { parameterValue }, details
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline
    var zoom by rememberSaveable(key) { mutableFloatStateOf(1f) }
    var panX by rememberSaveable(key) { mutableFloatStateOf(0f) }
    var panY by rememberSaveable(key) { mutableFloatStateOf(0f) }
    Text("Amplía con dos dedos o restablece la vista.", style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = { zoom = 1f; panX = 0f; panY = 0f }) { Text("Restablecer vista") }
    Canvas(Modifier.fillMaxWidth().height(220.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .pointerInput(key) {
            detectTransformGestures { _, pan, change, _ ->
                zoom = (zoom * change).coerceIn(1f, 3f)
                panX = (panX + pan.x).coerceIn(-size.width.toFloat(), size.width.toFloat())
                panY = (panY + pan.y).coerceIn(-size.height.toFloat(), size.height.toFloat())
            }
        }) {
        fun center(node: JSONObject): Offset {
            val p = node.getJSONObject("coordenadas_normalizadas")
            return Offset(
                ((p.optDouble("x", 0.0) + p.optDouble("ancho", 0.0)/2).coerceIn(0.03,0.97)*size.width).toFloat(),
                ((p.optDouble("y", 0.0) + p.optDouble("alto", 0.0)/2).coerceIn(0.03,0.97)*size.height).toFloat()
            )
        }
        withTransform({
            translate(panX, panY)
            scale(zoom, zoom, Offset(size.width / 2f, size.height / 2f))
        }) {
        diagram.connections.forEach { edge ->
            drawLine(outline, center(byId.getValue(edge.from)), center(byId.getValue(edge.to)), strokeWidth = 3.dp.toPx())
        }
        visible.forEach { node ->
            val c = center(node)
            val p = node.getJSONObject("coordenadas_normalizadas")
            val w = (p.optDouble("ancho", 0.1) * size.width).toFloat().coerceAtLeast(12.dp.toPx())
            val h = (p.optDouble("alto", 0.1) * size.height).toFloat().coerceAtLeast(12.dp.toPx())
            val top = Offset(c.x - w/2, c.y - h/2)
            val color = if (node.getString("id_elemento") == selected) primary else secondary
            val domain = node.optJSONObject("datos_dominio") ?: JSONObject()
            when (node.value("tipo_elemento")) {
                "vector" -> {
                    val angle = Math.toRadians(domain.optDouble("angulo_deg", 0.0))
                    val direction = Offset(kotlin.math.cos(angle).toFloat(), -kotlin.math.sin(angle).toFloat())
                    val start = c - direction * (w/2)
                    val end = c + direction * (w/2)
                    drawLine(color, start, end, strokeWidth = 4.dp.toPx())
                    val normal = Offset(-direction.y, direction.x)
                    drawLine(color, end, end - direction * 12.dp.toPx() + normal * 6.dp.toPx(), strokeWidth = 3.dp.toPx())
                    drawLine(color, end, end - direction * 12.dp.toPx() - normal * 6.dp.toPx(), strokeWidth = 3.dp.toPx())
                }
                "celda_3d" -> {
                    val n = parameterValue.coerceIn(1, 6)
                    val dim = domain.optInt("dimension", 2)
                    val cell = minOf(w, h) / n
                    for (row in 0 until n) for (col in 0 until n) {
                        drawRect(color, top + Offset(col * cell, row * cell), Size(cell, cell), style = Stroke(2.dp.toPx()))
                    }
                    if (dim == 3) {
                        val depth = cell * 0.35f
                        for (layer in 1..n) {
                            val shift = Offset(layer * depth, -layer * depth)
                            drawRect(color, top + shift, Size(cell * n, cell * n), style = Stroke(1.dp.toPx()))
                        }
                        drawLine(color, top, top + Offset(n * depth, -n * depth))
                        drawLine(color, top + Offset(n * cell, 0f), top + Offset(n * cell + n * depth, -n * depth))
                    }
                }
                "eje_temporal" -> drawLine(outline, Offset(top.x,c.y), Offset(top.x+w,c.y), strokeWidth = 3.dp.toPx())
                "curva_funcion" -> {
                    // Use the actual tabulated samples on common graph axes; no invented extrapolation.
                    val points = domain.optJSONArray("puntos_muestra")
                    val axis = elements.firstOrNull { it.value("tipo_elemento") == "eje_temporal" }?.optJSONObject("datos_dominio")
                    val xMin = axis?.optDouble("x_min",1.0) ?: 1.0
                    val xMax = axis?.optDouble("x_max",4.0) ?: 4.0
                    val yMin = axis?.optDouble("y_min",0.0) ?: 0.0
                    val yMax = axis?.optDouble("y_max",64.0) ?: 64.0
                    if (points != null && points.length() > 0) {
                        val path = Path()
                        for (i in 0 until points.length()) {
                            val pt = points.getJSONArray(i)
                            val x = (size.width * (0.1 + 0.8 * (pt.getDouble(0)-xMin)/(xMax-xMin))).toFloat()
                            val y = (size.height * (0.9 - 0.8 * (pt.getDouble(1)-yMin)/(yMax-yMin))).toFloat()
                            if (i == 0) path.moveTo(x,y) else path.lineTo(x,y)
                            drawCircle(color, 4.dp.toPx(), Offset(x,y))
                        }
                        drawPath(path, color, style = Stroke(3.dp.toPx()))
                    }
                }
                "nodo", "panel_comparativo", "etiqueta_dato" -> {
                    drawRect(color.copy(alpha = 0.18f), top, Size(w,h))
                    drawRect(color, top, Size(w,h), style = Stroke(2.dp.toPx()))
                }
                else -> drawCircle(color, radius = 8.dp.toPx(), center = c)
            }
        }
        }
    }
    diagram.measurement?.let { Text(it) }
    Text("Selecciona un elemento del diagrama", style = MaterialTheme.typography.labelLarge)
    visible.forEach { element ->
        val id = element.getString("id_elemento")
        FilterChip(selected = selected == id, onClick = { selected = id }, label = { Text(element.getString("etiqueta")) })
    }
    chosen?.let { node ->
        StudyCard(node.getString("etiqueta")) { details.forEach { Text(it) } }
    }
    diagram.related.forEach { Text(it.description, style = MaterialTheme.typography.bodySmall) }
    NarrationControl(text = diagram.speech, speedState = speed,
        label = if (chosen == null) "Escuchar diagrama" else "Escuchar elemento")

}

@Composable
private fun GameStudy(body: JSONObject, key: String, speed: MutableState<Float>, onReady: (Boolean) -> Unit) {
    val rounds = body.rows("rondas_practica")
    var index by rememberSaveable(key) { mutableIntStateOf(0) }
    var picked by rememberSaveable(key, index) { mutableStateOf(arrayListOf<String>()) }
    var feedback by rememberSaveable(key, index) { mutableStateOf("") }
    LaunchedEffect(index, rounds.size) { onReady(index >= rounds.size) }
    Text(body.value("contexto_juego"))
    Text("Práctica sin nota. Puedes repetir sin penalización.", style = MaterialTheme.typography.labelMedium)
    val round = rounds.getOrNull(index)
    if (round == null) {
        Text("¡Práctica terminada!")
        NarrationControl(text = "¡Práctica terminada! Ya puedes ir al reto.",
            label = "Escuchar resultado", speedState = speed)
        return
    }
    val order = round.value("modo") == "order"
    val cards = round.rows("cartas")
    val instruction = round.getString("consigna")
    NarrationControl(
        text = gameRoundSpeech(body.value("contexto_juego"), index + 1, rounds.size, instruction,
            order, cards.associate { it.getString("id") to it.getString("texto") }, picked, feedback),
        label = "Escuchar ronda", speedState = speed
    )
    StudyCard("Ronda ${index + 1}/${rounds.size}") {
        Text(instruction)
        cards.forEach { card ->
            val id = card.getString("id")
            FilterChip(
                selected = id in picked,
                onClick = {
                    picked = ArrayList(if (order) {
                        if (id in picked) picked - id else picked + id
                    } else listOf(id))
                    feedback = ""
                },
                label = { Text((if (order && id in picked) "${picked.indexOf(id)+1}. " else "") + card.getString("texto")) }
            )
        }
        if (order) TextButton(onClick = { picked = arrayListOf(); feedback = "" }) { Text("Reordenar") }
        Button(onClick = {
            if (picked.toList() == round.words("solucion_ids")) {
                feedback = ""
                index++
            } else {
                feedback = round.value("retroalimentacion")
            }
        }, enabled = picked.isNotEmpty()) { Text("Comprobar práctica") }
        if (feedback.isNotBlank()) Text(feedback, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun CaseStudy(body: JSONObject, key: String, speed: MutableState<Float>) {
    StudyCard("Tu papel: " + body.value("rol_estudiante")) { Text(body.value("situacion")) }
    val evidence = body.rows("evidencias")
    var revealed by rememberSaveable(key) { mutableStateOf(arrayListOf<String>()) }
    evidence.forEach { item ->
        val id = item.getString("id")
        OutlinedButton(onClick = { revealed = ArrayList(if (id in revealed) revealed - id else revealed + id) }) {
            Text(if (id in revealed) "Cerrar evidencia $id" else "Examinar evidencia $id")
        }
        if (id in revealed) StudyCard("Evidencia $id") { Text(item.getString("texto")); Text(item.value("origen"), style = MaterialTheme.typography.labelSmall) }
    }
    val task = body.value("tarea_previa")
    Text(task, style = MaterialTheme.typography.titleMedium)
    val spoken = buildList {
        add("Tu papel es " + body.value("rol_estudiante"))
        add(body.value("situacion"))
        evidence.filter { it.getString("id") in revealed }.forEach { item ->
            add("Evidencia " + item.getString("id"))
            add(item.getString("texto"))
            add(item.value("origen"))
        }
        add(task)
    }.filter { it.isNotBlank() }.joinToString(". ")
    NarrationControl(text = spoken, label = "Escuchar caso", speedState = speed)
}

@Composable
private fun AudiovisualStudy(body: JSONObject, key: String, speed: MutableState<Float>) {
    val scenes = body.rows("escenas")
    var index by rememberSaveable(key) { mutableIntStateOf(0) }
    Text("Guion con transcripción · video e ilustraciones pendientes de producción", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    scenes.getOrNull(index)?.let { scene ->
        StudyCard("Escena ${index + 1} · ${scene.getInt("inicio_segundos")}–${scene.getInt("fin_segundos")} s") {
            Text(scene.getString("descripcion_visual"), style = MaterialTheme.typography.bodyMedium)
            Text(scene.getString("narracion"), style = MaterialTheme.typography.bodyLarge)
        }
        NarrationControl(text = scene.getString("narracion"), label = "Escuchar escena", speedState = speed)
        PageControls(index, scenes.size) { index = it }
    }
}
