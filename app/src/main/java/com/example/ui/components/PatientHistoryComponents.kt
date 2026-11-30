package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.PatientEntity
import com.example.model.PatientHistory
import com.example.model.Sex
import com.example.model.SmokingStatus
import com.example.model.SymptomDuration
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.PriorityHighBgDark
import com.example.ui.theme.PriorityHighBgLight
import com.example.ui.theme.PriorityHighText
import com.example.ui.theme.RejectBgLight
import com.example.ui.theme.RejectRed
import com.example.ui.theme.SelectedIndicatorBlue

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PatientHistoryFormFields(
    history: PatientHistory,
    language: AppLanguage,
    isDark: Boolean,
    onHistoryChange: (PatientHistory) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    var durationExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Chief Complaint / Symptoms
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = t("Chief complaint / Symptoms"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PatientHistory.SYMPTOM_OPTIONS.forEach { symptom ->
                    val selected = symptom in history.symptoms
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) {
                                history.symptoms - symptom
                            } else {
                                history.symptoms + symptom
                            }
                            onHistoryChange(history.copy(symptoms = next))
                        },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(t(symptom)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandTeal.copy(alpha = 0.16f),
                            selectedLabelColor = if (isDark) BrandMint else BrandTeal,
                            selectedLeadingIconColor = if (isDark) BrandMint else BrandTeal
                        ),
                        modifier = Modifier.testTag("history_symptom_${symptom.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        // Symptom Duration Dropdown
        ExposedDropdownMenuBox(
            expanded = durationExpanded,
            onExpandedChange = { durationExpanded = it }
        ) {
            OutlinedTextField(
                value = t(history.symptomDuration.ifBlank { SymptomDuration.Unspecified.label }),
                onValueChange = {},
                readOnly = true,
                label = { Text(t("Symptom duration")) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = durationExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .testTag("history_duration_dropdown")
            )
            ExposedDropdownMenu(
                expanded = durationExpanded,
                onDismissRequest = { durationExpanded = false }
            ) {
                SymptomDuration.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(t(option.label)) },
                        onClick = {
                            onHistoryChange(history.copy(symptomDuration = option.label))
                            durationExpanded = false
                        }
                    )
                }
            }
        }

        // Smoking Status
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = t("Smoking status"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmokingStatus.entries.forEach { status ->
                    val selected = history.smokingStatus == status.label
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onHistoryChange(history.copy(smokingStatus = status.label))
                        },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(t(status.label)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SelectedIndicatorBlue.copy(alpha = 0.16f),
                            selectedLabelColor = SelectedIndicatorBlue,
                            selectedLeadingIconColor = SelectedIndicatorBlue
                        ),
                        modifier = Modifier.testTag("history_smoking_${status.name.lowercase()}")
                    )
                }
            }
        }

        // Chronic Conditions
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = t("Chronic conditions"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PatientHistory.CHRONIC_CONDITION_OPTIONS.forEach { condition ->
                    val selected = condition in history.chronicConditions
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) {
                                history.chronicConditions - condition
                            } else {
                                history.chronicConditions + condition
                            }
                            onHistoryChange(history.copy(chronicConditions = next))
                        },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(t(condition)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandTeal.copy(alpha = 0.16f),
                            selectedLabelColor = if (isDark) BrandMint else BrandTeal,
                            selectedLeadingIconColor = if (isDark) BrandMint else BrandTeal
                        ),
                        modifier = Modifier.testTag("history_condition_${condition.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        // Prior Surgeries / TB History
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = t("Prior surgeries / TB history"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PatientHistory.PRIOR_HISTORY_OPTIONS.forEach { item ->
                    val selected = item in history.priorSurgeriesOrTb
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) {
                                history.priorSurgeriesOrTb - item
                            } else {
                                history.priorSurgeriesOrTb + item
                            }
                            onHistoryChange(history.copy(priorSurgeriesOrTb = next))
                        },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(t(item)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (isDark) PriorityHighBgDark else PriorityHighBgLight,
                            selectedLabelColor = PriorityHighText,
                            selectedLeadingIconColor = PriorityHighText
                        ),
                        modifier = Modifier.testTag("history_prior_${item.lowercase().replace(" ", "_")}")
                    )
                }
            }

            OutlinedTextField(
                value = history.priorHistoryDetails,
                onValueChange = { onHistoryChange(history.copy(priorHistoryDetails = it)) },
                label = { Text("${t("Prior surgery or TB details")} (${t("Optional")})") },
                placeholder = { Text(t("e.g. Right thoracotomy (2019), completed TB regimen")) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_prior_details_input")
            )
        }

        // Clinical Notes
        OutlinedTextField(
            value = history.clinicalNotes,
            onValueChange = { onHistoryChange(history.copy(clinicalNotes = it)) },
            label = { Text("${t("Clinical notes")} (${t("Optional")})") },
            placeholder = { Text(t("Add relevant clinical context, vitals, or exam findings...")) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_clinical_notes_input")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientClinicalHistoryCard(
    patient: PatientEntity?,
    history: PatientHistory,
    language: AppLanguage,
    isDark: Boolean,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (patient == null) return

    val t = { key: String -> TriageStrings.t(language, key) }
    var expanded by remember(patient.id) { mutableStateOf(history.hasAnyClinicalData()) }
    val sex = Sex.fromLabel(patient.sex)

    Surface(
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("patient_clinical_history_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(BrandTeal.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MedicalInformation,
                            contentDescription = null,
                            tint = if (isDark) BrandMint else BrandTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildString {
                                append(t("PATIENT CLINICAL HISTORY"))
                                if (patient.patientName.isNotBlank()) {
                                    append(" · ${patient.patientName}")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = t("Patient Clinical History"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val demoLabel = buildString {
                                if (patient.age >= 0) {
                                    append("${patient.age} ${t("y")}")
                                }
                                if (sex != Sex.PreferNotToSay) {
                                    if (isNotEmpty()) append(" · ")
                                    append(t(sex.label))
                                }
                            }
                            if (demoLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = demoLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_patient_history_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(t("Edit"))
                    }
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_patient_history_button")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) t("Collapse clinical history") else t("Expand clinical history")
                        )
                    }
                }
            }

            if (!expanded) {
                val preview = buildSummaryPreview(history, t)
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))

                    if (!history.hasAnyClinicalData()) {
                        Text(
                            text = t("No clinical history recorded yet — tap Edit to add symptoms or risk factors."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        if (history.symptoms.isNotEmpty() ||
                            (history.symptomDuration.isNotBlank() && history.symptomDuration != SymptomDuration.Unspecified.label)
                        ) {
                            HistorySectionRow(
                                label = t("Chief complaint / Symptoms"),
                                trailing = history.symptomDuration
                                    .takeIf { it.isNotBlank() && it != SymptomDuration.Unspecified.label }
                                    ?.let { "${t("Duration")}: ${t(it)}" }
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    history.symptoms.forEach { symptom ->
                                        HistoryTagChip(
                                            text = t(symptom),
                                            bgColor = BrandTeal.copy(alpha = 0.13f),
                                            fgColor = if (isDark) BrandMint else BrandTeal
                                        )
                                    }
                                }
                            }
                        }

                        val hasSmoking = history.smokingStatus.isNotBlank() && history.smokingStatus != SmokingStatus.Unknown.label
                        if (hasSmoking || history.chronicConditions.isNotEmpty()) {
                            HistorySectionRow(label = t("Risk factors")) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (hasSmoking) {
                                        HistoryTagChip(
                                            text = "${t("Smoking status")}: ${t(history.smokingStatus)}",
                                            bgColor = SelectedIndicatorBlue.copy(alpha = 0.14f),
                                            fgColor = SelectedIndicatorBlue
                                        )
                                    }
                                    history.chronicConditions.forEach { cond ->
                                        HistoryTagChip(
                                            text = t(cond),
                                            bgColor = MaterialTheme.colorScheme.surfaceVariant,
                                            fgColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (history.priorSurgeriesOrTb.isNotEmpty() || history.priorHistoryDetails.isNotBlank()) {
                            HistorySectionRow(label = t("Prior surgeries / TB history")) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (history.priorSurgeriesOrTb.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            history.priorSurgeriesOrTb.forEach { prior ->
                                                HistoryTagChip(
                                                    text = t(prior),
                                                    bgColor = if (isDark) PriorityHighBgDark else PriorityHighBgLight,
                                                    fgColor = PriorityHighText
                                                )
                                            }
                                        }
                                    }
                                    if (history.priorHistoryDetails.isNotBlank()) {
                                        Text(
                                            text = history.priorHistoryDetails,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (history.clinicalNotes.isNotBlank()) {
                            HistorySectionRow(label = t("Clinical notes")) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = history.clinicalNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySectionRow(
    label: String,
    trailing: String? = null,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!trailing.isNullOrBlank()) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        content()
    }
}

@Composable
private fun HistoryTagChip(
    text: String,
    bgColor: Color,
    fgColor: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fgColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun buildSummaryPreview(
    history: PatientHistory,
    t: (String) -> String
): String {
    if (!history.hasAnyClinicalData()) {
        return t("No clinical history recorded yet — tap Edit to add symptoms or risk factors.")
    }
    val parts = mutableListOf<String>()
    if (history.symptoms.isNotEmpty()) {
        val sym = history.symptoms.joinToString(", ") { t(it) }
        val dur = history.symptomDuration
            .takeIf { it.isNotBlank() && it != SymptomDuration.Unspecified.label }
            ?.let { " (${t(it)})" }
            ?: ""
        parts.add("$sym$dur")
    }
    if (history.smokingStatus.isNotBlank() && history.smokingStatus != SmokingStatus.Unknown.label) {
        parts.add(t(history.smokingStatus))
    }
    if (history.chronicConditions.isNotEmpty()) {
        parts.add(history.chronicConditions.joinToString(", ") { t(it) })
    }
    if (history.priorSurgeriesOrTb.isNotEmpty()) {
        parts.add(history.priorSurgeriesOrTb.joinToString(", ") { t(it) })
    }
    if (parts.isEmpty() && history.clinicalNotes.isNotBlank()) {
        parts.add(history.clinicalNotes)
    }
    return parts.joinToString(" · ")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientHistoryEditDialog(
    patient: PatientEntity,
    initialHistory: PatientHistory,
    language: AppLanguage,
    isDark: Boolean,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (patientName: String, age: Int, sex: Sex, history: PatientHistory, reanalyze: Boolean) -> Unit
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    var patientNameInput by remember(patient.id) { mutableStateOf(patient.patientName) }
    var ageInput by remember(patient.id) {
        mutableStateOf(if (patient.age >= 0) patient.age.toString() else "")
    }
    var sexInput by remember(patient.id) { mutableStateOf(Sex.fromLabel(patient.sex)) }
    var history by remember(patient.id) { mutableStateOf(initialHistory) }
    var sexExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!saving) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = patient.patientCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = t("Edit patient history"),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    IconButton(onClick = onDismiss, enabled = !saving) {
                        Icon(Icons.Rounded.Close, contentDescription = t("Cancel"))
                    }
                }

                OutlinedTextField(
                    value = patientNameInput,
                    onValueChange = { patientNameInput = it; error = "" },
                    label = { Text("${t("Patient name")} (${t("Optional")})") },
                    placeholder = { Text(t("e.g. Nadia Mansour")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_dialog_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = ageInput,
                        onValueChange = { ageInput = it; error = "" },
                        label = { Text(t("Age")) },
                        placeholder = { Text(t("Years")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(0.75f)
                            .testTag("history_dialog_age_input")
                    )

                    ExposedDropdownMenuBox(
                        expanded = sexExpanded,
                        onExpandedChange = { sexExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = t(sexInput.label),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(t("Gender")) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sexExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = sexExpanded,
                            onDismissRequest = { sexExpanded = false }
                        ) {
                            Sex.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(t(option.label)) },
                                    onClick = {
                                        sexInput = option
                                        sexExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                PatientHistoryFormFields(
                    history = history,
                    language = language,
                    isDark = isDark,
                    onHistoryChange = { history = it }
                )

                if (error.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RejectBgLight,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RejectRed, modifier = Modifier.size(16.dp))
                            Text(error, style = MaterialTheme.typography.bodySmall, color = RejectRed)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val trimmedAge = ageInput.trim()
                            val ageInt = if (trimmedAge.isEmpty()) -1 else trimmedAge.toIntOrNull()
                            if (ageInt == null || (ageInt != -1 && (ageInt < 0 || ageInt > 130))) {
                                error = t("Enter an age between 0 and 130.")
                            } else {
                                onSave(patientNameInput.trim(), ageInt, sexInput, history, true)
                            }
                        },
                        enabled = !saving,
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandTeal, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("history_dialog_save_reanalyze_button")
                    ) {
                        if (saving) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(t("Save & re-analyze"))
                    }

                    OutlinedButton(
                        onClick = {
                            val trimmedAge = ageInput.trim()
                            val ageInt = if (trimmedAge.isEmpty()) -1 else trimmedAge.toIntOrNull()
                            if (ageInt == null || (ageInt != -1 && (ageInt < 0 || ageInt > 130))) {
                                error = t("Enter an age between 0 and 130.")
                            } else {
                                onSave(patientNameInput.trim(), ageInt, sexInput, history, false)
                            }
                        },
                        enabled = !saving,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("history_dialog_save_button")
                    ) {
                        Text(t("Save history"))
                    }
                }
            }
        }
    }
}
