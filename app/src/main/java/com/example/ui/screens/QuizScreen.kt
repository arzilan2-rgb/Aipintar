package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DifficultyLevel
import com.example.model.GradedAnswer
import com.example.model.MasteryLevel
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import com.example.model.StudySubject
import com.example.ui.QuizPhase
import com.example.ui.components.FirebaseSampleModeBanner
import com.example.ui.components.MasteryBadgePill
import com.example.ui.components.SubjectAccentDot
import com.example.ui.components.formatDuration

@Composable
fun QuizScreen(
    subjects: List<StudySubject>,
    selectedSubject: StudySubject,
    topicInput: String,
    questionType: QuestionType,
    difficulty: DifficultyLevel,
    questionCount: Int,
    quizPhase: QuizPhase,
    errorMessage: String?,
    onSelectSubject: (StudySubject) -> Unit,
    onTopicChange: (String) -> Unit,
    onSelectQuestionType: (QuestionType) -> Unit,
    onSelectDifficulty: (DifficultyLevel) -> Unit,
    onSelectQuestionCount: (Int) -> Unit,
    onStartQuiz: () -> Unit,
    onSelectMcqOption: (String, Int) -> Unit,
    onUpdateEssayAnswer: (String, String) -> Unit,
    onMoveQuestion: (Int) -> Unit,
    onJumpToQuestion: (Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onResetToSetup: () -> Unit,
    onAskTutorAboutResult: (StudySubject, String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (quizPhase) {
        is QuizPhase.Setup -> {
            QuizSetupView(
                subjects = subjects,
                selectedSubject = selectedSubject,
                topicInput = topicInput,
                questionType = questionType,
                difficulty = difficulty,
                questionCount = questionCount,
                errorMessage = errorMessage,
                onSelectSubject = onSelectSubject,
                onTopicChange = onTopicChange,
                onSelectQuestionType = onSelectQuestionType,
                onSelectDifficulty = onSelectDifficulty,
                onSelectQuestionCount = onSelectQuestionCount,
                onStartQuiz = onStartQuiz,
                modifier = modifier
            )
        }

        is QuizPhase.Generating -> {
            QuizLoadingView(
                title = "Menyusun Soal Kuis...",
                subtitle = "Membuat ${questionCount} soal ${questionType.label.lowercase()} untuk ${selectedSubject.name}.",
                modifier = modifier
            )
        }

        is QuizPhase.Active -> {
            BackHandler(onBack = onResetToSetup)
            QuizActiveView(
                phase = quizPhase,
                onSelectOption = onSelectMcqOption,
                onUpdateEssay = onUpdateEssayAnswer,
                onMoveQuestion = onMoveQuestion,
                onJumpToQuestion = onJumpToQuestion,
                onSubmitQuiz = onSubmitQuiz,
                onExitToSetup = onResetToSetup,
                modifier = modifier
            )
        }

        is QuizPhase.Grading -> {
            QuizLoadingView(
                title = "Menilai Jawaban Otomatis...",
                subtitle = "Menghitung skor dan menyusun pembahasan jawaban untuk setiap soal.",
                modifier = modifier
            )
        }

        is QuizPhase.Result -> {
            BackHandler(onBack = onResetToSetup)
            QuizResultView(
                phase = quizPhase,
                onResetToSetup = onResetToSetup,
                onRetrySameTopic = onStartQuiz,
                onAskTutor = { onAskTutorAboutResult(quizPhase.subject, quizPhase.topic) },
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizSetupView(
    subjects: List<StudySubject>,
    selectedSubject: StudySubject,
    topicInput: String,
    questionType: QuestionType,
    difficulty: DifficultyLevel,
    questionCount: Int,
    errorMessage: String?,
    onSelectSubject: (StudySubject) -> Unit,
    onTopicChange: (String) -> Unit,
    onSelectQuestionType: (QuestionType) -> Unit,
    onSelectDifficulty: (DifficultyLevel) -> Unit,
    onSelectQuestionCount: (Int) -> Unit,
    onStartQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_quiz_illustration_1797168337404),
                            contentDescription = stringResource(R.string.cd_quiz_illustration),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Kuis Interaktif Otomatis",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Pilih mata pelajaran, tipe soal Pilihan Ganda atau Esai, dan dapatkan penilaian otomatis beserta pembahasan lengkap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                FirebaseSampleModeBanner()
            }

            if (errorMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "1. Pilih Mata Pelajaran",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        subjects.forEach { subject ->
                            FilterChip(
                                selected = subject.id == selectedSubject.id,
                                onClick = { onSelectSubject(subject) },
                                leadingIcon = { SubjectAccentDot(color = subject.accentColor) },
                                label = { Text(subject.name) },
                                modifier = Modifier.testTag("quiz_subject_${subject.id}")
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "2. Topik Materi",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = topicInput,
                        onValueChange = onTopicChange,
                        placeholder = { Text("Masukkan topik spesifik...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_topic_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selectedSubject.suggestedTopics.forEach { topic ->
                            AssistChip(
                                onClick = { onTopicChange(topic) },
                                label = { Text(topic, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "3. Jenis Pertanyaan",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuestionType.entries.forEach { type ->
                            val selected = questionType == type
                            Surface(
                                onClick = { onSelectQuestionType(type) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("quiz_type_${type.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = type.shortLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = when (type) {
                                            QuestionType.MULTIPLE_CHOICE -> "A / B / C / D"
                                            QuestionType.ESSAY -> "Uraian & Rubrik"
                                            QuestionType.MIXED -> "PG + Esai"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "4. Tingkat Kesulitan",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DifficultyLevel.entries.forEach { level ->
                                FilterChip(
                                    selected = difficulty == level,
                                    onClick = { onSelectDifficulty(level) },
                                    label = { Text(level.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "5. Jumlah Soal",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 7, 10).forEach { count ->
                            FilterChip(
                                selected = questionCount == count,
                                onClick = { onSelectQuestionCount(count) },
                                label = { Text("$count Soal") },
                                modifier = Modifier.testTag("quiz_count_$count")
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onStartQuiz,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_quiz_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Buat & Mulai Kuis ${selectedSubject.name}",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizLoadingView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(48.dp))
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuizActiveView(
    phase: QuizPhase.Active,
    onSelectOption: (String, Int) -> Unit,
    onUpdateEssay: (String, String) -> Unit,
    onMoveQuestion: (Int) -> Unit,
    onJumpToQuestion: (Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onExitToSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val question: QuizQuestion = phase.questions[phase.currentIndex]
    val progress = (phase.currentIndex + 1).toFloat() / phase.questions.size.toFloat()
    val answeredCount = phase.questions.count { q ->
        when (q.type) {
            QuestionType.MULTIPLE_CHOICE -> phase.selectedOptions.containsKey(q.id)
            QuestionType.ESSAY, QuestionType.MIXED -> !phase.essayAnswers[q.id].isNullOrBlank()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top progress header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onExitToSetup) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Keluar dari kuis"
                        )
                    }
                    Column {
                        Text(
                            text = "${phase.subject.name} • ${phase.topic}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Soal ${phase.currentIndex + 1} dari ${phase.questions.size} ($answeredCount terjawab)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = formatDuration(phase.elapsedSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            // Question navigator pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                phase.questions.forEachIndexed { idx, q ->
                    val isCurrent = idx == phase.currentIndex
                    val isAnswered = when (q.type) {
                        QuestionType.MULTIPLE_CHOICE -> phase.selectedOptions.containsKey(q.id)
                        QuestionType.ESSAY, QuestionType.MIXED -> !phase.essayAnswers[q.id].isNullOrBlank()
                    }
                    Surface(
                        onClick = { onJumpToQuestion(idx) },
                        shape = CircleShape,
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            isAnswered -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.onPrimary
                                    isAnswered -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // Question Card
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = if (question.type == QuestionType.MULTIPLE_CHOICE) {
                                        "Pilihan Ganda • No. ${question.number}"
                                    } else {
                                        "Esai Terbuka • No. ${question.number}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = question.prompt,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (question.type == QuestionType.MULTIPLE_CHOICE) {
                    items(question.options.indices.toList()) { optIndex ->
                        val selected = phase.selectedOptions[question.id] == optIndex
                        val optionLetter = ('A' + optIndex).toString()
                        Surface(
                            onClick = { onSelectOption(question.id, optIndex) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("quiz_option_$optIndex")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = optionLetter,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                Text(
                                    text = question.options[optIndex],
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    item {
                        val answerText = phase.essayAnswers[question.id].orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = answerText,
                                onValueChange = { onUpdateEssay(question.id, it) },
                                label = { Text("Jawaban Esaimu") },
                                placeholder = {
                                    Text("Tuliskan penjelasan lengkap dengan konsep kunci dan alasan...")
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 160.dp)
                                    .testTag("quiz_essay_input")
                            )
                            Text(
                                text = "Sistem akan menilai kelengkapan konsep kunci secara otomatis dan menampilkan jawaban idealnya.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Navigation & Submit footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onMoveQuestion(-1) },
                    enabled = phase.currentIndex > 0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sebelumnya")
                }

                if (phase.currentIndex < phase.questions.lastIndex) {
                    Button(
                        onClick = { onMoveQuestion(1) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("quiz_next_button")
                    ) {
                        Text("Berikutnya")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = onSubmitQuiz,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .minimumInteractiveComponentSize()
                            .testTag("submit_quiz_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kumpulkan & Nilai")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizResultView(
    phase: QuizPhase.Result,
    onResetToSetup: () -> Unit,
    onRetrySameTopic: () -> Unit,
    onAskTutor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val eval = phase.evaluation
    val masteryLevel = MasteryLevel.fromScore(eval.percentage)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hasil Penilaian Otomatis",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = "${phase.subject.name} • ${phase.topic}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${eval.percentage}%",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Column {
                                Text(
                                    text = "Skor ${eval.totalScore} / ${eval.maxScore}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "Durasi ${formatDuration(phase.durationSeconds)} • ${phase.difficulty.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }

                        MasteryBadgePill(level = masteryLevel, score = eval.percentage)

                        Text(
                            text = eval.summaryFeedback,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.94f)
                        )
                    }
                }
            }

            item {
                FirebaseSampleModeBanner()
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onAskTutor,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tanya Tutor")
                    }
                    OutlinedButton(
                        onClick = onRetrySameTopic,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ulangi")
                    }
                    Button(
                        onClick = onResetToSetup,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("quiz_new_button")
                    ) {
                        Text("Kuis Baru")
                    }
                }
            }

            item {
                Text(
                    text = "Pembahasan Jawaban (${eval.gradedAnswers.size} Soal)",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(eval.gradedAnswers, key = { it.questionNumber }) { graded ->
                GradedAnswerExplanationCard(graded = graded)
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun GradedAnswerExplanationCard(graded: GradedAnswer) {
    val badgeBg = if (graded.isCorrect) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val badgeFg = if (graded.isCorrect) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Soal ${graded.questionNumber} • ${graded.type.shortLabel}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg
                ) {
                    Text(
                        text = if (graded.type == QuestionType.MULTIPLE_CHOICE) {
                            if (graded.isCorrect) "Benar (+100)" else "Kurang Tepat (0)"
                        } else {
                            "Skor ${graded.scoreEarned}/${graded.maxScore}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = graded.prompt,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Jawabanmu:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = graded.userAnswerText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (graded.type == QuestionType.MULTIPLE_CHOICE && !graded.isCorrect && graded.correctOptionIndex != null) {
                        val correctText = graded.options.getOrNull(graded.correctOptionIndex) ?: "-"
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Kunci Jawaban: ${'A' + graded.correctOptionIndex}. $correctText",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Text(
                text = graded.feedback,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Pembahasan Jawaban",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = graded.detailedExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
