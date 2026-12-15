package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.MediaUploadHelper
import com.example.media.PendingUploadKind
import com.example.media.PendingUploadStatus
import com.example.model.HomeFeedMode
import com.example.model.LearnSubTab
import com.example.model.LearnTopic
import com.example.model.SchoolLesson
import com.example.model.SchoolQuiz
import com.example.ui.components.LyvelTopAppBar
import com.example.ui.components.OfflineConnectionBanner
import com.example.ui.theme.LyvelCyan
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.viewmodel.LyvelViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: LyvelViewModel,
    onNavigateToLive: () -> Unit,
    onCreatePostClick: () -> Unit,
    onAddStoryClick: () -> Unit = onCreatePostClick,
    onNotificationsClick: () -> Unit,
    onAppearanceClick: () -> Unit = {},
    onOpenLyvelAi: () -> Unit = {},
    onUserClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeLesson by remember { mutableStateOf<SchoolLesson?>(null) }
    var activeQuiz by remember { mutableStateOf<SchoolQuiz?>(null) }
    var showCreateStudyGroup by remember { mutableStateOf(false) }
    val unreadNotifs = remember(state.notifications) { state.notifications.count { !it.isRead } }
    val feedPendingUploads = remember(state.pendingUploads) {
        state.pendingUploads.filter { it.kind == PendingUploadKind.POST || it.kind == PendingUploadKind.STORY }
    }

    val activeStories = remember(state.stories) {
        state.stories.filterNot { it.isExpired() }
    }

    val safePosts = remember(state.posts, state.currentUser.isUnder18) {
        state.posts.filter { viewModel.isSafeForCurrentUser(it) }
    }

    val displayedPosts = remember(safePosts, state.homeFeedMode, state.selectedLearnTopic) {
        if (state.homeFeedMode == HomeFeedMode.FEED) {
            safePosts
        } else {
            safePosts.filter { post ->
                val cat = post.resolvedLearnCategory()
                cat != null && (state.selectedLearnTopic.key == null || cat == state.selectedLearnTopic.key)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Top Bar with live Online pill & notifications bell
            LyvelTopAppBar(
                onNotificationsClick = onNotificationsClick,
                unreadNotificationsCount = unreadNotifs,
                connectionStatus = state.connectionStatus,
                onStatusClick = { viewModel.refreshFromServer() },
                ghostModeEnabled = state.ghostModeEnabled
            )

            // Offline / Reconnect Banner
            OfflineConnectionBanner(
                connectionStatus = state.connectionStatus,
                onRetryClick = {
                    viewModel.refreshFromServer()
                    viewModel.retryAllPendingUploads(context)
                }
            )

            // Queued Post/Story Uploads Banner
            if (feedPendingUploads.isNotEmpty()) {
                val item = feedPendingUploads.first()
                val isRetrying = item.status == PendingUploadStatus.UPLOADING
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("home_pending_upload_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isRetrying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.WifiOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRetrying) {
                                    "Retrying upload..."
                                } else {
                                    item.errorMessage.ifBlank { MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE }
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            val label = when {
                                item.kind == PendingUploadKind.STORY -> "Story"
                                item.isVideo -> "Video"
                                else -> "Photo"
                            }
                            Text(
                                text = if (feedPendingUploads.size > 1) {
                                    "$label queued (+${feedPendingUploads.size - 1} more) — auto-retries online"
                                } else {
                                    "$label queued — auto-retries when internet returns"
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                scope.launch {
                                    val res = viewModel.retryPendingUpload(context, item.id)
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "Queued upload published!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isRetrying,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("home_retry_upload_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(
                            onClick = { viewModel.dismissPendingUpload(context, item.id) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss queued upload",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Top Switcher: Feed | LYVEL Learn (+ Under-18 Safe Mode indicator)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.weight(1f)
                ) {
                    SegmentedButton(
                        selected = state.homeFeedMode == HomeFeedMode.FEED,
                        onClick = { viewModel.setHomeFeedMode(HomeFeedMode.FEED) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("home_mode_feed_tab")
                    ) {
                        Text("Home", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    SegmentedButton(
                        selected = state.homeFeedMode == HomeFeedMode.LEARN,
                        onClick = { viewModel.setHomeFeedMode(HomeFeedMode.LEARN) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("home_mode_learn_tab")
                    ) {
                        Text("Learn", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (state.currentUser.isUnder18) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = LyvelCyan.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.testTag("under18_safe_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Youth Safe Mode",
                                tint = LyvelCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Safe",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = LyvelCyan
                            )
                        }
                    }
                }
            }

            // LYVEL School / Learn Topic Filter Chips
            if (state.homeFeedMode == HomeFeedMode.LEARN) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(LearnTopic.entries) { topic ->
                        val selected = state.selectedLearnTopic == topic
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setLearnTopic(topic) },
                            label = {
                                Text(
                                    text = topic.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LyvelSunsetCoral,
                                selectedLabelColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("learn_topic_${topic.name.lowercase()}")
                        )
                    }
                }
                LyvelSchoolSubTabBar(
                    selectedSubTab = state.learnSubTab,
                    onSelectSubTab = { viewModel.setLearnSubTab(it) },
                    completedLessonsCount = state.completedLessonIds.size,
                    totalLessonsCount = state.schoolLessons.size,
                    joinedGroupsCount = state.studyGroups.count { it.isJoined },
                    onOpenLyvelAi = onOpenLyvelAi
                )
            }

            // Pull-to-refresh Server-First Feed
            PullToRefreshBox(
                isRefreshing = state.connectionStatus.isRefreshing,
                onRefresh = { viewModel.refreshFromServer() },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_feed_list"),
                    contentPadding = PaddingValues(bottom = 112.dp)
                ) {
                    // Stories Row (shown in main Feed mode)
                    if (state.homeFeedMode == HomeFeedMode.FEED) {
                        item {
                            StoriesTray(
                                currentUser = state.currentUser,
                                stories = activeStories,
                                activeLiveStream = state.activeLiveStream,
                                onStoryClick = { story ->
                                    viewModel.viewStory(story.id)
                                    viewModel.setSelectedStory(story)
                                },
                                onAddStoryClick = onAddStoryClick,
                                onLiveClick = onNavigateToLive
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }

                    if (state.homeFeedMode == HomeFeedMode.LEARN && state.learnSubTab != LearnSubTab.POSTS) {
                        lyvelSchoolSectionItems(
                            selectedTopic = state.selectedLearnTopic,
                            selectedSubTab = state.learnSubTab,
                            lessons = state.schoolLessons,
                            quizzes = state.schoolQuizzes,
                            completedLessonIds = state.completedLessonIds,
                            quizBestScores = state.quizBestScores,
                            studyGroups = state.studyGroups,
                            onOpenLesson = { activeLesson = it },
                            onOpenQuiz = { activeQuiz = it },
                            onToggleJoinGroup = { groupId -> viewModel.toggleJoinStudyGroup(groupId) },
                            onOpenGroupChat = { group -> viewModel.openStudyGroup(group) },
                            onOpenCreateGroup = { showCreateStudyGroup = true },
                            onCreateSchoolPost = onCreatePostClick,
                            onResetTopicToAll = { viewModel.setLearnTopic(LearnTopic.ALL) }
                        )
                    } else if (displayedPosts.isEmpty()) {
                        item {
                            val isLearnMode = state.homeFeedMode == HomeFeedMode.LEARN
                            ElevatedCard(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 28.dp)
                                    .testTag(if (isLearnMode) "empty_learn_card" else "empty_feed_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isLearnMode) Icons.Default.School else Icons.Default.Videocam,
                                        contentDescription = null,
                                        tint = if (isLearnMode) LyvelCyan else LyvelSunsetCoral,
                                        modifier = Modifier.size(42.dp)
                                    )
                                    Text(
                                        text = if (isLearnMode) {
                                            "LYVEL School • ${state.selectedLearnTopic.label}"
                                        } else {
                                            "No Posts Yet"
                                        },
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isLearnMode) {
                                            "Watch or publish short educational videos for school, business, farming, and tech."
                                        } else {
                                            "Share your first photo or video with the Lyvel community."
                                        },
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = onCreatePostClick,
                                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                                        shape = RoundedCornerShape(24.dp),
                                        modifier = Modifier.testTag("empty_feed_create_button")
                                    ) {
                                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isLearnMode) "Share Learning Video" else "Create Post",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (isLearnMode) {
                                        TextButton(onClick = { viewModel.setHomeFeedMode(HomeFeedMode.FEED) }) {
                                            Text("Back to Main Feed", color = LyvelCyan, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Feed Posts
                        items(displayedPosts, key = { it.id }) { post ->
                            PostCard(
                                post = post,
                                currentUserId = state.currentUser.id,
                                onLikeClick = { viewModel.toggleLikePost(post.id) },
                                onCommentClick = { viewModel.setSelectedPostComments(post) },
                                onRepostClick = {
                                    viewModel.toggleRepost(post.id)
                                    Toast.makeText(
                                        context,
                                        if (!post.isReposted) "Reposted to your profile!" else "Repost removed",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onShareClick = {
                                    viewModel.sharePost(post.id)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${post.authorName} on LYVEL: ${post.caption}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share via LYVEL"))
                                },
                                onSaveClick = {
                                    val wasSaved = post.isSaved
                                    viewModel.toggleSavePostOffline(context, post)
                                    Toast.makeText(
                                        context,
                                        if (!wasSaved) "Saving post for offline viewing..." else "Removed from Saved & Offline",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onUserClick = onUserClick,
                                onReportClick = { id, reason ->
                                    viewModel.reportEntity(id, "POST", post.caption.take(40), reason)
                                    Toast.makeText(context, "Report submitted to Lyvel moderation", Toast.LENGTH_SHORT).show()
                                },
                                onDeleteClick = { id ->
                                    viewModel.deletePost(id)
                                    Toast.makeText(context, "Post removed", Toast.LENGTH_SHORT).show()
                                },
                                onEditClick = { id, caption, hashtags, location, fontPreset, textBackgroundPreset, learnCategory ->
                                    viewModel.editPost(
                                        postId = id,
                                        caption = caption,
                                        hashtags = hashtags,
                                        location = location,
                                        fontPreset = fontPreset,
                                        textBackgroundPreset = textBackgroundPreset,
                                        learnCategory = learnCategory,
                                        updateLearnCategory = true
                                    )
                                    Toast.makeText(context, "Post updated", Toast.LENGTH_SHORT).show()
                                },
                                onPostViewed = { viewModel.recordPostView(post.id) }
                            )
                        }
                    }
                }
            }
        }

        // Active Comments Modal Sheet
        val followingIds = remember(state.creators) {
            state.creators.filter { it.isFollowing }.map { it.id }.toSet()
        }
        state.selectedPostComments?.let { activePost ->
            CommentsSheet(
                post = activePost,
                currentUser = state.currentUser,
                onDismiss = { viewModel.setSelectedPostComments(null) },
                onAddComment = { text ->
                    viewModel.addComment(activePost.id, text)
                },
                onAddReply = { commentId, text ->
                    viewModel.addCommentReply(activePost.id, commentId, text)
                },
                followingIds = followingIds,
                onFollowClick = { authorId -> viewModel.toggleFollowCreator(authorId) },
                onLikeCommentClick = { commentId -> viewModel.toggleLikeComment(activePost.id, commentId) }
            )
        }

        // Active Story Viewer Modal
        state.selectedStory?.let { activeStory ->
            val storyIndex = activeStories.indexOfFirst { it.id == activeStory.id }
            StoryViewerModal(
                story = activeStory,
                ghostModeEnabled = state.ghostModeEnabled,
                onClose = { viewModel.setSelectedStory(null) },
                onLikeStory = { viewModel.toggleLikeStory(activeStory.id) },
                onReaction = { emoji ->
                    if (emoji == "❤️" && !activeStory.isLiked) {
                        viewModel.toggleLikeStory(activeStory.id)
                    }
                    viewModel.replyToStory(activeStory.id, "Reacted $emoji")
                    Toast.makeText(context, "Reacted $emoji to ${activeStory.authorName}'s story", Toast.LENGTH_SHORT).show()
                },
                onReply = { reply ->
                    viewModel.replyToStory(activeStory.id, reply)
                    Toast.makeText(context, "Sent reply to ${activeStory.authorName}", Toast.LENGTH_SHORT).show()
                },
                onNextStory = {
                    if (storyIndex >= 0 && storyIndex < activeStories.size - 1) {
                        val next = activeStories[storyIndex + 1]
                        viewModel.viewStory(next.id)
                        viewModel.setSelectedStory(next)
                    } else {
                        viewModel.setSelectedStory(null)
                    }
                },
                onPrevStory = {
                    if (storyIndex > 0) {
                        val prev = activeStories[storyIndex - 1]
                        viewModel.setSelectedStory(prev)
                    }
                }
            )
        }

        activeLesson?.let { lesson ->
            LessonReaderDialog(
                lesson = lesson,
                isCompleted = state.completedLessonIds.contains(lesson.id),
                onToggleComplete = {
                    val wasCompleted = state.completedLessonIds.contains(lesson.id)
                    viewModel.toggleLessonCompleted(lesson.id)
                    Toast.makeText(
                        context,
                        if (wasCompleted) "Lesson marked incomplete" else "Lesson completed!",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onTakeQuiz = { quizId ->
                    val quiz = state.schoolQuizzes.firstOrNull { it.id == quizId }
                    activeLesson = null
                    if (quiz != null) {
                        activeQuiz = quiz
                    }
                },
                onDismiss = { activeLesson = null }
            )
        }

        activeQuiz?.let { quiz ->
            SchoolQuizDialog(
                quiz = quiz,
                onQuizCompleted = { score, total ->
                    viewModel.recordQuizScore(quiz.id, score, total)
                },
                onDismiss = { activeQuiz = null }
            )
        }

        if (showCreateStudyGroup) {
            CreateStudyGroupDialog(
                onCreate = { name, schoolName, subjectKey, level, description ->
                    val created = viewModel.createStudyGroup(name, schoolName, subjectKey, level, description)
                    showCreateStudyGroup = false
                    if (created != null) {
                        Toast.makeText(context, "Study group created!", Toast.LENGTH_SHORT).show()
                        viewModel.openStudyGroup(created)
                    }
                },
                onDismiss = { showCreateStudyGroup = false }
            )
        }

        state.activeStudyGroup?.let { group ->
            StudyGroupChatDialog(
                group = group,
                messages = state.studyGroupMessagesByGroupId[group.id].orEmpty(),
                currentUserId = state.currentUser.id,
                onToggleJoin = { viewModel.toggleJoinStudyGroup(group.id) },
                onSendMessage = { text -> viewModel.sendStudyGroupMessage(group.id, text) },
                onDismiss = { viewModel.openStudyGroup(null) }
            )
        }
    }
}
