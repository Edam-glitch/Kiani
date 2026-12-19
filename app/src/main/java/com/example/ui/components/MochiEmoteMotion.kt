package com.example.ui.components

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.abs
import kotlin.math.floor

internal data class EmotePose(
    val lift:Float=0f,
    val lean:Float=0f,
    val shift:Float=0f,
    val squash:Float=0f,
    val arm:Float=0f,
    val stretch:Float=0f,
    val leftArm:Float=0f,
    val smile:Float=0f,
    val blink:Float=0f,
    val mouth:Float=0f,
    val eyeWide:Float=0f,
    val heart:Float=0f,
    val wink:Float=0f,
    val tongue:Float=0f,
    val blush:Float=0f,
    val spin:Float=0f,
    val leftStep:Float=0f,
    val rightStep:Float=0f
)
private data class Clip(val duration:Int,val beats:Int,val height:Float,val angle:Float,val style:Int)
private val clips=listOf(
    Clip(1800,2,3f,8f,1),
    Clip(1600,1,1f,0f,0),
    Clip(1500,1,2f,5f,0),
    Clip(2200,2,5f,8f,1),
    Clip(3200,4,8f,15f,1),
    Clip(3200,4,3f,20f,2),
    Clip(3600,3,9f,65f,3),
    Clip(3600,5,7f,25f,2),
    Clip(4200,2,13f,35f,4),
    Clip(3200,4,8f,12f,1),
    Clip(1800,1,2f,0f,0),
    Clip(2200,5,4f,6f,1),
    Clip(1400,1,8f,4f,0),
    Clip(1800,2,1f,9f,0),
    Clip(1000,1,0f,3f,0),
    Clip(1800,5,2f,0f,2),
    Clip(1200,1,13f,0f,0),
    Clip(1600,1,5f,55f,3),
    Clip(1800,1,0f,18f,0),
    Clip(3000,1,0f,8f,0),
    Clip(2200,1,1f,5f,0),
    Clip(2200,2,7f,10f,1),
    Clip(2400,3,10f,12f,1),
    Clip(3000,3,0f,7f,0),
    Clip(3600,1,1f,0f,0),
    Clip(3600,3,6f,18f,1),
    Clip(3200,4,7f,22f,2),
    Clip(3600,6,4f,13f,1),
    Clip(3600,4,3f,10f,1),
    Clip(4200,4,10f,28f,4)
)
internal object MochiEmoteMotion {
    private fun index(id:String?)=id?.takeIf{it.startsWith("v2_emote_")}?.substringAfterLast('_')?.toIntOrNull()?.minus(1) ?: -1
    fun duration(id:String?)=if(id=="farm_harvest_dance_v1") 2400 else clips.getOrNull(index(id))?.duration ?: 0
    /** Normalized time; exact neutral pose at both ends. */
    fun pose(id:String?,progress:Float):EmotePose {
        if (id == "farm_harvest_dance_v1") {
            if (!progress.isFinite() || progress <= 0f || progress >= 1f) return EmotePose()
            val t = progress
            val gate = (t / .12f).coerceIn(0f, 1f) * ((1f-t) / .12f).coerceIn(0f, 1f)
            val beat = t * 6f * PI.toFloat()
            val lift = abs(sin(beat)) * gate
            return EmotePose(lift = 9f * lift, lean = 12f * sin(beat) * gate,
                arm = .8f * gate, leftArm = .8f * gate, smile = gate,
                blush = .5f * gate, spin = 20f * sin(beat) * gate)
        }
        val i=index(id)
        val c=clips.getOrNull(i) ?: return EmotePose()
        if (!progress.isFinite()) return EmotePose()
        val t=progress.coerceIn(0f,1f)
        if(t==0f||t==1f)return EmotePose()
        if(i==16) {
            fun ease(x:Float):Float { val v=x.coerceIn(0f,1f);return v*v*(3f-2f*v) }
            return when {
                t<.18f -> EmotePose(squash=.9f*ease(t/.18f))
                t<.25f -> {val q=ease((t-.18f)/.07f);EmotePose(squash=.9f*(1f-q),stretch=.65f*q,arm=.3f*q,leftArm=.3f*q)}
                t<.73f -> {val q=(t-.25f)/.48f;val arc=4f*q*(1f-q);EmotePose(lift=14f*arc,stretch=.65f*(1f-q),arm=.3f+.55f*arc,leftArm=.3f+.55f*arc)}
                t<.82f -> {val q=ease((t-.73f)/.09f);EmotePose(squash=.85f*q,arm=.3f*(1f-q),leftArm=.3f*(1f-q))}
                else -> EmotePose(squash=.85f*(1f-ease((t-.82f)/.18f)))
            }
        }
        fun ease01(v:Float):Float {
            val x=v.coerceIn(0f,1f)
            return x*x*(3f-2f*x)
        }
        if (i==0) {
            // Greeting: raise one arm, give three controlled waves and return to rest.
            val hold=ease01(t/.19f)*(1f-ease01((t-.78f)/.22f))
            val waving=(.75f+.16f*sin(t*6*PI).toFloat())*hold
            return EmotePose(
                arm=waving.coerceIn(0f,1f),leftArm=.10f*hold,
                lean=-3f*hold,smile=hold,eyeWide=.15f*hold
            )
        }
        if (i==18) {
            // Bow: prepare, lower head/body, pause in respect, recover.
            val down=ease01((t-.10f)/.24f)
            val up=1f-ease01((t-.70f)/.23f)
            val bow=down*up
            return EmotePose(lean=17f*bow,squash=.20f*bow,
                blink=.82f*bow,smile=.30f*bow)
        }
        if (i==11) {
            // Laughter: irregular little bounces layered onto a genuine laughing face.
            val hold=ease01(t/.16f)*(1f-ease01((t-.78f)/.22f))
            val chuckle=kotlin.math.abs(sin(t*7*PI).toFloat())
            return EmotePose(lift=3.8f*chuckle*hold,lean=4.5f*sin(t*4*PI).toFloat()*hold,
                smile=hold,blink=.94f*hold,mouth=.76f*hold,
                squash=.15f*(1f-chuckle)*hold)
        }
        // Remaining dance styles use their own rhythm and weight-transfer patterns.
        if (i in listOf(4,7,9)) {
            val gate=ease01(t/.18f)*(1f-ease01((t-.82f)/.18f))
            val beat=t*c.beats*2f*PI.toFloat()
            val side=sin(beat)
            val up=kotlin.math.abs(sin(beat*.5f))
            return when(i) {
                4 -> {
                    // Playful dance: bouncy double-step and uneven excited hands.
                    EmotePose(lift=5.5f*up*gate,lean=13f*side*gate,
                        shift=3f*side*gate,arm=(.28f+.54f*up)*gate,
                        leftArm=(.20f+.42f*(1f-up))*gate,
                        leftStep=2.5f*kotlin.math.max(0f,side)*gate,
                        rightStep=2.5f*kotlin.math.max(0f,-side)*gate,
                        smile=gate)
                }
                7 -> {
                    // Futuristic glide: weightless sliding with mirrored upper-body gestures.
                    val glide=sin(beat*.5f)
                    EmotePose(shift=9f*glide*gate,lift=3f*up*gate,
                        lean=-8f*glide*gate,stretch=.18f*gate,
                        arm=(.40f+.26f*glide)*gate,
                        leftArm=(.40f-.26f*glide)*gate,
                        eyeWide=.22f*gate,smile=.7f*gate)
                }
                9 -> {
                    // Persistence dance: repeat grounded step sequence with upbeat finish.
                    val accent=kotlin.math.abs(sin(beat))
                    val ending=ease01((t-.68f)/.16f)*(1f-ease01((t-.85f)/.15f))
                    EmotePose(lift=2.8f*accent*gate+4f*ending,
                        lean=7f*side*gate,
                        leftStep=3f*kotlin.math.max(0f,side)*gate,
                        rightStep=3f*kotlin.math.max(0f,-side)*gate,
                        arm=(.2f+.55f*ending)*gate,
                        leftArm=(.2f+.55f*ending)*gate,
                        smile=gate,eyeWide=.18f*ending)
                }
                else -> EmotePose()
            }
        }
        // Individual emote acting, using eased anticipation and a neutral finish.
        if (i in listOf(1,2,3,8,10,12,13,14,15,17,19,20,21,22,23,24,25,29)) {
            val gate=ease01(t/.19f)*(1f-ease01((t-.78f)/.22f))
            val longGate=ease01(t/.28f)*(1f-ease01((t-.76f)/.24f))
            val wave=sin(t*6*PI).toFloat()
            val pulse=kotlin.math.abs(sin(t*5*PI).toFloat())
            return when(i) {
                1 -> EmotePose(smile=gate,blink=.22f*gate,
                    squash=.07f*(1f-pulse)*gate,lean=2f*wave*gate)
                2 -> EmotePose(tongue=gate,mouth=.28f*gate,
                    lean=-4f*gate,eyeWide=.16f*gate,leftArm=.12f*gate)
                3 -> EmotePose(heart=gate,smile=gate,leftArm=.58f*gate,
                    arm=.58f*gate,lift=1.5f*pulse*gate)
                8 -> {
                    // Legendary transformation builds suspense, then releases on a burst.
                    val charge=ease01((t-.09f)/.35f)*(1f-ease01((t-.68f)/.30f))
                    val burst=ease01((t-.52f)/.10f)*(1f-ease01((t-.76f)/.18f))
                    EmotePose(stretch=.32f*charge,squash=.20f*(1f-burst)*charge,
                        lift=7f*burst,arm=.75f*burst,leftArm=.75f*burst,
                        eyeWide=.65f*charge,mouth=.65f*burst)
                }
                10 -> EmotePose(heart=gate,smile=.9f*gate,blink=.45f*gate,
                    leftArm=.9f*gate,arm=.9f*gate,squash=.18f*gate,
                    blush=.6f*gate)
                12 -> {
                    // Startle recoil peaks early, eyes wide then gradual relaxation.
                    val startled=ease01(t/.09f)*(1f-ease01((t-.35f)/.53f))
                    EmotePose(lift=3.6f*startled,stretch=.24f*startled,
                        eyeWide=startled,mouth=.85f*startled,
                        arm=.22f*startled,leftArm=.22f*startled)
                }
                13 -> EmotePose(blush=.85f*longGate,blink=.5f*longGate,
                    lean=8f*longGate,leftArm=.35f*longGate,
                    shift=-2f*longGate)
                14 -> EmotePose(wink=gate,smile=.55f*gate,
                    lean=-3f*gate,arm=.25f*gate)
                15 -> EmotePose(smile=.75f*gate,
                    arm=(.35f+.48f*pulse)*gate,
                    leftArm=(.35f+.48f*pulse)*gate,
                    lift=.75f*pulse*gate)
                17 -> {
                    // Actual rotation, not a large sideways tilt.
                    val angle=360f*ease01((t-.18f)/.60f)
                    val crouch=ease01(t/.16f)*(1f-ease01((t-.70f)/.2f))
                    EmotePose(spin=angle,squash=.18f*crouch,
                        arm=.45f*gate,leftArm=.45f*gate,
                        lift=2f*pulse*gate,smile=.5f*gate)
                }
                19 -> EmotePose(blink=.92f*longGate,
                    squash=.28f*longGate,lean=5f*longGate,
                    leftArm=.12f*longGate)
                20 -> {
                    val yawn=ease01((t-.15f)/.22f)*(1f-ease01((t-.68f)/.22f))
                    EmotePose(blink=.9f*yawn,mouth=.95f*yawn,
                        stretch=.22f*yawn,leftArm=.18f*yawn)
                }
                21 -> EmotePose(arm=.88f*gate,leftArm=.88f*gate,
                    smile=gate,lift=5f*pulse*gate,eyeWide=.25f*gate)
                22 -> {
                    val cheer=ease01(t/.15f)*(1f-ease01((t-.82f)/.18f))
                    EmotePose(arm=.95f*cheer,leftArm=.95f*cheer,
                        lift=4f*pulse*cheer,smile=cheer,mouth=.52f*cheer)
                }
                23 -> {
                    val focus=ease01(t/.28f)*(1f-ease01((t-.8f)/.2f))
                    EmotePose(blink=.35f*focus,lean=6f*focus,
                        leftArm=.25f*focus,arm=.12f*focus,
                        squash=.11f*focus)
                }
                24 -> EmotePose(blink=.95f*longGate,smile=.28f*longGate,
                    squash=.18f*longGate,
                    leftArm=.30f*longGate,arm=.30f*longGate)
                25 -> {
                    val pulseMoon=kotlin.math.abs(sin(t*3*PI).toFloat())
                    EmotePose(lift=(3f+3f*pulseMoon)*gate,
                        shift=4f*sin(t*2*PI).toFloat()*gate,
                        lean=-9f*sin(t*2*PI).toFloat()*gate,
                        arm=.4f*gate,leftArm=.4f*gate,smile=.7f*gate)
                }
                29 -> EmotePose(lift=5f*pulse*gate,
                    stretch=.2f*gate,arm=.92f*gate,leftArm=.92f*gate,
                    spin=360f*ease01((t-.24f)/.55f),
                    smile=gate,eyeWide=.28f*gate)
                else -> EmotePose()
            }
        }
        // Action-specific choreography tracks. All channels return to rest at t=1.
        // A fast eased gate prepares and settles each step while preserving the rhythm.
        if (i in listOf(5, 6, 26, 27, 28)) {
            val engage=ease01(t/.16f)*(1f-ease01((t-.83f)/.17f))
            val beat=t*c.beats*2f*PI.toFloat()
            val rhythm=sin(beat)
            val opposite=sin(beat+PI.toFloat())
            val bounce=kotlin.math.abs(rhythm)
            when(i) {
                5 -> {
                    // Robot: alternating abrupt-but-smoothed locked shoulder positions,
                    // with small deliberate head tilts and minimal vertical bounce.
                    val stepIndex=floor(t*c.beats*4f).toInt()
                    val stepFraction=(t*c.beats*4f-stepIndex).coerceIn(0f,1f)
                    val snap=ease01(stepFraction/.58f)
                    val start=if(((stepIndex-1)%2+2)%2==0) 1f else 0f
                    val end=if(stepIndex%2==0) 1f else 0f
                    val pose=start+(end-start)*snap
                    return EmotePose(
                        lean=(pose*2f-1f)*5.5f*engage,
                        shift=(pose*2f-1f)*1.8f*engage,
                        leftArm=(.18f+pose*.65f)*engage,
                        arm=(.18f+(1f-pose)*.65f)*engage,
                        leftStep=2f*pose*engage,
                        rightStep=2f*(1f-pose)*engage,
                        eyeWide=.16f*engage,
                        squash=.08f*engage
                    )
                }
                6 -> {
                    // Breakdance: crouch, floor-oriented full rotational move, rebound.
                    val prep=ease01(t/.22f)*(1f-ease01((t-.72f)/.20f))
                    val turn=ease01((t-.23f)/.51f)
                    val activeTurn=when {
                        t<.23f -> 0f
                        t<.74f -> 360f*turn
                        else -> 360f
                    }
                    return EmotePose(
                        spin=activeTurn,
                        lean=-9f*prep,
                        squash=.60f*prep,
                        lift=(2.2f+3f*bounce)*prep,
                        arm=(.68f+.2f*bounce)*engage,
                        leftArm=(.68f+.2f*(1f-bounce))*engage,
                        leftStep=4f*bounce*engage,
                        rightStep=4f*(1f-bounce)*engage,
                        smile=.7f*engage
                    )
                }
                26 -> {
                    // Disco: alternating overhead pointer and grounded side-to-side step.
                    return EmotePose(
                        lean=9f*rhythm*engage,shift=5f*rhythm*engage,
                        arm=(.25f+.75f*kotlin.math.max(0f,rhythm))*engage,
                        leftArm=(.25f+.75f*kotlin.math.max(0f,opposite))*engage,
                        leftStep=2.5f*kotlin.math.max(0f,opposite)*engage,
                        rightStep=2.5f*kotlin.math.max(0f,rhythm)*engage,
                        lift=2f*bounce*engage,smile=engage
                    )
                }
                27 -> {
                    // Salsa: two quick lateral weight transfers and an expressive pause.
                    val stepPulse=kotlin.math.abs(sin(beat*.5f))
                    return EmotePose(
                        shift=7f*sin(beat*.5f)*engage,
                        lean=-6f*sin(beat*.5f)*engage,
                        leftStep=4f*kotlin.math.max(0f,rhythm)*engage,
                        rightStep=4f*kotlin.math.max(0f,opposite)*engage,
                        arm=(.27f+.35f*kotlin.math.max(0f,rhythm))*engage,
                        leftArm=(.27f+.35f*kotlin.math.max(0f,opposite))*engage,
                        lift=1.4f*stepPulse*engage,
                        smile=.85f*engage
                    )
                }
                28 -> {
                    // Cumbia: smaller grounded sways and delayed alternating hand lifts.
                    val sway=sin(beat*.5f)
                    return EmotePose(
                        shift=4.5f*sway*engage,
                        lean=12f*sway*engage,
                        leftStep=2f*kotlin.math.max(0f,opposite)*engage,
                        rightStep=2f*kotlin.math.max(0f,rhythm)*engage,
                        arm=(.13f+.35f*(.5f+.5f*sin(beat-.75f)))*engage,
                        leftArm=(.13f+.35f*(.5f+.5f*sin(beat+1.8f)))*engage,
                        lift=.8f*bounce*engage,smile=.9f*engage
                    )
                }
            }
        }
        val envelope=(sin(PI*t).toFloat()*2f).coerceIn(0f,1f)
        val beat=t*c.beats
        val a=beat*2*PI
        val wave=sin(a).toFloat()
        val pulse=abs(wave)
        val quarter=beat*4
        val cell=floor(quarter)
        val fraction=(quarter-cell).toFloat()
        val transition=(fraction/.22f).coerceIn(0f,1f)
        val smooth=transition*transition*(3f-2f*transition)
        val from=sin((cell-1)/4*2*PI).toFloat()
        val to=sin(cell/4*2*PI).toFloat()
        val step=from+(to-from)*smooth
        val anticipation=if(t<.15f)sin(PI*t/.15f).toFloat()*.65f else 0f
        val landing=if(t>.85f)sin(PI*(t-.85f)/.15f).toFloat()*.45f else 0f
        val lean=when(c.style){2->step;3->sin(a).toFloat();4->cos(a).toFloat();else->wave}
        val lift=if(i==16)sin(PI*t).toFloat()*c.height else pulse*c.height
        val shift=when(i){27->wave*7f;28->sin(a/2).toFloat()*9f;25->wave*4f;6->wave*6f;else->if(c.style==1)wave*3f else 0f}
        val arm=when(i){0,10,15,22->pulse;19,24->0f;else->if(c.style>0)pulse*.7f else 0f}
        // Facial animation is keyed to the chosen action, not to a generic idle smile.
        val smile = when(i) {
            1, 4, 7, 9, 10, 11, 15, 21, 22, 26, 27, 28, 29 -> envelope
            3 -> .8f*envelope
            else -> 0f
        }
        val eyesClosed = when(i) {
            10, 11, 13, 19, 20, 24 -> envelope
            else -> 0f
        }
        val openMouth = when(i) {
            11, 12, 20, 22 -> .75f*envelope
            2 -> .30f*envelope
            8 -> envelope
            else -> 0f
        }
        val wideEyes = when(i) {
            8, 12, 17, 22 -> .8f*envelope
            else -> 0f
        }
        val hearts = if(i==3 || i==10) envelope else 0f
        // A wink affects just one eyelid; tongue protrusion is not an open-mouth oval.
        val wink = if (i==14) envelope else 0f
        val tongue = if (i==2) envelope else 0f
        val blush = if (i==13 || i==10) envelope else 0f
        val leftArm = when(i) {
            10, 15, 22 -> pulse*envelope
            4, 5, 6, 7, 9, 25, 26, 27, 28, 29 -> ((1f-wave)*.4f)*envelope
            else -> arm*envelope
        }
        return EmotePose(
            lift=lift*envelope,lean=lean*c.angle*envelope,shift=shift*envelope,
            squash=(anticipation+landing)*envelope,
            arm=arm*envelope,leftArm=leftArm,
            smile=smile,blink=eyesClosed,mouth=openMouth,eyeWide=wideEyes,
            heart=hearts,wink=wink,tongue=tongue,blush=blush
        )
    }
}
