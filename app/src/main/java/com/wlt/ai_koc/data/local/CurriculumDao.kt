package com.wlt.ai_koc.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CurriculumDao {

    @Query("SELECT * FROM topics WHERE examType = :examType")
    fun observeTopicsByExam(examType: String): Flow<List<TopicEntity>>

    @Query("SELECT COUNT(*) FROM topics")
    suspend fun getTopicCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTopics(topics: List<TopicEntity>)

    @Query("UPDATE topics SET isCompleted = :isCompleted WHERE id = :topicId")
    suspend fun updateTopicCompletion(topicId: String, isCompleted: Boolean)

    @Query(
        """
        UPDATE topics 
        SET totalCorrect = totalCorrect + :correct,
            totalWrong = totalWrong + :wrong,
            totalBlank = totalBlank + :blank
        WHERE id = :topicId
        """
    )
    suspend fun addTestResult(topicId: String, correct: Int, wrong: Int, blank: Int)

    @Query("SELECT * FROM sources ORDER BY name ASC")
    fun observeSources(): Flow<List<SourceEntity>>

    @Query("SELECT COUNT(*) FROM sources")
    suspend fun getSourceCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSource(source: SourceEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSources(sources: List<SourceEntity>)
}