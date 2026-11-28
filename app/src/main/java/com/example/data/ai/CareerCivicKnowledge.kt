package com.example.data.ai

import com.example.data.ai.KianiKnowledgeBase.Concept
import com.example.data.ai.KianiKnowledgeBase.Level

/** Original introductory content; not professional certification or clinical/legal advice. */
internal object CareerCivicKnowledge {
    private fun c(id: String, subject: String, level: Level, title: String, alias: String, explanation: String, example: String) =
        Concept(id, subject, level, title, alias.split("|"), explanation, example)
    private val h = Level.HIGHER
    private val u = Level.UNIVERSITY
    private val m = Level.GRADES_10_11
    private val v = Level.LIFE
    val concepts = listOf(
        c("career-admin", "Administración de empresas", h, "Planeación organizacional", "planeacion empresarial",
            "Planear implica definir objetivos, recursos, responsables e indicadores para revisar los resultados.", "Una cooperativa establece una meta de entregas y revisa semanalmente su cumplimiento."),
        c("career-marketing", "Mercadeo", h, "Segmentación de mercados", "segmentacion de clientes",
            "Segmentar consiste en agrupar compradores con necesidades o comportamientos relevantes para diseñar ofertas adecuadas, sin discriminación injustificada.", "Una librería diferencia necesidades de estudiantes y docentes."),
        c("career-industrial", "Ingeniería industrial", u, "Cuello de botella", "restriccion de capacidad",
            "Un cuello de botella limita el flujo de un proceso. Mejorar otras etapas no necesariamente aumenta la producción total.", "Si una estación procesa 10 unidades por hora y otra 6, el flujo sostenido no supera 6."),
        c("career-civil", "Ingeniería civil", h, "Cargas estructurales", "cargas de una estructura",
            "Las cargas representan acciones sobre una estructura. El diseño considera peso propio, uso, entorno y combinaciones reglamentarias.", "Un puente soporta su peso y las acciones variables del tránsito; su cálculo requiere profesionales."),
        c("career-electrical", "Ingeniería eléctrica", h, "Ley de Ohm", "relacion voltaje corriente resistencia",
            "Para un elemento óhmico, la diferencia de potencial es igual a corriente por resistencia bajo condiciones constantes.", "En un circuito teórico de 6 V y 3 ohmios circulan 2 A. No manipules instalaciones energizadas."),
        c("career-mechanical", "Ingeniería mecánica", h, "Momento de fuerza", "torque|momento de torsion",
            "El momento de una fuerza respecto a un eje depende de la fuerza y de su brazo perpendicular.", "Una fuerza perpendicular de 10 N a 0,2 m del eje produce un momento de 2 N·m."),
        c("career-architecture", "Arquitectura", h, "Diseño universal", "accesibilidad arquitectonica",
            "El diseño universal busca espacios utilizables por la mayor diversidad de personas posible, sin excluir ajustes individuales cuando se requieren.", "Una entrada sin escalones beneficia a personas con movilidad reducida y a quienes llevan coche infantil."),
        c("career-medicine", "Medicina", h, "Homeostasis", "equilibrio interno del organismo",
            "La homeostasis es la regulación dinámica de variables internas dentro de rangos funcionales, mediante mecanismos de control.", "La sudoración ayuda a disipar calor cuando aumenta la temperatura corporal."),
        c("career-nursing", "Enfermería", h, "Seguridad del paciente", "prevencion de eventos adversos",
            "La seguridad del paciente busca reducir daños evitables mediante sistemas de trabajo, comunicación y aprendizaje de incidentes.", "Verificar la identidad según el protocolo institucional reduce errores de identificación."),
        c("career-psychology", "Psicología", h, "Aprendizaje y refuerzo", "refuerzo conductual",
            "En análisis de conducta, un refuerzo es una consecuencia que aumenta la probabilidad futura de una conducta; se define por su efecto.", "Si una retroalimentación útil aumenta la práctica, puede actuar como refuerzo."),
        c("career-dentistry", "Odontología", h, "Biofilm dental", "placa bacteriana dental",
            "El biofilm dental es una comunidad microbiana adherida a superficies dentales. Su control y hábitos saludables contribuyen a la salud oral.", "La higiene bucal ayuda a retirar el biofilm; un profesional evalúa necesidades particulares."),
        c("career-veterinary", "Medicina veterinaria", h, "Bienestar animal", "bienestar de los animales",
            "El bienestar animal considera estado físico y mental, alimentación, ambiente, salud y oportunidades de conducta apropiada.", "Un cuidador procura agua, refugio, atención veterinaria y estímulos adecuados."),
        c("career-education", "Licenciaturas y pedagogía", h, "Evaluación formativa", "evaluacion para aprender",
            "La evaluación formativa recoge evidencia del aprendizaje para ajustar la enseñanza y ofrecer retroalimentación útil.", "Tras detectar errores con fracciones, una docente cambia la explicación y propone otra práctica."),
        c("career-social", "Trabajo social", h, "Redes de apoyo", "redes comunitarias de apoyo",
            "Las redes de apoyo conectan personas e instituciones para facilitar recursos y acompañamiento, respetando autonomía y confidencialidad.", "Una comunidad identifica recursos de orientación y acceso a servicios sin divulgar datos personales."),
        c("career-communication", "Comunicación social", h, "Verificación periodística", "verificacion de fuentes periodisticas",
            "La verificación periodística contrasta afirmaciones con documentos, fuentes independientes y contexto; distingue hechos de interpretaciones.", "Antes de publicar una acusación, se revisan evidencias y se busca la versión de las partes."),
        c("career-agro", "Agronomía", h, "Rotación de cultivos", "rotacion agricola",
            "Alternar especies cultivadas puede diversificar el uso de nutrientes y reducir ciertos ciclos de plagas, según suelo y clima.", "Un plan agrícola combina cultivos distintos en temporadas sucesivas."),
        c("career-environment", "Ingeniería ambiental", h, "Balance de materia", "balance de masa",
            "Un balance relaciona entradas, salidas, acumulación y, cuando corresponda, generación o consumo de una sustancia.", "En un tanque sin pérdidas ni reacción, la diferencia entre entrada y salida determina la acumulación."),
        c("career-art", "Artes y diseño", m, "Contraste visual", "contraste en diseno",
            "El contraste diferencia elementos mediante tamaño, luminancia, color o forma. Puede mejorar la jerarquía visual y la legibilidad.", "Texto oscuro sobre fondo claro facilita la lectura si el contraste es suficiente."),
        c("civic-equality", "Política y ciudadanía", m, "Igualdad material", "igualdad real y efectiva|equidad social",
            "La igualdad material considera barreras reales al ejercicio de derechos. En Colombia, el artículo 13 constitucional contempla medidas en favor de grupos discriminados o marginados y protección especial ante debilidad manifiesta.", "Una escuela incorpora apoyos de accesibilidad para que estudiantes con distintas necesidades participen en condiciones justas."),
        c("civic-policy", "Política y ciudadanía", u, "Evaluación de políticas públicas", "evaluar una politica publica",
            "Evaluar políticas implica contrastar objetivos, resultados, costos, alternativas y distribución de efectos. Los impactos sobre personas vulnerables deben examinarse expresamente.", "Para comparar programas de transporte, analiza acceso, costo, seguridad y efectos sobre hogares con menos recursos."),
        c("civic-budget", "Política y ciudadanía", v, "Presupuesto público", "gasto publico|presupuesto estatal",
            "Un presupuesto público organiza ingresos y gastos previstos. Analizar prioridades requiere considerar derechos, restricciones fiscales, transparencia y resultados.", "Compara alternativas de inversión en agua, escuelas y transporte mediante necesidades, costos y beneficiarios."),
        c("civic-participation", "Política y ciudadanía", v, "Participación ciudadana", "participacion comunitaria",
            "La participación ciudadana permite intervenir en asuntos colectivos por mecanismos legítimos, deliberación y control social. Requiere respeto por opiniones distintas.", "Una comunidad presenta propuestas documentadas para mejorar el acceso al agua."),
        c("civic-accountability", "Política y ciudadanía", m, "Rendición de cuentas", "control social del poder",
            "Rendir cuentas implica explicar decisiones y resultados, permitir preguntas y facilitar mecanismos de corrección y responsabilidad.", "Una entidad publica metas y ejecución presupuestal para que la ciudadanía pueda examinarlas."),
        c("civic-pluralism", "Política y ciudadanía", m, "Pluralismo democrático", "pluralismo politico",
            "El pluralismo reconoce la coexistencia de ideas e intereses distintos dentro del marco de derechos. Las discrepancias se examinan con argumentos y evidencia, no mediante descalificaciones.", "Dos estudiantes pueden defender políticas diferentes y comparar sus efectos sin atacarse.")
    )
}
