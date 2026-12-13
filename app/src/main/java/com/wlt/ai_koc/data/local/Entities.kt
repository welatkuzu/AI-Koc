package com.wlt.ai_koc.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val id: String,
    val examType: String,
    val subject: String,
    val name: String,
    val isCompleted: Boolean = false,
    val totalCorrect: Int = 0,
    val totalWrong: Int = 0,
    val totalBlank: Int = 0
)

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey val name: String
)

@Entity(tableName = "exam_results")
data class ExamResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examType: String,
    val title: String,
    val dateMillis: Long,
    val subject: String,
    val correct: Int,
    val wrong: Int,
    val blank: Int,
    val netScore: Double
)

@Entity(tableName = "mistake_items")
data class MistakeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examType: String,
    val subject: String,
    val topicName: String,
    val questionText: String,
    val solutionText: String,
    val imageUri: String? = null,
    val createdAtMillis: Long
)

@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examType: String,
    val subject: String,
    val topicName: String,
    val frontText: String,
    val backText: String,
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 1,
    val nextReviewMillis: Long
)

@Entity(tableName = "study_plans")
data class StudyPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examType: String,
    val dayOfWeek: Int,
    val subject: String,
    val topicName: String,
    val targetMinutes: Int,
    val isCompleted: Boolean = false
)