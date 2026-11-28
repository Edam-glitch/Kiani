package com.example.data.model

/**
 * Conservative initial tiers: demanding or unmeasured 3D titles stay restricted
 * until physical-device testing establishes a lower requirement.
 * Android totalMem measures usable physical RAM, not advertised expansion.
 */
object MochiGameDevicePolicy {
    const val THREE_GIB = 3L * 1024L * 1024L * 1024L
    private const val AVAILABLE_FLOOR = 768L * 1024L * 1024L

    enum class Tier { LIGHT, HEAVY }
    enum class Status { AVAILABLE, UNSUPPORTED, TEMPORARILY_UNAVAILABLE }

    fun tier(gameId: String): Tier = when (gameId) {
        "drawing" -> Tier.LIGHT
        else -> Tier.HEAVY
    }

    fun status(gameId: String, totalRam: Long, availableRam: Long, lowRamDevice: Boolean,
               lowMemory: Boolean, powerSave: Boolean): Status {
        if (tier(gameId) == Tier.LIGHT) return Status.AVAILABLE
        if (lowRamDevice || totalRam <= THREE_GIB) return Status.UNSUPPORTED
        if (lowMemory || availableRam < AVAILABLE_FLOOR || powerSave) return Status.TEMPORARILY_UNAVAILABLE
        return Status.AVAILABLE
    }
}
