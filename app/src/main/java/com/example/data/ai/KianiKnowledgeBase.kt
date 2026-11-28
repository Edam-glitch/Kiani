package com.example.data.ai

import java.text.Normalizer
import java.util.Locale

/** Original concept cards, not a certified curriculum or externally reviewed textbooks. */
internal object KianiKnowledgeBase {
    const val VERSION = 6
    enum class Level(val label: String) {
        GRADES_1_3("Primaria · 1.º a 3.º"),
        GRADES_4_5("Primaria · 4.º a 5.º"),
        GRADES_6_7("Secundaria · 6.º a 7.º"),
        GRADES_8_9("Secundaria · 8.º a 9.º"),
        GRADES_10_11("Media · 10.º a 11.º"),
        HIGHER("Técnica y universitaria inicial"),
        UNIVERSITY("Universidad · profundización"),
        LIFE("Vida cotidiana y cultura general")
    }
    data class Concept(
        val id: String, val subject: String, val level: Level, val title: String,
        val aliases: List<String>, val explanation: String, val example: String
    ) {
        val source: String get() = "Kiani · contenido original v$VERSION · $id · revisión docente pendiente" +
            if (id == "civic-equality") " · Referencia: Constitución Política de Colombia, art. 13, https://www.funcionpublica.gov.co/eva/gestornormativo/norma.php?i=4125" else ""
    }
    private fun c(id: String, subject: String, level: Level, title: String, alias: String,
                  explanation: String, example: String) =
        Concept(id, subject, level, title, alias.split("|"), explanation, example)

    private val p = Level.GRADES_1_3
    private val q = Level.GRADES_4_5
    private val s = Level.GRADES_6_7
    private val t = Level.GRADES_8_9
    private val m = Level.GRADES_10_11
    private val h = Level.HIGHER

    val concepts = listOf(
        c("math-place", "Matemáticas", p, "Valor posicional", "unidades decenas y centenas|valor de posicion",
            "La posición de una cifra determina cuánto vale: unidades, decenas, centenas y así sucesivamente.",
            "En 352, el 3 vale 300, el 5 vale 50 y el 2 vale 2."),
        c("math-area", "Matemáticas", q, "Área del rectángulo", "area de un rectangulo|superficie del rectangulo",
            "El área mide la superficie. Para un rectángulo se multiplica base por altura, expresadas en la misma unidad.",
            "Una mesa de 2 m por 1 m tiene área de 2 metros cuadrados."),
        c("math-integers", "Matemáticas", s, "Números enteros", "enteros|numeros positivos y negativos",
            "Los enteros incluyen los positivos, el cero y los negativos. En la recta numérica aumentan hacia la derecha.",
            "Una temperatura de -2 °C que aumenta 5 °C llega a 3 °C."),
        c("math-equation", "Álgebra", t, "Ecuaciones lineales", "ecuacion lineal|ecuaciones de primer grado",
            "Una ecuación expresa igualdad. Aplicar la misma operación válida a ambos lados conserva las soluciones.",
            "Si 3x + 2 = 14, resta 2 a ambos lados y divide entre 3: x = 4."),
        c("math-probability", "Matemáticas", m, "Probabilidad básica", "probabilidad simple|probabilidad de un evento",
            "Para resultados equiprobables, la probabilidad de un evento es el número de resultados favorables dividido entre el total.",
            "En un dado justo de seis caras, obtener un número par tiene probabilidad 3/6 = 1/2."),
        c("math-derivative", "Matemáticas", h, "Derivada de una función", "derivada|derivadas",
            "La derivada expresa la tasa instantánea de cambio de una función, cuando existe. Geométricamente es la pendiente de su tangente.",
            "Si f(x) = x², su derivada es 2x; en x = 3 la pendiente es 6."),
        c("language-sentence", "Lengua Castellana", p, "Oración", "oraciones|la oracion",
            "Una oración es una unidad gramatical que puede comunicar una idea completa. Muchas oraciones tienen un sujeto y un predicado.",
            "En «La niña lee», la niña es el sujeto y lee es el predicado."),
        c("language-accent", "Lengua Castellana", q, "Palabras esdrújulas", "esdrujulas|acentuacion esdrujula",
            "Las esdrújulas tienen el acento prosódico en la antepenúltima sílaba y llevan tilde.",
            "Música: mú-si-ca. La sílaba fuerte es mú."),
        c("language-metaphor", "Literatura", s, "Metáfora", "metaforas|la metafora",
            "Una metáfora presenta una realidad mediante otra con la que comparte algún rasgo, sin afirmar necesariamente una semejanza literal.",
            "«Tus palabras son un puente» sugiere que ayudan a acercar personas."),
        c("language-argument", "Lengua Castellana", t, "Argumentación", "argumento|texto argumentativo",
            "Argumentar consiste en defender una tesis mediante razones y evidencias pertinentes, considerando posibles objeciones.",
            "Para defender una campaña de reciclaje, explica qué problema resuelve y aporta datos que lo sustenten."),
        c("language-narrator", "Literatura", m, "Narrador y autor", "diferencia entre narrador y autor|narrador",
            "El autor crea la obra; el narrador es la voz que cuenta los hechos. No deben identificarse automáticamente.",
            "Una escritora puede crear un narrador ficticio que relata una aventura en primera persona."),
        c("research-citation", "Investigación", h, "Citación académica", "cita academica|referencias academicas",
            "Citar permite atribuir ideas y facilitar que otras personas consulten las fuentes. Una paráfrasis también requiere referencia si procede de otra obra.",
            "Si resumes un artículo, indica su autor y año según el estilo exigido y añade la referencia completa."),
        c("science-matter", "Ciencias Naturales", p, "Estados de la materia", "estados del agua|solido liquido y gas",
            "Sólido, líquido y gas son estados comunes de la materia. Los cambios de temperatura pueden producir transiciones entre ellos.",
            "El hielo se derrite y se convierte en agua líquida."),
        c("science-photosynthesis", "Biología", q, "Fotosíntesis", "la fotosintesis|fotosintesis de las plantas",
            "Las plantas, algas y algunas bacterias usan energía luminosa para formar materia orgánica. En la fotosíntesis oxigénica se libera oxígeno.",
            "Una planta utiliza luz, agua y dióxido de carbono para producir compuestos orgánicos."),
        c("science-cell", "Biología", s, "La célula", "celula|celulas",
            "La célula es la unidad estructural y funcional básica de los seres vivos. Las eucariotas tienen núcleo; las procariotas no tienen un núcleo delimitado por membrana.",
            "Una bacteria es un organismo unicelular procariota."),
        c("science-force", "Física", t, "Segunda ley de Newton", "segunda ley de newton|fuerza masa aceleracion",
            "En mecánica clásica, la fuerza neta sobre un cuerpo de masa constante es igual a su masa multiplicada por su aceleración.",
            "Si una masa de 2 kg tiene aceleración de 3 m/s², su fuerza neta es de 6 N."),
        c("science-mole", "Química", m, "El mol", "mol|cantidad de sustancia",
            "El mol es la unidad del SI para cantidad de sustancia. Un mol contiene exactamente 6,02214076 × 10²³ entidades elementales especificadas.",
            "Un mol de moléculas de agua contiene ese número de moléculas."),
        c("science-hypothesis", "Investigación", h, "Hipótesis científica", "hipotesis|hipotesis de investigacion",
            "Una hipótesis científica plantea una explicación o relación que puede contrastarse con evidencia; no se convierte en cierta solo por formularla.",
            "Comparar plantas en condiciones controladas permite evaluar si la cantidad de luz influye en su crecimiento."),
        c("social-map", "Ciencias Sociales", p, "Puntos cardinales", "norte sur este oeste|puntos cardinales del mapa",
            "Norte, sur, este y oeste son direcciones de referencia para orientarse. En muchos mapas el norte aparece arriba, pero hay excepciones.",
            "Busca la flecha de orientación antes de decidir hacia dónde caminar en un mapa."),
        c("social-timeline", "Historia", q, "Línea de tiempo", "linea temporal|cronologia",
            "Una línea de tiempo organiza acontecimientos en orden cronológico. Permite reconocer qué ocurrió antes, después o al mismo tiempo.",
            "Ordena tu nacimiento, el inicio de la escuela y el grado actual según sus fechas."),
        c("social-primary", "Historia", s, "Fuentes históricas", "fuente primaria|fuentes primarias y secundarias",
            "Una fuente primaria aporta evidencia directa del fenómeno estudiado; una secundaria interpreta o analiza fuentes. La clasificación depende de la pregunta de investigación.",
            "Una carta de la época puede ser primaria para estudiar las ideas de quien la escribió."),
        c("social-geography", "Geografía", t, "Latitud y longitud", "coordenadas geograficas|latitud longitud",
            "La latitud mide la posición angular al norte o al sur del ecuador; la longitud, al este o al oeste del meridiano de referencia.",
            "Un lugar a 10° N y 73° O está al norte del ecuador y al oeste de Greenwich."),
        c("social-power", "Ciudadanía", m, "Separación de poderes", "separacion de poderes|ramas del poder publico",
            "Separar funciones estatales busca evitar la concentración del poder. En Colombia se distinguen las ramas legislativa, ejecutiva y judicial, junto a otros órganos estatales.",
            "El Congreso expide leyes y los jueces resuelven controversias dentro de sus competencias."),
        c("law-norm", "Derecho", h, "Norma jurídica", "normas juridicas|norma de derecho",
            "Una norma jurídica establece consecuencias, facultades, deberes o prohibiciones reconocidos por un ordenamiento. Su aplicación depende de la autoridad y las reglas vigentes.",
            "Una norma de tránsito puede establecer un deber y la consecuencia jurídica de incumplirlo."),
        c("english-be", "Inglés", p, "Verbo to be", "to be|verbo ser estar en ingles",
            "En presente, to be suele conjugarse como am con I, is con he/she/it y are con you/we/they.",
            "I am a student. She is happy. They are friends."),
        c("english-simple", "Inglés", q, "Presente simple", "simple present|present simple",
            "Se usa, entre otros casos, para hábitos y hechos generales. En afirmaciones, muchos verbos agregan -s o -es con he, she e it.",
            "I read every day. She reads every day."),
        c("english-past", "Inglés", s, "Pasado simple", "simple past|past simple",
            "El pasado simple expresa hechos o situaciones pasadas. Los verbos regulares suelen añadir -ed; los irregulares tienen formas propias.",
            "I visited my aunt. I went to school."),
        c("english-condition", "Inglés", t, "Primer condicional", "first conditional|condicional uno",
            "Una estructura habitual para una condición futura posible es if + presente simple, seguida de will + verbo base.",
            "If it rains, we will stay home."),
        c("english-passive", "Inglés", m, "Voz pasiva en inglés", "passive voice|voz pasiva",
            "La pasiva se forma con una forma de be y el participio pasado. Destaca a quien recibe la acción, y puede omitir al agente.",
            "The letter was written yesterday."),
        c("japanese-kana", "Japonés", h, "Hiragana y katakana", "kana|hiragana katakana",
            "Hiragana y katakana son silabarios moraicos japoneses. Hiragana suele usarse para elementos gramaticales y palabras japonesas; katakana, entre otros usos, para préstamos.",
            "あ y ア representan el sonido a; か y カ representan ka.")
    ) + ExtendedKnowledge.concepts + CareerCivicKnowledge.concepts + SchoolKnowledge.concepts + ProfessionalKnowledge.concepts + PracticalKnowledge.concepts

    private fun normalize(s: String): String = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("""\p{M}+"""), "").replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()

    private val aliasIndex by lazy {
        concepts.flatMap { concept -> (concept.aliases + concept.title).map { normalize(it) to concept } }
            .groupBy({ it.first }, { it.second })
    }

    /** No approximate matches for direct tutor answers; ambiguous concepts abstain. */
    fun exact(question: String): Concept? {
        if (question.length > 140) return null
        val normalized = normalize(question).replaceFirst(
            Regex("""^(?:que (?:es|son) |explicame |explica |hablame de )"""), "")
        val direct = aliasIndex[normalized]
        if (direct != null) return direct.distinctBy { it.id }.singleOrNull()
        val withoutArticle = normalized.replaceFirst(Regex("""^(?:el|la|los|las|un|una|unos|unas) """), "")
        return aliasIndex[withoutArticle]?.distinctBy { it.id }?.singleOrNull()
    }

    private val searchTokens by lazy {
        concepts.associate { concept -> concept.id to
            normalize((concept.aliases + concept.title + concept.subject).joinToString(" ")).split(" ").toSet() }
    }

    /** Limited lexical retrieval for model context, not an answer or proof of relevance. */
    fun supportingConcepts(question: String): List<Concept> {
        if (question.length > 600) return emptyList()
        val words = " ${normalize(question)} "
        return aliasIndex.entries.asSequence()
            .filter { (alias, matches) ->
                alias.length >= 5 && matches.distinctBy { it.id }.size == 1 && words.contains(" $alias ")
            }
            .sortedByDescending { it.key.length }
            .map { it.value.first() }.distinctBy { it.id }.take(2).toList()
    }

    fun retrievalContext(question: String): String = supportingConcepts(question).joinToString("\n\n") {
        "${it.title}: ${it.explanation}\nEjemplo: ${it.example}\nFuente: ${it.source}"
    }

    /** Search for discovery only. No inference and no storage of queries. */
    fun search(query: String = "", subject: String? = null, level: Level? = null): List<Concept> {
        if (query.length > 200) return emptyList()
        val terms = normalize(query).split(" ").filter { it.isNotBlank() }.distinct()
        return concepts.asSequence()
            .filter { (subject == null || it.subject == subject) && (level == null || it.level == level) }
            .filter { concept ->
                val tokens = searchTokens.getValue(concept.id)
                terms.all { it in tokens }
            }.toList()
    }
    fun answer(question: String): String? = exact(question)?.let {
        "**${it.title}**\n\n${it.explanation}\n\nEjemplo: ${it.example}\n\nFuente: ${it.source}."
    }
}
