package com.example.data.model

import org.junit.Assert.*
import org.junit.Test

class MochiGameDevicePolicyTest {
    private val gib = 1024L * 1024L * 1024L
    @Test fun heavyGamesRejectThreeGiBOrLess() {
        for (id in listOf("obby", "racing", "mochi-heist", "supermarket", "survival", "zombie", "craft")) {
            for (ram in listOf(0L, 2*gib, 3*gib)) {
                assertEquals(MochiGameDevicePolicy.Status.UNSUPPORTED,
                    MochiGameDevicePolicy.status(id, ram, gib, false, false, false))
            }
            assertEquals(MochiGameDevicePolicy.Status.AVAILABLE,
                MochiGameDevicePolicy.status(id, 4*gib, gib, false, false, false))
        }
    }
    @Test fun lightDrawingIsNotBlockedByHeavyGamePolicy() {
        assertEquals(MochiGameDevicePolicy.Status.AVAILABLE,
            MochiGameDevicePolicy.status("drawing", 2*gib, 0, true, true, true))
    }
    @Test fun temporaryPressureIsNotPermanentIncompatibility() {
        assertEquals(MochiGameDevicePolicy.Status.TEMPORARILY_UNAVAILABLE,
            MochiGameDevicePolicy.status("racing", 4*gib, gib/2, false, false, false))
        assertEquals(MochiGameDevicePolicy.Status.TEMPORARILY_UNAVAILABLE,
            MochiGameDevicePolicy.status("mochi-heist", 4*gib, gib, false, false, true))
    }
}
