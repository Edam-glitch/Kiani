package com.example.ui.components

/** Original, short, ungraded content. No network, profile, personal data or reward writes. */
internal object OfflineLearningLibrary {
    const val VERSION = 2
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
        Card("ecosystem", "Ciencias naturales", "Energía en un ecosistema", "Comprende cómo pasa la energía de los productores a los consumidores."),
        Card("budget", "Finanzas personales", "Organiza tu presupuesto", "Distingue ingresos, gastos y ahorro."),
        Card("percent", "Matemáticas", "Descuentos y porcentajes", "Calcula precios y compara ofertas."),
        Card("business", "Emprendimiento", "Prueba una idea de negocio", "Investiga una necesidad antes de invertir."),
        Card("water", "Medio ambiente", "Cuida el agua", "Identifica acciones concretas para reducir desperdicios."),
        Card("recipe", "Cocina y panadería", "Proporciones en una receta", "Adapta las cantidades a distintas porciones."),
        Card("sources", "Ciudadanía digital", "Comprueba antes de compartir", "Reconoce información dudosa y protege tus datos.")
    )

    /** Offline, accent-insensitive suggestions over real catalog entries only. */
    fun searchCards(query: String, candidates: List<Card> = cards): List<Card> {
        fun normalized(value: String): String =
            java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "")
                .lowercase(java.util.Locale.ROOT)
                .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
                .trim()
        val phrase = normalized(query.take(160))
        if (phrase.isBlank()) return candidates
        val terms = phrase.split(' ').distinct()
        return candidates.mapNotNull { card ->
            val title = normalized(card.title)
            val area = normalized(card.area)
            val summary = normalized(card.summary)
            val corpus = listOf(title, area, summary).joinToString(" ")
            if (!terms.all { it in corpus }) null
            else card to when {
                title == phrase -> 0
                title.startsWith(phrase) -> 1
                terms.all { it in title } -> 2
                terms.all { it in area } -> 3
                else -> 4
            }
        }.sortedBy { it.second }.map { it.first }
    }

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
            "budget" -> Lesson(card,
                "Un presupuesto es un plan para distribuir el dinero disponible. Primero identifica tus ingresos y tus gastos necesarios, después decide cuánto reservar para objetivos y gastos opcionales. Si tus gastos superan tus ingresos, revisa el plan.",
                "En una semana recibes $50.000, necesitas $30.000 para transporte y comida, y decides ahorrar $10.000. Quedan $10.000 para otros gastos.",
                listOf(
                    Question("Si recibes $50.000 y gastas $30.000, ¿cuánto queda antes de ahorrar?", listOf("$20.000", "$80.000", "$30.000"), 0, "Restar los gastos de los ingresos da el saldo disponible."),
                    Question("¿Cuál es la utilidad de reservar dinero?", listOf("Garantizar ganancias", "Prepararte para objetivos o imprevistos", "Evitar registrar gastos"), 1, "El ahorro puede ayudar a afrontar necesidades futuras."),
                    Question("¿Qué conviene hacer si tus gastos superan tus ingresos?", listOf("Ignorar la diferencia", "Prometer ganancias rápidas", "Revisar gastos e ingresos"), 2, "Revisar el presupuesto permite buscar un equilibrio realista.")
                ))
            "percent" -> Lesson(card,
                "Un porcentaje expresa una cantidad por cada cien. Para hallar el descuento, multiplica el precio por el porcentaje dividido entre cien. Resta ese resultado del precio original.",
                "Una camiseta de $40.000 tiene 25 % de descuento. El descuento es $10.000 y el precio final es $30.000.",
                listOf(
                    Question("¿Cuánto es el 10 % de $60.000?", listOf("$600", "$6.000", "$54.000"), 1, "60.000 × 0,10 = 6.000."),
                    Question("¿Cuánto pagas por un artículo de $20.000 con 20 % de descuento?", listOf("$16.000", "$4.000", "$24.000"), 0, "El descuento es $4.000; resta esa cantidad de $20.000."),
                    Question("¿Cómo comparas dos ofertas?", listOf("Por el color del anuncio", "Solo por el porcentaje", "Por el precio final y las condiciones"), 2, "El precio inicial y las condiciones también influyen.")
                ))
            "business" -> Lesson(card,
                "Una idea de negocio busca solucionar una necesidad. Antes de gastar, conversa con posibles clientes, calcula costos y prueba una versión pequeña. Ingresos no equivalen a ganancias: debes descontar los costos.",
                "Vendes diez panes a $2.000 cada uno. Recibes $20.000. Si todos los costos suman $14.000, quedan $6.000 de ganancia en ese ejemplo.",
                listOf(
                    Question("¿Cuál es el primer paso para validar una idea?", listOf("Comprar mucho inventario", "Conocer la necesidad del cliente", "Prometer ganancias"), 1, "Comprender el problema permite diseñar una prueba útil."),
                    Question("Si ingresan $20.000 y los costos totales son $14.000, ¿cuánto queda?", listOf("$34.000", "$14.000", "$6.000"), 2, "La ganancia del ejemplo es ingresos menos costos."),
                    Question("¿Qué permite una prueba pequeña?", listOf("Aprender con menos recursos", "Garantizar ventas", "Eliminar todos los riesgos"), 0, "Una prueba limitada ayuda a aprender antes de invertir más.")
                ))
            "water" -> Lesson(card,
                "El agua dulce disponible es limitada. Usarla de manera responsable incluye evitar fugas, cerrar grifos cuando no se necesitan y no contaminar ríos ni desagües. El agua para beber debe ser segura.",
                "Mientras te cepillas los dientes, cierras el grifo y lo abres al enjuagarte. Si observas una fuga, avisas a una persona responsable para repararla.",
                listOf(
                    Question("¿Qué acción evita desperdiciar agua?", listOf("Cerrar el grifo mientras te cepillas", "Dejarlo abierto", "Aumentar el caudal"), 0, "Cerrar el grifo reduce el consumo innecesario."),
                    Question("¿Qué debes hacer ante una fuga?", listOf("Ignorarla", "Avisar para que sea reparada", "Tapar el desagüe"), 1, "Una reparación adecuada evita pérdidas continuas."),
                    Question("¿Por qué no se deben tirar aceites al río?", listOf("Porque aumentan el agua potable", "Porque desaparecen inmediatamente", "Porque pueden contaminar el agua"), 2, "Los residuos pueden afectar la calidad del agua y los seres vivos.")
                ))
            "recipe" -> Lesson(card,
                "Una receta para varias porciones se puede ajustar multiplicando o dividiendo sus ingredientes por el mismo factor. Conserva las proporciones y recuerda que el tiempo de cocción no siempre cambia en la misma proporción.",
                "Una receta para cuatro porciones usa 200 gramos de harina y 100 mililitros de agua. Para ocho porciones, duplica ambos ingredientes: 400 gramos y 200 mililitros.",
                listOf(
                    Question("¿Cuánta harina necesitas para dos porciones del ejemplo?", listOf("200 g", "400 g", "100 g"), 2, "Dos porciones son la mitad de cuatro."),
                    Question("Para ocho porciones, ¿cuánta agua necesitas?", listOf("200 ml", "100 ml", "50 ml"), 0, "Se duplica la cantidad inicial de agua."),
                    Question("¿Qué pasa con el tiempo de cocción al duplicar una receta?", listOf("Siempre se duplica", "No necesariamente cambia igual que los ingredientes", "Siempre se reduce a la mitad"), 1, "Depende del recipiente, el horno y otras condiciones.")
                ))
            "sources" -> Lesson(card,
                "Antes de compartir una noticia, comprueba su autor, fecha, fuente y evidencia. Busca confirmación en fuentes independientes. Una imagen llamativa o un mensaje urgente no demuestra que algo sea cierto.",
                "Recibes un mensaje que promete premios y pide tu contraseña. No la envías, revisas la información por canales oficiales y pides ayuda si lo necesitas.",
                listOf(
                    Question("¿Qué demuestra que un mensaje es verdadero?", listOf("Muchas reacciones", "Una imagen impactante", "Evidencia verificable de fuentes confiables"), 2, "La popularidad no sustituye la evidencia."),
                    Question("¿Qué debes hacer si un mensaje pide tu contraseña?", listOf("No compartirla y verificar el canal", "Enviarla rápidamente", "Publicarla en un grupo"), 0, "Las contraseñas son privadas y los mensajes pueden ser engañosos."),
                    Question("¿Por qué revisar la fecha de una noticia?", listOf("Porque nunca cambia", "Porque una noticia antigua puede presentarse como nueva", "Porque sustituye la fuente"), 1, "La fecha ayuda a entender el contexto.")
                ))
            else -> null
        }
    }
}
