package com.example.domain.pet

/** Shared offline companion dialogue. Contextual encouragement, not a generative tutor.
 * No personal identifiers, paid calls, grade manipulation or guilt for absence.
 */
internal object MochiLocalDialogue {
    fun answer(room: String, food: Long, energy: Long, completedLessons: Long, previous: String): String {
        val context = room.lowercase(java.util.Locale.ROOT)
        val lines = when {
            "escuela" in context || "repas" in context -> if (completedLessons > 0) listOf(
                "¡Repasemos una idea que ya conozcas y probemos un ejemplo nuevo!",
                "¿Qué concepto te gustaría explicar con tus propias palabras?"
            ) else listOf("¡Explora un tema que te dé curiosidad!", "Podemos aprender un poquito juntos hoy.")
            "gimnasio" in context -> listOf("¡Practiquemos a nuestro ritmo!", "También es bueno descansar entre ejercicios.")
            "parque" in context || "juego" in context -> listOf("¡Vamos a explorar y divertirnos!", "¿Probamos un nuevo reto sin prisa?")
            "baño" in context || "bano" in context -> listOf("¡Listo para unas burbujas!", "Me encanta quedar esponjoso.")
            "tienda" in context || "habitaci" in context -> listOf("¡Me gusta personalizar nuestro espacio!", "Puedes probar estilos antes de elegir.")
            energy < 48 -> listOf("¿Descansamos un ratito y seguimos cuando quieras?", "Una pausa también hace parte de aprender.")
            food < 48 -> listOf("Me apetece una fruta, pero podemos seguir jugando.", "¡Hay un snack gratuito en casa!")
            else -> listOf("¡Qué alegría compartir este momento contigo!", "¿Aprendemos o jugamos? Tú eliges.", "¡Cada pequeño avance cuenta!")
        }
        return lines.firstOrNull { it != previous } ?: lines.first()
    }
}
