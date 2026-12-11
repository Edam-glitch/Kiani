package com.example.ui.components

import android.content.Context
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.DataType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock

/** Bundled model only. No network, identifiers, telemetry or persistence of sketches. */
internal object QuickDrawRecognizer {
    private val spanish = mapOf(
        "apple" to "manzana", "banana" to "banano", "car" to "carro", "airplane" to "avión",
        "bicycle" to "bicicleta", "bus" to "autobús", "train" to "tren", "truck" to "camión",
        "cat" to "gato", "dog" to "perro", "bird" to "pájaro", "fish" to "pez",
        "horse" to "caballo", "cow" to "vaca", "rabbit" to "conejo", "elephant" to "elefante",
        "butterfly" to "mariposa", "bee" to "abeja", "turtle" to "tortuga", "giraffe" to "jirafa",
        "tree" to "árbol", "flower" to "flor", "sun" to "sol", "moon" to "luna",
        "cloud" to "nube", "mountain" to "montaña", "house" to "casa", "castle" to "castillo",
        "bridge" to "puente", "school" to "escuela", "book" to "libro", "pencil" to "lápiz",
        "backpack" to "mochila", "clock" to "reloj", "chair" to "silla", "table" to "mesa",
        "guitar" to "guitarra", "piano" to "piano", "drums" to "tambor",
        "carrot" to "zanahoria", "pizza" to "pizza", "bread" to "pan", "cake" to "pastel",
        "strawberry" to "fresa", "watermelon" to "sandía", "umbrella" to "paraguas",
        "sailboat" to "velero", "helicopter" to "helicóptero", "computer" to "computador",
        "cell phone" to "celular", "star" to "estrella", "circle" to "círculo",
        "square" to "cuadrado", "triangle" to "triángulo", "rainbow" to "arcoíris"
    )
    fun available(context: Context): Boolean =
        runCatching {
            context.assets.open("quickdraw/model.tflite").use { model ->
                val header = ByteArray(8)
                java.io.DataInputStream(model).readFully(header)
                require(header.copyOfRange(4, 8).contentEquals(byteArrayOf(84, 70, 76, 51)))
            }
            context.assets.open("quickdraw/labels.txt").use { it.read() >= 0 }
        }.getOrDefault(false)

    /** Normalize ink without allocating a boxed list of every pixel. */
    fun input(mask: BooleanArray, width: Int, height: Int): FloatArray? {
        if (width !in 8..96 || height !in 8..96 || mask.size != width*height) return null
        var count = 0
        var x0 = width; var x1 = -1; var y0 = height; var y1 = -1
        for (i in mask.indices) if (mask[i]) {
            count++
            val x = i % width; val y = i / width
            x0 = minOf(x0, x); x1 = maxOf(x1, x)
            y0 = minOf(y0, y); y1 = maxOf(y1, y)
        }
        if (count < 16 || count > mask.size/2) return null
        val span = maxOf(x1-x0+1, y1-y0+1)
        if (span < 8) return null
        val output = FloatArray(784)
        val scale = 24f/span
        for (i in mask.indices) if (mask[i]) {
            val x = ((i%width-(x0+x1)/2f)*scale+13.5f).roundToInt().coerceIn(0,27)
            val y = ((i/width-(y0+y1)/2f)*scale+13.5f).roundToInt().coerceIn(0,27)
            output[y*28+x] = 1f
        }
        return output
    }

    internal fun confidentIndex(scores: FloatArray): Int? {
        if (scores.size < 2) return null
        var best = -1
        var top = Float.NEGATIVE_INFINITY
        var second = Float.NEGATIVE_INFINITY
        scores.forEachIndexed { i, score ->
            if (!score.isFinite()) return null
            if (score > top) { second = top; top = score; best = i }
            else if (score > second) second = score
        }
        return best.takeIf { top >= .65f && top - second >= .18f }
    }

    /** One interpreter per open art studio. No model load until the first valid sketch.
     * Closing during inference defers native release until the active call finishes.
     * Never queue concurrent inference or retain a global interpreter. */
    internal class Session(context: Context) : AutoCloseable {
        private val assets = context.applicationContext.assets
        private val closed = AtomicBoolean(false)
        private val lock = ReentrantLock()
        private var engine: Engine? = null

        private class Engine(val model: ByteBuffer, val labels: List<String>, val interpreter: Interpreter) : AutoCloseable {
            val input = ByteBuffer.allocateDirect(784).order(ByteOrder.nativeOrder())
            val output = ByteBuffer.allocateDirect(345).order(ByteOrder.nativeOrder())
            val scores = FloatArray(345)
            override fun close() = interpreter.close()
        }

        // Uncompressed APK assets can be mapped directly instead of reserving a 5 MB buffer.
        // Keep the bounded copy path for APKs that compress the model.
        private fun loadModel(): ByteBuffer {
            val path = "quickdraw/model.tflite"
            try {
                assets.openFd(path).use { asset ->
                    require(asset.declaredLength in 1L..5_000_000L)
                    asset.createInputStream().use { stream ->
                        return stream.channel.map(
                            java.nio.channels.FileChannel.MapMode.READ_ONLY,
                            asset.startOffset,
                            asset.declaredLength
                        ).order(ByteOrder.nativeOrder())
                    }
                }
            } catch (_: java.io.IOException) {
                // Compressed assets do not expose a file descriptor.
            }
            val model = ByteBuffer.allocateDirect(5_000_000).order(ByteOrder.nativeOrder())
            assets.open(path).use { source ->
                val chunk = ByteArray(8192)
                while (true) {
                    val count = source.read(chunk)
                    if (count < 0) break
                    require(count <= model.remaining())
                    model.put(chunk, 0, count)
                }
            }
            require(model.position() > 0)
            model.flip()
            return model
        }

        private fun open(): Engine {
            val labels = assets.open("quickdraw/labels.txt").bufferedReader().use { reader ->
                (0..345).mapNotNull { reader.readLine() }
            }
            require(labels.size == 345 && labels.distinct().size == 345 && labels.none { it.isBlank() })
            val model = loadModel()
            val interpreter = Interpreter(model, Interpreter.Options().setNumThreads(1))
            try {
                val inputTensor = interpreter.getInputTensor(0)
                val outputTensor = interpreter.getOutputTensor(0)
                require(inputTensor.shape().contentEquals(intArrayOf(1,28,28,1)))
                require(outputTensor.shape().contentEquals(intArrayOf(1,345)))
                require(inputTensor.dataType() == DataType.UINT8 && outputTensor.dataType() == DataType.UINT8)
                val iq = inputTensor.quantizationParams(); val oq = outputTensor.quantizationParams()
                require(iq.scale.isFinite() && oq.scale.isFinite() && iq.scale > 0f && oq.scale > 0f)
                return Engine(model, labels, interpreter)
            } catch (e: Exception) {
                interpreter.close()
                throw e
            }
        }

        fun guess(mask: BooleanArray, width: Int, height: Int): String? {
            if (closed.get() || !lock.tryLock()) return null
            try {
                if (closed.get()) return null
                val values = input(mask, width, height) ?: return null
                val e = engine ?: open().also { engine = it }
                val iq = e.interpreter.getInputTensor(0).quantizationParams()
                val oq = e.interpreter.getOutputTensor(0).quantizationParams()
                e.input.clear()
                values.forEach { v -> e.input.put((v/iq.scale+iq.zeroPoint).roundToInt().coerceIn(0,255).toByte()) }
                e.input.rewind()
                e.output.clear()
                e.interpreter.run(e.input, e.output)
                for (i in e.scores.indices) {
                    e.scores[i] = ((e.output.get(i).toInt() and 255)-oq.zeroPoint)*oq.scale
                }
                if (closed.get()) return null
                return confidentIndex(e.scores)?.let { spanish[e.labels[it]] }
            } catch (failure: Exception) {
                // An interpreter that failed during inference must not be reused.
                // Close under the same lock and permit a clean retry next time.
                val failed = engine
                engine = null
                runCatching { failed?.close() }
                throw failure
            } finally {
                lock.unlock()
                if (closed.get()) releaseIfIdle()
            }
        }

        private fun releaseIfIdle() {
            if (!lock.tryLock()) return
            try {
                val old = engine
                engine = null
                runCatching { old?.close() }
            } finally { lock.unlock() }
        }

        override fun close() {
            closed.set(true)
            releaseIfIdle()
        }
    }

    fun guess(context: Context, mask: BooleanArray, width: Int, height: Int): String? =
        Session(context).use { it.guess(mask, width, height) }
}
