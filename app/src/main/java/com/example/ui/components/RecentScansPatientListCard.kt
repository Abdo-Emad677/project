package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.MAX_BATCH_IMAGES
import com.example.model.Priority
import com.example.model.RecentPatientScanSummary
import com.example.model.ReviewDecisionStatus
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.ConfirmBgDark
import com.example.ui.theme.ConfirmBgLight
import com.example.ui.theme.ConfirmGreen
import com.example.ui.theme.ModifyAmber
import com.example.ui.theme.ModifyBgDark
import com.example.ui.theme.ModifyBgLight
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
import com.example.ui.theme.SelectedCaseBgDark
import com.example.ui.theme.SelectedCaseBgLight
import com.example.ui.theme.SelectedCaseBorderDark
import com.example.ui.theme.SelectedCaseBorderLight
import com.example.ui.theme.SelectedIndicatorBlue
import com.example.ui.theme.XrayStageBg
import java.io.File

private enum class CaseReviewFilter { ALL, AWAITING_REVIEW, REVIEWED, ARCHIVED_ONLY }
private enum class PatientDashboardViewMode { CARDS, LIST }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecentScansPatientListCard(
    language: AppLanguage,
    isDark: Boolean,
    scans: List<RecentPatientScanSummary>,
    selectedStudyId: String?,
    searchQuery: String,
    showArchivedCases: Boolean,
    archivedCount: Int,
    nowMillis: Long,
    onSearchChange: (String) -> Unit,
    onToggleShowArchived: () -> Unit,
    onSelectScan: (String) -> Unit,
    onStartNewStudy: () -> Unit,
    onPickBatchImages: (List<Uri>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_BATCH_IMAGES)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onPickBatchImages(uris)
        }
    }
    var selectedPriorityFilter by remember { mutableStateOf<Priority?>(null) }
    var selectedReviewFilter by remember { mutableStateOf(CaseReviewFilter.ALL) }
    var viewMode by remember { mutableStateOf(PatientDashboardViewMode.CARDS) }

    val effectiveReviewFilter = if (!showArchivedCases && selectedReviewFilter == CaseReviewFilter.ARCHIVED_ONLY) {
        CaseReviewFilter.ALL
    } else {
        selectedReviewFilter
    }

    val highCount = remember(scans) { scans.count { it.priority == Priority.High } }
    val mediumCount = remember(scans) { scans.count { it.priority == Priority.Medium } }
    val lowCount = remember(scans) { scans.count { it.priority == Priority.Low } }
    val awaitingCount = remember(scans) { scans.count { it.decision == null } }

    val visibleScans = remember(scans, selectedPriorityFilter, effectiveReviewFilter, searchQuery) {
        val q = searchQuery.trim()
        scans.filter { scan ->
            val matchesPriority = selectedPriorityFilter == null || scan.priority == selectedPriorityFilter
            val matchesReview = when (effectiveReviewFilter) {
                CaseReviewFilter.ALL -> true
                CaseReviewFilter.AWAITING_REVIEW -> scan.decision == null
                CaseReviewFilter.REVIEWED -> scan.decision != null
                CaseReviewFilter.ARCHIVED_ONLY -> scan.isArchived
            }
            val matchesQuery = q.isEmpty() ||
                scan.patientCode.contains(q, ignoreCase = true) ||
                scan.patientName.contains(q, ignoreCase = true) ||
                scan.finding.contains(q, ignoreCase = true) ||
                (scan.decisionDiagnosis?.contains(q, ignoreCase = true) == true) ||
                scan.doctorName.contains(q, ignoreCase = true)
            matchesPriority && matchesReview && matchesQuery
        }
    }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedPriorityFilter != null ||
        effectiveReviewFilter != CaseReviewFilter.ALL

    Surface(
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recent_patient_list_card")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Batch X-rays & New Case buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("PATIENT MANAGEMENT"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = t("Recent cases & triage"),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "${visibleScans.size}/${scans.size} ${t("cases")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onStartNewStudy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = BrandTeal.copy(alpha = 0.14f),
                            contentColor = if (isDark) BrandMint else BrandTeal
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("patient_mgmt_new_case_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(t("New case"), style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = {
                            multiPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BrandTeal.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("patient_mgmt_batch_upload_button")
                    ) {
                        Icon(
                            Icons.Rounded.DynamicFeed,
                            contentDescription = null,
                            tint = if (isDark) BrandMint else BrandTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = t("Batch X-rays"),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isDark) BrandMint else BrandTeal
                        )
                    }
                }
            }

            // Triage Priority Status Indicator Summary Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TriageStatusTile(
                    label = t("All"),
                    count = scans.size,
                    indicatorColor = if (isDark) BrandMint else BrandTeal,
                    containerColor = BrandTeal.copy(alpha = 0.10f),
                    selected = selectedPriorityFilter == null,
                    onClick = { selectedPriorityFilter = null },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("patient_list_filter_all")
                )
                TriageStatusTile(
                    label = t("High"),
                    count = highCount,
                    indicatorColor = PriorityHighText,
                    containerColor = if (isDark) PriorityHighBgDark else PriorityHighBgLight,
                    selected = selectedPriorityFilter == Priority.High,
                    onClick = {
                        selectedPriorityFilter =
                            if (selectedPriorityFilter == Priority.High) null else Priority.High
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("patient_list_filter_high")
                )
                TriageStatusTile(
                    label = t("Medium"),
                    count = mediumCount,
                    indicatorColor = PriorityMediumText,
                    containerColor = if (isDark) PriorityMediumBgDark else PriorityMediumBgLight,
                    selected = selectedPriorityFilter == Priority.Medium,
                    onClick = {
                        selectedPriorityFilter =
                            if (selectedPriorityFilter == Priority.Medium) null else Priority.Medium
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("patient_list_filter_medium")
                )
                TriageStatusTile(
                    label = t("Low"),
                    count = lowCount,
                    indicatorColor = PriorityLowText,
                    containerColor = if (isDark) PriorityLowBgDark else PriorityLowBgLight,
                    selected = selectedPriorityFilter == Priority.Low,
                    onClick = {
                        selectedPriorityFilter =
                            if (selectedPriorityFilter == Priority.Low) null else Priority.Low
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("patient_list_filter_low")
                )
            }

            // Search by Patient ID / Name + View Mode Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = t("Search by patient ID or name…"),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("patient_mgmt_clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = t("Clear search"),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("patient_mgmt_search_input")
                )

                Surface(
                    onClick = {
                        viewMode = if (viewMode == PatientDashboardViewMode.CARDS) {
                            PatientDashboardViewMode.LIST
                        } else {
                            PatientDashboardViewMode.CARDS
                        }
                    },
                    shape = RoundedCornerShape(11.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("patient_mgmt_view_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (viewMode == PatientDashboardViewMode.CARDS) {
                                Icons.Rounded.ViewAgenda
                            } else {
                                Icons.Rounded.ViewCarousel
                            },
                            contentDescription = t("View mode"),
                            tint = if (isDark) BrandMint else BrandTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (viewMode == PatientDashboardViewMode.CARDS) t("List") else t("Cards"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Review Status Filter Chips + Auto-Archive (>90d) Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = effectiveReviewFilter == CaseReviewFilter.ALL,
                    onClick = { selectedReviewFilter = CaseReviewFilter.ALL },
                    label = { Text("${t("All")} (${scans.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandTeal.copy(alpha = 0.14f),
                        selectedLabelColor = if (isDark) BrandMint else BrandTeal
                    ),
                    modifier = Modifier.testTag("patient_review_filter_all")
                )
                FilterChip(
                    selected = effectiveReviewFilter == CaseReviewFilter.AWAITING_REVIEW,
                    onClick = {
                        selectedReviewFilter =
                            if (effectiveReviewFilter == CaseReviewFilter.AWAITING_REVIEW) CaseReviewFilter.ALL
                            else CaseReviewFilter.AWAITING_REVIEW
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.HourglassEmpty, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    label = { Text("${t("Awaiting review")} ($awaitingCount)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SelectedIndicatorBlue.copy(alpha = 0.14f),
                        selectedLabelColor = SelectedIndicatorBlue,
                        selectedLeadingIconColor = SelectedIndicatorBlue
                    ),
                    modifier = Modifier.testTag("patient_review_filter_awaiting")
                )
                FilterChip(
                    selected = effectiveReviewFilter == CaseReviewFilter.REVIEWED,
                    onClick = {
                        selectedReviewFilter =
                            if (effectiveReviewFilter == CaseReviewFilter.REVIEWED) CaseReviewFilter.ALL
                            else CaseReviewFilter.REVIEWED
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    label = { Text("${t("Reviewed")} (${scans.size - awaitingCount})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ConfirmBgLight,
                        selectedLabelColor = ConfirmGreen,
                        selectedLeadingIconColor = ConfirmGreen
                    ),
                    modifier = Modifier.testTag("patient_review_filter_reviewed")
                )

                FilterChip(
                    selected = showArchivedCases,
                    onClick = {
                        if (showArchivedCases && selectedReviewFilter == CaseReviewFilter.ARCHIVED_ONLY) {
                            selectedReviewFilter = CaseReviewFilter.ALL
                        }
                        onToggleShowArchived()
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                    label = { Text("${t("Show archived")} ($archivedCount)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (isDark) Color(0xFF28373D) else Color(0xFFE5EEF0),
                        selectedLabelColor = if (isDark) Color(0xFFC8DCE0) else Color(0xFF334C52),
                        selectedLeadingIconColor = if (isDark) Color(0xFFC8DCE0) else Color(0xFF334C52)
                    ),
                    modifier = Modifier.testTag("patient_mgmt_archived_toggle")
                )

                if (showArchivedCases && archivedCount > 0) {
                    FilterChip(
                        selected = effectiveReviewFilter == CaseReviewFilter.ARCHIVED_ONLY,
                        onClick = {
                            selectedReviewFilter =
                                if (effectiveReviewFilter == CaseReviewFilter.ARCHIVED_ONLY) CaseReviewFilter.ALL
                                else CaseReviewFilter.ARCHIVED_ONLY
                        },
                        label = { Text("${t("Archived only")} ($archivedCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandTeal.copy(alpha = 0.16f),
                            selectedLabelColor = if (isDark) BrandMint else BrandTeal
                        ),
                        modifier = Modifier.testTag("patient_review_filter_archived_only")
                    )
                }
            }

            if (visibleScans.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (scans.isEmpty() && archivedCount > 0 && !showArchivedCases) {
                                Icons.Rounded.Inventory2
                            } else {
                                Icons.Rounded.MonitorHeart
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = when {
                                scans.isEmpty() && archivedCount > 0 && !showArchivedCases ->
                                    t("All cases are archived (>90 days)")
                                scans.isEmpty() ->
                                    t("No studies yet. Tap New Study to add a chest X-ray.")
                                else ->
                                    t("No cases match your search")
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (scans.isEmpty() && archivedCount > 0 && !showArchivedCases) {
                            Text(
                                text = t("Toggle Show archived to inspect historical cases or start a new study."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onToggleShowArchived,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("${t("Show archived")} ($archivedCount)")
                                }
                                TextButton(
                                    onClick = onStartNewStudy,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(t("New study"))
                                }
                            }
                        } else if (scans.isNotEmpty()) {
                            Text(
                                text = t("Try a different patient ID, name, or clear active triage filters."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (scans.isEmpty() && archivedCount == 0) {
                            TextButton(
                                onClick = onStartNewStudy,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("New study"))
                            }
                        } else if (hasActiveFilters) {
                            OutlinedButton(
                                onClick = {
                                    selectedPriorityFilter = null
                                    selectedReviewFilter = CaseReviewFilter.ALL
                                    onSearchChange("")
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("patient_mgmt_clear_filters_button")
                            ) {
                                Text(t("Clear filters"))
                            }
                        }
                    }
                }
            } else if (viewMode == PatientDashboardViewMode.CARDS) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(visibleScans, key = { it.studyId }) { scan ->
                        PatientScanSummaryCard(
                            scan = scan,
                            selected = scan.studyId == selectedStudyId,
                            isDark = isDark,
                            nowMillis = nowMillis,
                            t = t,
                            onClick = { onSelectScan(scan.studyId) }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    visibleScans.forEach { scan ->
                        PatientCaseListRow(
                            scan = scan,
                            selected = scan.studyId == selectedStudyId,
                            isDark = isDark,
                            nowMillis = nowMillis,
                            t = t,
                            onClick = { onSelectScan(scan.studyId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TriageStatusTile(
    label: String,
    count: Int,
    indicatorColor: Color,
    containerColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) containerColor else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) indicatorColor else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(indicatorColor)
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) indicatorColor else MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) indicatorColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PatientScanSummaryCard(
    scan: RecentPatientScanSummary,
    selected: Boolean,
    isDark: Boolean,
    nowMillis: Long,
    t: (String) -> String,
    onClick: () -> Unit
) {
    val (badgeBg, priorityColor) = priorityPalette(scan.priority, scan.hasAiResult, isDark)
    val cardBg = when {
        selected && isDark -> SelectedCaseBgDark
        selected -> SelectedCaseBgLight
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val borderColor = when {
        selected && isDark -> SelectedCaseBorderDark
        selected -> SelectedCaseBorderLight
        else -> MaterialTheme.colorScheme.outline
    }
    val priorityIcon = when {
        !scan.hasAiResult -> Icons.Rounded.Schedule
        scan.priority == Priority.High -> Icons.Rounded.WarningAmber
        scan.priority == Priority.Medium -> Icons.Rounded.Schedule
        else -> Icons.Rounded.CheckCircleOutline
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .width(296.dp)
            .alpha(if (scan.isArchived) 0.85f else 1f)
            .minimumInteractiveComponentSize()
            .testTag("patient_scan_card_${scan.patientCode}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top triage priority indicator bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(priorityColor)
            )

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Row: X-ray thumbnail + Patient ID / Name + Active/Archived badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(XrayStageBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (scan.imagePath.isNotBlank()) {
                            AsyncImage(
                                model = File(scan.imagePath),
                                contentDescription = "${scan.patientCode} ${scan.imageName}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = scan.patientCode,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selected) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SelectedIndicatorBlue.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = t("Active"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SelectedIndicatorBlue,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (scan.isArchived) {
                                ArchivedBadge(isDark = isDark, t = t)
                            }
                        }

                        if (scan.patientName.isNotBlank()) {
                            Text(
                                text = scan.patientName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val demo = buildString {
                            scan.age?.let { append("$it ${t("y")}") }
                            if (scan.age != null) append(" · ")
                            append(t(scan.sex.label))
                            append(" · ")
                            append(formatRelativeTime(scan.createdAtMillis, nowMillis, t))
                        }
                        Text(
                            text = demo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Triage Priority Indicator Pill + Confidence Score
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = badgeBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = priorityIcon,
                                contentDescription = null,
                                tint = priorityColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (scan.hasAiResult) t(scan.priority.name) else t("Pending"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = priorityColor
                            )
                        }
                    }

                    if (scan.hasAiResult) {
                        Text(
                            text = "${scan.score}%",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Primary finding & short clinical summary
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val primaryFinding = scan.decisionDiagnosis ?: scan.finding
                    Text(
                        text = t(primaryFinding),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = scan.aiSummary?.takeIf { it.isNotBlank() }
                            ?: t("Gemini is analyzing the X-ray and writing the report…"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                // Footer: Assigned Doctor + Review status or wait target
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(BrandTeal.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = scan.doctorInitials,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDark) BrandMint else BrandTeal
                            )
                        }
                        Text(
                            text = scan.doctorName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    val decision = scan.decision
                    if (decision != null) {
                        ScanDecisionPill(decision = decision, isDark = isDark, t = t)
                    } else if (scan.hasAiResult) {
                        Text(
                            text = "${scan.waitMinutes} ${t("min")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientCaseListRow(
    scan: RecentPatientScanSummary,
    selected: Boolean,
    isDark: Boolean,
    nowMillis: Long,
    t: (String) -> String,
    onClick: () -> Unit
) {
    val (badgeBg, priorityColor) = priorityPalette(scan.priority, scan.hasAiResult, isDark)
    val rowBg = when {
        selected && isDark -> SelectedCaseBgDark
        selected -> SelectedCaseBgLight
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val borderColor = when {
        selected && isDark -> SelectedCaseBorderDark
        selected -> SelectedCaseBorderLight
        else -> MaterialTheme.colorScheme.outline
    }
    val priorityIcon = when {
        !scan.hasAiResult -> Icons.Rounded.Schedule
        scan.priority == Priority.High -> Icons.Rounded.WarningAmber
        scan.priority == Priority.Medium -> Icons.Rounded.Schedule
        else -> Icons.Rounded.CheckCircleOutline
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = rowBg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (scan.isArchived) 0.85f else 1f)
            .minimumInteractiveComponentSize()
            .testTag("patient_case_row_${scan.patientCode}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Vertical Triage Priority Indicator Bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(priorityColor)
            )

            // Thumbnail
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(XrayStageBg),
                contentAlignment = Alignment.Center
            ) {
                if (scan.imagePath.isNotBlank()) {
                    AsyncImage(
                        model = File(scan.imagePath),
                        contentDescription = "${scan.patientCode} ${scan.imageName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Patient ID + Name + Finding + Metadata
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (scan.patientName.isNotBlank()) {
                            "${scan.patientCode} · ${scan.patientName}"
                        } else {
                            scan.patientCode
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (selected) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SelectedIndicatorBlue.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = t("Active"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SelectedIndicatorBlue,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (scan.isArchived) {
                        ArchivedBadge(isDark = isDark, t = t)
                    }
                }

                val primaryFinding = scan.decisionDiagnosis ?: scan.finding
                val scorePart = if (scan.hasAiResult) " (${scan.score}%)" else ""
                val timePart = formatRelativeTime(scan.createdAtMillis, nowMillis, t)
                Text(
                    text = "${t(primaryFinding)}$scorePart · $timePart · ${scan.doctorName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Trailing Triage Priority + Decision Badges
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = badgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = priorityIcon,
                            contentDescription = null,
                            tint = priorityColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (scan.hasAiResult) t(scan.priority.name) else t("Pending"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = priorityColor
                        )
                    }
                }

                val decision = scan.decision
                if (decision != null) {
                    ScanDecisionPill(decision = decision, isDark = isDark, t = t)
                } else {
                    Text(
                        text = t("Awaiting review"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun priorityPalette(
    priority: Priority,
    hasAiResult: Boolean,
    isDark: Boolean
): Pair<Color, Color> {
    if (!hasAiResult) {
        return (if (isDark) Color(0xFF233238) else Color(0xFFE7EFF1)) to
            (if (isDark) Color(0xFF9EB3B8) else Color(0xFF5D7278))
    }
    return when (priority) {
        Priority.High -> (if (isDark) PriorityHighBgDark else PriorityHighBgLight) to PriorityHighText
        Priority.Medium -> (if (isDark) PriorityMediumBgDark else PriorityMediumBgLight) to PriorityMediumText
        Priority.Low -> (if (isDark) PriorityLowBgDark else PriorityLowBgLight) to PriorityLowText
    }
}

@Composable
private fun ScanDecisionPill(
    decision: ReviewDecisionStatus,
    isDark: Boolean,
    t: (String) -> String
) {
    val (bg, fg, icon, label) = when (decision) {
        ReviewDecisionStatus.Confirmed -> TriplePlus(
            if (isDark) ConfirmBgDark else ConfirmBgLight,
            ConfirmGreen,
            Icons.Rounded.Check,
            t("Confirmed")
        )
        ReviewDecisionStatus.Rejected -> TriplePlus(
            if (isDark) RejectBgDark else RejectBgLight,
            RejectRed,
            Icons.Rounded.Close,
            t("Rejected")
        )
        ReviewDecisionStatus.Modified -> TriplePlus(
            if (isDark) ModifyBgDark else ModifyBgLight,
            ModifyAmber,
            Icons.Rounded.Settings,
            t("Modified")
        )
    }
    Surface(shape = RoundedCornerShape(16.dp), color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(11.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}

private fun formatRelativeTime(
    createdAtMillis: Long,
    nowMillis: Long,
    t: (String) -> String
): String {
    val diffMinutes = ((nowMillis - createdAtMillis) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMinutes < 1L -> t("Just now")
        diffMinutes < 60L -> "$diffMinutes ${t("m ago")}"
        diffMinutes < 1440L -> "${diffMinutes / 60L} ${t("h ago")}"
        else -> "${diffMinutes / 1440L} ${t("d ago")}"
    }
}

private data class TriplePlus<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun ArchivedBadge(
    isDark: Boolean,
    t: (String) -> String
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isDark) Color(0xFF28373D) else Color(0xFFE3ECEF)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Inventory2,
                contentDescription = null,
                tint = if (isDark) Color(0xFFB3CBD1) else Color(0xFF4B646B),
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = t("Archived"),
                style = MaterialTheme.typography.labelSmall,
                color = if (isDark) Color(0xFFB3CBD1) else Color(0xFF4B646B)
            )
        }
    }
}
