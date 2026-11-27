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
    val blush:Float=0f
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
    fun duration(id:String?)=clips.getOrNull(index(id))?.duration ?: 0
    /** Normalized time; exact neutral pose at both ends. */
    fun pose(id:String?,progress:Float):EmotePose {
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
