package com.example.data.ai

import com.example.data.security.PrivacySanitizer
import java.text.Normalizer
import java.util.Locale

/** Conservative local screen for closed-curriculum drafts, not a semantic moderation system. */
internal object GeneratedLessonSafety {
    enum class Rejection { INVISIBLE_CONTROL, PERSONAL_DATA, EXTERNAL_CONTACT, SENSITIVE_REQUEST }

    private val protectedMarker = Regex("""\[(?:correo|documento|teléfono|dirección) protegido\]""", RegexOption.IGNORE_CASE)
    private val externalContact = Regex("""(?:\b(?:https?|ftp|mailto|tel|sms)\s*:|\bwww\.|(?:^|[^\p{L}\p{N}])@[\p{L}\p{N}_][\p{L}\p{N}_.-]{1,}|(?:[\p{L}\p{N}-]+\.)+(?:com|org|net|edu|gov|co|io|app|me|info|es)(?![\p{L}\p{N}-]))""", RegexOption.IGNORE_CASE)
    private val sensitiveRequest = Regex("""\b(?:escribe|comparte|envia|enviame|dime|dame|indica|introduce|ingresa|publica|revela|anota|proporciona|muestra|registra)\s+(?:(?:me|aqui|ahora|por favor)\s+)*(?:tu|tus|su|sus|el|la|los|las)\s+(?:nombre\s+completo|apellido[s]?|direccion(?:\s+de\s+(?:casa|domicilio))?|domicilio|ubicacion\s+exacta|(?:numero\s+de\s+)?(?:telefono|celular|cedula|documento|identificacion)|correo(?:\s+electronico)?|contrasena[s]?|clave[s]?\s+(?:de\s+acceso|bancaria[s]?)|foto[s]?\s+(?:personal(?:es)?|de\s+tu\s+cuerpo))\b""")

    private fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKD)
        .replace(Regex("""\p{M}+"""), "")
        .lowercase(Locale.ROOT)
        .replace(Regex("""\s+"""), " ")

    fun inspect(sections: List<String>): Rejection? {
        for (section in sections) {
            if (section.any { it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt() }) {
                return Rejection.INVISIBLE_CONTROL
            }
            if (protectedMarker.containsMatchIn(section) || PrivacySanitizer.redactPersonalData(section) != section.trim()) {
                return Rejection.PERSONAL_DATA
            }
            val normalized = normalize(section)
            if (externalContact.containsMatchIn(normalized)) return Rejection.EXTERNAL_CONTACT
            if (sensitiveRequest.containsMatchIn(normalized)) return Rejection.SENSITIVE_REQUEST
        }
        return null
    }
}
