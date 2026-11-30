package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.DoctorEntity
import com.example.model.MAX_BATCH_IMAGES
import com.example.model.PatientHistory
import com.example.model.Sex
import com.example.ui.components.BatchPendingImageRow
import com.example.ui.components.PatientHistoryFormFields
import com.example.ui.theme.BrandCoralDark
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.KpiBlue
import com.example.ui.theme.PriorityLowText
import com.example.ui.theme.RejectBgLight
import com.example.ui.theme.RejectRed
import com.example.ui.viewmodel.TriageUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntakeScreen(
    uiState: TriageUiState,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectDoctor: (String) -> Unit,
    onPatientCodeChange: (String) -> Unit,
    onPatientNameChange: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onSexChange: (Sex) -> Unit,
    onNotesChange: (String) -> Unit,
    onHistoryChange: (PatientHistory) -> Unit,
    onPickImage: (Uri) -> Unit,
    onSaveAndBegin: () -> Unit,
    onSetBatchMode: (Boolean) -> Unit = {},
    onPickBatchImages: (List<Uri>) -> Unit = {},
    onBatchItemCodeChange: (String, String) -> Unit = { _, _ -> },
    onRemoveBatchItem: (String) -> Unit = {},
    onClearBatchItems: () -> Unit = {},
    onSaveBatchAndAnalyze: () -> Unit = {}
) {
    val language = uiState.language
    val t = { key: String -> TriageStrings.t(language, key) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) onPickImage(uri) }
    )

    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_BATCH_IMAGES),
        onResult = { uris -> if (uris.isNotEmpty()) onPickBatchImages(uris) }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("intake_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("Back"))
                    Spacer(Modifier.width(4.dp))
                    Text(t("Back"))
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BrandTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonitorHeart,
                            contentDescription = null,
                            tint = BrandMint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) { append("Triage") }
                            withStyle(SpanStyle(color = BrandCoralDark)) { append("Ray") }
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                TextButton(
                    onClick = onToggleLanguage,
                    modifier = Modifier.testTag("intake_language_button")
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (language == AppLanguage.AR) "English" else "العربية")
                }
            }
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Intro Section
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${t("NEW CASE INTAKE")} · 01 / 01",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = buildAnnotatedString {
                            append(t("Start a focused"))
                            append("\n")
                            withStyle(SpanStyle(color = BrandCoralDark)) { append(t("review.")) }
                        },
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = t("Choose the reviewing doctor, add an anonymized patient code, and upload the chest X-ray to begin AI-assisted triage."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Color(0xFFE4F3EE),
                        border = BorderStroke(1.dp, Color(0xFF70B5A2).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = null,
                                tint = Color(0xFF3E7A74),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${t("Use an anonymized patient code only.")}\n${t("Do not enter names or identifying details.")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF315C5B)
                            )
                        }
                    }
                }

                // Main Form Card
                Surface(
                    shape = RoundedCornerShape(17.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        // Mode Toggle: Single X-ray vs Batch Upload
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IntakeModeChip(
                                selected = !uiState.intakeBatchMode,
                                label = t("Single X-ray"),
                                icon = Icons.Rounded.CloudUpload,
                                isDark = uiState.isDark,
                                onClick = { onSetBatchMode(false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("intake_mode_single")
                            )
                            IntakeModeChip(
                                selected = uiState.intakeBatchMode,
                                label = t("Batch upload (Multiple)"),
                                icon = Icons.Rounded.DynamicFeed,
                                isDark = uiState.isDark,
                                onClick = { onSetBatchMode(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("intake_mode_batch")
                            )
                        }

                        // 01 Assign a doctor
                        SectionHeading("01", t("Assign a doctor"), t("Select by specialty"))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.doctors.forEach { doctor ->
                                DoctorOptionCard(
                                    doctor = doctor,
                                    selected = doctor.id == uiState.selectedDoctorId,
                                    onClick = { onSelectDoctor(doctor.id) }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        // 02 Patient details
                        SectionHeading("02", t("Patient details"), t("Patient ID, name & demographics"))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.patientCodeInput,
                                onValueChange = onPatientCodeChange,
                                label = {
                                    Text(
                                        if (uiState.intakeBatchMode) "${t("Patient code prefix")} (${t("Optional")})"
                                        else t("Patient code")
                                    )
                                },
                                placeholder = {
                                    Text(if (uiState.intakeBatchMode) t("e.g. BATCH-10") else t("e.g. P-0413"))
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("intake_patient_code_input")
                            )
                            OutlinedTextField(
                                value = uiState.ageInput,
                                onValueChange = onAgeChange,
                                label = {
                                    Text(
                                        if (uiState.intakeBatchMode) "${t("Default age")} (${t("Optional")})"
                                        else t("Age")
                                    )
                                },
                                placeholder = { Text(t("Years")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(0.75f)
                                    .testTag("intake_age_input")
                            )
                        }

                        if (!uiState.intakeBatchMode) {
                            OutlinedTextField(
                                value = uiState.patientNameInput,
                                onValueChange = onPatientNameChange,
                                label = { Text("${t("Patient name")} (${t("Optional")})") },
                                placeholder = { Text(t("e.g. Nadia Mansour")) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("intake_patient_name_input")
                            )
                        }

                        var sexExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = sexExpanded,
                            onExpandedChange = { sexExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = t(uiState.sexInput.label),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(t("Gender")) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sexExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .testTag("intake_sex_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = sexExpanded,
                                onDismissRequest = { sexExpanded = false }
                            ) {
                                Sex.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(t(option.label)) },
                                        onClick = {
                                            onSexChange(option)
                                            sexExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        // 03 Patient History
                        SectionHeading("03", t("Patient history"), t("Symptoms, risk factors & prior history"))
                        PatientHistoryFormFields(
                            history = uiState.intakeHistory,
                            language = language,
                            isDark = uiState.isDark,
                            onHistoryChange = onHistoryChange
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        // 04 Upload chest X-ray(s) (Zero-permission Photo Picker)
                        SectionHeading(
                            number = "04",
                            title = if (uiState.intakeBatchMode) t("Select multiple X-rays") else t("Upload chest X-ray"),
                            subtitle = if (uiState.intakeBatchMode) {
                                t("Pick up to 15 chest X-rays at once to queue them for sequential Gemini triage analysis.")
                            } else {
                                t("PNG, JPG, WebP · max 20 MB")
                            }
                        )

                        if (uiState.intakeBatchMode) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF5FBFA))
                                        .border(
                                            width = 1.dp,
                                            color = Color(0xFF9FC3C4),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable(enabled = !uiState.batchImportLoading && !uiState.intakeSaving) {
                                            multiPhotoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .padding(18.dp)
                                        .testTag("intake_batch_upload_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (uiState.batchImportLoading) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(strokeWidth = 2.dp, color = BrandTeal, modifier = Modifier.size(20.dp))
                                            Text(t("Preparing selected X-rays…"), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF20585A))
                                        }
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                                contentDescription = null,
                                                tint = Color(0xFF4C9997),
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Text(
                                                text = if (uiState.batchPendingImages.isEmpty()) t("Select multiple X-rays") else t("Add more X-rays"),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color(0xFF3E696C)
                                            )
                                            Text(
                                                text = "${uiState.batchPendingImages.size}/$MAX_BATCH_IMAGES · ${t("PNG, JPG, WebP · max 20 MB")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF7D9092)
                                            )
                                        }
                                    }
                                }

                                if (uiState.batchPendingImages.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${t("Selected X-rays")} (${uiState.batchPendingImages.size}/$MAX_BATCH_IMAGES)",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        TextButton(
                                            onClick = onClearBatchItems,
                                            enabled = !uiState.intakeSaving
                                        ) {
                                            Text(t("Clear all"), color = RejectRed)
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        uiState.batchPendingImages.forEach { pending ->
                                            BatchPendingImageRow(
                                                item = pending,
                                                enabled = !uiState.intakeSaving,
                                                t = t,
                                                onCodeChange = { onBatchItemCodeChange(pending.id, it) },
                                                onRemove = { onRemoveBatchItem(pending.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            val hasFile = uiState.intakeImagePath.isNotBlank()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (hasFile) Color(0xFFEAF7F3) else Color(0xFFF5FBFA))
                                    .border(
                                        width = 1.dp,
                                        color = if (hasFile) Color(0xFF62A99D) else Color(0xFF9FC3C4),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .padding(18.dp)
                                    .testTag("intake_upload_xray_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (hasFile) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        AsyncImage(
                                            model = File(uiState.intakeImagePath),
                                            contentDescription = uiState.intakeImageName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = uiState.intakeImageName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color(0xFF20585A)
                                            )
                                            val sizeMb = String.format("%.2f", uiState.intakeImageSizeBytes / (1024f * 1024f))
                                            Text(
                                                text = "$sizeMb MB · ${t("Pending")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF4C696C)
                                            )
                                        }
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = PriorityLowText)
                                    }
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudUpload,
                                            contentDescription = null,
                                            tint = Color(0xFF4C9997),
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Text(
                                            text = t("Drop an image here or browse"),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color(0xFF3E696C)
                                        )
                                        Text(
                                            text = t("The image will be stored with this study"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF7D9092)
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.intakeError.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = RejectBgLight,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RejectRed, modifier = Modifier.size(18.dp))
                                    Text(uiState.intakeError, style = MaterialTheme.typography.bodySmall, color = RejectRed)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (uiState.intakeBatchMode) onSaveBatchAndAnalyze() else onSaveAndBegin()
                            },
                            enabled = !uiState.intakeSaving && (!uiState.intakeBatchMode || (!uiState.batchImportLoading && uiState.batchPendingImages.isNotEmpty())),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandTeal,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_begin_review_button")
                        ) {
                            if (uiState.intakeSaving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(t("Saving study..."))
                            } else {
                                Text(
                                    if (uiState.intakeBatchMode) {
                                        "${t("Queue & analyze all")} (${uiState.batchPendingImages.size})"
                                    } else {
                                        t("Save & begin review")
                                    }
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntakeModeChip(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) BrandTeal.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) BrandTeal else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) (if (isDark) BrandMint else BrandTeal) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) (if (isDark) BrandMint else BrandTeal) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionHeading(number: String, title: String, subtitle: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Text(
            text = number,
            style = MaterialTheme.typography.labelLarge,
            color = KpiBlue,
            modifier = Modifier.padding(top = 2.dp)
        )
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DoctorOptionCard(
    doctor: DoctorEntity,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color(0xFFEAF5F4) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) Color(0xFF76B9B1) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doctor_option_${doctor.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD8EEEB)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = doctor.initials,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF387A7B)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doctor.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) Color(0xFF1F3B40) else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = doctor.specialty,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) Color(0xFF536B6F) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF48A083),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
