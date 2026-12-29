package com.example.domain.pedagogy

/**
 * The fifteen current rector approaches are presentation/practice routes, not
 * personality types. Existing persisted strategy keys remain unchanged.
 * Availability describes real resources supplied by this native teacher.
 */
internal enum class KaleMethod(
    val key: String,
    val label: String,
    val strategy: PedagogicalStrategy,
    val recallFirst: Boolean = false,
    val splitExample: Boolean = false,
    val draft: Boolean = false
) {
    EXPERIENCIAL("experiencial", "Experiencial", PedagogicalStrategy.KOLB_EXPERIENCIAL),
    VISUAL("visual", "Visual", PedagogicalStrategy.COGNITIVISMO),
    LECTURA_ESCRITURA("lectura_escritura", "Lectura y escritura", PedagogicalStrategy.METACOGNICION, draft = true),
    AUDITIVO("auditivo", "Auditivo", PedagogicalStrategy.CARGA_COGNITIVA),
    NARRATIVO_MANGA("narrativo_manga", "Narrativo / manga", PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO),
    GAMIFICACION("gamificacion", "Gamificación", PedagogicalStrategy.GAMIFICACION),
    PROBLEMAS("problemas", "Basado en problemas", PedagogicalStrategy.APRENDIZAJE_PROBLEMAS, recallFirst = true),
    PROYECTOS("proyectos", "Basado en proyectos", PedagogicalStrategy.APRENDIZAJE_PROYECTOS, draft = true),
    SOCRATICO("socratico", "Socrático", PedagogicalStrategy.METODO_SOCRATICO, recallFirst = true, draft = true),
    DESCUBRIMIENTO("descubrimiento", "Descubrimiento", PedagogicalStrategy.CONSTRUCTIVISMO, recallFirst = true),
    MICROAPRENDIZAJE("microaprendizaje", "Microaprendizaje", PedagogicalStrategy.CARGA_COGNITIVA, splitExample = true),
    COLABORATIVO("colaborativo", "Colaborativo presencial", PedagogicalStrategy.VYGOTSKY_SOCIOCULTURAL, draft = true),
    RECUPERACION("recuperacion_activa", "Práctica de recuperación", PedagogicalStrategy.RECUPERACION_ACTIVA, recallFirst = true),
    ESPACIADA("repeticion_espaciada", "Repetición espaciada", PedagogicalStrategy.REPETICION_ESPACIADA, recallFirst = true),
    DOMINIO("dominio", "Aprendizaje por dominio", PedagogicalStrategy.APRENDIZAJE_DOMINIO);

    fun available(course: PracticeCourse, hasManga: Boolean): Boolean = when (this) {
        VISUAL, NARRATIVO_MANGA -> course == PracticeCourse.WATER && hasManga
        else -> true
    }

    /**
     * These are concrete tasks in the verified course. Free-form drafts remain
     * optional and ephemeral; the existing objective exercises alone determine
     * the local practice result. No automated scoring of reflection.
     */
    fun task(course: PracticeCourse): String = when (this) {
        EXPERIENCIAL -> when (course) {
            PracticeCourse.PERCENTAGE -> "Imagina una oferta y predice si el precio final será mayor o menor que el inicial."
            PracticeCourse.EQUATIONS -> "Imagina una balanza: si quitas la misma cantidad de ambos lados, ¿qué cambia?"
            PracticeCourse.READING -> "Recuerda una situación en la que interpretaste un mensaje. Distingue lo que decía de lo que imaginaste."
            PracticeCourse.WATER -> "Observa un vaso frío o recuerda las gotas de su superficie: compara de dónde viene el agua."
            PracticeCourse.BUDGET -> "Recuerda una compra reciente: identifica qué dinero entró, qué salió y qué saldo quedó."
            PracticeCourse.SAVINGS -> "Imagina una meta sencilla: identifica el costo, el saldo que puedes reservar, el plazo y cómo revisarías el avance."
            PracticeCourse.DIGITAL_SAFETY -> "Recuerda un mensaje inesperado: separa lo que decía de las señales que debías verificar por un canal oficial."
            PracticeCourse.CITIZENSHIP -> "Recuerda un desacuerdo cotidiano: identifica un derecho, un deber de respeto y una salida pacífica."
            PracticeCourse.FIRST_AID -> "Imagina una emergencia sin entrar en ella: identifica peligros, ubicación y a quién pedir ayuda."
            PracticeCourse.PROBLEM_SOLVING -> "Recuerda un problema cotidiano: separa los hechos, la meta, las opciones y el resultado que comprobarías."
        }
        VISUAL -> "Observa las viñetas del viaje de una gota. Identifica el estado del agua en cada cambio y luego vuelve a los retos."
        LECTURA_ESCRITURA -> "Lee la regla y escribe con tus palabras una explicación y un ejemplo."
        AUDITIVO -> "Escucha la explicación con la voz del dispositivo. El mismo texto queda disponible para leer."
        NARRATIVO_MANGA -> "Sigue la historia El viaje de una gota y explica qué ocurre con el agua al pasar de una escena a otra."
        GAMIFICACION -> "Completa dos retos con retroalimentación. Avanza a tu ritmo; no se conceden Koins por esta práctica."
        PROBLEMAS -> "Intenta resolver el primer reto sin leer la solución. Puedes pedir el ejemplo cuando lo necesites."
        PROYECTOS -> when (course) {
            PracticeCourse.WATER -> "Prepara una ficha sobre el origen de las gotas exteriores de un vaso cerrado. Compara dos temperaturas de la superficie en el mismo aire. Anota tu predicción, el resultado y cómo se relaciona con la formación de nubes."
            PracticeCourse.FIRST_AID -> "Prepara un aviso de emergencia ficticio. Desde un lugar seguro ves humo y una persona en el suelo dentro del taller de la Escuela Nube, calle Luna 12, entrada norte. Esta práctica no realiza llamadas. En una emergencia real, ponte a salvo y llama de inmediato al servicio local de emergencias."
            PracticeCourse.CITIZENSHIP -> "Dos equipos necesitan la única sala de ensayo durante el mismo recreo de 30 minutos. Construye un acuerdo que respete el derecho de ambos a participar y permita revisar el reparto."
            PracticeCourse.DIGITAL_SAFETY -> "Crea una guía para tu grupo. Recibes un aviso inesperado que amenaza con cancelar tu matrícula hoy si no envías un código. Elige cómo verificarlo y cómo proteger al grupo. Es una simulación sin envíos ni datos personales."
            PracticeCourse.READING -> "Prepara un mensaje para tu grupo a partir de este aviso escolar. «El viernes la biblioteca cerrará a las 16 h por mantenimiento. Las devoluciones posteriores se depositarán en el buzón exterior». En tu borrador separa un dato del aviso de una recomendación que puedas justificar."
            PracticeCourse.EQUATIONS -> "Prepara una cotización para tres cuadernos de igual precio y un envío de 5 mil pesos. Tienes 35 mil pesos. En miles de pesos, 3x + 5 = 35. ¿Qué precio por cuaderno agota el presupuesto? Explica cómo lo comprobaste."
            PracticeCourse.BUDGET -> "Crea un presupuesto sencillo con un ingreso y dos gastos ficticios. Suma los gastos y calcula el saldo; no escribas datos personales ni bancarios."
            PracticeCourse.SAVINGS -> "Diseña una meta ficticia con monto, plazo y aporte posible. Registra tres avances simulados y ajusta uno sin usar datos personales, cuentas ni productos reales."
            PracticeCourse.PROBLEM_SOLVING -> "Elige un problema ficticio, escribe la meta y dos restricciones, compara dos opciones, aplica una y define cómo comprobarías el resultado. No incluyas datos personales."
            PracticeCourse.PERCENTAGE -> "Crea una ficha de oferta para un producto de 120 pesos con descuento del 15 %. Anota precio inicial, rebaja y precio final. Si resuelves el primer reto, el segundo comprueba el precio final; si no, refuerza el fundamento primero."
        }
        SOCRATICO -> when (course) {
            PracticeCourse.PERCENTAGE -> "¿Por qué restar 25 pesos no siempre equivale a descontar el 25 %?"
            PracticeCourse.EQUATIONS -> "¿Por qué hacer una operación solo a un lado puede romper la igualdad?"
            PracticeCourse.READING -> "¿Qué diferencia una inferencia respaldada de una suposición?"
            PracticeCourse.WATER -> "¿Por qué pueden aparecer gotas por fuera de un vaso si no tiene agujeros?"
            PracticeCourse.BUDGET -> "¿Por qué el límite de una tarjeta de crédito no debe contarse como ingreso?"
            PracticeCourse.SAVINGS -> "¿Por qué una meta de ahorro debe partir del saldo disponible y revisarse cuando cambian los gastos?"
            PracticeCourse.DIGITAL_SAFETY -> "¿Por qué un mensaje urgente no demuestra que un enlace o una solicitud de código sean legítimos?"
            PracticeCourse.CITIZENSHIP -> "¿Por qué ejercer un derecho no autoriza a desconocer los derechos de las demás personas?"
            PracticeCourse.FIRST_AID -> "¿Por qué acercarse sin revisar la seguridad puede convertir a quien ayuda en otra víctima?"
            PracticeCourse.PROBLEM_SOLVING -> "¿Por qué una solución rápida puede fallar si no se aclaran primero la meta y las restricciones?"
        }
        DESCUBRIMIENTO -> "Haz una predicción ante el primer reto. Después contrástala con el ejemplo y la explicación."
        MICROAPRENDIZAJE -> "Lee una idea breve. Abre el ejemplo solo cuando estés listo y pasa a un reto a la vez."
        COLABORATIVO -> "Con una persona que te acompañe: cada uno propone una solución, comparen los pasos y expliquen una diferencia. No hay chat ni compañero simulado."
        RECUPERACION -> "Intenta recordar la regla sin mirar. Si hace falta, abre el ejemplo antes de empezar."
        ESPACIADA -> "Recuerda la regla antes de revisar. Al terminar, usa la fecha de repaso sugerida si está disponible."
        DOMINIO -> "Primero comprueba el fundamento. Si el primer reto cuesta, el siguiente refuerza el mismo concepto antes de avanzar."
    }

    companion object {
        fun previous(key: String?, course: PracticeCourse, hasManga: Boolean): KaleMethod? =
            entries.firstOrNull { it.key == key && it.available(course, hasManga) }


        fun fromStrategy(strategy: PedagogicalStrategy, course: PracticeCourse, hasManga: Boolean): KaleMethod {
            return preferred(strategy).takeIf { it.available(course, hasManga) } ?: MICROAPRENDIZAJE
        }

        fun fallbackReason(strategy: PedagogicalStrategy, course: PracticeCourse, hasManga: Boolean): String? {
            val requested = preferred(strategy)
            if (requested.available(course, hasManga)) return null
            return when (requested) {
                VISUAL -> "Este tema aún no tiene viñetas disponibles para el método visual."
                else -> null
            }
        }

        private fun preferred(strategy: PedagogicalStrategy): KaleMethod =
            when (strategy) {
                PedagogicalStrategy.CONSTRUCTIVISMO -> DESCUBRIMIENTO
                PedagogicalStrategy.CONDUCTISMO -> GAMIFICACION
                PedagogicalStrategy.COGNITIVISMO -> VISUAL
                PedagogicalStrategy.AUSUBEL_SIGNIFICATIVO -> EXPERIENCIAL
                PedagogicalStrategy.VYGOTSKY_SOCIOCULTURAL -> LECTURA_ESCRITURA
                PedagogicalStrategy.KOLB_EXPERIENCIAL -> EXPERIENCIAL
                PedagogicalStrategy.METODO_SOCRATICO -> SOCRATICO
                PedagogicalStrategy.APRENDIZAJE_PROBLEMAS -> PROBLEMAS
                PedagogicalStrategy.APRENDIZAJE_PROYECTOS -> PROYECTOS
                PedagogicalStrategy.GAMIFICACION -> GAMIFICACION
                PedagogicalStrategy.REPETICION_ESPACIADA -> ESPACIADA
                PedagogicalStrategy.RECUPERACION_ACTIVA -> RECUPERACION
                PedagogicalStrategy.METACOGNICION -> LECTURA_ESCRITURA
                PedagogicalStrategy.APRENDIZAJE_DOMINIO -> DOMINIO
                PedagogicalStrategy.CARGA_COGNITIVA -> MICROAPRENDIZAJE
            }
    }
}
