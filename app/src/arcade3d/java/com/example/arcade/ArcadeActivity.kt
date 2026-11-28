package com.example.arcade

import android.os.Bundle
import org.godotengine.godot.GodotActivity

/** Internal host only. Separate process because Godot may terminate its hosting process on exit. */
class ArcadeActivity : GodotActivity() {
    private var pack: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        pack = when (intent.getStringExtra("game")) {
            "obby" -> "arcade/obby.pck"
            "city" -> "arcade/city.pck"
            "farm" -> "arcade/farm.pck"
            else -> null
        }
        val available = pack?.let { path -> runCatching { assets.open(path).use { true } }.getOrDefault(false) } == true
        if (!available) {
            // GodotActivity initializes the engine in super.onCreate; the launcher
            // validates assets before starting. Invalid internal launches exit immediately.
            finish()
            pack = null
        }
        super.onCreate(savedInstanceState)
        if (!available) finish()
    }

    override fun getCommandLine(): MutableList<String> =
        mutableListOf("--main-pack", "res://${checkNotNull(pack) { "Missing approved game pack" }}", "--rendering-method", "gl_compatibility")
}
