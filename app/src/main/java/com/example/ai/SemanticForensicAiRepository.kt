package com.example.ai

import com.example.forensics.ManipulationCategory
import com.example.forensics.SemanticAiAssessment
import kotlin.math.roundToInt

/**
 * Single interface for cloud Vision-Language semantic forensic reasoning (Section 3.3 & 3.4).
 * Can be backed by Firebase AI Logic (Gemini multimodal) when Firebase is enabled.
 */
interface SemanticForensicAiRepository {
    suspend fun generateSemanticAssessment(
        imageName: String,
        spatialScore: Float,
        frequencyScore: Float,
        residualScore: Float,
        manipulatedPercent: Int,
        category: ManipulationCategory,
    ): SemanticAiAssessment
}

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Returns clearly labeled sample semantic analysis grounded in the measured on-device cues.
 */
class PlaceholderSemanticForensicAiRepository : SemanticForensicAiRepository {

    override suspend fun generateSemanticAssessment(
        imageName: String,
        spatialScore: Float,
        frequencyScore: Float,
        residualScore: Float,
        manipulatedPercent: Int,
        category: ManipulationCategory,
    ): SemanticAiAssessment {
        val spPct = (spatialScore * 100f).roundToInt()
        val frPct = (frequencyScore * 100f).roundToInt()
        val rsPct = (residualScore * 100f).roundToInt()

        val (summary, indicators) = when (category) {
            ManipulationCategory.CLASSICAL_FORGERY -> Pair(
                "[Sample AI Explanation] Local compression differentials (Spatial $spPct%) and sensor-noise discontinuities (Residual $rsPct%) point toward localized splicing or copy-move tampering in \"$imageName\". Enable Firebase AI Logic for live Gemini Vision semantic verification of lighting, shadows, and object geometry.",
                listOf(
                    "Sample semantic check: Local patch boundaries diverge from surrounding compression grid",
                    "Sample semantic check: Elevated high-pass residual mismatch suggests composited pixels",
                    "Sample semantic check: Recommended manual inspection of red/yellow Grad-CAM hotspots",
                ),
            )

            ManipulationCategory.AI_GENERATED_SYNTHETIC -> Pair(
                "[Sample AI Explanation] Spectral rolloff and upsampling traces (Frequency $frPct%) combined with suppressed natural sensor noise (Residual $rsPct%) resemble diffusion or GAN synthesis in \"$imageName\". Enable Firebase AI Logic for live Gemini Vision anatomical and semantic consistency inspection.",
                listOf(
                    "Sample semantic check: Periodic mid/high-frequency DCT peaks consistent with neural upsampling",
                    "Sample semantic check: Unusually smooth noiseprint floor lacking organic camera PRNU variance",
                    "Sample semantic check: Overall synthetic likelihood estimated at $manipulatedPercent%",
                ),
            )

            ManipulationCategory.POST_PROCESSED_AMBIGUOUS -> Pair(
                "[Sample AI Explanation] Moderate forensic deviations (Spatial $spPct%, Frequency $frPct%, Residual $rsPct%) were observed in \"$imageName\", which may stem from heavy social-media re-encoding, filters, or light retouching. Enable Firebase AI Logic for Gemini Vision contextual disambiguation.",
                listOf(
                    "Sample semantic check: Mixed spatial and spectral signals fall in the caution band",
                    "Sample semantic check: Re-compression or resizing may partially mask original sensor cues",
                ),
            )

            ManipulationCategory.AUTHENTIC_CAPTURE -> Pair(
                "[Sample AI Explanation] Multi-stream cues for \"$imageName\" show consistent JPEG error levels (Spatial $spPct%), natural spectral decay (Frequency $frPct%), and coherent sensor noise variance (Residual $rsPct%), aligning with an authentic camera capture. Enable Firebase AI Logic for live Gemini Vision semantic corroboration.",
                listOf(
                    "Sample semantic check: Uniform compression energy across spatial neighborhoods",
                    "Sample semantic check: Natural high-frequency spectral falloff without upsampling spikes",
                    "Sample semantic check: Coherent sensor noise residual across foreground and background",
                ),
            )
        }

        return SemanticAiAssessment(
            isPlaceholder = true,
            modelLabel = "Sample AI Semantic Layer (Placeholder)",
            semanticSummary = summary,
            visualIndicators = indicators,
            notice = "Sample AI output shown. Live Gemini Vision semantic analysis requires enabling Firebase AI Logic.",
        )
    }
}
