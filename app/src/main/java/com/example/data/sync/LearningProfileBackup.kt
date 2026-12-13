package com.example.data.sync

import com.example.data.local.KianiDatabase
import com.example.data.local.KianiRecord
import com.example.ui.pedagogy.profile.NativeProfileSection
import com.example.ui.pedagogy.profile.ProfileSnapshot
import com.example.ui.pedagogy.profile.RoomProfileStore
import com.example.ui.pedagogy.profile.SessionRecord
import org.json.JSONArray
import org.json.JSONObject

/** Logical section carried only inside Android's protected transport or the manual encrypted envelope. */
internal class LearningProfileBackup(private val database: KianiDatabase) {
    private val field = NativeProfileSection.FIELD
    private val format = "P1/E1"

    suspend fun addTo(body: JSONObject, account: String, rows: List<KianiRecord>) {
        val scoped = rows.filter { it.category == RoomProfileStore.CATEGORY }
        if (scoped.isEmpty()) return
        val snapshots = RoomProfileStore.forInstallation(database) { null }.exportForBackup(account, scoped)
        require(body.getJSONArray("records").length() + snapshots.size <= 5000)
        val entries = JSONArray()
        for (snapshot in snapshots) {
            val image = snapshot.checked(snapshot.owner)
            entries.put(JSONObject().put("profile", snapshot.owner.profile).put("grade", snapshot.owner.grade)
                .put("revision", image.revision).put("draft", image.draft ?: JSONObject.NULL)
                .put("current", image.finished ?: JSONObject.NULL).put("previous", image.previous ?: JSONObject.NULL))
        }
        body.put(field, JSONObject().put("version", 2).put("format", format).put("entries", entries))
    }

    fun parse(body: JSONObject, account: String): List<ProfileSnapshot>? {
        if (!body.has(field)) return null
        require(body.get("version") == 2)
        val section = body.getJSONObject(field)
        require(section.keys().asSequence().toSet() == setOf("version", "format", "entries"))
        require(section.get("version") == 2 && section.get("format") == format)
        val entries = section.getJSONArray("entries")
        require(entries.length() in 1..5000 && body.getJSONArray("records").length() + entries.length() <= 5000)
        val snapshots = (0 until entries.length()).map { index ->
            val entry = entries.getJSONObject(index)
            require(entry.keys().asSequence().toSet() == setOf("profile", "grade", "revision", "draft", "current", "previous"))
            val owner = RoomProfileStore.backupOwner(account, entry.get("profile") as String, entry.get("grade") as String)
            val revision = entry.get("revision")
            require(revision is Int || revision is Long)
            val number = (revision as Number).toLong()
            require(number in 1 until Long.MAX_VALUE)
            fun slot(key: String): String? {
                val value = entry.get(key)
                if (value == JSONObject.NULL) return null
                return (value as String).also { require(it.length in 1..1024) }
            }
            ProfileSnapshot.from(owner, SessionRecord(number, slot("draft"), slot("current"), slot("previous")))
        }
        require(snapshots.map { it.owner }.toSet().size == snapshots.size)
        return snapshots
    }

    suspend fun restore(account: String, snapshots: List<ProfileSnapshot>) {
        RoomProfileStore.forInstallation(database) { null }.importFromBackup(account, snapshots)
    }
}
