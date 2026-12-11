package com.example.forensics

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import com.example.ai.SemanticForensicAiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Multi-Cue Forensic Detection Pipeline implementing Figure 4.1 & Figure 5.2 of the synopsis:
 * Input Module -> Preprocessing -> Parallel Spatial/Frequency/Residual Streams ->
 * Attention-Based Fusion Head -> Grad-CAM-Style Heatmap + Semantic Explanation.
 */
class MultiCueForensicEngine(
    private val semanticAiRepository: SemanticForensicAiRepository,
) {
    companion object {
        const val PIPELINE_VERSION = "VeriLens Multi-Cue Hybrid v1.0 (ELA + 2D-DCT + SRM)"
        private const val MAX_WORKING_DIMENSION = 384
    }

    data class DecodedImageInput(
        val bitmap: Bitmap,
        val displayName: String,
        val format: String,
        val originalWidth: Int,
        val originalHeight: Int,
    )

    suspend fun decodeFromUri(context: Context, uri: Uri): DecodedImageInput = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(context, uri) ?: "uploaded_image.jpg"
        val mimeType = resolver.getType(uri).orEmpty()
        val format = when {
            mimeType.contains("png", ignoreCase = true) || displayName.endsWith(".png", true) -> "PNG"
            mimeType.contains("webp", ignoreCase = true) || displayName.endsWith(".webp", true) -> "WebP"
            else -> "JPEG"
        }

        // First pass: decode bounds only
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth.coerceAtLeast(1)
        val origH = boundsOpts.outHeight.coerceAtLeast(1)

        // Compute safe inSampleSize so we keep rich resolution without OOM
        var sampleSize = 1
        while (origW / sampleSize > 1024 || origH / sampleSize > 1024) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: throw IllegalArgumentException("Unable to decode image from selected URI.")

        DecodedImageInput(
            bitmap = decoded,
            displayName = displayName,
            format = format,
            originalWidth = origW,
            originalHeight = origH,
        )
    }

    suspend fun analyzeImage(
        bitmap: Bitmap,
        displayName: String,
        format: String,
        originalWidth: Int = bitmap.width,
        originalHeight: Int = bitmap.height,
        perturbation: RobustnessPerturbation = RobustnessPerturbation.NONE,
        onStageChanged: (ForensicStage) -> Unit = {},
    ): ForensicReport = withContext(Dispatchers.Default) {
        val startNs = System.nanoTime()

        // Stage 1: Input validation, RGB normalization, optional robustness perturbation
        onStageChanged(ForensicStage.INPUT_VALIDATION)
        val normalized = resizeForForensics(bitmap)
        val workingBitmap = when (perturbation) {
            RobustnessPerturbation.NONE -> normalized
            RobustnessPerturbation.JPEG_Q60 -> applyJpegCompression(normalized, 60)
            RobustnessPerturbation.GAUSSIAN_NOISE -> applyGaussianNoise(normalized, sigma = 10f)
        }

        // Stage 2-4: Parallel Multi-Stream Feature Extraction (Figure 4.1)
        onStageChanged(ForensicStage.SPATIAL_ELA)
        val (spatial, frequency, residual) = coroutineScope {
            val spatialJob = async { ForensicSignalAnalyzers.analyzeSpatialAndEla(workingBitmap) }
            val frequencyJob = async {
                onStageChanged(ForensicStage.FREQUENCY_DCT)
                ForensicSignalAnalyzers.analyzeFrequencyDct(workingBitmap)
            }
            val residualJob = async {
                onStageChanged(ForensicStage.NOISE_RESIDUAL)
                ForensicSignalAnalyzers.analyzeNoiseResidual(workingBitmap)
            }
            Triple(spatialJob.await(), frequencyJob.await(), residualJob.await())
        }

        // Stage 5: Attention-Based Multi-Cue Fusion & Localization Heatmap
        onStageChanged(ForensicStage.ATTENTION_FUSION)

        // Attention-based fusion (Section 4.3.3): temperature-scaled exponential attention
        // ensures strong single-domain evidence (e.g., DCT spectral spikes in full AI synthesis
        // or ELA/copy-move in local splicing) receives dominant weight rather than being diluted.
        val eSpatial = kotlin.math.exp((spatial.anomalyScore * 3.0f).toDouble()).toFloat()
        val eFreq = kotlin.math.exp((frequency.anomalyScore * 3.0f).toDouble()).toFloat()
        val eResidual = kotlin.math.exp((residual.anomalyScore * 3.0f).toDouble()).toFloat()
        val weightSum = eSpatial + eFreq + eResidual
        val wSpatial = eSpatial / weightSum
        val wFreq = eFreq / weightSum
        val wResidual = eResidual / weightSum

        val fusedAnomaly = (
            spatial.anomalyScore * wSpatial +
                frequency.anomalyScore * wFreq +
                residual.anomalyScore * wResidual
            ).coerceIn(0.03f, 0.97f)

        val manipulatedPercent = (fusedAnomaly * 100f).roundToInt().coerceIn(3, 97)
        val authenticPercent = 100 - manipulatedPercent

        val verdict = when {
            manipulatedPercent >= 58 -> AuthenticityVerdict.MANIPULATED_OR_AI
            manipulatedPercent >= 38 -> AuthenticityVerdict.SUSPICIOUS
            else -> AuthenticityVerdict.AUTHENTIC
        }

        val marginFromBoundary = abs(manipulatedPercent - 50)
        val streamAgreement = 1f - (
            abs(spatial.anomalyScore - frequency.anomalyScore) +
                abs(frequency.anomalyScore - residual.anomalyScore) +
                abs(spatial.anomalyScore - residual.anomalyScore)
            ) / 3f

        val confidence = when {
            marginFromBoundary >= 24 && streamAgreement >= 0.58f -> ConfidenceLevel.HIGH
            marginFromBoundary >= 12 -> ConfidenceLevel.MODERATE
            else -> ConfidenceLevel.LOW
        }

        val suspectedCategory = classifyCategory(
            verdict = verdict,
            spatial = spatial,
            frequency = frequency,
            residual = residual,
        )

        // Fuse 16x16 per-stream spatial grids into Grad-CAM-style localization map
        val gridSize = ForensicSignalAnalyzers.GRID_SIZE
        val fusedGrid = Array(gridSize) { FloatArray(gridSize) }
        var peakCell = 0f
        var hotspotCells = 0
        for (gy in 0 until gridSize) {
            for (gx in 0 until gridSize) {
                val combined = (
                    spatial.grid[gy][gx] * (wSpatial + 0.10f) +
                        frequency.grid[gy][gx] * wFreq +
                        residual.grid[gy][gx] * wResidual
                    ).coerceIn(0f, 1f)
                fusedGrid[gy][gx] = combined
                if (combined > peakCell) peakCell = combined
                if (combined >= 0.48f) hotspotCells++
            }
        }
        val hotspotCoveragePercent = ((hotspotCells * 100f) / (gridSize * gridSize)).roundToInt()

        val heatmapOverlay = generateHeatmapBitmap(
            width = workingBitmap.width,
            height = workingBitmap.height,
            grid = fusedGrid,
        )

        val plainSummary = buildPlainLanguageSummary(
            verdict = verdict,
            category = suspectedCategory,
            spatial = spatial,
            frequency = frequency,
            residual = residual,
            hotspotCoveragePercent = hotspotCoveragePercent,
        )

        val semanticAi = semanticAiRepository.generateSemanticAssessment(
            imageName = displayName,
            spatialScore = spatial.anomalyScore,
            frequencyScore = frequency.anomalyScore,
            residualScore = residual.anomalyScore,
            manipulatedPercent = manipulatedPercent,
            category = suspectedCategory,
        )

        val streams = listOf(
            StreamMetric(
                id = "spatial",
                name = "Spatial & Blending Stream",
                architectureRef = "ELA + Block-Match (Spatial Cue)",
                anomalyScore = spatial.anomalyScore,
                attentionWeight = wSpatial,
                primaryReading = "ELA %.2f • Peak %.1fσ".format(spatial.elaMean, spatial.elaPeakDivergence),
                technicalNote = spatial.technicalNote,
            ),
            StreamMetric(
                id = "frequency",
                name = "Frequency-Domain Stream",
                architectureRef = "2D 8×8 DCT Spectral Analyzer",
                anomalyScore = frequency.anomalyScore,
                attentionWeight = wFreq,
                primaryReading = "HF %.1f%% • Peak %.2f".format(frequency.highFreqRatio * 100f, frequency.spectralSpikeRatio),
                technicalNote = frequency.technicalNote,
            ),
            StreamMetric(
                id = "residual",
                name = "Noiseprint / Residual Stream",
                architectureRef = "SRM High-Pass + CFA Balance",
                anomalyScore = residual.anomalyScore,
                attentionWeight = wResidual,
                primaryReading = "Floor %.2f • Div %.1fσ".format(residual.medianNoiseFloor, residual.noiseDivergence),
                technicalNote = residual.technicalNote,
            ),
        )

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)

        ForensicReport(
            id = UUID.randomUUID().toString(),
            displayName = displayName,
            format = format,
            originalWidth = originalWidth,
            originalHeight = originalHeight,
            processingTimeMs = elapsedMs,
            pipelineVersion = PIPELINE_VERSION,
            perturbation = perturbation,
            authenticPercent = authenticPercent,
            manipulatedPercent = manipulatedPercent,
            verdict = verdict,
            confidence = confidence,
            suspectedCategory = suspectedCategory,
            plainSummary = plainSummary,
            streams = streams,
            hotspotCoveragePercent = hotspotCoveragePercent,
            peakAnomalyScore = peakCell,
            originalBitmap = workingBitmap,
            heatmapOverlayBitmap = heatmapOverlay,
            elaBitmap = spatial.elaBitmap,
            frequencyBitmap = frequency.frequencyBitmap,
            residualBitmap = residual.residualBitmap,
            semanticAi = semanticAi,
        )
    }

    private fun classifyCategory(
        verdict: AuthenticityVerdict,
        spatial: SpatialAnalysisResult,
        frequency: FrequencyAnalysisResult,
        residual: ResidualAnalysisResult,
    ): ManipulationCategory {
        if (verdict == AuthenticityVerdict.AUTHENTIC) {
            return ManipulationCategory.AUTHENTIC_CAPTURE
        }
        if (verdict == AuthenticityVerdict.SUSPICIOUS) {
            return ManipulationCategory.POST_PROCESSED_AMBIGUOUS
        }
        return if (
            spatial.copyMoveRatio >= 0.08f ||
            (spatial.anomalyScore > frequency.anomalyScore + 0.08f && residual.noiseDivergence > 3.2f)
        ) {
            ManipulationCategory.CLASSICAL_FORGERY
        } else {
            ManipulationCategory.AI_GENERATED_SYNTHETIC
        }
    }

    private fun buildPlainLanguageSummary(
        verdict: AuthenticityVerdict,
        category: ManipulationCategory,
        spatial: SpatialAnalysisResult,
        frequency: FrequencyAnalysisResult,
        residual: ResidualAnalysisResult,
        hotspotCoveragePercent: Int,
    ): String {
        return when (verdict) {
            AuthenticityVerdict.AUTHENTIC ->
                "Multi-cue forensic screening found uniform JPEG error levels, natural 2D-DCT spectral decay, and consistent high-pass sensor noise across the frame—consistent with an authentic camera-captured photograph."

            AuthenticityVerdict.SUSPICIOUS ->
                "The pipeline detected moderate spatial or spectral irregularities across $hotspotCoveragePercent% of the image area. These traces may reflect social-media re-compression, heavy filtering, or subtle localized retouching."

            AuthenticityVerdict.MANIPULATED_OR_AI -> when (category) {
                ManipulationCategory.CLASSICAL_FORGERY ->
                    "The model detected localized Error Level Analysis (ELA) discontinuities (${"%.1f".format(spatial.elaPeakDivergence)}σ peak) and regional sensor-noise mismatches across $hotspotCoveragePercent% of the frame, strongly consistent with splicing or copy-move manipulation."

                else ->
                    "The model detected frequency-domain spectral artifacts (harmonic ratio ${"%.2f".format(frequency.spectralSpikeRatio)}) and suppressed high-pass sensor residuals (floor ${"%.2f".format(residual.medianNoiseFloor)}), consistent with AI generation or synthetic upsampling."
            }
        }
    }

    /**
     * Generates a smooth bilinearly-interpolated RGBA Grad-CAM-style forensic heatmap bitmap
     * where red/yellow regions highlight high manipulation contribution and transparent/blue
     * regions indicate low anomaly.
     */
    private fun generateHeatmapBitmap(width: Int, height: Int, grid: Array<FloatArray>): Bitmap {
        val gSize = grid.size
        val pixels = IntArray(width * height)

        for (y in 0 until height) {
            val fy = (y.toFloat() / max(1, height - 1)) * (gSize - 1)
            val y0 = fy.toInt().coerceIn(0, gSize - 1)
            val y1 = (y0 + 1).coerceIn(0, gSize - 1)
            val dy = fy - y0
            val rowOffset = y * width

            for (x in 0 until width) {
                val fx = (x.toFloat() / max(1, width - 1)) * (gSize - 1)
                val x0 = fx.toInt().coerceIn(0, gSize - 1)
                val x1 = (x0 + 1).coerceIn(0, gSize - 1)
                val dx = fx - x0

                val v00 = grid[y0][x0]
                val v10 = grid[y0][x1]
                val v01 = grid[y1][x0]
                val v11 = grid[y1][x1]

                val top = v00 + (v10 - v00) * dx
                val bottom = v01 + (v11 - v01) * dx
                val value = (top + (bottom - top) * dy).coerceIn(0f, 1f)

                pixels[rowOffset + x] = gradCamJetColor(value)
            }
        }

        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    private fun gradCamJetColor(v: Float): Int {
        // Low values stay subtle translucent blue; moderate turn cyan/yellow; high turn vivid red
        val alpha = when {
            v < 0.18f -> (v / 0.18f * 55f).toInt()
            else -> (55f + ((v - 0.18f) / 0.82f) * 185f).toInt()
        }.coerceIn(0, 240)

        val r: Float
        val g: Float
        val b: Float
        when {
            v < 0.25f -> {
                val t = v / 0.25f
                r = 0f
                g = t * 140f
                b = 180f + t * 75f
            }
            v < 0.52f -> {
                val t = (v - 0.25f) / 0.27f
                r = t * 255f
                g = 140f + t * 110f
                b = 255f * (1f - t)
            }
            v < 0.78f -> {
                val t = (v - 0.52f) / 0.26f
                r = 255f
                g = 250f - t * 135f
                b = 0f
            }
            else -> {
                val t = (v - 0.78f) / 0.22f
                r = 255f
                g = 115f * (1f - t)
                b = t * 45f
            }
        }
        return Color.argb(
            alpha,
            r.toInt().coerceIn(0, 255),
            g.toInt().coerceIn(0, 255),
            b.toInt().coerceIn(0, 255),
        )
    }

    private fun resizeForForensics(src: Bitmap): Bitmap {
        val maxDim = max(src.width, src.height)
        if (maxDim <= MAX_WORKING_DIMENSION) {
            return if (src.config == Bitmap.Config.ARGB_8888) {
                src.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                src.copy(Bitmap.Config.ARGB_8888, false)
            }
        }
        val scale = MAX_WORKING_DIMENSION.toFloat() / maxDim.toFloat()
        // Keep multiples of 8 for clean 8x8 DCT tiling
        val targetW = max(64, ((src.width * scale).toInt() / 8) * 8)
        val targetH = max(64, ((src.height * scale).toInt() / 8) * 8)
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }

    private fun applyJpegCompression(src: Bitmap, quality: Int): Bitmap {
        val baos = ByteArrayOutputStream()
        src.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val bytes = baos.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            .copy(Bitmap.Config.ARGB_8888, false)
    }

    private fun applyGaussianNoise(src: Bitmap, sigma: Float): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val rng = Random(42)

        for (i in pixels.indices) {
            val c = pixels[i]
            // Fast Box-Muller-like sum of uniforms approximate Gaussian
            val noise = ((rng.nextFloat() + rng.nextFloat() + rng.nextFloat() - 1.5f) * 2f * sigma).toInt()
            val r = (((c shr 16) and 0xFF) + noise).coerceIn(0, 255)
            val g = (((c shr 8) and 0xFF) + noise).coerceIn(0, 255)
            val b = ((c and 0xFF) + noise).coerceIn(0, 255)
            pixels[i] = Color.rgb(r, g, b)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
