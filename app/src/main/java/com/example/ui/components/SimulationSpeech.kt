package com.example.ui.components

import org.json.JSONObject

internal fun simulationSpeech(
    assumptions: String,
    task: String,
    controls: List<JSONObject>,
    inputs: JSONObject,
    outputs: List<Pair<String, String>>
): String = buildList {
    add(assumptions)
    add(task)
    controls.forEach { control ->
        val id = control.getString("id")
        if (!inputs.isNull(id)) {
            val unit = if (control.isNull("unidad")) "" else control.optString("unidad")
            add("${control.getString("etiqueta")}: ${inputs.get(id)} $unit".trimEnd())
        }
    }
    add("Resultado del modelo")
    outputs.forEach { (name, value) -> add("${name.replace('_', ' ')}: $value") }
}.filter { it.isNotBlank() }.joinToString(" ") { if (it.last() in ".!?") it else "$it." }
