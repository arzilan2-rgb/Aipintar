package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.QuizJsonSerializer
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudyActivityEntity
import com.example.data.local.TopicMasteryEntity
import com.example.data.local.TutorMessageEntity
import com.example.data.repository.StudyProgressRepository
import com.example.model.DifficultyLevel
import com.example.model.GradedAnswer
import com.example.model.MasteryLevel
import com.example.model.QuestionType
import com.example.model.QuizEvaluationResult
import com.example.model.QuizQuestion
import com.example.model.StudySubject
import com.example.model.SubjectCatalog
import com.example.model.SubjectCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class AppTab {
    HOME, TUTOR, QUIZ, PROGRESS
}

sealed interface QuizPhase {
    data object Setup : QuizPhase
    data object Generating : QuizPhase
    data class Active(
        val subject: StudySubject,
        val topic: String,
        val questionType: QuestionType,
        val difficulty: DifficultyLevel,
        val questions: List<QuizQuestion>,
        val currentIndex: Int = 0,
        val selectedOptions: Map<String, Int> = emptyMap(),
        val essayAnswers: Map<String, String> = emptyMap(),
        val elapsedSeconds: Int = 0
    ) : QuizPhase

    data object Grading : QuizPhase

    data class Result(
        val subject: StudySubject,
        val topic: String,
        val questionType: QuestionType,
        val difficulty: DifficultyLevel,
        val evaluation: QuizEvaluationResult,
        val durationSeconds: Int
    ) : QuizPhase
}

data class ProgressSummaryStats(
    val totalTopicsStudied: Int = 0,
    val totalQuizzesCompleted: Int = 0,
    val averageQuizScore: Int = 0,
    val overallMasteryScore: Int = 0,
    val overallMasteryLevel: MasteryLevel = MasteryLevel.PEMULA
)

data class ReviewAttemptDetail(
    val attempt: QuizAttemptEntity,
    val gradedAnswers: List<GradedAnswer>
)

data class StudyUiState(
    val currentTab: AppTab = AppTab.HOME,
    val searchQuery: String = "",
    val selectedCategory: SubjectCategory = SubjectCategory.ALL,
    val activeSubjectId: String = SubjectCatalog.builtInSubjects.first().id,
    val tutorTopicInput: String = SubjectCatalog.builtInSubjects.first().suggestedTopics.first(),
    val tutorPromptInput: String = "",
    val attachedImageUri: String? = null,
    val isTutorLoading: Boolean = false,
    val tutorFollowUps: List<String> = listOf(
        "Jelaskan konsep dasarnya dengan sederhana",
        "Berikan contoh soal dan pembahasannya",
        "Buat ringkasan poin-poin penting"
    ),
    val quizSubjectId: String = SubjectCatalog.builtInSubjects.first().id,
    val quizTopicInput: String = SubjectCatalog.builtInSubjects.first().suggestedTopics.first(),
    val quizQuestionType: QuestionType = QuestionType.MULTIPLE_CHOICE,
    val quizDifficulty: DifficultyLevel = DifficultyLevel.MEDIUM,
    val quizQuestionCount: Int = 5,
    val quizPhase: QuizPhase = QuizPhase.Setup,
    val quizErrorMessage: String? = null,
    val historyFilter: String = "ALL", // "ALL", "QUIZ", "TUTOR"
    val reviewAttempt: ReviewAttemptDetail? = null,
    val showAddSubjectDialog: Boolean = false,
    val isSampleMode: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModel(
    private val repository: StudyProgressRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        StudyUiState(isSampleMode = !repository.isLiveGeminiEnabled)
    )
    val uiState: StateFlow<StudyUiState> = _uiState.asStateFlow()

    val subjects: StateFlow<List<StudySubject>> = repository.allSubjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SubjectCatalog.builtInSubjects
        )

    private val activeSubjectIdFlow = MutableStateFlow(SubjectCatalog.builtInSubjects.first().id)

    val tutorMessages: StateFlow<List<TutorMessageEntity>> = activeSubjectIdFlow
        .flatMapLatest { subjectId -> repository.observeMessages(subjectId) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val topicMasteries: StateFlow<List<TopicMasteryEntity>> = repository.allTopicMastery
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val quizAttempts: StateFlow<List<QuizAttemptEntity>> = repository.allQuizAttempts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val recentActivities: StateFlow<List<StudyActivityEntity>> = repository.recentActivities
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val progressStats: StateFlow<ProgressSummaryStats> = combine(
        topicMasteries,
        quizAttempts
    ) { masteries, attempts ->
        val avgQuiz = if (attempts.isEmpty()) 0 else {
            attempts.map { it.percentage }.average().roundToInt()
        }
        val avgMastery = if (masteries.isEmpty()) 0 else {
            masteries.map { it.masteryScore }.average().roundToInt()
        }
        ProgressSummaryStats(
            totalTopicsStudied = masteries.size,
            totalQuizzesCompleted = attempts.size,
            averageQuizScore = avgQuiz,
            overallMasteryScore = avgMastery,
            overallMasteryLevel = MasteryLevel.fromScore(avgMastery)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ProgressSummaryStats()
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val phase = _uiState.value.quizPhase
                if (phase is QuizPhase.Active) {
                    _uiState.update { state ->
                        val current = state.quizPhase
                        if (current is QuizPhase.Active) {
                            state.copy(quizPhase = current.copy(elapsedSeconds = current.elapsedSeconds + 1))
                        } else {
                            state
                        }
                    }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: SubjectCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun openSubjectInTutor(subject: StudySubject, preferredTopic: String? = null) {
        activeSubjectIdFlow.value = subject.id
        val topic = preferredTopic?.takeIf { it.isNotBlank() }
            ?: subject.suggestedTopics.firstOrNull()
            ?: "Konsep Dasar"
        _uiState.update {
            it.copy(
                currentTab = AppTab.TUTOR,
                activeSubjectId = subject.id,
                tutorTopicInput = topic
            )
        }
    }

    fun openSubjectInQuiz(subject: StudySubject, preferredTopic: String? = null) {
        val topic = preferredTopic?.takeIf { it.isNotBlank() }
            ?: subject.suggestedTopics.firstOrNull()
            ?: "Materi Umum"
        _uiState.update {
            it.copy(
                currentTab = AppTab.QUIZ,
                quizSubjectId = subject.id,
                quizTopicInput = topic,
                quizPhase = QuizPhase.Setup,
                quizErrorMessage = null
            )
        }
    }

    fun selectTutorSubject(subject: StudySubject) {
        activeSubjectIdFlow.value = subject.id
        _uiState.update {
            it.copy(
                activeSubjectId = subject.id,
                tutorTopicInput = subject.suggestedTopics.firstOrNull() ?: "Konsep Dasar"
            )
        }
    }

    fun updateTutorTopic(topic: String) {
        _uiState.update { it.copy(tutorTopicInput = topic) }
    }

    fun updateTutorPrompt(prompt: String) {
        _uiState.update { it.copy(tutorPromptInput = prompt) }
    }

    fun setAttachedImageUri(uri: String?) {
        _uiState.update { it.copy(attachedImageUri = uri) }
    }

    fun sendTutorPrompt(customPrompt: String? = null) {
        val state = _uiState.value
        val prompt = (customPrompt ?: state.tutorPromptInput).trim()
        val imageUri = state.attachedImageUri
        if (prompt.isEmpty() && imageUri == null) return
        if (state.isTutorLoading) return

        val finalPrompt = prompt.ifEmpty { "Tolong bantu jelaskan soal pada foto yang saya lampirkan." }
        val subject = subjects.value.firstOrNull { it.id == state.activeSubjectId }
            ?: SubjectCatalog.builtInSubjects.first()
        val topic = state.tutorTopicInput.trim().ifEmpty {
            subject.suggestedTopics.firstOrNull() ?: "Materi Umum"
        }

        _uiState.update {
            it.copy(
                tutorPromptInput = if (customPrompt == null) "" else it.tutorPromptInput,
                attachedImageUri = null,
                isTutorLoading = true
            )
        }

        viewModelScope.launch {
            try {
                val reply = repository.sendTutorMessage(
                    subject = subject,
                    topic = topic,
                    userPrompt = finalPrompt,
                    attachedImageUri = imageUri,
                    currentHistory = tutorMessages.value
                )
                _uiState.update {
                    it.copy(
                        isTutorLoading = false,
                        tutorFollowUps = reply.suggestedFollowUps
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isTutorLoading = false) }
            }
        }
    }

    fun clearCurrentTutorChat() {
        val subjectId = _uiState.value.activeSubjectId
        viewModelScope.launch {
            repository.clearSubjectChat(subjectId)
        }
    }

    fun selectQuizSubject(subject: StudySubject) {
        _uiState.update {
            it.copy(
                quizSubjectId = subject.id,
                quizTopicInput = subject.suggestedTopics.firstOrNull() ?: "Materi Umum"
            )
        }
    }

    fun updateQuizTopic(topic: String) {
        _uiState.update { it.copy(quizTopicInput = topic) }
    }

    fun selectQuestionType(type: QuestionType) {
        _uiState.update { it.copy(quizQuestionType = type) }
    }

    fun selectDifficulty(level: DifficultyLevel) {
        _uiState.update { it.copy(quizDifficulty = level) }
    }

    fun selectQuestionCount(count: Int) {
        _uiState.update { it.copy(quizQuestionCount = count) }
    }

    fun startQuiz() {
        val state = _uiState.value
        val subject = subjects.value.firstOrNull { it.id == state.quizSubjectId }
            ?: SubjectCatalog.builtInSubjects.first()
        val topic = state.quizTopicInput.trim().ifEmpty {
            subject.suggestedTopics.firstOrNull() ?: "Materi Umum"
        }

        _uiState.update { it.copy(quizPhase = QuizPhase.Generating, quizErrorMessage = null) }

        viewModelScope.launch {
            try {
                val questions = repository.generateQuiz(
                    subject = subject,
                    topic = topic,
                    questionType = state.quizQuestionType,
                    difficulty = state.quizDifficulty,
                    questionCount = state.quizQuestionCount
                )
                _uiState.update {
                    it.copy(
                        quizPhase = QuizPhase.Active(
                            subject = subject,
                            topic = topic,
                            questionType = state.quizQuestionType,
                            difficulty = state.quizDifficulty,
                            questions = questions
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        quizPhase = QuizPhase.Setup,
                        quizErrorMessage = e.localizedMessage ?: "Gagal membuat kuis."
                    )
                }
            }
        }
    }

    fun selectMcqOption(questionId: String, optionIndex: Int) {
        _uiState.update { state ->
            val phase = state.quizPhase as? QuizPhase.Active ?: return@update state
            state.copy(
                quizPhase = phase.copy(
                    selectedOptions = phase.selectedOptions + (questionId to optionIndex)
                )
            )
        }
    }

    fun updateEssayAnswer(questionId: String, answer: String) {
        _uiState.update { state ->
            val phase = state.quizPhase as? QuizPhase.Active ?: return@update state
            state.copy(
                quizPhase = phase.copy(
                    essayAnswers = phase.essayAnswers + (questionId to answer)
                )
            )
        }
    }

    fun moveQuizQuestion(delta: Int) {
        _uiState.update { state ->
            val phase = state.quizPhase as? QuizPhase.Active ?: return@update state
            val target = (phase.currentIndex + delta).coerceIn(0, phase.questions.lastIndex)
            state.copy(quizPhase = phase.copy(currentIndex = target))
        }
    }

    fun jumpToQuizQuestion(index: Int) {
        _uiState.update { state ->
            val phase = state.quizPhase as? QuizPhase.Active ?: return@update state
            state.copy(quizPhase = phase.copy(currentIndex = index.coerceIn(0, phase.questions.lastIndex)))
        }
    }

    fun submitActiveQuiz() {
        val phase = _uiState.value.quizPhase as? QuizPhase.Active ?: return
        _uiState.update { it.copy(quizPhase = QuizPhase.Grading) }

        viewModelScope.launch {
            try {
                val (evaluation, _) = repository.submitAndGradeQuiz(
                    subject = phase.subject,
                    topic = phase.topic,
                    questionType = phase.questionType,
                    difficulty = phase.difficulty,
                    questions = phase.questions,
                    selectedOptions = phase.selectedOptions,
                    essayAnswers = phase.essayAnswers,
                    durationSeconds = phase.elapsedSeconds
                )
                _uiState.update {
                    it.copy(
                        quizPhase = QuizPhase.Result(
                            subject = phase.subject,
                            topic = phase.topic,
                            questionType = phase.questionType,
                            difficulty = phase.difficulty,
                            evaluation = evaluation,
                            durationSeconds = phase.elapsedSeconds
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        quizPhase = phase,
                        quizErrorMessage = e.localizedMessage ?: "Gagal menilai jawaban kuis."
                    )
                }
            }
        }
    }

    fun resetQuizToSetup() {
        _uiState.update { it.copy(quizPhase = QuizPhase.Setup, quizErrorMessage = null) }
    }

    fun setHistoryFilter(filter: String) {
        _uiState.update { it.copy(historyFilter = filter) }
    }

    fun openAttemptReview(attempt: QuizAttemptEntity) {
        val details = QuizJsonSerializer.decodeGradedAnswers(attempt.detailsJson)
        _uiState.update {
            it.copy(reviewAttempt = ReviewAttemptDetail(attempt = attempt, gradedAnswers = details))
        }
    }

    fun closeAttemptReview() {
        _uiState.update { it.copy(reviewAttempt = null) }
    }

    fun setAddSubjectDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showAddSubjectDialog = visible) }
    }

    fun addCustomSubject(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val created = repository.addCustomSubject(name, description)
            activeSubjectIdFlow.value = created.id
            _uiState.update {
                it.copy(
                    showAddSubjectDialog = false,
                    activeSubjectId = created.id,
                    quizSubjectId = created.id,
                    tutorTopicInput = created.suggestedTopics.first(),
                    quizTopicInput = created.suggestedTopics.first()
                )
            }
        }
    }

    companion object {
        fun provideFactory(repository: StudyProgressRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StudyViewModel(repository) as T
                }
            }
    }
}
