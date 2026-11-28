package com.example.data.preferences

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
    // Do not expose educational data, tutor messages or the account identifier in logs.
    override fun toString(): String = "LocalAccountSnapshot(redacted)"
}
