package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
    @Query("SELECT * FROM tutor_messages WHERE subjectId = :subjectId ORDER BY timestamp ASC, id ASC")
    fun observeMessagesForSubject(subjectId: String): Flow<List<TutorMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: TutorMessageEntity): Long

    @Query("DELETE FROM tutor_messages WHERE subjectId = :subjectId")
    suspend fun clearMessagesForSubject(subjectId: String)

    @Query("SELECT * FROM quiz_attempts ORDER BY timestamp DESC")
    fun observeAllQuizAttempts(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT * FROM quiz_attempts WHERE id = :attemptId LIMIT 1")
    suspend fun getQuizAttemptById(attemptId: Long): QuizAttemptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity): Long

    @Query("SELECT * FROM topic_mastery ORDER BY lastStudiedAt DESC")
    fun observeAllTopicMastery(): Flow<List<TopicMasteryEntity>>

    @Query("SELECT * FROM topic_mastery WHERE masteryKey = :key LIMIT 1")
    suspend fun getTopicMasteryByKey(key: String): TopicMasteryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopicMastery(mastery: TopicMasteryEntity)

    @Query("SELECT * FROM study_activities ORDER BY timestamp DESC LIMIT 100")
    fun observeRecentActivities(): Flow<List<StudyActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: StudyActivityEntity): Long

    @Query("SELECT * FROM custom_subjects ORDER BY createdAt DESC")
    fun observeCustomSubjects(): Flow<List<CustomSubjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomSubject(subject: CustomSubjectEntity)

    @Query("DELETE FROM custom_subjects WHERE id = :id")
    suspend fun deleteCustomSubject(id: String)
}
