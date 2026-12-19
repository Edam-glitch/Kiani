package com.example.ui.pedagogy.profile

import org.json.JSONObject

/** Canonical confirmed and draft P1 slots for an authenticated encryption envelope. */
internal object ConnectedProfileArchive {
    const val FORMAT = "KIANI-CONNECTED-P1-1"

    fun encode(image: ProfileSnapshot): String {
        val record = image.checked(image.owner)
        require(record.revision > 0 && image.owner.account.startsWith("google:") && image.owner.profile == "student")
        return JSONObject().put("format", FORMAT).put("account", image.owner.account)
            .put("grade", image.owner.grade).put("revision", record.revision)
            .put("draft", record.draft ?: JSONObject.NULL)
            .put("current", record.finished ?: JSONObject.NULL)
            .put("previous", record.previous ?: JSONObject.NULL).toString()
    }

    fun isProfile(raw: String): Boolean = runCatching { JSONObject(raw).optString("format") == FORMAT }.getOrDefault(false)

    fun owner(raw: String): ProfileOwner {
        require(raw.length in 1..8192)
        val json = JSONObject(raw)
        require(json.getString("format") == FORMAT)
        val account = json.getString("account")
        require(account.startsWith("google:"))
        return ConnectedProfileStore.owner(account.removePrefix("google:"), json.getString("grade"))
    }

    fun decode(expected: ProfileOwner, raw: String): ProfileSnapshot {
        require(owner(raw) == expected)
        val json = JSONObject(raw)
        require(json.keys().asSequence().toSet() == setOf("format", "account", "grade", "revision", "draft", "current", "previous"))
        val revision = json.get("revision")
        require(revision is Int || revision is Long)
        fun slot(key: String): String? {
            val value = json.get(key)
            if (value == JSONObject.NULL) return null
            return (value as String).also { require(it.length in 1..1024) }
        }
        val number = (revision as Number).toLong()
        require(number in 1 until Long.MAX_VALUE)
        return ProfileSnapshot.from(expected, SessionRecord(number, slot("draft"), slot("current"), slot("previous")))
    }
}
