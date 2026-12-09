package com.example.data.sync

import com.example.data.identity.KianiIdentity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal class SyncHttpError(val status: Int) : IllegalStateException("Servicio de sincronización: HTTP $status")
internal fun interface SyncTransport {
    suspend fun request(path: String, body: JSONObject?, token: String?): JSONObject
}

internal class HttpsSyncTransport(private val origin: String): SyncTransport {
    init { require(Regex("https://[A-Za-z0-9.-]+").matches(origin)) }
    override suspend fun request(path:String,body:JSONObject?,token:String?):JSONObject=withContext(Dispatchers.IO) {
        require(path in setOf("enroll","challenge","login","recover","recovery-preview","snapshot","wallet","wallet/consumptions","buy","consume","credit","claim","academic/catalog","academic/start","academic/hint","academic/submit"))
        val c=URL("$origin/v1/$path").openConnection() as HttpsURLConnection
        try {
            c.instanceFollowRedirects=false
            c.connectTimeout=12_000;c.readTimeout=20_000
            c.requestMethod=if(body==null)"GET" else "POST"
            c.setRequestProperty("Accept","application/json")
            token?.let { c.setRequestProperty("Authorization","Bearer $it") }
            if(body!=null) {
                val bytes=body.toString().toByteArray(Charsets.UTF_8);require(bytes.size<=1_004_096)
                c.doOutput=true;c.setRequestProperty("Content-Type","application/json")
                c.setFixedLengthStreamingMode(bytes.size);c.outputStream.use { it.write(bytes) }
            }
            val status=c.responseCode
            if(status !in 200..299)throw SyncHttpError(status)
            val out=ByteArrayOutputStream()
            c.inputStream.use { stream ->
                val buf=ByteArray(8192)
                while(true) { val n=stream.read(buf);if(n<0)break;require(out.size()+n<=1_004_096);out.write(buf,0,n) }
            }
            JSONObject(out.toString("UTF-8"))
        } finally { c.disconnect() }
    }
}
internal interface DeviceSigner {
    fun publicKey():ByteArray
    fun sign(challenge:ByteArray):ByteArray
}
internal object AndroidDeviceSigner:DeviceSigner {
    override fun publicKey()=KianiIdentity.publicKey()
    override fun sign(challenge:ByteArray)=KianiIdentity.signChallenge(challenge)
}

internal class KianiSyncCoordinator(private val store:KianiRoomSyncStore,private val transport:SyncTransport,
                                   private val signer:DeviceSigner=AndroidDeviceSigner) {
    private fun obj(vararg fields:Pair<String,Any>)=JSONObject().apply { fields.forEach { (k,v)->put(k,v) } }
    private suspend fun login(b:SyncBinding):String {
        val c=transport.request("challenge",obj("accountId" to b.remoteId,"keyId" to b.keyId),null).getString("challenge")
        require(SyncCrypto.validKey(c))
        return transport.request("login",obj("accountId" to b.remoteId,"keyId" to b.keyId,
            "challenge" to c,"signature" to SyncCrypto.hex(signer.sign(SyncCrypto.bytes(c)))),null).getString("token")
    }
    // Fetch bounded pages; only publish a complete wallet. Persist the cursor so a
    // network interruption or pilot rate limit does not force a full restart.
    private suspend fun completeWallet(id:String,initial:JSONObject,token:String) {
        val first=initial.optJSONObject("consumptionCursor")
        if(first==null){store.saveWallet(id,initial);return}
        val firstRows=initial.getJSONArray("consumptions")
        require(firstRows.length() in 1..100)
        val fingerprint=first.toString()+":"+firstRows.toString()
        val previous=store.receiptStage(id)?.takeIf { it.optString("first")==fingerprint }
        val stage=previous?:JSONObject().put("first",fingerprint)
            .put("rows",JSONArray(firstRows.toString())).put("cursor",first)
        val rows=stage.getJSONArray("rows")
        val ids=mutableSetOf<String>()
        for(i in 0 until rows.length())require(ids.add(rows.getJSONObject(i).getString("id")))
        var cursor=stage.getJSONObject("cursor")
        store.saveReceiptStage(id,stage)
        repeat(20){
            val page=transport.request("wallet/consumptions",cursor,token)
            val received=page.getJSONArray("consumptions")
            require(received.length()<=100)
            val next=page.optJSONObject("consumptionCursor")
            if(next!=null){
                require(received.length()>0)
                val time=next.getLong("createdAt");val prior=cursor.getLong("createdAt")
                require(time>prior || (time==prior && next.getString("id")>cursor.getString("id")))
            }
            for(i in 0 until received.length()){
                val row=received.getJSONObject(i)
                require(ids.add(row.getString("id")))
                rows.put(row)
            }
            if(next==null){
                initial.put("consumptions",rows).remove("consumptionCursor")
                store.saveWallet(id,initial)
                return
            }
            cursor=next;stage.put("cursor",cursor);store.saveReceiptStage(id,stage)
        }
        throw IllegalStateException("Historial pendiente; vuelve a sincronizar para continuar.")
    }
    suspend fun connected(id:String)=store.binding(id)!=null
    suspend fun enroll(id:String,kit:RecoveryKit,keyId:String) {
        require(store.activeId()==id && store.binding(id)==null && SyncCrypto.validKey(keyId))
        transport.request("enroll",obj("accountId" to kit.accountId,"keyId" to keyId,
            "publicKey" to SyncCrypto.hex(signer.publicKey()),"secret" to kit.secret,"consent" to "encrypted-sync-v1"),null)
        store.saveBinding(id,SyncBinding(kit.accountId,keyId,kit.dataKey))
        synchronize(id)
    }
    suspend fun recover(old:RecoveryKit,next:RecoveryKit):String {
        require(old.accountId==next.accountId && old.dataKey==next.dataKey && old.secret!=next.secret)
        // Validate the encrypted backup and local conflict before rotating credentials.
        val preview=try {
            transport.request("recovery-preview",obj("accountId" to old.accountId,"secret" to old.secret),null)
        } catch(e:SyncHttpError) {
            if(e.status!=400)throw e
            // A prior rotation may have committed despite a lost response. The saved
            // replacement kit must prove access to the same encrypted backup first.
            transport.request("recovery-preview",obj("accountId" to next.accountId,"secret" to next.secret),null)
        }
        val rev=preview.getLong("revision");require(rev>0) { "No existe copia remota" }
        val raw=SyncCrypto.snapshotOpen(old.dataKey,old.accountId,rev,preview.getString("ciphertext"))
        store.validateRestore(raw)
        val response=transport.request("recover",obj("accountId" to old.accountId,"secret" to old.secret,
            "newSecret" to next.secret,"publicKey" to SyncCrypto.hex(signer.publicKey()),"expectedRevision" to rev),null)
        val b=SyncBinding(old.accountId,response.getString("keyId"),old.dataKey,rev)
        return store.restore(raw,b)
    }
    suspend fun synchronize(id:String) {
        val b=requireNotNull(store.binding(id));require(store.activeId()==id)
        val token=login(b)
        val local=store.snapshot(id);val digest=SyncCrypto.digest(local)
        val remote=transport.request("snapshot",null,token);val rev=remote.getLong("revision")
        if(rev<b.revision)throw SyncConflict()
        if(rev>0) {
            val raw=SyncCrypto.snapshotOpen(b.dataKey,b.remoteId,rev,remote.getString("ciphertext"))
            val remoteDigest=SyncCrypto.digest(raw)
            if(remoteDigest==digest) {
                store.saveBinding(id,b.copy(revision=rev,digest=digest))
                completeWallet(id,transport.request("claim",JSONObject(),token),token);return
            }
            if(rev!=b.revision) {
                if(digest!=b.digest||JSONObject(raw).getString("localId")!=id)throw SyncConflict()
                store.restore(raw,b.copy(revision=rev),digest)
                completeWallet(id,transport.request("claim",JSONObject(),token),token);return
            }
            if(remoteDigest!=b.digest)throw SyncConflict()
        }
        if(rev==0L||digest!=b.digest) {
            require(local.toByteArray(Charsets.UTF_8).size<=480_000)
            val encrypted=SyncCrypto.snapshotSeal(b.dataKey,b.remoteId,rev+1,local)
            val receipt=transport.request("snapshot",obj("expectedRevision" to rev,"ciphertext" to encrypted),token)
            require(receipt.getLong("revision")==rev+1)
            store.saveBinding(id,b.copy(revision=rev+1,digest=digest))
        }
        completeWallet(id,transport.request("claim",JSONObject(),token),token)
    }
    suspend fun wallet(id:String):JSONObject?=store.wallet(id)
    suspend fun refreshWallet(id:String) {
        val token=login(requireNotNull(store.binding(id)))
        completeWallet(id,transport.request("claim",JSONObject(),token),token)
    }
    suspend fun buy(id:String,item:String) {
        val op=store.pending(id,"buy",item)
        val token=login(requireNotNull(store.binding(id)))
        completeWallet(id,transport.request("buy",obj("itemId" to item,"operationId" to op),token),token)
        store.finish(id,"buy",item,op)
    }
    suspend fun consume(id:String,item:String) {
        val op=store.pending(id,"consume",item)
        val token=login(requireNotNull(store.binding(id)))
        completeWallet(id,transport.request("consume",obj("itemId" to item,"operationId" to op),token),token)
        // The server receipt is retained and reapplied idempotently by Room if the app is interrupted.
        store.finish(id,"consume",item,op)
    }
    suspend fun academic(id:String,route:String,body:JSONObject):JSONObject {
        require(route in setOf("catalog","start","hint","submit"))
        val token=login(requireNotNull(store.binding(id)))
        val result=transport.request("academic/$route",body,token)
        // A completed result is durable even if this subsequent refresh fails.
        if(route=="submit"||route=="hint") {
            try { completeWallet(id,transport.request("claim",JSONObject(),token),token) }
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(_:Exception){ /* refresh on next sync; do not lose the confirmed result */ }
        }
        return result
    }
    suspend fun claim(id:String,evidenceId:String) {
        val token=login(requireNotNull(store.binding(id)))
        completeWallet(id,transport.request("credit",obj("evidenceId" to evidenceId),token),token)
    }
}
