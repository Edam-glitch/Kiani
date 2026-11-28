package com.example.ui.components

import android.content.Context
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.DataType
import java.io.FileInputStream
import java.nio.channels.FileChannel
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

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
        runCatching { context.assets.open("quickdraw/model.tflite").use { true } }.getOrDefault(false)

    /** Normalize the visible ink to a centered 28x28 input, bright strokes on dark background
     * as in the original QuickDraw NumPy bitmaps used by the training script.
     */
    fun input(mask: BooleanArray, width: Int, height: Int): FloatArray? {
        if (width !in 8..96 || height !in 8..96 || mask.size != width*height) return null
        val points = mask.indices.filter { mask[it] }
        if (points.size < 16 || points.size > mask.size/2) return null
        val x0 = points.minOf { it % width }; val x1 = points.maxOf { it % width }
        val y0 = points.minOf { it / width }; val y1 = points.maxOf { it / width }
        val span = maxOf(x1-x0+1, y1-y0+1)
        if (span < 8) return null
        val output = FloatArray(784)
        val scale = 24f/span
        points.forEach { i ->
            val x = ((i%width-(x0+x1)/2f)*scale+13.5f).roundToInt().coerceIn(0,27)
            val y = ((i/width-(y0+y1)/2f)*scale+13.5f).roundToInt().coerceIn(0,27)
            output[y*28+x] = 1f
        }
        return output
    }

    fun guess(context: Context, mask: BooleanArray, width: Int, height: Int): String? {
        val values = input(mask, width, height) ?: return null
        val labels = context.assets.open("quickdraw/labels.txt").bufferedReader().use { it.readLines() }
        require(labels.size == 345 && labels.distinct().size == 345)
        // Read-only mapping avoids copying 5 MB into a new direct buffer per request.
        // Gradle stores the model uncompressed in the APK. No persistent interpreter.
        val model = context.assets.openFd("quickdraw/model.tflite").use { asset ->
            require(asset.length in 8L..5_000_000L)
            FileInputStream(asset.fileDescriptor).use { stream ->
                stream.channel.map(FileChannel.MapMode.READ_ONLY, asset.startOffset, asset.length)
                    .order(ByteOrder.nativeOrder())
            }
        }
        Interpreter(model, Interpreter.Options().setNumThreads(1)).use { interpreter ->
            val inputTensor = interpreter.getInputTensor(0)
            val outputTensor = interpreter.getOutputTensor(0)
            require(inputTensor.shape().contentEquals(intArrayOf(1,28,28,1)))
            require(outputTensor.shape().contentEquals(intArrayOf(1,345)))
            require(inputTensor.dataType() == DataType.UINT8 && outputTensor.dataType() == DataType.UINT8)
            val iq = inputTensor.quantizationParams()
            val oq = outputTensor.quantizationParams()
            require(iq.scale > 0f && oq.scale > 0f)
            val input = ByteBuffer.allocateDirect(784).order(ByteOrder.nativeOrder())
            values.forEach { v -> input.put((v/iq.scale+iq.zeroPoint).roundToInt().coerceIn(0,255).toByte()) }
            input.rewind()
            val output = ByteBuffer.allocateDirect(345).order(ByteOrder.nativeOrder())
            interpreter.run(input, output)
            var bestIndex = -1
            var best = Float.NEGATIVE_INFINITY
            var second = Float.NEGATIVE_INFINITY
            for (i in 0 until 345) {
                val score = ((output.get(i).toInt() and 255) - oq.zeroPoint) * oq.scale
                if (score > best) {
                    second = best
                    best = score
                    bestIndex = i
                } else if (score > second) {
                    second = score
                }
            }
            if (bestIndex < 0 || best < .65f || best-second < .18f) return null
            // All 345 classes participate in inference. Only reviewed Spanish labels are shown.
            return spanish[labels[bestIndex]]
        }
    }
}
