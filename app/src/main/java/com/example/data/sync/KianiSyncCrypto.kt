package com.example.data.sync

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal object SyncCrypto {
    private val hexPattern = Regex("[0-9a-f]+")
    private const val digits = "0123456789abcdef"
    fun hex(bytes: ByteArray): String = CharArray(bytes.size * 2).also { hex ->
        bytes.forEachIndexed { index, byte ->
            val value = byte.toInt() and 255
            hex[index * 2] = digits[value ushr 4]
            hex[index * 2 + 1] = digits[value and 15]
        }
    }.concatToString()
    fun bytes(s: String): ByteArray {
        require(s.isNotEmpty() && s.length % 2 == 0 && hexPattern.matches(s))
        return ByteArray(s.length / 2) { i -> ((s[i * 2].digitToInt(16) shl 4) + s[i * 2 + 1].digitToInt(16)).toByte() }
    }
    fun random(): String = hex(ByteArray(32).also { SecureRandom().nextBytes(it) })
    fun digest(s: String): String = hex(MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)))
    fun validKey(s: String) = s.length == 64 && hexPattern.matches(s)
    fun seal(key: SecretKey, aad: String, plaintext: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        require(cipher.iv.size == 12)
        return hex(cipher.iv + cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8)))
    }
    fun open(key: SecretKey, aad: String, envelope: String, maxHex: Int = 1_000_000): String {
        require(envelope.length in 56..maxHex)
        val b = bytes(envelope)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, b.copyOfRange(0, 12)))
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        return cipher.doFinal(b.copyOfRange(12, b.size)).toString(Charsets.UTF_8)
    }
    fun snapshotSeal(key: String, account: String, revision: Long, plaintext: String): String =
        seal(SecretKeySpec(bytes(key), "AES"), "kiani-snapshot-v1:$account:$revision", plaintext)
    fun snapshotOpen(key: String, account: String, revision: Long, envelope: String): String =
        open(SecretKeySpec(bytes(key), "AES"), "kiani-snapshot-v1:$account:$revision", envelope)
}

internal interface SyncVault {
    fun seal(localId: String, plaintext: String): String
    fun open(localId: String, ciphertext: String): String
}

internal class KeystoreSyncVault(
    private val alias: String = "kiani_sync_vault_v1"
) : SyncVault {
    private var loaded: SecretKey? = null

    private fun key(create: Boolean): SecretKey = synchronized(KeystoreSyncVault::class.java) {
        loaded?.let { return@synchronized it }
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { key ->
            loaded = key
            return@synchronized key
        }
        if (!create || ks.containsAlias(alias)) throw java.security.InvalidKeyException("Kiani vault unavailable")
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build())
        }.generateKey().also { loaded = it }
    }
    override fun seal(localId: String, plaintext: String) = SyncCrypto.seal(key(true), "kiani-vault-v1:$localId", plaintext)
    override fun open(localId: String, ciphertext: String) = SyncCrypto.open(key(false), "kiani-vault-v1:$localId", ciphertext)
}

/** Two separate secrets: the recovery credential rotates; the data key never goes to the server. */
internal data class RecoveryKit(val accountId: String, val secret: String, val dataKey: String) {
    init { require(listOf(accountId, secret, dataKey).all(SyncCrypto::validKey) && secret != dataKey) }
    override fun toString() = "RecoveryKit(redacted)"
    fun encode() = "KIANI1-$accountId-$secret-$dataKey"
    companion object {
        fun create() = RecoveryKit(SyncCrypto.random(), SyncCrypto.random(), SyncCrypto.random())
        fun parse(raw: String): RecoveryKit {
            val parts = raw.trim().split('-')
            require(parts.size == 4 && parts[0] == "KIANI1")
            return RecoveryKit(parts[1].lowercase(), parts[2].lowercase(), parts[3].lowercase())
        }
    }
}
