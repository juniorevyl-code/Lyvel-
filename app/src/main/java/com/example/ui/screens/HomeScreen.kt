package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Videocam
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
import com.example.ui.components.LyvelTopAppBar
import com.example.ui.components.OfflineConnectionBanner
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.viewmodel.LyvelViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: LyvelViewModel,
    onNavigateToLive: () -> Unit,
    onCreatePostClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAppearanceClick: () -> Unit = {},
    onUserClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val unreadNotifs = remember(state.notifications) { state.notifications.count { !it.isRead } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Top Bar with live Online pill
            LyvelTopAppBar(
                onLiveClick = onNavigateToLive,
                onCreateClick = onCreatePostClick,
                onNotificationsClick = onNotificationsClick,
                onAppearanceClick = onAppearanceClick,
                unreadNotificationsCount = unreadNotifs,
                connectionStatus = state.connectionStatus,
                onStatusClick = { viewModel.refreshFromServer() }
            )

            // Offline / Reconnect Banner
            OfflineConnectionBanner(
                connectionStatus = state.connectionStatus,
                onRetryClick = { viewModel.refreshFromServer() }
            )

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
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    // Stories Row
                    item {
                        StoriesTray(
                            currentUser = state.currentUser,
                            stories = state.stories,
                            onStoryClick = { story ->
                                viewModel.viewStory(story.id)
                                viewModel.setSelectedStory(story)
                            },
                            onAddStoryClick = onCreatePostClick
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    if (state.posts.isEmpty()) {
                        item {
                            ElevatedCard(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 28.dp)
                                    .testTag("empty_feed_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Videocam,
                                        contentDescription = null,
                                        tint = LyvelSunsetCoral,
                                        modifier = Modifier.size(42.dp)
                                    )
                                    Text(
                                        text = "No Posts Yet",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Share your first photo or video with the Lyvel community.",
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
                                        Text("Create Post", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        // Feed Posts
                        items(state.posts, key = { it.id }) { post ->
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
                                onSaveClick = {
                                    viewModel.toggleSavePost(post.id)
                                    Toast.makeText(
                                        context,
                                        if (!post.isSaved) "Saved to your bookmarks" else "Removed from bookmarks",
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
                                onPostViewed = { viewModel.recordPostView(post.id) }
                            )
                        }
                    }
                }
            }
        }

        // Active Comments Modal Sheet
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
                }
            )
        }

        // Active Story Viewer Modal
        state.selectedStory?.let { activeStory ->
            val storyIndex = state.stories.indexOfFirst { it.id == activeStory.id }
            StoryViewerModal(
                story = activeStory,
                onClose = { viewModel.setSelectedStory(null) },
                onReaction = { emoji ->
                    Toast.makeText(context, "Reacted $emoji to story", Toast.LENGTH_SHORT).show()
                },
                onReply = { reply ->
                    viewModel.sendMessage("chat_1", "Replied to story: $reply")
                    Toast.makeText(context, "Sent reply via Direct Message", Toast.LENGTH_SHORT).show()
                },
                onNextStory = {
                    if (storyIndex < state.stories.size - 1) {
                        val next = state.stories[storyIndex + 1]
                        viewModel.viewStory(next.id)
                        viewModel.setSelectedStory(next)
                    } else {
                        viewModel.setSelectedStory(null)
                    }
                },
                onPrevStory = {
                    if (storyIndex > 0) {
                        val prev = state.stories[storyIndex - 1]
                        viewModel.setSelectedStory(prev)
                    }
                }
            )
        }
    }
}
