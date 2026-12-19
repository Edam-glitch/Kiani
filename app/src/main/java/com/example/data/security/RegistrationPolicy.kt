package com.example.data.security

import com.example.data.model.EducationLevels

internal object RegistrationPolicy {
    const val MIN_ADULT_AGE = 18
    const val NICKNAME_LIMIT = 36
    const val PRIVATE_GENDER = "prefiero_no_responder"
    const val GOOGLE_PROVIDER = "google.com"
    const val CONSENT_VERSION = "consent-v1"
    const val ADULT_CONSENT_ROLE = "adult_self"
    const val GUARDIAN_CONSENT_ROLE = "guardian_declared"

    fun activeConsentReceipt(exists: Boolean, revoked: Boolean?, version: String?, role: String?): Boolean =
        exists && revoked == false && version == CONSENT_VERSION &&
            (role == ADULT_CONSENT_ROLE || role == GUARDIAN_CONSENT_ROLE)
    const val MINOR_REGISTRATION_CLAIM = "kiani_minor_registration_authorized"
    const val ADULT_AI_QA_CLAIM = "kiani_adult_ai_qa"

    private val alias = Regex("""[\p{L}\p{M}][\p{L}\p{M}0-9 _'-]{1,35}""")
    private val identifier = Regex("""[0-9](?:[ _'-]*[0-9]){5}""")
    private val ageDigits = Regex("[0-9]{1,3}")
    private val spaces = Regex(" +")
    val genders = setOf("femenino", "masculino", "no_binario", PRIVATE_GENDER)

    fun nickname(raw: String): String? {
        val value = raw.trim().replace(spaces, " ")
        return value.takeIf { alias.matches(it) && !identifier.containsMatchIn(it) }
    }

    fun age(raw: String): Int? = raw.takeIf(ageDigits::matches)?.toIntOrNull()?.takeIf(::validAge)

    fun validAge(age: Int) = age in EducationLevels.MIN_AGE..EducationLevels.MAX_AGE

    // A declaration is not verified age or guardian consent; never grants backend permissions.
    fun allowsAdultCredentialRequest(declaredAdult: Boolean, informedConsent: Boolean): Boolean =
        declaredAdult && informedConsent

    fun allowsRemoteAi(age: Long, expectedUid: String, activeUid: String?, provider: String?, approved: Boolean) =
        expectedUid.isNotBlank() && expectedUid == activeUid && provider == GOOGLE_PROVIDER &&
            approved && age in MIN_ADULT_AGE.toLong()..EducationLevels.MAX_AGE.toLong()
}

internal class MinorRegistrationAuthorizationRequired : IllegalStateException()
