package com.example.domain.pedagogy

internal fun privateReflection(topicId: String): ReviewedOpenResponse? = when (topicId) {
    "water_cycle" -> PracticeCourse.WATER.openResponse()
    "main-idea" -> PracticeCourse.READING.openResponse()
    "fractions" -> ReviewedOpenResponse(
        "En una hoja doblas cada mitad en dos partes iguales. Explica por qué dos cuartos cubren la misma superficie que una mitad.",
        "Cada mitad se divide en dos partes iguales. Dos cuartos vuelven a formar la mitad de la misma hoja.",
        listOf(setOf("partes iguales", "trozos iguales", "partes del mismo tamaño"),
            setOf("dos cuartos", "2 cuartos", "2/4"), setOf("mitad", "un medio", "1/2")),
        conceptHints = listOf("¿Qué condición deben cumplir las partes para llamarlas cuartos?",
            "¿Cuántos cuartos necesitas para cubrir la zona doblada?",
            "¿Qué fracción de la hoja ocupabas antes del segundo doblez?"),
        contradictionHints = mapOf(
            Regex(" (?:partes desiguales|no (?:son iguales|equivalen|forman la mitad)|" +
                "(?:dos cuartos|2 cuartos|2 4) (?:no|nunca) (?:son|es|representan|cubren|igualan|forman|equivalen a) " +
                "(?:la |una |un )?(?:mitad|medio|1 2)) ") to
                "Superpón las dos zonas de la misma hoja. ¿Sobra papel en alguna?"
        )
    )
    "ecosystem" -> ReviewedOpenResponse(
        "Una oruga come hojas y un ave come la oruga. Explica cómo llega al ave la energía del Sol.",
        "La planta usa la luz solar para producir alimento. La oruga come la hoja y el ave obtiene energía al comer la oruga.",
        listOf(setOf("sol", "luz solar", "solar"), setOf("planta", "plantas", "productor"),
            setOf("oruga"), setOf("ave", "pájaro"),
            setOf("come", "comer", "se alimenta", "consume", "devora")),
        conceptHints = listOf("¿Qué fuente de luz usa el productor?",
            "¿Qué ser vivo produce alimento con esa luz?",
            "¿Quién come la hoja antes de ser comido?",
            "¿Qué animal recibe energía al comer la oruga?",
            "Explica quién se alimenta de quién para que pase la energía."),
        contradictionHints = mapOf(
            Regex(" (?:la oruga come al ave|el ave produce su alimento|la planta come la oruga|" +
                "(?:el ave|el pajaro) (?:no|nunca) (?:come|consume|se alimenta de) (?:a )?la oruga|" +
                "la oruga (?:no|nunca) (?:come|consume|se alimenta de) (?:las? )?hojas?|" +
                "la planta (?:no|nunca) (?:usa|utiliza|necesita) (?:la )?luz solar) ") to
                "Revisa quién se alimenta de quién. Empieza por el organismo que aprovecha la luz."
        )
    )
    else -> PracticeCourse.entries.firstOrNull { it.id == topicId }?.openResponse()
}
