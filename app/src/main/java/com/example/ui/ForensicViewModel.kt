package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.PlaceholderSemanticForensicAiRepository
import com.example.forensics.ForensicLabSample
import com.example.forensics.ForensicReport
import com.example.forensics.ForensicSampleGenerator
import com.example.forensics.ForensicStage
import com.example.forensics.MultiCueForensicEngine
import com.example.forensics.RobustnessPerturbation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "ForensicViewModel"

enum class MainTab {
    ANALYZE,
    BATCH,
    ARCHITECTURE,
}

data class SelectedImageInput(
    val bitmap: Bitmap,
    val displayName: String,
    val format: String,
    val originalWidth: Int,
    val originalHeight: Int,
)

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data class Analyzing(val stage: ForensicStage) : AnalysisUiState
    data class Ready(
        val report: ForensicReport,
        val baselineReport: ForensicReport,
    ) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

data class BatchUiState(
    val isRunning: Boolean = false,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val currentFileName: String = "",
    val reports: List<ForensicReport> = emptyList(),
    val errorMessage: String? = null,
)

data class ForensicUiState(
    val isDarkTheme: Boolean = true,
    val activeTab: MainTab = MainTab.ANALYZE,
    val labSamples: List<ForensicLabSample> = emptyList(),
    val selectedImage: SelectedImageInput? = null,
    val analysisState: AnalysisUiState = AnalysisUiState.Idle,
    val viewingReportFromBatch: Boolean = false,
    val recentReports: List<ForensicReport> = emptyList(),
    val batchState: BatchUiState = BatchUiState(),
)

class ForensicViewModel(
    private val engine: MultiCueForensicEngine = MultiCueForensicEngine(
        semanticAiRepository = PlaceholderSemanticForensicAiRepository(),
    ),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForensicUiState())
    val uiState: StateFlow<ForensicUiState> = _uiState.asStateFlow()

    init {
        loadLabSamples()
    }

    private fun loadLabSamples() {
        viewModelScope.launch {
            try {
                val samples = withContext(Dispatchers.Default) {
                    ForensicSampleGenerator.generateLabSamples()
                }
                _uiState.update { it.copy(labSamples = samples) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate lab samples", e)
            }
        }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { state ->
            val clearBatchView = if (tab != MainTab.ANALYZE) false else state.viewingReportFromBatch
            state.copy(
                activeTab = tab,
                viewingReportFromBatch = clearBatchView,
            )
        }
    }

    fun loadImageFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val decoded = engine.decodeFromUri(context, uri)
                _uiState.update {
                    it.copy(
                        selectedImage = SelectedImageInput(
                            bitmap = decoded.bitmap,
                            displayName = decoded.displayName,
                            format = decoded.format,
                            originalWidth = decoded.originalWidth,
                            originalHeight = decoded.originalHeight,
                        ),
                        analysisState = AnalysisUiState.Idle,
                        viewingReportFromBatch = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode selected image", e)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            "Could not decode the selected image. Please choose a valid JPEG, PNG, or WebP file."
                        )
                    )
                }
            }
        }
    }

    fun selectLabSample(sample: ForensicLabSample, autoAnalyze: Boolean = false) {
        val input = SelectedImageInput(
            bitmap = sample.bitmap,
            displayName = sample.fileName,
            format = sample.format,
            originalWidth = sample.bitmap.width,
            originalHeight = sample.bitmap.height,
        )
        _uiState.update {
            it.copy(
                selectedImage = input,
                analysisState = AnalysisUiState.Idle,
                viewingReportFromBatch = false,
            )
        }
        if (autoAnalyze) {
            analyzeSelectedImage()
        }
    }

    fun analyzeSelectedImage() {
        val input = _uiState.value.selectedImage ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Analyzing(ForensicStage.INPUT_VALIDATION),
                    viewingReportFromBatch = false,
                )
            }
            try {
                val report = engine.analyzeImage(
                    bitmap = input.bitmap,
                    displayName = input.displayName,
                    format = input.format,
                    originalWidth = input.originalWidth,
                    originalHeight = input.originalHeight,
                    perturbation = RobustnessPerturbation.NONE,
                    onStageChanged = { stage ->
                        _uiState.update { curr ->
                            if (curr.analysisState is AnalysisUiState.Analyzing) {
                                curr.copy(analysisState = AnalysisUiState.Analyzing(stage))
                            } else {
                                curr
                            }
                        }
                    },
                )
                _uiState.update { curr ->
                    val updatedHistory = (listOf(report) + curr.recentReports.filterNot { it.id == report.id }).take(8)
                    curr.copy(
                        analysisState = AnalysisUiState.Ready(report = report, baselineReport = report),
                        recentReports = updatedHistory,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Forensic analysis failed", e)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            e.localizedMessage ?: "An unexpected error occurred during forensic analysis."
                        )
                    )
                }
            }
        }
    }

    fun runRobustnessTest(perturbation: RobustnessPerturbation) {
        val ready = _uiState.value.analysisState as? AnalysisUiState.Ready ?: return
        val baseline = ready.baselineReport
        if (perturbation == RobustnessPerturbation.NONE) {
            _uiState.update {
                it.copy(analysisState = AnalysisUiState.Ready(report = baseline, baselineReport = baseline))
            }
            return
        }

        val sourceBitmap = _uiState.value.selectedImage?.bitmap ?: baseline.originalBitmap
        viewModelScope.launch {
            _uiState.update {
                it.copy(analysisState = AnalysisUiState.Analyzing(ForensicStage.INPUT_VALIDATION))
            }
            try {
                val stressedReport = engine.analyzeImage(
                    bitmap = sourceBitmap,
                    displayName = baseline.displayName,
                    format = baseline.format,
                    originalWidth = baseline.originalWidth,
                    originalHeight = baseline.originalHeight,
                    perturbation = perturbation,
                    onStageChanged = { stage ->
                        _uiState.update { curr ->
                            if (curr.analysisState is AnalysisUiState.Analyzing) {
                                curr.copy(analysisState = AnalysisUiState.Analyzing(stage))
                            } else {
                                curr
                            }
                        }
                    },
                )
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Ready(
                            report = stressedReport,
                            baselineReport = baseline,
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Robustness perturbation failed", e)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Ready(report = baseline, baselineReport = baseline)
                    )
                }
            }
        }
    }

    fun closeReport() {
        val returnToBatch = _uiState.value.viewingReportFromBatch
        _uiState.update {
            it.copy(
                analysisState = AnalysisUiState.Idle,
                viewingReportFromBatch = false,
                activeTab = if (returnToBatch) MainTab.BATCH else MainTab.ANALYZE,
            )
        }
    }

    fun openExistingReport(report: ForensicReport, fromBatch: Boolean) {
        _uiState.update {
            it.copy(
                selectedImage = SelectedImageInput(
                    bitmap = report.originalBitmap,
                    displayName = report.displayName,
                    format = report.format,
                    originalWidth = report.originalWidth,
                    originalHeight = report.originalHeight,
                ),
                analysisState = AnalysisUiState.Ready(report = report, baselineReport = report),
                viewingReportFromBatch = fromBatch,
                activeTab = MainTab.ANALYZE,
            )
        }
    }

    fun runBatchFromUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    batchState = BatchUiState(
                        isRunning = true,
                        completedCount = 0,
                        totalCount = uris.size,
                        currentFileName = "Decoding ${uris.size} images…",
                        reports = emptyList(),
                        errorMessage = null,
                    )
                )
            }
            val results = mutableListOf<ForensicReport>()
            try {
                for ((index, uri) in uris.withIndex()) {
                    val decoded = engine.decodeFromUri(context, uri)
                    _uiState.update {
                        it.copy(
                            batchState = it.batchState.copy(
                                completedCount = index,
                                currentFileName = decoded.displayName,
                            )
                        )
                    }
                    val report = engine.analyzeImage(
                        bitmap = decoded.bitmap,
                        displayName = decoded.displayName,
                        format = decoded.format,
                        originalWidth = decoded.originalWidth,
                        originalHeight = decoded.originalHeight,
                    )
                    results.add(report)
                    _uiState.update {
                        it.copy(
                            batchState = it.batchState.copy(
                                completedCount = index + 1,
                                reports = results.toList(),
                            )
                        )
                    }
                }
                _uiState.update { curr ->
                    val mergedHistory = (results + curr.recentReports).distinctBy { it.id }.take(10)
                    curr.copy(
                        batchState = curr.batchState.copy(isRunning = false, currentFileName = ""),
                        recentReports = mergedHistory,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Batch analysis failed", e)
                _uiState.update {
                    it.copy(
                        batchState = it.batchState.copy(
                            isRunning = false,
                            errorMessage = e.localizedMessage ?: "Batch analysis encountered an error.",
                        )
                    )
                }
            }
        }
    }

    fun runBatchOnLabSamples() {
        val samples = _uiState.value.labSamples
        if (samples.isEmpty()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    batchState = BatchUiState(
                        isRunning = true,
                        completedCount = 0,
                        totalCount = samples.size,
                        currentFileName = samples.first().fileName,
                        reports = emptyList(),
                        errorMessage = null,
                    )
                )
            }
            val results = mutableListOf<ForensicReport>()
            try {
                for ((index, sample) in samples.withIndex()) {
                    _uiState.update {
                        it.copy(
                            batchState = it.batchState.copy(
                                completedCount = index,
                                currentFileName = sample.fileName,
                            )
                        )
                    }
                    val report = engine.analyzeImage(
                        bitmap = sample.bitmap,
                        displayName = sample.fileName,
                        format = sample.format,
                        originalWidth = sample.bitmap.width,
                        originalHeight = sample.bitmap.height,
                    )
                    results.add(report)
                    _uiState.update {
                        it.copy(
                            batchState = it.batchState.copy(
                                completedCount = index + 1,
                                reports = results.toList(),
                            )
                        )
                    }
                }
                _uiState.update { curr ->
                    val mergedHistory = (results + curr.recentReports).distinctBy { it.id }.take(10)
                    curr.copy(
                        batchState = curr.batchState.copy(isRunning = false, currentFileName = ""),
                        recentReports = mergedHistory,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lab sample batch failed", e)
                _uiState.update {
                    it.copy(
                        batchState = it.batchState.copy(
                            isRunning = false,
                            errorMessage = e.localizedMessage ?: "Sample batch failed.",
                        )
                    )
                }
            }
        }
    }
}
