package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.PlaceholderAiStudyRepository
import com.example.data.local.PintarAiDatabase
import com.example.data.repository.StudyProgressRepository
import com.example.model.SubjectCatalog
import com.example.ui.AppTab
import com.example.ui.QuizPhase
import com.example.ui.StudyViewModel
import com.example.ui.components.AddCustomSubjectDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.TutorScreen
import com.example.ui.theme.PintarAiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = PintarAiDatabase.getInstance(applicationContext)
        val aiRepository = PlaceholderAiStudyRepository()
        val repository = StudyProgressRepository(
            dao = database.studyDao(),
            aiRepository = aiRepository
        )

        setContent {
            PintarAiTheme {
                val studyViewModel: StudyViewModel = viewModel(
                    factory = StudyViewModel.provideFactory(repository)
                )
                PintarAiApp(viewModel = studyViewModel)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(
        tab = AppTab.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    NavDestination(
        tab = AppTab.TUTOR,
        labelRes = R.string.nav_tutor,
        selectedIcon = Icons.AutoMirrored.Filled.Chat,
        unselectedIcon = Icons.AutoMirrored.Outlined.Chat,
        testTag = "nav_tutor"
    ),
    NavDestination(
        tab = AppTab.QUIZ,
        labelRes = R.string.nav_quiz,
        selectedIcon = Icons.Filled.Quiz,
        unselectedIcon = Icons.Outlined.Quiz,
        testTag = "nav_quiz"
    ),
    NavDestination(
        tab = AppTab.PROGRESS,
        labelRes = R.string.nav_progress,
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        testTag = "nav_progress"
    )
)

@Composable
fun PintarAiApp(viewModel: StudyViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val tutorMessages by viewModel.tutorMessages.collectAsStateWithLifecycle()
    val topicMasteries by viewModel.topicMasteries.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val recentActivities by viewModel.recentActivities.collectAsStateWithLifecycle()
    val progressStats by viewModel.progressStats.collectAsStateWithLifecycle()

    val activeSubject = subjects.firstOrNull { it.id == uiState.activeSubjectId }
        ?: subjects.firstOrNull()
        ?: SubjectCatalog.builtInSubjects.first()

    val quizSubject = subjects.firstOrNull { it.id == uiState.quizSubjectId }
        ?: subjects.firstOrNull()
        ?: SubjectCatalog.builtInSubjects.first()

    val isSubTab = uiState.currentTab != AppTab.HOME &&
        uiState.quizPhase is QuizPhase.Setup &&
        uiState.reviewAttempt == null

    if (isSubTab) {
        BackHandler {
            viewModel.selectTab(AppTab.HOME)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.currentTab) {
                        AppTab.HOME -> {
                            HomeScreen(
                                subjects = subjects,
                                topicMasteries = topicMasteries,
                                stats = progressStats,
                                searchQuery = uiState.searchQuery,
                                selectedCategory = uiState.selectedCategory,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onCategorySelected = viewModel::selectCategory,
                                onOpenTutor = viewModel::openSubjectInTutor,
                                onOpenQuiz = viewModel::openSubjectInQuiz,
                                onAddSubjectClick = { viewModel.setAddSubjectDialogVisible(true) }
                            )
                        }

                        AppTab.TUTOR -> {
                            TutorScreen(
                                subjects = subjects,
                                activeSubject = activeSubject,
                                topicInput = uiState.tutorTopicInput,
                                promptInput = uiState.tutorPromptInput,
                                attachedImageUri = uiState.attachedImageUri,
                                messages = tutorMessages,
                                followUps = uiState.tutorFollowUps,
                                isLoading = uiState.isTutorLoading,
                                onSelectSubject = viewModel::selectTutorSubject,
                                onTopicChange = viewModel::updateTutorTopic,
                                onPromptChange = viewModel::updateTutorPrompt,
                                onAttachImage = viewModel::setAttachedImageUri,
                                onSendPrompt = viewModel::sendTutorPrompt,
                                onClearChat = viewModel::clearCurrentTutorChat,
                                onLaunchQuizForTopic = viewModel::openSubjectInQuiz
                            )
                        }

                        AppTab.QUIZ -> {
                            QuizScreen(
                                subjects = subjects,
                                selectedSubject = quizSubject,
                                topicInput = uiState.quizTopicInput,
                                questionType = uiState.quizQuestionType,
                                difficulty = uiState.quizDifficulty,
                                questionCount = uiState.quizQuestionCount,
                                quizPhase = uiState.quizPhase,
                                errorMessage = uiState.quizErrorMessage,
                                onSelectSubject = viewModel::selectQuizSubject,
                                onTopicChange = viewModel::updateQuizTopic,
                                onSelectQuestionType = viewModel::selectQuestionType,
                                onSelectDifficulty = viewModel::selectDifficulty,
                                onSelectQuestionCount = viewModel::selectQuestionCount,
                                onStartQuiz = viewModel::startQuiz,
                                onSelectMcqOption = viewModel::selectMcqOption,
                                onUpdateEssayAnswer = viewModel::updateEssayAnswer,
                                onMoveQuestion = viewModel::moveQuizQuestion,
                                onJumpToQuestion = viewModel::jumpToQuizQuestion,
                                onSubmitQuiz = viewModel::submitActiveQuiz,
                                onResetToSetup = viewModel::resetQuizToSetup,
                                onAskTutorAboutResult = viewModel::openSubjectInTutor
                            )
                        }

                        AppTab.PROGRESS -> {
                            ProgressScreen(
                                subjects = subjects,
                                stats = progressStats,
                                topicMasteries = topicMasteries,
                                quizAttempts = quizAttempts,
                                recentActivities = recentActivities,
                                historyFilter = uiState.historyFilter,
                                reviewDetail = uiState.reviewAttempt,
                                onHistoryFilterChange = viewModel::setHistoryFilter,
                                onPracticeTopic = viewModel::openSubjectInQuiz,
                                onOpenAttemptReview = viewModel::openAttemptReview,
                                onCloseAttemptReview = viewModel::closeAttemptReview,
                                onExploreHome = { viewModel.selectTab(AppTab.HOME) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showAddSubjectDialog) {
        AddCustomSubjectDialog(
            onDismiss = { viewModel.setAddSubjectDialogVisible(false) },
            onConfirm = viewModel::addCustomSubject
        )
    }
}
