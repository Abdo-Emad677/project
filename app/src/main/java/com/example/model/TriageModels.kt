package com.example.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeParseException

enum class Priority(val rank: Int) {
    High(0),
    Medium(1),
    Low(2);

    companion object {
        fun fromRaw(raw: String?): Priority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: Low
    }
}

enum class Sex(val label: String) {
    PreferNotToSay("Prefer not to say"),
    Female("Female"),
    Male("Male"),
    Other("Other");

    companion object {
        fun fromLabel(raw: String?): Sex =
            entries.firstOrNull { it.label == raw } ?: PreferNotToSay
    }
}

enum class ReviewDecisionStatus(val dbValue: String) {
    Confirmed("confirmed"),
    Rejected("rejected"),
    Modified("modified");

    companion object {
        fun fromDb(raw: String?): ReviewDecisionStatus? =
            entries.firstOrNull { it.dbValue == raw }
    }
}

enum class SmokingStatus(val label: String) {
    Unknown("Unknown"),
    Never("Never smoked"),
    Former("Former smoker"),
    Current("Current smoker");

    companion object {
        fun fromLabel(raw: String?): SmokingStatus =
            entries.firstOrNull { it.label == raw } ?: Unknown
    }
}

enum class SymptomDuration(val label: String) {
    Unspecified("Not specified"),
    LessThan3Days("< 3 days"),
    ThreeToSevenDays("3–7 days"),
    OneToFourWeeks("1–4 weeks"),
    MoreThanOneMonth("> 1 month"),
    Chronic("Chronic / Ongoing");

    companion object {
        fun fromLabel(raw: String?): SymptomDuration =
            entries.firstOrNull { it.label == raw } ?: Unspecified
    }
}

@Serializable
data class PatientHistory(
    val symptoms: List<String> = emptyList(),
    val symptomDuration: String = SymptomDuration.Unspecified.label,
    val smokingStatus: String = SmokingStatus.Unknown.label,
    val chronicConditions: List<String> = emptyList(),
    val priorSurgeriesOrTb: List<String> = emptyList(),
    val priorHistoryDetails: String = "",
    val clinicalNotes: String = ""
) {
    fun hasAnyClinicalData(): Boolean =
        symptoms.isNotEmpty() ||
            (symptomDuration.isNotBlank() && symptomDuration != SymptomDuration.Unspecified.label) ||
            (smokingStatus.isNotBlank() && smokingStatus != SmokingStatus.Unknown.label) ||
            chronicConditions.isNotEmpty() ||
            priorSurgeriesOrTb.isNotEmpty() ||
            priorHistoryDetails.isNotBlank() ||
            clinicalNotes.isNotBlank()

    fun toPromptContext(age: Int?, sex: Sex): String {
        val parts = mutableListOf<String>()
        val demo = buildList {
            age?.takeIf { it >= 0 }?.let { add("${it}yo") }
            if (sex != Sex.PreferNotToSay) add(sex.label)
        }.joinToString(" ")
        if (demo.isNotBlank()) parts.add("Patient: $demo")

        if (symptoms.isNotEmpty()) {
            val dur = symptomDuration.takeIf { it.isNotBlank() && it != SymptomDuration.Unspecified.label }
            val symText = symptoms.joinToString(", ") + (dur?.let { " ($it)" } ?: "")
            parts.add("Symptoms: $symText")
        } else if (symptomDuration.isNotBlank() && symptomDuration != SymptomDuration.Unspecified.label) {
            parts.add("Symptom duration: $symptomDuration")
        }

        if (smokingStatus.isNotBlank() && smokingStatus != SmokingStatus.Unknown.label) {
            parts.add("Smoking: $smokingStatus")
        }

        if (chronicConditions.isNotEmpty()) {
            parts.add("Chronic conditions: ${chronicConditions.joinToString(", ")}")
        }

        val priorItems = buildList {
            addAll(priorSurgeriesOrTb)
            priorHistoryDetails.trim().takeIf { it.isNotBlank() }?.let { add(it.take(80)) }
        }
        if (priorItems.isNotEmpty()) {
            parts.add("Prior: ${priorItems.joinToString(", ")}")
        }

        clinicalNotes.trim().takeIf { it.isNotBlank() }?.let {
            parts.add("Notes: ${it.take(140)}")
        }

        return parts.joinToString("; ")
    }

    companion object {
        val SYMPTOM_OPTIONS = listOf(
            "Cough",
            "Fever",
            "Shortness of breath",
            "Chest pain",
            "Hemoptysis",
            "Fatigue / Weight loss",
            "Routine screening"
        )

        val CHRONIC_CONDITION_OPTIONS = listOf(
            "Asthma",
            "COPD",
            "Diabetes",
            "Heart Disease",
            "Hypertension",
            "Immunocompromised"
        )

        val PRIOR_HISTORY_OPTIONS = listOf(
            "Prior TB",
            "TB exposure",
            "Thoracic surgery",
            "Prior pneumonia"
        )
    }
}

@Entity(tableName = "triage_doctors")
data class DoctorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val specialty: String,
    val initials: String
)

@Entity(tableName = "triage_patients")
data class PatientEntity(
    @PrimaryKey val id: String,
    val patientCode: String,
    val patientName: String = "",
    val age: Int,
    val sex: String,
    val notes: String,
    val clinicalHistoryJson: String = "",
    val createdAtMillis: Long
)

@Entity(
    tableName = "triage_studies",
    indices = [
        Index(value = ["createdAtMillis"]),
        Index(value = ["priority"])
    ]
)
data class StudyEntity(
    @PrimaryKey val id: String,
    val patientId: String,
    val patientCode: String,
    val doctorId: String,
    val imageName: String,
    val imagePath: String,
    val status: String = "queued",
    val priority: String = Priority.Low.name,
    val finding: String = "Awaiting Gemini",
    val score: Int = 0,
    val aiProvider: String? = null,
    val aiModel: String? = null,
    val aiSummary: String? = null,
    val aiFinding: String? = null,
    val aiPriority: String? = null,
    val aiResultJson: String? = null,
    val aiError: String? = null,
    val decisionDiagnosis: String? = null,
    val decisionNote: String? = null,
    val decisionTime: String? = null,
    val isArchived: Boolean = false,
    val archivedAtMillis: Long? = null,
    val createdAtMillis: Long
)

@Entity(
    tableName = "triage_study_images",
    foreignKeys = [
        ForeignKey(
            entity = StudyEntity::class,
            parentColumns = ["id"],
            childColumns = ["studyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["studyId", "createdAtMillis"])]
)
data class StudyImageEntity(
    @PrimaryKey val id: String,
    val studyId: String,
    val imageName: String,
    val imagePath: String,
    val patientCode: String,
    val patientAge: Int?,
    val patientSex: String,
    val takenOn: String,
    val imageNotes: String,
    val aiResultJson: String? = null,
    val aiError: String? = null,
    val createdAtMillis: Long
)

@Serializable
data class FindingScore(
    val finding: String,
    val probability: Int
)

@Serializable
data class SuspiciousRegion(
    val label: String,
    val location: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

@Serializable
data class SavedAnalysis(
    val summary: String,
    val report: String,
    val priority: String,
    val finding: String,
    val findings: List<FindingScore>,
    val regions: List<SuspiciousRegion>,
    val limitations: String,
    val provider: String = "Gemini",
    val model: String = "Sample preview",
    val score: Int = 0,
    val isSamplePlaceholder: Boolean = false
) {
    fun priorityEnum(): Priority = Priority.fromRaw(priority)

    fun validatedRegions(): List<SuspiciousRegion> =
        regions.take(8).filter { r ->
            r.x >= 0f && r.y >= 0f && r.width > 0f && r.height > 0f &&
                (r.x + r.width) <= 1000f && (r.y + r.height) <= 1000f
        }
}

data class ImageDetails(
    val patientCode: String = "",
    val age: String = "",
    val sex: Sex = Sex.PreferNotToSay,
    val takenOn: String = "",
    val notes: String = ""
)

const val IMAGE_TITLE_MAX = 60
const val IMAGE_NOTES_MAX = 1000
const val MAX_IMAGE_BYTES = 20L * 1024L * 1024L
const val MAX_BATCH_IMAGES = 15
const val AUTO_ARCHIVE_DAYS = 90
const val AUTO_ARCHIVE_AGE_MILLIS = 90L * 24L * 60L * 60L * 1000L

fun validateImageDetails(details: ImageDetails, today: LocalDate = LocalDate.now()): String? {
    val code = details.patientCode.trim()
    if (code.isEmpty()) return "Enter the patient code."
    if (code.length > IMAGE_TITLE_MAX) return "The patient code is too long."
    val ageInt = details.age.trim().toIntOrNull()
    if (details.age.isBlank() || ageInt == null || ageInt < 0 || ageInt > 130) {
        return "Enter an age between 0 and 130."
    }
    if (details.notes.trim().length > IMAGE_NOTES_MAX) return "Notes are too long."
    if (details.takenOn.isNotBlank()) {
        val parsed = try {
            LocalDate.parse(details.takenOn.trim())
        } catch (_: DateTimeParseException) {
            null
        } ?: return "Enter a valid date."
        if (parsed.isAfter(today)) return "The date cannot be in the future."
    }
    return null
}

data class StudyImageItem(
    val id: String,
    val name: String,
    val imagePath: String,
    val details: ImageDetails? = null,
    val aiResultJson: String? = null,
    val aiError: String? = null
)

data class QueueCase(
    val studyId: String,
    val patientCode: String,
    val patientName: String = "",
    val finding: String,
    val score: Int,
    val waitMinutes: Int,
    val priority: Priority,
    val decision: ReviewDecisionStatus? = null,
    val decisionDiagnosis: String? = null,
    val decisionNote: String? = null,
    val decisionTime: String? = null,
    val hasAiResult: Boolean = false,
    val isArchived: Boolean = false
)

data class RecentPatientScanSummary(
    val studyId: String,
    val patientCode: String,
    val patientName: String = "",
    val age: Int?,
    val sex: Sex,
    val doctorName: String,
    val doctorInitials: String,
    val imagePath: String,
    val imageName: String,
    val finding: String,
    val aiSummary: String?,
    val score: Int,
    val hasAiResult: Boolean,
    val priority: Priority,
    val decision: ReviewDecisionStatus? = null,
    val decisionDiagnosis: String? = null,
    val createdAtMillis: Long,
    val waitMinutes: Int,
    val isArchived: Boolean = false
)

enum class BatchItemStatus {
    QUEUED,
    ANALYZING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class BatchPendingImage(
    val id: String,
    val displayName: String,
    val localPath: String,
    val fileSizeBytes: Long,
    val patientCode: String
)

data class BatchQueueItem(
    val studyId: String,
    val patientCode: String,
    val imageName: String,
    val imagePath: String,
    val status: BatchItemStatus = BatchItemStatus.QUEUED,
    val priority: Priority? = null,
    val finding: String? = null,
    val score: Int? = null,
    val errorMessage: String? = null
)

data class BatchProcessingState(
    val items: List<BatchQueueItem> = emptyList(),
    val isRunning: Boolean = false,
    val isExpanded: Boolean = true,
    val activeStudyId: String? = null
) {
    val totalCount: Int get() = items.size
    val completedCount: Int get() = items.count { it.status == BatchItemStatus.COMPLETED }
    val failedCount: Int get() = items.count { it.status == BatchItemStatus.FAILED }
    val cancelledCount: Int get() = items.count { it.status == BatchItemStatus.CANCELLED }
    val queuedCount: Int get() = items.count { it.status == BatchItemStatus.QUEUED }
    val finishedCount: Int get() = items.count {
        it.status == BatchItemStatus.COMPLETED || it.status == BatchItemStatus.FAILED
    }
    val hasRetryable: Boolean get() = failedCount > 0 || cancelledCount > 0
    val isAllFinished: Boolean get() = items.isNotEmpty() && !isRunning && queuedCount == 0 && activeStudyId == null
    val progressFraction: Float
        get() = if (totalCount == 0) 0f else finishedCount.toFloat() / totalCount.toFloat()
}

