package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.FirebaseAiRepository
import com.example.data.local.TriageDatabase
import com.example.data.repository.TriageRepository
import com.example.i18n.AppLanguage
import com.example.i18n.TriageScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.IntakeScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.TriageRayTheme
import com.example.ui.viewmodel.TriageViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val db = TriageDatabase.getInstance(applicationContext)
        val repository = TriageRepository(
            context = applicationContext,
            dao = db.triageDao(),
            aiRepository = FirebaseAiRepository()
        )
        val factory = TriageViewModel.Factory(repository)

        setContent {
            val viewModel: TriageViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isArabic = uiState.language == AppLanguage.AR

            BackHandler(enabled = uiState.screen != TriageScreen.WELCOME) {
                viewModel.handleBack()
            }

            TriageRayTheme(
                darkTheme = uiState.isDark,
                isArabic = isArabic
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    when (uiState.screen) {
                        TriageScreen.WELCOME -> WelcomeScreen(
                            language = uiState.language,
                            hasExistingStudies = uiState.queueCases.isNotEmpty(),
                            onToggleLanguage = viewModel::toggleLanguage,
                            onStart = { viewModel.openIntake(TriageScreen.WELCOME) },
                            onOpenDashboard = viewModel::openExistingDashboard
                        )
                        TriageScreen.INTAKE -> IntakeScreen(
                            uiState = uiState,
                            onBack = { viewModel.handleBack() },
                            onToggleLanguage = viewModel::toggleLanguage,
                            onSelectDoctor = viewModel::selectDoctor,
                            onPatientCodeChange = viewModel::updatePatientCode,
                            onPatientNameChange = viewModel::updatePatientName,
                            onAgeChange = viewModel::updateAge,
                            onSexChange = viewModel::updateSex,
                            onNotesChange = viewModel::updateNotes,
                            onHistoryChange = { updated -> viewModel.updateIntakeHistory { updated } },
                            onPickImage = viewModel::onPickIntakeImage,
                            onSaveAndBegin = viewModel::saveAndBeginReview,
                            onSetBatchMode = viewModel::setIntakeBatchMode,
                            onPickBatchImages = viewModel::onPickBatchIntakeImages,
                            onBatchItemCodeChange = viewModel::updateBatchPendingCode,
                            onRemoveBatchItem = viewModel::removeBatchPendingImage,
                            onClearBatchItems = viewModel::clearBatchPendingImages,
                            onSaveBatchAndAnalyze = viewModel::saveBatchIntakeAndAnalyze
                        )
                        TriageScreen.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { viewModel.openIntake(TriageScreen.WELCOME) },
                            onStartNewStudy = { viewModel.openIntake(TriageScreen.DASHBOARD) },
                            onOpenChat = viewModel::openChat
                        )
                        TriageScreen.CHAT -> ChatScreen(
                            uiState = uiState,
                            onBack = { viewModel.handleBack() },
                            onToggleLanguage = viewModel::toggleLanguage,
                            onSelectRole = viewModel::selectChatRole,
                            onInputChange = viewModel::updateChatInput,
                            onToggleAttachContext = viewModel::toggleAttachStudyContext,
                            onSend = viewModel::sendChatMessage,
                            onClearChat = viewModel::clearChat,
                            onRetry = viewModel::retryLastChatMessage
                        )
                    }
                }
            }
        }
    }
}
