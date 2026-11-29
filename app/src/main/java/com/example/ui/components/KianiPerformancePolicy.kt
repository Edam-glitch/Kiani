package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Device capabilities, not student characteristics. No persistence or telemetry. */
internal object KianiPerformancePolicy {
    // Legacy constant retained for source compatibility; not a device admission threshold.
    const val THREE_GIB: Long = 3L * 1024L * 1024L * 1024L
    const val REFERENCE_RAM_GIB: Int = 4
    fun lightweight(lowRam: Boolean, totalRam: Long, powerSave: Boolean): Boolean =
        lowRam || totalRam <= 0L || powerSave
    /** Native arcade is optional; never start it with unknown RAM or active memory pressure. */
    fun allowNativeArcade(lowRam: Boolean, totalRam: Long, availableRam: Long, lowMemory: Boolean, powerSave: Boolean): Boolean =
        totalRam > 0L && availableRam in (768L * 1024L * 1024L)..totalRam &&
            !lowMemory && !lightweight(lowRam, totalRam, powerSave)

    fun wardrobePageSize(lightweight: Boolean): Int = if (lightweight) 6 else 12
}

@Composable
internal fun rememberLightweightGraphics(): Boolean {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val memory = ActivityManager.MemoryInfo()
        manager?.getMemoryInfo(memory)
        KianiPerformancePolicy.lightweight(manager?.isLowRamDevice == true, memory.totalMem, power?.isPowerSaveMode == true)
    }
}
