package com.example.data.repository

import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.DiagnosticOption
import com.example.data.model.DiagnosticQuestion
import com.example.data.model.LearningApproach
import com.example.data.model.LearningApproach.*
import com.example.domain.pedagogy.DiagnosticStepDecision
import com.example.domain.pedagogy.DiagnosticSelections

/**
 * Small, bundled starter bank. Each step has two self-contained alternatives.
 * A practical item's approach is the strategy being probed, not a personality
 * inference based on which incorrect distractor was selected.
 */
internal object LocalDiagnosticQuestions {
    private data class Item(
        val question: String,
        val options: List<String>,
        val approaches: List<LearningApproach>,
        val correct: Int? = null
    )

    private fun preference(question: String, vararg options: Pair<String, LearningApproach>) =
        Item(question, options.map { it.first }, options.map { it.second })

    private fun challenge(question: String, approach: LearningApproach, correct: Int, vararg options: String) =
        Item(question, options.toList(), List(options.size) { approach }, correct)

    private val bank = listOf(
            listOf(
                preference("Vas a aprender un juego nuevo. ¿Qué harías primero?",
                    "Mirar cómo juega alguien" to OBSERVACIONAL, "Intentar jugar" to ACTIVO,
                    "Relacionarlo con otro juego" to SIGNIFICATIVO, "Buscar pistas por mi cuenta" to DESCUBRIMIENTO),
                preference("Quieres aprender una receta. ¿Cómo empezarías?",
                    "Seguir un ejemplo" to OBSERVACIONAL, "Prepararla paso a paso" to EXPERIENCIAL,
                    "Compararla con otra receta" to SIGNIFICATIVO, "Mirar dibujos y escuchar consejos" to MULTISENSORIAL)
            ),
            listOf(
                challenge("Tienes 15 fichas y necesitas repartirlas entre tres amigos por igual. ¿Cuántas recibe cada uno?",
                    PROBLEMAS, 1, "4", "5", "6", "7"),
                challenge("Una salida cuesta 12.000 pesos por persona. Tres personas tienen 40.000 pesos en total. ¿Cuánto les sobra?",
                    PROBLEMAS, 2, "2.000 pesos", "3.000 pesos", "4.000 pesos", "6.000 pesos")
            ),
            listOf(
                challenge("Ana asocia su llave con la puerta y su cuaderno con el estudio. ¿Qué objeto le recuerda estudiar?",
                    SIGNIFICATIVO, 2, "La puerta", "La llave", "El cuaderno", "El reloj"),
                challenge("Para recordar una reunión, Luis relaciona el martes con una alarma y el viernes con una salida. ¿Qué día usa la alarma?",
                    SIGNIFICATIVO, 0, "Martes", "Miércoles", "Jueves", "Viernes")
            ),
            listOf(
                challenge("Un amigo dice que todos ganaron el juego, pero no vio el resultado. ¿Qué ayudaría a comprobarlo?",
                    REFLEXIVO, 3, "Su opinión", "El color del juego", "El nombre del equipo", "La lista de resultados"),
                challenge("Dos personas cuentan versiones distintas de un evento. ¿Qué ayuda más a decidir cuál es fiable?",
                    REFLEXIVO, 1, "Elegir la más popular", "Comparar pruebas de ambas", "Creer la más corta", "Elegir la primera")
            ),
            listOf(
                challenge("Una pulsera repite rojo, azul, verde, rojo, azul. ¿Qué color sigue?",
                    DESCUBRIMIENTO, 2, "Rojo", "Azul", "Verde", "Amarillo"),
                challenge("En un juego, cada ronda suma tres puntos: 4, 7, 10, 13. ¿Cuántos habrá en la siguiente?",
                    DESCUBRIMIENTO, 3, "14", "15", "17", "16")
            ),
            listOf(
                challenge("Una receta para dos personas usa cuatro frutas. ¿Cuántas necesitas para cuatro personas?",
                    EXPERIENCIAL, 0, "Ocho", "Seis", "Cuatro", "Diez"),
                challenge("Un recorrido de dos vueltas mide 600 metros. Al mismo ritmo, ¿qué distancia recorres en tres vueltas?",
                    EXPERIENCIAL, 2, "600 metros", "750 metros", "900 metros", "1.200 metros")
            ),
            listOf(
                preference("Acabas de aprender algo nuevo. ¿Cómo prefieres comprobar que lo entendiste?",
                    "Explicarlo con mis palabras" to REFLEXIVO, "Resolver un reto" to PROBLEMAS,
                    "Probarlo en la práctica" to ACTIVO, "Compararlo con un ejemplo" to OBSERVACIONAL),
                preference("Terminas de estudiar un tema. ¿Qué te ayudaría a recordarlo mañana?",
                    "Relacionarlo con mi vida" to SIGNIFICATIVO, "Hacer un dibujo y explicarlo" to MULTISENSORIAL,
                    "Practicar con un caso" to EXPERIENCIAL, "Hacerme preguntas" to REFLEXIVO)
            ),
            listOf(
                challenge("Tu grupo debe entregar un trabajo mañana. Falta una parte y tienen poco tiempo. ¿Qué acción ayuda más?",
                    PROBLEMAS, 1, "Cambiar todo el tema", "Repartir la tarea que falta", "Esperar hasta mañana", "Repetir lo que ya hicieron"),
                challenge("Tienes dos tareas para hoy y una para la próxima semana. ¿Cuál es un buen primer paso?",
                    PROBLEMAS, 3, "Empezar por la próxima semana", "Dejar todas para después", "Hacerlas al azar", "Ordenarlas por fecha de entrega")
            ),
            listOf(
                challenge("Sofía guardó el paraguas porque dejó de llover. ¿Por qué lo guardó?",
                    OBSERVACIONAL, 0, "La lluvia terminó", "El paraguas se rompió", "Empezó a llover", "Salió de viaje"),
                challenge("El parque cierra cuando llueve. Hoy está lloviendo. Según esa regla, ¿qué ocurre?",
                    OBSERVACIONAL, 2, "Abre más temprano", "Abre normalmente", "Está cerrado", "Cierra solo mañana")
            ),
            listOf(
                challenge("La biblioteca abre de lunes a viernes. Un cartel dice que abre los domingos. ¿Qué detalle contradice la regla?",
                    REFLEXIVO, 1, "Que sea biblioteca", "Que abra el domingo", "Que tenga un cartel", "Que abra el lunes"),
                challenge("Un aviso dice: trae agua, cuaderno y lápiz. ¿Cuál resume todo sin omitir nada?",
                    REFLEXIVO, 3, "Trae agua", "Trae cuaderno y lápiz", "Trae agua y lápiz", "Trae agua, cuaderno y lápiz")
            ),
            listOf(
                preference("Algo de la clase no te queda claro. ¿Qué te ayudaría más?",
                    "Ver otro ejemplo" to OBSERVACIONAL, "Probarlo con ayuda" to ACTIVO,
                    "Relacionarlo con algo conocido" to SIGNIFICATIVO, "Preguntar por qué sucede" to REFLEXIVO),
                preference("Un tema te parece difícil. ¿Qué prefieres intentar?",
                    "Explorar pistas poco a poco" to DESCUBRIMIENTO, "Ver un dibujo y una explicación" to MULTISENSORIAL,
                    "Resolver un caso sencillo" to PROBLEMAS, "Practicarlo en una situación real" to EXPERIENCIAL)
            ),
            listOf(
                challenge("Para cuidar una planta necesitas agua y luz. Está en una habitación oscura y ya tiene agua. ¿Qué le falta?",
                    ACTIVO, 1, "Más agua", "Luz", "Otra maceta", "Más tierra"),
                challenge("Tu botella pierde agua porque la tapa está floja. ¿Qué probarías primero para resolver el problema?",
                    ACTIVO, 2, "Llenarla más", "Cambiar el agua", "Ajustar la tapa", "Moverla de lugar")
            )
    )

    // More demanding, self-contained contexts; no specialised prior knowledge required.
    private val matureBank = listOf(
        listOf(preference("Quieres comprender un tema complejo que nunca has estudiado. ¿Qué harías primero?",
            "Investigar fuentes y contrastar explicaciones" to DESCUBRIMIENTO, "Debatirlo con alguien y explicar mi postura" to REFLEXIVO,
            "Buscar un caso real donde se aplique" to EXPERIENCIAL, "Resolver un problema concreto con lo aprendido" to PROBLEMAS),
            preference("Te asignan un proyecto sobre un tema desconocido. ¿Qué recursos elegirías?",
            "Consultar fuentes y formular preguntas" to DESCUBRIMIENTO, "Observar cómo lo resuelve alguien con experiencia" to OBSERVACIONAL,
            "Hacer una prueba o simulación" to ACTIVO, "Relacionar el tema con conocimientos previos" to SIGNIFICATIVO)),
        listOf(challenge("Un curso vale 80.000 pesos. Tiene 25% de descuento y luego un recargo fijo de 5.000. ¿Cuánto pagas?", PROBLEMAS, 1,
            "55.000 pesos", "65.000 pesos", "60.000 pesos", "85.000 pesos"),
            challenge("Un presupuesto de 150.000 pesos destina 40% a transporte y 30% a materiales. ¿Cuánto queda?", PROBLEMAS, 2,
            "30.000 pesos", "60.000 pesos", "45.000 pesos", "105.000 pesos")),
        listOf(challenge("Un concepto nuevo se apoya en dos principios ya conocidos, pero contradice una regla anterior. ¿Qué permite integrarlo sin confundirlos?", SIGNIFICATIVO, 1,
            "Memorizar todos los nombres", "Distinguir cuándo se aplica cada regla con ejemplos", "Descartar ambos principios previos", "Repetir únicamente la definición"),
            challenge("Una explicación propone una analogía entre circulación vial y circulación sanguínea. ¿Qué comprobarías para usarla sin errores?", SIGNIFICATIVO, 2,
            "Que ambas tengan nombres parecidos", "Que la analogía sea popular", "Qué relaciones coinciden y dónde deja de funcionar", "Que todas sus partes sean idénticas")),
        listOf(challenge("Dos informes concluyen lo contrario a partir de muestras distintas. ¿Qué información necesitas para evaluar su fiabilidad?", REFLEXIVO, 2,
            "Cuál fue publicado primero", "Cuál tiene más páginas", "Cómo seleccionaron sus muestras y midieron los resultados", "Cuál utiliza lenguaje más convincente"),
            challenge("Una publicación atribuye una mejora a una intervención, pero ambos grupos mejoraron igual. ¿Qué conclusión permiten esos datos?", REFLEXIVO, 0,
            "No demuestran un beneficio adicional de la intervención", "La intervención es necesariamente perjudicial", "La intervención explica toda la mejora", "El grupo de comparación carece de utilidad")),
        listOf(challenge("Una secuencia registra 2, 6, 12, 20 y 30. Si las diferencias aumentan de dos en dos, ¿qué sigue?", DESCUBRIMIENTO, 3,
            "36", "40", "44", "42"),
            challenge("Un sistema transforma 2 en 7, 4 en 13 y 6 en 19. Si sigue una regla lineal, ¿en qué transforma 9?", DESCUBRIMIENTO, 1,
            "25", "28", "27", "31")),
        listOf(challenge("Un equipo produce 18 unidades en tres horas. Si mantiene el ritmo, ¿cuántas produce en cinco horas?", EXPERIENCIAL, 0,
            "30", "27", "36", "24"),
            challenge("Una solución requiere 3 partes de agua por 2 de concentrado. Si preparas 25 litros, ¿cuántos litros de agua necesitas?", EXPERIENCIAL, 2,
            "10", "12", "15", "20")),
        listOf(preference("Después de estudiar un tema, ¿qué te ayuda a comprobar que puedes utilizarlo?",
            "Explicarlo y debatir posibles objeciones" to REFLEXIVO, "Aplicarlo en una situación cotidiana" to EXPERIENCIAL,
            "Resolver un ejercicio sin consultar apuntes" to PROBLEMAS, "Diseñar un mapa con conexiones entre ideas" to MULTISENSORIAL),
            preference("Si tienes que recordar un concepto dentro de una semana, ¿qué actividades escogerías?",
            "Relacionarlo con situaciones conocidas" to SIGNIFICATIVO, "Investigar preguntas que todavía me quedan" to DESCUBRIMIENTO,
            "Practicar con un caso distinto" to ACTIVO, "Revisar una demostración y luego repetirla" to OBSERVACIONAL)),
        listOf(challenge("Tienes cuatro tareas: A tarda 2 horas, B tarda 3 y depende de A, C tarda 1 y D tarda 2 y depende de C. ¿Qué orden permite terminar A y B primero?", PROBLEMAS, 0,
            "A, B, C, D", "B, A, C, D", "C, D, B, A", "D, C, A, B"),
            challenge("Solo puedes dedicar tres horas a dos actividades: una urgente de dos horas y una importante de una hora. Una tercera requiere cuatro horas. ¿Qué plan completa las dos primeras?", PROBLEMAS, 1,
            "Empezar la tercera", "Reservar dos horas y luego una hora", "Dedicar una hora a cada actividad", "Posponer las dos primeras")),
        listOf(challenge("Un aviso establece que se puede acceder con carnet vigente o autorización escrita. Una persona no tiene carnet, pero sí autorización. ¿Puede acceder según el aviso?", OBSERVACIONAL, 0,
            "Sí, cumple una condición", "No, necesita ambas condiciones", "Solo si la autorización es verbal", "No, el aviso excluye autorizaciones"),
            challenge("Una norma dice que todos los trabajos entregados después del viernes requieren revisión. Un trabajo se entregó el jueves. ¿Qué se puede concluir?", OBSERVACIONAL, 2,
            "Debe revisarse obligatoriamente", "Está aprobado", "Esa condición no obliga a revisarlo", "Nunca podrá revisarse")),
        listOf(challenge("Un argumento afirma que toda coincidencia temporal demuestra causalidad. ¿Qué ejemplo cuestiona esa afirmación?", REFLEXIVO, 1,
            "Una lámpara se enciende al activar su interruptor", "Dos eventos independientes ocurren a la misma hora", "El agua hierve al recibir calor suficiente", "Una puerta se abre al girar su llave"),
            challenge("Un resumen debe conservar una conclusión y su principal limitación. ¿Cuál es más fiel a: el método funcionó en una muestra pequeña, pero falta replicarlo?", REFLEXIVO, 3,
            "El método siempre funciona", "El método no funcionó", "La muestra fue grande", "Hubo resultados favorables preliminares que necesitan confirmación")),
        listOf(preference("Una explicación no te convence. ¿Qué formas de profundizar elegirías?",
            "Buscar evidencia y explicaciones alternativas" to DESCUBRIMIENTO, "Debatir dudas y contraejemplos" to REFLEXIVO,
            "Poner el concepto a prueba en la vida real" to EXPERIENCIAL, "Observar una demostración diferente" to OBSERVACIONAL),
            preference("Ante un tema difícil, ¿qué combinación te gustaría probar?",
            "Resolver un caso guiado" to PROBLEMAS, "Conectar las ideas con experiencias previas" to SIGNIFICATIVO,
            "Utilizar diagramas y explicaciones complementarias" to MULTISENSORIAL, "Ensayar una solución y corregirla" to ACTIVO)),
        listOf(challenge("Un procedimiento falla después de cambiar dos variables a la vez. ¿Qué prueba permite identificar cuál causó el fallo?", ACTIVO, 1,
            "Cambiar ambas de nuevo", "Cambiar una variable por vez y comparar", "Repetir el fallo sin cambios", "Eliminar todas las mediciones"),
            challenge("Una técnica de estudio te resulta cómoda pero no recuerdas el contenido al día siguiente. ¿Qué prueba ofrece mejor evidencia de una alternativa?", ACTIVO, 2,
            "Elegir la técnica más popular", "Medir cuánto te gusta cada técnica", "Comparar el recuerdo posterior con ambas técnicas", "Contar cuántas páginas leíste"))
    )

    /** Verify persisted local answers against the bundled key, not only the category text. */
    fun containsAnswer(answer: DiagnosticAnswerRecord): Boolean {
        val item = (bank.getOrNull(answer.stepIndex).orEmpty() + matureBank.getOrNull(answer.stepIndex).orEmpty())
            .firstOrNull { it.question == answer.questionText } ?: return false
        val texts = answer.selectedOptionText.split(DiagnosticSelections.SEPARATOR)
        val indices = texts.map { item.options.indexOf(it) }
        if (indices.any { it < 0 } || indices.distinct().size != indices.size ||
            indices.size !in 1..DiagnosticSelections.MAX) return false
        if (item.correct != null && indices.size != 1) return false
        return answer.categoryLabel == (if (item.correct == null) "Preferencia cotidiana" else "Reto práctico") &&
            answer.approachTag == indices.joinToString(DiagnosticSelections.SEPARATOR) { item.approaches[it].key } &&
            answer.solvedCorrectly == (item.correct == null || item.correct == indices.single())
    }

    fun select(
        age: Long,
        grade: String,
        decision: DiagnosticStepDecision,
        answers: List<DiagnosticAnswerRecord>,
        excludedQuestions: List<String>
    ): DiagnosticQuestion? {
        if (decision.shouldFinalize) return null
        val excluded = (excludedQuestions + answers.map { it.questionText }).toSet()
        // Older learners receive the second context first; no assumed subject or career.
        val older = age >= 16 || grade.lowercase() in setOf("decimo", "undecimo", "universidad", "universitario", "posgrado", "tecnico", "tecnologo")
        val items = (if (older) matureBank else bank).getOrNull(decision.nextStepIndex) ?: return null
        val ordered = items
        val available = ordered.filter { it.question !in excluded }
        // Preference follow-ups explore options not selected in earlier situations.
        // Age-appropriate context remains the tie-breaker.
        val selectedPreferences = answers.filter { it.categoryLabel == "Preferencia cotidiana" }
            .flatMap { DiagnosticSelections.tags(it.approachTag) }.toSet()
        val item = available.maxByOrNull { candidate ->
            if (candidate.correct == null) candidate.approaches.count { it.key !in selectedPreferences } else 0
        } ?: return null
        // Stable ordering for a displayed item and no always-correct letter.
        val shift = (decision.nextStepIndex + if (older) 1 else 0) % item.options.size
        val options = item.options.indices.map { index ->
            val original = (index + shift) % item.options.size
            DiagnosticOption(
                id = "local_${decision.nextStepIndex}_${index}",
                text = item.options[original],
                approachTag = item.approaches[original].key,
                correctForMiniTask = item.correct == null || original == item.correct
            )
        }
        return DiagnosticQuestion(
            stepIndex = decision.nextStepIndex,
            totalSteps = decision.adaptiveEstimatedTotal,
            categoryLabel = if (item.correct == null) "Preferencia cotidiana" else "Reto práctico",
            questionText = item.question,
            scenarioContext = "",
            liveInsightBanner = "Cada reto cuenta. Vamos a tu ritmo.",
            options = options
        )
    }
}
