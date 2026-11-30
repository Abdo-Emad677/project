package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.ai.AiRepository
import com.example.data.ai.ChatStreamEvent
import com.example.data.local.TriageDao
import com.example.data.report.PdfReportGenerator
import com.example.i18n.AppLanguage
import com.example.model.AUTO_ARCHIVE_AGE_MILLIS
import com.example.model.ChatMessage
import com.example.model.ChatRole
import com.example.model.DoctorEntity
import com.example.model.GroundedGuidelineResult
import com.example.model.ImageDetails
import com.example.model.MAX_IMAGE_BYTES
import com.example.model.PatientEntity
import com.example.model.PatientHistory
import com.example.model.ReviewDecisionStatus
import com.example.model.SavedAnalysis
import com.example.model.Sex
import com.example.model.StudyEntity
import com.example.model.StudyImageEntity
import com.example.model.StudyImageItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt

class TriageRepository(
    private val context: Context,
    private val dao: TriageDao,
    private val aiRepository: AiRepository
) {
    private val prefs = context.getSharedPreferences("triageray_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val analysisCache = ConcurrentHashMap<String, SavedAnalysis>()
    private val pdfReportGenerator = PdfReportGenerator(context)

    private fun scanCacheKey(studyId: String, imageId: String?): String =
        "$studyId:${imageId ?: "primary"}"

    fun getCachedAnalysis(studyId: String, imageId: String?): SavedAnalysis? =
        analysisCache[scanCacheKey(studyId, imageId)]

    fun decodePatientHistory(rawJson: String?, fallbackNotes: String = ""): PatientHistory {
        if (rawJson.isNullOrBlank()) {
            return if (fallbackNotes.isNotBlank()) PatientHistory(clinicalNotes = fallbackNotes) else PatientHistory()
        }
        val parsed = runCatching { json.decodeFromString<PatientHistory>(rawJson) }.getOrNull() ?: PatientHistory()
        return if (parsed.clinicalNotes.isBlank() && fallbackNotes.isNotBlank()) {
            parsed.copy(clinicalNotes = fallbackNotes)
        } else {
            parsed
        }
    }

    fun encodePatientHistory(history: PatientHistory): String =
        json.encodeToString(history)

    val doctors: Flow<List<DoctorEntity>> = dao.observeDoctors()
    val patients: Flow<List<PatientEntity>> = dao.observeAllPatients()
    val studies: Flow<List<StudyEntity>> = dao.observeAllStudies()

    fun observeStudyImages(studyId: String): Flow<List<StudyImageEntity>> =
        dao.observeStudyImages(studyId)

    fun getLanguage(): AppLanguage =
        AppLanguage.fromCode(prefs.getString("triageray-language", "ar"))

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString("triageray-language", language.code).apply()
    }

    fun getDarkMode(): Boolean = prefs.getBoolean("triageray-dark", false)

    fun setDarkMode(dark: Boolean) {
        prefs.edit().putBoolean("triageray-dark", dark).apply()
    }

    suspend fun ensureDoctorsSeeded() {
        if (dao.doctorCount() == 0) {
            dao.insertDoctors(
                listOf(
                    DoctorEntity("doc-1", "Dr. Ahmed Hassan", "Thoracic imaging", "AH"),
                    DoctorEntity("doc-2", "Dr. Salma Nabil", "Emergency radiology", "SN"),
                    DoctorEntity("doc-3", "Dr. Omar Khalil", "General radiology", "OK")
                )
            )
        }
    }

    suspend fun autoArchiveOldStudies(nowMillis: Long = System.currentTimeMillis()): Int = withContext(Dispatchers.IO) {
        val cutoffMillis = nowMillis - AUTO_ARCHIVE_AGE_MILLIS
        val count = dao.autoArchiveStudiesOlderThan(cutoffMillis = cutoffMillis, archivedAtMillis = nowMillis)
        if (count > 0) {
            Log.i("TriageRepository", "[AUTO_ARCHIVE] archived=$count studies older than 90 days")
        }
        count
    }

    suspend fun setStudyArchived(studyId: String, archived: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val timestamp = System.currentTimeMillis()
            dao.setStudyArchived(
                studyId = studyId,
                isArchived = archived,
                archivedAtMillis = timestamp
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun validateAndCopyPickedImage(uri: Uri): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.lowercase() ?: ""
            val displayName = queryDisplayName(uri) ?: "xray_${System.currentTimeMillis()}.jpg"
            val extOk = displayName.lowercase().let {
                it.endsWith(".png") || it.endsWith(".jpg") || it.endsWith(".jpeg") || it.endsWith(".webp")
            }
            val mimeOk = mimeType in setOf("image/png", "image/jpeg", "image/jpg", "image/webp")
            if (!mimeOk && !extOk) {
                return@withContext Result.failure(
                    IllegalArgumentException("Please upload a PNG, JPG or WebP image. DICOM must be converted to an image first.")
                )
            }

            val rawBytes = resolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(16 * 1024)
                val out = ByteArrayOutputStream()
                var totalBytes = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    totalBytes += read
                    if (totalBytes > MAX_IMAGE_BYTES) {
                        return@withContext Result.failure(
                            IllegalArgumentException("Image must be non-empty and no larger than 20 MB.")
                        )
                    }
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext Result.failure(IllegalArgumentException("Invalid image"))

            if (rawBytes.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Image must be non-empty and no larger than 20 MB.")
                )
            }

            // Resize to max 1024px and compress to JPEG on client side before saving/uploading
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext Result.failure(IllegalArgumentException("Invalid image"))
            }

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 1792 || bounds.outHeight / sampleSize > 1792) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid image"))

            val largest = max(decoded.width, decoded.height)
            val resized = if (largest > 896) {
                val ratio = 896f / largest.toFloat()
                val targetW = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val xrayDir = File(context.filesDir, "xrays").apply { mkdirs() }
            val baseName = displayName.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val outFile = File(xrayDir, "${UUID.randomUUID()}_$baseName.jpg")
            try {
                outFile.outputStream().use { output ->
                    resized.compress(Bitmap.CompressFormat.JPEG, 75, output)
                }
            } finally {
                resized.recycle()
            }

            Result.success(displayName to outFile.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }

    suspend fun createStudy(
        doctorId: String,
        patientCode: String,
        patientName: String = "",
        age: Int,
        sex: Sex,
        notes: String,
        imageName: String,
        imagePath: String,
        history: PatientHistory = PatientHistory()
    ): Result<StudyEntity> = try {
        val now = System.currentTimeMillis()
        val patientId = UUID.randomUUID().toString()
        val studyId = UUID.randomUUID().toString()
        val cleanCode = patientCode.trim()
        val cleanName = patientName.trim()
        val unifiedNotes = history.clinicalNotes.trim().ifBlank { notes.trim() }
        val normalizedHistory = history.copy(clinicalNotes = unifiedNotes)
        dao.insertPatient(
            PatientEntity(
                id = patientId,
                patientCode = cleanCode,
                patientName = cleanName,
                age = age,
                sex = sex.label,
                notes = unifiedNotes,
                clinicalHistoryJson = encodePatientHistory(normalizedHistory),
                createdAtMillis = now
            )
        )
        val study = StudyEntity(
            id = studyId,
            patientId = patientId,
            patientCode = cleanCode,
            doctorId = doctorId,
            imageName = imageName,
            imagePath = imagePath,
            status = "queued",
            priority = "Low",
            finding = "Awaiting Gemini",
            score = 0,
            createdAtMillis = now
        )
        dao.insertStudy(study)
        Result.success(study)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updatePatientHistory(
        patientId: String,
        patientName: String = "",
        age: Int,
        sex: Sex,
        history: PatientHistory
    ): Result<Unit> = try {
        val cleanNotes = history.clinicalNotes.trim()
        val normalizedHistory = history.copy(clinicalNotes = cleanNotes)
        dao.updatePatientHistory(
            patientId = patientId,
            patientName = patientName.trim(),
            age = age,
            sex = sex.label,
            notes = cleanNotes,
            clinicalHistoryJson = encodePatientHistory(normalizedHistory)
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addStudyImage(
        studyId: String,
        imageName: String,
        imagePath: String,
        details: ImageDetails
    ): Result<StudyImageEntity> = try {
        val entity = StudyImageEntity(
            id = UUID.randomUUID().toString(),
            studyId = studyId,
            imageName = imageName,
            imagePath = imagePath,
            patientCode = details.patientCode.trim(),
            patientAge = details.age.trim().toIntOrNull(),
            patientSex = details.sex.label,
            takenOn = details.takenOn.trim(),
            imageNotes = details.notes.trim(),
            createdAtMillis = System.currentTimeMillis()
        )
        dao.insertStudyImage(entity)
        Result.success(entity)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun analyzeAndCache(
        studyId: String,
        imageId: String?,
        language: AppLanguage,
        forceRefresh: Boolean = false
    ): Result<SavedAnalysis> {
        val cacheKey = scanCacheKey(studyId, imageId)
        if (forceRefresh) {
            analysisCache.remove(cacheKey)
        } else {
            analysisCache[cacheKey]?.let {
                Log.d("TriageRepository", "[CACHE_HIT_MEMORY] key=$cacheKey")
                return Result.success(it)
            }
        }

        return try {
            val study = dao.getStudyById(studyId) ?: return Result.failure(IllegalStateException("Study not found"))
            val patient = dao.getPatientById(study.patientId)
            val patientHistory = decodePatientHistory(patient?.clinicalHistoryJson, patient?.notes.orEmpty())

            if (imageId == null) {
                if (!forceRefresh) {
                    study.aiResultJson?.let { cached ->
                        val decoded = json.decodeFromString<SavedAnalysis>(cached)
                        analysisCache[cacheKey] = decoded
                        Log.d("TriageRepository", "[CACHE_HIT_ROOM] key=$cacheKey")
                        return Result.success(decoded)
                    }
                } else {
                    dao.clearStudyError(studyId)
                }
                val clinicalContext = patientHistory.toPromptContext(
                    age = patient?.age,
                    sex = Sex.fromLabel(patient?.sex)
                )
                val result = aiRepository.analyzeStudyImage(
                    studyId = studyId,
                    imageId = null,
                    imagePath = study.imagePath,
                    patientCode = study.patientCode,
                    language = language,
                    patientContext = clinicalContext
                )
                result.onSuccess { analysis ->
                    analysisCache[cacheKey] = analysis
                    val encoded = json.encodeToString(analysis)
                    dao.updateStudyAnalysis(
                        studyId = studyId,
                        provider = analysis.provider,
                        model = analysis.model,
                        summary = analysis.summary,
                        aiFinding = analysis.finding,
                        aiPriority = analysis.priority,
                        resultJson = encoded,
                        score = analysis.score
                    )
                }.onFailure { err ->
                    dao.updateStudyError(studyId, err.message ?: "Could not complete the Gemini review.")
                }
                result
            } else {
                val img = dao.getStudyImageById(imageId) ?: return Result.failure(IllegalStateException("Image not found"))
                if (!forceRefresh) {
                    img.aiResultJson?.let { cached ->
                        val decoded = json.decodeFromString<SavedAnalysis>(cached)
                        analysisCache[cacheKey] = decoded
                        Log.d("TriageRepository", "[CACHE_HIT_ROOM] key=$cacheKey")
                        return Result.success(decoded)
                    }
                } else {
                    dao.clearImageError(imageId)
                }
                val effectiveHistory = if (img.imageNotes.isNotBlank() && img.imageNotes != patientHistory.clinicalNotes) {
                    val combinedNotes = listOf(patientHistory.clinicalNotes, img.imageNotes)
                        .filter { it.isNotBlank() }
                        .joinToString(" | ")
                    patientHistory.copy(clinicalNotes = combinedNotes)
                } else {
                    patientHistory
                }
                val clinicalContext = effectiveHistory.toPromptContext(
                    age = img.patientAge ?: patient?.age,
                    sex = if (img.patientSex.isNotBlank()) Sex.fromLabel(img.patientSex) else Sex.fromLabel(patient?.sex)
                )
                val result = aiRepository.analyzeStudyImage(
                    studyId = studyId,
                    imageId = imageId,
                    imagePath = img.imagePath,
                    patientCode = img.patientCode.ifBlank { study.patientCode },
                    language = language,
                    patientContext = clinicalContext
                )
                result.onSuccess { analysis ->
                    analysisCache[cacheKey] = analysis
                    val encoded = json.encodeToString(analysis)
                    dao.updateImageAnalysis(imageId, encoded)
                }.onFailure { err ->
                    dao.updateImageError(imageId, err.message ?: "Could not complete the Gemini review.")
                }
                result
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("TriageRepository", "[ANALYZE_CACHE_EXCEPTION] key=$cacheKey", e)
            Result.failure(e)
        }
    }

    fun streamChatMessage(
        role: ChatRole,
        history: List<ChatMessage>,
        userPrompt: String,
        studyContext: String?,
        language: AppLanguage
    ): Flow<ChatStreamEvent> =
        aiRepository.streamChatMessage(role, history, userPrompt, studyContext, language)

    suspend fun lookupClinicalGuidelines(
        finding: String,
        language: AppLanguage
    ): Result<GroundedGuidelineResult> =
        aiRepository.lookupClinicalGuidelines(finding, language)

    fun decodeAnalysis(rawJson: String?): SavedAnalysis? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<SavedAnalysis>(rawJson) }.getOrNull()
    }

    suspend fun saveDecision(
        studyId: String,
        status: ReviewDecisionStatus,
        diagnosis: String,
        note: String,
        timeLabel: String
    ) {
        dao.updateStudyDecision(
            studyId = studyId,
            status = status.dbValue,
            finding = diagnosis,
            decisionDiagnosis = diagnosis,
            decisionNote = note,
            decisionTime = timeLabel
        )
    }

    suspend fun clearDecision(study: StudyEntity) {
        val restoredFinding = study.aiFinding ?: "Awaiting Gemini"
        val restoredStatus = if (study.aiResultJson != null) "done" else "queued"
        dao.updateStudyDecision(
            studyId = study.id,
            status = restoredStatus,
            finding = restoredFinding,
            decisionDiagnosis = null,
            decisionNote = null,
            decisionTime = null
        )
    }

    suspend fun writeReportFile(fileName: String, content: String): File = withContext(Dispatchers.IO) {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, fileName)
        file.writeText(content)
        file
    }

    suspend fun generatePdfReport(
        fileName: String,
        study: StudyEntity,
        patient: PatientEntity?,
        doctor: DoctorEntity?,
        history: PatientHistory,
        viewedImage: StudyImageItem?,
        analysis: SavedAnalysis,
        language: AppLanguage
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val file = pdfReportGenerator.generate(
                fileName = fileName,
                study = study,
                patient = patient,
                doctor = doctor,
                history = history,
                viewedImage = viewedImage,
                analysis = analysis,
                language = language
            )
            Result.success(file)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("TriageRepository", "Failed to generate PDF report", e)
            Result.failure(e)
        }
    }

    suspend fun copyFileToUri(sourceFile: File, destinationUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val out = context.contentResolver.openOutputStream(destinationUri)
                ?: return@withContext Result.failure(IllegalStateException("Unable to open destination file."))
            out.use { output ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(output)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("TriageRepository", "Failed to copy PDF to destination URI", e)
            Result.failure(e)
        }
    }
}
