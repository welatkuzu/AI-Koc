package com.wlt.ai_koc.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamDao {

    @Query("SELECT * FROM exam_results WHERE examType = :examType ORDER BY dateMillis ASC, id ASC")
    fun observeExamsByExamType(examType: String): Flow<List<ExamResultEntity>>

    @Query("SELECT * FROM exam_results WHERE examType = :examType AND subject = :subject ORDER BY dateMillis ASC, id ASC")
    fun observeExamsBySubject(examType: String, subject: String): Flow<List<ExamResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamResultEntity)

    @Delete
    suspend fun deleteExam(exam: ExamResultEntity)
}

@Dao
interface MistakeDao {

    @Query("SELECT * FROM mistake_items WHERE examType = :examType ORDER BY createdAtMillis DESC, id DESC")
    fun observeMistakesByExamType(examType: String): Flow<List<MistakeItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMistake(mistake: MistakeItemEntity): Long

    @Delete
    suspend fun deleteMistake(mistake: MistakeItemEntity)
}

@Dao
interface FlashcardDao {

    @Query("SELECT * FROM flashcards WHERE examType = :examType ORDER BY nextReviewMillis ASC, id ASC")
    fun observeFlashcardsByExamType(examType: String): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(card: FlashcardEntity)

    @Update
    suspend fun updateFlashcard(card: FlashcardEntity)

    @Delete
    suspend fun deleteFlashcard(card: FlashcardEntity)
}

@Dao
interface StudyPlanDao {

    @Query("SELECT * FROM study_plans WHERE examType = :examType ORDER BY dayOfWeek ASC, id ASC")
    fun observePlansByExamType(examType: String): Flow<List<StudyPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: StudyPlanEntity)

    @Query("UPDATE study_plans SET isCompleted = :completed WHERE id = :planId")
    suspend fun setPlanCompleted(planId: Long, completed: Boolean)

    @Delete
    suspend fun deletePlan(plan: StudyPlanEntity)
}