package com.example.data.ai

/** Conservative runtime admission, not a guarantee of model speed or device compatibility. */
internal object LocalInferenceBudget {
    private const val MIB = 1024L * 1024L
    private const val MAX_MODEL_BYTES = 8L * 1024 * MIB

    data class Memory(val totalMiB: Long, val availableMiB: Long, val reserveMiB: Long,
                      val lowMemory: Boolean, val supportedAbi: Boolean)

    fun allows(memory: Memory, modelBytes: Long, minimumTotalMiB: Long): Boolean {
        if (!memory.supportedAbi || memory.lowMemory || modelBytes !in 1..MAX_MODEL_BYTES ||
            minimumTotalMiB <= 0 || memory.totalMiB < minimumTotalMiB ||
            memory.availableMiB !in 0..memory.totalMiB || memory.reserveMiB < 256) return false
        val weightsMiB = (modelBytes + MIB - 1) / MIB
        // Leave room for context buffers, native scratch space and UI.
        val requiredMiB = maxOf(768L, weightsMiB + weightsMiB / 2 + 384)
        return memory.availableMiB - memory.reserveMiB >= requiredMiB
    }

    /** Prefer larger verified installed chat weights only when current RAM permits.
     * Size is a resource tier, not a measured quality ranking. Stable tie by ID.
     */
    fun <T> bestInstalled(memory: Memory, candidates: List<T>, bytes: (T) -> Long,
                          minimumRam: (T) -> Long, id: (T) -> String): T? =
        candidates.filter { allows(memory,bytes(it),minimumRam(it)) }
            .sortedWith(compareByDescending<T> { bytes(it) }.thenBy { id(it) })
            .firstOrNull()

    fun allowsDownload(freeBytes: Long, modelBytes: Long): Boolean =
        modelBytes in 1..MAX_MODEL_BYTES && freeBytes >= modelBytes * 2 + 256 * MIB
}
