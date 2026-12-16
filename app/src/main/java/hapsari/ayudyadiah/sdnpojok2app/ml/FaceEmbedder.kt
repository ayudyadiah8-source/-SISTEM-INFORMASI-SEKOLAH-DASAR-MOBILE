package hapsari.ayudyadiah.sdnpojok2app.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max

/** On-device image classifier for the face classes exported with this app. */
class FaceEmbedder(context: Context) : Closeable {

    data class Prediction(val label: String, val confidence: Float)

    val labels: List<String> = context.assets.open(LABELS_ASSET).bufferedReader().useLines { lines ->
        lines.mapNotNull { line ->
            LABEL_PATTERN.matchEntire(line.trim())?.groupValues?.get(1)?.trim()
                ?.takeIf(String::isNotEmpty)
        }.toList()
    }

    private val modelBytes = context.assets.open(MODEL_ASSET).use { it.readBytes() }
    private val modelBuffer = ByteBuffer.allocateDirect(modelBytes.size).apply {
        order(ByteOrder.nativeOrder())
        put(modelBytes)
        rewind()
    }
    private val interpreter = Interpreter(modelBuffer, Interpreter.Options().setNumThreads(2))
    private val inputShape = interpreter.getInputTensor(0).shape()
    private val outputShape = interpreter.getOutputTensor(0).shape()
    private val width = inputShape.getOrNull(2) ?: error("Bentuk input model tidak dikenal")
    private val height = inputShape.getOrNull(1) ?: error("Bentuk input model tidak dikenal")
    private val outputCount = outputShape.lastOrNull() ?: error("Bentuk output model tidak dikenal")

    init {
        require(inputShape.size == 4 && inputShape[0] == 1 && inputShape[3] == 3) {
            "Model wajah harus menerima gambar RGB berbentuk [1, tinggi, lebar, 3]."
        }
        require(interpreter.getInputTensor(0).dataType() == DataType.FLOAT32) {
            "Model ini mengharapkan input FLOAT32, tetapi format tensor berbeda."
        }
        require(interpreter.getOutputTensor(0).dataType() == DataType.FLOAT32) {
            "Model ini mengharapkan output FLOAT32, tetapi format tensor berbeda."
        }
        require(labels.size == outputCount) {
            "Jumlah labels (${labels.size}) tidak sama dengan output model ($outputCount)."
        }
    }

    @Synchronized
    fun classify(bitmap: Bitmap, rotationDegrees: Int): Prediction {
        val upright = if (rotationDegrees == 0) {
            bitmap
        } else {
            val transform = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
        }
        val input = imageToInput(upright)
        val scores = Array(1) { FloatArray(outputCount) }
        interpreter.run(input, scores)
        val bestIndex = scores[0].indices.maxByOrNull { scores[0][it] }
            ?: error("Model tidak menghasilkan prediksi.")
        return Prediction(labels[bestIndex], scores[0][bestIndex])
    }

    private fun imageToInput(bitmap: Bitmap): ByteBuffer {
        val scale = max(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height)
        val resizedWidth = (bitmap.width * scale).toInt().coerceAtLeast(width)
        val resizedHeight = (bitmap.height * scale).toInt().coerceAtLeast(height)
        val resized = Bitmap.createScaledBitmap(bitmap, resizedWidth, resizedHeight, true)
        val left = (resizedWidth - width) / 2
        val top = (resizedHeight - height) / 2
        val cropped = Bitmap.createBitmap(resized, left, top, width, height)
        val pixels = IntArray(width * height)
        cropped.getPixels(pixels, 0, width, 0, 0, width, height)
        val input = ByteBuffer.allocateDirect(width * height * 3 * 4).order(ByteOrder.nativeOrder())
        for (pixel in pixels) {
            input.putFloat(((pixel shr 16) and 0xFF) / 255f)
            input.putFloat(((pixel shr 8) and 0xFF) / 255f)
            input.putFloat((pixel and 0xFF) / 255f)
        }
        input.rewind()
        return input
    }

    override fun close() {
        interpreter.close()
    }

    private companion object {
        const val MODEL_ASSET = "model_unquant.tflite"
        const val LABELS_ASSET = "labels.txt"
        val LABEL_PATTERN = Regex("^\\d+\\s+(.+)$")
    }
}