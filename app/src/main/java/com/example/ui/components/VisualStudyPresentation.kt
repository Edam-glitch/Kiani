package com.example.ui.components

internal data class DiagramLink(val from: String, val to: String, val description: String)

internal class VisualStudyPresentation(
    labels: Map<String, String>,
    links: List<DiagramLink>,
    selected: String?,
    instructions: List<String>,
    factor: Int?,
    details: List<String>
) {
    val connections = links.filter { it.from in labels && it.to in labels }
    val related = connections.filter { it.from == selected || it.to == selected }
    val measurement = factor?.let {
        val area = it.toLong() * it
        "Factor k = $it · cara: $area unidades cuadradas · bloque: ${area * it} unidades cúbicas"
    }
    val speech = buildList {
        if (selected == null || selected !in labels) {
            addAll(instructions)
            if (labels.isEmpty()) add("No hay elementos visibles. Activa una capa")
            else add("Elementos visibles: " + labels.values.joinToString(", "))
        } else {
            add(labels.getValue(selected))
            addAll(details)
            addAll(related.map { it.description })
        }
        measurement?.let { add(it) }
    }.filter { it.isNotBlank() }.joinToString(". ")
}
