package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.model.DoctorEntity
import com.example.model.PatientEntity
import com.example.model.StudyEntity
import com.example.model.StudyImageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TriageDao {
    @Query("SELECT * FROM triage_doctors ORDER BY name ASC")
    fun observeDoctors(): Flow<List<DoctorEntity>>

    @Query("SELECT COUNT(*) FROM triage_doctors")
    suspend fun doctorCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDoctors(doctors: List<DoctorEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatient(patient: PatientEntity)

    @Query("SELECT * FROM triage_patients ORDER BY createdAtMillis DESC")
    fun observeAllPatients(): Flow<List<PatientEntity>>

    @Query("SELECT * FROM triage_patients WHERE id = :patientId LIMIT 1")
    suspend fun getPatientById(patientId: String): PatientEntity?

    @Query("UPDATE triage_patients SET patientName = :patientName, age = :age, sex = :sex, notes = :notes, clinicalHistoryJson = :clinicalHistoryJson WHERE id = :patientId")
    suspend fun updatePatientHistory(
        patientId: String,
        patientName: String,
        age: Int,
        sex: String,
        notes: String,
        clinicalHistoryJson: String
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudy(study: StudyEntity)

    @Query("SELECT * FROM triage_studies ORDER BY createdAtMillis DESC")
    fun observeAllStudies(): Flow<List<StudyEntity>>

    @Query("SELECT * FROM triage_studies WHERE id = :studyId LIMIT 1")
    suspend fun getStudyById(studyId: String): StudyEntity?

    @Query(
        """
        UPDATE triage_studies
        SET aiProvider = :provider,
            aiModel = :model,
            aiSummary = :summary,
            aiFinding = :aiFinding,
            aiPriority = :aiPriority,
            aiResultJson = :resultJson,
            aiError = NULL,
            status = CASE WHEN status = 'queued' THEN 'done' ELSE status END,
            priority = :aiPriority,
            finding = CASE WHEN status IN ('confirmed', 'rejected', 'modified') THEN finding ELSE :aiFinding END,
            score = :score
        WHERE id = :studyId
        """
    )
    suspend fun updateStudyAnalysis(
        studyId: String,
        provider: String,
        model: String,
        summary: String,
        aiFinding: String,
        aiPriority: String,
        resultJson: String,
        score: Int
    )

    @Query("UPDATE triage_studies SET aiError = :error WHERE id = :studyId")
    suspend fun updateStudyError(studyId: String, error: String)

    @Query("UPDATE triage_studies SET aiError = NULL WHERE id = :studyId")
    suspend fun clearStudyError(studyId: String)

    @Query(
        """
        UPDATE triage_studies
        SET status = :status,
            finding = :finding,
            decisionDiagnosis = :decisionDiagnosis,
            decisionNote = :decisionNote,
            decisionTime = :decisionTime
        WHERE id = :studyId
        """
    )
    suspend fun updateStudyDecision(
        studyId: String,
        status: String,
        finding: String,
        decisionDiagnosis: String?,
        decisionNote: String?,
        decisionTime: String?
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyImage(image: StudyImageEntity)

    @Query("SELECT * FROM triage_study_images WHERE studyId = :studyId ORDER BY createdAtMillis ASC")
    fun observeStudyImages(studyId: String): Flow<List<StudyImageEntity>>

    @Query("SELECT * FROM triage_study_images WHERE id = :imageId LIMIT 1")
    suspend fun getStudyImageById(imageId: String): StudyImageEntity?

    @Query("UPDATE triage_study_images SET aiResultJson = :resultJson, aiError = NULL WHERE id = :imageId")
    suspend fun updateImageAnalysis(imageId: String, resultJson: String)

    @Query("UPDATE triage_study_images SET aiError = :error WHERE id = :imageId")
    suspend fun updateImageError(imageId: String, error: String)

    @Query("UPDATE triage_study_images SET aiError = NULL WHERE id = :imageId")
    suspend fun clearImageError(imageId: String)

    @Query(
        """
        UPDATE triage_studies
        SET isArchived = 1,
            archivedAtMillis = :archivedAtMillis
        WHERE createdAtMillis < :cutoffMillis
          AND isArchived = 0
          AND archivedAtMillis IS NULL
        """
    )
    suspend fun autoArchiveStudiesOlderThan(cutoffMillis: Long, archivedAtMillis: Long): Int

    @Query("UPDATE triage_studies SET isArchived = :isArchived, archivedAtMillis = :archivedAtMillis WHERE id = :studyId")
    suspend fun setStudyArchived(studyId: String, isArchived: Boolean, archivedAtMillis: Long?)
}
