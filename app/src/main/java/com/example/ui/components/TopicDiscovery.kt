package com.example.ui.components

import java.text.Normalizer
import java.util.Locale
import kotlin.random.Random

/** Curated suggestions, not tracking. No sensitive traits or inferred socioeconomic status. */
internal object TopicDiscovery {
    enum class Interest(val label: String, val terms: List<String>) {
        COCINA("Cocina y panadería", listOf("cocina", "panaderia", "receta", "reposteria")),
        NEGOCIOS("Negocios", listOf("negocio", "emprend", "empresa", "ventas")),
        MECANICA("Mecánica", listOf("mecanica", "motor", "bicicleta", "herramienta")),
        EMPLEO("Empleo y comunicación", listOf("empleo", "entrevista", "hoja de vida", "trabajo")),
        FINANZAS("Finanzas personales", listOf("presupuesto", "ahorro", "finanzas", "economia")),
        AMBIENTE("Medio ambiente", listOf("ambiente", "recicl", "ecosistema", "agua")),
        MATEMATICAS("Matemáticas", listOf("matematica", "algebra", "fraccion", "porcentaje")),
        CIENCIA("Ciencias", listOf("ciencia", "biologia", "fisica", "quimica")),
        SOCIALES("Sociales y ciudadanía", listOf("sociales", "derecho", "historia", "ciudadania")),
        TECNOLOGIA("Tecnología", listOf("tecnologia", "programacion", "internet", "digital"))
    }
    data class Topic(val id: String, val interest: Interest, val title: String, val purpose: String, val minimumAge: Int = 8)
    val topics = listOf(
        Topic("recipe", Interest.COCINA, "Proporciones en recetas y panadería", "Ajusta cantidades para diferentes porciones."),
        Topic("food", Interest.COCINA, "Higiene y conservación de alimentos", "Aprende a reducir riesgos y desperdicio."),
        Topic("bakery", Interest.COCINA, "Costos básicos de una panadería", "Calcula ingredientes y costos sin prometer ganancias."),
        Topic("business", Interest.NEGOCIOS, "Cómo validar una idea de negocio", "Investiga una necesidad antes de invertir."),
        Topic("price", Interest.NEGOCIOS, "Costos, precios y margen de ganancia", "Distingue ingresos de beneficios."),
        Topic("customers", Interest.NEGOCIOS, "Comunicación y atención al cliente", "Practica escuchar y resolver necesidades."),
        Topic("bike", Interest.MECANICA, "Cómo funciona una bicicleta", "Explora engranajes, fuerza y movimiento."),
        Topic("tools", Interest.MECANICA, "Principios de las máquinas simples", "Comprende palancas y poleas sin prácticas peligrosas."),
        Topic("cv", Interest.EMPLEO, "Cómo crear una hoja de vida", "Organiza habilidades y experiencia de forma honesta.", 14),
        Topic("interview", Interest.EMPLEO, "Cómo hablar en una entrevista con recursos humanos", "Ensaya respuestas claras y preguntas respetuosas.", 14),
        Topic("communication", Interest.EMPLEO, "Comunicación asertiva en la vida cotidiana", "Expresa necesidades y escucha a otras personas."),
        Topic("budget", Interest.FINANZAS, "Cómo organizar un presupuesto personal", "Diferencia gastos necesarios, deseos y ahorro."),
        Topic("interest", Interest.FINANZAS, "Interés simple y compuesto", "Entiende cómo cambia una cantidad con el tiempo."),
        Topic("scams", Interest.FINANZAS, "Reconocer estafas y promesas de dinero fácil", "Identifica señales de alerta sin compartir datos."),
        Topic("water", Interest.AMBIENTE, "Cómo ahorrar agua en casa", "Identifica acciones útiles y hábitos sostenibles."),
        Topic("waste", Interest.AMBIENTE, "Separar residuos y reducir desperdicios", "Compara reutilización, reducción y reciclaje."),
        Topic("climate", Interest.AMBIENTE, "Tiempo atmosférico y cambio climático", "Distingue clima de condiciones diarias."),
        Topic("percent", Interest.MATEMATICAS, "Porcentajes y descuentos en compras", "Comprueba precios finales y compara ofertas."),
        Topic("algebra", Interest.MATEMATICAS, "Álgebra para resolver problemas cotidianos", "Usa incógnitas para representar cantidades."),
        Topic("energy", Interest.CIENCIA, "Energía en los ecosistemas", "Comprende productores y consumidores."),
        Topic("experiment", Interest.CIENCIA, "Cómo comprobar una hipótesis", "Distingue evidencia, observaciones y conclusiones."),
        Topic("rights", Interest.SOCIALES, "Derechos, deberes y convivencia en Colombia", "Explora ciudadanía y resolución pacífica de conflictos."),
        Topic("sources", Interest.SOCIALES, "Cómo verificar información antes de compartirla", "Contrasta fuentes y distingue hechos de opiniones."),
        Topic("digital", Interest.TECNOLOGIA, "Seguridad digital y contraseñas", "Protege tus cuentas y reconoce enlaces sospechosos."),
        Topic("ai", Interest.TECNOLOGIA, "Cómo evaluar respuestas de una inteligencia artificial", "Comprueba información y reconoce sus límites.")
    )

    private fun normalize(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT).trim()

    fun interestsFromTitles(titles: List<String>): Set<Interest> {
        val normalized = titles.take(50).map(::normalize)
        return Interest.entries.filter { interest ->
            normalized.any { title -> interest.terms.any { term -> title.contains(term) } }
        }.toSet()
    }

    fun suggest(age: Long, preferences: Set<Interest>, existingTitles: List<String>,
                previousId: String? = null, random: Random = Random.Default): Topic? {
        val existing = existingTitles.map(::normalize).toSet()
        val all = topics.filter { age >= it.minimumAge && normalize(it.title) !in existing && it.id != previousId }
        if (all.isEmpty()) return null
        // A broad selection remains available even with preferred topics.
        val preferred = all.filter { it.interest in preferences }
        return if (preferred.isNotEmpty() && random.nextInt(4) != 0) preferred.random(random) else all.random(random)
    }
}
