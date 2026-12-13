package com.example.data.repository

import com.example.data.ai.AiStudyRepository
import com.example.data.ai.QuizJsonSerializer
import com.example.data.local.CustomSubjectEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudyActivityEntity
import com.example.data.local.StudyDao
import com.example.data.local.TopicMasteryEntity
import com.example.data.local.TutorMessageEntity
import com.example.model.AiTutorReply
import com.example.model.DifficultyLevel
import com.example.model.QuestionType
import com.example.model.QuizEvaluationResult
import com.example.model.QuizQuestion
import com.example.model.StudySubject
import com.example.model.SubjectCatalog
import com.example.model.SubjectCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

class StudyProgressRepository(
    private val dao: StudyDao,
    private val aiRepository: AiStudyRepository
) {
    val isLiveGeminiEnabled: Boolean
        get() = aiRepository.isLiveGeminiEnabled

    val allSubjects: Flow<List<StudySubject>> = dao.observeCustomSubjects().map { customList ->
        val customMapped = customList.map { custom ->
            StudySubject(
                id = custom.id,
                name = custom.name,
                shortDesc = custom.shortDesc,
                category = SubjectCategory.CREATIVE,
                accentHex = custom.accentHex,
                suggestedTopics = listOf(
                    "Konsep Dasar ${custom.name}",
                    "Latihan Pemahaman ${custom.name}",
                    "Studi Kasus ${custom.name}"
                ),
                isCustom = true
            )
        }
        SubjectCatalog.builtInSubjects + customMapped
    }

    val allQuizAttempts: Flow<List<QuizAttemptEntity>> = dao.observeAllQuizAttempts()
    val allTopicMastery: Flow<List<TopicMasteryEntity>> = dao.observeAllTopicMastery()
    val recentActivities: Flow<List<StudyActivityEntity>> = dao.observeRecentActivities()

    fun observeMessages(subjectId: String): Flow<List<TutorMessageEntity>> =
        dao.observeMessagesForSubject(subjectId)

    suspend fun addCustomSubject(name: String, description: String): StudySubject {
        val cleanName = name.trim()
        val cleanDesc = description.trim().ifBlank { "Mata pelajaran tambahan" }
        val id = "custom_${cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_${System.currentTimeMillis() % 10000}"
        val palette = listOf(0xFF0F766E, 0xFF1D4ED8, 0xFF9333EA, 0xFFC2410C, 0xFFBE123C)
        val accent = palette[(cleanName.hashCode().let { if (it < 0) -it else it }) % palette.size]

        dao.insertCustomSubject(
            CustomSubjectEntity(
                id = id,
                name = cleanName,
                shortDesc = cleanDesc,
                accentHex = accent
            )
        )
        return StudySubject(
            id = id,
            name = cleanName,
            shortDesc = cleanDesc,
            category = SubjectCategory.CREATIVE,
            accentHex = accent,
            suggestedTopics = listOf("Konsep Dasar $cleanName", "Latihan $cleanName"),
            isCustom = true
        )
    }

    suspend fun sendTutorMessage(
        subject: StudySubject,
        topic: String,
        userPrompt: String,
        attachedImageUri: String?,
        currentHistory: List<TutorMessageEntity>
    ): AiTutorReply {
        val now = System.currentTimeMillis()
        val normalizedTopic = topic.ifBlank { subject.suggestedTopics.firstOrNull() ?: "Umum" }

        dao.insertMessage(
            TutorMessageEntity(
                subjectId = subject.id,
                topic = normalizedTopic,
                role = "user",
                content = userPrompt,
                imageUriString = attachedImageUri,
                isPlaceholder = false,
                timestamp = now
            )
        )

        val reply = aiRepository.askTutor(
            subject = subject,
            topic = normalizedTopic,
            userPrompt = userPrompt,
            attachedImageUri = attachedImageUri,
            history = currentHistory
        )

        dao.insertMessage(
            TutorMessageEntity(
                subjectId = subject.id,
                topic = reply.detectedTopic,
                role = "assistant",
                content = reply.content,
                imageUriString = null,
                isPlaceholder = reply.isSampleMode,
                timestamp = System.currentTimeMillis()
            )
        )

        recordTutorStudyProgress(subject, reply.detectedTopic, userPrompt)
        return reply
    }

    suspend fun clearSubjectChat(subjectId: String) {
        dao.clearMessagesForSubject(subjectId)
    }

    suspend fun generateQuiz(
        subject: StudySubject,
        topic: String,
        questionType: QuestionType,
        difficulty: DifficultyLevel,
        questionCount: Int
    ): List<QuizQuestion> {
        return aiRepository.generateQuiz(
            subject = subject,
            topic = topic,
            questionType = questionType,
            difficulty = difficulty,
            questionCount = questionCount
        )
    }

    suspend fun submitAndGradeQuiz(
        subject: StudySubject,
        topic: String,
        questionType: QuestionType,
        difficulty: DifficultyLevel,
        questions: List<QuizQuestion>,
        selectedOptions: Map<String, Int>,
        essayAnswers: Map<String, String>,
        durationSeconds: Int
    ): Pair<QuizEvaluationResult, Long> {
        val effectiveTopic = topic.ifBlank { subject.suggestedTopics.firstOrNull() ?: "Materi Umum" }
        val result = aiRepository.gradeQuiz(
            subject = subject,
            topic = effectiveTopic,
            questions = questions,
            selectedOptions = selectedOptions,
            essayAnswers = essayAnswers
        )

        val detailsJson = QuizJsonSerializer.encodeGradedAnswers(result.gradedAnswers)
        val attemptId = dao.insertQuizAttempt(
            QuizAttemptEntity(
                subjectId = subject.id,
                subjectName = subject.name,
                topic = effectiveTopic,
                questionType = questionType.label,
                difficulty = difficulty.label,
                totalQuestions = questions.size,
                scoreEarned = result.totalScore,
                maxScore = result.maxScore,
                percentage = result.percentage,
                durationSeconds = durationSeconds,
                summaryFeedback = result.summaryFeedback,
                detailsJson = detailsJson
            )
        )

        updateMasteryFromQuiz(subject, effectiveTopic, result.percentage)

        dao.insertActivity(
            StudyActivityEntity(
                subjectId = subject.id,
                subjectName = subject.name,
                topic = effectiveTopic,
                activityType = "QUIZ",
                headline = "Kuis ${questionType.shortLabel}: $effectiveTopic",
                detail = "${questions.size} soal • Tingkat ${difficulty.label}",
                scorePercentage = result.percentage
            )
        )

        return result to attemptId
    }

    suspend fun getQuizAttempt(attemptId: Long): QuizAttemptEntity? =
        dao.getQuizAttemptById(attemptId)

    private suspend fun recordTutorStudyProgress(
        subject: StudySubject,
        topic: String,
        promptPreview: String
    ) {
        val key = masteryKey(subject.id, topic)
        val existing = dao.getTopicMasteryByKey(key)
        val updatedMasteryScore = if (existing == null) {
            25
        } else {
            (existing.masteryScore + 8).coerceAtMost(75)
        }

        dao.upsertTopicMastery(
            TopicMasteryEntity(
                masteryKey = key,
                subjectId = subject.id,
                subjectName = subject.name,
                topic = topic,
                studySessionsCount = (existing?.studySessionsCount ?: 0) + 1,
                quizzesCompletedCount = existing?.quizzesCompletedCount ?: 0,
                lastScorePercentage = existing?.lastScorePercentage,
                bestScorePercentage = existing?.bestScorePercentage,
                masteryScore = updatedMasteryScore,
                lastStudiedAt = System.currentTimeMillis()
            )
        )

        val trimmedPrompt = promptPreview.trim().take(72)
        dao.insertActivity(
            StudyActivityEntity(
                subjectId = subject.id,
                subjectName = subject.name,
                topic = topic,
                activityType = "TUTOR",
                headline = "Sesi Tutor: $topic",
                detail = if (trimmedPrompt.isNotEmpty()) trimmedPrompt else "Diskusi materi ${subject.name}",
                scorePercentage = null
            )
        )
    }

    private suspend fun updateMasteryFromQuiz(
        subject: StudySubject,
        topic: String,
        quizPercentage: Int
    ) {
        val key = masteryKey(subject.id, topic)
        val existing = dao.getTopicMasteryByKey(key)
        val prevBest = existing?.bestScorePercentage ?: 0
        val newBest = maxOf(prevBest, quizPercentage)

        val newMastery = if (existing == null) {
            quizPercentage.coerceIn(15, 100)
        } else {
            // Weighted blend favoring recent quiz performance while rewarding study consistency
            val blended = (existing.masteryScore * 0.35 + quizPercentage * 0.65).roundToInt()
            maxOf(blended, (quizPercentage * 0.85).roundToInt()).coerceIn(0, 100)
        }

        dao.upsertTopicMastery(
            TopicMasteryEntity(
                masteryKey = key,
                subjectId = subject.id,
                subjectName = subject.name,
                topic = topic,
                studySessionsCount = existing?.studySessionsCount ?: 0,
                quizzesCompletedCount = (existing?.quizzesCompletedCount ?: 0) + 1,
                lastScorePercentage = quizPercentage,
                bestScorePercentage = newBest,
                masteryScore = newMastery,
                lastStudiedAt = System.currentTimeMillis()
            )
        )
    }

    private fun masteryKey(subjectId: String, topic: String): String {
        val normalizedTopic = topic.trim().lowercase().replace(Regex("\\s+"), " ")
        return "$subjectId|$normalizedTopic"
    }
}
