package com.example.arcade

import android.os.Bundle
import org.godotengine.godot.GodotActivity

/** A single game per isolated engine process. No wallet or academic write interface. */
class ArcadeActivity : GodotActivity() {
    private var pack = ""
    private var scope = ""
    private var valid = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val id = intent.getStringExtra("game")
        scope = intent.getStringExtra("save_scope")
            ?.takeIf { it.matches(Regex("[0-9a-f]{64}")) }.orEmpty()
        if (id in setOf("obby", "city", "farm", "tycoon", "heist")) pack = "arcade/$id.pck"
        valid = pack.isNotEmpty() && scope.isNotEmpty() &&
            runCatching { assets.open(pack).use { it.read() >= 0 } }.getOrDefault(false)
        super.onCreate(savedInstanceState)
        if (!valid) finish()
    }

    override fun getCommandLine(): MutableList<String> =
        if (valid) mutableListOf("--main-pack", "res://$pack",
            "--rendering-method", "gl_compatibility", "--", "--kiani-save-scope=$scope")
        else mutableListOf("--main-pack", "res://arcade/invalid.pck")
}
