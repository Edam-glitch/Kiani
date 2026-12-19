package com.example.mochi

import android.os.Bundle
import com.example.closeActivityWithoutInternet
import com.example.hasValidatedInternet
import android.os.Handler
import android.os.Looper
import android.os.ResultReceiver
import com.example.integration.Mochi3dConnection as Connection
import org.godotengine.godot.GodotActivity

/** Isolated engine host following the existing Kiani arcade activity pattern. */
class MochiActivity : GodotActivity() {
    private var networkGuard: AutoCloseable? = null
    private var owner: ResultReceiver? = null
    @Volatile internal var snapshot: String = ""

    private val renderer = object : ResultReceiver(Handler(Looper.getMainLooper())) {
        override fun onReceiveResult(resultCode: Int, resultData: Bundle?) {
            if (resultCode == Connection.PRESENT) {
                snapshot = resultData?.getString(Connection.SNAPSHOT).orEmpty()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        owner = Connection.receiverFrom(intent.extras, Connection.OWNER)
        snapshot = intent.getStringExtra(Connection.SNAPSHOT).orEmpty()
        super.onCreate(savedInstanceState)
        networkGuard = closeActivityWithoutInternet(this)
        if (!hasValidatedInternet(this) || owner == null || !Connection.available(this)) {
            finish()
            return
        }
        owner?.send(Connection.READY, Bundle().apply { putParcelable(Connection.RENDERER, renderer) })
    }

    override fun getCommandLine(): MutableList<String> =
        mutableListOf("--main-pack", "res://mochi/mochi.pck", "--rendering-method", "gl_compatibility")

    internal fun publish(event: Int, key: String, value: String) {
        owner?.send(event, Bundle().apply { putString(key, value) })
    }

    override fun onDestroy() {
        networkGuard?.close()
        networkGuard = null
        owner?.send(Connection.CLOSED, null)
        owner = null
        super.onDestroy()
    }
}
