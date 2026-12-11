package com.example.forensics

import android.graphics.Bitmap

enum class AuthenticityVerdict(val label: String) {
    AUTHENTIC("Likely Authentic"),
    SUSPICIOUS("Suspicious / Ambiguous"),
    MANIPULATED_OR_AI("Manipulated / AI-Generated"),
}

enum class ConfidenceLevel(val label: String) {
    HIGH("High Confidence"),
    MODERATE("Moderate Confidence"),
    LOW("Low Confidence"),
}

enum class ManipulationCategory(val label: String) {
    AUTHENTIC_CAPTURE("Authentic Camera Capture"),
    CLASSICAL_FORGERY("Classical Forgery (Splicing / Copy-Move)"),
    AI_GENERATED_SYNTHETIC("AI-Generated / Synthetic (Diffusion / GAN)"),
    POST_PROCESSED_AMBIGUOUS("Post-Processed / Mixed Artifacts"),
}

enum class RobustnessPerturbation(val label: String) {
    NONE("Original Input"),
    JPEG_Q60("JPEG Re-Compressed (Q=60)"),
    GAUSSIAN_NOISE("Additive Gaussian Noise (σ=10)"),
}

enum class ForensicStage(val label: String) {
    INPUT_VALIDATION("Input Module: Validating & Normalizing RGB"),
    SPATIAL_ELA("Spatial Stream: Error Level & Copy-Move Analysis"),
    FREQUENCY_DCT("Frequency Stream: 2D Block-DCT Spectral Analysis"),
    NOISE_RESIDUAL("Residual Stream: High-Pass SRM & Noiseprint"),
    ATTENTION_FUSION("Fusion Head: Attention Weighting & Grad-CAM Heatmap"),
}

data class StreamMetric(
    val id: String,
    val name: String,
    val architectureRef: String,
    val anomalyScore: Float,       // 0f..1f (higher = more manipulation evidence)
    val attentionWeight: Float,    // 0f..1f (sums to 1f across streams)
    val primaryReading: String,
    val technicalNote: String,
)

data class SemanticAiAssessment(
    val isPlaceholder: Boolean,
    val modelLabel: String,
    val semanticSummary: String,
    val visualIndicators: List<String>,
    val notice: String,
)

data class ForensicReport(
    val id: String,
    val displayName: String,
    val format: String,
    val originalWidth: Int,
    val originalHeight: Int,
    val processingTimeMs: Long,
    val pipelineVersion: String,
    val perturbation: RobustnessPerturbation,
    val authenticPercent: Int,
    val manipulatedPercent: Int,
    val verdict: AuthenticityVerdict,
    val confidence: ConfidenceLevel,
    val suspectedCategory: ManipulationCategory,
    val plainSummary: String,
    val streams: List<StreamMetric>,
    val hotspotCoveragePercent: Int,
    val peakAnomalyScore: Float,
    val originalBitmap: Bitmap,
    val heatmapOverlayBitmap: Bitmap,
    val elaBitmap: Bitmap,
    val frequencyBitmap: Bitmap,
    val residualBitmap: Bitmap,
    val semanticAi: SemanticAiAssessment,
)

data class ForensicLabSample(
    val id: String,
    val title: String,
    val subtitle: String,
    val fileName: String,
    val format: String,
    val expectedHint: String,
    val bitmap: Bitmap,
)
