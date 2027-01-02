package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.sqrt

/**
 * Offline on-device MobileNetV3-Small neural image embedder backed by LiteRT 1.4.0.
 *
 * Gracefully degrades (returning null / isAvailable = false) on environments without native
 * TFLite binaries (e.g. JVM/Robolectric unit tests) or if the model asset is unavailable.
 */
object NeuralImageEmbedder {

    const val MODEL_ASSET_NAME = "mobilenet_v3_large.tflite"
    const val INPUT_SIZE = 224
    private const val NUM_THREADS = 4

    private val initLock = Any()
    private val runLock = Any()

    // Reusable scratch buffers guarded by runLock (eliminates ~600 KB allocations per pass)
    private val reusablePixels = IntArray(INPUT_SIZE * INPUT_SIZE)
    private val reusableLumas = FloatArray(INPUT_SIZE * INPUT_SIZE)
    private val reusableFloatInput: ByteBuffer by lazy {
        ByteBuffer.allocateDirect(INPUT_SIZE * INPUT_SIZE * 3 * 4).order(ByteOrder.nativeOrder())
    }
    private val reusableUint8Input: ByteBuffer by lazy {
        ByteBuffer.allocateDirect(INPUT_SIZE * INPUT_SIZE * 3).order(ByteOrder.nativeOrder())
    }
    private var reusableFloatOutput: Array<FloatArray>? = null
    private var reusableUint8Output: Array<ByteArray>? = null

    @Volatile
    private var interpreter: Interpreter? = null

    @Volatile
    private var initAttempted = false

    @Volatile
    private var outputDimension: Int = 0

    @Volatile
    private var inputIsFloat32: Boolean = true

    @Volatile
    private var outputIsFloat32: Boolean = true

    fun isAvailable(context: Context?): Boolean {
        return ensureInterpreter(context) != null
    }

    fun getOutputDimension(context: Context?): Int {
        ensureInterpreter(context)
        return outputDimension
    }

    private fun ensureInterpreter(context: Context?): Interpreter? {
        interpreter?.let { return it }
        if (initAttempted) return null
        val ctx = context?.applicationContext ?: return null

        synchronized(initLock) {
            interpreter?.let { return it }
            if (initAttempted) return null
            initAttempted = true

            val created = runCatching {
                val modelBuffer = loadModelBuffer(ctx)
                val options = Interpreter.Options().apply {
                    setNumThreads(NUM_THREADS)
                    setUseXNNPACK(true)
                }
                val interp = Interpreter(modelBuffer, options)
                val inputTensor = interp.getInputTensor(0)
                val outputTensor = interp.getOutputTensor(0)
                inputIsFloat32 = inputTensor.dataType() == DataType.FLOAT32
                outputIsFloat32 = outputTensor.dataType() == DataType.FLOAT32

                val outShape = outputTensor.shape()
                val dim = outShape.lastOrNull() ?: 0
                if (dim <= 0) {
                    interp.close()
                    return@runCatching null
                }
                outputDimension = dim
                reusableFloatOutput = if (outputIsFloat32) Array(1) { FloatArray(dim) } else null
                reusableUint8Output = if (!outputIsFloat32) Array(1) { ByteArray(dim) } else null
                interp
            }.getOrNull()

            interpreter = created
            return created
        }
    }

    private fun loadModelBuffer(context: Context): ByteBuffer {
        return try {
            val afd = context.assets.openFd(MODEL_ASSET_NAME)
            afd.use {
                FileInputStream(it.fileDescriptor).use { fis ->
                    val channel = fis.channel
                    channel.map(FileChannel.MapMode.READ_ONLY, it.startOffset, it.declaredLength)
                }
            }
        } catch (_: Throwable) {
            val bytes = context.assets.open(MODEL_ASSET_NAME).use { it.readBytes() }
            ByteBuffer.allocateDirect(bytes.size).apply {
                order(ByteOrder.nativeOrder())
                put(bytes)
                rewind()
            }
        }
    }

    /**
     * Runs the RGB pass: captures exact color, branding, logo, and packaging layout.
     * Returns an L2-normalized float embedding vector, or null if LiteRT is unavailable.
     */
    fun embedRgb(bitmap: Bitmap, context: Context?): FloatArray? {
        return runEmbedding(bitmap = bitmap, grayscale = false, context = context)
    }

    /**
     * Runs the luminance-only grayscale pass with mild contrast stretching so color-inverted
     * or different-flavor packaging of the same product still produces high structural similarity.
     */
    fun embedGrayscale(bitmap: Bitmap, context: Context?): FloatArray? {
        return runEmbedding(bitmap = bitmap, grayscale = true, context = context)
    }

    private fun runEmbedding(
        bitmap: Bitmap,
        grayscale: Boolean,
        context: Context?
    ): FloatArray? {
        val interp = ensureInterpreter(context) ?: return null
        val dim = outputDimension
        if (dim <= 0) return null

        return runCatching {
            val square = VisualFeatureExtractor.centerCropSquare(bitmap, INPUT_SIZE)
            val outputVector = FloatArray(dim)
            try {
                synchronized(runLock) {
                    square.getPixels(reusablePixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
                    val inputBuffer = if (inputIsFloat32) {
                        fillFloatInputBuffer(reusablePixels, grayscale)
                    } else {
                        fillUint8InputBuffer(reusablePixels, grayscale)
                    }
                    inputBuffer.rewind()
                    if (outputIsFloat32) {
                        val outArray = reusableFloatOutput ?: Array(1) { FloatArray(dim) }.also {
                            reusableFloatOutput = it
                        }
                        interp.run(inputBuffer, outArray)
                        System.arraycopy(outArray[0], 0, outputVector, 0, dim)
                    } else {
                        val outBytes = reusableUint8Output ?: Array(1) { ByteArray(dim) }.also {
                            reusableUint8Output = it
                        }
                        interp.run(inputBuffer, outBytes)
                        val outTensor = interp.getOutputTensor(0)
                        val qParams = outTensor.quantizationParams()
                        val scale = if (qParams.scale > 0f) qParams.scale else 1f
                        val zeroPoint = qParams.zeroPoint
                        for (i in 0 until dim) {
                            val unsigned = outBytes[0][i].toInt() and 0xFF
                            outputVector[i] = (unsigned - zeroPoint) * scale
                        }
                    }
                }
            } finally {
                if (square !== bitmap && !square.isRecycled) {
                    square.recycle()
                }
            }

            l2Normalize(outputVector)
            outputVector
        }.getOrNull()
    }

    private fun fillFloatInputBuffer(pixels: IntArray, grayscale: Boolean): ByteBuffer {
        val buffer = reusableFloatInput
        buffer.clear()

        if (!grayscale) {
            // Mild clamped gray-world white balance so warm/cool shop lighting doesn't skew RGB scores
            var meanR = 0f
            var meanG = 0f
            var meanB = 0f
            for (px in pixels) {
                meanR += Color.red(px)
                meanG += Color.green(px)
                meanB += Color.blue(px)
            }
            val invCount = 1f / pixels.size.toFloat()
            meanR *= invCount
            meanG *= invCount
            meanB *= invCount
            val avgGray = (meanR + meanG + meanB) / 3f
            val gainR = if (meanR > 8f) (avgGray / meanR).coerceIn(0.85f, 1.15f) else 1f
            val gainG = if (meanG > 8f) (avgGray / meanG).coerceIn(0.85f, 1.15f) else 1f
            val gainB = if (meanB > 8f) (avgGray / meanB).coerceIn(0.85f, 1.15f) else 1f

            for (px in pixels) {
                val r = (Color.red(px) * gainR / 255f).coerceIn(0f, 1f)
                val g = (Color.green(px) * gainG / 255f).coerceIn(0f, 1f)
                val b = (Color.blue(px) * gainB / 255f).coerceIn(0f, 1f)
                buffer.putFloat(r)
                buffer.putFloat(g)
                buffer.putFloat(b)
            }
        } else {
            // Soft highlight compression without min/max stretching so shiny plastic glare streaks
            // don't turn into high-contrast fake edges.
            for (px in pixels) {
                val luma = (0.299f * Color.red(px) + 0.587f * Color.green(px) + 0.114f * Color.blue(px)) / 255f
                val v = if (luma > 0.88f) {
                    0.88f + (luma - 0.88f) * 0.25f
                } else {
                    luma
                }.coerceIn(0f, 1f)
                buffer.putFloat(v)
                buffer.putFloat(v)
                buffer.putFloat(v)
            }
        }
        buffer.rewind()
        return buffer
    }

    private fun fillUint8InputBuffer(pixels: IntArray, grayscale: Boolean): ByteBuffer {
        val buffer = reusableUint8Input
        buffer.clear()

        if (!grayscale) {
            for (px in pixels) {
                buffer.put(Color.red(px).toByte())
                buffer.put(Color.green(px).toByte())
                buffer.put(Color.blue(px).toByte())
            }
        } else {
            for (px in pixels) {
                val luma = (0.299f * Color.red(px) + 0.587f * Color.green(px) + 0.114f * Color.blue(px))
                    .toInt()
                    .coerceIn(0, 255)
                    .toByte()
                buffer.put(luma)
                buffer.put(luma)
                buffer.put(luma)
            }
        }
        buffer.rewind()
        return buffer
    }

    private fun l2Normalize(vec: FloatArray) {
        var sumSq = 0f
        for (v in vec) {
            sumSq += v * v
        }
        val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
        for (i in vec.indices) {
            vec[i] /= norm
        }
    }
}
