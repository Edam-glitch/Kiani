package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager
import com.example.data.model.MochiGameDevicePolicy

internal object MochiGameCompatibility {
    fun status(context: Context, gameId: String): MochiGameDevicePolicy.Status {
        if (MochiGameDevicePolicy.tier(gameId) == MochiGameDevicePolicy.Tier.LIGHT)
            return MochiGameDevicePolicy.Status.AVAILABLE
        return runCatching {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val memory = ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
            MochiGameDevicePolicy.status(gameId, memory.totalMem, memory.availMem,
                manager.isLowRamDevice, memory.lowMemory, power?.isPowerSaveMode == true)
        }.getOrDefault(MochiGameDevicePolicy.Status.UNSUPPORTED)
    }

    fun message(status: MochiGameDevicePolicy.Status): String? = when(status) {
        MochiGameDevicePolicy.Status.AVAILABLE -> null
        MochiGameDevicePolicy.Status.UNSUPPORTED -> "Juego no disponible para tu dispositivo"
        MochiGameDevicePolicy.Status.TEMPORARILY_UNAVAILABLE -> "Memoria insuficiente en este momento o ahorro de batería activado. Intenta de nuevo."
    }
}
