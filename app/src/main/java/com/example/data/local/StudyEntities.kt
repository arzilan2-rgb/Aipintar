package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tutor_messages")
data class TutorMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subjectId: String,
    val topic: String,
    val role: String, // "user" or "assistant"
    val content: String,
    val imageUriString: String? = null,
    val isPlaceholder: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subjectId: String,
    val subjectName: String,
    val topic: String,
    val questionType: String,
    val difficulty: String,
    val totalQuestions: Int,
    val scoreEarned: Int,
    val maxScore: Int,
    val percentage: Int,
    val durationSeconds: Int,
    val summaryFeedback: String,
    val detailsJson: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "topic_mastery")
data class TopicMasteryEntity(
    @PrimaryKey val masteryKey: String, // "$subjectId|$normalizedTopic"
    val subjectId: String,
    val subjectName: String,
    val topic: String,
    val studySessionsCount: Int,
    val quizzesCompletedCount: Int,
    val lastScorePercentage: Int?,
    val bestScorePercentage: Int?,
    val masteryScore: Int, // 0..100
    val lastStudiedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_activities")
data class StudyActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subjectId: String,
    val subjectName: String,
    val topic: String,
    val activityType: String, // "TUTOR" or "QUIZ"
    val headline: String,
    val detail: String,
    val scorePercentage: Int? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_subjects")
data class CustomSubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortDesc: String,
    val accentHex: Long,
    val createdAt: Long = System.currentTimeMillis()
)
