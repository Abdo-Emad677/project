package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.Priority
import com.example.model.QueueCase
import com.example.model.ReviewDecisionStatus
import com.example.ui.theme.ConfirmBgLight
import com.example.ui.theme.ConfirmGreen
import com.example.ui.theme.ModifyAmber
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
import com.example.ui.theme.RejectBgLight
import com.example.ui.theme.RejectRed
import com.example.ui.theme.SelectedCaseBgDark
import com.example.ui.theme.SelectedCaseBgLight
import com.example.ui.theme.SelectedCaseBorderDark
import com.example.ui.theme.SelectedCaseBorderLight
import com.example.ui.theme.SelectedIndicatorBlue

@Composable
fun PriorityQueueCard(
    language: AppLanguage,
    isDark: Boolean,
    cases: List<QueueCase>,
    selectedStudyId: String?,
    searchQuery: String,
    filterPriority: Priority?,
    showArchivedCases: Boolean = false,
    archivedCount: Int = 0,
    onSearchChange: (String) -> Unit,
    onFilterChange: (Priority?) -> Unit,
    onToggleShowArchived: () -> Unit = {},
    onSelectCase: (String) -> Unit,
    onRefresh: () -> Unit,
    onStartNewStudy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    var showFilterMenu by remember { mutableStateOf(false) }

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
            // Heading
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = t("LIVE WORKLIST"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = t("Priority queue"),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF51AD86))
                    )
                    Text(
                        text = "${cases.size} ${t("study")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Search + Priority Filter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(t("Search by patient ID, name, or finding"), style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("queue_search_input")
                )

                Box {
                    Surface(
                        onClick = { showFilterMenu = true },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("queue_filter_button")
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = t("Filter by priority"),
                                tint = if (filterPriority != null) SelectedIndicatorBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false }
                    ) {
                        Text(
                            text = t("Filter by priority"),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(t("All")) },
                            trailingIcon = { if (filterPriority == null) Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            onClick = { onFilterChange(null); showFilterMenu = false }
                        )
                        Priority.entries.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(t(p.name)) },
                                trailingIcon = { if (filterPriority == p) Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                onClick = { onFilterChange(p); showFilterMenu = false }
                            )
                        }
                    }
                }
            }

            // Queue List
            if (cases.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = t("No studies yet. Tap New Study to add a chest X-ray."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onStartNewStudy) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t("New study"))
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cases.forEach { item ->
                        val selected = item.studyId == selectedStudyId
                        val bgColor = when {
                            selected && isDark -> SelectedCaseBgDark
                            selected -> SelectedCaseBgLight
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val borderColor = when {
                            selected && isDark -> SelectedCaseBorderDark
                            selected -> SelectedCaseBorderLight
                            else -> MaterialTheme.colorScheme.outline
                        }
                        Surface(
                            onClick = { onSelectCase(item.studyId) },
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (item.isArchived) 0.65f else if (item.decision != null) 0.72f else 1f)
                                .testTag("queue_item_${item.patientCode}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(SelectedIndicatorBlue)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (item.patientName.isNotBlank()) {
                                                "${item.patientCode} · ${item.patientName}"
                                            } else {
                                                item.patientCode
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = when (item.decision) {
                                                ReviewDecisionStatus.Confirmed -> ConfirmGreen
                                                ReviewDecisionStatus.Rejected -> RejectRed
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (item.isArchived) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isDark) Color(0xFF28373D) else Color(0xFFE3ECEF)
                                                ) {
                                                    Text(
                                                        text = t("Archived"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isDark) Color(0xFFB3CBD1) else Color(0xFF4B646B),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (item.decision != null) {
                                                DecisionChip(item.decision, t)
                                            } else {
                                                PriorityBadge(item.priority, item.hasAiResult, isDark, t)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    val displayFinding = item.decisionDiagnosis ?: item.finding
                                    val scoreLabel = if (item.hasAiResult) "${item.score}%" else "—"
                                    val timeLabel = item.decisionTime ?: "${item.waitMinutes} ${t("min")}"
                                    Text(
                                        text = "$displayFinding · $scoreLabel · $timeLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = t("AI triage active"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (archivedCount > 0) {
                        Surface(
                            onClick = onToggleShowArchived,
                            shape = RoundedCornerShape(14.dp),
                            color = if (showArchivedCases) BrandTealProxy(isDark) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.testTag("queue_archived_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "$archivedCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onStartNewStudy,
                        modifier = Modifier.testTag("queue_new_study_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(t("New study"), style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("queue_refresh_button")
                    ) {
                        Text(t("Refresh"), style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PriorityBadge(
    priority: Priority,
    hasAiResult: Boolean,
    isDark: Boolean,
    t: (String) -> String
) {
    val (bg, fg) = when (priority) {
        Priority.High -> (if (isDark) PriorityHighBgDark else PriorityHighBgLight) to PriorityHighText
        Priority.Medium -> (if (isDark) PriorityMediumBgDark else PriorityMediumBgLight) to PriorityMediumText
        Priority.Low -> (if (isDark) PriorityLowBgDark else PriorityLowBgLight) to PriorityLowText
    }
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = bg
    ) {
        Text(
            text = if (hasAiResult) t(priority.name) else t("Pending"),
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DecisionChip(
    status: ReviewDecisionStatus,
    t: (String) -> String
) {
    val (bg, fg, icon, label) = when (status) {
        ReviewDecisionStatus.Confirmed -> Quad(ConfirmBgLight, ConfirmGreen, Icons.Rounded.Check, t("Confirmed"))
        ReviewDecisionStatus.Rejected -> Quad(RejectBgLight, RejectRed, Icons.Rounded.Close, t("Rejected"))
        ReviewDecisionStatus.Modified -> Quad(ModifyBgLight, ModifyAmber, Icons.Rounded.Settings, t("Modified"))
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun BrandTealProxy(isDark: Boolean): Color =
    if (isDark) Color(0xFF28373D) else Color(0xFFE3ECEF)
