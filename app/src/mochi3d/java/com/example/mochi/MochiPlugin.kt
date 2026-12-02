package com.example.mochi

import com.example.integration.Mochi3dConnection as Connection
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.UsedByGodot

class MochiPlugin(godot: Godot) : GodotPlugin(godot) {
    override fun getPluginName(): String = "KianiMochi"

    @UsedByGodot
    fun readSnapshot(): String = (activity as? MochiActivity)?.snapshot.orEmpty()

    @UsedByGodot
    fun requestCare(action: String) {
        (activity as? MochiActivity)?.publish(Connection.CARE, Connection.ACTION, action)
    }

    @UsedByGodot
    fun completeClip(sequence: String) {
        (activity as? MochiActivity)?.publish(Connection.CLIP_COMPLETE, Connection.SEQUENCE, sequence)
    }

    @UsedByGodot
    fun closeRoom() {
        (activity as? MochiActivity)?.let { host -> host.runOnUiThread { host.finish() } }
    }
}
