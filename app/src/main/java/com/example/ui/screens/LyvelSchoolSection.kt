package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.LyvelSchoolData
import com.example.model.LearnSubTab
import com.example.model.LearnTopic
import com.example.model.SchoolLesson
import com.example.model.SchoolQuiz
import com.example.model.StudyGroup
import com.example.model.StudyGroupMessage
import com.example.ui.components.LyvelAvatar
import com.example.ui.theme.LyvelCyan
import com.example.ui.theme.LyvelElectricPurple
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelStoryGradient
import com.example.ui.theme.LyvelSunriseAmber
import com.example.ui.theme.LyvelSunsetCoral
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LyvelSchoolSubTabBar(
    selectedSubTab: LearnSubTab,
    onSelectSubTab: (LearnSubTab) -> Unit,
    completedLessonsCount: Int,
    totalLessonsCount: Int,
    joinedGroupsCount: Int,
    onOpenLyvelAi: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Kenyan Curriculum Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lyvel_school_hero_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF171C2E),
                                Color(0xFF241634),
                                Color(0xFF1A2A32)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = LyvelSunsetCoral.copy(alpha = 0.2f),
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = "LYVEL School",
                                tint = LyvelSunsetCoral,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LYVEL School 🇰🇪",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Free KCSE, Kiswahili & Maths lessons, quizzes and Kenyan school study groups.",
                            color = Color(0xFFD1D5DB),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Surface(
                            color = LyvelGreen.copy(alpha = 0.18f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "$completedLessonsCount/$totalLessonsCount done",
                                color = LyvelGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (joinedGroupsCount > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$joinedGroupsCount groups",
                                color = LyvelCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Featured lyvel AI Tutor Strip inside Learn
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF191220),
            border = BorderStroke(1.dp, LyvelSunsetCoral.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenLyvelAi)
                .testTag("learn_open_lyvel_ai")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(LyvelStoryGradient)
                ) {
                    Icon(
                        imageVector = Icons.Default.SmartToy,
                        contentDescription = "lyvel AI",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "lyvel AI",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Surface(
                            color = LyvelSunsetCoral.copy(alpha = 0.22f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "Tutor",
                                color = LyvelSunsetCoral,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = "Ask any subject question • Voice, Explanations & Quizzes",
                        color = Color(0xFFD1D5DB),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = LyvelSunsetCoral,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Ask",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Sub-Tabs: Lessons | Quizzes | Study Groups | lyvel AI | Feed
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("learn_subtabs_row")
        ) {
            items(LearnSubTab.entries) { subTab ->
                val isSelected = selectedSubTab == subTab
                val icon = when (subTab) {
                    LearnSubTab.LESSONS -> Icons.AutoMirrored.Filled.MenuBook
                    LearnSubTab.QUIZZES -> Icons.Default.Quiz
                    LearnSubTab.STUDY_GROUPS -> Icons.Default.Groups
                    LearnSubTab.POSTS -> Icons.Default.School
                }
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectSubTab(subTab) },
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = subTab.label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LyvelCyan.copy(alpha = 0.22f),
                        selectedLabelColor = LyvelCyan,
                        selectedLeadingIconColor = LyvelCyan
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("learn_subtab_${subTab.name.lowercase()}")
                )
            }
            item(key = "lyvel_ai_chip") {
                FilterChip(
                    selected = false,
                    onClick = onOpenLyvelAi,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = null,
                            tint = LyvelSunsetCoral,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "lyvel AI",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = LyvelSunsetCoral
                        )
                    },
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = LyvelSunsetCoral.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("learn_subtab_lyvel_ai")
                )
            }
        }
    }
}

fun LazyListScope.lyvelSchoolSectionItems(
    selectedTopic: LearnTopic,
    selectedSubTab: LearnSubTab,
    lessons: List<SchoolLesson>,
    quizzes: List<SchoolQuiz>,
    completedLessonIds: Set<String>,
    quizBestScores: Map<String, Pair<Int, Int>>,
    studyGroups: List<StudyGroup>,
    onOpenLesson: (SchoolLesson) -> Unit,
    onOpenQuiz: (SchoolQuiz) -> Unit,
    onToggleJoinGroup: (String) -> Unit,
    onOpenGroupChat: (StudyGroup) -> Unit,
    onOpenCreateGroup: () -> Unit,
    onCreateSchoolPost: () -> Unit,
    onResetTopicToAll: () -> Unit
) {
    val topicKey = selectedTopic.key

    when (selectedSubTab) {
        LearnSubTab.LESSONS -> {
            val filteredLessons = if (topicKey == null) {
                lessons
            } else {
                lessons.filter { it.subjectKey.equals(topicKey, ignoreCase = true) }
            }
            if (filteredLessons.isEmpty()) {
                item(key = "empty_lessons") {
                    LyvelSchoolEmptyTopicCard(
                        title = "No ${selectedTopic.label} lessons yet",
                        subtitle = "Explore KCSE, Kiswahili, and Maths lessons or share a ${selectedTopic.label} learning post with classmates!",
                        primaryLabel = "Share ${selectedTopic.label} Post",
                        onPrimaryClick = onCreateSchoolPost,
                        onShowAllClick = onResetTopicToAll
                    )
                }
            } else {
                items(filteredLessons, key = { it.id }) { lesson ->
                    SchoolLessonCard(
                        lesson = lesson,
                        isCompleted = completedLessonIds.contains(lesson.id),
                        onClick = { onOpenLesson(lesson) }
                    )
                }
            }
        }

        LearnSubTab.QUIZZES -> {
            val filteredQuizzes = if (topicKey == null) {
                quizzes
            } else {
                quizzes.filter { it.subjectKey.equals(topicKey, ignoreCase = true) }
            }
            if (filteredQuizzes.isEmpty()) {
                item(key = "empty_quizzes") {
                    LyvelSchoolEmptyTopicCard(
                        title = "No ${selectedTopic.label} quizzes yet",
                        subtitle = "Try our free KCSE, Kiswahili, and Maths revision quizzes or view all topics.",
                        primaryLabel = "View All Quizzes",
                        onPrimaryClick = onResetTopicToAll,
                        onShowAllClick = null
                    )
                }
            } else {
                items(filteredQuizzes, key = { it.id }) { quiz ->
                    SchoolQuizCard(
                        quiz = quiz,
                        bestScore = quizBestScores[quiz.id],
                        onClick = { onOpenQuiz(quiz) }
                    )
                }
            }
        }

        LearnSubTab.STUDY_GROUPS -> {
            val filteredGroups = if (topicKey == null) {
                studyGroups
            } else {
                studyGroups.filter { it.subjectKey.equals(topicKey, ignoreCase = true) }
            }
            item(key = "study_groups_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kenyan Study Groups",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Join a group for your school or subject",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onOpenCreateGroup,
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("create_study_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "New Group",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (filteredGroups.isEmpty()) {
                item(key = "empty_study_groups") {
                    LyvelSchoolEmptyTopicCard(
                        title = "No ${selectedTopic.label} study groups yet",
                        subtitle = "Create a study group for your school and invite classmates to revise together.",
                        primaryLabel = "Create Study Group",
                        onPrimaryClick = onOpenCreateGroup,
                        onShowAllClick = onResetTopicToAll
                    )
                }
            } else {
                items(filteredGroups, key = { it.id }) { group ->
                    StudyGroupCard(
                        group = group,
                        onToggleJoin = { onToggleJoinGroup(group.id) },
                        onOpenChat = { onOpenGroupChat(group) }
                    )
                }
            }
        }

        LearnSubTab.POSTS -> Unit
    }
}

@Composable
private fun LyvelSchoolEmptyTopicCard(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    onShowAllClick: (() -> Unit)?
) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.School,
                contentDescription = null,
                tint = LyvelCyan,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onPrimaryClick,
                colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(primaryLabel, color = Color.White, fontWeight = FontWeight.Bold)
            }
            if (onShowAllClick != null) {
                TextButton(onClick = onShowAllClick) {
                    Text("Show All Kenyan Topics", color = LyvelCyan, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SchoolLessonCard(
    lesson: SchoolLesson,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("lesson_card_${lesson.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubjectPill(label = lesson.subjectLabel)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${lesson.durationMinutes} min read",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isCompleted) {
                    Surface(
                        color = LyvelGreen.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Completed",
                                tint = LyvelGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Completed",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = LyvelGreen
                            )
                        }
                    }
                }
            }

            Text(
                text = lesson.title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = lesson.level,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = LyvelCyan
            )
            Text(
                text = lesson.summary,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${lesson.sections.size} study notes • Free",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isCompleted) "Review Lesson →" else "Read Lesson →",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = LyvelSunsetCoral
                )
            }
        }
    }
}

@Composable
private fun SchoolQuizCard(
    quiz: SchoolQuiz,
    bestScore: Pair<Int, Int>?,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("quiz_card_${quiz.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SubjectPill(label = quiz.subjectLabel)
                if (bestScore != null) {
                    Surface(
                        color = LyvelGreen.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Best Score",
                                tint = LyvelGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Best: ${bestScore.first}/${bestScore.second}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = LyvelGreen
                            )
                        }
                    }
                }
            }
            Text(
                text = quiz.title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = quiz.level,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Quiz,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (bestScore != null) "Retake Quiz" else "Start Quiz",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyGroupCard(
    group: StudyGroup,
    onToggleJoin: () -> Unit,
    onOpenChat: () -> Unit
) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("study_group_card_${group.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SubjectPill(label = group.subjectLabel)
                Text(
                    text = "${group.membersCount} students",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = group.name,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${group.schoolName} • ${group.level}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = LyvelCyan
            )
            if (group.description.isNotBlank()) {
                Text(
                    text = group.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (group.lastMessage.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Latest: ${group.lastMessage}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onToggleJoin,
                    shape = RoundedCornerShape(20.dp),
                    colors = if (group.isJoined) {
                        ButtonDefaults.outlinedButtonColors(contentColor = LyvelGreen)
                    } else {
                        ButtonDefaults.outlinedButtonColors(contentColor = LyvelSunsetCoral)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("study_group_join_btn_${group.id}")
                ) {
                    Text(
                        text = if (group.isJoined) "Joined ✓" else "Join Group",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = onOpenChat,
                    colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("study_group_open_btn_${group.id}")
                ) {
                    Text(
                        text = "Open Chat",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectPill(label: String) {
    val accent = when (label.lowercase()) {
        "kcse" -> LyvelSunsetCoral
        "kiswahili" -> LyvelSunriseAmber
        "maths" -> LyvelCyan
        "tech" -> LyvelElectricPurple
        "farming" -> LyvelGreen
        else -> LyvelCyan
    }
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = CircleShape
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun LessonReaderDialog(
    lesson: SchoolLesson,
    isCompleted: Boolean,
    onToggleComplete: () -> Unit,
    onTakeQuiz: ((String) -> Unit)?,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("lesson_reader_dialog"),
            topBar = {
                @OptIn(ExperimentalMaterial3Api::class)
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = lesson.subjectLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = LyvelCyan
                            )
                            Text(
                                text = lesson.level,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close lesson")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onToggleComplete,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("lesson_complete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isCompleted) LyvelGreen else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isCompleted) "Completed ✓" else "Mark Complete",
                                fontWeight = FontWeight.Bold,
                                color = if (isCompleted) LyvelGreen else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (lesson.relatedQuizId != null && onTakeQuiz != null) {
                            Button(
                                onClick = { onTakeQuiz(lesson.relatedQuizId) },
                                colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("lesson_take_quiz_button")
                            ) {
                                Text("Take Quiz", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = lesson.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = lesson.summary,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
                lesson.sections.forEach { section ->
                    ElevatedCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = section.heading,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = section.body,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!section.examTip.isNullOrBlank()) {
                                Surface(
                                    color = LyvelCyan.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lightbulb,
                                            contentDescription = "Exam Tip",
                                            tint = LyvelCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "KNEC Exam Tip",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = LyvelCyan
                                            )
                                            Text(
                                                text = section.examTip,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SchoolQuizDialog(
    quiz: SchoolQuiz,
    onQuizCompleted: (score: Int, total: Int) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    var currentIndex by remember(quiz.id) { mutableIntStateOf(0) }
    var selectedOption by remember(quiz.id, currentIndex) { mutableStateOf<Int?>(null) }
    var score by remember(quiz.id) { mutableIntStateOf(0) }
    var isFinished by remember(quiz.id) { mutableStateOf(false) }

    val questions = quiz.questions
    val total = questions.size.coerceAtLeast(1)
    val currentQuestion = questions.getOrNull(currentIndex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("school_quiz_dialog"),
            topBar = {
                @OptIn(ExperimentalMaterial3Api::class)
                TopAppBar(
                    title = {
                        Text(
                            text = "${quiz.subjectLabel} Quiz",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close quiz")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isFinished || currentQuestion == null) {
                    val pct = (score * 100) / total
                    ElevatedCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_result_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = LyvelSunsetCoral,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Quiz Complete!",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Score: $score / $total ($pct%)",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = LyvelGreen
                            )
                            Text(
                                text = when {
                                    pct >= 80 -> "Hongera! Excellent mastery — you're ready for KCSE!"
                                    pct >= 60 -> "Vizuri! Solid progress — review the notes to hit 100%."
                                    else -> "Keep revising! Open the free lesson notes and try again."
                                },
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        currentIndex = 0
                                        selectedOption = null
                                        score = 0
                                        isFinished = false
                                    },
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Retake", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onDismiss,
                                    colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = quiz.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { (currentIndex + 1).toFloat() / total.toFloat() },
                        color = LyvelSunsetCoral,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Text(
                        text = "Question ${currentIndex + 1} of $total",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = LyvelCyan
                    )
                    Text(
                        text = currentQuestion.prompt,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.sp
                    )

                    currentQuestion.options.forEachIndexed { idx, option ->
                        val isAnswered = selectedOption != null
                        val isChosen = selectedOption == idx
                        val isCorrect = idx == currentQuestion.correctIndex
                        val containerColor = when {
                            !isAnswered -> MaterialTheme.colorScheme.surfaceVariant
                            isCorrect -> LyvelGreen.copy(alpha = 0.2f)
                            isChosen && !isCorrect -> LyvelSunsetCoral.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                        Surface(
                            color = containerColor,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isAnswered) {
                                    selectedOption = idx
                                    if (idx == currentQuestion.correctIndex) {
                                        score += 1
                                    }
                                }
                                .testTag("quiz_option_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${'A' + idx}.",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAnswered && isCorrect) LyvelGreen else LyvelSunsetCoral
                                )
                                Text(
                                    text = option,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (selectedOption != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (selectedOption == currentQuestion.correctIndex) "Correct!" else "Explanation",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (selectedOption == currentQuestion.correctIndex) LyvelGreen else LyvelSunsetCoral
                                )
                                Text(
                                    text = currentQuestion.explanation,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (currentIndex + 1 < total) {
                                    currentIndex += 1
                                    selectedOption = null
                                } else {
                                    isFinished = true
                                    onQuizCompleted(score, total)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quiz_next_button")
                        ) {
                            Text(
                                text = if (currentIndex + 1 < total) "Next Question" else "Finish & View Score",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateStudyGroupDialog(
    onCreate: (name: String, schoolName: String, subjectKey: String, level: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    var groupName by remember { mutableStateOf("") }
    var schoolName by remember { mutableStateOf("") }
    var subjectKey by remember { mutableStateOf("kcse") }
    var level by remember { mutableStateOf("Form 4 • KCSE") }
    var description by remember { mutableStateOf("") }

    val subjects = LyvelSchoolData.subjectTagOptions.filter { it.first != null }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Study Group", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .testTag("create_study_group_dialog")
            ) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Group Name") },
                    placeholder = { Text("e.g. Alliance Form 4 Maths") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_group_name_input")
                )
                OutlinedTextField(
                    value = schoolName,
                    onValueChange = { schoolName = it },
                    label = { Text("School Name") },
                    placeholder = { Text("e.g. Alliance High School") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_group_school_input")
                )
                Text(
                    text = "Subject / Topic",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(subjects) { (key, label) ->
                        val k = key ?: "kcse"
                        FilterChip(
                            selected = subjectKey == k,
                            onClick = { subjectKey = k },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.testTag("study_group_subject_$k")
                        )
                    }
                }
                OutlinedTextField(
                    value = level,
                    onValueChange = { level = it },
                    label = { Text("Class / Level") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Study Focus (Optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (groupName.isNotBlank()) {
                        onCreate(groupName, schoolName, subjectKey, level, description)
                    }
                },
                enabled = groupName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                modifier = Modifier.testTag("study_group_confirm_create_button")
            ) {
                Text("Create", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun StudyGroupChatDialog(
    group: StudyGroup,
    messages: List<StudyGroupMessage>,
    currentUserId: String,
    onToggleJoin: () -> Unit,
    onSendMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    var draft by remember(group.id) { mutableStateOf("") }
    val reversedMessages = remember(messages) { messages.asReversed() }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .testTag("study_group_chat_dialog"),
            topBar = {
                @OptIn(ExperimentalMaterial3Api::class)
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = group.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${group.schoolName} • ${group.membersCount} students",
                                fontSize = 11.sp,
                                color = LyvelCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        TextButton(onClick = onToggleJoin) {
                            Text(
                                text = if (group.isJoined) "Joined ✓" else "Join",
                                fontWeight = FontWeight.Bold,
                                color = if (group.isJoined) LyvelGreen else LyvelSunsetCoral
                            )
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Ask a question or share notes...") },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("study_group_chat_input")
                        )
                        FilledIconButton(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    onSendMessage(draft)
                                    draft = ""
                                }
                            },
                            enabled = draft.isNotBlank(),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = LyvelSunsetCoral),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("study_group_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send study message",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                reverseLayout = true,
                verticalArrangement = Arrangement.Bottom,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                items(reversedMessages, key = { it.id }) { msg ->
                    val isMe = msg.senderId == currentUserId || msg.senderId == "user_me"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (!isMe) {
                            LyvelAvatar(
                                avatarUrl = msg.senderAvatar,
                                size = 30.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Surface(
                            color = if (isMe) LyvelSunsetCoral else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (!isMe) {
                                    Text(
                                        text = msg.senderName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LyvelCyan
                                    )
                                }
                                Text(
                                    text = msg.text,
                                    fontSize = 14.sp,
                                    color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = timeFormat.format(Date(msg.timestamp)),
                                    fontSize = 10.sp,
                                    color = if (isMe) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
