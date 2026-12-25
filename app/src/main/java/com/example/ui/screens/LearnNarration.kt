package com.example.ui.screens

internal fun restoredLearnValue(saved: Any, owner: String, grade: String): Any? {
    if (saved !is List<*> || saved.size != 3 || saved[0] != owner || saved[1] != grade) return null
    return saved[2]
}

internal fun restoredNarrationSpeed(saved: Any, owner: String, grade: String): Float? {
    return (restoredLearnValue(saved, owner, grade) as? Float)?.takeIf { it == .8f || it == .95f || it == 1.15f }
}

internal fun restoreLibraryOpen(saved: Any, owner: String, grade: String): Boolean =
    restoredLearnValue(saved, owner, grade) == true
