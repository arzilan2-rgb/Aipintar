package com.example.model

enum class QuestionType(val label: String, val shortLabel: String) {
    MULTIPLE_CHOICE("Pilihan Ganda", "PG"),
    ESSAY("Esai Terbuka", "Esai"),
    MIXED("Campuran (PG + Esai)", "Campuran")
}

enum class DifficultyLevel(val label: String) {
    EASY("Mudah"),
    MEDIUM("Sedang"),
    HARD("Sulit")
}

enum class MasteryLevel(val label: String, val minScore: Int) {
    PEMULA("Pemula", 0),
    BERKEMBANG("Berkembang", 45),
    MAHIR("Mahir", 70),
    AHLI("Ahli", 88);

    companion object {
        fun fromScore(score: Int): MasteryLevel {
            return when {
                score >= AHLI.minScore -> AHLI
                score >= MAHIR.minScore -> MAHIR
                score >= BERKEMBANG.minScore -> BERKEMBANG
                else -> PEMULA
            }
        }
    }
}

data class QuizQuestion(
    val id: String,
    val number: Int,
    val type: QuestionType,
    val prompt: String,
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int? = null,
    val rubricKeywords: List<String> = emptyList(),
    val sampleIdealAnswer: String = "",
    val baseExplanation: String = ""
)

data class GradedAnswer(
    val questionNumber: Int,
    val prompt: String,
    val type: QuestionType,
    val userAnswerText: String,
    val selectedOptionIndex: Int? = null,
    val correctOptionIndex: Int? = null,
    val options: List<String> = emptyList(),
    val isCorrect: Boolean,
    val scoreEarned: Int,
    val maxScore: Int,
    val feedback: String,
    val detailedExplanation: String
)

data class QuizEvaluationResult(
    val totalScore: Int,
    val maxScore: Int,
    val percentage: Int,
    val summaryFeedback: String,
    val gradedAnswers: List<GradedAnswer>
)

data class AiTutorReply(
    val content: String,
    val detectedTopic: String,
    val suggestedFollowUps: List<String>,
    val isSampleMode: Boolean = true
)
