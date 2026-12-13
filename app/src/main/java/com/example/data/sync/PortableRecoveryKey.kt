package com.example.data.sync

import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** A bearer backup: its complete text contains both ciphertext and its key.
 * Anyone holding it can open it. Never log it or use it as a server credential.
 */
internal object PortableRecoveryKey {
    private const val prefix="KIANI-LLAVE1-"
    private const val maxRaw=480_000
    // Leave headroom for Android's clipboard Binder transaction limit.
    const val maxChars=250_000
    private val aad="kiani-portable-key-v1".toByteArray(Charsets.US_ASCII)
    private const val flags=Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
    class TooLarge:IllegalArgumentException("Portable key exceeds clipboard limit")
    fun validFormat(value:String):Boolean {
        val s=value.trim()
        return s.length in (prefix.length+80)..maxChars && s.startsWith(prefix) &&
            s.substring(prefix.length).all{it in 'A'..'Z'||it in 'a'..'z'||it in '0'..'9'||it=='-'||it=='_'}
    }
    fun seal(raw:String):String {
        val plain=raw.toByteArray(Charsets.UTF_8)
        if (plain.size > maxRaw) throw TooLarge()
        require(plain.isNotEmpty())
        val compressed=ByteArrayOutputStream().also { out ->
            GZIPOutputStream(out).use{it.write(plain)}
        }.toByteArray()
        val key=ByteArray(32).also{SecureRandom().nextBytes(it)}
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        try {
            cipher.init(Cipher.ENCRYPT_MODE,SecretKeySpec(key,"AES"))
            cipher.updateAAD(aad)
            require(cipher.iv.size==12)
            val text=prefix+Base64.encodeToString(key+cipher.iv+cipher.doFinal(compressed),flags)
            if(text.length>maxChars)throw TooLarge()
            return text
        }finally{key.fill(0)}
    }
    fun open(value:String):String {
        require(validFormat(value))
        val encoded=value.trim().removePrefix(prefix)
        val bytes=Base64.decode(encoded,flags)
        require(Base64.encodeToString(bytes,flags)==encoded && bytes.size>=60)
        val key=bytes.copyOfRange(0,32)
        try {
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,SecretKeySpec(key,"AES"),GCMParameterSpec(128,bytes.copyOfRange(32,44)))
            cipher.updateAAD(aad)
            val compressed=cipher.doFinal(bytes.copyOfRange(44,bytes.size))
            val out=ByteArrayOutputStream()
            GZIPInputStream(ByteArrayInputStream(compressed)).use{input->
                val buffer=ByteArray(8192)
                while(true){
                    val n=input.read(buffer)
                    if(n<0)break
                    require(out.size()+n<=maxRaw)
                    out.write(buffer,0,n)
                }
            }
            require(out.size()>0)
            return out.toString("UTF-8")
        }finally{key.fill(0);bytes.fill(0)}
    }
}
