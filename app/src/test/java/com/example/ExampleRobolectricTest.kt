package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.PlaceholderAiStudyRepository
import com.example.data.local.PintarAiDatabase
import com.example.data.repository.StudyProgressRepository
import com.example.model.DifficultyLevel
import com.example.model.QuestionType
import com.example.model.SubjectCatalog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PintarAI", appName)
    }

    @Test
    fun `tutor chat and quiz attempts update room mastery statistics`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PintarAiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = StudyProgressRepository(
                dao = db.studyDao(),
                aiRepository = PlaceholderAiStudyRepository()
            )
            val mathSubject = SubjectCatalog.builtInSubjects.first { it.id == "matematika" }

            repo.sendTutorMessage(
                subject = mathSubject,
                topic = "Persamaan Kuadrat",
                userPrompt = "Tolong jelaskan cara memfaktorkan persamaan kuadrat",
                attachedImageUri = null,
                currentHistory = emptyList()
            )

            val messages = repo.observeMessages(mathSubject.id).first()
            assertEquals(2, messages.size)

            val questions = repo.generateQuiz(
                subject = mathSubject,
                topic = "Persamaan Kuadrat",
                questionType = QuestionType.MULTIPLE_CHOICE,
                difficulty = DifficultyLevel.MEDIUM,
                questionCount = 3
            )
            assertEquals(3, questions.size)

            val selectedOptions = questions.associate { q ->
                q.id to (q.correctOptionIndex ?: 0)
            }
            val (evaluation, attemptId) = repo.submitAndGradeQuiz(
                subject = mathSubject,
                topic = "Persamaan Kuadrat",
                questionType = QuestionType.MULTIPLE_CHOICE,
                difficulty = DifficultyLevel.MEDIUM,
                questions = questions,
                selectedOptions = selectedOptions,
                essayAnswers = emptyMap(),
                durationSeconds = 42
            )

            assertTrue(attemptId > 0L)
            assertEquals(100, evaluation.percentage)

            val masteries = repo.allTopicMastery.first()
            assertEquals(1, masteries.size)
            assertTrue(masteries.first().masteryScore >= 70)

            val activities = repo.recentActivities.first()
            assertEquals(2, activities.size)
        } finally {
            db.close()
        }
    }
}
