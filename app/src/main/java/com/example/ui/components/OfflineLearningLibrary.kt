package com.example.ui.components

/** Original, short, ungraded content. No network, profile, personal data or reward writes. */
internal object OfflineLearningLibrary {
    const val VERSION = 1
    data class Card(val id: String, val area: String, val title: String, val summary: String)
    data class Question(val prompt: String, val choices: List<String>, val correctIndex: Int, val explanation: String) {
        init {
            require(choices.size in 2..4 && choices.distinct().size == choices.size)
            require(correctIndex in choices.indices && prompt.isNotBlank() && explanation.isNotBlank())
        }
    }
    data class Lesson(val card: Card, val intro: String, val example: String, val questions: List<Question>) {
        init { require(questions.size in 2..5 && intro.isNotBlank() && example.isNotBlank()) }
    }
    val cards = listOf(
        Card("fractions", "Matemáticas", "Fracciones equivalentes", "Descubre cómo distintas fracciones representan la misma cantidad."),
        Card("main-idea", "Lenguaje", "La idea principal", "Identifica qué quiere comunicar un texto, más allá de sus detalles."),
        Card("ecosystem", "Ciencias naturales", "Energía en un ecosistema", "Comprende cómo pasa la energía de los productores a los consumidores.")
    )

    fun open(id: String): Lesson? {
        val card = cards.firstOrNull { it.id == id } ?: return null
        return when (id) {
            "fractions" -> Lesson(card,
                "Una fracción representa partes iguales de un todo. Si multiplicas el numerador y el denominador por el mismo número distinto de cero, obtienes una fracción equivalente. Cambia la manera de escribirla, no su valor.",
                "Una arepa dividida en dos partes iguales: comer una mitad equivale a comer dos de cuatro partes iguales de esa misma arepa.",
                listOf(
                    Question("¿Cuál representa la misma cantidad que 1/2?", listOf("1/4","2/4","3/4","2/3"),1,
                        "2/4 equivale a 1/2 porque ambos números se obtienen multiplicando por 2."),
                    Question("Si multiplicas el numerador y el denominador de 2/3 por 3, ¿qué obtienes?", listOf("2/9","5/6","6/3","6/9"),3,
                        "2 × 3 = 6 y 3 × 3 = 9. La cantidad representada se conserva."),
                    Question("¿Por qué 3/6 y 1/2 son equivalentes?", listOf("Tienen los mismos números","Sus denominadores son iguales","Ambas representan la mitad del todo"),2,
                        "Tres de seis partes iguales forman exactamente la mitad.")
                ))
            "main-idea" -> Lesson(card,
                "La idea principal expresa lo más importante que comunica un texto. Los detalles pueden explicar, justificar o ilustrar esa idea. Una forma de identificarla es preguntarte qué mensaje resume mejor todo el texto.",
                "En un barrio, los vecinos organizaron una jornada de limpieza. Recogieron residuos, clasificaron materiales y cuidaron las zonas verdes. El mensaje principal es la colaboración para mejorar el entorno.",
                listOf(
                    Question("¿Cuál resume mejor el ejemplo del barrio?", listOf("La comunidad colaboró para cuidar el entorno","Había varios residuos","Se clasificaron materiales"),0,
                        "La colaboración para cuidar el entorno incluye los distintos detalles del ejemplo."),
                    Question("¿Qué función cumple la frase «clasificaron materiales»?", listOf("Contradice el mensaje","Explica una acción concreta que apoya la idea principal","Es necesariamente el título"),1,
                        "Es un detalle que muestra cómo los vecinos participaron."),
                    Question("Si un resumen elimina un detalle, ¿siempre pierde la idea principal?", listOf("Sí, siempre","Solo si tiene más de una oración","No, si conserva el mensaje central"),2,
                        "Un buen resumen conserva lo esencial aunque omita ejemplos secundarios.")
                ))
            "ecosystem" -> Lesson(card,
                "Las plantas y otros productores capturan energía de su entorno y la transforman en materia orgánica. Los consumidores obtienen energía al alimentarse de otros organismos. En cada transferencia, parte de la energía se disipa como calor.",
                "En un jardín, una planta recibe luz solar; una oruga come sus hojas y un ave se alimenta de la oruga. La energía fluye desde la planta hacia los consumidores.",
                listOf(
                    Question("En la cadena planta → oruga → ave, ¿quién es productor?", listOf("Ave","Oruga","Planta"),2,
                        "La planta produce materia orgánica mediante fotosíntesis."),
                    Question("¿Cómo obtiene energía la oruga en el ejemplo?", listOf("Al comer hojas","Al fabricar luz solar","Al producir minerales"),0,
                        "La oruga obtiene energía de la materia orgánica de las hojas."),
                    Question("¿Qué ocurre con parte de la energía al pasar entre niveles?", listOf("Se multiplica indefinidamente","Se disipa como calor","Desaparece toda de inmediato"),1,
                        "Los organismos usan energía en sus procesos vitales y parte se disipa como calor.")
                ))
            else -> null
        }
    }
}
