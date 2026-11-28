package com.example.data.ai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import android.os.Process

/**
 * Experimental candidate selection only; does not download or execute a model.
 * Thresholds are conservative starting hypotheses, not certified device support.
 * Recheck memory immediately before loading and keep core education independent.
 */
internal object LocalModelPolicy {
    data class Candidate(
        val modelId: String,
        val minTotalMiB: Long,
        val minAvailableMiB: Long,
        val minFreeStorageMiB: Long,
        val contextTokens: Int
    )

    val candidates = listOf(
        Candidate("Qwen/Qwen2.5-0.5B-Instruct", 1600, 850, 900, 768),
        Candidate("Qwen/Qwen3-0.6B", 2500, 1150, 1200, 1024),
        Candidate("Qwen/Qwen3.5-0.8B", 3400, 1500, 1600, 1024),
        Candidate("Qwen/Qwen2.5-1.5B-Instruct", 5000, 2300, 2600, 1536),
        Candidate("Qwen/Qwen3-4B-Instruct-2507", 6800, 4000, 5000, 2048)
    )

    data class Resources(
        val totalMiB: Long,
        val availableMiB: Long,
        val systemReserveMiB: Long,
        val freeStorageMiB: Long,
        val lowMemory: Boolean,
        val supported64BitAbi: Boolean
    )

    fun choose(resources: Resources, verifiedModelIds: Set<String>): Candidate? {
        if (resources.lowMemory || !resources.supported64BitAbi ||
            resources.systemReserveMiB < 0 || resources.availableMiB > resources.totalMiB ||
            resources.totalMiB <= 0 || resources.availableMiB < 0) return null
        val usableMiB = (resources.availableMiB - resources.systemReserveMiB).coerceAtLeast(0)
        return candidates.lastOrNull {
            it.modelId in verifiedModelIds &&
                resources.totalMiB >= it.minTotalMiB &&
                usableMiB >= it.minAvailableMiB &&
                resources.freeStorageMiB >= it.minFreeStorageMiB
        }
    }

    fun readResources(context: Context): Resources? = runCatching {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return null
        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        val mib = 1024L * 1024L
        Resources(
            totalMiB = memory.totalMem / mib,
            availableMiB = memory.availMem / mib,
            systemReserveMiB = maxOf(256L, memory.threshold / mib),
            freeStorageMiB = StatFs(context.filesDir.absolutePath).availableBytes / mib,
            lowMemory = memory.lowMemory,
            supported64BitAbi = Process.is64Bit() && Build.SUPPORTED_64_BIT_ABIS.any { it == "arm64-v8a" || it == "x86_64" }
        )
    }.getOrNull()
}
