package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.NotificationItem
import com.example.model.NotificationType
import com.example.ui.components.LyvelAvatar
import com.example.ui.theme.LyvelCyan
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.viewmodel.LyvelViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: LyvelViewModel,
    onBack: () -> Unit,
    onNotificationClick: (NotificationItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var highlightedUnreadIds by remember {
        mutableStateOf(state.notifications.filter { !it.isRead }.map { it.id }.toSet())
    }

    LaunchedEffect(Unit) {
        viewModel.markAllNotificationsRead()
    }

    val sortedNotifications = remember(state.notifications) {
        state.notifications.sortedByDescending { it.timestamp }
    }

    val followingById = remember(state.creators) {
        state.creators.associate { it.id to it.isFollowing }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            highlightedUnreadIds = emptySet()
                            viewModel.markAllNotificationsRead()
                            Toast.makeText(context, "All marked as read", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("notifications_mark_all_read")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = "Mark all as read",
                            tint = LyvelSunsetCoral,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Mark all as read",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LyvelSunsetCoral
                        )
                    }
                }
            )
        },
        modifier = modifier.testTag("notifications_screen")
    ) { padding ->
        if (sortedNotifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = LyvelSunsetCoral,
                        modifier = Modifier.size(40.dp)
                    )
                    Text("You're all caught up!", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "Likes, comments, follows, messages, and story replies appear here.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(sortedNotifications, key = { it.id }) { notif ->
                    val actorId = notif.targetUserId ?: notif.actor.id
                    val isFollowingActor = followingById[actorId] == true
                    val showAsUnread = !notif.isRead || notif.id in highlightedUnreadIds
                    NotificationRow(
                        notification = notif,
                        showAsUnread = showAsUnread,
                        isFollowingActor = isFollowingActor,
                        showFollowAction = notif.type == NotificationType.FOLLOW &&
                            actorId.isNotBlank() &&
                            actorId != state.currentUser.id,
                        onFollowToggle = { viewModel.toggleFollowCreator(actorId) },
                        onClick = {
                            highlightedUnreadIds = highlightedUnreadIds - notif.id
                            viewModel.markNotificationAsRead(notif.id)
                            onNotificationClick(notif)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    notification: NotificationItem,
    showAsUnread: Boolean,
    isFollowingActor: Boolean,
    showFollowAction: Boolean,
    onFollowToggle: () -> Unit,
    onClick: () -> Unit
) {
    val (badgeIcon, badgeColor) = when (notification.type) {
        NotificationType.LIKE, NotificationType.STORY_REACTION -> Icons.Default.Favorite to LyvelSunsetCoral
        NotificationType.COMMENT, NotificationType.MENTION -> Icons.Default.ChatBubble to LyvelCyan
        NotificationType.FOLLOW -> Icons.Default.PersonAdd to Color(0xFF22C55E)
        NotificationType.MESSAGE -> Icons.Default.ChatBubble to LyvelSunsetCoral
        NotificationType.REPOST -> Icons.Default.Repeat to LyvelCyan
        NotificationType.LIVE -> Icons.Default.LiveTv to Color(0xFFEF4444)
        NotificationType.CHANNEL_POST, NotificationType.DEVELOPER_UPDATE -> Icons.Default.Campaign to LyvelSunsetCoral
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .background(
                if (showAsUnread) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.background
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("notification_row_${notification.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box {
                LyvelAvatar(
                    avatarUrl = notification.actor.avatarUrl,
                    size = 44.dp,
                    isVerified = notification.actor.isVerified
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(notification.actor.username)
                            append(" ")
                        }
                        append(notification.message)
                    },
                    fontSize = 13.sp,
                    lineHeight = 17.sp
                )
                Text(
                    text = formatNotificationAge(notification.timestamp),
                    fontSize = 11.sp,
                    color = if (showAsUnread) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (showAsUnread) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }

        if (showFollowAction) {
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onFollowToggle,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFollowingActor) MaterialTheme.colorScheme.surfaceVariant else LyvelSunsetCoral,
                    contentColor = if (isFollowingActor) MaterialTheme.colorScheme.onSurface else Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .testTag("notification_follow_btn_${notification.id}")
            ) {
                Text(
                    text = if (isFollowingActor) "Following" else "Follow back",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        } else if (notification.targetMediaUrl != null) {
            Spacer(modifier = Modifier.width(8.dp))
            AsyncImage(
                model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                    url = notification.targetMediaUrl,
                    maxWidth = 200,
                    isCropFill = true,
                    height = 200
                ),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
        }
    }
}

private fun formatNotificationAge(timestamp: Long): String {
    val diffMs = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        mins < 1440 -> "${mins / 60}h ago"
        else -> "${mins / 1440}d ago"
    }
}
