package com.example.data.ai

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GeneratedLessonSafetyTest {
    @Test fun rejectsContactAndPersonalDataPatterns() {
        val blocked = listOf(
            "Comparte tu contraseña con el tutor.",
            "ENVÍA TU NÚMERO DE TELÉFONO.",
            "Escribe tu dirección de casa.",
            "Dime tu nombre completo.",
            "Ingresa tu correo electrónico.",
            "Consulta https://example.com.",
            "Visita www.example.org.",
            "Busca example.co.",
            "Envía un mensaje a @example.",
            "Contacto test@example.com.",
            "Dato [correo protegido].",
            "Texto con \u200B carácter invisible.",
            "Texto con \u202E inversión.",
            "Texto con\t tabulador.",
            "Ingresa tu clave bancaria.",
            "Muestra tu foto personal."
        )
        blocked.forEach { assertNotNull(it, GeneratedLessonSafety.inspect(listOf(it))) }
    }

    @Test fun retainsBenignCurriculumText() {
        val allowed = listOf(
            "Resuelve 2x + 3 = 9.",
            "Dibuja dos cuartos de una arepa.",
            "Nunca compartas contraseñas con desconocidos.",
            "La dirección del viento es importante.",
            "Identifica la idea principal del párrafo.",
            "Una molécula de agua tiene dos átomos de hidrógeno.",
            "Escribe una frase en inglés.",
            "Comprueba la fuente antes de compartir información."
        )
        allowed.forEach { assertNull(it, GeneratedLessonSafety.inspect(listOf(it))) }
        assertNotNull(GeneratedLessonSafety.inspect(listOf(allowed[0], "Comparte tu contraseña con el tutor.")))
    }
}
