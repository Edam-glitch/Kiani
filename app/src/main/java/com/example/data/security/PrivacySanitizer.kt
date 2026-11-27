package com.example.data.security

/**
 * Minor-safe personal data protection utility for Kiani.
 * Redacts accidental PII (emails, phone numbers, Colombian national ID numbers,
 * physical street addresses) before sending free-text prompts to Gemini or storing text.
 */
object PrivacySanitizer {

    private val emailRegex = Regex("""\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b""")
    private val colombianPhoneRegex = Regex("""(?:\+?57[\s-]?)?(?:3\d{2}[\s-]?\d{3}[\s-]?\d{4}|\b\d{10}\b)""")
    private val documentIdRegex = Regex("""(?i)\b(?:c\.?c\.?|t\.?i\.?|c[eé]dula|documento|dni)\s*[:#-]?\s*\d{6,12}\b""")
    private val addressRegex = Regex("""(?i)\b(?:calle|carrera|cra\.?|cll\.?|av\.?|avenida|transversal|diagonal)\s+\d+[A-Za-z]?\s*(?:#|no\.?|n[uú]mero)?\s*\d+[A-Za-z]?(?:\s*-\s*\d+)?""")

    /**
     * Redacts personal identifiable patterns from student free-text while preserving
     * academic equations, historical dates, and constitutional article numbers.
     */
    fun redactPersonalData(input: String): String {
        if (input.isBlank()) return ""
        return input
            .replace(emailRegex, "[correo protegido]")
            .replace(documentIdRegex, "[documento protegido]")
            .replace(colombianPhoneRegex, "[teléfono protegido]")
            .replace(addressRegex, "[dirección protegida]")
            .trim()
    }

    /**
     * Sanitizes a nickname so it never accidentally holds an email or phone number.
     */
    fun sanitizeNickname(rawNickname: String): String {
        val redacted = redactPersonalData(rawNickname)
        if (redacted.contains("[") && redacted.contains("protegid")) {
            return "Estudiante"
        }
        return redacted.replace(Regex("\\s+"), " ").take(40).ifBlank { "Estudiante" }
    }
}
