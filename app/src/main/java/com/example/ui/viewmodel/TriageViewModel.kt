package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.TriageRepository
import com.example.domain.DashboardStats
import com.example.domain.StatStudy
import com.example.domain.computeDashboardStats
import com.example.domain.waitMinutes
import com.example.i18n.AppLanguage
import com.example.i18n.TriageScreen
import com.example.i18n.TriageStrings
import com.example.i18n.previousScreen
import android.util.Log
import com.example.data.ai.ChatStreamEvent
import com.example.model.AUTO_ARCHIVE_AGE_MILLIS
import com.example.model.BatchItemStatus
import com.example.model.BatchPendingImage
import com.example.model.BatchProcessingState
import com.example.model.BatchQueueItem
import com.example.model.ChatMessage
import com.example.model.ChatRole
import com.example.model.DoctorEntity
import com.example.model.GroundedGuidelineResult
import com.example.model.ImageDetails
import com.example.model.MAX_BATCH_IMAGES
import com.example.model.PatientEntity
import com.example.model.PatientHistory
import com.example.model.Priority
import com.example.model.QueueCase
import com.example.model.RecentPatientScanSummary
import com.example.model.ReviewDecisionStatus
import com.example.model.SavedAnalysis
import com.example.model.Sex
import com.example.model.StudyEntity
import com.example.model.StudyImageItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PendingPickedImage(
    val displayName: String,
    val localPath: String,
    val fileSizeBytes: Long
)

data class TriageUiState(
    val screen: TriageScreen = TriageScreen.WELCOME,
    val intakeOrigin: TriageScreen = TriageScreen.WELCOME,
    val language: AppLanguage = AppLanguage.AR,
    val isDark: Boolean = false,
    val doctors: List<DoctorEntity> = emptyList(),
    val selectedDoctorId: String = "",
    val patientCodeInput: String = "",
    val patientNameInput: String = "",
    val ageInput: String = "",
    val sexInput: Sex = Sex.PreferNotToSay,
    val notesInput: String = "",
    val intakeHistory: PatientHistory = PatientHistory(),
    val intakeImageName: String = "",
    val intakeImagePath: String = "",
    val intakeImageSizeBytes: Long = 0L,
    val intakeSaving: Boolean = false,
    val intakeError: String = "",
    val currentStudy: StudyEntity? = null,
    val currentPatient: PatientEntity? = null,
    val currentPatientHistory: PatientHistory = PatientHistory(),
    val queueCases: List<QueueCase> = emptyList(),
    val recentPatientScans: List<RecentPatientScanSummary> = emptyList(),
    val nowMillis: Long = System.currentTimeMillis(),
    val criticalCount: Int = 0,
    val searchQuery: String = "",
    val patientSearchQuery: String = "",
    val filterPriority: Priority? = null,
    val showArchivedCases: Boolean = false,
    val archivedCount: Int = 0,
    val viewedImageId: String? = null,
    val studyImages: List<StudyImageItem> = emptyList(),
    val viewedImage: StudyImageItem? = null,
    val aiResult: SavedAnalysis? = null,
    val aiLoading: Boolean = false,
    val aiError: String = "",
    val showHeatmap: Boolean = true,
    val regionOpacity: Float = 0.78f,
    val zoomPercent: Int = 100,
    val brightnessPercent: Int = 100,
    val contrastPercent: Int = 100,
    val showModifyDialog: Boolean = false,
    val modifyDiagnosis: String = "Pneumothorax",
    val modifyNotes: String = "",
    val showHistoryDialog: Boolean = false,
    val savingHistory: Boolean = false,
    val exportingPdf: Boolean = false,
    val exportedPdfFile: File? = null,
    val pendingAdditionalImage: PendingPickedImage? = null,
    val savingAdditionalImage: Boolean = false,
    val stats: DashboardStats = DashboardStats(),
    val toastMessage: String = "",
    val toastTone: ToastTone = ToastTone.INFO,
    val chatMessages: List<ChatMessage> = emptyList(),
    val chatRole: ChatRole = ChatRole.GENERAL_SEARCH,
    val chatInput: String = "",
    val chatStreaming: Boolean = false,
    val chatError: String = "",
    val attachStudyContext: Boolean = true,
    val guidelineLoading: Boolean = false,
    val guidelineError: String = "",
    val guidelineResult: GroundedGuidelineResult? = null,
    val intakeBatchMode: Boolean = false,
    val batchPendingImages: List<BatchPendingImage> = emptyList(),
    val batchImportLoading: Boolean = false,
    val showBatchStagingDialog: Boolean = false,
    val batchPrefixInput: String = "",
    val batchDefaultAgeInput: String = "",
    val batchDoctorId: String = "",
    val batchState: BatchProcessingState = BatchProcessingState()
)

enum class ToastTone { INFO, SUCCESS, REJECT }

@OptIn(ExperimentalCoroutinesApi::class)
class TriageViewModel(
    private val repository: TriageRepository
) : ViewModel() {

    private val screenFlow = MutableStateFlow(TriageScreen.WELCOME)
    private val intakeOriginFlow = MutableStateFlow(TriageScreen.WELCOME)
    private val languageFlow = MutableStateFlow(repository.getLanguage())
    private val darkFlow = MutableStateFlow(repository.getDarkMode())
    private val selectedStudyIdFlow = MutableStateFlow<String?>(null)
    private val viewedImageIdFlow = MutableStateFlow<String?>(null)
    private val aiLoadingFlow = MutableStateFlow(false)
    private val aiErrorFlow = MutableStateFlow("")
    private val searchQueryFlow = MutableStateFlow("")
    private val patientSearchQueryFlow = MutableStateFlow("")
    private val filterPriorityFlow = MutableStateFlow<Priority?>(null)
    private val showArchivedCasesFlow = MutableStateFlow(false)

    private val showHeatmapFlow = MutableStateFlow(true)
    private val regionOpacityFlow = MutableStateFlow(0.78f)
    private val zoomPercentFlow = MutableStateFlow(100)
    private val brightnessPercentFlow = MutableStateFlow(100)
    private val contrastPercentFlow = MutableStateFlow(100)

    private val showModifyDialogFlow = MutableStateFlow(false)
    private val modifyDiagnosisFlow = MutableStateFlow("Pneumothorax")
    private val modifyNotesFlow = MutableStateFlow("")
    private val showHistoryDialogFlow = MutableStateFlow(false)
    private val savingHistoryFlow = MutableStateFlow(false)
    private val exportingPdfFlow = MutableStateFlow(false)
    private val exportedPdfFileFlow = MutableStateFlow<File?>(null)
    private val pendingAdditionalImageFlow = MutableStateFlow<PendingPickedImage?>(null)
    private val savingAdditionalImageFlow = MutableStateFlow(false)

    private val toastFlow = MutableStateFlow<Pair<String, ToastTone>>("" to ToastTone.INFO)
    private val tickFlow = MutableStateFlow(System.currentTimeMillis())

    // Gemini Chatbot & Search Grounding state
    private val chatMessagesFlow = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val chatRoleFlow = MutableStateFlow(ChatRole.GENERAL_SEARCH)
    private val chatInputFlow = MutableStateFlow("")
    private val chatStreamingFlow = MutableStateFlow(false)
    private val chatErrorFlow = MutableStateFlow("")
    private val attachStudyContextFlow = MutableStateFlow(true)
    private val guidelineLoadingFlow = MutableStateFlow(false)
    private val guidelineErrorFlow = MutableStateFlow("")
    private val guidelineResultFlow = MutableStateFlow<GroundedGuidelineResult?>(null)
    private var lastFailedUserPrompt: String? = null
    private var chatJob: Job? = null

    // Intake form fields
    private val selectedDoctorIdFlow = MutableStateFlow("")
    private val patientCodeFlow = MutableStateFlow("")
    private val patientNameFlow = MutableStateFlow("")
    private val ageFlow = MutableStateFlow("")
    private val sexFlow = MutableStateFlow(Sex.PreferNotToSay)
    private val notesFlow = MutableStateFlow("")
    private val intakeHistoryFlow = MutableStateFlow(PatientHistory())
    private val intakeImageFlow = MutableStateFlow<PendingPickedImage?>(null)
    private val intakeSavingFlow = MutableStateFlow(false)
    private val intakeErrorFlow = MutableStateFlow("")

    // Batch processing flows
    private val intakeBatchModeFlow = MutableStateFlow(false)
    private val batchPendingImagesFlow = MutableStateFlow<List<BatchPendingImage>>(emptyList())
    private val batchImportLoadingFlow = MutableStateFlow(false)
    private val showBatchStagingDialogFlow = MutableStateFlow(false)
    private val batchPrefixInputFlow = MutableStateFlow("")
    private val batchDefaultAgeInputFlow = MutableStateFlow("")
    private val batchDoctorIdFlow = MutableStateFlow("")
    private val batchStateFlow = MutableStateFlow(BatchProcessingState())

    private var requestSequence = 0
    private var aiJob: Job? = null
    private var batchJob: Job? = null
    @Volatile
    private var batchCancelRequested = false

    private val doctorsFlow = repository.doctors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val patientsFlow = repository.patients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allStudiesFlow = repository.studies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val additionalImagesFlow = selectedStudyIdFlow.flatMapLatest { studyId ->
        if (studyId.isNullOrBlank()) flowOf(emptyList())
        else repository.observeStudyImages(studyId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureDoctorsSeeded()
            repository.autoArchiveOldStudies()
        }
        viewModelScope.launch {
            doctorsFlow.collect { docs ->
                if (docs.isNotEmpty()) {
                    if (selectedDoctorIdFlow.value.isBlank()) {
                        selectedDoctorIdFlow.value = docs.first().id
                    }
                    if (batchDoctorIdFlow.value.isBlank()) {
                        batchDoctorIdFlow.value = docs.first().id
                    }
                }
            }
        }
        viewModelScope.launch {
            allStudiesFlow.collect { studies ->
                if (selectedStudyIdFlow.value == null && studies.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    val firstActive = studies.firstOrNull { !isEffectivelyArchived(it, now) }
                    selectedStudyIdFlow.value = (firstActive ?: studies.first()).id
                }
            }
        }
        // Tick every 30s so wait timers stay fresh and 90-day auto-archive stays current
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                if (screenFlow.value == TriageScreen.DASHBOARD) {
                    val now = System.currentTimeMillis()
                    repository.autoArchiveOldStudies(now)
                    tickFlow.value = now
                }
            }
        }
    }

    private val formFlow = combine(
        selectedDoctorIdFlow,
        patientCodeFlow,
        patientNameFlow,
        ageFlow,
        sexFlow,
        notesFlow,
        intakeHistoryFlow,
        intakeImageFlow,
        intakeSavingFlow,
        intakeErrorFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        IntakeStateHolder(
            doctorId = arr[0] as String,
            patientCode = arr[1] as String,
            patientName = arr[2] as String,
            age = arr[3] as String,
            sex = arr[4] as Sex,
            notes = arr[5] as String,
            history = arr[6] as PatientHistory,
            image = arr[7] as PendingPickedImage?,
            saving = arr[8] as Boolean,
            error = arr[9] as String
        )
    }

    private val viewerControlsFlow = combine(
        showHeatmapFlow,
        regionOpacityFlow,
        zoomPercentFlow,
        brightnessPercentFlow,
        contrastPercentFlow
    ) { heatmap, opacity, zoom, brightness, contrast ->
        ViewerControlsHolder(heatmap, opacity, zoom, brightness, contrast)
    }

    private val dialogAndToastFlow = combine(
        showModifyDialogFlow,
        modifyDiagnosisFlow,
        modifyNotesFlow,
        showHistoryDialogFlow,
        savingHistoryFlow,
        exportingPdfFlow,
        exportedPdfFileFlow,
        pendingAdditionalImageFlow,
        savingAdditionalImageFlow,
        toastFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        DialogToastHolder(
            showModify = arr[0] as Boolean,
            modifyDiagnosis = arr[1] as String,
            modifyNotes = arr[2] as String,
            showHistory = arr[3] as Boolean,
            savingHistory = arr[4] as Boolean,
            exportingPdf = arr[5] as Boolean,
            exportedPdfFile = arr[6] as File?,
            pendingAdditional = arr[7] as PendingPickedImage?,
            savingAdditional = arr[8] as Boolean,
            toast = arr[9] as Pair<String, ToastTone>
        )
    }

    private val aiAssistantFlow = combine(
        combine(
            chatMessagesFlow,
            chatRoleFlow,
            chatInputFlow,
            chatStreamingFlow,
            chatErrorFlow
        ) { messages, role, input, streaming, err ->
            ChatHolder(messages, role, input, streaming, err)
        },
        attachStudyContextFlow,
        guidelineLoadingFlow,
        guidelineErrorFlow,
        guidelineResultFlow
    ) { chat, attachCtx, gLoading, gError, gResult ->
        AiAssistantHolder(chat, attachCtx, gLoading, gError, gResult)
    }

    private val batchUiFlow = combine(
        intakeBatchModeFlow,
        batchPendingImagesFlow,
        batchImportLoadingFlow,
        showBatchStagingDialogFlow,
        batchPrefixInputFlow,
        batchDefaultAgeInputFlow,
        batchDoctorIdFlow,
        batchStateFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        BatchUiHolder(
            intakeBatchMode = arr[0] as Boolean,
            pendingImages = arr[1] as List<BatchPendingImage>,
            importLoading = arr[2] as Boolean,
            showStagingDialog = arr[3] as Boolean,
            prefixInput = arr[4] as String,
            defaultAgeInput = arr[5] as String,
            doctorId = arr[6] as String,
            batchState = arr[7] as BatchProcessingState
        )
    }

    val uiState: StateFlow<TriageUiState> = combine(
        combine(screenFlow, intakeOriginFlow, languageFlow, darkFlow) { s, origin, lang, dark ->
            NavThemeHolder(s, origin, lang, dark)
        },
        combine(doctorsFlow, patientsFlow) { docs, pts -> docs to pts },
        allStudiesFlow,
        selectedStudyIdFlow,
        additionalImagesFlow,
        viewedImageIdFlow,
        combine<Any?, FilterAiHolder>(
            aiLoadingFlow,
            aiErrorFlow,
            searchQueryFlow,
            patientSearchQueryFlow,
            filterPriorityFlow,
            showArchivedCasesFlow,
            tickFlow
        ) { arr ->
            FilterAiHolder(
                aiLoading = arr[0] as Boolean,
                aiError = arr[1] as String,
                searchQuery = arr[2] as String,
                patientSearchQuery = arr[3] as String,
                filterPriority = arr[4] as Priority?,
                showArchivedCases = arr[5] as Boolean,
                tickMillis = arr[6] as Long
            )
        },
        formFlow,
        viewerControlsFlow,
        dialogAndToastFlow,
        aiAssistantFlow,
        batchUiFlow
    ) { arr ->
        val nav = arr[0] as NavThemeHolder
        @Suppress("UNCHECKED_CAST")
        val doctorsAndPatients = arr[1] as Pair<List<DoctorEntity>, List<PatientEntity>>
        val doctors = doctorsAndPatients.first
        val patients = doctorsAndPatients.second
        @Suppress("UNCHECKED_CAST")
        val studies = arr[2] as List<StudyEntity>
        val selectedStudyId = arr[3] as String?
        @Suppress("UNCHECKED_CAST")
        val extraImages = arr[4] as List<com.example.model.StudyImageEntity>
        val viewedImageId = arr[5] as String?
        val filterAi = arr[6] as FilterAiHolder
        val form = arr[7] as IntakeStateHolder
        val controls = arr[8] as ViewerControlsHolder
        val dialogs = arr[9] as DialogToastHolder
        val assistant = arr[10] as AiAssistantHolder
        val batchUi = arr[11] as BatchUiHolder

        val archivedById = studies.associate { s ->
            s.id to isEffectivelyArchived(s, filterAi.tickMillis)
        }
        val archivedCount = archivedById.values.count { it }
        val firstActiveStudy = studies.firstOrNull { archivedById[it.id] != true }
        val currentStudy = studies.firstOrNull { it.id == selectedStudyId }
            ?: firstActiveStudy
            ?: studies.firstOrNull()
        val currentPatient = currentStudy?.let { s -> patients.firstOrNull { it.id == s.patientId } }
        val currentPatientHistory = repository.decodePatientHistory(
            rawJson = currentPatient?.clinicalHistoryJson,
            fallbackNotes = currentPatient?.notes.orEmpty()
        )

        val primaryItem = currentStudy?.let {
            StudyImageItem(
                id = "",
                name = it.imageName,
                imagePath = it.imagePath,
                details = null,
                aiResultJson = it.aiResultJson,
                aiError = it.aiError
            )
        }
        val additionalItems = extraImages.map { img ->
            StudyImageItem(
                id = img.id,
                name = img.imageName,
                imagePath = img.imagePath,
                details = if (img.patientCode.isNotBlank()) {
                    ImageDetails(
                        patientCode = img.patientCode,
                        age = img.patientAge?.toString() ?: "",
                        sex = Sex.fromLabel(img.patientSex),
                        takenOn = img.takenOn,
                        notes = img.imageNotes
                    )
                } else null,
                aiResultJson = img.aiResultJson,
                aiError = img.aiError
            )
        }
        val allStudyImages = listOfNotNull(primaryItem) + additionalItems
        val viewedImage = if (viewedImageId.isNullOrBlank()) primaryItem
        else additionalItems.firstOrNull { it.id == viewedImageId } ?: primaryItem

        val normalizedImageId = viewedImageId?.ifBlank { null }
        val activeAnalysis = repository.decodeAnalysis(viewedImage?.aiResultJson)
            ?: currentStudy?.let { repository.getCachedAnalysis(it.id, normalizedImageId) }
        val activeError = filterAi.aiError.ifBlank { viewedImage?.aiError.orEmpty() }

        val doctorById = doctors.associateBy { it.id }
        val patientById = patients.associateBy { it.id }

        val allQueueCases = studies.map { study ->
            val p = Priority.fromRaw(study.priority)
            val decision = ReviewDecisionStatus.fromDb(study.status)
            val hasAi = !study.aiResultJson.isNullOrBlank()
            val patient = patientById[study.patientId]
            QueueCase(
                studyId = study.id,
                patientCode = study.patientCode,
                patientName = patient?.patientName.orEmpty(),
                finding = study.finding,
                score = study.score,
                waitMinutes = if (hasAi) waitMinutes(p, study.score) else 0,
                priority = p,
                decision = decision,
                decisionDiagnosis = study.decisionDiagnosis,
                decisionNote = study.decisionNote,
                decisionTime = study.decisionTime,
                hasAiResult = hasAi,
                isArchived = archivedById[study.id] == true
            )
        }

        val filtered = allQueueCases.filter { item ->
            val matchesArchiveVisibility = filterAi.showArchivedCases || !item.isArchived
            val q = filterAi.searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                item.patientCode.contains(q, ignoreCase = true) ||
                item.patientName.contains(q, ignoreCase = true) ||
                item.finding.contains(q, ignoreCase = true)
            val matchesPriority = filterAi.filterPriority == null || item.priority == filterAi.filterPriority
            matchesArchiveVisibility && matchesQuery && matchesPriority
        }.sortedWith(
            compareBy<QueueCase> { if (it.isArchived) 1 else 0 }
                .thenBy { if (it.decision != null) 1 else 0 }
                .thenBy { it.priority.rank }
                .thenBy { it.waitMinutes }
        )

        val recentPatientScans = studies
            .filter { filterAi.showArchivedCases || archivedById[it.id] != true }
            .sortedWith(
                compareBy<StudyEntity> { if (archivedById[it.id] == true) 1 else 0 }
                    .thenByDescending { it.createdAtMillis }
            )
            .map { study ->
                val p = Priority.fromRaw(study.priority)
                val decision = ReviewDecisionStatus.fromDb(study.status)
                val hasAi = !study.aiResultJson.isNullOrBlank()
                val patient = patientById[study.patientId]
                val doctor = doctorById[study.doctorId]
                RecentPatientScanSummary(
                    studyId = study.id,
                    patientCode = study.patientCode,
                    patientName = patient?.patientName.orEmpty(),
                    age = patient?.age?.takeIf { it >= 0 },
                    sex = Sex.fromLabel(patient?.sex),
                    doctorName = doctor?.name ?: "Dr. Ahmed Hassan",
                    doctorInitials = doctor?.initials ?: "AH",
                    imagePath = study.imagePath,
                    imageName = study.imageName,
                    finding = study.finding,
                    aiSummary = study.aiSummary,
                    score = study.score,
                    hasAiResult = hasAi,
                    priority = p,
                    decision = decision,
                    decisionDiagnosis = study.decisionDiagnosis,
                    createdAtMillis = study.createdAtMillis,
                    waitMinutes = if (hasAi) waitMinutes(p, study.score) else 0,
                    isArchived = archivedById[study.id] == true
                )
            }

        val criticalCount = allQueueCases.count { !it.isArchived && it.priority == Priority.High && it.decision == null }
        val stats = computeDashboardStats(
            studies = studies.map { StatStudy.fromEntity(it) },
            nowMillis = filterAi.tickMillis
        )

        TriageUiState(
            screen = nav.screen,
            intakeOrigin = nav.origin,
            language = nav.language,
            isDark = nav.isDark,
            doctors = doctors,
            selectedDoctorId = form.doctorId,
            patientCodeInput = form.patientCode,
            patientNameInput = form.patientName,
            ageInput = form.age,
            sexInput = form.sex,
            notesInput = form.notes,
            intakeHistory = form.history,
            intakeImageName = form.image?.displayName ?: "",
            intakeImagePath = form.image?.localPath ?: "",
            intakeImageSizeBytes = form.image?.fileSizeBytes ?: 0L,
            intakeSaving = form.saving,
            intakeError = form.error,
            currentStudy = currentStudy,
            currentPatient = currentPatient,
            currentPatientHistory = currentPatientHistory,
            queueCases = filtered,
            recentPatientScans = recentPatientScans,
            nowMillis = filterAi.tickMillis,
            criticalCount = criticalCount,
            searchQuery = filterAi.searchQuery,
            patientSearchQuery = filterAi.patientSearchQuery,
            filterPriority = filterAi.filterPriority,
            showArchivedCases = filterAi.showArchivedCases,
            archivedCount = archivedCount,
            viewedImageId = viewedImageId,
            studyImages = allStudyImages,
            viewedImage = viewedImage,
            aiResult = activeAnalysis,
            aiLoading = filterAi.aiLoading || (currentStudy != null && batchUi.batchState.activeStudyId == currentStudy.id),
            aiError = activeError,
            showHeatmap = controls.showHeatmap,
            regionOpacity = controls.regionOpacity,
            zoomPercent = controls.zoomPercent,
            brightnessPercent = controls.brightnessPercent,
            contrastPercent = controls.contrastPercent,
            showModifyDialog = dialogs.showModify,
            modifyDiagnosis = dialogs.modifyDiagnosis,
            modifyNotes = dialogs.modifyNotes,
            showHistoryDialog = dialogs.showHistory,
            savingHistory = dialogs.savingHistory,
            exportingPdf = dialogs.exportingPdf,
            exportedPdfFile = dialogs.exportedPdfFile,
            pendingAdditionalImage = dialogs.pendingAdditional,
            savingAdditionalImage = dialogs.savingAdditional,
            stats = stats,
            toastMessage = dialogs.toast.first,
            toastTone = dialogs.toast.second,
            chatMessages = assistant.chat.messages,
            chatRole = assistant.chat.role,
            chatInput = assistant.chat.input,
            chatStreaming = assistant.chat.streaming,
            chatError = assistant.chat.error,
            attachStudyContext = assistant.attachContext,
            guidelineLoading = assistant.guidelineLoading,
            guidelineError = assistant.guidelineError,
            guidelineResult = assistant.guidelineResult,
            intakeBatchMode = batchUi.intakeBatchMode,
            batchPendingImages = batchUi.pendingImages,
            batchImportLoading = batchUi.importLoading,
            showBatchStagingDialog = batchUi.showStagingDialog,
            batchPrefixInput = batchUi.prefixInput,
            batchDefaultAgeInput = batchUi.defaultAgeInput,
            batchDoctorId = batchUi.doctorId,
            batchState = batchUi.batchState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TriageUiState(
            language = repository.getLanguage(),
            isDark = repository.getDarkMode()
        )
    )

    private fun t(key: String): String = TriageStrings.t(languageFlow.value, key)

    fun toggleLanguage() {
        val next = if (languageFlow.value == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
        languageFlow.value = next
        repository.setLanguage(next)
    }

    fun toggleDarkMode() {
        val next = !darkFlow.value
        darkFlow.value = next
        repository.setDarkMode(next)
    }

    fun openIntake(from: TriageScreen) {
        intakeOriginFlow.value = from
        intakeErrorFlow.value = ""
        screenFlow.value = TriageScreen.INTAKE
    }

    fun openExistingDashboard() {
        screenFlow.value = TriageScreen.DASHBOARD
        tickFlow.value = System.currentTimeMillis()
        val active = uiState.value.currentStudy ?: allStudiesFlow.value.firstOrNull()
        val inBatchQueue = active != null && batchStateFlow.value.let { b ->
            b.isRunning && b.items.any {
                it.studyId == active.id && (it.status == BatchItemStatus.QUEUED || it.status == BatchItemStatus.ANALYZING)
            }
        }
        if (active != null &&
            active.aiResultJson == null &&
            active.aiError == null &&
            repository.getCachedAnalysis(active.id, null) == null &&
            !aiLoadingFlow.value &&
            !inBatchQueue
        ) {
            runAiAnalysis(active.id, null)
        }
    }

    fun openChat() {
        screenFlow.value = TriageScreen.CHAT
    }

    fun handleBack(): Boolean {
        val current = screenFlow.value
        if (current == TriageScreen.WELCOME) return false
        if (current == TriageScreen.DASHBOARD) {
            intakeOriginFlow.value = TriageScreen.WELCOME
        }
        screenFlow.value = previousScreen(current, intakeOriginFlow.value)
        return true
    }

    fun selectDoctor(doctorId: String) {
        selectedDoctorIdFlow.value = doctorId
        intakeErrorFlow.value = ""
    }

    fun updatePatientCode(value: String) {
        patientCodeFlow.value = value
        intakeErrorFlow.value = ""
    }

    fun updatePatientName(value: String) {
        patientNameFlow.value = value
        intakeErrorFlow.value = ""
    }

    fun updateAge(value: String) {
        ageFlow.value = value
        intakeErrorFlow.value = ""
    }

    fun updateSex(sex: Sex) {
        sexFlow.value = sex
    }

    fun updateNotes(value: String) {
        notesFlow.value = value
        intakeHistoryFlow.value = intakeHistoryFlow.value.copy(clinicalNotes = value)
    }

    fun updateIntakeHistory(transform: (PatientHistory) -> PatientHistory) {
        val updated = transform(intakeHistoryFlow.value)
        intakeHistoryFlow.value = updated
        notesFlow.value = updated.clinicalNotes
    }

    fun onPickIntakeImage(uri: Uri) {
        viewModelScope.launch {
            repository.validateAndCopyPickedImage(uri)
                .onSuccess { (name, path) ->
                    val size = File(path).length()
                    intakeImageFlow.value = PendingPickedImage(name, path, size)
                    intakeErrorFlow.value = ""
                }
                .onFailure { err ->
                    intakeErrorFlow.value = t(err.message ?: "Invalid image")
                }
        }
    }

    fun saveAndBeginReview() {
        val docId = selectedDoctorIdFlow.value
        val code = patientCodeFlow.value.trim()
        val name = patientNameFlow.value.trim()
        val ageInt = ageFlow.value.trim().toIntOrNull()
        val picked = intakeImageFlow.value
        if (docId.isBlank() || code.isBlank() || ageInt == null || ageInt < 0 || ageInt > 130 || picked == null) {
            intakeErrorFlow.value = t("Please select a doctor and complete the patient code, age, and X-ray image.")
            return
        }
        val currentNotes = notesFlow.value.trim().ifBlank { intakeHistoryFlow.value.clinicalNotes.trim() }
        val currentHistory = intakeHistoryFlow.value.copy(clinicalNotes = currentNotes)
        viewModelScope.launch {
            intakeSavingFlow.value = true
            intakeErrorFlow.value = ""
            try {
                repository.createStudy(
                    doctorId = docId,
                    patientCode = code,
                    patientName = name,
                    age = ageInt,
                    sex = sexFlow.value,
                    notes = currentNotes,
                    imageName = picked.displayName,
                    imagePath = picked.localPath,
                    history = currentHistory
                ).onSuccess { study ->
                    selectedStudyIdFlow.value = study.id
                    viewedImageIdFlow.value = null
                    patientCodeFlow.value = ""
                    patientNameFlow.value = ""
                    ageFlow.value = ""
                    notesFlow.value = ""
                    intakeHistoryFlow.value = PatientHistory()
                    intakeImageFlow.value = null
                    aiLoadingFlow.value = true
                    aiErrorFlow.value = ""
                    screenFlow.value = TriageScreen.DASHBOARD
                    tickFlow.value = System.currentTimeMillis()
                    runAiAnalysis(study.id, null)
                }.onFailure { err ->
                    Log.e("TriageViewModel", "[CREATE_STUDY_FAIL]", err)
                    intakeErrorFlow.value = t("We could not save this study. Please try again.")
                }
            } finally {
                intakeSavingFlow.value = false
            }
        }
    }

    fun setIntakeBatchMode(enabled: Boolean) {
        intakeBatchModeFlow.value = enabled
        intakeErrorFlow.value = ""
    }

    fun onPickBatchIntakeImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        intakeErrorFlow.value = ""
        importBatchImages(
            uris = uris,
            prefix = patientCodeFlow.value.trim(),
            openStagingDialog = false
        )
    }

    fun onPickDashboardBatchImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (batchDoctorIdFlow.value.isBlank()) {
            batchDoctorIdFlow.value = doctorsFlow.value.firstOrNull()?.id ?: "doc-1"
        }
        importBatchImages(
            uris = uris,
            prefix = batchPrefixInputFlow.value.trim(),
            openStagingDialog = true
        )
    }

    fun openBatchStagingDialog() {
        if (batchDoctorIdFlow.value.isBlank()) {
            batchDoctorIdFlow.value = doctorsFlow.value.firstOrNull()?.id ?: "doc-1"
        }
        showBatchStagingDialogFlow.value = true
    }

    fun dismissBatchStagingDialog() {
        if (!batchImportLoadingFlow.value && !intakeSavingFlow.value) {
            showBatchStagingDialogFlow.value = false
        }
    }

    fun updateBatchPrefix(prefix: String) {
        batchPrefixInputFlow.value = prefix
        val base = prefix.trim().ifBlank { defaultBatchPrefix() }
        batchPendingImagesFlow.value = batchPendingImagesFlow.value.mapIndexed { idx, img ->
            img.copy(patientCode = "$base-${(idx + 1).toString().padStart(2, '0')}")
        }
    }

    fun updateBatchDefaultAge(age: String) {
        batchDefaultAgeInputFlow.value = age
    }

    fun updateBatchDoctor(doctorId: String) {
        batchDoctorIdFlow.value = doctorId
    }

    fun updateBatchPendingCode(id: String, code: String) {
        batchPendingImagesFlow.value = batchPendingImagesFlow.value.map {
            if (it.id == id) it.copy(patientCode = code) else it
        }
    }

    fun removeBatchPendingImage(id: String) {
        batchPendingImagesFlow.value = batchPendingImagesFlow.value.filterNot { it.id == id }
    }

    fun clearBatchPendingImages() {
        batchPendingImagesFlow.value = emptyList()
    }

    private fun defaultBatchPrefix(): String =
        "B-${SimpleDateFormat("HHmm", Locale.getDefault()).format(Date())}"

    private fun importBatchImages(
        uris: List<Uri>,
        prefix: String,
        openStagingDialog: Boolean
    ) {
        viewModelScope.launch {
            batchImportLoadingFlow.value = true
            if (openStagingDialog) {
                showBatchStagingDialogFlow.value = true
            }
            var skippedCount = 0
            val existing = batchPendingImagesFlow.value
            val remainingSlots = (MAX_BATCH_IMAGES - existing.size).coerceAtLeast(0)
            val toProcess = uris.take(remainingSlots)
            if (uris.size > remainingSlots) {
                skippedCount += (uris.size - remainingSlots)
            }
            val basePrefix = prefix.trim().ifBlank { defaultBatchPrefix() }
            val imported = mutableListOf<BatchPendingImage>()
            toProcess.forEachIndexed { offset, uri ->
                repository.validateAndCopyPickedImage(uri)
                    .onSuccess { (name, path) ->
                        val indexNum = existing.size + imported.size + 1
                        imported.add(
                            BatchPendingImage(
                                id = UUID.randomUUID().toString(),
                                displayName = name,
                                localPath = path,
                                fileSizeBytes = File(path).length(),
                                patientCode = "$basePrefix-${indexNum.toString().padStart(2, '0')}"
                            )
                        )
                    }
                    .onFailure {
                        skippedCount++
                    }
            }
            if (imported.isNotEmpty()) {
                batchPendingImagesFlow.value = existing + imported
            }
            batchImportLoadingFlow.value = false
            if (skippedCount > 0) {
                notify(
                    t("Some selected images were skipped because they are invalid or exceed 20 MB."),
                    ToastTone.REJECT
                )
            }
        }
    }

    fun saveBatchIntakeAndAnalyze() {
        val docId = selectedDoctorIdFlow.value.ifBlank { doctorsFlow.value.firstOrNull()?.id.orEmpty() }
        val pending = batchPendingImagesFlow.value
        val ageStr = ageFlow.value.trim()
        val ageInt = if (ageStr.isEmpty()) -1 else ageStr.toIntOrNull()
        if (docId.isBlank() || pending.isEmpty()) {
            intakeErrorFlow.value = t("Please select a doctor and at least one X-ray image.")
            return
        }
        if (ageInt == null || (ageInt != -1 && (ageInt < 0 || ageInt > 130))) {
            intakeErrorFlow.value = t("Enter an age between 0 and 130.")
            return
        }
        val currentNotes = notesFlow.value.trim().ifBlank { intakeHistoryFlow.value.clinicalNotes.trim() }
        val currentHistory = intakeHistoryFlow.value.copy(clinicalNotes = currentNotes)
        enqueueBatchStudies(
            doctorId = docId,
            pendingImages = pending,
            age = ageInt,
            sex = sexFlow.value,
            notes = currentNotes,
            history = currentHistory,
            fromIntake = true
        )
    }

    fun startBatchFromDashboard() {
        val docId = batchDoctorIdFlow.value.ifBlank { doctorsFlow.value.firstOrNull()?.id ?: "doc-1" }
        val pending = batchPendingImagesFlow.value
        if (pending.isEmpty()) return
        val ageStr = batchDefaultAgeInputFlow.value.trim()
        val ageInt = if (ageStr.isEmpty()) -1 else ageStr.toIntOrNull()
        if (ageInt == null || (ageInt != -1 && (ageInt < 0 || ageInt > 130))) {
            notify(t("Enter an age between 0 and 130."), ToastTone.REJECT)
            return
        }
        enqueueBatchStudies(
            doctorId = docId,
            pendingImages = pending,
            age = ageInt,
            sex = Sex.PreferNotToSay,
            notes = "",
            history = PatientHistory(),
            fromIntake = false
        )
    }

    private fun enqueueBatchStudies(
        doctorId: String,
        pendingImages: List<BatchPendingImage>,
        age: Int,
        sex: Sex,
        notes: String,
        history: PatientHistory,
        fromIntake: Boolean
    ) {
        viewModelScope.launch {
            intakeSavingFlow.value = true
            intakeErrorFlow.value = ""
            try {
                val createdItems = mutableListOf<BatchQueueItem>()
                val prefixFallback = defaultBatchPrefix()
                pendingImages.forEachIndexed { idx, img ->
                    val code = img.patientCode.trim().ifBlank {
                        "$prefixFallback-${(idx + 1).toString().padStart(2, '0')}"
                    }
                    repository.createStudy(
                        doctorId = doctorId,
                        patientCode = code,
                        patientName = "",
                        age = age,
                        sex = sex,
                        notes = notes,
                        imageName = img.displayName,
                        imagePath = img.localPath,
                        history = history
                    ).onSuccess { study ->
                        createdItems.add(
                            BatchQueueItem(
                                studyId = study.id,
                                patientCode = study.patientCode,
                                imageName = study.imageName,
                                imagePath = study.imagePath,
                                status = BatchItemStatus.QUEUED
                            )
                        )
                    }
                }

                if (createdItems.isEmpty()) {
                    if (fromIntake) {
                        intakeErrorFlow.value = t("We could not save this study. Please try again.")
                    } else {
                        notify(t("We could not save this study. Please try again."), ToastTone.REJECT)
                    }
                    return@launch
                }

                batchPendingImagesFlow.value = emptyList()
                showBatchStagingDialogFlow.value = false
                batchPrefixInputFlow.value = ""
                batchDefaultAgeInputFlow.value = ""
                if (fromIntake) {
                    patientCodeFlow.value = ""
                    patientNameFlow.value = ""
                    ageFlow.value = ""
                    notesFlow.value = ""
                    intakeHistoryFlow.value = PatientHistory()
                    intakeImageFlow.value = null
                    intakeBatchModeFlow.value = false
                    screenFlow.value = TriageScreen.DASHBOARD
                }

                selectedStudyIdFlow.value = createdItems.first().studyId
                viewedImageIdFlow.value = null
                aiErrorFlow.value = ""
                tickFlow.value = System.currentTimeMillis()

                val currentBatch = batchStateFlow.value
                val baseItems = if (currentBatch.isRunning || currentBatch.queuedCount > 0) {
                    currentBatch.items
                } else {
                    emptyList()
                }
                batchStateFlow.value = currentBatch.copy(
                    items = baseItems + createdItems,
                    isExpanded = true
                )
                notify(t("Batch queued — starting sequential AI analysis"), ToastTone.INFO)
                ensureBatchWorkerRunning()
            } finally {
                intakeSavingFlow.value = false
            }
        }
    }

    private fun ensureBatchWorkerRunning() {
        if (batchJob?.isActive == true) return
        batchCancelRequested = false
        batchJob = viewModelScope.launch {
            batchStateFlow.value = batchStateFlow.value.copy(isRunning = true)
            try {
                while (!batchCancelRequested) {
                    val nextItem = batchStateFlow.value.items.firstOrNull {
                        it.status == BatchItemStatus.QUEUED
                    } ?: break

                    batchStateFlow.value = batchStateFlow.value.copy(
                        isRunning = true,
                        activeStudyId = nextItem.studyId,
                        items = batchStateFlow.value.items.map { item ->
                            if (item.studyId == nextItem.studyId) {
                                item.copy(status = BatchItemStatus.ANALYZING, errorMessage = null)
                            } else item
                        }
                    )

                    val result = repository.analyzeAndCache(
                        studyId = nextItem.studyId,
                        imageId = null,
                        language = languageFlow.value,
                        forceRefresh = true
                    )

                    result.onSuccess { analysis ->
                        batchStateFlow.value = batchStateFlow.value.copy(
                            activeStudyId = null,
                            items = batchStateFlow.value.items.map { item ->
                                if (item.studyId == nextItem.studyId) {
                                    item.copy(
                                        status = BatchItemStatus.COMPLETED,
                                        priority = analysis.priorityEnum(),
                                        finding = analysis.finding,
                                        score = analysis.score,
                                        errorMessage = null
                                    )
                                } else item
                            }
                        )
                        tickFlow.value = System.currentTimeMillis()
                    }.onFailure { err ->
                        val msg = err.message?.takeIf { it.isNotBlank() }
                            ?: t("Could not complete the Gemini review.")
                        batchStateFlow.value = batchStateFlow.value.copy(
                            activeStudyId = null,
                            items = batchStateFlow.value.items.map { item ->
                                if (item.studyId == nextItem.studyId) {
                                    item.copy(
                                        status = BatchItemStatus.FAILED,
                                        errorMessage = msg
                                    )
                                } else item
                            }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                val updatedItems = if (batchCancelRequested) {
                    batchStateFlow.value.items.map { item ->
                        if (item.status == BatchItemStatus.QUEUED || item.status == BatchItemStatus.ANALYZING) {
                            item.copy(status = BatchItemStatus.CANCELLED)
                        } else item
                    }
                } else {
                    batchStateFlow.value.items
                }
                batchStateFlow.value = batchStateFlow.value.copy(
                    items = updatedItems,
                    isRunning = false,
                    activeStudyId = null
                )
                if (batchCancelRequested) {
                    notify(t("Batch analysis stopped"), ToastTone.INFO)
                } else if (updatedItems.isNotEmpty()) {
                    val failCount = updatedItems.count { it.status == BatchItemStatus.FAILED }
                    val tone = if (failCount > 0) ToastTone.INFO else ToastTone.SUCCESS
                    notify(t("Batch AI analysis complete"), tone)
                }
            }
        }
    }

    fun cancelBatchProcessing() {
        batchCancelRequested = true
        batchJob?.cancel()
        batchStateFlow.value = batchStateFlow.value.copy(
            isRunning = false,
            activeStudyId = null,
            items = batchStateFlow.value.items.map { item ->
                if (item.status == BatchItemStatus.QUEUED || item.status == BatchItemStatus.ANALYZING) {
                    item.copy(status = BatchItemStatus.CANCELLED)
                } else item
            }
        )
    }

    fun retryFailedBatchItems() {
        val current = batchStateFlow.value
        val hasRetryable = current.items.any {
            it.status == BatchItemStatus.FAILED || it.status == BatchItemStatus.CANCELLED
        }
        if (!hasRetryable) return
        batchStateFlow.value = current.copy(
            items = current.items.map { item ->
                if (item.status == BatchItemStatus.FAILED || item.status == BatchItemStatus.CANCELLED) {
                    item.copy(status = BatchItemStatus.QUEUED, errorMessage = null)
                } else item
            }
        )
        ensureBatchWorkerRunning()
    }

    fun toggleBatchCardExpanded() {
        batchStateFlow.value = batchStateFlow.value.copy(
            isExpanded = !batchStateFlow.value.isExpanded
        )
    }

    fun dismissBatchSummary() {
        if (!batchStateFlow.value.isRunning) {
            batchStateFlow.value = BatchProcessingState()
        }
    }

    fun selectStudy(studyId: String) {
        selectedStudyIdFlow.value = studyId
        viewedImageIdFlow.value = null
        aiErrorFlow.value = ""
        guidelineResultFlow.value = null
        guidelineErrorFlow.value = ""
        val study = allStudiesFlow.value.firstOrNull { it.id == studyId }
        val cached = repository.getCachedAnalysis(studyId, null)
        val inBatchQueue = batchStateFlow.value.let { b ->
            b.isRunning && b.items.any {
                it.studyId == studyId && (it.status == BatchItemStatus.QUEUED || it.status == BatchItemStatus.ANALYZING)
            }
        }
        if (study != null && study.aiResultJson == null && study.aiError == null && cached == null && !inBatchQueue) {
            aiLoadingFlow.value = true
            runAiAnalysis(studyId, null)
        } else {
            ++requestSequence
            aiJob?.cancel()
            aiLoadingFlow.value = false
        }
    }

    fun selectStudyImage(imageId: String) {
        val studyId = uiState.value.currentStudy?.id ?: return
        val targetId = imageId.ifBlank { null }
        viewedImageIdFlow.value = targetId
        aiErrorFlow.value = ""
        guidelineResultFlow.value = null
        guidelineErrorFlow.value = ""

        val targetItem = uiState.value.studyImages.firstOrNull {
            if (targetId == null) it.id.isBlank() else it.id == targetId
        }
        val cached = repository.getCachedAnalysis(studyId, targetId)
        val hasPersisted = !targetItem?.aiResultJson.isNullOrBlank()
        val hasError = !targetItem?.aiError.isNullOrBlank()

        if (cached != null || hasPersisted || hasError) {
            ++requestSequence
            aiJob?.cancel()
            aiLoadingFlow.value = false
        } else {
            aiLoadingFlow.value = true
            runAiAnalysis(studyId, targetId)
        }
    }

    fun runAiAnalysis(studyId: String, imageId: String?, forceRefresh: Boolean = false) {
        val seq = ++requestSequence
        aiJob?.cancel()
        aiLoadingFlow.value = true
        aiErrorFlow.value = ""
        aiJob = viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            Log.i(
                "TriageViewModel",
                "[AI_ANALYSIS_START] studyId=$studyId imageId=${imageId ?: "primary"} forceRefresh=$forceRefresh startMs=$startedAt"
            )
            try {
                val res = repository.analyzeAndCache(studyId, imageId, languageFlow.value, forceRefresh)
                if (seq != requestSequence) {
                    Log.d(
                        "TriageViewModel",
                        "[AI_ANALYSIS_SUPERSEDED] studyId=$studyId elapsedMs=${System.currentTimeMillis() - startedAt}"
                    )
                    return@launch
                }
                res.onSuccess { analysis ->
                    Log.i(
                        "TriageViewModel",
                        "[AI_ANALYSIS_OK] studyId=$studyId model=${analysis.model} elapsedMs=${System.currentTimeMillis() - startedAt}"
                    )
                    tickFlow.value = System.currentTimeMillis()
                    notify(t("Gemini report completed and saved"), ToastTone.SUCCESS)
                }.onFailure { err ->
                    val message = err.message?.takeIf { it.isNotBlank() }
                        ?: t("Could not complete the Gemini review.")
                    Log.e(
                        "TriageViewModel",
                        "[AI_ANALYSIS_FAIL] studyId=$studyId elapsedMs=${System.currentTimeMillis() - startedAt} error=$message",
                        err
                    )
                    aiErrorFlow.value = message
                    notify(message, ToastTone.REJECT)
                }
            } catch (e: CancellationException) {
                Log.d("TriageViewModel", "[AI_ANALYSIS_CANCELLED] studyId=$studyId")
                throw e
            } catch (e: Throwable) {
                if (seq == requestSequence) {
                    val message = e.message?.takeIf { it.isNotBlank() }
                        ?: t("Could not complete the Gemini review.")
                    Log.e(
                        "TriageViewModel",
                        "[AI_ANALYSIS_CRASH] studyId=$studyId elapsedMs=${System.currentTimeMillis() - startedAt} error=$message",
                        e
                    )
                    aiErrorFlow.value = message
                    notify(message, ToastTone.REJECT)
                }
            } finally {
                if (seq == requestSequence) {
                    aiLoadingFlow.value = false
                }
            }
        }
    }

    fun retryCurrentAnalysis() {
        val study = uiState.value.currentStudy ?: return
        runAiAnalysis(study.id, viewedImageIdFlow.value, forceRefresh = true)
    }

    fun openPatientHistoryDialog() {
        if (uiState.value.currentPatient != null) {
            showHistoryDialogFlow.value = true
        }
    }

    fun dismissPatientHistoryDialog() {
        if (!savingHistoryFlow.value) {
            showHistoryDialogFlow.value = false
        }
    }

    fun savePatientHistory(
        patientName: String,
        age: Int,
        sex: Sex,
        history: PatientHistory,
        reanalyze: Boolean
    ) {
        val state = uiState.value
        val patient = state.currentPatient ?: return
        val study = state.currentStudy ?: return
        viewModelScope.launch {
            savingHistoryFlow.value = true
            repository.updatePatientHistory(
                patientId = patient.id,
                patientName = patientName,
                age = age,
                sex = sex,
                history = history
            ).onSuccess {
                showHistoryDialogFlow.value = false
                if (reanalyze) {
                    notify(t("Patient history updated — re-analyzing"))
                    runAiAnalysis(study.id, viewedImageIdFlow.value, forceRefresh = true)
                } else {
                    notify(t("Patient history saved"), ToastTone.SUCCESS)
                }
            }.onFailure {
                notify(t("Could not save patient history"), ToastTone.REJECT)
            }
            savingHistoryFlow.value = false
        }
    }

    fun selectChatRole(role: ChatRole) {
        chatRoleFlow.value = role
        chatErrorFlow.value = ""
    }

    fun updateChatInput(text: String) {
        chatInputFlow.value = text
    }

    fun toggleAttachStudyContext(attach: Boolean) {
        attachStudyContextFlow.value = attach
    }

    fun clearChat() {
        chatJob?.cancel()
        chatStreamingFlow.value = false
        chatErrorFlow.value = ""
        lastFailedUserPrompt = null
        chatMessagesFlow.value = emptyList()
    }

    fun retryLastChatMessage() {
        val prompt = lastFailedUserPrompt ?: return
        sendChatMessage(promptOverride = prompt)
    }

    fun sendChatMessage(promptOverride: String? = null) {
        if (chatStreamingFlow.value) return
        val rawPrompt = (promptOverride ?: chatInputFlow.value).trim()
        if (rawPrompt.isEmpty()) return

        val role = chatRoleFlow.value
        val language = languageFlow.value
        val priorHistory = chatMessagesFlow.value.filter { !it.isStreaming }
        val activeStudy = uiState.value.currentStudy
        val activeAnalysis = uiState.value.aiResult
        val activePatient = uiState.value.currentPatient
        val historyContext = uiState.value.currentPatientHistory.toPromptContext(
            age = activePatient?.age,
            sex = Sex.fromLabel(activePatient?.sex)
        )
        val contextSummary = if (attachStudyContextFlow.value && activeStudy != null) {
            buildString {
                append("Patient code: ${activeStudy.patientCode}; Priority: ${activeStudy.priority}; ")
                append("Finding: ${activeAnalysis?.finding ?: activeStudy.finding} (${activeAnalysis?.score ?: activeStudy.score}%). ")
                if (historyContext.isNotBlank()) append("Clinical history: $historyContext. ")
                activeAnalysis?.summary?.takeIf { it.isNotBlank() }?.let { append("AI summary: $it") }
            }
        } else {
            null
        }

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = rawPrompt,
            role = role,
            modelUsed = role.modelName
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderAssistant = ChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            role = role,
            modelUsed = role.modelName,
            isStreaming = true
        )

        if (promptOverride == null) {
            chatInputFlow.value = ""
        }
        chatErrorFlow.value = ""
        lastFailedUserPrompt = null
        chatMessagesFlow.value = priorHistory + userMsg + placeholderAssistant
        chatStreamingFlow.value = true

        chatJob = viewModelScope.launch {
            try {
                repository.streamChatMessage(
                    role = role,
                    history = priorHistory,
                    userPrompt = rawPrompt,
                    studyContext = contextSummary,
                    language = language
                ).collect { event ->
                    when (event) {
                        is ChatStreamEvent.Chunk -> {
                            chatMessagesFlow.value = chatMessagesFlow.value.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(
                                        text = event.accumulatedText,
                                        grounding = event.grounding ?: msg.grounding,
                                        isStreaming = true
                                    )
                                } else msg
                            }
                        }
                        is ChatStreamEvent.Completed -> {
                            chatMessagesFlow.value = chatMessagesFlow.value.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(
                                        text = event.finalText,
                                        grounding = event.grounding ?: msg.grounding,
                                        isStreaming = false
                                    )
                                } else msg
                            }
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("TriageViewModel", "Gemini chat timed out", e)
                lastFailedUserPrompt = rawPrompt
                chatMessagesFlow.value = chatMessagesFlow.value.filterNot { it.id == assistantMsgId }
                chatErrorFlow.value = "Gemini response timed out after 60 seconds. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TriageViewModel", "Gemini chat failed", e)
                lastFailedUserPrompt = rawPrompt
                chatMessagesFlow.value = chatMessagesFlow.value.filterNot { it.id == assistantMsgId }
                chatErrorFlow.value = e.localizedMessage ?: "Failed to get response from Gemini."
            } finally {
                chatStreamingFlow.value = false
            }
        }
    }

    fun lookupGuidelinesForCurrentFinding() {
        val study = uiState.value.currentStudy ?: return
        val finding = uiState.value.aiResult?.finding?.takeIf { it.isNotBlank() } ?: study.finding
        if (guidelineLoadingFlow.value) return

        viewModelScope.launch {
            guidelineLoadingFlow.value = true
            guidelineErrorFlow.value = ""
            try {
                val res = repository.lookupClinicalGuidelines(finding, languageFlow.value)
                res.onSuccess { result ->
                    guidelineResultFlow.value = result
                }.onFailure { err ->
                    guidelineErrorFlow.value = err.localizedMessage ?: "Could not search clinical guidelines."
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                guidelineLoadingFlow.value = false
            }
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun updatePatientSearchQuery(query: String) {
        patientSearchQueryFlow.value = query
    }

    fun setFilterPriority(priority: Priority?) {
        filterPriorityFlow.value = priority
    }

    fun toggleShowArchivedCases() {
        showArchivedCasesFlow.value = !showArchivedCasesFlow.value
    }

    fun setCurrentStudyArchived(archived: Boolean) {
        val study = uiState.value.currentStudy ?: return
        viewModelScope.launch {
            repository.setStudyArchived(study.id, archived)
                .onSuccess {
                    if (archived && !showArchivedCasesFlow.value) {
                        val remainingActive = allStudiesFlow.value.firstOrNull {
                            it.id != study.id && !isEffectivelyArchived(it, System.currentTimeMillis())
                        }
                        if (remainingActive != null) {
                            selectedStudyIdFlow.value = remainingActive.id
                            viewedImageIdFlow.value = null
                        }
                    }
                    notify(
                        if (archived) t("Case archived") else t("Case restored to active triage"),
                        ToastTone.INFO
                    )
                }
        }
    }

    fun refreshQueue() {
        searchQueryFlow.value = ""
        filterPriorityFlow.value = null
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.autoArchiveOldStudies(now)
        }
        tickFlow.value = now
        notify(t("Queue refreshed"))
    }

    private fun isEffectivelyArchived(study: StudyEntity, nowMillis: Long): Boolean =
        study.isArchived ||
            (study.archivedAtMillis == null && (nowMillis - study.createdAtMillis) > AUTO_ARCHIVE_AGE_MILLIS)

    fun setShowHeatmap(show: Boolean) {
        showHeatmapFlow.value = show
    }

    fun setRegionOpacity(value: Float) {
        regionOpacityFlow.value = value.coerceIn(0f, 1f)
    }

    fun adjustZoom(delta: Int) {
        zoomPercentFlow.value = (zoomPercentFlow.value + delta).coerceIn(80, 140)
    }

    fun resetZoom() {
        zoomPercentFlow.value = 100
    }

    fun setBrightness(percent: Int) {
        brightnessPercentFlow.value = percent.coerceIn(70, 140)
    }

    fun setContrast(percent: Int) {
        contrastPercentFlow.value = percent.coerceIn(70, 140)
    }

    fun resetImageControls() {
        brightnessPercentFlow.value = 100
        contrastPercentFlow.value = 100
        zoomPercentFlow.value = 100
    }

    fun clearAiOverlay() {
        showHeatmapFlow.value = false
        regionOpacityFlow.value = 0f
    }

    fun confirmCurrentCase() {
        val study = uiState.value.currentStudy ?: return
        val diagnosis = uiState.value.aiResult?.finding ?: study.finding
        applyDecision(study, ReviewDecisionStatus.Confirmed, diagnosis, "")
        notify("${study.patientCode} · ${t("Case confirmed")}", ToastTone.SUCCESS)
    }

    fun rejectCurrentCase() {
        val study = uiState.value.currentStudy ?: return
        val diagnosis = uiState.value.aiResult?.finding ?: study.finding
        applyDecision(study, ReviewDecisionStatus.Rejected, diagnosis, "")
        notify("${study.patientCode} · ${t("Case rejected")}", ToastTone.REJECT)
    }

    fun openModifyDialog() {
        showModifyDialogFlow.value = true
    }

    fun dismissModifyDialog() {
        showModifyDialogFlow.value = false
    }

    fun updateModifyDiagnosis(diagnosis: String) {
        modifyDiagnosisFlow.value = diagnosis
    }

    fun updateModifyNotes(notes: String) {
        modifyNotesFlow.value = notes
    }

    fun saveModifiedDecision() {
        val study = uiState.value.currentStudy ?: return
        val diagnosis = modifyDiagnosisFlow.value
        val note = modifyNotesFlow.value.trim()
        applyDecision(study, ReviewDecisionStatus.Modified, diagnosis, note)
        showModifyDialogFlow.value = false
        notify("${t("Diagnosis modified")}: ${t(diagnosis)}", ToastTone.INFO)
    }

    private fun applyDecision(
        study: StudyEntity,
        status: ReviewDecisionStatus,
        diagnosis: String,
        note: String
    ) {
        val timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        viewModelScope.launch {
            repository.saveDecision(study.id, status, diagnosis, note, timeLabel)
            tickFlow.value = System.currentTimeMillis()
        }
    }

    fun undoDecision() {
        val study = uiState.value.currentStudy ?: return
        viewModelScope.launch {
            repository.clearDecision(study)
            tickFlow.value = System.currentTimeMillis()
            notify(t("Decision cleared"))
        }
    }

    fun onPickAdditionalImage(uri: Uri) {
        val state = uiState.value
        if (state.currentStudy == null || state.aiLoading || state.savingAdditionalImage) return
        viewModelScope.launch {
            repository.validateAndCopyPickedImage(uri)
                .onSuccess { (name, path) ->
                    pendingAdditionalImageFlow.value = PendingPickedImage(name, path, File(path).length())
                }
                .onFailure { err ->
                    notify(t(err.message ?: "Invalid image"), ToastTone.REJECT)
                }
        }
    }

    fun dismissAdditionalImageModal() {
        if (!savingAdditionalImageFlow.value) {
            pendingAdditionalImageFlow.value = null
        }
    }

    fun saveAdditionalImageWithDetails(details: ImageDetails) {
        val pending = pendingAdditionalImageFlow.value ?: return
        val study = uiState.value.currentStudy ?: return
        viewModelScope.launch {
            savingAdditionalImageFlow.value = true
            repository.addStudyImage(
                studyId = study.id,
                imageName = pending.displayName,
                imagePath = pending.localPath,
                details = details
            ).onSuccess { savedImg ->
                pendingAdditionalImageFlow.value = null
                viewedImageIdFlow.value = savedImg.id
                aiLoadingFlow.value = true
                notify(t("Additional image added — AI analysis started"))
                runAiAnalysis(study.id, savedImg.id)
            }.onFailure {
                notify(t("The additional image could not be saved"), ToastTone.REJECT)
            }
            savingAdditionalImageFlow.value = false
        }
    }

    fun generateReportFile(onReady: (File) -> Unit) {
        val state = uiState.value
        val study = state.currentStudy ?: return
        val analysis = state.aiResult ?: return
        val viewed = state.viewedImage
        val lines = buildList {
            add("TriageRay - Gemini Report")
            val historySummary = state.currentPatientHistory.toPromptContext(
                age = state.currentPatient?.age,
                sex = Sex.fromLabel(state.currentPatient?.sex)
            )
            if (historySummary.isNotBlank()) {
                add("Clinical History: $historySummary")
            }
            viewed?.details?.let { d ->
                add("Patient code: ${d.patientCode}")
                add("Age: ${d.age}")
                add("Sex: ${d.sex.label}")
                add("Date: ${d.takenOn.ifBlank { "Not provided" }}")
                add("Image notes: ${d.notes.ifBlank { "None" }}")
            }
            add(analysis.report)
            add("Limitations: ${analysis.limitations}")
            val regionsText = analysis.regions.joinToString("; ") { "${it.label}: ${it.location}" }
                .ifBlank { "None identified" }
            add("Approximate regions: $regionsText")
            add("Case ID: ${study.patientCode}")
            add("Finding: ${study.finding}")
            add("Score: ${analysis.score}%")
            add("Priority: ${analysis.priority}")
            add("Status: ${study.status}")
            add("AI Summary: ${analysis.summary}")
            add("Notes: ${study.decisionNote?.ifBlank { "None" } ?: "None"}")
            add("")
            add("Generated: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}")
            add("")
            add("AI assists the review. The final diagnosis is the doctor's decision.")
        }.joinToString("\n")

        viewModelScope.launch {
            val safeCode = study.patientCode.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = repository.writeReportFile("TriageRay-${safeCode}-report.txt", lines)
            notify(t("Report downloaded"), ToastTone.SUCCESS)
            onReady(file)
        }
    }

    fun exportPdfReport() {
        val state = uiState.value
        val study = state.currentStudy ?: return
        val analysis = state.aiResult ?: return
        if (exportingPdfFlow.value) return

        val doctor = state.doctors.firstOrNull { it.id == study.doctorId }
        val safeCode = study.patientCode.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val fileName = "TriageRay-${safeCode}-report.pdf"

        viewModelScope.launch {
            exportingPdfFlow.value = true
            try {
                repository.generatePdfReport(
                    fileName = fileName,
                    study = study,
                    patient = state.currentPatient,
                    doctor = doctor,
                    history = state.currentPatientHistory,
                    viewedImage = state.viewedImage,
                    analysis = analysis,
                    language = state.language
                ).onSuccess { pdfFile ->
                    exportedPdfFileFlow.value = pdfFile
                }.onFailure { err ->
                    notify(err.message ?: t("Could not generate PDF report"), ToastTone.REJECT)
                }
            } finally {
                exportingPdfFlow.value = false
            }
        }
    }

    fun dismissExportPdfDialog() {
        exportedPdfFileFlow.value = null
    }

    fun saveExportedPdfToUri(destinationUri: Uri) {
        val file = exportedPdfFileFlow.value ?: return
        viewModelScope.launch {
            repository.copyFileToUri(file, destinationUri)
                .onSuccess {
                    exportedPdfFileFlow.value = null
                    notify(t("PDF report saved"), ToastTone.SUCCESS)
                }
                .onFailure {
                    notify(t("Could not save PDF file"), ToastTone.REJECT)
                }
        }
    }

    fun notifyPdfShared() {
        exportedPdfFileFlow.value = null
        notify(t("PDF report ready to share"), ToastTone.SUCCESS)
    }

    fun notifyPdfPrintStarted() {
        exportedPdfFileFlow.value = null
        notify(t("Print job started"), ToastTone.INFO)
    }

    fun notifyPdfPrintError() {
        notify(t("Printing is not supported on this device"), ToastTone.REJECT)
    }

    fun showComingSoonProfile() {
        notify(t("Profile view coming soon"))
    }

    fun notify(message: String, tone: ToastTone = ToastTone.INFO) {
        toastFlow.value = message to tone
        viewModelScope.launch {
            delay(2800L)
            if (toastFlow.value.first == message) {
                toastFlow.value = "" to ToastTone.INFO
            }
        }
    }

    private data class NavThemeHolder(
        val screen: TriageScreen,
        val origin: TriageScreen,
        val language: AppLanguage,
        val isDark: Boolean
    )

    private data class FilterAiHolder(
        val aiLoading: Boolean,
        val aiError: String,
        val searchQuery: String,
        val patientSearchQuery: String,
        val filterPriority: Priority?,
        val showArchivedCases: Boolean,
        val tickMillis: Long
    )

    private data class IntakeStateHolder(
        val doctorId: String,
        val patientCode: String,
        val patientName: String,
        val age: String,
        val sex: Sex,
        val notes: String,
        val history: PatientHistory,
        val image: PendingPickedImage?,
        val saving: Boolean,
        val error: String
    )

    private data class ViewerControlsHolder(
        val showHeatmap: Boolean,
        val regionOpacity: Float,
        val zoomPercent: Int,
        val brightnessPercent: Int,
        val contrastPercent: Int
    )

    private data class DialogToastHolder(
        val showModify: Boolean,
        val modifyDiagnosis: String,
        val modifyNotes: String,
        val showHistory: Boolean,
        val savingHistory: Boolean,
        val exportingPdf: Boolean,
        val exportedPdfFile: File?,
        val pendingAdditional: PendingPickedImage?,
        val savingAdditional: Boolean,
        val toast: Pair<String, ToastTone>
    )

    private data class ChatHolder(
        val messages: List<ChatMessage>,
        val role: ChatRole,
        val input: String,
        val streaming: Boolean,
        val error: String
    )

    private data class AiAssistantHolder(
        val chat: ChatHolder,
        val attachContext: Boolean,
        val guidelineLoading: Boolean,
        val guidelineError: String,
        val guidelineResult: GroundedGuidelineResult?
    )

    private data class BatchUiHolder(
        val intakeBatchMode: Boolean,
        val pendingImages: List<BatchPendingImage>,
        val importLoading: Boolean,
        val showStagingDialog: Boolean,
        val prefixInput: String,
        val defaultAgeInput: String,
        val doctorId: String,
        val batchState: BatchProcessingState
    )

    class Factory(private val repository: TriageRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TriageViewModel(repository) as T
    }
}
