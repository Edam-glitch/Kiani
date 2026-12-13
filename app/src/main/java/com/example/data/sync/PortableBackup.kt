package com.example.data.sync

import java.io.ByteArrayOutputStream
import java.io.InputStream
import javax.crypto.spec.SecretKeySpec

/** Local file format: AES-256-GCM, random independent key, version-bound authenticated header. */
internal object PortableBackup {
    private const val prefix="KIANI-LOCAL1-"
    private const val header="KIANI-BACKUP1\n"
    private const val aad="kiani-portable-backup-v1"
    private const val maxBytes=2*KianiRoomSyncStore.maxBackupBytes+128
    fun createKey()=prefix+SyncCrypto.random()
    fun validKey(key:String)=key.trim().startsWith(prefix)&&SyncCrypto.validKey(key.trim().removePrefix(prefix))
    private fun secret(key:String):SecretKeySpec {
        require(validKey(key))
        return SecretKeySpec(SyncCrypto.bytes(key.trim().removePrefix(prefix)),"AES")
    }
    fun seal(key:String,raw:String):ByteArray {
        require(raw.toByteArray(Charsets.UTF_8).size in 1..KianiRoomSyncStore.maxBackupBytes)
        return (header+SyncCrypto.seal(secret(key),aad,raw)).toByteArray(Charsets.US_ASCII)
    }
    fun open(key:String,bytes:ByteArray):String {
        require(bytes.size in (header.length+56)..maxBytes)
        val text=bytes.toString(Charsets.US_ASCII)
        require(text.startsWith(header))
        return SyncCrypto.open(secret(key),aad,text.removePrefix(header),maxBytes).also {
            require(it.toByteArray(Charsets.UTF_8).size in 1..KianiRoomSyncStore.maxBackupBytes)
        }
    }
    fun readBounded(input:InputStream):ByteArray {
        val out=ByteArrayOutputStream()
        val buffer=ByteArray(8192)
        while(true) {
            val n=input.read(buffer)
            if(n<0)break
            require(out.size()+n<=maxBytes)
            out.write(buffer,0,n)
        }
        return out.toByteArray()
    }
}
