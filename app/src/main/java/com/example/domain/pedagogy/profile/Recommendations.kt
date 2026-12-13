package com.example.domain.pedagogy.profile

import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PedagogicalStrategy.*

/** Teaching hypotheses, not rankings. Self-report adds choices and never removes practice. */
internal object Recommendations {
    fun make(
        observations: List<Observation>,
        preferences: Map<Preference, Int>,
        habits: Map<Habit, Int>
    ): List<Suggestion> = buildList {
        val answered = observations.filter { it.correct != null }
        if (answered.isNotEmpty()) {
            add(Suggestion(
                setOf(RECUPERACION_ACTIVA, REPETICION_ESPACIADA),
                answered.map { it.step }.toSet(),
                "Ya intentaste algunos retos. Falta probar qué recuerdas más adelante.",
                "Explica una idea sin mirar. Comprueba tu respuesta y vuelve a probar otro día."
            ))
        }
        for ((skill, tasks) in answered.groupBy { it.skill }) {
            val steps = tasks.map { it.step }.toSet()
            val concept = tasks.first().concept
            val failed = tasks.count { it.correct == false }
            val support = when {
                failed == 0 -> Suggestion(
                    extensionMethods(skill), steps,
                    "Resolviste un reto de $concept.",
                    extension(skill)
                )
                failed < tasks.size -> Suggestion(
                    setOf(METACOGNICION, METODO_SOCRATICO), steps,
                    "En $concept hubo resultados distintos.",
                    "Compara los dos casos. ¿Qué cambió? Explica cómo resolviste uno y prueba esa idea en el otro."
                )
                failed > 1 -> Suggestion(
                    setOf(VYGOTSKY_SOCIOCULTURAL, CARGA_COGNITIVA, APRENDIZAJE_DOMINIO), steps,
                    "En dos ejemplos de $concept podemos probar con apoyo.",
                    "Pide un ejemplo paso a paso. ${hint(skill)} Intenta uno parecido sin la última pista."
                )
                else -> Suggestion(
                    setOf(CONDUCTISMO, CARGA_COGNITIVA), steps,
                    "Podemos revisar el reto de $concept que quedó por resolver.",
                    "${hint(skill)} Comprueba cada paso antes de seguir."
                )
            }
            add(support)
        }
        for ((preference, step) in preferences) {
            val (method, action) = when (preference) {
                Preference.VISUAL -> COGNITIVISMO to "Dibuja un mapa con dos ideas y la relación que tienen."
                Preference.READING -> METODO_SOCRATICO to "Lee un párrafo y pregunta qué frase apoya la conclusión."
                Preference.AUDIO -> RECUPERACION_ACTIVA to "Escucha una explicación, haz una pausa y cuéntala a tu manera."
                Preference.EXAMPLE -> AUSUBEL_SIGNIFICATIVO to "Relaciona un ejemplo resuelto con algo que ya conoces."
                Preference.STORY -> CONSTRUCTIVISMO to "Inventa el final de una historia y explica por qué tiene sentido."
                Preference.EXPLORE -> GAMIFICACION to "Busca tres pistas para resolver una misión sin límite de tiempo."
                Preference.EXPERIMENT -> KOLB_EXPERIENCIAL to "Haz una predicción, prueba y explica qué cambió."
                Preference.PROBLEM -> APRENDIZAJE_PROBLEMAS to "Elige un problema cotidiano y compara dos soluciones."
                Preference.TOGETHER -> VYGOTSKY_SOCIOCULTURAL to "Intercambia ideas con alguien y luego explica la tuya."
                Preference.AUTONOMY -> APRENDIZAJE_PROYECTOS to "Escoge una pregunta y crea una guía breve para responderla."
            }
            add(Suggestion(setOf(method), setOf(step), "Elegiste «${preference.description}».", action))
        }
        for ((habit, step) in habits) {
            val (method, action) = when (habit) {
                Habit.PLAN -> METACOGNICION to "Divide tu meta en dos pasos y revisa el primero."
                Habit.REVIEW -> REPETICION_ESPACIADA to "Vuelve otro día con un ejemplo distinto."
                Habit.CHECK -> APRENDIZAJE_DOMINIO to "Comprueba tu respuesta con un caso nuevo."
                Habit.STRATEGY -> RECUPERACION_ACTIVA to "Después de explicar, compara tu versión con los apuntes."
                Habit.NOTICE -> METACOGNICION to "Convierte ese paso difícil en una pregunta concreta."
                Habit.HELP -> VYGOTSKY_SOCIOCULTURAL to "Pide una pista y luego intenta el siguiente paso por tu cuenta."
                Habit.PERSIST -> CARGA_COGNITIVA to "Al volver, prueba con una parte pequeña y descansa cuando quieras."
            }
            add(Suggestion(setOf(method), setOf(step), "Nos contaste «${habit.description}».", action))
        }
    }

    private fun extensionMethods(skill: Skill): Set<PedagogicalStrategy> = when (skill) {
        Skill.READING, Skill.LOGIC -> setOf(METODO_SOCRATICO, CONSTRUCTIVISMO)
        Skill.DATA, Skill.PATTERN -> setOf(COGNITIVISMO, CONSTRUCTIVISMO)
        Skill.APPLICATION, Skill.MATH -> setOf(KOLB_EXPERIENCIAL, AUSUBEL_SIGNIFICATIVO)
        Skill.SITUATION -> setOf(APRENDIZAJE_PROBLEMAS, APRENDIZAJE_PROYECTOS)
    }

    private fun extension(skill: Skill) = when (skill) {
        Skill.READING -> "Cuenta la historia a tu manera y señala la frase que apoya tu idea."
        Skill.LOGIC -> "Cambia una condición. ¿Se mantiene la conclusión?"
        Skill.DATA -> "Organiza los datos en una tabla y explica qué puedes concluir."
        Skill.PATTERN -> "Inventa otra serie con la misma regla y explica cómo sigue."
        Skill.APPLICATION -> "Usa la regla en una situación de tu barrio o vereda."
        Skill.MATH -> "Prueba la operación con otras cantidades y verifica el resultado."
        Skill.SITUATION -> "Diseña dos planes para resolver un caso parecido y compáralos."
    }

    private fun hint(skill: Skill) = when (skill) {
        Skill.READING -> "Busca la frase que responde a la pregunta."
        Skill.LOGIC -> "Revisa qué opciones cumplen todas las condiciones."
        Skill.DATA -> "Identifica qué representa cada dato y qué se compara."
        Skill.PATTERN -> "Describe qué cambia de un paso al siguiente."
        Skill.APPLICATION -> "Separa la regla de los datos del ejemplo."
        Skill.MATH -> "Anota qué conoces y qué cantidad buscas."
        Skill.SITUATION -> "Haz una lista de lo que necesitas y lo que tienes."
    }
}
