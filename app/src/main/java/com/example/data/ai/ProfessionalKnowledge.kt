package com.example.data.ai

import com.example.data.ai.KianiKnowledgeBase.Concept
import com.example.data.ai.KianiKnowledgeBase.Level

/** Original introductory and advanced reference material, pending educator review.
 *  Examples teach concepts; they do not substitute for professional advice. */
internal object ProfessionalKnowledge {
    private fun c(id: String, subject: String, level: Level, title: String, aliases: String,
                  explanation: String, example: String) =
        Concept(id, subject, level, title, aliases.split("|"), explanation, example)

    private val h = Level.HIGHER
    private val u = Level.UNIVERSITY

    val concepts = listOf(
        c("pro-law-interpretation", "Derecho", u, "Interpretación jurídica", "interpretacion de normas|hermeneutica juridica",
            "Interpretar una norma consiste en determinar su sentido y alcance mediante argumentos sobre su texto, contexto, finalidad y relación con otras normas. Los métodos y su peso dependen del ordenamiento.",
            "Una discusión sobre el significado de una expresión legal puede considerar tanto su redacción como la finalidad de la disposición."),
        c("pro-law-precedent", "Derecho", h, "Precedente judicial", "precedentes judiciales|precedente jurisprudencial",
            "El precedente es una decisión judicial anterior relevante para resolver casos posteriores. Su fuerza depende del sistema jurídico y de las circunstancias del caso.",
            "Al comparar dos sentencias, identifica los hechos relevantes y la razón que sustenta la decisión, no solo el resultado."),
        c("pro-law-dueprocess", "Derecho", h, "Debido proceso", "garantias procesales|garantia del debido proceso",
            "El debido proceso reúne garantías orientadas a que las decisiones que afectan derechos se adopten mediante procedimientos justos y conforme a reglas aplicables.",
            "La posibilidad de conocer una acusación y presentar una defensa ilustra una garantía procesal."),
        c("pro-econ-inflation", "Economía", h, "Inflación", "inflacion de precios|aumento general de precios",
            "La inflación es el aumento sostenido del nivel general de precios. No implica que todos los bienes suban en la misma proporción.",
            "Si un índice de precios pasa de 100 a 105 en un año, su variación es del 5 %."),
        c("pro-econ-marginal", "Economía", u, "Costo marginal", "coste marginal|costo de una unidad adicional",
            "El costo marginal mide cuánto cambia el costo total ante una variación en la producción. En un modelo continuo diferenciable es la derivada del costo total.",
            "Si producir 101 unidades cuesta 1.010 y producir 100 cuesta 1.000, el costo adicional de esa unidad es 10."),
        c("pro-account-depreciation", "Contabilidad", h, "Depreciación contable", "depreciacion de activos|metodo lineal de depreciacion",
            "La depreciación distribuye sistemáticamente el importe depreciable de un activo durante su vida útil estimada. No equivale necesariamente a su pérdida de valor de mercado.",
            "Con costo de 1.000, valor residual de 100 y vida útil de tres años, la depreciación lineal anual es 300, suponiendo años completos."),
        c("pro-admin-cashflow", "Administración de empresas", h, "Flujo de caja", "flujo de efectivo|entradas y salidas de efectivo",
            "El flujo de caja registra entradas y salidas de efectivo durante un periodo. Una utilidad contable no garantiza que exista efectivo disponible.",
            "Una venta a crédito puede reconocer ingresos antes de que el comprador entregue el dinero."),
        c("pro-admin-criticalpath", "Administración de empresas", u, "Ruta crítica de un proyecto", "metodo de ruta critica|camino critico de un proyecto",
            "En una red de actividades con duraciones y dependencias definidas, la ruta crítica determina la duración mínima del proyecto bajo los supuestos del modelo.",
            "Si dos rutas paralelas duran 8 y 12 días y ambas deben terminar, el proyecto requiere al menos 12 días."),
        c("pro-cs-transaction", "Informática", u, "Transacción de base de datos", "transacciones acid|transacciones en bases de datos",
            "Una transacción agrupa operaciones como una unidad lógica. Las propiedades ACID describen atomicidad, consistencia, aislamiento y durabilidad.",
            "En una transferencia contable, el débito y el crédito deben confirmarse juntos o revertirse juntos."),
        c("pro-cs-test", "Informática", h, "Prueba unitaria", "pruebas unitarias|test unitario",
            "Una prueba unitaria comprueba el comportamiento de una unidad de código bajo condiciones controladas. No sustituye las pruebas de integración.",
            "Para una función que suma números, se comprueba el resultado esperado con positivos, negativos y cero."),
        c("pro-cs-hash", "Informática", h, "Hash criptográfico", "funcion hash criptografica|resumen criptografico",
            "Una función hash criptográfica transforma datos en un resumen de longitud fija y busca resistir la búsqueda de colisiones y preimágenes. No cifra los datos.",
            "Comparar un SHA-256 calculado con un resumen obtenido de una fuente confiable ayuda a comprobar la integridad de un archivo."),
        c("pro-math-eigen", "Álgebra lineal", u, "Valores y vectores propios", "autovalores y autovectores|valores propios",
            "Un vector propio no nulo de una matriz cuadrada conserva su dirección lineal al aplicarle la matriz: Av = lambda v. Lambda es su valor propio.",
            "Para una matriz diagonal con entradas 2 y 3, el vector (1,0) tiene valor propio 2."),
        c("pro-stats-bayes", "Estadística", u, "Teorema de Bayes", "formula de bayes|probabilidad bayesiana",
            "El teorema de Bayes relaciona probabilidades condicionales: P(A dado B) = P(B dado A) por P(A), dividido por P(B), siempre que P(B) sea positiva.",
            "Si P(A)=0,2, P(B dado A)=0,5 y P(B)=0,4, entonces P(A dado B)=0,25."),
        c("pro-stats-regression", "Estadística", u, "Regresión lineal", "modelo de regresion lineal|ajuste lineal por minimos cuadrados",
            "La regresión lineal modela una variable de respuesta mediante una combinación lineal de parámetros. Los mínimos cuadrados ordinarios minimizan la suma de residuos al cuadrado.",
            "Se puede ajustar una recta entre horas de estudio y notas sin concluir automáticamente que exista causalidad."),
        c("pro-physics-momentum", "Física", h, "Cantidad de movimiento", "momento lineal|momentum lineal",
            "En mecánica clásica, la cantidad de movimiento es el producto de masa y velocidad. La cantidad de movimiento total se conserva en un sistema con impulso externo neto nulo.",
            "Un cuerpo de 2 kg que se mueve a 3 m/s tiene cantidad de movimiento de magnitud 6 kg·m/s."),
        c("pro-eng-feedback", "Ingeniería eléctrica", u, "Retroalimentación en control", "lazo cerrado de control|realimentacion de control",
            "Un sistema de control con retroalimentación utiliza mediciones de la salida para ajustar su entrada. Un diseño adecuado considera estabilidad y respuesta dinámica.",
            "Un termostato compara la temperatura medida con la deseada para decidir cuándo activar o desactivar la calefacción."),
        c("pro-eng-tolerance", "Ingeniería mecánica", h, "Tolerancia dimensional", "tolerancias de fabricacion|tolerancia de medidas",
            "Una tolerancia dimensional define las variaciones permitidas de una medida respecto a su especificación. Su elección depende de función, fabricación y costo.",
            "Una dimensión de 20 mm con tolerancia de más o menos 0,1 mm permite valores de 19,9 a 20,1 mm."),
        c("pro-eng-cycle", "Ingeniería industrial", u, "Tiempo de ciclo", "tiempo de ciclo de produccion|duracion por unidad",
            "El tiempo de ciclo describe el tiempo de procesamiento o intervalo entre unidades sucesivas según la definición empleada. No debe confundirse con el tiempo total de entrega.",
            "Si una estación secuencial completa una pieza cada 30 segundos sin interrupción, su ritmo nominal es de dos piezas por minuto."),
        c("pro-bio-enzyme", "Biología", h, "Enzimas", "catalizadores biologicos|actividad enzimatica",
            "Las enzimas son catalizadores biológicos que aceleran reacciones sin cambiar su equilibrio termodinámico. Su actividad depende de condiciones como temperatura y pH.",
            "La amilasa cataliza la hidrólisis de enlaces presentes en el almidón."),
        c("pro-health-study", "Medicina", u, "Sensibilidad y especificidad", "sensibilidad especificidad diagnostica|rendimiento de pruebas diagnosticas",
            "La sensibilidad es la proporción de positivos entre quienes tienen la condición de referencia; la especificidad, la proporción de negativos entre quienes no la tienen.",
            "En un ejemplo hipotético, detectar 90 de 100 casos da sensibilidad del 90 %. Esto no determina por sí solo el diagnóstico individual."),
        c("pro-research-bias", "Investigación", u, "Sesgo de selección", "sesgo en la seleccion de participantes|sesgo muestral de seleccion",
            "El sesgo de selección surge cuando el modo de incluir o excluir observaciones distorsiona la relación o estimación que se pretende estudiar.",
            "Una encuesta de hábitos digitales realizada solo entre usuarios de una aplicación puede no representar a toda la población."),
        c("pro-research-peer", "Investigación", h, "Revisión por pares", "evaluacion por pares academicos|peer review",
            "La revisión por pares permite que especialistas evalúen aspectos metodológicos y argumentativos de un trabajo antes o después de su publicación. No garantiza ausencia de errores.",
            "Una revisión puede detectar que las conclusiones de un artículo exceden lo que permiten sus datos."),
        c("pro-edu-validity", "Licenciaturas y pedagogía", u, "Validez de una evaluación", "validez de pruebas educativas|validez de una prueba",
            "La validez se refiere al respaldo que ofrecen la evidencia y la teoría a las interpretaciones de resultados de evaluación para un uso determinado.",
            "Una prueba de comprensión lectora no debería interpretarse como medida directa de inteligencia general."),
        c("pro-social-consent", "Trabajo social", h, "Consentimiento informado", "principio de consentimiento informado|decision informada",
            "El consentimiento informado busca que una persona decida de manera voluntaria con información comprensible y suficiente. Los requisitos concretos dependen del contexto.",
            "Antes de participar en una entrevista de investigación, una persona conoce su finalidad, el uso de los datos y las condiciones de participación.")
    )
}
