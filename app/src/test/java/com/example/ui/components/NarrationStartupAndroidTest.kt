package com.example.ui.components

import android.os.Handler
import android.os.Looper
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.PAUSED)
class NarrationStartupAndroidTest {
    @Test fun pausedAndExpiredCallbacksCannotStartPlaybackOnMainLooper() {
        val main = Handler(Looper.getMainLooper())
        val clock = shadowOf(main.looper)
        val startup = NarrationStartup(
            schedule = { task, delay -> main.postDelayed(task, delay) },
            remove = { main.removeCallbacks(it) }
        )
        var expired = 0
        var played = 0
        fun begin() = startup.begin({ expired++ }, { played++ })
        val paused = begin()
        main.post { paused(0) }
        startup.cancel()
        val late = begin()
        clock.idleFor(9999, TimeUnit.MILLISECONDS)
        assertEquals(0, expired)
        clock.idleFor(1, TimeUnit.MILLISECONDS)
        main.post { late(0) }
        clock.idle()
        assertEquals(1, expired)
        assertEquals(0, played)
        val retry = begin()
        main.post { retry(0) }
        clock.idleFor(11, TimeUnit.SECONDS)
        assertEquals(1, played)
        assertEquals(1, expired)
    }
}
