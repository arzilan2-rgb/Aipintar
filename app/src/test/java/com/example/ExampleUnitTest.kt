package com.example

import com.example.data.ai.PlaceholderAiStudyRepository
import com.example.data.ai.QuizJsonSerializer
import com.example.data.local.CustomSubjectEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudyActivityEntity
import com.example.data.local.StudyDao
import com.example.data.local.TopicMasteryEntity
import com.example.data.local.TutorMessageEntity
import com.example.data.repository.StudyProgressRepository
import com.example.model.DifficultyLevel
import com.example.model.MasteryLevel
import com.example.model.QuestionType
import com.example.model.SubjectCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `placeholder quiz generates and grades essay and mcq with explanations`() = runTest {
        val repo = PlaceholderAiStudyRepository()
        val physics = SubjectCatalog.builtInSubjects.first { it.id == "fisika" }

        val mixedQuestions = repo.generateQuiz(
            subject = physics,
            topic = "Hukum Newton & Gerak",
            questionType = QuestionType.MIXED,
            difficulty = DifficultyLevel.MEDIUM,
            questionCount = 4
        )
        assertEquals(4, mixedQuestions.size)
        assertTrue(mixedQuestions.any { it.type == QuestionType.MULTIPLE_CHOICE })
        assertTrue(mixedQuestions.any { it.type == QuestionType.ESSAY })

        val selectedMcq = mixedQuestions
            .filter { it.type == QuestionType.MULTIPLE_CHOICE }
            .associate { it.id to (it.correctOptionIndex ?: 0) }
        val essayAnswers = mixedQuestions
            .filter { it.type == QuestionType.ESSAY }
            .associate {
                it.id to "Hukum I Newton membahas sifat kelembaman benda yang tetap diam, sedangkan Hukum III Newton membahas pasangan gaya aksi dan reaksi."
            }

        val result = repo.gradeQuiz(
            subject = physics,
            topic = "Hukum Newton & Gerak",
            questions = mixedQuestions,
            selectedOptions = selectedMcq,
            essayAnswers = essayAnswers
        )

        assertTrue(result.percentage >= 80)
        assertTrue(result.gradedAnswers.all { it.detailedExplanation.isNotBlank() })

        val encoded = QuizJsonSerializer.encodeGradedAnswers(result.gradedAnswers)
        val decoded = QuizJsonSerializer.decodeGradedAnswers(encoded)
        assertEquals(result.gradedAnswers.size, decoded.size)
        assertEquals(result.gradedAnswers.first().prompt, decoded.first().prompt)
    }

    @Test
    fun `study progress repository tracks tutor sessions quizzes and mastery progression`() = runTest {
        val fakeDao = FakeStudyDao()
        val repo = StudyProgressRepository(
            dao = fakeDao,
            aiRepository = PlaceholderAiStudyRepository()
        )
        val math = SubjectCatalog.builtInSubjects.first { it.id == "matematika" }

        val reply = repo.sendTutorMessage(
            subject = math,
            topic = "Persamaan Kuadrat",
            userPrompt = "Jelaskan cara mencari akar persamaan kuadrat",
            attachedImageUri = null,
            currentHistory = emptyList()
        )
        assertTrue(reply.isSampleMode)
        assertEquals(2, repo.observeMessages(math.id).first().size)

        val questions = repo.generateQuiz(
            subject = math,
            topic = "Persamaan Kuadrat",
            questionType = QuestionType.MULTIPLE_CHOICE,
            difficulty = DifficultyLevel.MEDIUM,
            questionCount = 3
        )
        val answers = questions.associate { it.id to (it.correctOptionIndex ?: 0) }
        val (eval, attemptId) = repo.submitAndGradeQuiz(
            subject = math,
            topic = "Persamaan Kuadrat",
            questionType = QuestionType.MULTIPLE_CHOICE,
            difficulty = DifficultyLevel.MEDIUM,
            questions = questions,
            selectedOptions = answers,
            essayAnswers = emptyMap(),
            durationSeconds = 35
        )

        assertTrue(attemptId > 0L)
        assertEquals(100, eval.percentage)

        val masteries = repo.allTopicMastery.first()
        assertEquals(1, masteries.size)
        assertEquals(1, masteries.first().studySessionsCount)
        assertEquals(1, masteries.first().quizzesCompletedCount)
        assertTrue(masteries.first().masteryScore >= 70)
        assertEquals(MasteryLevel.MAHIR, MasteryLevel.fromScore(75))
        assertEquals(2, repo.recentActivities.first().size)
    }

    private class FakeStudyDao : StudyDao {
        private val messages = MutableStateFlow<List<TutorMessageEntity>>(emptyList())
        private val attempts = MutableStateFlow<List<QuizAttemptEntity>>(emptyList())
        private val masteries = MutableStateFlow<List<TopicMasteryEntity>>(emptyList())
        private val activities = MutableStateFlow<List<StudyActivityEntity>>(emptyList())
        private val customSubjects = MutableStateFlow<List<CustomSubjectEntity>>(emptyList())
        private var nextId = 1L

        override fun observeMessagesForSubject(subjectId: String): Flow<List<TutorMessageEntity>> =
            messages.map { list -> list.filter { it.subjectId == subjectId } }

        override suspend fun insertMessage(message: TutorMessageEntity): Long {
            val id = nextId++
            messages.value = messages.value + message.copy(id = id)
            return id
        }

        override suspend fun clearMessagesForSubject(subjectId: String) {
            messages.value = messages.value.filterNot { it.subjectId == subjectId }
        }

        override fun observeAllQuizAttempts(): Flow<List<QuizAttemptEntity>> = attempts

        override suspend fun getQuizAttemptById(attemptId: Long): QuizAttemptEntity? =
            attempts.value.firstOrNull { it.id == attemptId }

        override suspend fun insertQuizAttempt(attempt: QuizAttemptEntity): Long {
            val id = nextId++
            attempts.value = listOf(attempt.copy(id = id)) + attempts.value
            return id
        }

        override fun observeAllTopicMastery(): Flow<List<TopicMasteryEntity>> = masteries

        override suspend fun getTopicMasteryByKey(key: String): TopicMasteryEntity? =
            masteries.value.firstOrNull { it.masteryKey == key }

        override suspend fun upsertTopicMastery(mastery: TopicMasteryEntity) {
            masteries.value = masteries.value.filterNot { it.masteryKey == mastery.masteryKey } + mastery
        }

        override fun observeRecentActivities(): Flow<List<StudyActivityEntity>> = activities

        override suspend fun insertActivity(activity: StudyActivityEntity): Long {
            val id = nextId++
            activities.value = listOf(activity.copy(id = id)) + activities.value
            return id
        }

        override fun observeCustomSubjects(): Flow<List<CustomSubjectEntity>> = customSubjects

        override suspend fun insertCustomSubject(subject: CustomSubjectEntity) {
            customSubjects.value = customSubjects.value.filterNot { it.id == subject.id } + subject
        }

        override suspend fun deleteCustomSubject(id: String) {
            customSubjects.value = customSubjects.value.filterNot { it.id == id }
        }
    }
}
