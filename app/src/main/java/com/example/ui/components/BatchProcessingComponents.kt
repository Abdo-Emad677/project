package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.BatchItemStatus
import com.example.model.BatchPendingImage
import com.example.model.BatchProcessingState
import com.example.model.BatchQueueItem
import com.example.model.DoctorEntity
import com.example.model.MAX_BATCH_IMAGES
import com.example.model.Priority
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.ConfirmBgDark
import com.example.ui.theme.ConfirmBgLight
import com.example.ui.theme.ConfirmGreen
import com.example.ui.theme.PriorityHighBgDark
import com.example.ui.theme.PriorityHighBgLight
import com.example.ui.theme.PriorityHighText
import com.example.ui.theme.PriorityLowBgDark
import com.example.ui.theme.PriorityLowBgLight
import com.example.ui.theme.PriorityLowText
import com.example.ui.theme.PriorityMediumBgDark
import com.example.ui.theme.PriorityMediumBgLight
import com.example.ui.theme.PriorityMediumText
import com.example.ui.theme.RejectBgDark
import com.example.ui.theme.RejectBgLight
import com.example.ui.theme.RejectRed
import com.example.ui.theme.SelectedIndicatorBlue
import com.example.ui.theme.XrayStageBg
import java.io.File

@Composable
fun BatchProgressCard(
    batchState: BatchProcessingState,
    selectedStudyId: String?,
    language: AppLanguage,
    isDark: Boolean,
    onSelectStudy: (String) -> Unit,
    onToggleExpanded: () -> Unit,
    onCancelBatch: () -> Unit,
    onRetryFailed: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = { key: String -> TriageStrings.t(language, key) }

    Surface(
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (batchState.isRunning) BrandTeal.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("batch_progress_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandTeal.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (batchState.isRunning) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = if (isDark) BrandMint else BrandTeal,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (batchState.hasRetryable) Icons.Rounded.ErrorOutline else Icons.Rounded.DynamicFeed,
                                contentDescription = null,
                                tint = if (batchState.hasRetryable) PriorityMediumText else if (isDark) BrandMint else BrandTeal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("Batch AI Queue"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        val activeIndex = batchState.items.indexOfFirst { it.status == BatchItemStatus.ANALYZING }
                        val statusSummary = when {
                            batchState.isRunning && activeIndex >= 0 -> {
                                val currentItem = batchState.items[activeIndex]
                                "${t("Analyzing image")} ${activeIndex + 1} ${t("of")} ${batchState.totalCount} · ${currentItem.patientCode}"
                            }
                            batchState.isRunning -> t("Sequential AI processing")
                            else -> {
                                buildString {
                                    append("${batchState.completedCount}/${batchState.totalCount} ${t("analyzed")}")
                                    if (batchState.failedCount > 0) {
                                        append(" · ${batchState.failedCount} ${t("failed")}")
                                    }
                                    if (batchState.cancelledCount > 0) {
                                        append(" · ${batchState.cancelledCount} ${t("Stopped")}")
                                    }
                                }
                            }
                        }
                        Text(
                            text = statusSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (batchState.isRunning) {
                        TextButton(
                            onClick = onCancelBatch,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("batch_cancel_button")
                        ) {
                            Icon(
                                Icons.Rounded.StopCircle,
                                contentDescription = null,
                                tint = RejectRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(t("Cancel batch"), color = RejectRed, style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        if (batchState.hasRetryable) {
                            TextButton(
                                onClick = onRetryFailed,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("batch_retry_failed_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("Retry failed"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("batch_dismiss_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = t("Dismiss"), modifier = Modifier.size(18.dp))
                        }
                    }

                    IconButton(
                        onClick = onToggleExpanded,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("batch_expand_toggle")
                    ) {
                        Icon(
                            imageVector = if (batchState.isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null
                        )
                    }
                }
            }

            // Progress Bar
            LinearProgressIndicator(
                progress = { batchState.progressFraction.coerceIn(0f, 1f) },
                color = if (batchState.failedCount > 0 && !batchState.isRunning) PriorityMediumText else BrandTeal,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            // Expandable Sequential Queue List
            AnimatedVisibility(
                visible = batchState.isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    batchState.items.forEachIndexed { idx, item ->
                        BatchQueueItemRow(
                            index = idx + 1,
                            item = item,
                            selected = item.studyId == selectedStudyId,
                            isDark = isDark,
                            t = t,
                            onClick = { onSelectStudy(item.studyId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchQueueItemRow(
    index: Int,
    item: BatchQueueItem,
    selected: Boolean,
    isDark: Boolean,
    t: (String) -> String,
    onClick: () -> Unit
) {
    val bgColor = when {
        item.status == BatchItemStatus.ANALYZING -> BrandTeal.copy(alpha = 0.11f)
        selected -> SelectedIndicatorBlue.copy(alpha = 0.09f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val borderColor = when {
        item.status == BatchItemStatus.ANALYZING -> BrandTeal.copy(alpha = 0.65f)
        selected -> SelectedIndicatorBlue
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("batch_queue_item_${item.patientCode}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "#$index",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(XrayStageBg)
            ) {
                AsyncImage(
                    model = File(item.imagePath),
                    contentDescription = item.imageName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.patientCode,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val detailText = when (item.status) {
                    BatchItemStatus.QUEUED -> item.imageName
                    BatchItemStatus.ANALYZING -> "${t("Gemini analyzing…")} · ${item.imageName}"
                    BatchItemStatus.COMPLETED -> {
                        val finding = item.finding?.let { t(it) } ?: item.imageName
                        val score = item.score?.let { " · $it%" } ?: ""
                        "$finding$score"
                    }
                    BatchItemStatus.FAILED -> item.errorMessage?.takeIf { it.isNotBlank() } ?: t("AI analysis failed")
                    BatchItemStatus.CANCELLED -> "${t("Stopped")} · ${item.imageName}"
                }
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.status == BatchItemStatus.FAILED) RejectRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            BatchItemStatusChip(item = item, isDark = isDark, t = t)
        }
    }
}

@Composable
private fun BatchItemStatusChip(
    item: BatchQueueItem,
    isDark: Boolean,
    t: (String) -> String
) {
    when (item.status) {
        BatchItemStatus.QUEUED -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.HourglassEmpty, contentDescription = null, modifier = Modifier.size(12.dp))
                    Text(t("Queued"), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        BatchItemStatus.ANALYZING -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = BrandTeal.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = if (isDark) BrandMint else BrandTeal,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = t("Analyzing"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDark) BrandMint else BrandTeal
                    )
                }
            }
        }
        BatchItemStatus.COMPLETED -> {
            val priority = item.priority ?: Priority.Low
            val (bg, fg) = when (priority) {
                Priority.High -> (if (isDark) PriorityHighBgDark else PriorityHighBgLight) to PriorityHighText
                Priority.Medium -> (if (isDark) PriorityMediumBgDark else PriorityMediumBgLight) to PriorityMediumText
                Priority.Low -> (if (isDark) PriorityLowBgDark else PriorityLowBgLight) to PriorityLowText
            }
            Surface(shape = RoundedCornerShape(20.dp), color = bg) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
                    Text(
                        text = t(priority.name),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = fg
                    )
                }
            }
        }
        BatchItemStatus.FAILED -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) RejectBgDark else RejectBgLight
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RejectRed, modifier = Modifier.size(12.dp))
                    Text(t("Failed"), style = MaterialTheme.typography.labelSmall, color = RejectRed)
                }
            }
        }
        BatchItemStatus.CANCELLED -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) ConfirmBgDark.copy(alpha = 0.35f) else Color(0xFFECEFF1)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.PauseCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = t("Stopped"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun BatchUploadStagingDialog(
    language: AppLanguage,
    isDark: Boolean,
    doctors: List<DoctorEntity>,
    selectedDoctorId: String,
    prefixInput: String,
    defaultAgeInput: String,
    pendingImages: List<BatchPendingImage>,
    importing: Boolean,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSelectDoctor: (String) -> Unit,
    onPrefixChange: (String) -> Unit,
    onDefaultAgeChange: (String) -> Unit,
    onPendingCodeChange: (String, String) -> Unit,
    onRemovePending: (String) -> Unit,
    onAddMoreUris: (List<Uri>) -> Unit,
    onStartBatch: () -> Unit
) {
    val t = { key: String -> TriageStrings.t(language, key) }

    val multiPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_BATCH_IMAGES),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onAddMoreUris(uris)
            }
        }
    )

    Dialog(onDismissRequest = { if (!importing && !saving) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("batch_staging_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("Batch upload"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = t("Queue for AI analysis"),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !importing && !saving,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = t("Cancel"))
                    }
                }

                // Doctor selector chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = t("Assign a doctor"),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        doctors.forEach { doc ->
                            val selected = doc.id == selectedDoctorId
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDoctor(doc.id) },
                                label = { Text(doc.name, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandTeal.copy(alpha = 0.16f),
                                    selectedLabelColor = if (isDark) BrandMint else BrandTeal
                                )
                            )
                        }
                    }
                }

                // Optional Prefix + Default Age
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = prefixInput,
                        onValueChange = onPrefixChange,
                        label = { Text(t("Patient code prefix")) },
                        placeholder = { Text(t("e.g. BATCH-10")) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("batch_dialog_prefix_input")
                    )
                    OutlinedTextField(
                        value = defaultAgeInput,
                        onValueChange = onDefaultAgeChange,
                        label = { Text(t("Default age")) },
                        placeholder = { Text(t("Optional")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("batch_dialog_age_input")
                    )
                }

                // Selected X-rays Header + Add more
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${t("Selected X-rays")} (${pendingImages.size}/$MAX_BATCH_IMAGES)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    if (pendingImages.size < MAX_BATCH_IMAGES) {
                        TextButton(
                            onClick = {
                                multiPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !importing && !saving,
                            modifier = Modifier.testTag("batch_dialog_add_more_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t("Add more X-rays"))
                        }
                    }
                }

                if (importing) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BrandTeal.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = BrandTeal, modifier = Modifier.size(18.dp))
                            Text(t("Preparing selected X-rays…"), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (pendingImages.isEmpty() && !importing) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(t("No X-rays selected yet"), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = t("Pick up to 15 chest X-rays at once to queue them for sequential Gemini triage analysis."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    multiPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(t("Select multiple X-rays"))
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pendingImages.forEach { img ->
                            BatchPendingImageRow(
                                item = img,
                                enabled = !saving,
                                t = t,
                                onCodeChange = { onPendingCodeChange(img.id, it) },
                                onRemove = { onRemovePending(img.id) }
                            )
                        }
                    }
                }

                Button(
                    onClick = onStartBatch,
                    enabled = pendingImages.isNotEmpty() && !importing && !saving,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandTeal, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("batch_dialog_start_button")
                ) {
                    if (saving) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(t("Saving study..."))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${t("Queue & analyze all")} (${pendingImages.size})")
                    }
                }
            }
        }
    }
}

@Composable
fun BatchPendingImageRow(
    item: BatchPendingImage,
    enabled: Boolean,
    t: (String) -> String,
    onCodeChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(XrayStageBg)
            ) {
                AsyncImage(
                    model = File(item.localPath),
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = item.patientCode,
                    onValueChange = onCodeChange,
                    singleLine = true,
                    enabled = enabled,
                    label = { Text(t("Patient code"), style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.fillMaxWidth()
                )
                val sizeKb = (item.fileSizeBytes / 1024L).coerceAtLeast(1L)
                Text(
                    text = "${item.displayName} · $sizeKb KB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onRemove,
                enabled = enabled,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = t("Remove"),
                    tint = RejectRed
                )
            }
        }
    }
}
