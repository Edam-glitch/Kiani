package com.example.data.preferences

import java.security.MessageDigest

/**
 * Validated local progress payload for a future authenticated backup transport.
 * The SHA-256 detects accidental corruption, not forgery: the transport must separately
 * authenticate the owner. Never import a snapshot into the authoritative cloud Koin ledger.
 */
internal data class LocalAccountSnapshot(
    val ownerNamespace: String,
    val payload: String,
    val checksum: String
) {
    fun verifiedBytes(expectedOwner: String, maxBytes: Int): ByteArray {
        require(ownerNamespace == expectedOwner && validOwner(expectedOwner))
        require(payload.length in 1..maxBytes)
        val bytes = encodePayload(payload)
        require(bytes.size in 1..maxBytes && checksum == fingerprint(bytes))
        return bytes
    }

    // Do not expose educational data, tutor messages or the account identifier in logs.
    override fun toString(): String = "LocalAccountSnapshot(redacted)"

    companion object {
        private fun validOwner(value: String) = value.length == 64 &&
            value.all { it in '0'..'9' || it in 'a'..'f' }

        fun create(ownerNamespace: String, payload: String, maxBytes: Int): LocalAccountSnapshot {
            require(validOwner(ownerNamespace) && payload.length in 1..maxBytes)
            val bytes = encodePayload(payload)
            require(bytes.size in 1..maxBytes)
            return LocalAccountSnapshot(ownerNamespace,payload,fingerprint(bytes))
        }

        // Reject malformed UTF-16 instead of silently replacing characters before hashing.
        private fun encodePayload(payload: String): ByteArray {
            val bytes = payload.toByteArray(Charsets.UTF_8)
            require(bytes.toString(Charsets.UTF_8) == payload) { "La copia contiene texto inválido." }
            return bytes
        }

        fun fingerprint(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
    }
}
