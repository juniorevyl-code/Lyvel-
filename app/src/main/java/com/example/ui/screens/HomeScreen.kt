package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.Post
import com.example.model.Story
import com.example.ui.components.LyvelTopAppBar
import com.example.ui.viewmodel.LyvelViewModel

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
            // Header Top Bar
            LyvelTopAppBar(
                onLiveClick = onNavigateToLive,
                onCreateClick = onCreatePostClick,
                onNotificationsClick = onNotificationsClick,
                onAppearanceClick = onAppearanceClick,
                unreadNotificationsCount = unreadNotifs
            )

            // Feed Content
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

                // Feed Posts
                items(state.posts, key = { it.id }) { post ->
                    PostCard(
                        post = post,
                        currentUserId = state.currentUser.id,
                        onLikeClick = { viewModel.toggleLikePost(post.id) },
                        onCommentClick = { viewModel.setSelectedPostComments(post) },
                        onRepostClick = {
                            viewModel.toggleRepost(post.id)
                            Toast.makeText(context, if (!post.isReposted) "Reposted to your profile!" else "Repost removed", Toast.LENGTH_SHORT).show()
                        },
                        onSaveClick = {
                            viewModel.toggleSavePost(post.id)
                            Toast.makeText(context, if (!post.isSaved) "Saved to your bookmarks" else "Removed from bookmarks", Toast.LENGTH_SHORT).show()
                        },
                        onUserClick = onUserClick,
                        onReportClick = { id, reason ->
                            viewModel.reportEntity(id, "POST", post.caption.take(40), reason)
                            Toast.makeText(context, "Report submitted to Lyvel moderation", Toast.LENGTH_SHORT).show()
                        },
                        onDeleteClick = { id ->
                            viewModel.deletePost(id)
                            Toast.makeText(context, "Post deleted", Toast.LENGTH_SHORT).show()
                        }
                    )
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
                    // Route story reply into Direct Messages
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
