package com.example.data.sync

import androidx.room.withTransaction
import com.example.data.local.EducationalRecords
import com.example.data.local.KianiDatabase
import com.example.data.local.KianiRecord
import com.example.data.model.EducationLevels
import com.example.data.model.ShopCatalog
import com.example.data.security.RegistrationPolicy
import com.example.ui.pedagogy.profile.RoomProfileStore
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class SyncBinding(val remoteId: String, val keyId: String, val dataKey: String,
                                val revision: Long = 0, val digest: String = "") {
    init { require(listOf(remoteId, keyId, dataKey).all(SyncCrypto::validKey) && revision >= 0) }
    override fun toString() = "SyncBinding(redacted)"
    fun json() = JSONObject().put("remoteId", remoteId).put("keyId", keyId).put("dataKey", dataKey)
        .put("revision", revision).put("digest", digest)
    companion object {
        fun read(j: JSONObject) = SyncBinding(j.getString("remoteId"), j.getString("keyId"), j.getString("dataKey"),
            j.getLong("revision"), j.getString("digest"))
    }
}

internal class SyncConflict : IllegalStateException("Hay cambios en ambos dispositivos. Se conservó el progreso local.")

internal class KianiRoomSyncStore(private val db: KianiDatabase, private val vault: SyncVault,
    private val arcade: ArcadeSaveBridge? = null, private val practice: ScopedPracticeBackup? = null) {
    private val dao = db.records()
    private val education = EducationalRecords(db)
    private val learningProfile = LearningProfileBackup(db)
    private val backupCategories get() = categories + "local_wallet"
    // Never export identity, wallet cache, pending receipts, private keys or service tokens.
    private val categories = setOf("profile", "diagnostic", "pet", "local_topic", "local_practice", "pet_effect", "arcade_save")
    suspend fun activeId() = dao.get("installation", "identity", "active")?.payload
    suspend fun binding(id: String): SyncBinding? = dao.get(id,"sync_meta","binding")?.let {
        SyncBinding.read(JSONObject(vault.open(id,it.payload)))
    }
    suspend fun saveBinding(id: String, b: SyncBinding) = db.withTransaction {
        require(activeId()==id)
        put(id,"sync_meta","binding",vault.seal(id,b.json().toString()))
    }
    suspend fun snapshot(id: String): String {
        val lock=arcade?.locked(id)
        try {return db.withTransaction {captureArcade(id);export(id)}}finally{lock?.close()}
    }
    suspend fun snapshotForBackup(): String? {
        val id = activeId() ?: return null
        val lock = arcade?.locked(id)
        try {
            return db.withTransaction {
                require(activeId() == id)
                val all = dao.snapshot(id)
                val rows = all.filter { it.category in backupCategories }.map { education.decode(it) }
                val files = arcade?.read(id).orEmpty()
                val merged = if (files.isEmpty()) rows else
                    rows.filterNot { it.category == "arcade_save" && it.recordId in files } +
                        files.map { (game, raw) -> KianiRecord(id, "arcade_save", game, raw, 1) }
                val body = encode(id, merged, version = 2, practice = practice?.snapshot(id))
                learningProfile.addTo(body, id, all)
                if (practice != null) body.put("deviceSettings", practice.snapshotSettings(id))
                body.toString().also { require(it.toByteArray(Charsets.UTF_8).size <= maxBackupBytes) }
            }
        } finally { lock?.close() }
    }
    private suspend fun captureArcade(id:String) {
        val files=arcade?.read(id)?:return
        val known=dao.snapshot(id).filter{it.category=="arcade_save"}.associate{it.recordId to it.payload}
        for((game,raw) in files)if(known[game]!=raw)put(id,"arcade_save",game,raw)
    }
    private suspend fun export(id: String): String {
        val rows=dao.snapshot(id).filter { it.category in categories }.map { education.decode(it) }
        return encode(id, rows, version = 1).toString()
    }
    private fun encode(id: String, rows: List<KianiRecord>, version: Int, practice: JSONObject? = null): JSONObject {
        require(rows.size in 1..5000)
        require(rows.any { it.category=="profile" && it.recordId=="student" })
        val data=JSONArray()
        rows.forEach { data.put(JSONObject().put("category",it.category).put("id",it.recordId).put("payload",it.payload)) }
        return JSONObject().put("version",version).put("localId",id).put("records",data).apply {
            if (practice != null) put("practice", practice)
        }
    }
    private fun parse(raw: String, portable: Boolean = false): Pair<String,List<KianiRecord>> {
        require(raw.toByteArray(Charsets.UTF_8).size <= if (portable) maxBackupBytes else 480_000)
        val j=JSONObject(raw)
        val version = j.getInt("version")
        require(version == 1 || portable && version == 2)
        val allowed = if (version == 2) backupCategories else categories
        val id=j.getString("localId")
        require(UUID.fromString(id).toString()==id)
        val arr=j.getJSONArray("records")
        require(arr.length() in 1..5000)
        val rows=(0 until arr.length()).map { i ->
            val row=arr.getJSONObject(i)
            val c=row.getString("category")
            val k=row.getString("id")
            val payload=row.getString("payload")
            require(c in allowed && k.matches(Regex("[A-Za-z0-9_-]{1,128}")) && payload.length<=100_000)
            when(c) {
                "profile" -> {
                    require(k=="student")
                    val profile=JSONObject(payload)
                    require(RegistrationPolicy.nickname(profile.getString("nickname"))!=null)
                    EducationLevels.requireValid(profile.getString("educationLevel"))
                    if (profile.has("legacyVerifiedLevel")) EducationLevels.requireValid(profile.getString("legacyVerifiedLevel"))
                    require(profile.getBoolean("onboardingCompleted"))
                    profile.getBoolean("testCompleted")
                    require(profile.keys().asSequence().all { it in setOf("nickname","educationLevel","onboardingCompleted","testCompleted","dailyGoal","passingGrade","legacyVerifiedLevel") })
                }
                "diagnostic" -> if(k=="checkpoint") JSONArray(payload) else {require(k=="analysis");JSONObject(payload)}
                "pet" -> {require(k=="mochi");JSONObject(payload)}
                "arcade_save" -> ArcadeSaveBridge.validRecord(k,payload)
                "local_wallet" -> {
                    require(k == "state")
                    com.example.data.local.OfflineWallet.read(JSONObject(payload))
                }
                "pet_effect" -> { require(UUID.fromString(k).toString()==k); require(ShopCatalog.byId(JSONObject(payload).getString("item"))?.consumable==true) }
                else -> JSONObject(payload)
            }
            KianiRecord(id,c,k,payload,1)
        }
        require(rows.map { it.category to it.recordId }.distinct().size==rows.size)
        require(rows.count { it.category=="profile"&&it.recordId=="student" }==1)
        return id to rows
    }
    private suspend fun checkRestore(raw:String,id:String,rows:List<KianiRecord>,expectedLocalDigest:String?) {
        val existing=dao.snapshot(id).filter { it.category in categories }
        if(existing.isNotEmpty()) {
            val current=SyncCrypto.digest(export(id))
            if(current!=SyncCrypto.digest(raw) && current!=expectedLocalDigest) throw SyncConflict()
            val incoming=rows.map { it.category to it.recordId }.toSet()
            if(existing.any { (it.category to it.recordId) !in incoming }) throw SyncConflict()
        }
    }
    /** Local, user-held backup. Never creates remote credentials or overwrites different progress. */
    suspend fun restorePortable(raw:String):String {
        val (id,rows)=parse(raw, portable = true)
        val archive = JSONObject(raw)
        val profilesToRestore = learningProfile.parse(archive, id)
        val preferences = if (archive.has("practice")) archive.getJSONObject("practice") else null
        if (preferences != null) requireNotNull(practice).validate(id, preferences)
        val deviceSettings = if (archive.has("deviceSettings")) {
            require(archive.getInt("version") == 2)
            archive.getJSONObject("deviceSettings").also { requireNotNull(practice).validateSettings(it) }
        } else null
        val lock=arcade?.locked(id)
        try {return db.withTransaction {
            val active=activeId()
            if(active!=null && active!=id)throw SyncConflict()
            val profiles=dao.profileAccounts()
            if(active==null && profiles.isNotEmpty() && id !in profiles)throw SyncConflict()
            // Compare all existing rows including games; no update or deletion is allowed.
            val accountRows = dao.snapshot(id)
            val existing=accountRows.filter{it.category in backupCategories}.map { education.decode(it) }
            if (profilesToRestore != null && accountRows.isNotEmpty()) {
                if (active != id || profilesToRestore.toSet() != RoomProfileStore.forInstallation(db) { null }
                        .exportForBackup(id, accountRows).toSet()) throw SyncConflict()
            }
            val incomingRows=rows.associateBy{it.category to it.recordId}
            if(existing.any{incomingRows[it.category to it.recordId]?.payload!=it.payload})throw SyncConflict()
            // An existing profile must match exactly; a stale or newer divergent backup
            // cannot merge records, change balances or replace local work.
            if(existing.isNotEmpty() && existing.size!=rows.size)throw SyncConflict()
            val incoming=rows.filter{it.category=="arcade_save"}.associate{it.recordId to it.payload}
            if(arcade?.read(id)?.any{(k,v)->incoming[k]!=v}==true)throw SyncConflict()
            if(arcade==null && incoming.isNotEmpty())throw SyncConflict()
            rows.forEach {row -> if(dao.get(id,row.category,row.recordId)==null)education.insert(row)}
            if(active==null)put("installation","identity","active",id)
            // Decode through the same production repository before materializing files.
            val repository=com.example.data.local.KianiEducationRepository(db)
            val profile=repository.dashboard(id).first
            require(profile.dailyGoalLessons in 1L..20L && profile.passingGrade in 1.0..5.0)
            repository.learning(id)
            val answers=repository.loadAnswers(id)
            require(answers.size<=12 && answers.map{it.stepIndex}==answers.indices.toList() &&
                answers.all(com.example.data.repository.LocalDiagnosticQuestions::containsAnswer))
            if(profile.testCompleted)require(rows.any{it.category=="diagnostic"&&it.recordId=="analysis"})
            if (profilesToRestore != null && accountRows.isEmpty()) learningProfile.restore(id, profilesToRestore)
            education.migrate(id)
            arcade?.materialize(id,incoming,emptyMap())
            if (preferences != null) requireNotNull(practice).restore(id, preferences)
            if (deviceSettings != null) requireNotNull(practice).restoreSettings(id, deviceSettings)
            id
        }}finally{lock?.close()}
    }
    suspend fun validateRestore(raw:String) {
        val (id,rows)=parse(raw)
        val lock=arcade?.locked(id)
        try {db.withTransaction {if(activeId()==id)captureArcade(id);checkRestore(raw,id,rows,null)
            val incoming=rows.filter{it.category=="arcade_save"}.associate{it.recordId to it.payload}
            if(arcade?.read(id)?.any{(k,v)->incoming[k]!=v}==true)throw SyncConflict()
        }}finally{lock?.close()}
    }
    // Only restore into a new local account, an identical one, or the exact clean baseline.
    // Do not delete an omitted record or overwrite concurrent local work.
    suspend fun restore(raw: String, b: SyncBinding, expectedLocalDigest: String? = null): String {
        val (id,rows)=parse(raw)
        val lock=arcade?.locked(id)
        try {return db.withTransaction {
        if(activeId()==id)captureArcade(id)
        checkRestore(raw,id,rows,expectedLocalDigest)
        val previous=dao.snapshot(id).filter{it.category=="arcade_save"}.associate{it.recordId to it.payload}
        val incoming=rows.filter{it.category=="arcade_save"}.associate{it.recordId to it.payload}
        arcade?.materialize(id,incoming,previous)
        if(expectedLocalDigest!=null && activeId()!=id)throw SyncConflict()
        rows.forEach { row ->
            val old=dao.get(id,row.category,row.recordId)
            if(old==null) education.insert(row)
            else if(education.decode(old).payload!=row.payload) education.update(old, row.payload)
        }
        put("installation","identity","active",id)
        education.migrate(id)
        val digest=SyncCrypto.digest(export(id))
        put(id,"sync_meta","binding",vault.seal(id,b.copy(digest=digest).json().toString()))
        // Wallet cache is not a recoverable authority; require a fresh authenticated read.
        dao.delete(id,"sync_meta","wallet")
        dao.delete(id,"sync_meta","receipt_stage")
        id
        }}finally{lock?.close()}
    }
    // Installation-local encrypted recovery journal, independent of the active profile.
    // Never exported in portable or remote snapshots. No recovery runs automatically.
    suspend fun pendingRecovery(remoteId:String):JSONObject?=db.withTransaction {
        require(SyncCrypto.validKey(remoteId))
        dao.get("installation","sync_pending_recovery",remoteId)?.let {
            JSONObject(vault.open("pending-recovery:$remoteId",it.payload))
        }
    }
    suspend fun savePendingRecovery(remoteId:String,stage:JSONObject)=db.withTransaction {
        require(SyncCrypto.validKey(remoteId))
        put("installation","sync_pending_recovery",remoteId,vault.seal("pending-recovery:$remoteId",stage.toString()))
    }
    suspend fun clearPendingRecovery(remoteId:String,stage:JSONObject)=db.withTransaction {
        require(SyncCrypto.validKey(remoteId))
        val row=dao.get("installation","sync_pending_recovery",remoteId)
        if(row!=null && vault.open("pending-recovery:$remoteId",row.payload)==stage.toString())
            dao.delete("installation","sync_pending_recovery",remoteId)
    }
    suspend fun wallet(id:String): JSONObject?=dao.get(id,"sync_meta","wallet")?.payload?.let(::JSONObject)
    suspend fun receiptStage(id:String):JSONObject?=db.withTransaction {
        require(activeId()==id)
        dao.get(id,"sync_meta","receipt_stage")?.payload?.let(::JSONObject)
    }
    suspend fun saveReceiptStage(id:String,stage:JSONObject)=db.withTransaction {
        require(activeId()==id);put(id,"sync_meta","receipt_stage",stage.toString())
    }
    suspend fun clearReceiptStage(id:String)=db.withTransaction {
        require(activeId()==id);dao.delete(id,"sync_meta","receipt_stage")
    }
    data class PendingAction(val kind: String, val item: String, val operation: String)

    suspend fun saveWallet(id:String, wallet:JSONObject, action: PendingAction? = null) = db.withTransaction {
        require(activeId() == id)
        // A delayed retry must not overwrite a newer wallet or clear its pending action.
        if (action != null) {
            val key = "${action.kind}-${action.item}"
            check(dao.get(id, "sync_pending", key)?.payload == action.operation)
            if (action.kind == "consume") {
                val rows = wallet.getJSONArray("consumptions")
                val receiptId = "consume:${action.operation}"
                val index = (0 until rows.length()).singleOrNull {
                    rows.getJSONObject(it).getString("id") == receiptId
                }
                check(index != null && rows.getJSONObject(index).getString("item") == action.item) {
                    "Falta el recibo del consumo. Vuelve a sincronizar."
                }
            }
            dao.delete(id, "sync_pending", key)
        }
        put(id,"sync_meta","wallet",wallet.toString())
        dao.delete(id,"sync_meta","receipt_stage")
    }
    suspend fun pending(id:String,kind:String,item:String):String=db.withTransaction {
        require(activeId()==id)
        val key="$kind-$item"
        dao.get(id,"sync_pending",key)?.payload ?: UUID.randomUUID().toString().also { put(id,"sync_pending",key,it) }
    }
    suspend fun finish(id:String,kind:String,item:String,operation:String)=db.withTransaction {
        require(activeId()==id)
        val key="$kind-$item"
        if(dao.get(id,"sync_pending",key)?.payload==operation)dao.delete(id,"sync_pending",key)
    }
    companion object {
        const val maxBackupBytes = 2_000_000
    }

    private suspend fun put(id:String,category:String,key:String,value:String) {
        val old=dao.get(id,category,key)
        if(old==null)dao.insert(KianiRecord(id,category,key,value,1))
        else check(dao.update(id,category,key,value,old.revision)==1)
    }
}
