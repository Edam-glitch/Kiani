package com.example.arcade

import android.os.Bundle
import org.godotengine.godot.GodotActivity

/** Internal host only. Separate process because Godot may terminate its hosting process on exit. */
class ArcadeActivity : GodotActivity() {
    private var pack: String? = null
    private var saveScope = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        saveScope = intent.getStringExtra("save_scope")?.takeIf { it.matches(Regex("[0-9a-f]{64}")) }.orEmpty()
        pack = when (intent.getStringExtra("game")) {
            "obby" -> "arcade/obby.pck"
            "racing" -> "arcade/racing.pck"
            "robot-arena" -> "arcade/robot-arena.pck"
            "city" -> "arcade/city.pck"
            "farm" -> "arcade/farm.pck"
            "tycoon" -> "arcade/tycoon.pck"
            else -> null
        }
        val available = pack?.let { path -> runCatching { assets.open(path).use { true } }.getOrDefault(false) } == true
        if (!available) {
            // GodotActivity initializes the engine in super.onCreate; the launcher
            // validates assets before starting. Invalid internal launches exit immediately.
            finish()
            pack = "arcade/obby.pck"
        }
        super.onCreate(savedInstanceState)
        if (!available) finish()
    }

    override fun getCommandLine(): MutableList<String> =
        mutableListOf("--main-pack", "res://${pack ?: "arcade/obby.pck"}", "--rendering-method", "gl_compatibility", "--", "--kiani-save-scope=$saveScope")
}
