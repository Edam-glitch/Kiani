package com.example.integration

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ResultReceiver
import com.example.domain.pet.Mochi3dRenderProjection
import com.example.domain.pet.Mochi3dRenderState
import com.example.ui.viewmodel.MentiViewModel
import com.example.ui.viewmodel.LocalMentiViewModel
import com.example.ui.viewmodel.DashboardData
import com.example.domain.pet.MochiAnimationState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import com.example.ui.viewmodel.MochiCareFeedback
import com.example.ui.viewmodel.SyncState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/** The native renderer receives presentation data only. The authenticated ViewModel owns all writes. */
object Mochi3dConnection {
    const val OWNER = "kiani_mochi_owner"
    const val RENDERER = "kiani_mochi_renderer"
    const val SNAPSHOT = "snapshot"
    const val ACTION = "action"
    const val SEQUENCE = "sequence"
    const val READY = 1
    const val CLOSED = 2
    const val CARE = 3
    const val CLIP_COMPLETE = 4
    const val PRESENT = 5
    private const val HOST = "com.example.mochi.MochiActivity"
    private const val PACK = "mochi/mochi.pck"
    private val careActions = setOf("feed_free", "bathe", "sleep", "play_park", "train_gym")

    fun available(context: Context): Boolean =
        runCatching { context.assets.open(PACK).use { true } }.getOrDefault(false)

    fun open(context: Context, scope: CoroutineScope, owner: MentiViewModel) {
        openRenderer(context, scope, { (owner.dashboardState.value as? SyncState.Ready)?.data },
            owner.dashboardState.map { (it as? SyncState.Ready)?.data }, owner.mochiAnimationState,
            owner.mochiCareFeedback, { owner.careForPet(it) }, owner::onMochiAnimationCompleted)
    }

    fun open(context: Context, scope: CoroutineScope, owner: LocalMentiViewModel) {
        openRenderer(context, scope, { owner.dashboard.value }, owner.dashboard, owner.mochiAnimationState,
            owner.mochiCareFeedback, { owner.care(it, null) }, owner::onMochiAnimationCompleted)
    }

    private fun openRenderer(context: Context, scope: CoroutineScope, currentData: () -> DashboardData?,
        dashboard: Flow<DashboardData?>, animationState: StateFlow<MochiAnimationState>,
        feedback: StateFlow<MochiCareFeedback?>, care: (String) -> Unit, clipComplete: (Long) -> Unit) {
        val data = currentData() ?: return
        val pet = data.pet ?: return
        val initial = Mochi3dRenderProjection.project(pet, data.inventory, animationState.value)
        if (!initial.supported || !available(context)) return
        val ready = CompletableDeferred<ResultReceiver?>()
        val previousAttempt = feedback.value?.attempt ?: 0L
        var stream: Job? = null
        val receiver = object : ResultReceiver(Handler(Looper.getMainLooper())) {
            override fun onReceiveResult(resultCode: Int, resultData: Bundle?) {
                if (resultCode == CLOSED) {
                    ready.complete(null)
                    stream?.cancel()
                    return
                }
                if (resultCode == READY) {
                    ready.complete(receiverFrom(resultData, RENDERER))
                    return
                }
                val latest = currentData()?.pet
                if (stream?.isActive != true || latest?.userId != pet.userId || !latest.hatched) return
                when (resultCode) {
                    CARE -> resultData?.getString(ACTION)?.takeIf(careActions::contains)?.let {
                        care(it)
                    }
                    CLIP_COMPLETE -> {
                        val active = animationState.value
                        if (!active.activeClip.loop && resultData?.getString(SEQUENCE)?.toLongOrNull() == active.eventSequenceId) {
                            clipComplete(active.eventSequenceId)
                        }
                    }
                }
            }
        }
        stream = scope.launch {
            val renderer = withTimeoutOrNull(15_000) { ready.await() } ?: return@launch
            combine(dashboard, animationState, feedback) { current, animation, care ->
                val state = current?.pet?.takeIf { it.userId == pet.userId }?.let {
                    Mochi3dRenderProjection.project(it, current.inventory, animation)
                }
                encode(state, care?.takeIf { it.attempt > previousAttempt })
            }.distinctUntilChanged().collect { snapshot ->
                renderer.send(PRESENT, Bundle().apply { putString(SNAPSHOT, snapshot) })
            }
        }
        try {
            context.startActivity(Intent().setClassName(context, HOST).apply {
                putExtra(OWNER, receiver)
                putExtra(SNAPSHOT, encode(initial))
            })
        } catch (_: android.content.ActivityNotFoundException) {
            stream.cancel()
        }
    }

    private fun encode(state: Mochi3dRenderState?, care: MochiCareFeedback? = null): String = JSONObject().apply {
        if (state != null && care != null) {
            put("careAttempt", care.attempt.toString())
            put("careMessage", care.message)
        }
        put("supported", state?.supported == true)
        if (state != null) {
            put("clip", state.clipId)
            put("loop", state.loop)
            put("sequence", state.eventSequenceId.toString())
            put("wardrobe", JSONArray(state.wardrobeIds))
        }
    }.toString()

    @Suppress("DEPRECATION")
    fun receiverFrom(bundle: Bundle?, key: String): ResultReceiver? =
        if (Build.VERSION.SDK_INT >= 33) bundle?.getParcelable(key, ResultReceiver::class.java)
        else bundle?.getParcelable(key)
}
