package com.example.data.ai

/** Offline formative assessments. No official grades, Koins or political profiling. */
internal object KnowledgePractice {
    data class Exercise(val conceptId: String, val prompt: String, val options: List<String>, val correct: Int, val feedback: String) {
        init { require(options.size in 3..4 && options.distinct().size == options.size && correct in options.indices) }
        fun isCorrect(choice: Int) = choice == correct
    }
    data class Route(val id: String, val title: String, val steps: List<String>)
    data class Result(val correct: Int, val total: Int, val reviewIds: List<String>)
    private fun e(id: String, prompt: String, options: String, correct: Int, feedback: String) =
        Exercise(id, prompt, options.split("|"), correct, feedback)

    val exercises = listOf(
        e("math-place", "¿Cuánto vale el 6 en 642?", "6|60|600", 2, "Está en la posición de centenas."),
        e("math-area", "Área de un rectángulo de 4 m por 3 m:", "7 m²|12 m²|14 m²", 1, "Multiplica las dos longitudes."),
        e("math-equation", "Si 2x + 4 = 10, ¿cuánto vale x?", "3|5|7", 0, "Resta 4 a ambos lados y divide por 2."),
        e("math-derivative", "¿Cuál es la derivada de x²?", "x|2|2x", 2, "Aplica la regla de potencia."),
        e("uni-integral", "Integral de 2x entre 0 y 2:", "2|4|8", 1, "Evalúa x² en los extremos y resta."),
        e("science-cell", "¿Qué distingue a una célula procariota?", "No tiene membrana celular|No tiene núcleo delimitado por membrana|Siempre es multicelular", 1, "El material genético no está dentro de un núcleo membranoso."),
        e("science-force", "Fuerza neta sobre 3 kg que aceleran a 2 m/s²:", "6 N|5 N|1,5 N", 0, "La segunda ley de Newton relaciona fuerza neta, masa y aceleración."),
        e("career-medicine", "¿Qué proceso ilustra la homeostasis?", "El aumento indefinido de temperatura|La ausencia de regulación|La regulación de la temperatura corporal", 2, "La homeostasis regula variables internas."),
        e("career-nursing", "¿Qué práctica reduce errores de identificación?", "Verificar identidad según protocolo|Confiar solo en la habitación|Omitir comprobaciones cuando hay prisa", 0, "Los sistemas de identificación reducen daños evitables."),
        e("career-industrial", "Dos estaciones en serie procesan 8 y 5 unidades por hora. ¿Qué limita el flujo?", "8|13|5", 2, "La capacidad menor restringe el flujo sostenido."),
        e("career-electrical", "Circuito teórico: 12 V y 6 ohmios. Corriente:", "2 A|6 A|72 A", 0, "I = V/R. Es un cálculo, no una instrucción de manipulación eléctrica."),
        e("uni-complexity", "Recorrer una lista de n elementos una sola vez suele ser:", "O(n²)|O(n)|O(1) siempre", 1, "El trabajo crece proporcionalmente al número de elementos."),
        e("career-admin", "¿Qué permite verificar el cumplimiento de una meta?", "Un rumor|Una opinión sin datos|Un indicador relevante", 2, "Los indicadores permiten contrastar avances con objetivos."),
        e("life-budget", "Ingresos de 800.000 y gastos de 650.000. Saldo:", "150.000|1.450.000|650.000", 0, "Resta gastos de ingresos."),
        e("life-business", "Costos fijos 60.000 y margen unitario 3.000. Equilibrio:", "10 unidades|20 unidades|30 unidades", 1, "Divide los costos fijos por el margen unitario."),
        e("uni-accounting", "Activos 120 y pasivos 50. Patrimonio:", "170|50|70", 2, "Patrimonio = activo menos pasivo."),
        e("life-phishing", "Un mensaje pide tu clave bancaria en un enlace. ¿Qué haces?", "Verificar en el canal oficial independiente|Responder con tu clave|Reenviar el enlace", 0, "No compartas credenciales; verifica por un canal oficial."),
        e("career-architecture", "¿Qué acción reduce una barrera de acceso?", "Exigir que todos usen escaleras|Diseñar una entrada accesible|Ocultar las señales", 1, "La accesibilidad favorece la participación."),
        e("civic-equality", "¿Qué busca la igualdad material?", "Eliminar toda diferencia de opinión|Dar privilegios por afinidad partidista|Reducir barreras reales al ejercicio de derechos", 2, "La igualdad real considera obstáculos y medidas justificadas para superarlos."),
        e("civic-policy", "¿Qué permite comparar dos programas sociales?", "Medir resultados, costos e impacto en distintos grupos|Elegir por el partido que los propone|Ignorar efectos negativos", 0, "La evaluación compara evidencia, alternativas y efectos distributivos."),
        e("civic-budget", "¿Qué información ayuda a debatir una inversión pública?", "Solo su eslogan|Costo, necesidad, beneficiarios y resultados esperados|La popularidad del funcionario", 1, "El análisis presupuestal requiere información verificable y prioridades explícitas."),
        e("civic-pluralism", "Ante dos propuestas políticas diferentes, ¿qué práctica favorece la deliberación?", "Descalificar a la otra persona|Prohibir toda discrepancia|Comparar argumentos y evidencia con respeto", 2, "La discrepancia legítima no debe penalizarse."),
        e("career-education", "¿Para qué sirve la evaluación formativa?", "Adaptar la enseñanza con evidencia|Castigar errores|Asignar etiquetas permanentes", 0, "La retroalimentación orienta la siguiente práctica."),
        e("english-simple", "Elige la forma correcta: She ___ every day.", "read|reads|reading", 1, "En presente simple afirmativo, con she se usa reads."),
        e("language-argument", "¿Qué apoya mejor una tesis?", "Un insulto|Repetirla muchas veces|Razones y evidencia pertinente", 2, "La argumentación requiere razones, no ataques.")
    )
    val routes = listOf(
        Route("school-math", "Matemáticas: fundamentos a cálculo", listOf("math-place","math-area","math-equation","math-derivative","uni-integral")),
        Route("health", "Ciencias y fundamentos de salud", listOf("science-cell","career-medicine","career-nursing")),
        Route("engineering", "Ingenierías: física y sistemas", listOf("science-force","career-electrical","career-industrial","uni-complexity")),
        Route("business", "Administración, contabilidad y emprendimiento", listOf("career-admin","life-budget","uni-accounting","life-business")),
        Route("citizenship", "Política, derechos y bienestar colectivo", listOf("civic-equality","career-architecture","civic-budget","civic-policy","civic-pluralism")),
        Route("life-digital", "Vida práctica y seguridad digital", listOf("life-budget","life-phishing")),
        Route("education", "Lenguaje, pedagogía e inglés", listOf("language-argument","career-education","english-simple"))
    )
    private val byId = exercises.associateBy { it.conceptId }
    fun exercise(id: String): Exercise? = byId[id]

    /** Evaluate only a fully answered route. Missing answers are not failures. */
    fun evaluate(route: Route, answers: Map<String, Int>): Result? {
        if (route !in routes || answers.keys != route.steps.toSet()) return null
        val items = route.steps.map { byId[it] ?: return null }
        if (items.any { answers.getValue(it.conceptId) !in it.options.indices }) return null
        val review = items.filterNot { it.isCorrect(answers.getValue(it.conceptId)) }.map { it.conceptId }
        return Result(items.size - review.size, items.size, review)
    }
}
