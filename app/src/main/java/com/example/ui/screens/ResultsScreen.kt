package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.forensics.AuthenticityVerdict
import com.example.forensics.ForensicReport
import com.example.forensics.RobustnessPerturbation
import com.example.forensics.StreamMetric
import com.example.ui.theme.LocalForensicColors
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class InspectorViewMode {
    SIDE_BY_SIDE,
    OVERLAY,
}

private enum class ForensicLayer(val labelRes: Int) {
    GRAD_CAM_HEATMAP(R.string.results_layer_heatmap),
    ELA_MAP(R.string.results_layer_ela),
    DCT_SPECTRUM(R.string.results_layer_frequency),
    NOISE_RESIDUAL(R.string.results_layer_residual),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultsScreen(
    report: ForensicReport,
    baselineReport: ForensicReport,
    onBack: () -> Unit,
    onRunRobustnessTest: (RobustnessPerturbation) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var viewMode by remember { mutableStateOf(InspectorViewMode.SIDE_BY_SIDE) }
    var selectedLayer by remember { mutableStateOf(ForensicLayer.GRAD_CAM_HEATMAP) }
    var heatmapAlpha by remember { mutableFloatStateOf(0.75f) }
    var techExpanded by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val forensicColors = LocalForensicColors.current

    val origImage = remember(report.originalBitmap) { report.originalBitmap.asImageBitmap() }
    val heatmapImage = remember(report.heatmapOverlayBitmap) { report.heatmapOverlayBitmap.asImageBitmap() }
    val elaImage = remember(report.elaBitmap) { report.elaBitmap.asImageBitmap() }
    val freqImage = remember(report.frequencyBitmap) { report.frequencyBitmap.asImageBitmap() }
    val resImage = remember(report.residualBitmap) { report.residualBitmap.asImageBitmap() }

    val (verdictColor, verdictBg, verdictIcon) = when (report.verdict) {
        AuthenticityVerdict.AUTHENTIC -> Triple(
            forensicColors.authentic,
            forensicColors.authenticContainer,
            Icons.Filled.CheckCircle,
        )
        AuthenticityVerdict.SUSPICIOUS -> Triple(
            forensicColors.suspicious,
            forensicColors.suspiciousContainer,
            Icons.Filled.Warning,
        )
        AuthenticityVerdict.MANIPULATED_OR_AI -> Triple(
            forensicColors.manipulated,
            forensicColors.manipulatedContainer,
            Icons.Filled.GppBad,
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar with Back Navigation & File Info
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("results_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.results_back_desc),
                            tint = colorScheme.onBackground,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.results_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = colorScheme.onBackground,
                        )
                        Text(
                            text = "${report.displayName} • ${report.format} (${report.originalWidth}×${report.originalHeight})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        color = colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "${report.processingTimeMs} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // 1. Visual Forensic Comparison & Heatmap Deck (Section 5.2)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // View mode toggles: Side-by-Side vs Interactive Overlay
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = viewMode == InspectorViewMode.SIDE_BY_SIDE,
                                onClick = { viewMode = InspectorViewMode.SIDE_BY_SIDE },
                                label = { Text(stringResource(R.string.results_view_side_by_side)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.ViewColumn, null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("view_mode_side_by_side"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colorScheme.primaryContainer,
                                    selectedLabelColor = colorScheme.onPrimaryContainer,
                                ),
                            )
                            FilterChip(
                                selected = viewMode == InspectorViewMode.OVERLAY,
                                onClick = { viewMode = InspectorViewMode.OVERLAY },
                                label = { Text(stringResource(R.string.results_view_overlay)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Layers, null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("view_mode_overlay"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colorScheme.primaryContainer,
                                    selectedLabelColor = colorScheme.onPrimaryContainer,
                                ),
                            )
                        }

                        // Forensic layer selector chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ForensicLayer.entries) { layer ->
                                FilterChip(
                                    selected = selectedLayer == layer,
                                    onClick = { selectedLayer = layer },
                                    label = {
                                        Text(
                                            text = stringResource(layer.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    modifier = Modifier.testTag("layer_${layer.name.lowercase()}"),
                                )
                            }
                        }

                        // Image Display Area
                        val aspect = (report.originalBitmap.width.toFloat() /
                            report.originalBitmap.height.coerceAtLeast(1).toFloat())
                            .coerceIn(0.8f, 1.8f)

                        if (viewMode == InspectorViewMode.SIDE_BY_SIDE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                // Left: Original Image
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(aspect)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colorScheme.surfaceVariant),
                                    ) {
                                        Image(
                                            bitmap = origImage,
                                            contentDescription = stringResource(R.string.results_original_label),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.results_original_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }

                                // Right: Active Forensic Visualization
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(aspect)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black),
                                    ) {
                                        when (selectedLayer) {
                                            ForensicLayer.GRAD_CAM_HEATMAP -> {
                                                Image(
                                                    bitmap = origImage,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                                Image(
                                                    bitmap = heatmapImage,
                                                    contentDescription = stringResource(R.string.results_heatmap_label),
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .alpha(heatmapAlpha),
                                                )
                                            }
                                            ForensicLayer.ELA_MAP -> Image(
                                                bitmap = elaImage,
                                                contentDescription = "Error Level Analysis map",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            ForensicLayer.DCT_SPECTRUM -> Image(
                                                bitmap = freqImage,
                                                contentDescription = "2D DCT frequency spectrum map",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            ForensicLayer.NOISE_RESIDUAL -> Image(
                                                bitmap = resImage,
                                                contentDescription = "High-pass noise residual map",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(selectedLayer.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.primary,
                                    )
                                }
                            }
                        } else {
                            // Full-width interactive overlay canvas
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(aspect)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black),
                            ) {
                                Image(
                                    bitmap = origImage,
                                    contentDescription = stringResource(R.string.results_original_label),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                val overlayBmp = when (selectedLayer) {
                                    ForensicLayer.GRAD_CAM_HEATMAP -> heatmapImage
                                    ForensicLayer.ELA_MAP -> elaImage
                                    ForensicLayer.DCT_SPECTRUM -> freqImage
                                    ForensicLayer.NOISE_RESIDUAL -> resImage
                                }
                                Image(
                                    bitmap = overlayBmp,
                                    contentDescription = stringResource(selectedLayer.labelRes),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(heatmapAlpha),
                                )
                            }
                        }

                        // Heatmap Opacity Slider & Anomaly Color Scale Legend
                        if (selectedLayer == ForensicLayer.GRAD_CAM_HEATMAP || viewMode == InspectorViewMode.OVERLAY) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.results_opacity_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${(heatmapAlpha * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.primary,
                                    )
                                }
                                Slider(
                                    value = heatmapAlpha,
                                    onValueChange = { heatmapAlpha = it },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = colorScheme.primary,
                                        activeTrackColor = colorScheme.primary,
                                    ),
                                    modifier = Modifier.testTag("heatmap_opacity_slider"),
                                )
                            }
                        }

                        // Grad-CAM Heat Legend Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Low Cue",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF1E40AF),
                                                Color(0xFF00E5C3),
                                                Color(0xFFFFD60A),
                                                Color(0xFFFF4D6D),
                                            )
                                        )
                                    ),
                            )
                            Text(
                                text = "High Manipulation",
                                style = MaterialTheme.typography.labelSmall,
                                color = forensicColors.manipulated,
                            )
                        }
                    }
                }
            }

            // 2. Prominent Authenticity Score Card (Exact format from Section 5.2)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.5.dp, verdictColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("authenticity_score_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = verdictBg,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = verdictIcon,
                                        contentDescription = null,
                                        tint = verdictColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = report.verdict.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = verdictColor,
                                    )
                                }
                            }
                            Surface(
                                color = colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = report.confidence.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        // Exact Section 5.2 score line
                        Text(
                            text = "Authentic: ${report.authenticPercent}%  |  Manipulated/AI-generated: ${report.manipulatedPercent}%",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onSurface,
                            modifier = Modifier.testTag("authenticity_score_text"),
                        )

                        // Dual-color split proportion bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(report.authenticPercent.coerceAtLeast(1).toFloat())
                                    .background(forensicColors.authentic),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(report.manipulatedPercent.coerceAtLeast(1).toFloat())
                                    .background(forensicColors.manipulated),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Category: ${report.suspectedCategory.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 3. Plain-Language Forensic Explanation Card (Section 5.2)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = stringResource(R.string.results_summary_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = report.plainSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 4. Pluggable Semantic AI Reasoning Stream (Placeholder Notice per Firebase Policy)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = colorScheme.secondary,
                                    modifier = Modifier.size(19.dp),
                                )
                                Text(
                                    text = stringResource(R.string.results_ai_panel_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface,
                                )
                            }
                            if (report.semanticAi.isPlaceholder) {
                                Surface(
                                    color = colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = "SAMPLE AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }

                        // Explicit Firebase Requirement Notice
                        if (report.semanticAi.isPlaceholder) {
                            Surface(
                                color = colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = report.semanticAi.notice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        Text(
                            text = report.semanticAi.semanticSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            report.semanticAi.visualIndicators.forEach { bullet ->
                                Text(
                                    text = "• $bullet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 5. Live Post-Processing Robustness Evaluation (Section 4.5 Protocol 4)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Science,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = stringResource(R.string.results_robustness_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.results_robustness_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )

                        if (report.perturbation != RobustnessPerturbation.NONE) {
                            val delta = abs(report.manipulatedPercent - baselineReport.manipulatedPercent)
                            Surface(
                                color = colorScheme.primaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = "Active: ${report.perturbation.label} • Baseline ${baselineReport.manipulatedPercent}% → Current ${report.manipulatedPercent}% (Δ $delta pp)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onRunRobustnessTest(RobustnessPerturbation.JPEG_Q60) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("robustness_jpeg_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.results_robustness_jpeg),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            OutlinedButton(
                                onClick = { onRunRobustnessTest(RobustnessPerturbation.GAUSSIAN_NOISE) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("robustness_noise_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.results_robustness_noise),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            if (report.perturbation != RobustnessPerturbation.NONE) {
                                OutlinedButton(
                                    onClick = { onRunRobustnessTest(RobustnessPerturbation.NONE) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("robustness_reset_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.results_robustness_reset),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Expandable Additional Technical Information Panel (Section 5.2)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { techExpanded = !techExpanded }
                                .padding(16.dp)
                                .testTag("tech_panel_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Memory,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(19.dp),
                                )
                                Text(
                                    text = stringResource(R.string.results_tech_panel_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface,
                                )
                            }
                            Icon(
                                imageVector = if (techExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (techExpanded) "Collapse technical details" else "Expand technical details",
                                tint = colorScheme.onSurfaceVariant,
                            )
                        }

                        AnimatedVisibility(visible = techExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                HorizontalDivider(color = colorScheme.outlineVariant)
                                TechnicalMetaRow("Pipeline Version", report.pipelineVersion)
                                TechnicalMetaRow("Processing Time", "${report.processingTimeMs} ms")
                                TechnicalMetaRow("Input Resolution", "${report.originalWidth} × ${report.originalHeight} (${report.format})")
                                TechnicalMetaRow("Hotspot Area", "${report.hotspotCoveragePercent}% of grid (Peak ${"%.2f".format(report.peakAnomalyScore)})")

                                HorizontalDivider(color = colorScheme.outlineVariant)
                                Text(
                                    text = "Multi-Stream Feature Contributions",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorScheme.onSurface,
                                )
                                report.streams.forEach { stream ->
                                    StreamContributionBar(stream = stream)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun TechnicalMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StreamContributionBar(stream: StreamMetric) {
    val colorScheme = MaterialTheme.colorScheme
    val forensicColors = LocalForensicColors.current
    val pct = (stream.anomalyScore * 100f).roundToInt()
    val weightPct = (stream.attentionWeight * 100f).roundToInt()
    val barColor = when {
        pct >= 58 -> forensicColors.manipulated
        pct >= 38 -> forensicColors.suspicious
        else -> forensicColors.authentic
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stream.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = "${stream.architectureRef} • Weight $weightPct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = barColor,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(stream.anomalyScore.coerceIn(0.03f, 1f))
                    .background(barColor),
            )
        }
        Text(
            text = stream.technicalNote,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
        )
    }
}
