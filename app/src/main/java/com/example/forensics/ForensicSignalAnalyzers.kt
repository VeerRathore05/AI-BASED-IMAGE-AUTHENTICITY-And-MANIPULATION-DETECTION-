package com.example.forensics

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

internal data class SpatialAnalysisResult(
    val anomalyScore: Float,
    val grid: Array<FloatArray>,
    val elaBitmap: Bitmap,
    val elaMean: Float,
    val elaPeakDivergence: Float,
    val copyMoveRatio: Float,
    val technicalNote: String,
)

internal data class FrequencyAnalysisResult(
    val anomalyScore: Float,
    val grid: Array<FloatArray>,
    val frequencyBitmap: Bitmap,
    val highFreqRatio: Float,
    val spectralSpikeRatio: Float,
    val technicalNote: String,
)

internal data class ResidualAnalysisResult(
    val anomalyScore: Float,
    val grid: Array<FloatArray>,
    val residualBitmap: Bitmap,
    val medianNoiseFloor: Float,
    val noiseDivergence: Float,
    val cfaScore: Float,
    val technicalNote: String,
)

/**
 * Deterministic on-device pixel-level forensic analyzers implementing the multi-cue
 * traditional & hybrid streams described in Chapters 3 & 4 of the synopsis:
 *  - Stream 1: Error Level Analysis (ELA) + Spatial Boundary & Copy-Move Block Matching
 *  - Stream 2: 2D 8x8 Block-DCT Frequency-Domain Spectral Analysis
 *  - Stream 3: SRM High-Pass Residual / Noiseprint Local Variance & CFA Periodicity
 */
internal object ForensicSignalAnalyzers {

    const val GRID_SIZE = 16

    // Precomputed 8x8 1D DCT cosine basis matrix
    private val dctCos: Array<DoubleArray> = Array(8) { u ->
        DoubleArray(8) { x ->
            cos((2 * x + 1) * u * PI / 16.0)
        }
    }

    private val dctAlpha: DoubleArray = DoubleArray(8) { i ->
        if (i == 0) 1.0 / sqrt(2.0) else 1.0
    }

    fun analyzeSpatialAndEla(source: Bitmap): SpatialAnalysisResult {
        val w = source.width
        val h = source.height
        val origPixels = IntArray(w * h)
        source.getPixels(origPixels, 0, w, 0, 0, w, h)

        // 1. Real Error Level Analysis (ELA): re-compress at JPEG Q=85 and compute residual error
        val baos = ByteArrayOutputStream()
        source.compress(Bitmap.CompressFormat.JPEG, 85, baos)
        val recompressedBytes = baos.toByteArray()
        val recompressed = BitmapFactory.decodeByteArray(recompressedBytes, 0, recompressedBytes.size)
        val recompPixels = IntArray(w * h)
        recompressed.getPixels(recompPixels, 0, w, 0, 0, w, h)
        recompressed.recycle()

        val elaPixels = IntArray(w * h)
        val pixelErrors = FloatArray(w * h)
        var totalError = 0.0

        for (i in origPixels.indices) {
            val c1 = origPixels[i]
            val c2 = recompPixels[i]
            val dr = abs(((c1 shr 16) and 0xFF) - ((c2 shr 16) and 0xFF))
            val dg = abs(((c1 shr 8) and 0xFF) - ((c2 shr 8) and 0xFF))
            val db = abs((c1 and 0xFF) - (c2 and 0xFF))
            val avgErr = (dr + dg + db) / 3f
            pixelErrors[i] = avgErr
            totalError += avgErr

            // Amplify ELA residual for visual forensic map
            val vr = min(255, dr * 14)
            val vg = min(255, dg * 14)
            val vb = min(255, db * 14)
            elaPixels[i] = Color.rgb(vr, vg, vb)
        }

        val elaBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        elaBitmap.setPixels(elaPixels, 0, w, 0, 0, w, h)

        val globalElaMean = (totalError / origPixels.size).toFloat()

        // 2. Grid-level ELA variance & spatial anomaly map
        val cellMeans = Array(GRID_SIZE) { FloatArray(GRID_SIZE) }
        val cellList = mutableListOf<Float>()
        for (gy in 0 until GRID_SIZE) {
            val y0 = (gy * h) / GRID_SIZE
            val y1 = max(y0 + 1, ((gy + 1) * h) / GRID_SIZE)
            for (gx in 0 until GRID_SIZE) {
                val x0 = (gx * w) / GRID_SIZE
                val x1 = max(x0 + 1, ((gx + 1) * w) / GRID_SIZE)
                var sum = 0f
                var count = 0
                for (y in y0 until y1) {
                    val row = y * w
                    for (x in x0 until x1) {
                        sum += pixelErrors[row + x]
                        count++
                    }
                }
                val mean = if (count > 0) sum / count else 0f
                cellMeans[gy][gx] = mean
                cellList.add(mean)
            }
        }

        cellList.sort()
        val medianEla = cellList[cellList.size / 2]
        val madEla = cellList.map { abs(it - medianEla) }.sorted()[cellList.size / 2].coerceAtLeast(0.45f)

        // 3. Copy-Move block descriptor matching across non-flat 16x16 patches
        val copyMoveHits = Array(GRID_SIZE) { BooleanArray(GRID_SIZE) }
        val blockDescriptors = mutableListOf<Triple<Int, Int, IntArray>>()
        for (gy in 0 until GRID_SIZE) {
            val y0 = (gy * h) / GRID_SIZE
            val y1 = max(y0 + 1, ((gy + 1) * h) / GRID_SIZE)
            for (gx in 0 until GRID_SIZE) {
                val x0 = (gx * w) / GRID_SIZE
                val x1 = max(x0 + 1, ((gx + 1) * w) / GRID_SIZE)
                val desc = computeBlockDescriptor(origPixels, w, x0, y0, x1, y1)
                if (desc != null) {
                    blockDescriptors.add(Triple(gx, gy, desc))
                }
            }
        }

        var duplicatePairs = 0
        for (i in blockDescriptors.indices) {
            val (gx1, gy1, d1) = blockDescriptors[i]
            for (j in i + 1 until blockDescriptors.size) {
                val (gx2, gy2, d2) = blockDescriptors[j]
                // Ignore directly adjacent cells so repeating textures don't falsely spike
                if (abs(gx1 - gx2) <= 2 && abs(gy1 - gy2) <= 2) continue
                var l1Diff = 0
                for (k in d1.indices) {
                    l1Diff += abs(d1[k] - d2[k])
                }
                if (l1Diff <= 22) {
                    copyMoveHits[gy1][gx1] = true
                    copyMoveHits[gy2][gx2] = true
                    duplicatePairs++
                }
            }
        }
        val copyMoveRatio = if (blockDescriptors.isNotEmpty()) {
            (copyMoveHits.sumOf { row -> row.count { it } }.toFloat() / blockDescriptors.size).coerceIn(0f, 1f)
        } else {
            0f
        }

        // Build normalized spatial anomaly grid
        val grid = Array(GRID_SIZE) { FloatArray(GRID_SIZE) }
        var peakZ = 0f
        var highCells = 0
        for (gy in 0 until GRID_SIZE) {
            for (gx in 0 until GRID_SIZE) {
                val z = abs(cellMeans[gy][gx] - medianEla) / (madEla * 1.4826f + 0.35f)
                if (z > peakZ) peakZ = z
                var cellScore = ((z - 1.3f) / 3.8f).coerceIn(0f, 1f)
                if (copyMoveHits[gy][gx]) {
                    cellScore = max(cellScore, 0.85f)
                }
                if (cellScore > 0.52f) highCells++
                grid[gy][gx] = cellScore
            }
        }

        val elaDivergenceComponent = ((peakZ - 2.1f) / 5.5f).coerceIn(0f, 1f)
        val hotspotDensity = (highCells.toFloat() / (GRID_SIZE * GRID_SIZE) * 3.5f).coerceIn(0f, 1f)
        val copyMoveComponent = (copyMoveRatio * 2.4f).coerceIn(0f, 1f)

        val anomalyScore = (
            elaDivergenceComponent * 0.48f +
                hotspotDensity * 0.22f +
                copyMoveComponent * 0.30f
            ).coerceIn(0.04f, 0.97f)

        val note = buildString {
            append("ELA mean %.2f, peak divergence %.1fσ".format(globalElaMean, peakZ))
            if (duplicatePairs > 0) {
                append(", %d duplicate block match(es) detected".format(duplicatePairs))
            } else {
                append(", no copy-move block clones found")
            }
        }

        return SpatialAnalysisResult(
            anomalyScore = anomalyScore,
            grid = grid,
            elaBitmap = elaBitmap,
            elaMean = globalElaMean,
            elaPeakDivergence = peakZ,
            copyMoveRatio = copyMoveRatio,
            technicalNote = note,
        )
    }

    /**
     * Computes a 16-bin 4x4 sub-sampled luminance descriptor for textured blocks (rejects flat sky/wall).
     */
    private fun computeBlockDescriptor(
        pixels: IntArray,
        width: Int,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
    ): IntArray? {
        val desc = IntArray(16)
        val bw = max(1, x1 - x0)
        val bh = max(1, y1 - y0)
        var minL = 255
        var maxL = 0
        for (sy in 0 until 4) {
            val py = y0 + (sy * bh) / 4
            for (sx in 0 until 4) {
                val px = x0 + (sx * bw) / 4
                val c = pixels[py * width + px]
                val lum = (((c shr 16) and 0xFF) * 77 + ((c shr 8) and 0xFF) * 150 + (c and 0xFF) * 29) shr 8
                desc[sy * 4 + sx] = lum
                if (lum < minL) minL = lum
                if (lum > maxL) maxL = lum
            }
        }
        // Reject low-contrast uniform blocks so flat sky isn't flagged as copy-move
        return if (maxL - minL >= 36) desc else null
    }

    fun analyzeFrequencyDct(source: Bitmap): FrequencyAnalysisResult {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = FloatArray(w * h) { i ->
            val c = pixels[i]
            0.299f * ((c shr 16) and 0xFF) + 0.587f * ((c shr 8) and 0xFF) + 0.114f * (c and 0xFF)
        }

        val blocksX = w / 8
        val blocksY = h / 8
        val freqBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val freqPixels = IntArray(w * h)

        val cellHfSum = Array(GRID_SIZE) { FloatArray(GRID_SIZE) }
        val cellSpikeSum = Array(GRID_SIZE) { FloatArray(GRID_SIZE) }
        val cellCount = Array(GRID_SIZE) { IntArray(GRID_SIZE) }

        var globalLowEnergy = 0.0
        var globalMidEnergy = 0.0
        var globalHighEnergy = 0.0
        var globalPeriodicPeak = 0.0
        var blockCount = 0

        val block = Array(8) { DoubleArray(8) }
        val temp = Array(8) { DoubleArray(8) }
        val dct = Array(8) { DoubleArray(8) }

        for (by in 0 until blocksY) {
            val yStart = by * 8
            val gy = min(GRID_SIZE - 1, (yStart * GRID_SIZE) / h)
            for (bx in 0 until blocksX) {
                val xStart = bx * 8
                val gx = min(GRID_SIZE - 1, (xStart * GRID_SIZE) / w)

                // Copy 8x8 centered luminance block
                for (y in 0 until 8) {
                    val row = (yStart + y) * w + xStart
                    for (x in 0 until 8) {
                        block[y][x] = luma[row + x].toDouble() - 128.0
                    }
                }

                // Separable 2D DCT: rows then columns
                for (y in 0 until 8) {
                    for (u in 0 until 8) {
                        var s = 0.0
                        for (x in 0 until 8) {
                            s += block[y][x] * dctCos[u][x]
                        }
                        temp[y][u] = 0.5 * dctAlpha[u] * s
                    }
                }
                for (u in 0 until 8) {
                    for (v in 0 until 8) {
                        var s = 0.0
                        for (y in 0 until 8) {
                            s += temp[y][u] * dctCos[v][y]
                        }
                        dct[v][u] = 0.5 * dctAlpha[v] * s
                    }
                }

                var lowE = 0.0
                var midE = 0.0
                var highE = 0.0
                var periodicE = 0.0

                for (v in 0 until 8) {
                    for (u in 0 until 8) {
                        if (u == 0 && v == 0) continue
                        val mag = abs(dct[v][u])
                        val freqDist = u + v
                        when {
                            freqDist <= 3 -> lowE += mag
                            freqDist <= 7 -> midE += mag
                            else -> highE += mag
                        }
                        // Upsampling checkerboard harmonics concentrate on (4,0), (0,4), (4,4), (2,2), (6,6)
                        if ((u == 4 && v == 0) || (u == 0 && v == 4) || (u == 4 && v == 4) || (u == 6 && v == 6)) {
                            periodicE += mag
                        }

                        // Visualize log-magnitude DCT energy per pixel in the 8x8 tile
                        val intensity = (ln(1.0 + mag) / ln(1.0 + 180.0)).coerceIn(0.0, 1.0).toFloat()
                        freqPixels[(yStart + v) * w + (xStart + u)] = spectrumColor(intensity)
                    }
                }
                // Fill DC pixel with muted deep indigo
                freqPixels[yStart * w + xStart] = Color.rgb(18, 28, 56)

                val totalAc = lowE + midE + highE + 1e-5
                val hfRatio = (highE / totalAc).toFloat()
                val spikeRatio = (periodicE / (midE + highE + 1e-5)).toFloat()

                cellHfSum[gy][gx] += hfRatio
                cellSpikeSum[gy][gx] += spikeRatio
                cellCount[gy][gx]++

                globalLowEnergy += lowE
                globalMidEnergy += midE
                globalHighEnergy += highE
                globalPeriodicPeak += periodicE
                blockCount++
            }
        }

        freqBitmap.setPixels(freqPixels, 0, w, 0, 0, w, h)

        val globalAc = globalLowEnergy + globalMidEnergy + globalHighEnergy + 1e-5
        val globalHfRatio = (globalHighEnergy / globalAc).toFloat()
        val globalSpikeRatio = (globalPeriodicPeak / (globalMidEnergy + globalHighEnergy + 1e-5)).toFloat()

        val hfValues = mutableListOf<Float>()
        val cellHf = Array(GRID_SIZE) { gy ->
            FloatArray(GRID_SIZE) { gx ->
                val c = cellCount[gy][gx].coerceAtLeast(1)
                val v = cellHfSum[gy][gx] / c
                hfValues.add(v)
                v
            }
        }
        hfValues.sort()
        val medianHf = hfValues[hfValues.size / 2]
        val madHf = hfValues.map { abs(it - medianHf) }.sorted()[hfValues.size / 2].coerceAtLeast(0.015f)

        val grid = Array(GRID_SIZE) { FloatArray(GRID_SIZE) }
        var spectralLocalAnomalies = 0
        for (gy in 0 until GRID_SIZE) {
            for (gx in 0 until GRID_SIZE) {
                val c = cellCount[gy][gx].coerceAtLeast(1)
                val localSpike = cellSpikeSum[gy][gx] / c
                val hfZ = abs(cellHf[gy][gx] - medianHf) / (madHf * 1.4826f + 0.01f)
                val spikePenalty = ((localSpike - 0.145f) / 0.18f).coerceIn(0f, 1f)
                val localDivergence = ((hfZ - 1.6f) / 3.5f).coerceIn(0f, 1f)
                // Also penalize unnaturally smooth synthetic patches with almost zero HF content
                val syntheticSmoothness = ((0.065f - cellHf[gy][gx]) / 0.055f).coerceIn(0f, 0.85f)
                val score = max(max(spikePenalty, localDivergence * 0.85f), syntheticSmoothness)
                if (score > 0.50f) spectralLocalAnomalies++
                grid[gy][gx] = score
            }
        }

        // Synthetic images often exhibit either strong upsampling periodic spikes OR overly attenuated HF tails
        val periodicAnomaly = ((globalSpikeRatio - 0.135f) / 0.17f).coerceIn(0f, 1f)
        val hfAttenuationAnomaly = ((0.085f - globalHfRatio) / 0.070f).coerceIn(0f, 1f)
        val localAnomalyDensity = (spectralLocalAnomalies.toFloat() / (GRID_SIZE * GRID_SIZE) * 2.2f).coerceIn(0f, 1f)

        val anomalyScore = (
            periodicAnomaly * 0.44f +
                hfAttenuationAnomaly * 0.34f +
                localAnomalyDensity * 0.22f
            ).coerceIn(0.05f, 0.96f)

        val note = "DCT HF-energy %.1f%%, periodic harmonic ratio %.2f across %d 8×8 blocks".format(
            globalHfRatio * 100f,
            globalSpikeRatio,
            blockCount,
        )

        return FrequencyAnalysisResult(
            anomalyScore = anomalyScore,
            grid = grid,
            frequencyBitmap = freqBitmap,
            highFreqRatio = globalHfRatio,
            spectralSpikeRatio = globalSpikeRatio,
            technicalNote = note,
        )
    }

    fun analyzeNoiseResidual(source: Bitmap): ResidualAnalysisResult {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = FloatArray(w * h) { i ->
            val c = pixels[i]
            0.299f * ((c shr 16) and 0xFF) + 0.587f * ((c shr 8) and 0xFF) + 0.114f * (c and 0xFF)
        }

        val residualMag = FloatArray(w * h)
        val residualPixels = IntArray(w * h)

        // SRM-style 3x3 high-pass noise residual filter: [-1, -2, -1; -2, 12, -2; -1, -2, -1] / 12
        for (y in 1 until h - 1) {
            val rowPrev = (y - 1) * w
            val rowCurr = y * w
            val rowNext = (y + 1) * w
            for (x in 1 until w - 1) {
                val center = luma[rowCurr + x]
                val response = (
                    12f * center -
                        2f * (luma[rowPrev + x] + luma[rowNext + x] + luma[rowCurr + x - 1] + luma[rowCurr + x + 1]) -
                        (luma[rowPrev + x - 1] + luma[rowPrev + x + 1] + luma[rowNext + x - 1] + luma[rowNext + x + 1])
                    ) / 12f
                val mag = abs(response)
                residualMag[rowCurr + x] = mag

                // Cyan/teal forensic residual visualization centered at neutral dark
                val amp = min(255, (mag * 18f).toInt())
                residualPixels[rowCurr + x] = Color.rgb(amp / 4, min(255, (amp * 0.95f).toInt()), amp)
            }
        }

        val residualBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        residualBitmap.setPixels(residualPixels, 0, w, 0, 0, w, h)

        // Compute per-cell robust noise floor (trimmed median of high-pass residual magnitude)
        val cellNoise = Array(GRID_SIZE) { FloatArray(GRID_SIZE) }
        val allNoise = mutableListOf<Float>()
        for (gy in 0 until GRID_SIZE) {
            val y0 = max(1, (gy * h) / GRID_SIZE)
            val y1 = min(h - 1, ((gy + 1) * h) / GRID_SIZE)
            for (gx in 0 until GRID_SIZE) {
                val x0 = max(1, (gx * w) / GRID_SIZE)
                val x1 = min(w - 1, ((gx + 1) * w) / GRID_SIZE)
                val vals = FloatArray(((y1 - y0).coerceAtLeast(1)) * ((x1 - x0).coerceAtLeast(1)))
                var idx = 0
                for (y in y0 until y1) {
                    val row = y * w
                    for (x in x0 until x1) {
                        vals[idx++] = residualMag[row + x]
                    }
                }
                val cellFloor = if (idx > 0) {
                    vals.sort(0, idx)
                    // 35th percentile captures sensor noise floor while ignoring strong semantic edges
                    vals[(idx * 0.35f).toInt().coerceIn(0, idx - 1)]
                } else {
                    0f
                }
                cellNoise[gy][gx] = cellFloor
                allNoise.add(cellFloor)
            }
        }

        allNoise.sort()
        val medianNoise = allNoise[allNoise.size / 2]
        val madNoise = allNoise.map { abs(it - medianNoise) }.sorted()[allNoise.size / 2].coerceAtLeast(0.18f)

        // Bayer 2x2 Color Filter Array (CFA) green-channel periodicity check
        var evenGreenDiff = 0.0
        var oddGreenDiff = 0.0
        var cfaSamples = 0
        for (y in 2 until h - 2 step 2) {
            for (x in 2 until w - 2 step 2) {
                val g00 = (pixels[y * w + x] shr 8) and 0xFF
                val g01 = (pixels[y * w + x + 1] shr 8) and 0xFF
                val g10 = (pixels[(y + 1) * w + x] shr 8) and 0xFF
                val g11 = (pixels[(y + 1) * w + x + 1] shr 8) and 0xFF
                evenGreenDiff += abs(g00 - g11)
                oddGreenDiff += abs(g01 - g10)
                cfaSamples++
            }
        }
        val cfaRatio = if (cfaSamples > 0) {
            abs(evenGreenDiff - oddGreenDiff) / (evenGreenDiff + oddGreenDiff + 1.0)
        } else {
            0.0
        }
        val cfaAnomaly = (1f - (cfaRatio.toFloat() * 14f).coerceIn(0f, 1f)) * 0.35f

        val grid = Array(GRID_SIZE) { FloatArray(GRID_SIZE) }
        var peakNoiseZ = 0f
        var divergentCells = 0
        for (gy in 0 until GRID_SIZE) {
            for (gx in 0 until GRID_SIZE) {
                val z = abs(cellNoise[gy][gx] - medianNoise) / (madNoise * 1.4826f + 0.15f)
                if (z > peakNoiseZ) peakNoiseZ = z
                val divergenceScore = ((z - 1.5f) / 3.6f).coerceIn(0f, 1f)
                val ultraSmoothPenalty = ((0.55f - cellNoise[gy][gx]) / 0.50f).coerceIn(0f, 0.85f)
                val cellScore = max(divergenceScore, ultraSmoothPenalty)
                if (cellScore > 0.50f) divergentCells++
                grid[gy][gx] = cellScore
            }
        }

        // Two failure modes:
        // (A) Local noise mismatch (splicing/inpainting): high peakNoiseZ
        // (B) Globally missing camera shot noise (synthetic diffusion/GAN): very low medianNoise
        val localMismatchComponent = ((peakNoiseZ - 2.2f) / 5.2f).coerceIn(0f, 1f)
        val syntheticNoiseAbsence = ((0.85f - medianNoise) / 0.78f).coerceIn(0f, 1f)
        val divergentDensity = (divergentCells.toFloat() / (GRID_SIZE * GRID_SIZE) * 2.4f).coerceIn(0f, 1f)

        val anomalyScore = (
            localMismatchComponent * 0.42f +
                syntheticNoiseAbsence * 0.36f +
                divergentDensity * 0.14f +
                cfaAnomaly * 0.22f
            ).coerceIn(0.05f, 0.96f)

        val note = "SRM noise floor %.2f, max regional divergence %.1fσ, CFA balance %.3f".format(
            medianNoise,
            peakNoiseZ,
            cfaRatio,
        )

        return ResidualAnalysisResult(
            anomalyScore = anomalyScore,
            grid = grid,
            residualBitmap = residualBitmap,
            medianNoiseFloor = medianNoise,
            noiseDivergence = peakNoiseZ,
            cfaScore = cfaRatio.toFloat(),
            technicalNote = note,
        )
    }

    private fun spectrumColor(t: Float): Int {
        val v = t.coerceIn(0f, 1f)
        val r: Int
        val g: Int
        val b: Int
        when {
            v < 0.33f -> {
                val u = v / 0.33f
                r = (14 + u * 35).toInt()
                g = (22 + u * 80).toInt()
                b = (54 + u * 165).toInt()
            }
            v < 0.66f -> {
                val u = (v - 0.33f) / 0.33f
                r = (49 + u * 196).toInt()
                g = (102 + u * 125).toInt()
                b = (219 - u * 160).toInt()
            }
            else -> {
                val u = (v - 0.66f) / 0.34f
                r = (245 + u * 10).toInt()
                g = (227 - u * 165).toInt()
                b = (59 - u * 20).toInt()
            }
        }
        return Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
    }
}
