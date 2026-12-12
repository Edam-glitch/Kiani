package com.example.domain.pedagogy.profile

/** Optional local transport. No text answers, names, timing, keys, or computed scores.
 * Validation detects structural mistakes; account binding and integrity belong to storage.
 */
object CheckpointCodec {
    fun encode(checkpoint: ProfileCheckpoint): String {
        ProfileEngine.resume(checkpoint)
        return buildString {
            append("P1|${checkpoint.grade}|${checkpoint.attempt}|${checkpoint.responses.size}")
            for (response in checkpoint.responses) {
                append('|').append(response.promptId).append(':')
                append(response.selections.sorted().joinToString(","))
            }
        }
    }

    fun decode(value: String): ProfileCheckpoint {
        require(value.length in 1..1024)
        val parts = value.split('|')
        require(parts.size in 4..(4 + ProfileEngine.MAX_STEPS) && parts[0] == "P1")
        require(parts[3].toIntOrNull() == parts.size - 4)
        val attempt = requireNotNull(parts[2].toIntOrNull())
        val responses = parts.drop(4).mapIndexed { step, part ->
            val fields = part.split(':')
            require(fields.size == 2)
            val picks = if (fields[1].isEmpty()) emptyList()
                else fields[1].split(',').map { requireNotNull(it.toIntOrNull()) }
            Response(step, fields[0], picks)
        }
        val checkpoint = ProfileCheckpoint(parts[1], attempt, responses)
        require(encode(checkpoint) == value)
        return checkpoint
    }
}
