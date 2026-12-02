package com.example.data.preferences

import java.security.MessageDigest

/** Identity is separate from learning state. Keep legacy filenames stable during migration.
 * Google identity must come from the authenticated UID, never email or a local alias.
 */
internal sealed class LocalProfileScope {
    object Guest : LocalProfileScope()

    data class Google(val uid: String) : LocalProfileScope() {
        init { require(uid.isNotBlank() && uid.length <= 128) }
    }

    val mayUseCloudBackup: Boolean get() = this is Google
    val profileId: String get() = when (this) {
        // Legacy local namespace only. The shipped UI requires Google Sign-In and never offers
        // guest access; this keeps old device files addressable without creating a guest path.
        Guest -> LEGACY_GUEST_PROFILE_ID
        is Google -> uid
    }
    val ownerId: String? get() = (this as? Google)?.uid

    val knowledgeNamespace: String get() = when (this) {
        Guest -> "guest"
        is Google -> digest(uid)
    }

    val progressFilename: String get() = when (this) {
        Guest -> "kiani-guest-v1.json"
        is Google -> "kiani-local-profile-" + digest("kiani-local-profile-v1:" + uid) + ".json"
    }

    val artPreferences: String get() = when (this) {
        Guest -> LEGACY_GUEST_ART_PREFS
        is Google -> "kiani_art_v1_" + digest(uid)
    }

    val arcadeNamespace: String get() = when (this) {
        Guest -> digest("kiani-arcade-guest-v1:" + LEGACY_GUEST_PROFILE_ID)
        is Google -> digest("kiani-arcade-profile-v1:" + uid)
    }

    companion object {
        private const val LEGACY_GUEST_PROFILE_ID = "guest"
        private const val LEGACY_GUEST_ART_PREFS = "kiani_art_guest_v1"

        fun fromOwnerId(ownerId: String?): LocalProfileScope =
            if (ownerId == null) Guest else Google(ownerId)

        private fun digest(value: String): String =
            MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 255) }
    }
}
