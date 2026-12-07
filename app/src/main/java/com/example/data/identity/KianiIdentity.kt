package com.example.data.identity

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec

object KianiIdentity {
    private const val ALIAS = "kiani_device_identity_v1"
    private const val HEX = "0123456789ABCDEF"

    fun recoverySecret(): String {
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return buildString {
            for (byte in bytes) {
                val n = byte.toInt() and 255
                append(HEX[n ushr 4])
                append(HEX[n and 15])
            }
        }.chunked(8).joinToString("-")
    }

    fun normalizeRecoverySecret(input: String): String? {
        val normalized = input.filterNot { it == '-' || it.isWhitespace() }.uppercase(java.util.Locale.ROOT)
        return normalized.takeIf { it.length == 64 && it.all { c -> c in HEX } }
    }

    @Synchronized
    fun publicKey(): ByteArray {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!store.containsAlias(ALIAS)) {
            KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore").apply {
                initialize(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN)
                    .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                    .setDigests(KeyProperties.DIGEST_SHA256)
                    .build())
                generateKeyPair()
            }
        }
        return store.getCertificate(ALIAS).publicKey.encoded
    }

    @Synchronized
    fun signChallenge(challenge: ByteArray): ByteArray {
        require(challenge.size == 32) { "Expected a 32-byte server challenge" }
        publicKey()
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val key = store.getKey(ALIAS, null) as java.security.PrivateKey
        return Signature.getInstance("SHA256withECDSA").run {
            initSign(key)
            update(challenge)
            sign()
        }
    }
}
