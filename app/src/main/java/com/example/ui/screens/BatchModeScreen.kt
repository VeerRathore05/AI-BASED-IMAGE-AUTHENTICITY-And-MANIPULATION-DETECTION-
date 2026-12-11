package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.forensics.ForensicReport
import com.example.ui.BatchUiState
import com.example.ui.theme.LocalForensicColors

@Composable
fun BatchModeScreen(
    batchState: BatchUiState,
    hasLabSamples: Boolean,
    onPickMultipleImages: () -> Unit,
    onRunLabSamplesBatch: () -> Unit,
    onOpenReport: (ForensicReport) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val forensicColors = LocalForensicColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header & Controls Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.batch_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.batch_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onPickMultipleImages,
                                enabled = !batchState.isRunning,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colorScheme.primary,
                                    contentColor = colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("batch_pick_button"),
                            ) {
                                Icon(Icons.Filled.Collections, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.batch_pick_button),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = onRunLabSamplesBatch,
                                enabled = !batchState.isRunning && hasLabSamples,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("batch_samples_button"),
                            ) {
                                Icon(Icons.Filled.Biotech, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.batch_run_samples),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (batchState.isRunning) {
                            val progress = if (batchState.totalCount > 0) {
                                batchState.completedCount.toFloat() / batchState.totalCount.toFloat()
                            } else {
                                0f
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Analyzing ${batchState.currentFileName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${batchState.completedCount}/${batchState.totalCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = colorScheme.primary,
                                    trackColor = colorScheme.surfaceVariant,
                                )
                            }
                        }

                        batchState.errorMessage?.let { err ->
                            Surface(
                                color = colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.ErrorOutline, null, tint = colorScheme.error)
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (batchState.reports.isNotEmpty()) {
                // Summary KPI Strip
                item {
                    val total = batchState.reports.size
                    val authenticCount = batchState.reports.count { it.verdict == AuthenticityVerdict.AUTHENTIC }
                    val flaggedCount = total - authenticCount
                    val avgMs = batchState.reports.map { it.processingTimeMs }.average().toLong()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BatchKpiCard("Total", "$total", colorScheme.primary, Modifier.weight(1f))
                        BatchKpiCard("Authentic", "$authenticCount", forensicColors.authentic, Modifier.weight(1f))
                        BatchKpiCard("Flagged", "$flaggedCount", forensicColors.manipulated, Modifier.weight(1f))
                        BatchKpiCard("Avg ms", "$avgMs", colorScheme.secondary, Modifier.weight(1f))
                    }
                }

                // Summary Table Header
                item {
                    Surface(
                        color = colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "IMAGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1.9f),
                            )
                            Text(
                                text = "AUTH",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.75f),
                            )
                            Text(
                                text = "MANIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.8f),
                            )
                            Text(
                                text = "STATUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.1f),
                            )
                        }
                    }
                }

                // Summary Table Rows
                items(batchState.reports, key = { it.id }) { report ->
                    BatchResultTableRow(
                        report = report,
                        onClick = { onOpenReport(report) },
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant)
                }

                item {
                    Text(
                        text = "Tap any row in the summary table to inspect its Grad-CAM heatmap and multi-stream breakdown.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else if (!batchState.isRunning) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TableChart,
                                contentDescription = null,
                                tint = colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = stringResource(R.string.batch_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.batch_empty_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun BatchKpiCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BatchResultTableRow(
    report: ForensicReport,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val forensicColors = LocalForensicColors.current
    val thumb = remember(report.originalBitmap) { report.originalBitmap.asImageBitmap() }

    val (statusLabel, statusColor, statusBg) = when (report.verdict) {
        AuthenticityVerdict.AUTHENTIC -> Triple("Authentic", forensicColors.authentic, forensicColors.authenticContainer)
        AuthenticityVerdict.SUSPICIOUS -> Triple("Caution", forensicColors.suspicious, forensicColors.suspiciousContainer)
        AuthenticityVerdict.MANIPULATED_OR_AI -> Triple("Flagged", forensicColors.manipulated, forensicColors.manipulatedContainer)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("batch_row_${report.displayName}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1.9f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                bitmap = thumb,
                contentDescription = report.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
            )
            Column {
                Text(
                    text = report.displayName,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${report.format} • ${report.processingTimeMs} ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = "${report.authenticPercent}%",
            style = MaterialTheme.typography.labelMedium,
            color = forensicColors.authentic,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.75f),
        )
        Text(
            text = "${report.manipulatedPercent}%",
            style = MaterialTheme.typography.labelMedium,
            color = forensicColors.manipulated,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.8f),
        )
        Box(
            modifier = Modifier.weight(1.1f),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Surface(
                color = statusBg,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}
