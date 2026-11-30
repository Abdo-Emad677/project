package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.report.PdfPrintHelper
import com.example.i18n.TriageStrings
import com.example.ui.components.AdditionalImagesCard
import com.example.ui.components.BatchProgressCard
import com.example.ui.components.BatchUploadStagingDialog
import com.example.ui.components.DashboardTopBar
import com.example.ui.components.ImageDetailsDialog
import com.example.ui.components.KpiRow
import com.example.ui.components.ModifyDiagnosisDialog
import com.example.ui.components.PatientClinicalHistoryCard
import com.example.ui.components.PatientHistoryEditDialog
import com.example.ui.components.PdfExportOptionsDialog
import com.example.ui.components.PriorityQueueCard
import com.example.ui.components.RecentScansPatientListCard
import com.example.ui.components.XrayViewerCard
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandTeal
import com.example.ui.viewmodel.ToastTone
import com.example.ui.viewmodel.TriageUiState
import com.example.ui.viewmodel.TriageViewModel

@Composable
fun DashboardScreen(
    uiState: TriageUiState,
    viewModel: TriageViewModel,
    onBack: () -> Unit,
    onStartNewStudy: () -> Unit,
    onOpenChat: () -> Unit
) {
    val context = LocalContext.current
    val t = { key: String -> TriageStrings.t(uiState.language, key) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destinationUri ->
        if (destinationUri != null) {
            viewModel.saveExportedPdfToUri(destinationUri)
        }
    }

    val handleExportReport: () -> Unit = {
        viewModel.exportPdfReport()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 840.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    DashboardTopBar(
                        language = uiState.language,
                        isDark = uiState.isDark,
                        criticalCount = uiState.criticalCount,
                        queueCases = uiState.queueCases,
                        isWideLayout = isWide,
                        onBack = onBack,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onToggleDark = viewModel::toggleDarkMode,
                        onStartNewStudy = onStartNewStudy,
                        onProfileClick = viewModel::showComingSoonProfile,
                        onSelectCase = viewModel::selectStudy,
                        onOpenChat = onOpenChat
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 14.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 1280.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (uiState.batchState.items.isNotEmpty()) {
                                BatchProgressCard(
                                    batchState = uiState.batchState,
                                    selectedStudyId = uiState.currentStudy?.id,
                                    language = uiState.language,
                                    isDark = uiState.isDark,
                                    onSelectStudy = viewModel::selectStudy,
                                    onToggleExpanded = viewModel::toggleBatchCardExpanded,
                                    onCancelBatch = viewModel::cancelBatchProcessing,
                                    onRetryFailed = viewModel::retryFailedBatchItems,
                                    onDismiss = viewModel::dismissBatchSummary
                                )
                            }

                            RecentScansPatientListCard(
                                language = uiState.language,
                                isDark = uiState.isDark,
                                scans = uiState.recentPatientScans,
                                selectedStudyId = uiState.currentStudy?.id,
                                searchQuery = uiState.patientSearchQuery,
                                showArchivedCases = uiState.showArchivedCases,
                                archivedCount = uiState.archivedCount,
                                nowMillis = uiState.nowMillis,
                                onSearchChange = viewModel::updatePatientSearchQuery,
                                onToggleShowArchived = viewModel::toggleShowArchivedCases,
                                onSelectScan = viewModel::selectStudy,
                                onStartNewStudy = onStartNewStudy,
                                onPickBatchImages = viewModel::onPickDashboardBatchImages
                            )

                            if (isWide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    PriorityQueueCard(
                                        language = uiState.language,
                                        isDark = uiState.isDark,
                                        cases = uiState.queueCases,
                                        selectedStudyId = uiState.currentStudy?.id,
                                        searchQuery = uiState.searchQuery,
                                        filterPriority = uiState.filterPriority,
                                        showArchivedCases = uiState.showArchivedCases,
                                        archivedCount = uiState.archivedCount,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onFilterChange = viewModel::setFilterPriority,
                                        onToggleShowArchived = viewModel::toggleShowArchivedCases,
                                        onSelectCase = viewModel::selectStudy,
                                        onRefresh = viewModel::refreshQueue,
                                        onStartNewStudy = onStartNewStudy,
                                        modifier = Modifier.weight(0.83f)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1.42f),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        PatientClinicalHistoryCard(
                                            patient = uiState.currentPatient,
                                            history = uiState.currentPatientHistory,
                                            language = uiState.language,
                                            isDark = uiState.isDark,
                                            onEditClick = viewModel::openPatientHistoryDialog
                                        )
                                        XrayViewerCard(
                                            uiState = uiState,
                                            onToggleHeatmap = viewModel::setShowHeatmap,
                                            onOpacityChange = viewModel::setRegionOpacity,
                                            onZoomDelta = viewModel::adjustZoom,
                                            onResetZoom = viewModel::resetZoom,
                                            onBrightnessChange = viewModel::setBrightness,
                                            onContrastChange = viewModel::setContrast,
                                            onResetControls = viewModel::resetImageControls,
                                            onClearOverlay = viewModel::clearAiOverlay,
                                            onConfirm = viewModel::confirmCurrentCase,
                                            onReject = viewModel::rejectCurrentCase,
                                            onOpenModify = viewModel::openModifyDialog,
                                            onUndoDecision = viewModel::undoDecision,
                                            onExportReport = handleExportReport,
                                            onLookupGuidelines = viewModel::lookupGuidelinesForCurrentFinding,
                                            onRetryAnalysis = viewModel::retryCurrentAnalysis,
                                            onToggleArchiveStudy = viewModel::setCurrentStudyArchived
                                        )
                                    }
                                }
                            } else {
                                PriorityQueueCard(
                                    language = uiState.language,
                                    isDark = uiState.isDark,
                                    cases = uiState.queueCases,
                                    selectedStudyId = uiState.currentStudy?.id,
                                    searchQuery = uiState.searchQuery,
                                    filterPriority = uiState.filterPriority,
                                    showArchivedCases = uiState.showArchivedCases,
                                    archivedCount = uiState.archivedCount,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onFilterChange = viewModel::setFilterPriority,
                                    onToggleShowArchived = viewModel::toggleShowArchivedCases,
                                    onSelectCase = viewModel::selectStudy,
                                    onRefresh = viewModel::refreshQueue,
                                    onStartNewStudy = onStartNewStudy
                                )
                                PatientClinicalHistoryCard(
                                    patient = uiState.currentPatient,
                                    history = uiState.currentPatientHistory,
                                    language = uiState.language,
                                    isDark = uiState.isDark,
                                    onEditClick = viewModel::openPatientHistoryDialog
                                )
                                XrayViewerCard(
                                    uiState = uiState,
                                    onToggleHeatmap = viewModel::setShowHeatmap,
                                    onOpacityChange = viewModel::setRegionOpacity,
                                    onZoomDelta = viewModel::adjustZoom,
                                    onResetZoom = viewModel::resetZoom,
                                    onBrightnessChange = viewModel::setBrightness,
                                    onContrastChange = viewModel::setContrast,
                                    onResetControls = viewModel::resetImageControls,
                                    onClearOverlay = viewModel::clearAiOverlay,
                                    onConfirm = viewModel::confirmCurrentCase,
                                    onReject = viewModel::rejectCurrentCase,
                                    onOpenModify = viewModel::openModifyDialog,
                                    onUndoDecision = viewModel::undoDecision,
                                    onExportReport = handleExportReport,
                                    onLookupGuidelines = viewModel::lookupGuidelinesForCurrentFinding,
                                    onRetryAnalysis = viewModel::retryCurrentAnalysis,
                                    onToggleArchiveStudy = viewModel::setCurrentStudyArchived
                                )
                            }

                            AdditionalImagesCard(
                                language = uiState.language,
                                enabled = uiState.currentStudy != null && !uiState.aiLoading && !uiState.savingAdditionalImage,
                                studyImages = uiState.studyImages,
                                viewedImageId = uiState.viewedImageId,
                                onPickAdditionalImage = viewModel::onPickAdditionalImage,
                                onSelectImage = viewModel::selectStudyImage
                            )

                            KpiRow(
                                stats = uiState.stats,
                                language = uiState.language,
                                isDark = uiState.isDark,
                                isWide = isWide
                            )

                            // Footer
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.HelpOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = t("Educational prototype · Not a medical device"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isWide) {
                                    Text(
                                        text = t("Gemini · Educational pre-screening"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.size(64.dp))
                        }
                    }
                }
            }
        }

        // AI Assistant Floating Action Button
        ExtendedFloatingActionButton(
            onClick = onOpenChat,
            containerColor = BrandTeal,
            contentColor = BrandMint,
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
            text = { Text(t("AI Assistant"), color = Color.White) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 16.dp, bottom = 16.dp)
                .testTag("open_ai_chat_fab")
        )

        // Toast Banner
        AnimatedVisibility(
            visible = uiState.toastMessage.isNotBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 20.dp, start = 16.dp, end = 16.dp)
        ) {
            val toastBg = when (uiState.toastTone) {
                ToastTone.SUCCESS -> Color(0xFF1F6B3A)
                ToastTone.REJECT -> Color(0xFF8A3838)
                ToastTone.INFO -> BrandTeal
            }
            val toastIcon = if (uiState.toastTone == ToastTone.REJECT) Icons.Rounded.Close else Icons.Rounded.Check
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = toastBg,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(toastIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(uiState.toastMessage, style = MaterialTheme.typography.bodySmall, color = Color.White)
                }
            }
        }

        // Modals
        if (uiState.showModifyDialog) {
            ModifyDiagnosisDialog(
                language = uiState.language,
                selectedDiagnosis = uiState.modifyDiagnosis,
                notes = uiState.modifyNotes,
                onDiagnosisChange = viewModel::updateModifyDiagnosis,
                onNotesChange = viewModel::updateModifyNotes,
                onDismiss = viewModel::dismissModifyDialog,
                onSave = viewModel::saveModifiedDecision
            )
        }

        uiState.pendingAdditionalImage?.let { pending ->
            ImageDetailsDialog(
                language = uiState.language,
                pendingImage = pending,
                saving = uiState.savingAdditionalImage,
                onCancel = viewModel::dismissAdditionalImageModal,
                onSave = viewModel::saveAdditionalImageWithDetails
            )
        }

        if (uiState.showHistoryDialog && uiState.currentPatient != null) {
            PatientHistoryEditDialog(
                patient = uiState.currentPatient,
                initialHistory = uiState.currentPatientHistory,
                language = uiState.language,
                isDark = uiState.isDark,
                saving = uiState.savingHistory,
                onDismiss = viewModel::dismissPatientHistoryDialog,
                onSave = viewModel::savePatientHistory
            )
        }

        uiState.exportedPdfFile?.let { pdfFile ->
            PdfExportOptionsDialog(
                pdfFile = pdfFile,
                patientCode = uiState.currentStudy?.patientCode.orEmpty(),
                finding = uiState.currentStudy?.finding.orEmpty(),
                language = uiState.language,
                onDismiss = viewModel::dismissExportPdfDialog,
                onSharePdf = { file ->
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, file.name)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, t("Share PDF")))
                    viewModel.notifyPdfShared()
                },
                onPrintPdf = { file ->
                    val started = PdfPrintHelper.printPdf(
                        context = context,
                        pdfFile = file,
                        jobName = file.nameWithoutExtension
                    )
                    if (started) {
                        viewModel.notifyPdfPrintStarted()
                    } else {
                        viewModel.notifyPdfPrintError()
                    }
                },
                onSavePdf = { file ->
                    savePdfLauncher.launch(file.name)
                }
            )
        }

        if (uiState.showBatchStagingDialog) {
            BatchUploadStagingDialog(
                language = uiState.language,
                isDark = uiState.isDark,
                doctors = uiState.doctors,
                selectedDoctorId = uiState.batchDoctorId,
                prefixInput = uiState.batchPrefixInput,
                defaultAgeInput = uiState.batchDefaultAgeInput,
                pendingImages = uiState.batchPendingImages,
                importing = uiState.batchImportLoading,
                saving = uiState.intakeSaving,
                onDismiss = viewModel::dismissBatchStagingDialog,
                onSelectDoctor = viewModel::updateBatchDoctor,
                onPrefixChange = viewModel::updateBatchPrefix,
                onDefaultAgeChange = viewModel::updateBatchDefaultAge,
                onPendingCodeChange = viewModel::updateBatchPendingCode,
                onRemovePending = viewModel::removeBatchPendingImage,
                onAddMoreUris = viewModel::onPickDashboardBatchImages,
                onStartBatch = viewModel::startBatchFromDashboard
            )
        }
    }
}
