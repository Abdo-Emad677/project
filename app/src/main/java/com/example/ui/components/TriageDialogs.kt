package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.i18n.AppLanguage
import com.example.i18n.TriageStrings
import com.example.model.IMAGE_NOTES_MAX
import com.example.model.IMAGE_TITLE_MAX
import com.example.model.ImageDetails
import com.example.model.Sex
import com.example.model.validateImageDetails
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.RejectBgLight
import com.example.ui.theme.RejectRed
import com.example.ui.viewmodel.PendingPickedImage
import java.io.File

private val DIAGNOSIS_OPTIONS = listOf(
    "Pneumothorax",
    "Pneumonia",
    "Effusion",
    "Cardiomegaly",
    "Atelectasis",
    "Normal"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModifyDiagnosisDialog(
    language: AppLanguage,
    selectedDiagnosis: String,
    notes: String,
    onDiagnosisChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    var expanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(t("DOCTOR REVIEW"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(t("Modify diagnosis"), style = MaterialTheme.typography.headlineMedium)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = t("Cancel"))
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = t(selectedDiagnosis),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(t("Final diagnosis")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("modify_diagnosis_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DIAGNOSIS_OPTIONS.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(t(option)) },
                                onClick = {
                                    onDiagnosisChange(option)
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotesChange,
                    label = { Text(t("Notes")) },
                    placeholder = { Text(t("Add a short clinical note for the record...")) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("modify_notes_input")
                )

                Button(
                    onClick = onSave,
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandTeal, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("modify_save_button")
                ) {
                    Text(t("Save decision"))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageDetailsDialog(
    language: AppLanguage,
    pendingImage: PendingPickedImage,
    saving: Boolean,
    onCancel: () -> Unit,
    onSave: (ImageDetails) -> Unit
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    var details by remember { mutableStateOf(ImageDetails()) }
    var error by remember { mutableStateOf("") }
    var sexExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { if (!saving) onCancel() }) {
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
                        Text(t("NEW IMAGE"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(t("Image details"), style = MaterialTheme.typography.headlineMedium)
                    }
                    IconButton(onClick = onCancel, enabled = !saving) {
                        Icon(Icons.Rounded.Close, contentDescription = t("Cancel"))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = File(pendingImage.localPath),
                            contentDescription = pendingImage.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pendingImage.displayName, style = MaterialTheme.typography.titleMedium)
                            val sizeMb = String.format("%.2f", pendingImage.fileSizeBytes / (1024f * 1024f))
                            Text("$sizeMb MB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                OutlinedTextField(
                    value = details.patientCode,
                    onValueChange = { if (it.length <= IMAGE_TITLE_MAX) { details = details.copy(patientCode = it); error = "" } },
                    label = { Text(t("Patient code")) },
                    placeholder = { Text(t("e.g. P-0413")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_details_patient_code")
                )

                OutlinedTextField(
                    value = details.age,
                    onValueChange = { details = details.copy(age = it); error = "" },
                    label = { Text(t("Age")) },
                    placeholder = { Text(t("Years")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_details_age")
                )

                ExposedDropdownMenuBox(
                    expanded = sexExpanded,
                    onExpandedChange = { sexExpanded = it }
                ) {
                    OutlinedTextField(
                        value = t(details.sex.label),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(t("Sex")) },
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
                                    details = details.copy(sex = option)
                                    sexExpanded = false
                                    error = ""
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = details.takenOn,
                    onValueChange = { details = details.copy(takenOn = it); error = "" },
                    label = { Text("${t("Date")} (${t("Optional")})") },
                    placeholder = { Text("YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_details_date")
                )

                OutlinedTextField(
                    value = details.notes,
                    onValueChange = { if (it.length <= IMAGE_NOTES_MAX) { details = details.copy(notes = it); error = "" } },
                    label = { Text("${t("Notes")} (${t("Optional")})") },
                    placeholder = { Text(t("Add a short note for the reviewing doctor...")) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_details_notes")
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

                Button(
                    onClick = {
                        val problem = validateImageDetails(details)
                        if (problem != null) {
                            error = t(problem)
                        } else {
                            onSave(details)
                        }
                    },
                    enabled = !saving,
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandTeal, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("image_details_save_button")
                ) {
                    if (saving) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(t("Saving image..."))
                    } else {
                        Text(t("Save image & analyze"))
                    }
                }
            }
        }
    }
}

@Composable
fun PdfExportOptionsDialog(
    pdfFile: File,
    patientCode: String,
    finding: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSharePdf: (File) -> Unit,
    onPrintPdf: (File) -> Unit,
    onSavePdf: (File) -> Unit
) {
    val t = { key: String -> TriageStrings.t(language, key) }
    val sizeKb = ((pdfFile.length() + 1023L) / 1024L).coerceAtLeast(1L)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pdf_export_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("Export PDF"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = t("PDF report ready"),
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = t("Cancel"))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BrandTeal.copy(alpha = 0.12f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = BrandTeal,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = pdfFile.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$patientCode · ${t(finding)} · $sizeKb KB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Button(
                    onClick = { onSharePdf(pdfFile) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandTeal, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_pdf_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t("Share PDF"))
                }

                OutlinedButton(
                    onClick = { onPrintPdf(pdfFile) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("print_pdf_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t("Print / Save as PDF"))
                }

                OutlinedButton(
                    onClick = { onSavePdf(pdfFile) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_pdf_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t("Save PDF to device"))
                }
            }
        }
    }
}

