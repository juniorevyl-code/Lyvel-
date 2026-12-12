package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Comment
import com.example.model.Post
import com.example.model.Reel
import com.example.model.User
import com.example.ui.components.LyvelAvatar
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.lyvelTextBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    post: Post,
    currentUser: User,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit,
    onAddReply: (String, String) -> Unit,
    followingIds: Set<String> = emptySet(),
    onFollowClick: (String) -> Unit = {},
    onLikeCommentClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    CommentsSheetModal(
        comments = post.comments,
        currentUser = currentUser,
        onDismiss = onDismiss,
        onAddComment = onAddComment,
        onAddReply = onAddReply,
        followingIds = followingIds,
        onFollowClick = onFollowClick,
        onLikeCommentClick = onLikeCommentClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelCommentsSheet(
    reel: Reel,
    currentUser: User,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit,
    onAddReply: (String, String) -> Unit,
    followingIds: Set<String> = emptySet(),
    onFollowClick: (String) -> Unit = {},
    onLikeCommentClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    CommentsSheetModal(
        comments = reel.comments,
        currentUser = currentUser,
        onDismiss = onDismiss,
        onAddComment = onAddComment,
        onAddReply = onAddReply,
        followingIds = followingIds,
        onFollowClick = onFollowClick,
        onLikeCommentClick = onLikeCommentClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsSheetModal(
    comments: List<Comment>,
    currentUser: User,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit,
    onAddReply: (String, String) -> Unit,
    followingIds: Set<String> = emptySet(),
    onFollowClick: (String) -> Unit = {},
    onLikeCommentClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var commentText by remember { mutableStateOf("") }
    var replyingToCommentId by remember { mutableStateOf<String?>(null) }
    var replyingToUsername by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("comments_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Comments (${comments.size})",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            // Comments List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No comments yet.\nStart the conversation!",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    items(comments, key = { it.id }) { comment ->
                        val isSelf = comment.authorId == currentUser.id || comment.authorId == "user_me"
                        CommentRow(
                            comment = comment,
                            showFollowButton = !isSelf && comment.authorId.isNotBlank(),
                            isFollowingAuthor = followingIds.contains(comment.authorId),
                            onFollowClick = { onFollowClick(comment.authorId) },
                            onLikeClick = { onLikeCommentClick(comment.id) },
                            onReplyClick = {
                                replyingToCommentId = comment.id
                                replyingToUsername = comment.authorName
                            }
                        )
                    }
                }
            }

            // Replying banner
            if (replyingToUsername != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Replying to @$replyingToUsername",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = {
                            replyingToCommentId = null
                            replyingToUsername = null
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel Reply", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Quick Emojis Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("❤️", "🔥", "👏", "😍", "🙌", "😂", "✨").forEach { emoji ->
                    Text(
                        text = emoji,
                        fontSize = 20.sp,
                        modifier = Modifier
                            .clickable { commentText += emoji }
                            .padding(4.dp)
                    )
                }
            }

            // Bottom Input Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LyvelAvatar(avatarUrl = currentUser.avatarUrl, size = 36.dp)

                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = {
                            Text(
                                if (replyingToUsername != null) "Reply to @$replyingToUsername..." else "Add a comment...",
                                fontSize = 13.sp
                            )
                        },
                        shape = CircleShape,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input_field")
                    )

                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                val targetCommentId = replyingToCommentId
                                if (targetCommentId != null) {
                                    onAddReply(targetCommentId, commentText)
                                    replyingToCommentId = null
                                    replyingToUsername = null
                                } else {
                                    onAddComment(commentText)
                                }
                                commentText = ""
                            }
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(LyvelSunsetCoral)
                            .testTag("submit_comment_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Post Comment",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: Comment,
    showFollowButton: Boolean = false,
    isFollowingAuthor: Boolean = false,
    onFollowClick: () -> Unit = {},
    onLikeClick: () -> Unit = {},
    onReplyClick: () -> Unit
) {

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LyvelAvatar(avatarUrl = comment.authorAvatar, size = 36.dp)
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = comment.authorName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (showFollowButton) {
                            Text(
                                text = if (isFollowingAuthor) "Following" else "Follow",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isFollowingAuthor) MaterialTheme.colorScheme.onSurfaceVariant else LyvelSunsetCoral,
                                modifier = Modifier
                                    .clickable { onFollowClick() }
                                    .testTag("comment_follow_${comment.authorId}")
                            )
                        }
                    }
                    val appearance = LocalLyvelAppearance.current
                    Text(
                        text = comment.text,
                        fontSize = 13.sp,
                        color = appearance.resolveTextColor(MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .lyvelTextBackground(horizontalPaddingDp = 8, verticalPaddingDp = 4, cornerRadiusDp = 8)
                    )
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Reply",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { onReplyClick() }
                        )
                        if (comment.likesCount > 0) {
                            Text(
                                text = if (comment.likesCount == 1) "1 like" else "${comment.likesCount} likes",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onLikeClick,
                modifier = Modifier
                    .size(28.dp)
                    .testTag("comment_like_${comment.id}")
            ) {
                Icon(
                    imageVector = if (comment.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Like Comment",
                    tint = if (comment.isLiked) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Replies indentation
        if (comment.replies.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .padding(start = 44.dp, top = 8.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                comment.replies.forEach { reply ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        LyvelAvatar(avatarUrl = reply.authorAvatar, size = 26.dp)
                        Column {
                            Text(
                                text = reply.authorName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val replyAppearance = LocalLyvelAppearance.current
                            Text(
                                text = reply.text,
                                fontSize = 12.sp,
                                color = replyAppearance.resolveTextColor(MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .lyvelTextBackground(horizontalPaddingDp = 8, verticalPaddingDp = 4, cornerRadiusDp = 8)
                            )
                        }
                    }
                }
            }
        }
    }
}
