package com.cacaoforecast.ai.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.util.Log
import com.cacaoforecast.ai.domain.ml.DetectedFruitBox
import com.cacaoforecast.ai.domain.ml.FruitAnalysisEngine
import com.cacaoforecast.ai.domain.ml.FruitHealthCategory
import com.cacaoforecast.ai.domain.ml.PlantPhotoAnalysisResult
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Motor de inferência TFLite session-scoped com:
 * - Afinidade estrita de thread (`workerExecutor` para contagem, `diseaseWorkerExecutor` para doença);
 * - Execução paralela em CPUs 6+ núcleos via `asReadOnlyBuffer()` sem alocação extra;
 * - Buffers nativos `DirectByteBuffer` na entrada e na saída (zero reflexão JNI por frame);
 * - Aceleração opcional por GPU (`GpuDelegate`) com guarda contra falhas e fallback XNNPACK.
 */
class TfliteFruitAnalysisEngine(
    private val context: Context
) : FruitAnalysisEngine {

    private val workerExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "cacao-ml-worker").apply { isDaemon = true }
    }
    private val workerDispatcher = workerExecutor.asCoroutineDispatcher()

    private val diseaseWorkerExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "cacao-ml-disease-worker").apply { isDaemon = true }
    }

    private var countInterpreter: Interpreter? = null
    private var diseaseInterpreter: Interpreter? = null
    private var countGpuDelegate: GpuDelegate? = null
    private var diseaseGpuDelegate: GpuDelegate? = null
    private var countIsGpu: Boolean = false
    private var diseaseIsGpu: Boolean = false

    private var letterboxBitmap: Bitmap? = null
    private var letterboxPixels: IntArray? = null
    private var sharedInputBuffer: ByteBuffer? = null
    private var sharedFloatView: FloatBuffer? = null
    private var diseaseInputBuffer: ByteBuffer? = null
    private var diseaseFloatView: FloatBuffer? = null
    private var sharedFloatArray: FloatArray? = null

    private var countOutBuf: ByteBuffer? = null
    private var countOutFloatView: FloatBuffer? = null
    private var countOutMatrix: Array<FloatArray>? = null
    private var countOutShape: IntArray = intArrayOf(1, 5, YoloTfliteInterpreter.DEFAULT_ANCHORS)

    private var diseaseOutBuf: ByteBuffer? = null
    private var diseaseOutFloatView: FloatBuffer? = null
    private var diseaseOutMatrix: Array<FloatArray>? = null
    private var diseaseOutShape: IntArray = intArrayOf(1, 8, YoloTfliteInterpreter.DEFAULT_ANCHORS)

    private val letterboxPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    override suspend fun prepareSession(): Result<Unit> = withContext(workerDispatcher) {
        runCatching {
            if (countInterpreter != null && diseaseInterpreter != null) return@runCatching

            val numThreads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 4)

            // Inicia criação do modelo de doença na sua thread proprietária em paralelo
            val diseaseInitFuture = diseaseWorkerExecutor.submit<LoadedModel> {
                loadModelOnCurrentThread(DetectionConfig.ASSET_DISEASE_MODEL, numThreads)
            }

            val countLoaded = loadModelOnCurrentThread(DetectionConfig.ASSET_COUNT_MODEL, numThreads)
            countInterpreter = countLoaded.interpreter
            countGpuDelegate = countLoaded.gpuDelegate
            countIsGpu = countLoaded.isGpu

            val diseaseLoaded = diseaseInitFuture.get()
            diseaseInterpreter = diseaseLoaded.interpreter
            diseaseGpuDelegate = diseaseLoaded.gpuDelegate
            diseaseIsGpu = diseaseLoaded.isGpu

            val inputSize = YoloTfliteInterpreter.INPUT_SIZE
            val totalPixels = inputSize * inputSize
            val neededFloats = totalPixels * 3

            if (letterboxBitmap == null) {
                letterboxBitmap = Bitmap.createBitmap(inputSize, inputSize, Bitmap.Config.ARGB_8888)
            }
            if (letterboxPixels == null) {
                letterboxPixels = IntArray(totalPixels)
            }
            if (sharedInputBuffer == null) {
                val buf = ByteBuffer.allocateDirect(neededFloats * 4).order(ByteOrder.nativeOrder())
                sharedInputBuffer = buf
                sharedFloatView = buf.asFloatBuffer()
            }
            if (diseaseInputBuffer == null) {
                val buf = ByteBuffer.allocateDirect(neededFloats * 4).order(ByteOrder.nativeOrder())
                diseaseInputBuffer = buf
                diseaseFloatView = buf.asFloatBuffer()
            }
            if (sharedFloatArray == null) {
                sharedFloatArray = FloatArray(neededFloats)
            }

            if (countOutBuf == null) {
                val shape = countInterpreter!!.getOutputTensor(0).shape() // [1, 5, 8400]
                countOutShape = shape
                val rows = shape[1]
                val cols = shape[2]
                val buf = ByteBuffer.allocateDirect(rows * cols * 4).order(ByteOrder.nativeOrder())
                countOutBuf = buf
                countOutFloatView = buf.asFloatBuffer()
                countOutMatrix = Array(rows) { FloatArray(cols) }
            }
            if (diseaseOutBuf == null) {
                val shape = diseaseInterpreter!!.getOutputTensor(0).shape() // [1, 8, 8400]
                diseaseOutShape = shape
                val rows = shape[1]
                val cols = shape[2]
                val buf = ByteBuffer.allocateDirect(rows * cols * 4).order(ByteOrder.nativeOrder())
                diseaseOutBuf = buf
                diseaseOutFloatView = buf.asFloatBuffer()
                diseaseOutMatrix = Array(rows) { FloatArray(cols) }
            }
        }.onFailure {
            releaseInternal()
        }
    }

    override suspend fun analyzePhoto(
        photoUri: Uri,
        countThreshold: Float,
        diseaseThreshold: Float,
        maxResults: Int
    ): Result<PlantPhotoAnalysisResult> = withContext(workerDispatcher) {
        runCatching {
            if (countInterpreter == null || diseaseInterpreter == null) {
                prepareSession().getOrThrow()
            }

            val tStart = System.currentTimeMillis()
            val bitmap = BitmapExifLoader.loadSharedOrientedBitmap(
                context = context,
                uri = photoUri,
                maxDim = DetectionConfig.IMAGE_MAX_DECODE_DIM
            ) ?: error("Não foi possível carregar a foto capturada.")

            val imgW = bitmap.width
            val imgH = bitmap.height
            val inputSize = YoloTfliteInterpreter.INPUT_SIZE
            val geometry = LetterboxGeometry.compute(imgW, imgH, inputSize)

            val lbBitmap = letterboxBitmap!!
            val canvas = Canvas(lbBitmap)
            canvas.drawColor(Color.rgb(114, 114, 114))
            val newW = kotlin.math.round(imgW * geometry.scale).toInt().coerceAtLeast(1)
            val newH = kotlin.math.round(imgH * geometry.scale).toInt().coerceAtLeast(1)
            val destRect = RectF(
                geometry.padX,
                geometry.padY,
                geometry.padX + newW,
                geometry.padY + newH
            )
            canvas.drawBitmap(bitmap, null, destRect, letterboxPaint)

            val pixels = letterboxPixels!!
            lbBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)

            val fArr = sharedFloatArray!!
            var outIdx = 0
            for (px in pixels) {
                fArr[outIdx++] = FLOAT_NORM_LUT[(px shr 16) and 0xFF]
                fArr[outIdx++] = FLOAT_NORM_LUT[(px shr 8) and 0xFF]
                fArr[outIdx++] = FLOAT_NORM_LUT[px and 0xFF]
            }

            val inputBuf = sharedInputBuffer!!
            val floatView = sharedFloatView!!
            floatView.rewind()
            floatView.put(fArr)
            inputBuf.rewind()

            val dInputBuf = diseaseInputBuffer!!
            val dFloatView = diseaseFloatView!!
            dFloatView.rewind()
            dFloatView.put(fArr)
            dInputBuf.rewind()

            val cOutBuf = countOutBuf!!
            val dOutBuf = diseaseOutBuf!!
            dOutBuf.rewind()
            cOutBuf.rewind()

            // Executa contagem na workerExecutor e doença na sua thread proprietária (em paralelo quando 6+ núcleos)
            if (Runtime.getRuntime().availableProcessors() >= 6) {
                val diseaseFuture = diseaseWorkerExecutor.submit {
                    diseaseInterpreter!!.run(dInputBuf, dOutBuf)
                }
                try {
                    countInterpreter!!.run(inputBuf, cOutBuf)
                } finally {
                    diseaseFuture.get()
                }
            } else {
                countInterpreter!!.run(inputBuf, cOutBuf)
                diseaseWorkerExecutor.submit {
                    diseaseInterpreter!!.run(dInputBuf, dOutBuf)
                }.get()
            }

            val outCount = copyFlatBufferToMatrix(countOutFloatView!!, countOutMatrix!!)
            val countTransposed = countOutShape[1] < countOutShape[2]
            val countClasses = (minOf(countOutShape[1], countOutShape[2]) - 4).coerceAtLeast(1)
            val decodedCount = YoloTfliteInterpreter.decodeAndNms(
                outputMatrix = outCount,
                numClasses = countClasses,
                transposed = countTransposed,
                geometry = geometry,
                scoreThreshold = countThreshold,
                maxResults = maxResults,
                letterboxPixels = null,
                applyDiseaseColorRefinement = false
            )

            val outDisease = copyFlatBufferToMatrix(diseaseOutFloatView!!, diseaseOutMatrix!!)
            val diseaseTransposed = diseaseOutShape[1] < diseaseOutShape[2]
            val diseaseClasses = (minOf(diseaseOutShape[1], diseaseOutShape[2]) - 4).coerceAtLeast(1)
            val rawMaxDiseaseProbs = computeMaxDiseaseProbs(
                matrix = outDisease,
                numClasses = diseaseClasses,
                transposed = diseaseTransposed
            )
            val globalDiseaseThresh = diseaseThreshold.coerceAtMost(DetectionConfig.GLOBAL_DISEASE_FLOOR)
            val decodedDisease = YoloTfliteInterpreter.decodeAndNms(
                outputMatrix = outDisease,
                numClasses = diseaseClasses,
                transposed = diseaseTransposed,
                geometry = geometry,
                scoreThreshold = globalDiseaseThresh,
                maxResults = maxResults,
                letterboxPixels = pixels,
                applyDiseaseColorRefinement = true
            )

            val countingInputs = decodedCount.map {
                DualModelFusionProcessor.FusionBoxInput(
                    normLeft = it.normLeft,
                    normTop = it.normTop,
                    normRight = it.normRight,
                    normBottom = it.normBottom,
                    category = FruitHealthCategory.SADIO,
                    confidence = it.confidence
                )
            }
            val diseaseInputs = decodedDisease.map {
                DualModelFusionProcessor.FusionBoxInput(
                    normLeft = it.normLeft,
                    normTop = it.normTop,
                    normRight = it.normRight,
                    normBottom = it.normBottom,
                    category = it.category,
                    confidence = it.confidence
                )
            }

            val initialFused = DualModelFusionProcessor.fuse(
                countingBoxes = countingInputs,
                diseaseBoxes = diseaseInputs,
                iouMinimo = DetectionConfig.FUSION_MIN_IOU,
                diseaseMinConfidence = diseaseThreshold,
                maxResults = maxResults,
                cropFallbackClassifier = { box ->
                    CacaoColorHeuristics.classificarRecorteDoencaCacau(
                        bitmap,
                        RectF(
                            box.normLeft * imgW,
                            box.normTop * imgH,
                            box.normRight * imgW,
                            box.normBottom * imgH
                        )
                    )
                }
            )

            val globalPassMs = (System.currentTimeMillis() - tStart).coerceAtLeast(1L)
            val mosaicStartMs = System.currentTimeMillis()
            val (fusedBoxes, mosaicPromoted) = refineHealthyBoxesWithDiseaseMosaic(
                bitmap = bitmap,
                boxes = initialFused,
                diseaseInterpreter = diseaseInterpreter!!,
                dOutBuf = dOutBuf,
                dOutFloatView = diseaseOutFloatView!!,
                dOutMatrix = outDisease,
                diseaseClasses = diseaseClasses,
                diseaseTransposed = diseaseTransposed,
                scoreThreshold = globalDiseaseThresh,
                globalPassMs = globalPassMs
            )
            val mosaicMs = (System.currentTimeMillis() - mosaicStartMs).coerceAtLeast(0L)

            val countHealthy = fusedBoxes.count { !it.category.isDiseased }
            val countPodridao = fusedBoxes.count { it.category == FruitHealthCategory.PODRIDAO_PARDA }
            val countMoniliase = fusedBoxes.count { it.category == FruitHealthCategory.MONILIASE }
            val countVassoura = fusedBoxes.count { it.category == FruitHealthCategory.VASSOURA_BRUXA }
            val countDiseased = countPodridao + countMoniliase + countVassoura
            val elapsed = (System.currentTimeMillis() - tStart).coerceAtLeast(1L)
            val backendTag = when {
                countIsGpu && diseaseIsGpu -> "GPU"
                countIsGpu || diseaseIsGpu -> "HYBRID"
                else -> "CPU"
            }

            runCatching {
                Log.i(
                    "CacaoML",
                    String.format(
                        java.util.Locale.US,
                        "backend=%s img=%dx%d countDet=%d globalDisDet=%d rawMax=[PP=%.2f, MO=%.2f, SA=%.2f, VB=%.2f] mosaicPromoted=%d final=[SA=%d, PP=%d, MO=%d, VB=%d] globalMs=%d mosaicMs=%d ms=%d",
                        backendTag,
                        imgW,
                        imgH,
                        decodedCount.size,
                        decodedDisease.size,
                        rawMaxDiseaseProbs[0],
                        rawMaxDiseaseProbs[1],
                        rawMaxDiseaseProbs[2],
                        rawMaxDiseaseProbs[3],
                        mosaicPromoted,
                        countHealthy,
                        countPodridao,
                        countMoniliase,
                        countVassoura,
                        globalPassMs,
                        mosaicMs,
                        elapsed
                    )
                )
            }

            PlantPhotoAnalysisResult(
                boxes = fusedBoxes,
                countHealthy = countHealthy,
                countDiseased = countDiseased,
                countPodridaoParda = countPodridao,
                countMoniliase = countMoniliase,
                countVassouraBruxa = countVassoura,
                imageWidthPx = imgW,
                imageHeightPx = imgH,
                inferenceTimeMs = elapsed
            )
        }
    }

    /**
     * 2º estágio em alta resolução (Mosaico 2×2): reavalia frutos pequenos/médios ainda
     * classificados como `SADIO`, respeitando o orçamento de latência do aparelho para manter a UX ágil.
     */
    private fun refineHealthyBoxesWithDiseaseMosaic(
        bitmap: Bitmap,
        boxes: List<DetectedFruitBox>,
        diseaseInterpreter: Interpreter,
        dOutBuf: ByteBuffer,
        dOutFloatView: FloatBuffer,
        dOutMatrix: Array<FloatArray>,
        diseaseClasses: Int,
        diseaseTransposed: Boolean,
        scoreThreshold: Float,
        globalPassMs: Long
    ): Pair<List<DetectedFruitBox>, Int> {
        val maxMosaicCrops = when {
            globalPassMs <= DetectionConfig.MOSAIC_FAST_BUDGET_MS -> DetectionConfig.MOSAIC_FAST_MAX_CROPS
            globalPassMs <= DetectionConfig.MOSAIC_MID_BUDGET_MS -> DetectionConfig.MOSAIC_MID_MAX_CROPS
            else -> 0
        }
        if (maxMosaicCrops == 0) return boxes to 0

        val candidateIndices = boxes.indices
            .filter { idx ->
                val b = boxes[idx]
                b.category == FruitHealthCategory.SADIO &&
                    (b.normRight - b.normLeft) < DetectionConfig.MOSAIC_MAX_BOX_NORM_SPAN &&
                    (b.normBottom - b.normTop) < DetectionConfig.MOSAIC_MAX_BOX_NORM_SPAN
            }
            .sortedByDescending { idx ->
                val b = boxes[idx]
                (b.normRight - b.normLeft) * (b.normBottom - b.normTop)
            }
            .take(maxMosaicCrops)

        if (candidateIndices.isEmpty()) return boxes to 0

        val imgW = bitmap.width
        val imgH = bitmap.height
        val inputSize = YoloTfliteInterpreter.INPUT_SIZE
        val tileSize = inputSize / 2f
        val lbBitmap = letterboxBitmap ?: return boxes to 0
        val pixels = letterboxPixels ?: return boxes to 0
        val fArr = sharedFloatArray ?: return boxes to 0
        val dFloatView = diseaseFloatView ?: return boxes to 0
        val dInputBuf = diseaseInputBuffer ?: return boxes to 0
        val canvasGeometry = LetterboxGeometry.compute(inputSize, inputSize, inputSize)
        val canvas = Canvas(lbBitmap)
        val mutable = boxes.toMutableList()
        var promoted = 0

        val srcRect = Rect()
        val destRect = RectF()
        data class SlotPlacement(
            val boxIndex: Int,
            val qMinX: Float,
            val qMinY: Float,
            val qMaxX: Float,
            val qMaxY: Float,
            val innerLeftNorm: Float,
            val innerTopNorm: Float,
            val innerRightNorm: Float,
            val innerBottomNorm: Float
        )

        for (batch in candidateIndices.chunked(4)) {
            canvas.drawColor(Color.rgb(114, 114, 114))
            val placements = ArrayList<SlotPlacement>(batch.size)

            batch.forEachIndexed { slot, boxIdx ->
                val b = mutable[boxIdx]
                val leftPx = b.normLeft * imgW
                val topPx = b.normTop * imgH
                val rightPx = b.normRight * imgW
                val bottomPx = b.normBottom * imgH
                val boxW = (rightPx - leftPx).coerceAtLeast(4f)
                val boxH = (bottomPx - topPx).coerceAtLeast(4f)
                val padSrcX = boxW * 0.25f
                val padSrcY = boxH * 0.25f

                val sLeft = kotlin.math.floor(leftPx - padSrcX).toInt().coerceIn(0, (imgW - 2).coerceAtLeast(0))
                val sTop = kotlin.math.floor(topPx - padSrcY).toInt().coerceIn(0, (imgH - 2).coerceAtLeast(0))
                val sRight = kotlin.math.ceil(rightPx + padSrcX).toInt().coerceIn((sLeft + 2).coerceAtMost(imgW), imgW)
                val sBottom = kotlin.math.ceil(bottomPx + padSrcY).toInt().coerceIn((sTop + 2).coerceAtMost(imgH), imgH)
                srcRect.set(sLeft, sTop, sRight, sBottom)

                val cropW = (sRight - sLeft).coerceAtLeast(1).toFloat()
                val cropH = (sBottom - sTop).coerceAtLeast(1).toFloat()
                val tileScale = minOf(tileSize / cropW, tileSize / cropH)
                val drawW = cropW * tileScale
                val drawH = cropH * tileScale
                val qx = (slot % 2) * tileSize
                val qy = (slot / 2) * tileSize
                val tilePadX = (tileSize - drawW) / 2f
                val tilePadY = (tileSize - drawH) / 2f

                destRect.set(qx + tilePadX, qy + tilePadY, qx + tilePadX + drawW, qy + tilePadY + drawH)
                canvas.drawBitmap(bitmap, srcRect, destRect, letterboxPaint)

                placements.add(
                    SlotPlacement(
                        boxIndex = boxIdx,
                        qMinX = qx / inputSize,
                        qMinY = qy / inputSize,
                        qMaxX = (qx + tileSize) / inputSize,
                        qMaxY = (qy + tileSize) / inputSize,
                        innerLeftNorm = (qx + tilePadX + (leftPx - sLeft) * tileScale) / inputSize,
                        innerTopNorm = (qy + tilePadY + (topPx - sTop) * tileScale) / inputSize,
                        innerRightNorm = (qx + tilePadX + (rightPx - sLeft) * tileScale) / inputSize,
                        innerBottomNorm = (qy + tilePadY + (bottomPx - sTop) * tileScale) / inputSize
                    )
                )
            }

            lbBitmap.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
            var outIdx = 0
            for (px in pixels) {
                fArr[outIdx++] = FLOAT_NORM_LUT[(px shr 16) and 0xFF]
                fArr[outIdx++] = FLOAT_NORM_LUT[(px shr 8) and 0xFF]
                fArr[outIdx++] = FLOAT_NORM_LUT[px and 0xFF]
            }
            dFloatView.rewind()
            dFloatView.put(fArr)
            dInputBuf.rewind()
            dOutBuf.rewind()
            diseaseWorkerExecutor.submit {
                diseaseInterpreter.run(dInputBuf, dOutBuf)
            }.get()

            copyFlatBufferToMatrix(dOutFloatView, dOutMatrix)
            val mosaicDetections = YoloTfliteInterpreter.decodeAndNms(
                outputMatrix = dOutMatrix,
                numClasses = diseaseClasses,
                transposed = diseaseTransposed,
                geometry = canvasGeometry,
                scoreThreshold = scoreThreshold,
                maxResults = 32,
                letterboxPixels = pixels,
                applyDiseaseColorRefinement = true
            )

            for (slot in placements) {
                val bestDisease = mosaicDetections
                    .asSequence()
                    .filter { det -> det.category.isDiseased }
                    .filter { det ->
                        val cx = (det.normLeft + det.normRight) * 0.5f
                        val cy = (det.normTop + det.normBottom) * 0.5f
                        cx in slot.qMinX..slot.qMaxX && cy in slot.qMinY..slot.qMaxY
                    }
                    .filter { det ->
                        DualModelFusionProcessor.iouNorm(
                            det.normLeft, det.normTop, det.normRight, det.normBottom,
                            slot.innerLeftNorm, slot.innerTopNorm, slot.innerRightNorm, slot.innerBottomNorm
                        ) >= DetectionConfig.MOSAIC_MIN_IOU
                    }
                    .maxByOrNull { it.confidence }

                if (bestDisease != null) {
                    val orig = mutable[slot.boxIndex]
                    mutable[slot.boxIndex] = orig.copy(
                        category = bestDisease.category,
                        confidence = maxOf(orig.confidence, bestDisease.confidence)
                    )
                    promoted++
                }
            }
        }
        return mutable to promoted
    }

    private fun copyFlatBufferToMatrix(
        floatView: FloatBuffer,
        matrix: Array<FloatArray>
    ): Array<FloatArray> {
        floatView.rewind()
        for (r in matrix.indices) {
            val row = matrix[r]
            floatView.get(row, 0, row.size)
        }
        return matrix
    }

    private fun computeMaxDiseaseProbs(
        matrix: Array<FloatArray>,
        numClasses: Int,
        transposed: Boolean
    ): FloatArray {
        val maxes = FloatArray(4)
        val numAnchors = if (transposed) matrix.firstOrNull()?.size ?: 0 else matrix.size
        val classes = numClasses.coerceAtMost(4)
        for (a in 0 until numAnchors) {
            for (c in 0 until classes) {
                val v = if (transposed) matrix[4 + c][a] else matrix[a][4 + c]
                if (v > maxes[c]) maxes[c] = v
            }
        }
        return maxes
    }

    override fun releaseSession() {
        workerExecutor.execute {
            releaseInternal()
        }
    }

    private fun releaseInternal() {
        runCatching { countInterpreter?.close() }
        runCatching { countGpuDelegate?.close() }
        countInterpreter = null
        countGpuDelegate = null
        countIsGpu = false

        runCatching {
            diseaseWorkerExecutor.submit {
                runCatching { diseaseInterpreter?.close() }
                runCatching { diseaseGpuDelegate?.close() }
                diseaseInterpreter = null
                diseaseGpuDelegate = null
                diseaseIsGpu = false
            }.get(1500L, TimeUnit.MILLISECONDS)
        }

        letterboxBitmap?.recycle()
        letterboxBitmap = null
        letterboxPixels = null
        sharedInputBuffer = null
        sharedFloatView = null
        diseaseInputBuffer = null
        diseaseFloatView = null
        sharedFloatArray = null
        countOutBuf = null
        countOutFloatView = null
        countOutMatrix = null
        diseaseOutBuf = null
        diseaseOutFloatView = null
        diseaseOutMatrix = null
        BitmapExifLoader.clearCache()
    }

    private data class LoadedModel(
        val interpreter: Interpreter,
        val gpuDelegate: GpuDelegate?,
        val isGpu: Boolean
    )

    private fun loadModelOnCurrentThread(assetName: String, numThreads: Int): LoadedModel {
        val modelBuffer = loadMappedAsset(assetName)
        tryCreateGpuInterpreter(assetName, modelBuffer)?.let { return it }
        val cpuInterp = try {
            val opts = Interpreter.Options().apply {
                setNumThreads(numThreads)
                setUseXNNPACK(true)
            }
            Interpreter(modelBuffer, opts)
        } catch (_: Throwable) {
            val fallbackOpts = Interpreter.Options().apply {
                setNumThreads(numThreads)
            }
            Interpreter(modelBuffer, fallbackOpts)
        }
        return LoadedModel(cpuInterp, null, isGpu = false)
    }

    private fun tryCreateGpuInterpreter(
        assetName: String,
        modelBuffer: MappedByteBuffer
    ): LoadedModel? {
        val prefs = context.getSharedPreferences(DetectionConfig.GPU_PREFS_NAME, Context.MODE_PRIVATE)
        val guardKey = "gpu_$assetName"
        if (!prefs.getString(guardKey, "").isNullOrEmpty()) return null

        val compat = runCatching { CompatibilityList() }.getOrNull() ?: return null
        if (!compat.isDelegateSupportedOnThisDevice) return null

        prefs.edit().putString(guardKey, "trying").commit()
        var delegate: GpuDelegate? = null
        var interp: Interpreter? = null
        return try {
            val gpuOpts = compat.bestOptionsForThisDevice.apply {
                setPrecisionLossAllowed(true)
            }
            delegate = GpuDelegate(gpuOpts)
            interp = Interpreter(modelBuffer, Interpreter.Options().apply { addDelegate(delegate) })
            if (interp.outputTensorCount != 1 || interp.getInputTensor(0).dataType() != DataType.FLOAT32) {
                throw IllegalStateException("Modelo não elegível para GPU")
            }
            val inTensor = interp.getInputTensor(0)
            val outTensor = interp.getOutputTensor(0)
            val inBuf = ByteBuffer.allocateDirect(inTensor.numBytes()).order(ByteOrder.nativeOrder())
            val outBuf = ByteBuffer.allocateDirect(outTensor.numBytes()).order(ByteOrder.nativeOrder())
            // Popula entrada sintética não-nula para detectar shaders GPU quebrados ou zerados
            val inFloatView = inBuf.asFloatBuffer()
            val inFloatCount = inTensor.numBytes() / 4
            for (k in 0 until inFloatCount) {
                inFloatView.put((k % 251) / 255f)
            }
            inBuf.rewind()
            interp.run(inBuf, outBuf) // Aquecimento
            inBuf.rewind()
            outBuf.rewind()
            val t0 = System.nanoTime()
            interp.run(inBuf, outBuf)
            val warmMs = (System.nanoTime() - t0) / 1_000_000L

            val outFloatView = outBuf.asFloatBuffer()
            val totalOutFloats = outTensor.numBytes() / 4
            val outShape = outTensor.shape()
            val rowCount = outShape.getOrNull(1) ?: 0
            val colCount = outShape.getOrNull(2) ?: 0
            var hasNonZeroBox = false
            var hasNonZeroClass = false
            outFloatView.rewind()
            for (idx in 0 until totalOutFloats) {
                val v = outFloatView.get()
                if (v.isNaN() || v.isInfinite()) {
                    throw IllegalStateException("Saída GPU inválida (NaN/Inf)")
                }
                if (kotlin.math.abs(v) > 1e-4f) {
                    val isClassIdx = if (rowCount in 5..12 && colCount > 100) {
                        (idx / colCount) >= 4
                    } else if (colCount in 5..12 && rowCount > 100) {
                        (idx % colCount) >= 4
                    } else {
                        true
                    }
                    if (isClassIdx) hasNonZeroClass = true else hasNonZeroBox = true
                }
            }
            Log.i("CacaoML", "GPU warm-up $assetName: ${warmMs}ms boxOk=$hasNonZeroBox clsOk=$hasNonZeroClass")
            if (warmMs > DetectionConfig.GPU_MAX_WARM_FRAME_MS || !hasNonZeroBox || !hasNonZeroClass) {
                throw IllegalStateException("GPU inválida/lenta (${warmMs}ms box=$hasNonZeroBox cls=$hasNonZeroClass)")
            }
            prefs.edit().remove(guardKey).commit()
            LoadedModel(interp, delegate, isGpu = true)
        } catch (t: Throwable) {
            Log.w("CacaoML", "GPU indisponível para $assetName, usando CPU XNNPACK (${t.message})")
            prefs.edit().putString(guardKey, "failed").commit()
            runCatching { interp?.close() }
            runCatching { delegate?.close() }
            null
        }
    }

    private fun loadMappedAsset(assetName: String): MappedByteBuffer {
        context.assets.openFd(assetName).use { afd ->
            FileInputStream(afd.fileDescriptor).use { fis ->
                return fis.channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    afd.startOffset,
                    afd.declaredLength
                )
            }
        }
    }

    companion object {
        const val ASSET_COUNT_MODEL = DetectionConfig.ASSET_COUNT_MODEL
        const val ASSET_DISEASE_MODEL = DetectionConfig.ASSET_DISEASE_MODEL
        private val FLOAT_NORM_LUT = FloatArray(256) { it / 255f }
    }
}
