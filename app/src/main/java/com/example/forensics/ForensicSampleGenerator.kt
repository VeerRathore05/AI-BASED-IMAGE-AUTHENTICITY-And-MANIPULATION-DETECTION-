package com.example.forensics

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import java.io.ByteArrayOutputStream
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates 3 deterministic, visually rich forensic test images directly on-device so
 * reviewers and faculty can test every detection class (Authentic Camera, Classical Splicing /
 * Copy-Move Forgery, and AI/Synthetic Spectral Pattern) immediately without leaving the app.
 */
object ForensicSampleGenerator {

    fun generateLabSamples(): List<ForensicLabSample> {
        return listOf(
            ForensicLabSample(
                id = "sample_authentic",
                title = "Alpine Ridge Photo",
                subtitle = "Uniform camera noise & natural Bayer CFA",
                fileName = "alpine_ridge_capture.jpg",
                format = "JPEG",
                expectedHint = "Authentic Baseline",
                bitmap = createAuthenticLandscapeSample(),
            ),
            ForensicLabSample(
                id = "sample_forged",
                title = "Spliced Facade Forgery",
                subtitle = "Mismatched JPEG splice + copy-move clone",
                fileName = "facade_splice_copymove.jpg",
                format = "JPEG",
                expectedHint = "Splicing / Copy-Move",
                bitmap = createSplicedAndCopyMoveSample(),
            ),
            ForensicLabSample(
                id = "sample_synthetic",
                title = "Diffusion Synth Render",
                subtitle = "Upsampling spectral peaks & smooth noise floor",
                fileName = "latent_diffusion_render.png",
                format = "PNG",
                expectedHint = "Synthetic / AI-Gen",
                bitmap = createSyntheticDiffusionSample(),
            ),
        )
    }

    private fun createAuthenticLandscapeSample(): Bitmap {
        val w = 384
        val h = 288
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Rich twilight alpine sky
        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h * 0.65f,
                intArrayOf(Color.rgb(28, 56, 98), Color.rgb(74, 128, 174), Color.rgb(230, 175, 130)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), skyPaint)

        // Distant mountain ridge
        val farMtn = Path().apply {
            moveTo(0f, h * 0.62f)
            lineTo(w * 0.18f, h * 0.34f)
            lineTo(w * 0.38f, h * 0.52f)
            lineTo(w * 0.62f, h * 0.28f)
            lineTo(w * 0.84f, h * 0.48f)
            lineTo(w.toFloat(), h * 0.36f)
            lineTo(w.toFloat(), h.toFloat())
            lineTo(0f, h.toFloat())
            close()
        }
        canvas.drawPath(farMtn, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(52, 72, 96) })

        // Foreground sunlit ridge + valley pines
        val nearMtn = Path().apply {
            moveTo(0f, h * 0.72f)
            lineTo(w * 0.25f, h * 0.54f)
            lineTo(w * 0.54f, h * 0.68f)
            lineTo(w * 0.78f, h * 0.50f)
            lineTo(w.toFloat(), h * 0.64f)
            lineTo(w.toFloat(), h.toFloat())
            lineTo(0f, h.toFloat())
            close()
        }
        canvas.drawPath(nearMtn, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 58, 52) })

        // Lake reflection
        val lakePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.74f, 0f, h.toFloat(),
                Color.rgb(42, 82, 112), Color.rgb(18, 38, 58), Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, h * 0.76f, w.toFloat(), h.toFloat(), lakePaint)

        // Add uniform natural camera shot noise + subtle Bayer CFA green correlation across entire frame
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val rng = Random(101)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = pixels[idx]
                val shot = rng.nextInt(-9, 10)
                val bayerG = if ((x + y) % 2 == 0) 2 else -2
                val r = (((c shr 16) and 0xFF) + shot + rng.nextInt(-3, 4)).coerceIn(0, 255)
                val g = (((c shr 8) and 0xFF) + shot + bayerG).coerceIn(0, 255)
                val b = ((c and 0xFF) + shot + rng.nextInt(-3, 4)).coerceIn(0, 255)
                pixels[idx] = Color.rgb(r, g, b)
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)

        // Single consistent JPEG save (simulating original camera JPEG output)
        return jpegRoundTrip(bmp, 86)
    }

    private fun createSplicedAndCopyMoveSample(): Bitmap {
        val w = 384
        val h = 288
        // Base authentic scene saved first at Q=62
        val base = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(base)
        canvas.drawColor(Color.rgb(188, 198, 210))

        // Architectural plaza facade
        val wallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(142, 148, 158) }
        canvas.drawRect(0f, h * 0.34f, w.toFloat(), h.toFloat(), wallPaint)

        // Windows & stone textures
        val winPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(44, 62, 82) }
        val trimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 214, 220)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        for (col in 0..4) {
            val wx = 26f + col * 72f
            canvas.drawRect(wx, 118f, wx + 44f, 186f, winPaint)
            canvas.drawRect(wx, 118f, wx + 44f, 186f, trimPaint)
        }

        // Uniform sensor noise on base before heavy compression
        val basePx = IntArray(w * h)
        base.getPixels(basePx, 0, w, 0, 0, w, h)
        val rng = Random(202)
        for (i in basePx.indices) {
            val c = basePx[i]
            val n = rng.nextInt(-5, 6)
            basePx[i] = Color.rgb(
                (((c shr 16) and 0xFF) + n).coerceIn(0, 255),
                (((c shr 8) and 0xFF) + n).coerceIn(0, 255),
                ((c and 0xFF) + n).coerceIn(0, 255),
            )
        }
        base.setPixels(basePx, 0, w, 0, 0, w, h)
        val compressedBase = jpegRoundTrip(base, 58).copy(Bitmap.Config.ARGB_8888, true)

        // Tampering 1: Splice a sharp, high-noise uncompressed billboard/sign patch into top-right
        val tamperCanvas = Canvas(compressedBase)
        val spliceRect = Rect(212, 36, 356, 134)
        tamperCanvas.drawRect(spliceRect, Paint().apply { color = Color.rgb(212, 54, 72) })
        val stripePaint = Paint().apply {
            color = Color.rgb(252, 240, 180)
            strokeWidth = 5f
        }
        for (y in 46..124 step 14) {
            tamperCanvas.drawLine(222f, y.toFloat(), 346f, y.toFloat(), stripePaint)
        }
        // Inject starkly higher noise inside the spliced rectangle (classic PRNU/Noiseprint mismatch)
        val tamperPx = IntArray(w * h)
        compressedBase.getPixels(tamperPx, 0, w, 0, 0, w, h)
        val rngSplice = Random(909)
        for (y in spliceRect.top until spliceRect.bottom) {
            for (x in spliceRect.left until spliceRect.right) {
                val idx = y * w + x
                val c = tamperPx[idx]
                val harsh = rngSplice.nextInt(-34, 35)
                tamperPx[idx] = Color.rgb(
                    (((c shr 16) and 0xFF) + harsh).coerceIn(0, 255),
                    (((c shr 8) and 0xFF) + harsh).coerceIn(0, 255),
                    ((c and 0xFF) + harsh).coerceIn(0, 255),
                )
            }
        }

        // Tampering 2: Copy-Move clone a detailed 72x72 region from left window to bottom-right
        val srcX = 22
        val srcY = 114
        val dstX = 248
        val dstY = 198
        val cloneW = 72
        val cloneH = 72
        for (dy in 0 until cloneH) {
            for (dx in 0 until cloneW) {
                tamperPx[(dstY + dy) * w + (dstX + dx)] = tamperPx[(srcY + dy) * w + (srcX + dx)]
            }
        }
        compressedBase.setPixels(tamperPx, 0, w, 0, 0, w, h)
        return compressedBase
    }

    private fun createSyntheticDiffusionSample(): Bitmap {
        val w = 384
        val h = 288
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Hyper-smooth synthetic neon cyber-sphere composition
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.48f, w * 0.65f,
                intArrayOf(Color.rgb(36, 86, 134), Color.rgb(19, 32, 68), Color.rgb(10, 14, 30)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Glowing synthetic orb
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.45f, h * 0.44f, 88f,
                intArrayOf(Color.rgb(255, 224, 152), Color.rgb(245, 98, 134), Color.rgb(74, 36, 118)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(w * 0.5f, h * 0.48f, 82f, orbPaint)

        // Subtle periodic upsampling harmonics (characteristic GAN / Diffusion trace)
        // while keeping natural camera shot noise absent (low SRM residual floor).
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = pixels[idx]
                val periodic = (
                    2.5 * cos(x * Math.PI / 2.0) +
                        2.5 * cos(y * Math.PI / 2.0) +
                        1.5 * sin((x + y) * Math.PI / 4.0)
                    ).toInt()
                val r = (((c shr 16) and 0xFF) + periodic).coerceIn(0, 255)
                val g = (((c shr 8) and 0xFF) + periodic).coerceIn(0, 255)
                val b = ((c and 0xFF) + periodic).coerceIn(0, 255)
                pixels[idx] = Color.rgb(r, g, b)
            }
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }

    private fun jpegRoundTrip(src: Bitmap, quality: Int): Bitmap {
        val baos = ByteArrayOutputStream()
        src.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val bytes = baos.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }
}
