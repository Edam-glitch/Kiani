package com.example.domain.pedagogy

/**
 * Academic subject profile ensuring Kiani generates rigorous, culturally grounded,
 * and pedagogically diverse content across all requested subjects and arbitrary custom topics.
 */
data class SubjectPedagogyProfile(
    val canonicalName: String,
    val aliases: List<String>,
    val defaultStrategies: List<PedagogicalStrategy>,
    val recommendedFormats: List<String>,
    val curriculumGuidance: String
)

object SubjectCurriculumCatalog {

    val allContentFormats: List<String> = listOf(
        "lecturas breves",
        "historias narrativas",
        "ejemplos cotidianos",
        "juegos interactivos",
        "simulaciones",
        "debates guiados",
        "ejercicios prácticos",
        "analogías claras",
        "preguntas socráticas",
        "casos de estudio"
    )

    val supportedSubjects: List<SubjectPedagogyProfile> = listOf(
        SubjectPedagogyProfile(
            canonicalName = "Derecho",
            aliases = listOf("derecho", "constitucion", "constitución", "civismo", "ciudadania", "ciudadanía", "tutela", "leyes"),
            defaultStrategies = listOf(
                PedagogicalStrategy.KOLB_EXPERIENCIAL,
                PedagogicalStrategy.APRENDIZAJE_PROBLEMAS,
                PedagogicalStrategy.METODO_SOCRATICO
            ),
            recommendedFormats = listOf("casos de estudio", "debates guiados", "simulaciones", "ejemplos cotidianos"),
            curriculumGuidance = "Usa la Constitución Política de Colombia de 1991, mecanismos de protección (tutela Art. 86, derecho de petición Art. 23, habeas corpus) y dilemas ciudadanos reales."
        ),
        SubjectPedagogyProfile(
            canonicalName = "Literatura",
            aliases = listOf("literatura", "novela", "poesia", "poesía", "realismo magico", "realismo mágico", "genero literario"),
            defaultStrategies = listOf(
                PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO,
                PedagogicalStrategy.METODO_SOCRATICO,
                PedagogicalStrategy.CONSTRUCTIVISMO
            ),
            recommendedFormats = listOf("historias narrativas", "lecturas breves", "debates guiados", "analogías claras"),
            curriculumGuidance = "Integra literatura colombiana, latinoamericana y universal (García Márquez, Pombo, Rivera, movimientos literarios, figuras retóricas y análisis crítico)."
        ),
        SubjectPedagogyProfile(
            canonicalName = "Lengua Castellana",
            aliases = listOf("lengua castellana", "castellano", "ortografia", "ortografía", "esdrujulas", "esdrújulas", "gramatica", "gramática", "sintaxis"),
            defaultStrategies = listOf(
                PedagogicalStrategy.CONDUCTISMO,
                PedagogicalStrategy.RECUPERACION_ACTIVA,
                PedagogicalStrategy.CARGA_COGNITIVA
            ),
            recommendedFormats = listOf("ejercicios prácticos", "juegos interactivos", "ejemplos cotidianos", "lecturas breves"),
            curriculumGuidance = "Aplica normas vigentes de la RAE (acentuación, palabras agudas/graves/esdrújulas, cohesión textual, argumentación y lectura crítica estilo Saber 11)."
        ),
        SubjectPedagogyProfile(
            canonicalName = "Español",
            aliases = listOf("español", "espanol", "redaccion", "redacción", "comprension lectora", "comprensión lectora"),
            defaultStrategies = listOf(
                PedagogicalStrategy.CONSTRUCTIVISMO,
                PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO,
                PedagogicalStrategy.METACOGNICION
            ),
            recommendedFormats = listOf("lecturas breves", "ejercicios prácticos", "debates guiados", "ejemplos cotidianos"),
            curriculumGuidance = "Fortalece comprensión lectora inferencial y crítica, producción textual clara, puntuación y uso correcto del idioma en situaciones reales."
        ),
        SubjectPedagogyProfile(
            canonicalName = "Matemáticas",
            aliases = listOf("matematicas", "matemáticas", "calculo", "cálculo", "trigonometria", "trigonometría", "geometria", "geometría", "estadistica", "estadística"),
            defaultStrategies = listOf(
                PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                PedagogicalStrategy.APRENDIZAJE_PROBLEMAS,
                PedagogicalStrategy.VYGOTSKY_SOCIOCULTURAL
            ),
            recommendedFormats = listOf("ejercicios prácticos", "simulaciones", "analogías claras", "casos de estudio"),
            curriculumGuidance = "Combina razonamiento cuantitativo, resolución paso a paso con andamiaje, verificación de resultados y aplicaciones reales (finanzas, medidas, datos)."
        ),
        SubjectPedagogyProfile(
            canonicalName = "Álgebra",
            aliases = listOf("algebra", "álgebra", "ecuaciones", "cuadraticas", "cuadráticas", "polinomios", "factorizacion", "factorización", "funciones"),
            defaultStrategies = listOf(
                PedagogicalStrategy.APRENDIZAJE_DOMINIO,
                PedagogicalStrategy.COGNITIVISMO,
                PedagogicalStrategy.CARGA_COGNITIVA
            ),
            recommendedFormats = listOf("ejercicios prácticos", "analogías claras", "juegos interactivos", "ejemplos cotidianos"),
            curriculumGuidance = "Modela ecuaciones lineales, cuadráticas, factorización y funciones mediante patrones claros, pasos verificables y prevención de errores algebraicos comunes."
        ),
        SubjectPedagogyProfile(
            canonicalName = "Inglés",
            aliases = listOf("ingles", "inglés", "english", "grammar", "vocabulary", "reading"),
            defaultStrategies = listOf(
                PedagogicalStrategy.GAMIFICACION,
                PedagogicalStrategy.REPETICION_ESPACIADA,
                PedagogicalStrategy.KOLB_EXPERIENCIAL
            ),
            recommendedFormats = listOf("simulaciones", "juegos interactivos", "historias narrativas", "ejercicios prácticos"),
            curriculumGuidance = "Usa diálogos situacionales bilingües, vocabulario contextualizado, gramática comunicativa y comprensión lectora alineada al marco MCER (A2-B2) y Saber 11."
        ),
        SubjectPedagogyProfile(
            canonicalName = "Japonés",
            aliases = listOf("japones", "japonés", "japanese", "hiragana", "katakana", "kanji", "nihongo"),
            defaultStrategies = listOf(
                PedagogicalStrategy.REPETICION_ESPACIADA,
                PedagogicalStrategy.CARGA_COGNITIVA,
                PedagogicalStrategy.GAMIFICACION
            ),
            recommendedFormats = listOf("juegos interactivos", "analogías claras", "ejemplos cotidianos", "simulaciones"),
            curriculumGuidance = "Incluye escritura kana (hiragana/katakana) con romaji y significado en español, partículas (は, が, を, に, で), cortesía básica y diálogos cotidianos graduales."
        ),
        SubjectPedagogyProfile(
            canonicalName = "Ciencias Naturales",
            aliases = listOf("ciencias naturales", "biologia", "biología", "fisica", "física", "quimica", "química", "ecologia", "ecología", "ciencia"),
            defaultStrategies = listOf(
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS,
                PedagogicalStrategy.KOLB_EXPERIENCIAL,
                PedagogicalStrategy.CONSTRUCTIVISMO
            ),
            recommendedFormats = listOf("simulaciones", "casos de estudio", "analogías claras", "ejercicios prácticos"),
            curriculumGuidance = "Aplica indagación científica, formulación de hipótesis, análisis de experimentos y fenómenos naturales observables en el entorno colombiano."
        ),
        SubjectPedagogyProfile(
            canonicalName = "Ciencias Sociales",
            aliases = listOf("ciencias sociales", "sociales", "historia", "geografia", "geografía", "economia", "economía", "filosofia", "filosofía", "revolucion", "revolución"),
            defaultStrategies = listOf(
                PedagogicalStrategy.METODO_SOCRATICO,
                PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO,
                PedagogicalStrategy.APRENDIZAJE_PROBLEMAS
            ),
            recommendedFormats = listOf("historias narrativas", "debates guiados", "casos de estudio", "preguntas socráticas"),
            curriculumGuidance = "Analiza procesos históricos de Colombia y del mundo, pensamiento sistémico, causas-consecuencias y multiperspectivismo crítico."
        )
    )

    fun normalizeSubject(rawSubject: String): String {
        val cleaned = rawSubject.trim()
        if (cleaned.isBlank()) return "General"
        val lower = cleaned.lowercase()
        supportedSubjects.firstOrNull { profile ->
            profile.canonicalName.equals(cleaned, ignoreCase = true) ||
                profile.aliases.any { alias -> lower.contains(alias) }
        }?.let { return it.canonicalName }
        return cleaned.take(55)
    }

    fun profileFor(rawSubject: String): SubjectPedagogyProfile {
        val normalized = normalizeSubject(rawSubject)
        return supportedSubjects.firstOrNull { it.canonicalName.equals(normalized, ignoreCase = true) }
            ?: SubjectPedagogyProfile(
                canonicalName = normalized,
                aliases = emptyList(),
                defaultStrategies = listOf(
                    PedagogicalStrategy.CONSTRUCTIVISMO,
                    PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO,
                    PedagogicalStrategy.RECUPERACION_ACTIVA
                ),
                recommendedFormats = listOf("ejemplos cotidianos", "casos de estudio", "preguntas socráticas", "ejercicios prácticos"),
                curriculumGuidance = "Adapta el contenido con rigor conceptual, claridad y ejemplos cercanos para estudiantes de educación media en Colombia."
            )
    }

    fun subjectTaxonomyPromptSummary(): String =
        supportedSubjects.joinToString(", ") { it.canonicalName }
}
