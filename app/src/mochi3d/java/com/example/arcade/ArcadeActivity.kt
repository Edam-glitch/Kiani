package com.example.arcade

import android.os.Bundle
import com.example.data.sync.shutdownArcade
import com.example.closeActivityWithoutInternet
import com.example.hasValidatedInternet
import com.example.data.sync.ArcadeSaveBridge
import org.godotengine.godot.GodotActivity

/** A single game per isolated engine process. No wallet or academic write interface. */
class ArcadeActivity : GodotActivity() {
    private var networkGuard: AutoCloseable? = null
    private var pack = ""
    private var scope = ""
    private var valid = false
    private var saveLock:ArcadeSaveBridge.SaveLock?=null
    private var saveDir=""

    override fun onCreate(savedInstanceState: Bundle?) {
        val id = intent.getStringExtra("game")
        scope = intent.getStringExtra("save_scope")
            ?.takeIf { it.matches(Regex("[0-9a-f]{64}")) }.orEmpty()
        if (id in setOf("obby", "city", "farm", "tycoon", "heist")) pack = "arcade/$id.pck"
        valid = hasValidatedInternet(this) && pack.isNotEmpty() && scope.isNotEmpty() &&
            runCatching { assets.open(pack).use { it.read() >= 0 } }.getOrDefault(false)
        if(valid) {
            try {
                val dir=ArcadeSaveBridge.directory(this)
                saveLock=ArcadeSaveBridge.lock(dir,scope)
                saveDir=dir.absolutePath
            }catch(_:Exception){valid=false}
        }
        super.onCreate(savedInstanceState)
        networkGuard = closeActivityWithoutInternet(this)
        if (!valid) finish()
    }

    override fun getCommandLine(): MutableList<String> =
        if (valid) mutableListOf("--main-pack", "res://$pack",
            "--rendering-method", "gl_compatibility", "--", "--kiani-save-scope=$scope",
            "--kiani-guest-save-dir=$saveDir")
        else mutableListOf("--main-pack", "res://arcade/invalid.pck")

    override fun onDestroy() {
        val guard = networkGuard
        val lock = saveLock
        networkGuard = null
        saveLock = null
        shutdownArcade(lock, guard) { super.onDestroy() }
    }
}
