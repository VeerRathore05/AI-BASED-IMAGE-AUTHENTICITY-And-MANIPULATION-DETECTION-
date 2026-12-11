package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArchitectureScreen(
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.arch_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.arch_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Figure 4.1: Overall System Architecture Diagram
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.AccountTree, null, tint = colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Figure 4.1 — Overall System Architecture",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }

                        PipelineBlock(
                            title = "1. Input Module",
                            subtitle = "JPEG • PNG • WebP validation & safe RGB decode",
                            accent = colorScheme.secondary,
                        )
                        PipelineArrow()
                        PipelineBlock(
                            title = "2. Preprocessing Module",
                            subtitle = "Resize, RGB normalization, robustness perturbation & transform prep",
                            accent = colorScheme.tertiary,
                        )
                        PipelineArrow()

                        // Three parallel streams (Figure 3.1 & 4.1)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StreamMiniCard(
                                title = "Spatial Stream",
                                body = "ELA + Block-Match (EfficientNet / Xception cue)",
                                accent = colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            StreamMiniCard(
                                title = "Frequency Stream",
                                body = "2D 8×8 DCT spectral & upsampling traces",
                                accent = colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                            )
                            StreamMiniCard(
                                title = "Residual Stream",
                                body = "High-pass SRM Noiseprint & CFA balance",
                                accent = colorScheme.tertiary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        PipelineArrow()
                        PipelineBlock(
                            title = "4. Attention Fusion & Classification Head",
                            subtitle = "Multi-cue weighting → Binary authenticity probability + category",
                            accent = colorScheme.primary,
                        )
                        PipelineArrow()
                        PipelineBlock(
                            title = "5. Explanation Module & UI",
                            subtitle = "Grad-CAM localization heatmap, ELA/DCT/Noise maps & semantic summary",
                            accent = colorScheme.secondary,
                        )
                    }
                }
            }

            // Section 4.5 & 5.1 Evaluation Metrics & Expected Performance Targets
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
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
                            Icon(Icons.Filled.Assessment, null, tint = colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Evaluation Protocols & Target Benchmarks (Ch. 4–5)",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }
                        MetricTargetRow("In-Domain Accuracy (FF++, CASIA)", "≥ 92 – 95%")
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        MetricTargetRow("Area Under ROC Curve (AUC-ROC)", "≥ 0.95")
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        MetricTargetRow("Cross-Dataset / Cross-Generator", "≥ 80 – 85%")
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        MetricTargetRow("JPEG Robustness (Quality 50–70)", "< 10–15 pp drop")
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        MetricTargetRow("Manipulation Localization (IoU)", "> 0.50")
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        MetricTargetRow("Core Evaluation Metrics", "Acc • Prec • Rec • F1 • AUC • EER")
                    }
                }
            }

            // Section 4.2 Benchmark Datasets
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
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
                            Icon(Icons.Filled.Dataset, null, tint = colorScheme.secondary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Reference Forensic Datasets (Section 4.2)",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "CASIA v1.0 / v2.0",
                                "Columbia Splicing",
                                "CoMoFoD",
                                "FaceForensics++",
                                "Celeb-DF (v1/v2)",
                                "StyleGAN / StyleGAN2",
                                "ProGAN",
                                "Stable Diffusion",
                                "C2PA / SynthID",
                            ).forEach { tag ->
                                Surface(
                                    color = colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Project Synopsis Attribution Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.School, null, tint = colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "B.Tech. CSE Project Synopsis",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "AI-Based Image Authenticity and Manipulation Detection System",
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.primary,
                        )
                        Text(
                            text = "Submitted by: Viraj Rathore (BU2023UGCS098) & Riya Sood (BU2023UGCS119)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = "Supervised by: Mr. Adviteeya • Dept. of Computer Science & Engineering, Bahra University, Shimla Hills, Solan (H.P.)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PipelineBlock(
    title: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StreamMiniCard(
    title: String,
    body: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PipelineArrow() {
    Icon(
        imageVector = Icons.Filled.ArrowDownward,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(18.dp),
    )
}

@Composable
private fun MetricTargetRow(label: String, target: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = target,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
