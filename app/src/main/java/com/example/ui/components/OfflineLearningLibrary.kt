package com.example.ui.components

/** Original, short, ungraded content. No network, profile, personal data or reward writes. */
internal object OfflineLearningLibrary {
    private const val GARDEN = "En un jardín, una planta recibe luz solar. Una oruga come sus hojas y un ave se alimenta de la oruga."
    private const val NEIGHBORHOOD = "En un barrio, los vecinos organizaron una jornada de limpieza. Recogieron residuos, clasificaron materiales y cuidaron las zonas verdes."
    const val VERSION = 1
    data class Card(val id: String, val area: String, val title: String, val summary: String)
    data class Question(val prompt: String, val choices: List<String>, val correctIndex: Int, val explanation: String,
        val passage: String? = null
    ) {
        init {
            require(choices.size in 2..4 && choices.distinct().size == choices.size)
            require(correctIndex in choices.indices && prompt.isNotBlank() && explanation.isNotBlank())
        }
    }
    data class Lesson(val card: Card, val intro: String, val example: String, val questions: List<Question>) {
        init { require(questions.size in 2..5 && intro.isNotBlank() && example.isNotBlank()) }
    }
    val cards = listOf(
        OpenMaicVerifiedFractions.card,
        Card("main-idea", "Lenguaje", "La idea principal", "Identifica qué quiere comunicar un texto, más allá de sus detalles."),
        Card("ecosystem", "Ciencias naturales", "Energía en un ecosistema", "Comprende cómo pasa la energía de los productores a los consumidores.")
    )

    fun open(id: String): Lesson? {
        val card = cards.firstOrNull { it.id == id } ?: return null
        return when (id) {
            "fractions" -> OpenMaicVerifiedFractions.lesson()
            "main-idea" -> Lesson(card,
                "La idea principal expresa lo más importante que comunica un texto. Los detalles pueden explicar, justificar o ilustrar esa idea. Una forma de identificarla es preguntarte qué mensaje resume mejor todo el texto.",
                "$NEIGHBORHOOD El mensaje principal es la colaboración para mejorar el entorno.",
                listOf(
                    Question("¿Cuál resume mejor el ejemplo del barrio?", listOf("La comunidad colaboró para cuidar el entorno","Había varios residuos","Se clasificaron materiales"),0,
                        "La colaboración para cuidar el entorno incluye los distintos detalles del ejemplo.", passage = NEIGHBORHOOD),
                    Question("¿Qué función cumple la frase «clasificaron materiales»?", listOf("Contradice el mensaje","Explica una acción concreta que apoya la idea principal","Es necesariamente el título"),1,
                        "Es un detalle que muestra cómo los vecinos participaron.", passage = NEIGHBORHOOD),
                    Question("Si un resumen elimina un detalle, ¿siempre pierde la idea principal?", listOf("Sí, siempre","Solo si tiene más de una oración","No, si conserva el mensaje central"),2,
                        "Un buen resumen conserva lo esencial aunque omita ejemplos secundarios.")
                ))
            "ecosystem" -> Lesson(card,
                "Las plantas usan energía de la luz para producir azúcares a partir de agua y dióxido de carbono. Parte de esa energía queda almacenada en los azúcares. Los consumidores obtienen energía al alimentarse de otros organismos. En cada transferencia, parte de la energía se disipa como calor.",
                "$GARDEN La energía fluye desde la planta hacia los consumidores.",
                listOf(
                    Question("En la cadena planta → oruga → ave, ¿quién es productor?", listOf("Ave","Oruga","Planta"),2,
                        "La planta produce materia orgánica mediante fotosíntesis.", passage = GARDEN),
                    Question("¿Cómo obtiene energía la oruga en el ejemplo?", listOf("Al comer hojas","Al fabricar luz solar","Al producir minerales"),0,
                        "La oruga obtiene energía de la materia orgánica de las hojas.", passage = GARDEN),
                    Question("¿Qué ocurre con parte de la energía al pasar entre niveles?", listOf("Se multiplica indefinidamente","Se disipa como calor","Desaparece toda de inmediato"),1,
                        "Los organismos usan energía en sus procesos vitales y parte se disipa como calor.")
                ))
            else -> null
        }
    }
}
