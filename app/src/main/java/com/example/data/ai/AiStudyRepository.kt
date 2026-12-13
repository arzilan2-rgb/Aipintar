package com.example.data.ai

import com.example.data.local.TutorMessageEntity
import com.example.model.AiTutorReply
import com.example.model.DifficultyLevel
import com.example.model.QuestionType
import com.example.model.QuizEvaluationResult
import com.example.model.QuizQuestion
import com.example.model.StudySubject

/**
 * Single AI gateway interface for all tutoring, quiz generation, and grading features.
 * When Firebase AI Logic is enabled, a Gemini-backed implementation can replace
 * [PlaceholderAiStudyRepository] without changing ViewModels or UI layers.
 */
interface AiStudyRepository {
    val isLiveGeminiEnabled: Boolean

    suspend fun askTutor(
        subject: StudySubject,
        topic: String,
        userPrompt: String,
        attachedImageUri: String?,
        history: List<TutorMessageEntity>
    ): AiTutorReply

    suspend fun generateQuiz(
        subject: StudySubject,
        topic: String,
        questionType: QuestionType,
        difficulty: DifficultyLevel,
        questionCount: Int
    ): List<QuizQuestion>

    suspend fun gradeQuiz(
        subject: StudySubject,
        topic: String,
        questions: List<QuizQuestion>,
        selectedOptions: Map<String, Int>,
        essayAnswers: Map<String, String>
    ): QuizEvaluationResult
}
