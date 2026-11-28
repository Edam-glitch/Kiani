package com.example.ui.components

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Local scene choreography. The same clock drives limbs, facial expressions and props. */
internal object MochiCareMotion {
    fun duration(action: String?): Int = when (action) {
        "bathe" -> 4200
        "touch" -> 1100
        "feed_free", "hug", "sleep", "train_gym", "play_park", "study_school", "preview_play" -> 3000
        else -> 0
    }

    private fun ease(value: Float): Float {
        val x = value.coerceIn(0f, 1f)
        return x*x*(3f-2f*x)
    }

    fun pose(action: String?, progress: Float): EmotePose {
        if (duration(action) == 0 || !progress.isFinite() || progress <= 0f || progress >= 1f) return EmotePose()
        val t = progress
        val gate = ease(t/.14f)*(1f-ease((t-.84f)/.16f))
        val pulse = abs(sin(t*4*PI).toFloat())
        val slow = sin(t*2*PI).toFloat()
        return when(action) {
            "feed_free" -> {
                val chew = abs(sin(t*9*PI).toFloat())
                EmotePose(squash=.16f*chew*gate, mouth=(.17f+.65f*chew)*gate, smile=gate,
                    arm=.48f*gate,leftArm=.48f*gate,blink=.35f*chew*gate,blush=.35f*gate)
            }
            "hug" -> EmotePose(squash=.38f*gate, leftStep=4f*gate,rightStep=4f*gate,
                smile=gate,blink=.28f*gate,leftArm=.22f*gate,arm=.22f*gate,heart=.48f*gate)
            "sleep" -> EmotePose(squash=(.22f+.04f*slow)*gate,blink=gate,mouth=.10f*gate,
                smile=.15f*gate,leftArm=.12f*gate,arm=.12f*gate)
            "bathe" -> EmotePose(squash=.10f*pulse*gate,smile=gate,blink=.65f*pulse*gate,
                arm=(.35f+.45f*pulse)*gate,leftArm=(.35f+.45f*(1f-pulse))*gate,blush=.35f*gate)
            "train_gym" -> {
                val rep = .5f-.5f*kotlin.math.cos(t*6*PI).toFloat()
                EmotePose(arm=(.15f+.85f*rep)*gate,leftArm=(.15f+.85f*rep)*gate,
                    squash=.22f*(1f-rep)*gate,stretch=.18f*rep*gate,smile=.5f*gate,
                    blink=.18f*(1f-rep)*gate)
            }
            "play_park" -> EmotePose(arm=.8f*gate,leftArm=.8f*gate,
                leftStep=3f*gate,rightStep=3f*gate,smile=gate,mouth=.4f*gate)
            "study_school" -> EmotePose(leftArm=.48f*gate,arm=.2f*gate,lean=3f*gate,smile=.5f*gate)
            "preview_play" -> EmotePose(lift=6f*pulse*gate,lean=8f*slow*gate,arm=.5f*gate,
                leftArm=.5f*gate,smile=gate)
            "touch" -> EmotePose(lift=7f*pulse*gate,smile=gate,blink=.85f*gate,
                blush=.7f*gate,heart=gate,arm=.7f*gate,leftArm=.7f*gate)
            else -> EmotePose()
        }
    }
}
