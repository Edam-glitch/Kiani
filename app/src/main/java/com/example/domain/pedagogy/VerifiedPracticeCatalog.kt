package com.example.domain.pedagogy

import java.math.BigDecimal
import java.text.Normalizer
import java.util.Locale

internal interface CheckedPracticeExercise {
    val prompt: String
    val explanation: String
    fun evaluate(answer: String): MathAnswer
}

// Preserve unfinished signs and decimal separators while typing, never arbitrary clipboard text.
private val numericDraftPattern = Regex("-?[0-9]{0,7}([.,][0-9]{0,2})?")

internal fun safeNumericDraft(value: String): String =
    value.takeIf { numericDraftPattern.matches(it) }.orEmpty()

internal fun checkNumericAnswer(answer: String, expected: BigDecimal): MathAnswer {
    val input = answer.trim()
    if (!Regex("-?[0-9]{1,7}(?:[.,][0-9]{1,2})?").matches(input)) return MathAnswer.INVALID
    val parsed = input.replace(',', '.').toBigDecimalOrNull() ?: return MathAnswer.INVALID
    return if (parsed.compareTo(expected) == 0) MathAnswer.CORRECT else MathAnswer.INCORRECT
}

internal data class LinearEquationExercise(
    val coefficient: Int,
    val offset: Int,
    val target: Int
) : CheckedPracticeExercise {
    init {
        require(coefficient in 1..100 && offset in -100..100 && target in -1000..1000)
        require((target - offset) % coefficient == 0)
    }

    private val difference = target - offset
    private val solution = difference / coefficient
    private val sign = if (offset >= 0) "+" else "−"
    private val isolate = if (offset >= 0) "Resta $offset" else "Suma ${-offset}"
    override val prompt = "¿Cuánto vale x en ${coefficient}x $sign ${kotlin.math.abs(offset)} = $target?"
    override val explanation = "$isolate en ambos lados. Queda ${coefficient}x = $difference. Divide ambos lados entre $coefficient y obtienes x = $solution."

    override fun evaluate(answer: String) = checkNumericAnswer(answer, BigDecimal.valueOf(solution.toLong()))
}

// Input is lowercase, accent-free and space-delimited. Check each clause independently
// so a refusal cannot mask a later proposal to disregard someone else's rights.
internal enum class FirstAidFocus(val prompt: String, val example: String) {
    DISTANCE("Mantén una distancia segura. ¿Cómo evitarías exponerte al peligro?",
        "En este ejemplo hay cables caídos. Ana se mantiene lejos de los cables y de la zona peligrosa mientras pide ayuda."),
    CALL("Desde un lugar seguro, ¿a qué servicio avisarías de inmediato?",
        "Ana llama al servicio local de emergencias desde una zona segura y sigue las instrucciones del operador."),
    LOCATION("¿Cómo explicarías dónde ocurrió el accidente? Usa un lugar inventado.",
        "En este caso ficticio, Ana indica que ocurrió frente a la entrada norte del parque de las Nubes, junto al quiosco azul."),
    HAZARD("¿Qué riesgo comunicarías a emergencias sin acercarte a la escena?",
        "Desde una distancia segura, Ana informa que hay cables caídos cerca de una persona herida. No se acerca para comprobar si tienen corriente.")
}

private const val emergencyService = """(?:(?:servicio|numero) (?:local )?de )?emergencias?"""
private const val emergencyAction = """(?:llam|avis|alert|contact|inform|activ)(?:o|ar|aria|are)"""
private val emergencyReport = Regex(
    """\b(?:$emergencyAction(?: de inmediato)?|(?:daria|indicaria|comunicaria) la (?:ubicacion|direccion)) """ +
        """(?:(?:a|al|el|con el|con) )?$emergencyService\b"""
)

private val firstAidCorrections = mapOf(
    Regex("""\b(?:no mantendria|sin mantener distancia|no guardaria distancia|(?<!no )(?<!nunca )(?<!jamas )(?:entraria en la zona peligrosa|me acercaria (?:al (?:peligro|cable|fuego)|a la (?:escena|zona peligrosa))))\b""") to FirstAidFocus.DISTANCE.prompt,
    Regex("""\b(?:(?:no|nunca|jamas) (?:$emergencyAction|pediria ayuda|pedir ayuda|pido ayuda|daria la ubicacion a emergencias)|sin (?:llamar|avisar|pedir ayuda))\b""") to FirstAidFocus.CALL.prompt,
    Regex("""\bno (?:daria|indicaria) la ubicacion\b""") to FirstAidFocus.LOCATION.prompt,
    Regex("""\bno (?:indicaria|describiria|mencionaria) el (?:riesgo|peligro)\b""") to FirstAidFocus.HAZARD.prompt
)

internal enum class CitizenshipFocus(val prompt: String, val example: String, val correction: String = prompt) {
    LISTEN("¿Cómo escucharías a cada persona antes de responder? Resume lo que preocupa a cada una.",
        "En una reunión vecinal, Ana escucha a quienes quieren ensayar música y a quienes necesitan descansar. Resume ambas necesidades y pregunta si entendió bien.",
        "Antes de decidir, ¿cómo escucharías a las dos partes y comprobarías que entendiste sus razones?"),
    RIGHTS("¿Qué derechos debes respetar aunque no compartas la opinión de la otra persona?",
        "Aunque sean mayoría, quienes quieren ensayar dejan que los demás expliquen cómo les afecta el ruido y respetan su derecho a participar.",
        "Revisa cómo protegerías los derechos de ambas partes. ¿Qué cambiarías para que el acuerdo los respete?"),
    AGREEMENT("Propón un acuerdo concreto. ¿Qué podría hacer cada parte para resolver el desacuerdo de forma pacífica?",
        "El grupo propone ensayar en el salón comunal por la tarde. Los vecinos acuerdan probar el horario una semana y revisar juntos si funciona.")
}

private val citizenshipCorrections = mapOf(
    Regex("""\b(?:no|nunca|jamas|sin) (?:respetar|respeto|respetaria|respetare|respetamos) (?:los |sus |el |su )?derechos?\b""" +
        """|(?<!no )(?<!sin )(?<!nunca )(?<!jamas )(?<!evito )(?<!evitaria )(?<!no debemos )(?<!no se debe )\b(?:ignorar|ignoraria|ignoro|ignorare|ignorando|vulnerar|vulneraria|violar|violaria) (?:los |sus |el |su )?derechos?\b""") to
        CitizenshipFocus.RIGHTS.correction,
    Regex("""\b(?:no|nunca|jamas|sin) (?:escuchar|escucharia|escucho|escuchare)\b""") to
        CitizenshipFocus.LISTEN.correction
)

private const val NAME_CODE = "¿Qué dato protegerías? Basta con nombrarlo, sin escribir su valor."
private const val KEEP_CODE_PRIVATE = "Mantén el código en privado, incluso si alguien dice ser de soporte. ¿Cómo rechazarías la solicitud?"
private const val VERIFY_SEPARATELY = "Abre tú mismo la aplicación o el sitio oficial sin seguir enlaces del mensaje. ¿Cómo comprobarías allí la solicitud?"

/**
 * A small, reviewed rubric for an open explanation. It stays on-device and
 * checks explicit key ideas only; it never claims semantic or psychological analysis.
 */
internal class ReviewedOpenResponse(
    override val prompt: String,
    override val explanation: String,
    private val requiredConcepts: List<Set<String>>,
    private val contradictions: Set<String> = emptySet(),
    private val sharesCode: Regex? = null,
    private val conceptHints: List<String> = emptyList(),
    private val conceptPatterns: Map<Int, Regex> = emptyMap(),
    private val contradictionHints: Map<Regex, String> = emptyMap()
) : CheckedPracticeExercise {
    init {
        require(conceptPatterns.keys.all { it in requiredConcepts.indices })
        require(conceptHints.isEmpty() || conceptHints.size == requiredConcepts.size)
        require(requiredConcepts.isNotEmpty() && requiredConcepts.all { it.isNotEmpty() })
    }

    companion object {
        const val MAX_LENGTH = 240
    }

    val correctionHint: String
        get() = if (sharesCode != null)
            "Explica tu decisión con palabras. Elimina números, códigos y datos personales."
        else
            "Escribe entre 6 y $MAX_LENGTH caracteres. Elimina correos, teléfonos y otros datos personales."

    private fun normalized(value: String): String =
        Normalizer.normalize(value.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            // Keep decimal parts together so neither side can satisfy an integer clue.
            .replace(Regex("(?<=[0-9])[.,](?=[0-9])"), "d")
            .replace(Regex("[^a-z0-9]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun containsPrivateData(answer: String): Boolean =
        (sharesCode != null && answer.any { it.isDigit() }) ||
            Regex("[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}").containsMatchIn(answer.lowercase()) ||
            Regex("""(?:\p{Nd}[ ().-]*){7}""").containsMatchIn(answer)

    override fun evaluate(answer: String): MathAnswer {
        if (answer.length > MAX_LENGTH || answer.trim().length < 6 || containsPrivateData(answer)) return MathAnswer.INVALID
        val clean = " ${normalized(answer)} "
        if (contradictionHints.keys.any { it.containsMatchIn(clean) }) return MathAnswer.INCORRECT
        if (sharesCode?.containsMatchIn(clean) == true) return MathAnswer.INCORRECT
        if (contradictions.any { " ${normalized(it)} " in clean }) return MathAnswer.INCORRECT
        return if (requiredConcepts.indices.all { matchesConcept(clean, it) }) MathAnswer.CORRECT else MathAnswer.INCORRECT
    }

    private fun matchesConcept(clean: String, index: Int) =
        conceptPatterns[index]?.containsMatchIn(clean) == true || requiredConcepts[index].any { " ${normalized(it)} " in clean }

    private fun firstMissingAfterPartialMatch(clean: String): Int? {
        if (requiredConcepts.indices.none { matchesConcept(clean, it) }) return null
        return requiredConcepts.indices.firstOrNull { !matchesConcept(clean, it) }
    }

    fun firstAidFocus(answer: String): FirstAidFocus? {
        val hint = partialHint(answer) ?: return null
        return FirstAidFocus.entries.firstOrNull { it.prompt == hint }
    }

    fun citizenshipFocus(answer: String): CitizenshipFocus? {
        val hint = partialHint(answer) ?: return null
        return CitizenshipFocus.entries.firstOrNull { it.prompt == hint || it.correction == hint }
    }

    fun problemFocus(answer: String): ProblemFocus? {
        val hint = partialHint(answer) ?: return null
        return ProblemFocus.entries.firstOrNull { it.prompt == hint }
    }

    fun safetyFocus(answer: String): SafetyFocus? = when (partialHint(answer)) {
        KEEP_CODE_PRIVATE, NAME_CODE -> SafetyFocus.PRIVACY
        VERIFY_SEPARATELY -> SafetyFocus.CHANNEL
        else -> null
    }

    fun savingsFocus(answer: String): SavingsFocus? {
        if (evaluate(answer) != MathAnswer.INCORRECT) return null
        return when (firstMissingAfterPartialMatch(" ${normalized(answer)} ")) {
            0 -> SavingsFocus.GOAL
            1 -> SavingsFocus.DEADLINE
            2 -> SavingsFocus.CONTRIBUTION
            3 -> SavingsFocus.REVIEW
            else -> null
        }
    }

    fun budgetFocus(answer: String): BudgetFocus? {
        if (evaluate(answer) != MathAnswer.INCORRECT) return null
        return when (firstMissingAfterPartialMatch(" ${normalized(answer)} ")) {
            0 -> BudgetFocus.EXPENSES
            1 -> BudgetFocus.INCOME
            2 -> BudgetFocus.BALANCE
            else -> null
        }
    }

    fun waterFocus(answer: String): WaterFocus? {
        if (evaluate(answer) != MathAnswer.INCORRECT) return null
        val clean = " ${normalized(answer)} "
        if (contradictionHints.keys.any { it.containsMatchIn(clean) }) return WaterFocus.CHANGE
        return when (firstMissingAfterPartialMatch(clean)) {
            0 -> WaterFocus.VAPOR
            1 -> WaterFocus.DROPS
            2 -> WaterFocus.COOLING
            else -> null
        }
    }

    fun readingFocus(answer: String): ReadingFocus? {
        if (evaluate(answer) != MathAnswer.INCORRECT) return null
        return when (firstMissingAfterPartialMatch(" ${normalized(answer)} ")) {
            0 -> ReadingFocus.EVIDENCE
            1 -> ReadingFocus.ASSUMPTION
            else -> null
        }
    }

    // Session state stores only a position in this exercise's authored hints.
    private val hintOptions = (conceptHints + contradictionHints.values +
        if (sharesCode != null) listOf(KEEP_CODE_PRIVATE, VERIFY_SEPARATELY) else emptyList()).distinct()

    fun partialHintIndex(answer: String): Int =
        partialHint(answer)?.let { hintOptions.indexOf(it) } ?: -1

    fun hintAt(index: Int): String? = hintOptions.getOrNull(index)

    fun partialHint(answer: String): String? {
        if (conceptHints.isEmpty() || evaluate(answer) != MathAnswer.INCORRECT) return null
        val clean = " ${normalized(answer)} "
        if (sharesCode?.containsMatchIn(clean) == true) return KEEP_CODE_PRIVATE
        if (sharesCode != null && contradictions.any { " ${normalized(it)} " in clean }) return VERIFY_SEPARATELY
        contradictionHints.entries.firstOrNull { it.key.containsMatchIn(clean) }?.let { return it.value }
        // Guide one step at a time, but keep the full example for unrelated answers.
        val missing = firstMissingAfterPartialMatch(clean)
        return missing?.let { conceptHints[it] }
    }
}

internal data class PracticeOption(val id: String, val text: String)

internal class ChoicePracticeExercise(
    override val prompt: String,
    override val explanation: String,
    val options: List<PracticeOption>,
    private val answerId: String
) : CheckedPracticeExercise {
    init {
        require(options.map { it.id }.distinct().size == options.size && options.any { it.id == answerId })
    }

    override fun evaluate(answer: String) = when {
        answer == answerId -> MathAnswer.CORRECT
        options.any { it.id == answer } -> MathAnswer.INCORRECT
        else -> MathAnswer.INVALID
    }
}

internal enum class PracticeCourse(
    val id: String,
    val title: String,
    val subject: String,
    val objective: String,
    val rule: String,
    val exampleExplanation: String,
    val reinforcement: String
) {
    PERCENTAGE("percent", "Porcentajes", "Matemáticas", VerifiedMathTutor.OBJECTIVE, VerifiedMathTutor.RULE,
        VerifiedMathTutor.example.explanation, "Refuerza el cálculo del porcentaje antes de pasar a un descuento."),
    EQUATIONS("equations", "Ecuaciones", "Matemáticas",
        "Despeja la incógnita sin romper la igualdad.",
        "Aplica la misma operación en ambos miembros. Elimina la suma o resta y luego divide por el coeficiente.",
        LinearEquationExercise(2, 3, 11).explanation, "Practica el despeje con números positivos antes de trabajar con negativos."),
    READING("reading", "Comprensión lectora", "Lengua Castellana",
        "Distingue una inferencia respaldada de una suposición.",
        "Una inferencia conecta pistas explícitas del texto. Descarta conclusiones que agregan hechos sin respaldo.",
        "En «Vera cerró la ventana porque entraba lluvia», la frase «porque entraba lluvia» respalda el motivo del cierre.",
        "Busca primero la frase exacta que sostiene tu conclusión."),
    WATER("water", "Ciclo del agua", "Ciencias Naturales",
        "Distingue evaporación, condensación y precipitación.",
        "La evaporación pasa de líquido a vapor. La condensación pasa de vapor a líquido. La precipitación ocurre cuando el agua cae desde la atmósfera.",
        "En un vaso frío se forman gotas por fuera cuando el vapor del aire se condensa al tocar la superficie fría.",
        "Identifica primero el estado del agua antes y después del cambio."),
    BUDGET("budget", "Presupuesto personal", "Finanzas para la vida",
        "Distingue ingresos, gastos y saldo disponible antes de tomar una decisión de compra.",
        "Saldo disponible = ingresos − gastos. Un presupuesto registra primero lo que entra y lo que sale; no cuenta crédito como ingreso.",
        "Si recibes 100 y tus gastos necesarios suman 70, quedan 30 para ahorro u otros gastos sin endeudarte.",
        "Anota por separado ingresos y gastos; después resta para comprobar el saldo."),
    SAVINGS("savings", "Ahorro con una meta", "Finanzas para la vida",
        "Construye una meta de ahorro posible a partir de un saldo real y un plazo.",
        "Ahorro posible = saldo disponible que decides reservar. Define una meta, un monto y un plazo; registra avances y ajusta el plan si cambian los ingresos o gastos. No cuentes crédito como ahorro ni supongas rendimientos.",
        "Si una meta cuesta 120 y puedes reservar 20 por semana, necesitas 6 semanas si mantienes ese aporte sin descuidar gastos necesarios.",
        "Empieza con una meta concreta, calcula un aporte posible y revisa el avance sin compartir datos financieros reales."),
    DIGITAL_SAFETY("digital_safety", "Seguridad digital", "Conocimientos para la vida",
        "Reconoce decisiones básicas que protegen cuentas y datos personales.",
        "No compartas contraseñas ni códigos de verificación. Ante un enlace inesperado, abre por tu cuenta la aplicación o el sitio oficial antes de actuar.",
        "Si un mensaje pide un código urgente, no lo envíes: entra directamente al servicio oficial y revisa la actividad de la cuenta.",
        "Pausa antes de responder, verifica el canal oficial y pide ayuda a una persona de confianza si algo parece extraño."),
    CITIZENSHIP("citizenship", "Ciudadanía y convivencia", "Conocimientos para la vida",
        "Relaciona derechos, deberes y participación respetuosa en situaciones cotidianas.",
        "La Constitución colombiana reconoce la educación como derecho (art. 67) y pide respetar los derechos ajenos y no abusar de los propios (art. 95). Las peticiones a las autoridades deben ser respetuosas (art. 23).",
        "Ante un desacuerdo comunitario, escucha, verifica los hechos, respeta los derechos de las demás personas y propone una solución por canales pacíficos.",
        "Distingue el derecho implicado, el deber de respeto y una acción pacífica posible."),
    FIRST_AID("first_aid", "Primeros auxilios: respuesta segura", "Conocimientos para la vida",
        "Reconoce cómo protegerse, activar ayuda y evitar agravar una emergencia.",
        "Primero verifica si la escena es segura. Activa el sistema local de emergencias y sigue sus instrucciones. Da atención solo dentro de tu nivel de formación; no muevas a una persona con posible lesión de cabeza, cuello o espalda salvo peligro inmediato o indicación de personal capacitado.",
        "Ante humo, cables, tránsito u otro peligro, mantén distancia, describe la ubicación y el riesgo al servicio de emergencias y facilita la llegada de ayuda.",
        "Seguridad de la escena, aviso temprano, información clara y acciones acordes con la formación."),
    PROBLEM_SOLVING("problem_solving", "Resolución de problemas cotidianos", "Conocimientos para la vida",
        "Comprende una situación, formula el problema, planifica una opción y revisa el resultado.",
        "Separa hechos de suposiciones, aclara la meta y las restricciones, compara opciones seguras y posibles, ejecuta un paso y comprueba si acercó a la meta. Si no funciona, ajusta el plan.",
        "Si una ruta está cerrada, confirma la restricción, compara alternativas por seguridad y tiempo, elige una y revisa el trayecto mientras avanzas.",
        "Explora, formula, planifica, ejecuta y revisa antes de ajustar.");

    fun progressScope(uid: String): String = if (this == PERCENTAGE) uid else "$uid:$id"

    fun first(reviewLevel: Int?): CheckedPracticeExercise = when (this) {
        PERCENTAGE -> VerifiedMathTutor.firstExercise(reviewLevel)
        EQUATIONS -> when (reviewLevel) {
            0 -> LinearEquationExercise(3, 2, 14)
            1 -> LinearEquationExercise(4, -3, 13)
            2 -> LinearEquationExercise(2, 1, -5)
            else -> LinearEquationExercise(2, 4, 16)
        }
        READING -> reading[(reviewLevel?.takeIf { it in 0..2 } ?: -1) + 1]
        WATER -> water[(reviewLevel?.takeIf { it in 0..2 } ?: -1) + 1]
        BUDGET -> budget[(reviewLevel?.takeIf { it in 0..2 } ?: -1) + 1]
        SAVINGS -> savings[(reviewLevel?.takeIf { it in 0..2 } ?: -1) + 1]
        DIGITAL_SAFETY -> digitalSafety[(reviewLevel?.takeIf { it in 0..2 } ?: -1) + 1]
        CITIZENSHIP -> citizenship[(reviewLevel?.takeIf { it in 0..2 } ?: -1) + 1]
        FIRST_AID -> firstAid[(reviewLevel?.takeIf { it in 0..2 } ?: -1) + 1]
        PROBLEM_SOLVING -> problemSolving[(reviewLevel?.takeIf { it in 0..2 } ?: -1) + 1]
    }

    private fun equationOperation(): Regex {
        val amount = "(?:[1-9][0-9]*|uno|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez)"
        val sides = "(?:ambos lados|los dos lados|cada lado|ambos miembros|los dos miembros)"
        val addOrSubtract = "(?:sumo|resto|sumamos|restamos|sumar|restar) $amount (?:a|en|de) $sides"
        val scale = "(?:multiplico $sides por|divido $sides entre) $amount"
        return Regex(" (?<!no )(?:$addOrSubtract|$scale|(?<!valiendo )lo mismo) ")
    }

    fun openResponse(): ReviewedOpenResponse = when (this) {
        PERCENTAGE -> ReviewedOpenResponse(
            "Explica con tus palabras por qué un descuento del 25 % sobre 80 deja un precio final de 60.",
            "El 25 % de 80 es 20. Al restar 20 de 80, el precio final es 60.",
            listOf(setOf("25"), setOf("20"), setOf("60")),
            conceptHints = listOf(
                "¿Qué porcentaje del precio original representa el descuento? Escríbelo junto al cálculo.",
                "Divide el precio original entre cuatro. ¿Cuánto dinero ahorras antes de calcular lo que pagas?",
                "Resta el ahorro al precio original. ¿Cuánto pagas después del descuento?"
            ),
            contradictionHints = mapOf(
                Regex(" (?<!no )(?<!sin )(?:ahorro|ahorras|ahorra|descuento) (?:es |fue )?(?:de )?60 ") to
                    "El ahorro es la cuarta parte del precio original. ¿Qué cantidad representa esa parte?",
                Regex(" (?<!no )(?<!sin )(?:pago|pagas|paga|precio final|quedan?) (?:es |fue |queda )?(?:de |en )?20 ") to
                    "El pago corresponde a las tres cuartas partes del precio. Revisa cuánto queda al restar el ahorro."
            )
        )
        EQUATIONS -> ReviewedOpenResponse(
            "Explica por qué debes hacer la misma operación en ambos lados de una ecuación.",
            "Hacer la misma operación en ambos lados conserva la igualdad o el equilibrio.",
            listOf(
                setOf("ambos lados", "dos lados", "cada lado", "ambos miembros", "dos miembros"),
                setOf("misma operación", "misma cantidad", "mismo número", "por igual"),
                setOf("igualdad", "equilibrio", "siguen siendo iguales", "siguen valiendo lo mismo")
            ),
            conceptPatterns = mapOf(1 to equationOperation()),
            conceptHints = listOf(
                "Imagina una balanza. Si quitas peso de un plato, ¿qué debes hacer en el otro?",
                "Si restas tres a la izquierda, ¿qué operación y qué cantidad necesitas a la derecha?",
                "Piensa en una balanza equilibrada. ¿Qué relación se conserva entre los dos lados?"
            ),
            contradictionHints = mapOf(
                Regex(" no (?:se )?(?:conserva|mantiene) (?:la igualdad|el equilibrio) ") to
                    "Prueba con cinco igual a cinco. Resta dos a cada lado y compara los resultados."
            )
        )
        READING -> ReviewedOpenResponse(
            "Explica qué diferencia una inferencia respaldada de una suposición.",
            "Una inferencia usa pistas o evidencia del texto; una suposición agrega algo sin respaldo.",
            listOf(setOf("pista", "pistas", "evidencia", "evidencias", "texto"), setOf("sin respaldo", "suposicion", "inventa")),
            conceptHints = listOf(
                "¿Qué pista del texto te permite justificar la inferencia? Señala un detalle concreto.",
                "¿Qué sería una suposición? Da un ejemplo de algo que la lectura no permite asegurar."
            )
        )
        WATER -> ReviewedOpenResponse(
            "Explica qué ocurre cuando el vapor del aire forma gotas en una superficie fría.",
            "El vapor se enfría y cambia a agua líquida: ese proceso es condensación.",
            listOf(setOf("vapor"), setOf("liquido", "liquida", "gota", "gotas", "agua"), setOf("fria", "enfria", "condensacion")),
            conceptHints = listOf(
                "¿En qué forma se encuentra el agua del aire antes de tocar la superficie?",
                "¿Qué ves en la superficie después del cambio de estado?",
                "¿Qué cambio de temperatura experimenta el vapor junto a la superficie?"
            ),
            contradictionHints = mapOf(
                Regex(" (?:el vapor (?:no|nunca) (?:se enfria|se condensa|forma gotas)|" +
                    "(?:este proceso|ese proceso|esto) no es condensacion) ") to
                    "Compara el vapor del aire con las gotas. ¿Qué cambio de estado ocurre al enfriarse?"
            )
        )
        BUDGET -> ReviewedOpenResponse(
            "Explica por qué conviene comparar los gastos con los ingresos antes de comprar.",
            "Comparar gastos e ingresos permite conocer el saldo y evitar una deuda que no estaba planeada.",
            listOf(setOf("gasto", "gastos"), setOf("ingreso", "ingresos"), setOf("saldo", "deuda", "endeudar")),
            conceptHints = listOf(
                "¿Qué gastos tendrías que cubrir antes de comprar? Piensa en transporte o alimentación.",
                "¿Qué ingresos recibirías durante ese mismo periodo? Usa un ejemplo inventado.",
                "¿Qué saldo quedaría al restar los gastos de los ingresos? Explica cómo influye en tu decisión."
            )
        )
        SAVINGS -> ReviewedOpenResponse(
            "Explica cómo harías un plan para ahorrar hacia una meta sin usar datos financieros reales.",
            "Definiría una meta y un plazo, calcularía un aporte posible con el saldo disponible y revisaría el avance para ajustar el plan.",
            listOf(setOf("meta"), setOf("plazo", "semana", "semanas", "mes", "meses"), setOf("aporte", "ahorro", "reservar"), setOf("revisar", "revisaria", "ajustar", "ajustarlo", "avance")),
            conceptHints = listOf(
                "¿Cuál es tu meta de ahorro? Imagina una compra concreta.",
                "¿En qué plazo quieres alcanzar la meta? Elige semanas o meses.",
                "¿Qué aporte podrías reservar cada semana después de los gastos esenciales? Usa cifras ficticias.",
                "¿Cómo revisarías el avance y ajustarías el plan si una semana no puedes ahorrar?"
            )
        )
        DIGITAL_SAFETY -> ReviewedOpenResponse(
            "Un mensaje inesperado pide un código de verificación. ¿Qué harías con el código y cómo verificarías la solicitud? No escribas números.",
            "No compartiría el código. Abriría directamente la aplicación o el sitio oficial y pediría ayuda si sigo teniendo dudas.",
            listOf(
                setOf("no compartir", "no compartiría", "no comparto", "no enviar", "no enviaría", "no envío",
                    "no dar", "no daría", "no lo enviaría", "no lo compartiría", "nunca compartiría", "nunca enviaría"),
                setOf("código"),
                setOf("aplicación oficial", "app oficial", "sitio oficial", "página oficial", "canal oficial",
                    "soporte oficial", "web oficial", "pediría ayuda", "pedir ayuda", "pido ayuda")
            ),
            contradictions = setOf("no pediría ayuda", "no pedir ayuda", "no pido ayuda", "no usaría el canal oficial"),
            conceptHints = listOf(
                KEEP_CODE_PRIVATE,
                NAME_CODE,
                VERIFY_SEPARATELY
            ),
            contradictionHints = mapOf(
                Regex("""\b(?:no|nunca) (?:abriria|usaria|consultaria) (?:la |el )?(?:app|aplicacion|sitio|pagina|web) oficial\b""" +
                    """|(?<!no )(?<!nunca )(?<!sin )\b(?:abriria|seguiria|usaria|abrir|seguir) el (?:enlace|link) del mensaje\b""") to VERIFY_SEPARATELY
            ),
            // Match affirmative disclosures separately from a refusal in the same answer.
            sharesCode = Regex(
                """(?<!no )(?<!nunca )(?<!jamas )(?<!no lo )(?<!nunca lo )\b(?:compartiria|comparto|enviaria|envio|daria|doy|mandaria|reenviaria) (?:el |mi |ese )?codigo\b""" +
                    """|(?<!no )(?<!nunca )(?<!jamas )\blo (?:compartiria|comparto|enviaria|envio|daria|doy|mandaria|reenviaria)\b"""
            )
        )
        CITIZENSHIP -> ReviewedOpenResponse(
            "Explica una forma respetuosa de resolver un desacuerdo en tu comunidad.",
            "Escucharía a las otras personas, respetaría sus derechos y propondría una solución pacífica basada en hechos.",
            listOf(setOf("escuchar", "escucharia", "dialogo", "hablar", "hablaría"), setOf("respeto", "respetaria", "derecho", "derechos"), setOf("solucion", "acuerdo", "pacifica")),
            contradictionHints = citizenshipCorrections,
            conceptHints = CitizenshipFocus.entries.map { it.prompt }
        )
        FIRST_AID -> ReviewedOpenResponse(
            "Una persona está herida y la escena sigue siendo peligrosa. ¿Cómo te protegerías, a quién avisarías y qué datos del lugar darías?",
            "Mantendría una distancia segura, activaría el servicio de emergencias y describiría la ubicación y el peligro sin entrar en la escena.",
            listOf(
                setOf("distancia segura", "a distancia", "lugar seguro", "zona segura", "no entrar", "no entraría", "sin entrar", "no me acercaría", "nunca me acercaría", "jamás me acercaría", "sin acercarme"),
                setOf("pediría ayuda", "pedir ayuda", "pido ayuda"),
                setOf("ubicación", "dirección", "lugar del accidente", "dónde estoy", "dónde ocurrió", "dónde estamos"),
                setOf("peligro", "riesgo", "riesgos", "peligros")
            ),
            conceptPatterns = mapOf(1 to emergencyReport),
            conceptHints = FirstAidFocus.entries.map { it.prompt },
            contradictionHints = firstAidCorrections
        )
        PROBLEM_SOLVING -> ReviewedOpenResponse(
            "Explica cómo resolverías un problema cotidiano cuando la primera opción no funciona.",
            "Aclararía el problema y la meta, compararía otras opciones, elegiría un plan seguro y comprobaría el resultado para ajustarlo.",
            listOf(setOf("problema", "meta", "objetivo"), setOf("opcion", "opciones", "plan", "alternativa", "alternativas"), setOf("comprobar", "comprobaría", "revisar", "revisaría", "ajustar", "ajustaría", "resultado")),
            conceptHints = ProblemFocus.entries.map { it.prompt }
        )
    }

    fun next(firstCorrect: Boolean): CheckedPracticeExercise = when (this) {
        PERCENTAGE -> VerifiedMathTutor.nextExercise(firstCorrect)
        EQUATIONS -> if (firstCorrect) LinearEquationExercise(3, 5, -7) else LinearEquationExercise(2, 2, 10)
        READING -> reading[if (firstCorrect) 5 else 4]
        WATER -> water[if (firstCorrect) 5 else 4]
        BUDGET -> budget[if (firstCorrect) 5 else 4]
        SAVINGS -> savings[if (firstCorrect) 5 else 4]
        DIGITAL_SAFETY -> digitalSafety[if (firstCorrect) 5 else 4]
        CITIZENSHIP -> citizenship[if (firstCorrect) 5 else 4]
        FIRST_AID -> firstAid[if (firstCorrect) 5 else 4]
        PROBLEM_SOLVING -> problemSolving[if (firstCorrect) 5 else 4]
    }

    fun opening(strategy: PedagogicalStrategy): MathOpening = if (this == PERCENTAGE) {
        VerifiedMathTutor.opening(strategy)
    } else MathOpening("Aplica esta guía a «$title». ${strategy.instructionDirective}",
        strategy == PedagogicalStrategy.RECUPERACION_ACTIVA || strategy == PedagogicalStrategy.REPETICION_ESPACIADA)
}

private fun choice(prompt: String, explanation: String, correct: Int, vararg answers: String) =
    ChoicePracticeExercise(prompt, explanation, answers.mapIndexed { index, text -> PracticeOption(index.toString(), text) }, correct.toString())

private val reading = listOf(
    choice("«Lucía dejó el impermeable junto a la puerta cuando oyó la lluvia». ¿Qué relación respalda el texto?",
        "El texto relaciona dejar el impermeable listo con el momento en que Lucía oyó llover.", 1,
        "Lucía salió de casa inmediatamente", "Lucía dejó listo el impermeable cuando oyó llover", "Lucía compró el impermeable ese día"),
    choice("«Cerraron el sendero debido a un derrumbe». ¿Qué explica el cierre?",
        "La expresión «debido a» identifica el derrumbe como causa del cierre.", 0,
        "El derrumbe", "Una reparación del sendero", "Una reunión de visitantes"),
    choice("«Tomás trajo una manta porque en la terraza corría viento frío». ¿Qué dato respalda el motivo?",
        "La frase «porque en la terraza corría viento frío» explica directamente la decisión.", 2,
        "La manta era nueva", "Tomás tenía sueño", "En la terraza corría viento frío"),
    choice("«Diana guardó las semillas para sembrarlas cuando volviera la lluvia». ¿Qué intención expresa el texto?",
        "La construcción «para sembrarlas» enuncia lo que Diana planea hacer.", 1,
        "Comprar otras semillas", "Sembrarlas cuando llueva", "Regalar las semillas enseguida"),
    choice("«Mario apagó la luz para ver mejor las estrellas». ¿Por qué apagó la luz?",
        "El propósito aparece después de «para». Mario quería ver mejor las estrellas.", 0,
        "Para ver mejor las estrellas", "Para ahorrar dinero", "Porque se dañó la lámpara"),
    choice("«La biblioteca abrió una sala silenciosa. Esa tarde más personas estudiaron allí». ¿Qué queda sin demostrar?",
        "La secuencia temporal permite formular una hipótesis, pero no demuestra que el silencio fuera la única causa.", 2,
        "Se abrió una sala silenciosa", "Más personas estudiaron allí esa tarde", "El silencio fue la única causa del aumento")
)

private val water = listOf(
    choice("El agua de un charco se convierte en vapor. ¿Qué proceso ocurrió?",
        "En la evaporación el agua líquida pasa al estado gaseoso.", 0, "Evaporación", "Condensación", "Precipitación"),
    choice("Al tocar una superficie fría, el vapor del aire forma gotas. ¿Qué cambió?",
        "El paso de vapor a líquido es condensación.", 1, "El líquido se evaporó", "El vapor se condensó", "El hielo se fundió"),
    choice("Cae lluvia de una nube. ¿Cómo se llama ese proceso?",
        "La precipitación es la caída de agua desde la atmósfera.", 2, "Evaporación", "Infiltración", "Precipitación"),
    choice("Una camiseta húmeda se seca al aire. ¿Adónde pasó parte de su agua?",
        "Parte del agua pasó al aire en forma de vapor.", 1, "A un depósito bajo el suelo", "Al aire como vapor", "Se convirtió en polvo"),
    choice("Una gota líquida de un río pasa al aire como vapor. ¿Qué ocurrió?",
        "El cambio de líquido a vapor vuelve a ser evaporación, sin importar el origen del agua.", 0, "Evaporación", "Condensación", "Precipitación"),
    choice("Tras evaporarse, el vapor de agua forma gotas que luego caen. ¿En qué orden suceden los dos últimos pasos?",
        "Primero se forman gotas por condensación. Después caen por precipitación.", 2,
        "Precipitación y condensación", "Evaporación y congelación", "Condensación y precipitación")
)


private val budget = listOf(
    choice("Recibes 500 y registras gastos por 350. ¿Cuál es tu saldo disponible?",
        "Resta los gastos de los ingresos: 500 − 350 = 150.", 1, "850", "150", "350"),
    choice("¿Cuál dato debe registrarse como ingreso en un presupuesto?",
        "Un ingreso es dinero que realmente entra, como un pago recibido. Un crédito crea una obligación y no es ingreso.", 0,
        "Un pago recibido", "El límite de una tarjeta de crédito", "Una compra pendiente"),
    choice("Si los ingresos son 200 y los gastos necesarios son 160, ¿cuánto queda para ahorro u otros gastos?",
        "El saldo es 200 − 160 = 40.", 2, "360", "160", "40"),
    choice("¿Qué acción permite comprobar un presupuesto antes de comprar?",
        "Sumar los gastos y compararlos con los ingresos muestra si existe saldo suficiente.", 1,
        "Ignorar los gastos pequeños", "Comparar el total de gastos con los ingresos", "Contar el crédito como dinero propio"),
    choice("Ingresan 300 y se gastan 280. ¿Cuál es el saldo?",
        "El saldo disponible es 300 − 280 = 20.", 0, "20", "280", "580"),
    choice("Ingresan 900 y los gastos suman 650. ¿Cuánto queda?",
        "El saldo disponible es 900 − 650 = 250.", 2, "1.550", "650", "250")
)


private val savings = listOf(
    choice("Una meta cuesta 120 y puedes reservar 20 por semana. ¿Cuántas semanas necesitas?",
        "Divide la meta entre el aporte semanal: 120 ÷ 20 = 6 semanas.", 1, "4", "6", "8"),
    choice("¿Cuál es una meta de ahorro concreta?",
        "Una meta concreta indica qué se quiere lograr, cuánto cuesta y para cuándo.", 2,
        "Guardar lo que sobre algún día", "Tener mucho dinero", "Reservar 80 en cuatro semanas para un material"),
    choice("Tu saldo disponible es 50 y decides reservar 15. ¿Cuánto queda para otros gastos?",
        "Resta el aporte de ahorro al saldo disponible: 50 − 15 = 35.", 0, "35", "50", "65"),
    choice("Un gasto necesario reduce el aporte que habías planeado. ¿Qué haces?",
        "Revisa el saldo y ajusta el monto o el plazo sin ocultar el cambio ni recurrir automáticamente a deuda.", 1,
        "Contar crédito como ahorro", "Ajustar el aporte o el plazo", "Inventar un avance"),
    choice("Ahorraste 30 de una meta de 90. ¿Cuánto falta?",
        "Resta el avance a la meta: 90 − 30 = 60.", 2, "30", "90", "60"),
    choice("Una meta es 200 y ya reservaste 80. Si agregas 30, ¿cuánto faltará?",
        "El avance será 110. Entonces faltan 200 − 110 = 90.", 0, "90", "110", "170")
)


private val digitalSafety = listOf(
    choice("Un mensaje inesperado te pide el código que acaba de llegar a tu celular. ¿Qué haces?",
        "Los códigos de verificación son secretos. No los compartas y revisa la cuenta desde la aplicación o el sitio oficial.", 1,
        "Envío el código si el mensaje parece urgente", "No comparto el código y reviso el servicio oficial", "Publico el código para preguntar si es real"),
    choice("Recibes un enlace para «evitar el cierre inmediato» de una cuenta. ¿Cuál es la opción más segura?",
        "No dependas del enlace recibido: abre por tu cuenta la aplicación o escribe la dirección oficial.", 2,
        "Abrir el enlace y escribir la contraseña", "Reenviar el enlace a otras personas", "Abrir directamente la aplicación o el sitio oficial"),
    choice("¿Qué protege mejor dos cuentas diferentes?",
        "Usar contraseñas distintas evita que una filtración abra varias cuentas. La verificación en dos pasos añade otra barrera.", 0,
        "Contraseñas distintas y verificación en dos pasos", "La misma contraseña fácil de recordar", "Guardar la contraseña en un chat público"),
    choice("Una aplicación pide acceso a contactos sin necesitarlo para su función. ¿Qué conviene hacer?",
        "Revisa el permiso y recházalo si no es necesario. Puedes cambiar permisos desde los ajustes del dispositivo.", 1,
        "Aceptar todos los permisos", "Rechazar o revisar el permiso innecesario", "Compartir primero la lista de contactos"),
    choice("Un amigo dice que necesita tu contraseña para ayudarte. ¿Qué respuesta protege tu cuenta?",
        "Una contraseña no se comparte. Si necesitas ayuda, realiza tú mismo los pasos o acude al soporte oficial.", 2,
        "Compartirla y cambiarla después", "Enviarla solo una vez", "No compartirla y usar ayuda oficial"),
    choice("Ves un inicio de sesión que no reconoces. ¿Qué acción es adecuada?",
        "Entra desde el servicio oficial, cambia la contraseña, cierra sesiones desconocidas y revisa las opciones de seguridad.", 0,
        "Entrar por el canal oficial y asegurar la cuenta", "Responder al mensaje con la contraseña", "Ignorarlo siempre")
)


private val citizenship = listOf(
    choice("Según el artículo 95, ¿qué conducta corresponde a un deber ciudadano?",
        "El artículo 95 incluye respetar los derechos ajenos y no abusar de los propios.", 0,
        "Respetar los derechos ajenos", "Imponer siempre la propia opinión", "Ignorar las normas de convivencia"),
    choice("¿Cómo presenta el artículo 67 la educación?",
        "La Constitución la reconoce como derecho de la persona y servicio público con función social.", 2,
        "Como premio por buen comportamiento", "Como actividad reservada a adultos", "Como derecho y servicio público con función social"),
    choice("Dos vecinos discrepan sobre un espacio común. ¿Qué acción favorece la convivencia?",
        "Escuchar, verificar los hechos y buscar una solución pacífica respeta a las personas involucradas.", 1,
        "Difundir rumores", "Escuchar y proponer una solución pacífica", "Amenazar para terminar la discusión"),
    choice("¿Qué caracteriza una petición protegida por el artículo 23?",
        "El artículo 23 reconoce presentar peticiones respetuosas a las autoridades y obtener pronta resolución.", 0,
        "Que sea respetuosa", "Que contenga insultos", "Que obligue a aceptar todo lo solicitado"),
    choice("Antes de compartir una acusación sobre alguien, ¿qué acción es responsable?",
        "Verificar la información evita convertir rumores en daño para otra persona.", 2,
        "Publicarla de inmediato", "Agregar detalles no confirmados", "Verificar los hechos y evitar rumores"),
    choice("Un problema afecta a varias personas del barrio. ¿Qué respuesta es adecuada?",
        "La participación pacífica usa información verificable y canales comunitarios o institucionales.", 1,
        "Dañar bienes para llamar la atención", "Organizar una propuesta pacífica con información verificable", "Excluir a quienes piensan diferente")
)


private val firstAid = listOf(
    choice("Hay una persona herida junto a un cable eléctrico caído. ¿Qué haces primero?",
        "No entres en una escena peligrosa. Mantén distancia y activa el sistema local de emergencias describiendo el riesgo.", 2,
        "Tocar el cable para apartarlo", "Mover de inmediato a la persona", "Mantener distancia y pedir ayuda profesional"),
    choice("Una persona no responde. ¿Cuál es la conducta adecuada para alguien sin entrenamiento?",
        "Activa de inmediato el sistema de emergencias, busca una persona capacitada y sigue las instrucciones del operador.", 0,
        "Pedir ayuda y seguir instrucciones del servicio de emergencias", "Improvisar un procedimiento visto en redes", "Esperar sin avisar a nadie"),
    choice("Tras una caída se sospecha lesión de cabeza, cuello o espalda. ¿Qué debes evitar?",
        "No pidas a la persona que se mueva y evita trasladarla, salvo peligro inmediato o indicación de personal capacitado.", 1,
        "Mantener la escena segura", "Pedirle que camine para probar si está bien", "Activar ayuda profesional"),
    choice("¿Qué información ayuda al servicio de emergencias?",
        "Una ubicación precisa, lo ocurrido, el número de personas y los peligros visibles ayudan a coordinar la respuesta.", 2,
        "Solo el nombre de quien llama", "Una opinión sobre quién tuvo la culpa", "Ubicación, situación, personas y peligros"),
    choice("Mientras llega ayuda, ¿qué acción es apropiada?",
        "Conserva la seguridad, tranquiliza sin hacer promesas y observa cambios para informarlos; actúa solo según tu formación y las indicaciones recibidas.", 0,
        "Mantener seguridad y comunicar cambios", "Dar medicamentos sin saber antecedentes", "Obligar a la persona a levantarse"),
    choice("¿Cuándo debe una persona sin formación realizar un procedimiento?",
        "Solo dentro de su formación y siguiendo indicaciones autorizadas; esta práctica no sustituye un curso certificado.", 1,
        "Cuando lo recuerde de un video", "Cuando esté formada o reciba instrucciones autorizadas", "Siempre que haya curiosidad")
)


private val problemSolving = listOf(
    choice("Una tarea grupal está retrasada. ¿Qué conviene hacer primero?",
        "Primero aclara la meta, qué falta y las restricciones reales antes de repartir acciones.", 1,
        "Empezar cualquier parte sin revisar", "Aclarar la meta, lo pendiente y las restricciones", "Culpar a una persona"),
    choice("Una ruta habitual está cerrada. ¿Cómo eliges otra?",
        "Compara alternativas con información disponible y considera seguridad, tiempo y restricciones.", 2,
        "Elegir la primera sin revisar", "Ignorar el cierre", "Comparar alternativas seguras y posibles"),
    choice("La primera solución no produjo el resultado esperado. ¿Qué sigue?",
        "Revisa la evidencia, identifica qué falló y ajusta el plan; fallar un intento no define la capacidad de una persona.", 0,
        "Revisar el resultado y ajustar el plan", "Repetir exactamente lo mismo siempre", "Abandonar sin revisar"),
    choice("Dos mensajes dan instrucciones diferentes para una actividad. ¿Qué acción ayuda?",
        "Identifica la fuente autorizada y confirma la instrucción antes de actuar.", 1,
        "Combinar ambas al azar", "Verificar la fuente y confirmar la instrucción", "Elegir la más urgente"),
    choice("Tienes varias tareas y tiempo limitado. ¿Cómo construyes un plan?",
        "Ordena por objetivo, fecha y dependencias; divide el trabajo en pasos que puedas revisar.", 2,
        "Hacer solo lo más fácil", "Empezarlas todas a la vez", "Priorizar y dividir en pasos revisables"),
    choice("Después de aplicar un plan, ¿qué demuestra una revisión útil?",
        "Compara el resultado con la meta, reconoce límites y decide si mantener o cambiar el siguiente paso.", 0,
        "Comparar resultado y meta para decidir el ajuste", "Declarar éxito sin comprobar", "Cambiar todo sin mirar evidencia")
)

internal enum class ReadingFocus(val prompt: String) {
    EVIDENCE("Busca dos detalles del relato que apoyen tu conclusión."),
    ASSUMPTION("Identifica qué opción añade información que el relato no confirma.")
}

internal enum class ProblemFocus(val prompt: String, val example: String) {
    GOAL("¿Cuál es tu objetivo? Describe el problema y cómo sabrás que lo resolviste.",
        "La biblioteca está cerrada. La meta de Ana es devolver el libro antes de las seis para evitar una multa."),
    OPTIONS("Compara dos opciones. ¿Cuál puedes poner en práctica con el tiempo y los recursos disponibles?",
        "La biblioteca abre mañana, después del plazo. Ana consulta si el buzón de devoluciones acepta el libro hoy y registra la hora de entrega."),
    REVIEW("¿Cómo comprobarías el resultado? Explica qué cambiarías si el plan falla.",
        "Ana revisa el comprobante del buzón. Si el préstamo sigue activo, contactará con la biblioteca y mostrará el comprobante.")
}

internal enum class SafetyFocus(val prompt: String, val example: String) {
    PRIVACY(KEEP_CODE_PRIVATE,
        "Un supuesto agente pide un código de verificación. Ana cierra el chat sin responder ni enviar el código."),
    CHANNEL(VERIFY_SEPARATELY,
        "Ana ignora el enlace recibido. Abre la aplicación desde su teléfono y consulta el aviso con el soporte oficial.")
}

internal enum class SavingsFocus(val prompt: String, val example: String) {
    GOAL("Imagina una compra. ¿Qué quieres conseguir y cuánto cuesta?",
        "La meta de Ana es reunir 120 pesos para una mochila."),
    DEADLINE("¿En cuántas semanas alcanzarías tu meta? Usa cifras inventadas.",
        "Si Ana reserva 20 pesos por semana, tarda seis semanas en reunir 120 pesos."),
    CONTRIBUTION("¿Cuánto podrías reservar después de cubrir los gastos esenciales? Usa cifras inventadas.",
        "Para reunir 120 pesos en seis semanas, Ana divide 120 entre seis y comprueba si puede reservar 20 pesos cada semana."),
    REVIEW("¿Cómo ajustarías el plan si una semana no pudieras ahorrar?",
        "Tras seis semanas Ana tiene 100 de los 120 pesos previstos. Le faltan 20. Si puede reservarlos la próxima semana, amplía el plazo una semana.")
}

internal enum class BudgetFocus(val prompt: String, val example: String) {
    EXPENSES("En un presupuesto ficticio, ¿qué gastos debes cubrir antes de comprar?",
        "Ana reserva 20 pesos para transporte y 30 para comida. Sus gastos esenciales suman 50 pesos."),
    INCOME("¿Qué ingresos puedes contar esta semana? Usa cifras inventadas.",
        "Ana recibe 80 pesos esta semana y 40 la próxima. Para esta semana cuenta solo los 80 pesos."),
    BALANCE("¿Cómo usarías el saldo para decidir si puedes comprar algo? Usa cifras inventadas.",
        "Ana recibe 80 pesos y necesita 50 para gastos esenciales. Le quedan 30. Si compra un libro de 35, le faltarán 5 pesos.")
}

internal enum class WaterFocus(val prompt: String) {
    VAPOR("¿En qué estado viaja el agua del charco por el aire antes de formar una nube?"),
    DROPS("¿En qué estado está el agua que ya vemos en la nube?"),
    COOLING("¿Qué ocurre con la temperatura del aire húmedo cuando se forman las gotas?"),
    CHANGE("Compara el agua invisible del aire con las gotas de la nube. ¿Qué cambio de estado ocurrió?")
}
