package com.example.data.sync

import android.content.Context
import android.util.AtomicFile
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.nio.channels.FileLock
import java.security.MessageDigest

/** Game-local JSON only. Never imports wallet data or arbitrary file paths. */
internal class ArcadeSaveBridge(private val directory:File) {
    constructor(context:Context):this(directory(context))
    companion object {
        val games=setOf("obby","city","farm","tycoon","heist")
        private const val maxBytes=48_000
        fun scope(id:String)=MessageDigest.getInstance("SHA-256")
            .digest(("kiani-arcade-profile-v1:"+id).toByteArray(Charsets.UTF_8))
            .joinToString(""){"%02x".format(it.toInt() and 255)}
        fun validRecord(id:String,payload:String) {
            require(id in games || id=="heist-previous")
            require(payload.toByteArray(Charsets.UTF_8).size in 2..maxBytes)
            JSONObject(payload)
        }
        fun directory(context:Context)=File(context.noBackupFilesDir,"kiani-guest-arcade-v1")
        fun lock(directory:File,scope:String):SaveLock {
            require(scope.matches(Regex("[0-9a-f]{64}")));check(directory.mkdirs()||directory.isDirectory)
            val file=RandomAccessFile(File(directory,"$scope.lock"),"rw")
            try {return SaveLock(file,file.channel.tryLock()?:throw SyncConflict())}
            catch(e:Exception){file.close();throw SyncConflict()}
        }
    }
    internal class SaveLock(private val file:RandomAccessFile,private val lock:FileLock):AutoCloseable {
        override fun close(){try{lock.release()}finally{file.close()}}
    }
    private fun file(id:String,game:String):File {
        require(game in games||game=="heist-previous")
        val name=if(game=="heist-previous")"kiani-heist-${scope(id)}-v1.previous" else "kiani-$game-${scope(id)}-v1.json"
        return File(directory,name).also {require(it.canonicalFile.parentFile==directory.canonicalFile)}
    }
    fun read(id:String):Map<String,String> = (games+"heist-previous").mapNotNull { game ->
        val f=file(id,game)
        if(!f.exists())null else {
            require(f.isFile&&f.length() in 2..maxBytes.toLong())
            val raw=f.readText();validRecord(game,raw);game to raw
        }
    }.toMap()
    fun locked(id:String)=lock(directory,scope(id))
    /** Preserve previous copies; reject divergent files rather than overwrite. */
    fun materialize(id:String,incoming:Map<String,String>,expected:Map<String,String>) {
        incoming.forEach(::validRecord)
        val current=read(id)
        if(current.any{(game,value)->value!=incoming[game]&&value!=expected[game]})throw SyncConflict()
        for((game,raw) in incoming) {
            if(current[game]==raw)continue
            val target=file(id,game)
            if(current[game]!=null) {
                val backup=File(directory,target.name+"."+SyncCrypto.digest(requireNotNull(current[game]))+".backup")
                if(!backup.exists())target.copyTo(backup)
            }
            val atomic=AtomicFile(target);val out=atomic.startWrite()
            try {out.write(raw.toByteArray(Charsets.UTF_8));atomic.finishWrite(out)}
            catch(e:Exception){atomic.failWrite(out);throw e}
        }
    }
}
