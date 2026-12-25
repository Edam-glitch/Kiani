package com.example

internal data class PendingPractice(val courseId: String, val recall: Boolean) {
    fun save(owner: String?, grade: String?): List<Any>? {
        if (owner.isNullOrBlank() || grade == null) return null
        return listOf(owner, grade, courseId, recall)
    }

    companion object {
        fun restore(saved: Any, owner: String?, grade: String?, knownCourse: (String) -> Boolean): PendingPractice? {
            if (owner.isNullOrBlank() || grade == null || saved !is List<*> || saved.size != 4) return null
            if (saved[0] != owner || saved[1] != grade) return null
            val id = saved[2] as? String ?: return null
            val recall = saved[3] as? Boolean ?: return null
            return if (knownCourse(id)) PendingPractice(id, recall) else null
        }
    }
}
