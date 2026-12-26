package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test

class VisualStudyPresentationTest {
    private fun diagram(labels: Map<String, String>, selected: String?) = VisualStudyPresentation(
        labels, listOf(DiagramLink("a", "b", "El agua se evapora")), selected,
        listOf("Elige una capa"), 3, listOf("Detalle seleccionado")
    )

    @Test fun hiddenEndpointRemovesConnectionAndStaleDetails() {
        val hidden = diagram(mapOf("a" to "Agua"), "b")
        assertTrue(hidden.connections.isEmpty())
        assertFalse(hidden.speech.contains("evapora"))
        assertFalse(hidden.speech.contains("Detalle"))
        assertTrue(hidden.speech.contains("Agua"))
        assertTrue(diagram(emptyMap(), null).speech.contains("Activa una capa"))
    }

    @Test fun selectedElementIncludesConnectionsAndCurrentScale() {
        val view = diagram(mapOf("a" to "Agua", "b" to "Vapor"), "b")
        assertEquals(1, view.related.size)
        assertTrue(view.speech.startsWith("Vapor. Detalle seleccionado. El agua se evapora"))
        assertTrue(view.speech.contains("9 unidades cuadradas"))
        assertTrue(view.speech.contains("27 unidades cúbicas"))
    }
}
