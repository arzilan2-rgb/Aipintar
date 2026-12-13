package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.StudyActivityEntity
import com.example.data.local.TopicMasteryEntity
import com.example.model.MasteryLevel
import com.example.model.StudySubject
import com.example.ui.ProgressSummaryStats
import com.example.ui.ReviewAttemptDetail
import com.example.ui.components.FirebaseSampleModeBanner
import com.example.ui.components.MasteryBadgePill
import com.example.ui.components.SubjectAccentDot
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimestamp

@Composable
fun ProgressScreen(
    subjects: List<StudySubject>,
    stats: ProgressSummaryStats,
    topicMasteries: List<TopicMasteryEntity>,
    quizAttempts: List<QuizAttemptEntity>,
    recentActivities: List<StudyActivityEntity>,
    historyFilter: String,
    reviewDetail: ReviewAttemptDetail?,
    onHistoryFilterChange: (String) -> Unit,
    onPracticeTopic: (StudySubject, String) -> Unit,
    onOpenAttemptReview: (QuizAttemptEntity) -> Unit,
    onCloseAttemptReview: () -> Unit,
    onExploreHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (reviewDetail != null) {
        BackHandler(onBack = onCloseAttemptReview)
        AttemptReviewDetailView(
            detail = reviewDetail,
            onBack = onCloseAttemptReview,
            modifier = modifier
        )
        return
    }

    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val filteredActivities = remember(recentActivities, historyFilter) {
        when (historyFilter) {
            "QUIZ" -> recentActivities.filter { it.activityType == "QUIZ" }
            "TUTOR" -> recentActivities.filter { it.activityType == "TUTOR" }
            else -> recentActivities
        }
    }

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
                MasteryOverviewCard(stats = stats)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiTile(
                        title = "Topik Dipelajari",
                        value = "${stats.totalTopicsStudied}",
                        icon = Icons.Filled.School,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiTile(
                        title = "Kuis Selesai",
                        value = "${stats.totalQuizzesCompleted}",
                        icon = Icons.Filled.Quiz,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiTile(
                        title = "Rata-rata Kuis",
                        value = if (stats.totalQuizzesCompleted > 0) "${stats.averageQuizScore}%" else "-",
                        icon = Icons.Filled.Analytics,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text(
                    text = "Penguasaan Materi per Topik",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            if (topicMasteries.isEmpty()) {
                item {
                    EmptyProgressCard(
                        title = "Belum ada catatan penguasaan topik",
                        description = "Mulai diskusi di Tutor AI atau selesaikan kuis pertama untuk melihat grafik dan tingkat penguasaan materimu.",
                        ctaLabel = "Jelajahi Mata Pelajaran",
                        onCtaClick = onExploreHome
                    )
                }
            } else {
                items(topicMasteries, key = { it.masteryKey }) { mastery ->
                    val subject = subjectMap[mastery.subjectId]
                    TopicMasteryCard(
                        mastery = mastery,
                        accentColor = subject?.accentColor ?: MaterialTheme.colorScheme.primary,
                        onPracticeClick = {
                            if (subject != null) {
                                onPracticeTopic(subject, mastery.topic)
                            }
                        }
                    )
                }
            }

            if (quizAttempts.isNotEmpty()) {
                item {
                    Text(
                        text = "Riwayat Nilai & Pembahasan Kuis",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                items(quizAttempts.take(8), key = { it.id }) { attempt ->
                    QuizAttemptSummaryCard(
                        attempt = attempt,
                        onReviewClick = { onOpenAttemptReview(attempt) }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Jejak Aktivitas Belajar",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "Semua", "QUIZ" to "Kuis", "TUTOR" to "Tutor AI").forEach { (key, label) ->
                        FilterChip(
                            selected = historyFilter == key,
                            onClick = { onHistoryFilterChange(key) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("history_filter_${key.lowercase()}")
                        )
                    }
                }
            }

            if (filteredActivities.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada aktivitas pada filter ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(filteredActivities, key = { it.id }) { activity ->
                    StudyActivityRowCard(activity = activity)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MasteryOverviewCard(stats: ProgressSummaryStats) {
    val trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
    val ringColor = MaterialTheme.colorScheme.secondaryContainer
    val progressSweep = (stats.overallMasteryScore.coerceIn(0, 100) / 100f) * 360f

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 10.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = progressSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${stats.overallMasteryScore}%",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Mastery",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Statistik & Penguasaan",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                MasteryBadgePill(
                    level = stats.overallMasteryLevel,
                    score = stats.overallMasteryScore
                )
                Text(
                    text = if (stats.totalTopicsStudied == 0) {
                        "Selesaikan sesi tutor atau kuis untuk memetakan tingkat penguasaan materimu."
                    } else {
                        "Kamu telah mempelajari ${stats.totalTopicsStudied} topik dan menyelesaikan ${stats.totalQuizzesCompleted} kuis."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
private fun StatKpiTile(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TopicMasteryCard(
    mastery: TopicMasteryEntity,
    accentColor: Color,
    onPracticeClick: () -> Unit
) {
    val level = MasteryLevel.fromScore(mastery.masteryScore)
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
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SubjectAccentDot(color = accentColor)
                    Column {
                        Text(
                            text = mastery.topic,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${mastery.subjectName} • ${mastery.studySessionsCount} sesi tutor • ${mastery.quizzesCompletedCount} kuis",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                MasteryBadgePill(level = level, score = mastery.masteryScore)
            }

            LinearProgressIndicator(
                progress = { (mastery.masteryScore / 100f).coerceIn(0f, 1f) },
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (mastery.bestScorePercentage != null) {
                        "Skor terbaik kuis: ${mastery.bestScorePercentage}%"
                    } else {
                        "Belum ada kuis pada topik ini"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onPracticeClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Latih Kuis", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun QuizAttemptSummaryCard(
    attempt: QuizAttemptEntity,
    onReviewClick: () -> Unit
) {
    Surface(
        onClick = onReviewClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "${attempt.subjectName} — ${attempt.topic}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${attempt.questionType} • ${attempt.totalQuestions} soal • ${formatDuration(attempt.durationSeconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatTimestamp(attempt.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                MasteryBadgePill(
                    level = MasteryLevel.fromScore(attempt.percentage),
                    score = attempt.percentage
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Lihat Pembahasan →",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun StudyActivityRowCard(activity: StudyActivityEntity) {
    val isQuiz = activity.activityType == "QUIZ"
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isQuiz) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isQuiz) Icons.Filled.Quiz else Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = if (isQuiz) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.headline,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${activity.subjectName} • ${activity.detail}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatTimestamp(activity.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (activity.scorePercentage != null) {
                Text(
                    text = "${activity.scorePercentage}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun EmptyProgressCard(
    title: String,
    description: String,
    ctaLabel: String,
    onCtaClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onCtaClick) {
                Text(ctaLabel)
            }
        }
    }
}

@Composable
private fun AttemptReviewDetailView(
    detail: ReviewAttemptDetail,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val attempt = detail.attempt
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                    Column {
                        Text(
                            text = "Pembahasan Riwayat Kuis",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${attempt.subjectName} • ${attempt.topic} • ${attempt.percentage}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                FirebaseSampleModeBanner()
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = attempt.summaryFeedback,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            items(detail.gradedAnswers, key = { it.questionNumber }) { graded ->
                GradedAnswerExplanationCard(graded = graded)
            }
        }
    }
}
