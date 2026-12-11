package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.forensics.AuthenticityVerdict
import com.example.forensics.ForensicLabSample
import com.example.forensics.ForensicReport
import com.example.forensics.ForensicStage
import com.example.ui.AnalysisUiState
import com.example.ui.SelectedImageInput
import com.example.ui.theme.LocalForensicColors

@Composable
fun HomeUploadScreen(
    selectedImage: SelectedImageInput?,
    analysisState: AnalysisUiState,
    labSamples: List<ForensicLabSample>,
    recentReports: List<ForensicReport>,
    onPickPhotoClick: () -> Unit,
    onAnalyzeClick: () -> Unit,
    onSelectLabSample: (ForensicLabSample, Boolean) -> Unit,
    onOpenRecentReport: (ForensicReport) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAnalyzing = analysisState is AnalysisUiState.Analyzing
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Hero Upload & Drop Zone Card (Section 5.2)
            item {
                ForensicUploadCard(
                    selectedImage = selectedImage,
                    isAnalyzing = isAnalyzing,
                    onPickPhotoClick = onPickPhotoClick,
                )
            }

            // Primary Analyze Action + Live Multi-Stage Progress
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onAnalyzeClick,
                        enabled = selectedImage != null && !isAnalyzing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("analyze_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary,
                        ),
                    ) {
                        if (isAnalyzing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.analyzing_button),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Radar,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.analyze_button),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = analysisState is AnalysisUiState.Analyzing,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        val stage = (analysisState as? AnalysisUiState.Analyzing)?.stage
                            ?: ForensicStage.INPUT_VALIDATION
                        PipelineProgressBanner(stage = stage)
                    }

                    if (analysisState is AnalysisUiState.Error) {
                        Surface(
                            color = colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = colorScheme.error,
                                )
                                Text(
                                    text = analysisState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }

            // Forensic Lab Test Samples (Instant Demo Strip)
            if (labSamples.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Biotech,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.samples_section_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onBackground,
                            )
                        }
                        Text(
                            text = stringResource(R.string.samples_section_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            items(labSamples, key = { it.id }) { sample ->
                                LabSampleCard(
                                    sample = sample,
                                    isSelected = selectedImage?.displayName == sample.fileName,
                                    enabled = !isAnalyzing,
                                    onClick = { onSelectLabSample(sample, true) },
                                )
                            }
                        }
                    }
                }
            }

            // Recent Session Scans
            if (recentReports.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Recent Session Scans",
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onBackground,
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            recentReports.forEach { report ->
                                RecentScanRow(
                                    report = report,
                                    onClick = { onOpenRecentReport(report) },
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ForensicUploadCard(
    selectedImage: SelectedImageInput?,
    isAnalyzing: Boolean,
    onPickPhotoClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val bracketColor = colorScheme.primary

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colorScheme.primary.copy(alpha = 0.08f),
                            colorScheme.surface,
                        ),
                    )
                )
                .padding(20.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Scanner Frame Preview or Drop Prompt
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (selectedImage != null) 220.dp else 172.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .clickable(enabled = !isAnalyzing, onClick = onPickPhotoClick)
                        .testTag("upload_drop_zone"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selectedImage != null) {
                        val imageBitmap = remember(selectedImage.bitmap) {
                            selectedImage.bitmap.asImageBitmap()
                        }
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = "Selected image ${selectedImage.displayName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Subtle bottom gradient scrim with image metadata
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            colorScheme.background.copy(alpha = 0f),
                                            colorScheme.background.copy(alpha = 0.88f),
                                        )
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = selectedImage.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = "${selectedImage.format} • ${selectedImage.originalWidth}×${selectedImage.originalHeight}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(20.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primaryContainer,
                                modifier = Modifier.size(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudUpload,
                                        contentDescription = null,
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.upload_card_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.upload_supported_formats),
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    // Precision Forensic Corner Reticles
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val len = 18.dp.toPx()
                        val stroke = 2.5.dp.toPx()
                        val w = size.width
                        val h = size.height
                        // Top-left
                        drawLine(bracketColor, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
                        // Top-right
                        drawLine(bracketColor, Offset(w, 0f), Offset(w - len, 0f), stroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(w, 0f), Offset(w, len), stroke, StrokeCap.Round)
                        // Bottom-left
                        drawLine(bracketColor, Offset(0f, h), Offset(len, h), stroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(0f, h), Offset(0f, h - len), stroke, StrokeCap.Round)
                        // Bottom-right
                        drawLine(bracketColor, Offset(w, h), Offset(w - len, h), stroke, StrokeCap.Round)
                        drawLine(bracketColor, Offset(w, h), Offset(w, h - len), stroke, StrokeCap.Round)
                    }
                }

                // Zero-permission Photo Picker Action Row
                OutlinedButton(
                    onClick = onPickPhotoClick,
                    enabled = !isAnalyzing,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_photo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (selectedImage == null) {
                            stringResource(R.string.upload_pick_button)
                        } else {
                            stringResource(R.string.upload_replace_button)
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                // Multi-Cue Capabilities Pill Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CueBadge("Spatial ELA", Modifier.weight(1f))
                    CueBadge("2D-DCT Freq", Modifier.weight(1f))
                    CueBadge("SRM Residual", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CueBadge(text: String, modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun PipelineProgressBanner(stage: ForensicStage) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stage.label,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.primary,
            )
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = colorScheme.primary,
                trackColor = colorScheme.surface,
            )
        }
    }
}

@Composable
private fun LabSampleCard(
    sample: ForensicLabSample,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val bmp = remember(sample.bitmap) { sample.bitmap.asImageBitmap() }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colorScheme.primary else colorScheme.outline.copy(alpha = 0.55f),
        ),
        modifier = Modifier
            .width(178.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("lab_sample_${sample.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f),
            ) {
                Image(
                    bitmap = bmp,
                    contentDescription = sample.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    color = colorScheme.background.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = sample.expectedHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = sample.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = sample.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RecentScanRow(
    report: ForensicReport,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val forensicColors = LocalForensicColors.current
    val thumb = remember(report.originalBitmap) { report.originalBitmap.asImageBitmap() }

    val (badgeColor, badgeBg, icon) = when (report.verdict) {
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
            Icons.Filled.Shield,
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("recent_scan_${report.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                bitmap = thumb,
                contentDescription = report.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = report.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Auth ${report.authenticPercent}% | Manip ${report.manipulatedPercent}% • ${report.processingTimeMs} ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (report.verdict == AuthenticityVerdict.AUTHENTIC) {
                            "${report.authenticPercent}%"
                        } else {
                            "${report.manipulatedPercent}%"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor,
                    )
                }
            }
        }
    }
}
