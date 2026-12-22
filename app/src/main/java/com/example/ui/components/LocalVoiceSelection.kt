package com.example.ui.components

/** Negative scores exclude remote, uninstalled or non-Spanish voices. */
internal fun <T> selectLocalVoice(
    voices: Collection<T>,
    rank: (T) -> Int,
    activate: (T) -> Boolean
): Boolean = voices.mapNotNull { voice ->
    val score = try { rank(voice) } catch (_: RuntimeException) { return@mapNotNull null }
    if (score < 0) null else voice to score
}.sortedByDescending { it.second }.any { (voice, _) ->
    try { activate(voice) } catch (_: RuntimeException) { false }
}
