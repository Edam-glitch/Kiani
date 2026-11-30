package com.example.arcade

import android.os.Bundle
import com.example.data.preferences.GuestGameStorage
import org.godotengine.godot.GodotActivity

/** Internal host only. Separate process because Godot may terminate its hosting process on exit. */
class ArcadeActivity : GodotActivity() {
    private var pack: String? = null
    private var saveScope = ""
    private var guestDirectory: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        saveScope = intent.getStringExtra("save_scope")?.takeIf { it.matches(Regex("[0-9a-f]{64}")) }.orEmpty()
        if (intent.getBooleanExtra("guest", false)) {
            val dir = GuestGameStorage.arcadeDirectory(this)
            if (runCatching { dir.isDirectory || dir.mkdirs() }.getOrDefault(false)) guestDirectory = dir.absolutePath
            else saveScope = "" // Fail closed: never write guest saves into the account directory.
        }
        pack = when (intent.getStringExtra("game")) {
            "obby" -> "arcade/obby.pck"
            "city" -> "arcade/city.pck"
            "farm" -> "arcade/farm.pck"
            "tycoon" -> "arcade/tycoon.pck"
            "heist" -> "arcade/heist.pck"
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
        mutableListOf("--main-pack", "res://${pack ?: "arcade/obby.pck"}", "--rendering-method", "gl_compatibility", "--", "--kiani-save-scope=$saveScope").apply {
            guestDirectory?.let { add("--kiani-guest-save-dir=$it") }
        }
}
