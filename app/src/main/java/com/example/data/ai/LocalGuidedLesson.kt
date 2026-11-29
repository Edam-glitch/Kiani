package com.example.data.ai

import com.example.ui.components.OfflineLearningLibrary

/** Original guided practice for the packaged curriculum. No AI, grades or reward writes. */
internal object LocalGuidedLesson {
    data class Plan(val objective: String, val explanation: String, val example: String, val activity: String, val review: String)
    private data class Practice(val activity: String, val review: String)
    private val practices = mapOf(
        "fractions" to Practice("Dibuja dos rectángulos iguales. Divide uno en tres partes y otro en nueve. Representa dos tercios en ambos y explica cómo conservaste la cantidad.", "Explica por qué multiplicar ambos términos por un mismo número no nulo conserva el valor."),
        "main-idea" to Practice("Imagina que un grupo prepara una huerta, recoge semillas y distribuye tareas. Resume el mensaje en una frase y distingue dos detalles.", "Comprueba si tu frase recoge el mensaje central y no solo una acción."),
        "ecosystem" to Practice("Dibuja una cadena de hierba, conejo y zorro. Marca el sentido de transferencia de energía y explica qué pasa en cada nivel.", "Explica por qué la energía disponible no aumenta indefinidamente entre niveles."),
        "budget" to Practice("Inventa un presupuesto semanal con 80000 de ingreso, tres gastos y una meta de ahorro. Ajusta el plan para no superar el ingreso.", "Distingue ingresos, gastos necesarios y ahorro; revisa que la suma sea viable."),
        "percent" to Practice("Compara una oferta de 15 % sobre 80000 con otra de 25 % sobre 90000. Calcula los dos precios finales y justifica tu elección.", "Explica por qué un porcentaje mayor no garantiza un precio final menor."),
        "business" to Practice("Imagina una venta de jugos. Describe una necesidad, una prueba pequeña y un ejemplo ficticio de ingresos y costos.", "Distingue ingresos de ganancias y explica qué aprenderías con la prueba."),
        "water" to Practice("Diseña tres acciones seguras para reducir el desperdicio de agua en una escuela ficticia. Explica cuál podría aplicarse primero.", "Relaciona cada acción con evitar pérdidas o contaminación."),
        "recipe" to Practice("Una receta ficticia para tres porciones usa 150 g de harina y 90 mL de agua. Ajusta las cantidades para cinco porciones.", "Describe el factor de escala y explica por qué el tiempo de cocción requiere otra comprobación."),
        "sources" to Practice("Imagina una noticia sin fecha que anuncia un premio. Enumera qué información comprobarías antes de compartirla. No utilices datos reales.", "Distingue una afirmación llamativa de una afirmación respaldada por evidencia."),
        "linear-equations" to Practice("Resuelve 4x + 6 = 26. Escribe cada operación que haces a ambos lados y verifica por sustitución.", "Explica por qué debes conservar la igualdad en cada paso."),
        "word-stress" to Practice("Clasifica café, lápiz y teléfono por la posición de la sílaba tónica. Justifica cada tilde con la regla general.", "Explica cómo identificas la sílaba tónica antes de aplicar una regla de tilde."),
        "matter-changes" to Practice("Compara cortar una hoja de papel con la oxidación de un clavo. Describe qué cambia en cada caso sin realizar experimentos.", "Explica qué evidencia permitiría distinguir un cambio físico de una reacción química."),
        "english-introductions" to Practice("Escribe un diálogo breve entre dos personajes ficticios que se conocen. Usa Hello, My name is y Nice to meet you.", "Traduce el diálogo y distingue el saludo de la presentación."),
        "arguments-evidence" to Practice("Imagina una propuesta para sembrar árboles en una escuela. Formula una afirmación, una razón y un dato ficticio que necesitarías comprobar.", "Explica por qué una razón por sí sola no demuestra que una afirmación sea verdadera.")
    )

    fun open(id: String): Plan? {
        val lesson = OfflineLearningLibrary.open(id) ?: return null
        val practice = practices[id] ?: return null
        return Plan(lesson.card.summary, lesson.intro, lesson.example, practice.activity, practice.review)
    }
}
