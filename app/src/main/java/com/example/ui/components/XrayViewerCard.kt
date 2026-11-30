package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomInMap
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.AUTO_ARCHIVE_AGE_MILLIS
import com.example.model.BatchItemStatus
import com.example.model.ImageDetails
import com.example.model.ReviewDecisionStatus
import com.example.model.SavedAnalysis
import com.example.model.SuspiciousRegion
import com.example.ui.theme.AiBorderDark
import com.example.ui.theme.AiBorderLight
import com.example.ui.theme.AiSurfaceDark
import com.example.ui.theme.AiSurfaceLight
import com.example.ui.theme.AiTextDark
import com.example.ui.theme.AiTextLight
import com.example.ui.theme.ConfirmBgDark
import com.example.ui.theme.ConfirmBgLight
import com.example.ui.theme.ConfirmBorder
import com.example.ui.theme.ConfirmGreen
import com.example.ui.theme.KpiAmberSoft
import com.example.ui.theme.ModifyAmber
import com.example.ui.theme.ModifyBgDark
import com.example.ui.theme.ModifyBgLight
import com.example.ui.theme.ModifyBorder
import com.example.ui.theme.PriorityMediumText
import com.example.ui.theme.RegionOverlayFill
import com.example.ui.theme.RegionOverlayStroke
import com.example.ui.theme.RejectBgDark
import com.example.ui.theme.RejectBgLight
import com.example.ui.theme.RejectBorder
import com.example.ui.theme.RejectRed
import com.example.ui.theme.SelectedIndicatorBlue
import com.example.ui.theme.XrayStageBg
import com.example.ui.viewmodel.TriageUiState
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun XrayViewerCard(
    uiState: TriageUiState,
    onToggleHeatmap: (Boolean) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onZoomDelta: (Int) -> Unit,
    onResetZoom: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onContrastChange: (Int) -> Unit,
    onResetControls: () -> Unit,
    onClearOverlay: () -> Unit,
    onConfirm: () -> Unit,
    onReject: () -> Unit,
    onOpenModify: () -> Unit,
    onUndoDecision: () -> Unit,
    onExportReport: () -> Unit,
    onLookupGuidelines: () -> Unit,
    onRetryAnalysis: () -> Unit = {},
    onToggleArchiveStudy: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val language = uiState.language
    val t = { key: String -> TriageStrings.t(language, key) }
    val study = uiState.currentStudy
    val isCurrentArchived = study != null && (
        study.isArchived ||
            (study.archivedAtMillis == null && (uiState.nowMillis - study.createdAtMillis) > AUTO_ARCHIVE_AGE_MILLIS)
        )
    val aiResult = uiState.aiResult
    val decisionStatus = study?.let { ReviewDecisionStatus.fromDb(it.status) }
    var showMoreMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Case Heading
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = t("CASE REVIEW"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = t("● LIVE"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF53A989)
                        )
                    }
                    val patientCodeLabel = study?.patientCode ?: t("Current study")
                    val patientNameLabel = uiState.currentPatient?.patientName?.trim().orEmpty()
                    val caseTitle = if (patientNameLabel.isNotBlank()) {
                        "$patientCodeLabel · $patientNameLabel · ${t("Chest PA")}"
                    } else {
                        "$patientCodeLabel · ${t("Chest PA")}"
                    }
                    Text(
                        text = caseTitle,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("case_more_menu_button")
                        ) {
                            Icon(Icons.Rounded.MoreHoriz, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(t("Reset image controls")) },
                                onClick = { showMoreMenu = false; onResetControls() }
                            )
                            DropdownMenuItem(
                                text = { Text(t("Clear AI overlay")) },
                                onClick = { showMoreMenu = false; onClearOverlay() }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (uiState.exportingPdf) t("Preparing PDF…")
                                        else t("Export PDF report")
                                    )
                                },
                                enabled = aiResult != null && !uiState.aiLoading && !uiState.exportingPdf,
                                onClick = { showMoreMenu = false; onExportReport() }
                            )
                            if (study != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isCurrentArchived) t("Restore to active")
                                            else t("Archive case")
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onToggleArchiveStudy(!isCurrentArchived)
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        Checkbox(
                            checked = uiState.showHeatmap,
                            onCheckedChange = onToggleHeatmap,
                            colors = CheckboxDefaults.colors(checkedColor = SelectedIndicatorBlue),
                            modifier = Modifier.testTag("suspected_regions_checkbox")
                        )
                        Text(
                            text = t("Suspected regions"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Viewer Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Image,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = t("Gemini · approximate regions"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { onZoomDelta(-10) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("zoom_out_button")
                    ) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "${uiState.zoomPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = { onZoomDelta(10) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("zoom_in_button")
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onResetZoom,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("zoom_reset_button")
                    ) {
                        Icon(Icons.Rounded.ZoomInMap, contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                }
            }

            // Archived Study Banner (when viewing a >90 day auto-archived or manually archived case)
            if (isCurrentArchived) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (uiState.isDark) Color(0xFF233238) else Color(0xFFE7EFF1),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("archived_case_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("Auto-archived (>90 days)"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = t("Cases older than 90 days are automatically archived to keep active triage focused."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { onToggleArchiveStudy(false) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("restore_archived_study_button")
                        ) {
                            Text(t("Restore to active"))
                        }
                    }
                }
            }

            // Interactive X-ray Stage with Brightness/Contrast ColorMatrix + Overlay
            XrayStage(
                imagePath = uiState.viewedImage?.imagePath,
                imageName = uiState.viewedImage?.name ?: "",
                zoomPercent = uiState.zoomPercent,
                brightnessPercent = uiState.brightnessPercent,
                contrastPercent = uiState.contrastPercent,
                showHeatmap = uiState.showHeatmap,
                regionOpacity = uiState.regionOpacity,
                regions = aiResult?.validatedRegions().orEmpty()
            )

            // Image details summary for additional images
            uiState.viewedImage?.details?.let { details ->
                ImageDetailsSummaryCard(details = details, isDark = uiState.isDark, t = t)
            }

            // Brightness, Contrast, Region Opacity Sliders
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SliderControlRow(
                    icon = Icons.Rounded.Contrast,
                    label = t("Brightness"),
                    valueText = "${uiState.brightnessPercent}%",
                    value = uiState.brightnessPercent.toFloat(),
                    range = 70f..140f,
                    enabled = true,
                    accentColor = SelectedIndicatorBlue,
                    onValueChange = { onBrightnessChange(it.toInt()) }
                )
                SliderControlRow(
                    icon = Icons.Rounded.Speed,
                    label = t("Contrast"),
                    valueText = "${uiState.contrastPercent}%",
                    value = uiState.contrastPercent.toFloat(),
                    range = 70f..140f,
                    enabled = true,
                    accentColor = SelectedIndicatorBlue,
                    onValueChange = { onContrastChange(it.toInt()) }
                )
                SliderControlRow(
                    icon = Icons.Rounded.AutoAwesome,
                    label = t("Region opacity"),
                    valueText = "${(uiState.regionOpacity * 100).toInt()}%",
                    value = uiState.regionOpacity * 100f,
                    range = 0f..100f,
                    enabled = uiState.showHeatmap,
                    accentColor = Color(0xFFBE7161),
                    onValueChange = { onOpacityChange(it / 100f) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            // Differential findings probability bars + region legend
            if (aiResult != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    aiResult.findings.forEachIndexed { idx, item ->
                        val barColor = when (idx) {
                            0 -> Color(0xFFDF534E)
                            1 -> Color(0xFFC58A28)
                            else -> Color(0xFF8E9DA0)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.finding, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text("${item.probability}%", style = MaterialTheme.typography.titleMedium)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((item.probability.coerceIn(0, 100)) / 100f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }

                    Text(
                        text = t("Gemini confidence estimates, not confirmed diagnostic probabilities. Regions are approximate and require radiologist review."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val regions = aiResult.validatedRegions()
                    if (regions.isEmpty()) {
                        Text(
                            text = t("Gemini did not identify a suspicious region to display."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            regions.forEachIndexed { idx, region ->
                                Text(
                                    text = "${idx + 1}. ${region.label} — ${region.location}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Decision Banner
            AnimatedVisibility(visible = decisionStatus != null && study != null) {
                if (decisionStatus != null && study != null) {
                    DecisionBanner(
                        status = decisionStatus,
                        diagnosis = study.decisionDiagnosis ?: study.finding,
                        time = study.decisionTime ?: "",
                        note = study.decisionNote ?: "",
                        isDark = uiState.isDark,
                        t = t,
                        onUndo = onUndoDecision
                    )
                }
            }

            // Action Buttons (Confirm, Reject, Modify, Report)
            val actionsEnabled = decisionStatus == null && aiResult != null && !uiState.aiLoading
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onConfirm,
                    enabled = actionsEnabled,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ConfirmBorder.copy(alpha = if (actionsEnabled) 1f else 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ConfirmGreen),
                    modifier = Modifier.height(48.dp).testTag("confirm_case_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t("Confirm"))
                }

                OutlinedButton(
                    onClick = onReject,
                    enabled = actionsEnabled,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RejectBorder.copy(alpha = if (actionsEnabled) 1f else 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RejectRed),
                    modifier = Modifier.height(48.dp).testTag("reject_case_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t("Reject"))
                }

                OutlinedButton(
                    onClick = onOpenModify,
                    enabled = actionsEnabled,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.height(48.dp).testTag("modify_case_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t("Modify"))
                }

                OutlinedButton(
                    onClick = onExportReport,
                    enabled = aiResult != null && !uiState.aiLoading && !uiState.exportingPdf,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.height(48.dp).testTag("export_report_button")
                ) {
                    if (uiState.exportingPdf) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("Preparing PDF…"))
                    } else {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("Export PDF"))
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }

            val batchPosition = if (study != null && uiState.batchState.isRunning) {
                uiState.batchState.items.indexOfFirst {
                    it.studyId == study.id && it.status == BatchItemStatus.QUEUED
                }
            } else {
                -1
            }

            // AI Loading State (Skeleton when awaiting first result, compact banner when refreshing)
            if (uiState.aiLoading && aiResult == null) {
                AiAnalysisSkeletonCard(isDark = uiState.isDark, t = t)
            } else if (batchPosition >= 0 && aiResult == null && uiState.aiError.isBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (uiState.isDark) AiSurfaceDark else AiSurfaceLight,
                    border = BorderStroke(1.dp, if (uiState.isDark) AiBorderDark else AiBorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_queued_viewer_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassEmpty,
                            contentDescription = null,
                            tint = if (uiState.isDark) AiTextDark else AiTextLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${t("Queued")} · ${t("Sequential AI processing")} (${batchPosition + 1}/${uiState.batchState.totalCount})",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.isDark) AiTextDark else AiTextLight
                        )
                    }
                }
            } else if (uiState.aiLoading) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (uiState.isDark) AiSurfaceDark else AiSurfaceLight,
                    border = BorderStroke(1.dp, if (uiState.isDark) AiBorderDark else AiBorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text(
                            text = t("Gemini is analyzing the X-ray and writing the report…"),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.isDark) AiTextDark else AiTextLight
                        )
                    }
                }
            }

            // Prominent AI Error Banner with Diagnostics & Retry
            if (!uiState.aiLoading && uiState.aiError.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = if (uiState.isDark) RejectBgDark else RejectBgLight,
                    border = BorderStroke(1.dp, RejectBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_error_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = RejectRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = t("AI analysis failed"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = RejectRed
                                )
                                Text(
                                    text = uiState.aiError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (uiState.isDark) Color(0xFFF3B7B5) else Color(0xFF7D2322)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onRetryAnalysis,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, RejectBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RejectRed),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("retry_ai_analysis_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t("Retry analysis"))
                        }
                    }
                }
            }

            // AI Report Card + Google Search Clinical Guidelines Lookup
            if (aiResult != null) {
                AiReportCard(
                    analysis = aiResult,
                    language = language,
                    isDark = uiState.isDark,
                    t = t
                )

                OutlinedButton(
                    onClick = onLookupGuidelines,
                    enabled = !uiState.guidelineLoading && !uiState.aiLoading,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("search_guidelines_button")
                ) {
                    if (uiState.guidelineLoading) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(t("Searching Google for clinical guidelines…"))
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (uiState.guidelineResult != null) t("Refresh guidelines")
                            else t("Search clinical guidelines")
                        )
                    }
                }

                if (uiState.guidelineError.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (uiState.isDark) RejectBgDark else RejectBgLight,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RejectRed, modifier = Modifier.size(16.dp))
                            Text(uiState.guidelineError, style = MaterialTheme.typography.bodySmall, color = RejectRed)
                        }
                    }
                }

                uiState.guidelineResult?.let { guideline ->
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = if (uiState.isDark) AiSurfaceDark else AiSurfaceLight,
                        border = BorderStroke(1.dp, if (uiState.isDark) AiBorderDark else AiBorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = if (uiState.isDark) AiTextDark else AiTextLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = t("Up-to-date Clinical Guidelines (Google Search)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (uiState.isDark) AiTextDark else AiTextLight
                                )
                            }
                            Text(
                                text = guideline.summaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (uiState.isDark) AiTextDark else AiTextLight
                            )
                            GroundingSection(
                                grounding = guideline.grounding,
                                language = language,
                                isDark = uiState.isDark
                            )
                        }
                    }
                }
            }

            // Disclaimer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = t("AI assists the review. The final diagnosis is the doctor's decision."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun XrayStage(
    imagePath: String?,
    imageName: String,
    zoomPercent: Int,
    brightnessPercent: Int,
    contrastPercent: Int,
    showHeatmap: Boolean,
    regionOpacity: Float,
    regions: List<SuspiciousRegion>
) {
    val textMeasurer = rememberTextMeasurer()
    val colorFilter = remember(brightnessPercent, contrastPercent) {
        val c = contrastPercent / 100f
        val bOffset = (brightnessPercent - 100) * 2.55f
        val t = (1f - c) * 128f + bOffset
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(XrayStageBg),
        contentAlignment = Alignment.Center
    ) {
        if (imagePath.isNullOrBlank()) {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(48.dp)
            )
        } else {
            val scale = zoomPercent / 100f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                AsyncImage(
                    model = File(imagePath),
                    contentDescription = "Chest X-ray $imageName",
                    contentScale = ContentScale.Fit,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize()
                )

                if (showHeatmap && regions.isNotEmpty() && regionOpacity > 0f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRegionsOverlay(
                            regions = regions,
                            opacity = regionOpacity,
                            textMeasurer = textMeasurer
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRegionsOverlay(
    regions: List<SuspiciousRegion>,
    opacity: Float,
    textMeasurer: TextMeasurer
) {
    regions.forEachIndexed { idx, r ->
        val left = (r.x / 1000f) * size.width
        val top = (r.y / 1000f) * size.height
        val w = (r.width / 1000f) * size.width
        val h = (r.height / 1000f) * size.height
        drawRect(
            color = RegionOverlayFill.copy(alpha = 0.16f * opacity),
            topLeft = Offset(left, top),
            size = Size(w, h)
        )
        drawRect(
            color = RegionOverlayStroke.copy(alpha = opacity),
            topLeft = Offset(left, top),
            size = Size(w, h),
            style = Stroke(width = 2.5.dp.toPx())
        )
        val badgeText = "${idx + 1}"
        val textLayout = textMeasurer.measure(
            text = badgeText,
            style = TextStyle(
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        )
        val badgeSize = 20.dp.toPx()
        val badgeTop = (top - badgeSize - 2.dp.toPx()).coerceAtLeast(4f)
        drawCircle(
            color = RegionOverlayStroke.copy(alpha = opacity),
            radius = badgeSize / 2f,
            center = Offset(left + badgeSize / 2f, badgeTop + badgeSize / 2f)
        )
        drawText(
            textLayoutResult = textLayout,
            topLeft = Offset(
                left + (badgeSize - textLayout.size.width) / 2f,
                badgeTop + (badgeSize - textLayout.size.height) / 2f
            )
        )
    }
}

@Composable
private fun SliderControlRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    accentColor: Color,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor
            ),
            modifier = Modifier.height(30.dp)
        )
    }
}

@Composable
private fun ImageDetailsSummaryCard(
    details: ImageDetails,
    isDark: Boolean,
    t: (String) -> String
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (isDark) AiSurfaceDark else Color(0xFFF7FBFB),
        border = BorderStroke(1.dp, if (isDark) AiBorderDark else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(details.patientCode, style = MaterialTheme.typography.titleMedium)
                Text("${t("Age")}: ${details.age}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(t(details.sex.label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (details.takenOn.isNotBlank()) {
                    Text(details.takenOn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (details.notes.isNotBlank()) {
                Text(details.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DecisionBanner(
    status: ReviewDecisionStatus,
    diagnosis: String,
    time: String,
    note: String,
    isDark: Boolean,
    t: (String) -> String,
    onUndo: () -> Unit
) {
    val (bg, border, fg, icon, title) = when (status) {
        ReviewDecisionStatus.Confirmed -> DecisionColors(
            if (isDark) ConfirmBgDark else ConfirmBgLight,
            ConfirmBorder,
            if (isDark) Color(0xFF8FE6A8) else ConfirmGreen,
            Icons.Rounded.Check,
            t("Case confirmed")
        )
        ReviewDecisionStatus.Rejected -> DecisionColors(
            if (isDark) RejectBgDark else RejectBgLight,
            RejectBorder,
            if (isDark) Color(0xFFF0A5A3) else RejectRed,
            Icons.Rounded.Close,
            t("Case rejected")
        )
        ReviewDecisionStatus.Modified -> DecisionColors(
            if (isDark) ModifyBgDark else ModifyBgLight,
            ModifyBorder,
            if (isDark) Color(0xFFF0D680) else ModifyAmber,
            Icons.Rounded.Settings,
            t("Diagnosis modified")
        )
    }

    Surface(
        shape = RoundedCornerShape(11.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = fg)
                val subtitle = buildString {
                    append(t(diagnosis))
                    if (time.isNotBlank()) append(" · $time")
                    if (note.isNotBlank()) append(" · $note")
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.85f))
            }
            TextButton(
                onClick = onUndo,
                modifier = Modifier.testTag("undo_decision_button")
            ) {
                Text(t("Undo"), color = fg)
            }
        }
    }
}

private data class DecisionColors(
    val bg: Color,
    val border: Color,
    val fg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String
)

@Composable
private fun AiReportCard(
    analysis: SavedAnalysis,
    language: AppLanguage,
    isDark: Boolean,
    t: (String) -> String
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (isDark) AiSurfaceDark else AiSurfaceLight,
        border = BorderStroke(1.dp, if (isDark) AiBorderDark else AiBorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isDark) AiTextDark else AiTextLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = t("AI pre-screening"),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDark) AiTextDark else AiTextLight
                    )
                }
                Text(
                    text = "${analysis.provider} · ${analysis.model}",
                    style = MaterialTheme.typography.bodySmall,
                    color = (if (isDark) AiTextDark else AiTextLight).copy(alpha = 0.78f)
                )
            }

            if (analysis.isSamplePlaceholder) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = KpiAmberSoft.copy(alpha = if (isDark) 0.2f else 0.9f),
                    border = BorderStroke(1.dp, PriorityMediumText.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFF0D680) else PriorityMediumText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                if (language == AppLanguage.AR) R.string.sample_ai_notice_ar else R.string.sample_ai_notice_en
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) Color(0xFFF0D680) else PriorityMediumText
                        )
                    }
                }
            }

            Text(
                text = analysis.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDark) AiTextDark else AiTextLight
            )

            val trimmedReport = analysis.report.trim()
            if (trimmedReport.isNotBlank() && trimmedReport != analysis.summary.trim()) {
                Text(
                    text = t("Gemini report"),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDark) AiTextDark else AiTextLight,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Text(
                    text = trimmedReport,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDark) AiTextDark else AiTextLight
                )
            }

            Text(
                text = analysis.limitations,
                style = MaterialTheme.typography.bodySmall,
                color = (if (isDark) AiTextDark else AiTextLight).copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun AiAnalysisSkeletonCard(
    isDark: Boolean,
    t: (String) -> String
) {
    val transition = rememberInfiniteTransition(label = "ai_skeleton_shimmer")
    val shimmerX by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val baseColor = if (isDark) Color(0xFF233238) else Color(0xFFDDE8EB)
    val highlightColor = if (isDark) Color(0xFF31474F) else Color(0xFFF2F7F8)
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(shimmerX, 0f),
        end = Offset(shimmerX + 360f, 180f)
    )

    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (isDark) AiSurfaceDark else AiSurfaceLight,
        border = BorderStroke(1.dp, if (isDark) AiBorderDark else AiBorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_analysis_skeleton")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Text(
                        text = t("Analyzing chest X-ray…"),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDark) AiTextDark else AiTextLight
                    )
                }
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush)
                )
            }

            // Confidence bar skeleton
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerBrush)
                    )
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerBrush)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(shimmerBrush)
                )
            }

            // Concise summary skeleton lines
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush)
                )
            }
        }
    }
}
