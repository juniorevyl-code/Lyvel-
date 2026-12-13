package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ConnectionStatus
import com.example.media.MediaUploadHelper
import com.example.media.PendingMediaUpload
import com.example.media.PendingUploadKind
import com.example.media.PendingUploadStatus
import com.example.model.ChatFormatUtils
import com.example.model.ChatThread
import com.example.model.DirectMessage
import com.example.model.MessageSendStatus
import com.example.model.PresenceUtils
import com.example.model.User
import com.example.notifications.ActiveChatTracker
import com.example.notifications.LyvelNotificationHelper
import com.example.ui.components.CameraCaptureModal
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.LyvelAvatar
import com.example.ui.components.LyvelMediaPermissions
import com.example.ui.components.OfflineConnectionBanner
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.TextBackgroundPreset
import com.example.ui.theme.lyvelTextBackground
import com.example.ui.viewmodel.LyvelViewModel
import kotlinx.coroutines.launch

@Composable
fun MessagesScreen(
    viewModel: LyvelViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.uploadError, state.activeChatThread) {
        val err = state.uploadError
        if (!err.isNullOrBlank()) {
            val isQueuedOfflineBanner = state.activeChatThread != null &&
                err == MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE
            if (!isQueuedOfflineBanner) {
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            }
            viewModel.clearUploadError()
        }
    }

    if (state.activeChatThread != null) {
        val thread = state.activeChatThread!!
        val chatPendingUploads = remember(state.pendingUploads, thread.id) {
            state.pendingUploads.filter { it.kind == PendingUploadKind.CHAT_MEDIA && it.chatId == thread.id }
        }
        BackHandler {
            viewModel.setActiveChatThread(null)
        }
        ChatRoomView(
            thread = thread,
            allThreads = state.chatThreads,
            currentUser = state.currentUser,
            messages = state.messagesByChatId[thread.id] ?: emptyList(),
            pendingUploads = chatPendingUploads,
            connectionStatus = state.connectionStatus,
            onRefresh = {
                viewModel.refreshFromServer()
                viewModel.retryAllPendingUploads(context)
            },
            onBack = { viewModel.setActiveChatThread(null) },
            onMarkChatRead = { viewModel.markChatAsRead(thread.id) },
            onToggleMessageRead = { msgId, isRead ->
                viewModel.markMessageRead(thread.id, msgId, isRead)
            },
            onSendMessage = { text, mediaUrl ->
                viewModel.sendMessage(thread.id, text, mediaUrl)
            },
            onSendMediaMessage = { uriString, isVideo ->
                viewModel.sendMediaMessage(context, thread.id, uriString, isVideo)
            },
            onSendVoiceNote = { audioFilePath ->
                viewModel.sendVoiceNoteMessage(context, thread.id, audioFilePath)
            },
            onRetryPendingUpload = { uploadId ->
                scope.launch {
                    val res = viewModel.retryPendingUpload(context, uploadId)
                    if (res.isSuccess) {
                        Toast.makeText(context, "Media uploaded & sent!", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismissPendingUpload = { uploadId ->
                viewModel.dismissPendingUpload(context, uploadId)
            },
            onRetryMessage = { msgId ->
                viewModel.retryMessage(thread.id, msgId)
            },
            onReact = { msgId, emoji ->
                viewModel.reactToMessage(thread.id, msgId, emoji)
            },
            onDelete = { msgId, forEveryone ->
                viewModel.deleteMessage(thread.id, msgId, forEveryone)
            },
            onToggleMute = {
                viewModel.toggleMuteChat(thread.id)
                val mutedAfter = !thread.isMutedFor(state.currentUser.id)
                Toast.makeText(
                    context,
                    if (mutedAfter) "Notifications muted for this chat" else "Notifications unmuted",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDeleteChat = {
                viewModel.deleteChatThread(thread.id)
                viewModel.setActiveChatThread(null)
            },
            onBlockUser = { userId ->
                viewModel.blockUser(userId)
                viewModel.setActiveChatThread(null)
            },
            onUnblockUser = { userId ->
                viewModel.unblockUser(userId)
            },
            onReportChat = { reason ->
                viewModel.reportEntity(
                    entityId = thread.id,
                    entityType = "CHAT",
                    preview = "Conversation with @${thread.otherUser.username}",
                    reason = reason,
                    targetUserId = thread.otherUser.id,
                    chatId = thread.id
                )
            },
            onReportMessage = { msg, reason ->
                viewModel.reportEntity(
                    entityId = msg.id,
                    entityType = "MESSAGE",
                    preview = msg.text.ifBlank { "[Media attachment]" }.take(120),
                    reason = reason,
                    targetUserId = msg.senderId,
                    chatId = thread.id
                )
            }
        )
    } else {
        MessagesInboxView(
            threads = state.chatThreads,
            creators = state.creators,
            currentUser = state.currentUser,
            connectionStatus = state.connectionStatus,
            onRefresh = { viewModel.refreshFromServer() },
            onSelectThread = { thread -> viewModel.setActiveChatThread(thread) },
            onStartNewChat = { user -> viewModel.openChatWithUser(user.toSummary()) },
            onMarkAllRead = { viewModel.markAllChatsRead() },
            onMarkThreadUnread = { threadId -> viewModel.markChatAsUnread(threadId) },
            onMarkThreadRead = { threadId -> viewModel.markChatAsRead(threadId) },
            onSyncFcmToken = { LyvelNotificationHelper.syncCurrentFcmToken(context) },
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessagesInboxView(
    threads: List<ChatThread>,
    creators: List<User>,
    currentUser: User,
    connectionStatus: ConnectionStatus,
    onRefresh: () -> Unit,
    onSelectThread: (ChatThread) -> Unit,
    onStartNewChat: (User) -> Unit,
    onMarkAllRead: () -> Unit,
    onMarkThreadUnread: (String) -> Unit,
    onMarkThreadRead: (String) -> Unit,
    onSyncFcmToken: suspend () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchInbox by remember { mutableStateOf("") }
    var showUnreadOnly by remember { mutableStateOf(false) }
    var showNewMessageSheet by remember { mutableStateOf(false) }
    var newChatSearchQuery by remember { mutableStateOf("") }
    var hasNotifPermission by remember {
        mutableStateOf(LyvelNotificationHelper.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || LyvelNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            scope.launch { onSyncFcmToken() }
            Toast.makeText(context, "Message notifications enabled!", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            val prefs = context.getSharedPreferences("lyvel_notif_prefs", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("prompted_messages_notif", false)) {
                prefs.edit().putBoolean("prompted_messages_notif", true).apply()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val nowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            kotlinx.coroutines.delay(10_000L)
            value = System.currentTimeMillis()
        }
    }

    val totalUnreadThreads = remember(threads) { threads.count { it.unreadCount > 0 } }
    val filteredThreads = remember(threads, searchInbox, showUnreadOnly) {
        threads.filter { thread ->
            val matchesUnread = !showUnreadOnly || thread.unreadCount > 0
            val matchesSearch = searchInbox.isBlank() ||
                thread.otherUser.username.contains(searchInbox, true) ||
                thread.otherUser.fullName.contains(searchInbox, true) ||
                (thread.groupName?.contains(searchInbox, true) == true)
            matchesUnread && matchesSearch
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("messages_inbox")
    ) {
        // Header with Online Status Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = currentUser.username,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                ConnectionStatusPill(
                    connectionStatus = connectionStatus,
                    onClick = onRefresh
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { showNewMessageSheet = true },
                    modifier = Modifier.testTag("new_message_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "New Message")
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Turn on notifications to get new DMs instantly",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    ) {
                        Text("Enable", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        OfflineConnectionBanner(
            connectionStatus = connectionStatus,
            onRetryClick = onRefresh
        )

        // Active Online Users Tray
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(threads) { thread ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(62.dp)
                        .clickable { onSelectThread(thread) }
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        LyvelAvatar(
                            avatarUrl = thread.otherUser.avatarUrl,
                            size = 52.dp,
                            isVerified = thread.otherUser.isVerified
                        )
                        val isUserOnline = PresenceUtils.isEffectivelyOnline(thread.isOnline, thread.otherLastSeenMs, nowMs)
                        if (isUserOnline) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(LyvelGreen)
                                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (thread.isGroup) "Broadcast" else thread.otherUser.username,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

        // Search Bar
        OutlinedTextField(
            value = searchInbox,
            onValueChange = { searchInbox = it },
            placeholder = { Text("Search messages...", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = CircleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // Read All & Unread Filter Controls Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !showUnreadOnly,
                onClick = { showUnreadOnly = false },
                label = { Text("All (${threads.size})", fontSize = 12.sp) },
                modifier = Modifier.testTag("chats_all_filter_button")
            )

            FilterChip(
                selected = showUnreadOnly,
                onClick = { showUnreadOnly = !showUnreadOnly },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.MarkChatUnread,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = if (totalUnreadThreads > 0) "Unread ($totalUnreadThreads)" else "Unread",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = LyvelSunsetCoral,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                ),
                modifier = Modifier.testTag("chats_unread_filter_button")
            )

            Spacer(modifier = Modifier.weight(1f))

            FilledTonalButton(
                onClick = {
                    onMarkAllRead()
                    Toast.makeText(context, "All chats marked as read", Toast.LENGTH_SHORT).show()
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("chats_read_all_button")
            ) {
                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Read All", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Threads List (Pull-to-Refresh Server-First)
        PullToRefreshBox(
            isRefreshing = connectionStatus.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (filteredThreads.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (showUnreadOnly) "No unread messages" else "No matching chats",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredThreads, key = { it.id }) { thread ->
                        val isUnread = thread.unreadCount > 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectThread(thread) }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("chat_thread_${thread.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    LyvelAvatar(
                                        avatarUrl = thread.otherUser.avatarUrl,
                                        size = 52.dp,
                                        isVerified = thread.otherUser.isVerified
                                    )
                                    val isUserOnline = PresenceUtils.isEffectivelyOnline(thread.isOnline, thread.otherLastSeenMs, nowMs)
                                    if (isUserOnline) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(LyvelGreen)
                                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = thread.groupName ?: thread.otherUser.fullName,
                                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (thread.isMutedFor(currentUser.id)) {
                                            Icon(
                                                imageVector = Icons.Default.NotificationsOff,
                                                contentDescription = "Muted",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = thread.lastMessage,
                                        fontSize = 12.sp,
                                        color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.lyvelTextBackground(horizontalPaddingDp = 6, verticalPaddingDp = 2, cornerRadiusDp = 6)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isUnread) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .testTag("chat_unread_badge_${thread.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${thread.unreadCount}",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        if (isUnread) {
                                            onMarkThreadRead(thread.id)
                                            Toast.makeText(context, "Marked read", Toast.LENGTH_SHORT).show()
                                        } else {
                                            onMarkThreadUnread(thread.id)
                                            Toast.makeText(context, "Marked unread", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("chat_toggle_unread_${thread.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isUnread) Icons.Default.DoneAll else Icons.Outlined.MarkChatUnread,
                                        contentDescription = if (isUnread) "Mark as Read" else "Mark as Unread",
                                        tint = if (isUnread) LyvelGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewMessageSheet) {
        val selectableUsers = remember(creators, currentUser.id, currentUser.blockedUserIds, newChatSearchQuery) {
            creators
                .filter { u ->
                    u.id.isNotBlank() &&
                        u.id != currentUser.id &&
                        !currentUser.blockedUserIds.contains(u.id) &&
                        (newChatSearchQuery.isBlank() ||
                            u.username.contains(newChatSearchQuery, ignoreCase = true) ||
                            u.fullName.contains(newChatSearchQuery, ignoreCase = true))
                }
        }
        ModalBottomSheet(
            onDismissRequest = {
                showNewMessageSheet = false
                newChatSearchQuery = ""
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("New Message", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                OutlinedTextField(
                    value = newChatSearchQuery,
                    onValueChange = { newChatSearchQuery = it },
                    placeholder = { Text("Search users...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )
                if (selectableUsers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No users found",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                    ) {
                        items(selectableUsers, key = { it.id }) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showNewMessageSheet = false
                                        newChatSearchQuery = ""
                                        onStartNewChat(user)
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LyvelAvatar(
                                    avatarUrl = user.avatarUrl,
                                    size = 44.dp,
                                    isVerified = user.isVerified
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.fullName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("@${user.username}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Start Chat",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatRoomView(
    thread: ChatThread,
    allThreads: List<ChatThread>,
    currentUser: User,
    messages: List<DirectMessage>,
    pendingUploads: List<PendingMediaUpload>,
    connectionStatus: ConnectionStatus,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onMarkChatRead: () -> Unit,
    onToggleMessageRead: (String, Boolean) -> Unit,
    onSendMessage: (String, String?) -> Unit,
    onSendMediaMessage: suspend (String, Boolean) -> Result<Unit>,
    onSendVoiceNote: suspend (String) -> Result<Unit>,
    onRetryPendingUpload: (String) -> Unit,
    onDismissPendingUpload: (String) -> Unit,
    onRetryMessage: (String) -> Unit,
    onReact: (String, String) -> Unit,
    onDelete: (String, Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onDeleteChat: () -> Unit,
    onBlockUser: (String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onReportChat: (String) -> Unit,
    onReportMessage: (DirectMessage, String) -> Unit
) {
    val context = LocalContext.current
    val globalAppearance = LocalLyvelAppearance.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var selectedMessageForOptions by remember { mutableStateOf<DirectMessage?>(null) }
    var messageToReport by remember { mutableStateOf<DirectMessage?>(null) }
    var showChatOptions by remember { mutableStateOf(false) }
    var isUploadingMedia by remember { mutableStateOf(false) }
    var showChatCamera by remember { mutableStateOf(false) }

    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var recordingFilePath by remember { mutableStateOf<String?>(null) }
    var mediaRecorder by remember { mutableStateOf<android.media.MediaRecorder?>(null) }

    val nowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            kotlinx.coroutines.delay(10_000L)
            value = System.currentTimeMillis()
        }
    }

    fun releaseRecorder() {
        runCatching { mediaRecorder?.stop() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
    }

    fun startVoiceRecording() {
        val outFile = java.io.File(context.cacheDir, "lyvel_voice_${System.currentTimeMillis()}.m4a")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            android.media.MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            android.media.MediaRecorder()
        }
        runCatching {
            recorder.apply {
                setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
                setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            recordingFilePath = outFile.absolutePath
            recordingSeconds = 0
            isRecordingVoice = true
        }.onFailure { e ->
            runCatching { recorder.release() }
            runCatching { outFile.delete() }
            Toast.makeText(
                context,
                "Could not start voice recording: ${e.message ?: "Microphone unavailable"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun stopAndSendVoiceRecording() {
        val path = recordingFilePath
        isRecordingVoice = false
        recordingFilePath = null
        runCatching { mediaRecorder?.stop() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        if (!path.isNullOrBlank()) {
            val recordedFile = java.io.File(path)
            if (recordedFile.exists() && recordedFile.length() > 0L) {
                scope.launch {
                    isUploadingMedia = true
                    val res = onSendVoiceNote(path)
                    isUploadingMedia = false
                    runCatching { recordedFile.delete() }
                    if (res.isFailure) {
                        val friendly = MediaUploadHelper.friendlyUploadErrorMessage(res.exceptionOrNull())
                        if (friendly != MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE) {
                            Toast.makeText(context, friendly, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } else {
                runCatching { recordedFile.delete() }
                Toast.makeText(context, "Voice note too short", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun cancelVoiceRecording() {
        val path = recordingFilePath
        isRecordingVoice = false
        recordingFilePath = null
        releaseRecorder()
        if (!path.isNullOrBlank()) {
            runCatching { java.io.File(path).delete() }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecording()
        } else {
            Toast.makeText(context, "Microphone permission is required for voice notes", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(isRecordingVoice) {
        while (isRecordingVoice) {
            kotlinx.coroutines.delay(1000L)
            recordingSeconds += 1
        }
    }

    DisposableEffect(thread.id) {
        ActiveChatTracker.activeChatId = thread.id
        onDispose {
            releaseRecorder()
            if (ActiveChatTracker.activeChatId == thread.id) {
                ActiveChatTracker.activeChatId = null
            }
        }
    }

    // Mark messages in this chat as read only once the user opens/views the chat room
    LaunchedEffect(thread.id, messages.size) {
        onMarkChatRead()
        if (messages.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    LaunchedEffect(imeBottomPx) {
        if (imeBottomPx > 0 && messages.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    var chatAppearance by remember(thread.id) {
        mutableStateOf(ChatAppearanceStore.load(context, thread.id))
    }

    fun uploadAndSendChatMedia(uriStr: String, isVideo: Boolean) {
        scope.launch {
            isUploadingMedia = true
            val result = onSendMediaMessage(uriStr, isVideo)
            isUploadingMedia = false
            if (result.isSuccess) {
                Toast.makeText(
                    context,
                    if (isVideo) "Video uploaded & sent!" else "Photo uploaded & sent!",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val friendly = MediaUploadHelper.friendlyUploadErrorMessage(result.exceptionOrNull())
                if (friendly != MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE) {
                    Toast.makeText(context, friendly, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val mediaAttachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val uriStr = uri.toString()
            val isVideo = com.example.media.MediaUploadHelper.isVideoUri(context, uriStr)
            uploadAndSendChatMedia(uriStr, isVideo)
        }
    }

    val isOwnerBroadcastGroup = thread.id == "chat_group"
    val isDeveloper = currentUser.isDeveloper
    val isOtherBlocked = currentUser.blockedUserIds.contains(thread.otherUser.id)

    val selectedBgColor = remember(chatAppearance.bgColorId) {
        chatColorBackgrounds.firstOrNull { it.id == chatAppearance.bgColorId }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .fillMaxSize()
            .testTag("chat_room_view")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Custom unclipped Chat Header with single live presence status
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .heightIn(min = 68.dp)
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                ) {
                    LyvelAvatar(avatarUrl = thread.otherUser.avatarUrl, size = 38.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = thread.groupName ?: thread.otherUser.username,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (thread.isMutedFor(currentUser.id)) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsOff,
                                    contentDescription = "Muted",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        val effectiveOnline = PresenceUtils.isEffectivelyOnline(thread.isOnline, thread.otherLastSeenMs, nowMs)
                        Text(
                            text = when {
                                isOtherBlocked -> "Blocked user"
                                isOwnerBroadcastGroup && isDeveloper -> "Developer Controls • ${thread.participants.size} members joined"
                                isOwnerBroadcastGroup -> "Official LYVEL Updates (Read-Only)"
                                else -> PresenceUtils.formatChatPresence(thread.isOnline, thread.otherLastSeenMs, nowMs)
                            },
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = when {
                                isOtherBlocked -> MaterialTheme.colorScheme.error
                                effectiveOnline -> LyvelGreen
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.testTag("chat_header_presence")
                        )
                    }
                }

                IconButton(
                    onClick = { showChatOptions = true },
                    modifier = Modifier.testTag("chat_customize_bg_button")
                ) {
                    Icon(Icons.Default.Wallpaper, contentDescription = "Change Chat Background")
                }
                IconButton(onClick = { showChatOptions = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Options")
                }
            }
        }

        // Chat Messages Area
        Box(
            modifier = Modifier
                .weight(1f, fill = true)
                .fillMaxWidth()
                .then(
                    if (chatAppearance.bgMode == ChatBgMode.COLOR && selectedBgColor != null) {
                        Modifier.background(selectedBgColor.color)
                    } else {
                        Modifier.background(MaterialTheme.colorScheme.background)
                    }
                )
        ) {
            if ((chatAppearance.bgMode == ChatBgMode.NATURE || chatAppearance.bgMode == ChatBgMode.CUSTOM_PHOTO) &&
                chatAppearance.bgImageUri.isNotBlank()
            ) {
                AsyncImage(
                    model = chatAppearance.bgImageUri,
                    contentDescription = "Chat Background Wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = chatAppearance.overlayDim))
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                OfflineConnectionBanner(
                    connectionStatus = connectionStatus,
                    onRetryClick = onRefresh
                )
                if (pendingUploads.isNotEmpty()) {
                    val item = pendingUploads.first()
                    val isRetrying = item.status == PendingUploadStatus.UPLOADING
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("chat_pending_upload_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                Text(
                                    text = "${if (item.isVideo) "Video" else "Photo"} queued — will send when internet returns",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            FilledTonalButton(
                                onClick = { onRetryPendingUpload(item.id) },
                                enabled = !isRetrying,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("chat_retry_upload_button")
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
                                onClick = { onDismissPendingUpload(item.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel queued media",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                PullToRefreshBox(
                    isRefreshing = connectionStatus.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                ) {
                    val reversedMessages = remember(messages) { messages.reversed() }
                    LazyColumn(
                        state = listState,
                        reverseLayout = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .testTag("chat_messages_list"),
                        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {

                        itemsIndexed(reversedMessages, key = { _, msg -> msg.id }) { index, msg ->
                            val originalIndex = messages.lastIndex - index
                            val showDayHeader = originalIndex == 0 ||
                                !ChatFormatUtils.isSameCalendarDay(messages[originalIndex - 1].timestamp, msg.timestamp)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_message_row_${msg.id}"),
                                horizontalAlignment = if (msg.senderId == currentUser.id || msg.senderId == "user_me") Alignment.End else Alignment.Start
                            ) {
                                if (showDayHeader) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("chat_day_separator_${msg.id}")
                                        ) {
                                            Text(
                                                text = ChatFormatUtils.formatChatDayLabel(msg.timestamp, nowMs),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                val isMe = msg.senderId == currentUser.id || msg.senderId == "user_me"
                                val effectiveTextBgPreset = if (chatAppearance.incomingTextBgPreset != TextBackgroundPreset.NONE) {
                                    chatAppearance.incomingTextBgPreset
                                } else {
                                    globalAppearance.textBackgroundPreset
                                }
                                val incomingBubbleColor = if (effectiveTextBgPreset != TextBackgroundPreset.NONE) {
                                    effectiveTextBgPreset.baseColor.copy(alpha = 0.94f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f)
                                }
                                val incomingTextColor = if (effectiveTextBgPreset != TextBackgroundPreset.NONE) {
                                    effectiveTextBgPreset.forcedTextColor ?: MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    if (!isMe) {
                                        LyvelAvatar(avatarUrl = thread.otherUser.avatarUrl, size = 26.dp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }

                                    Column(
                                        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .widthIn(min = 84.dp, max = 285.dp)
                                                .clip(
                                                    RoundedCornerShape(
                                                        topStart = 16.dp,
                                                        topEnd = 16.dp,
                                                        bottomStart = if (isMe) 16.dp else 4.dp,
                                                        bottomEnd = if (isMe) 4.dp else 16.dp
                                                    )
                                                )
                                                .then(
                                                    if (isMe) {
                                                        Modifier.background(chatBubbleThemes[chatAppearance.themeIndex].second)
                                                    } else {
                                                        Modifier.background(incomingBubbleColor)
                                                    }
                                                )
                                                .clickable {
                                                    if (isMe && msg.sendStatus == MessageSendStatus.FAILED) {
                                                        onRetryMessage(msg.id)
                                                    } else {
                                                        selectedMessageForOptions = msg
                                                    }
                                                }
                                                .padding(horizontal = 13.dp, vertical = 8.dp)
                                        ) {
                                            Column {
                                                if (msg.mediaUrl != null) {
                                                    val isAudioNote = msg.mediaType == "audio"
                                                    val isChatVideo = !isAudioNote && (
                                                        msg.mediaType == "video" ||
                                                            com.example.media.MediaUploadHelper.isVideoUri(context, msg.mediaUrl)
                                                        )
                                                    when {
                                                        isAudioNote -> {
                                                            VoiceNoteBubblePlayer(
                                                                audioUrl = msg.mediaUrl,
                                                                isMe = isMe,
                                                                contentColor = if (isMe) Color.White else incomingTextColor
                                                            )
                                                        }
                                                        isChatVideo -> {
                                                            com.example.ui.components.LyvelVideoPlayer(
                                                                videoUrl = msg.mediaUrl,
                                                                autoPlay = false,
                                                                initiallyMuted = true,
                                                                showNativeController = true,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(180.dp)
                                                                    .clip(RoundedCornerShape(8.dp))
                                                            )
                                                        }
                                                        else -> {
                                                            AsyncImage(
                                                                model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                                                                    url = msg.mediaUrl,
                                                                    maxWidth = 800
                                                                ),
                                                                contentDescription = "Message media",
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(160.dp)
                                                                    .clip(RoundedCornerShape(8.dp))
                                                            )
                                                        }
                                                    }
                                                    if (msg.text.isNotBlank() && msg.mediaType != "audio") {
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                    }
                                                }
                                                if (msg.text.isNotBlank() && msg.mediaType != "audio") {
                                                    Text(
                                                        text = msg.text,
                                                        color = if (isMe) Color.White else incomingTextColor,
                                                        fontSize = 14.sp
                                                    )
                                                }

                                                // Timestamp + Delivery/Read Ticks inside the bubble
                                                val timeLabel = ChatFormatUtils.formatChatMessageTime(msg.timestamp)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.End)
                                                        .padding(top = 3.dp)
                                                ) {
                                                    Text(
                                                        text = timeLabel,
                                                        fontSize = 10.sp,
                                                        color = if (isMe) {
                                                            Color.White.copy(alpha = 0.8f)
                                                        } else {
                                                            incomingTextColor.copy(alpha = 0.65f)
                                                        }
                                                    )
                                                    if (isMe) {
                                                        val isFailed = msg.sendStatus == MessageSendStatus.FAILED
                                                        val tickText = when {
                                                            isFailed -> "! Retry"
                                                            msg.sendStatus == MessageSendStatus.SENDING -> "…"
                                                            msg.sendStatus == MessageSendStatus.READ || msg.isRead -> "✓✓"
                                                            msg.sendStatus == MessageSendStatus.DELIVERED -> "✓✓"
                                                            msg.sendStatus == MessageSendStatus.SENT || msg.isDelivered -> "✓"
                                                            else -> "…"
                                                        }
                                                        val tickColor = when {
                                                            isFailed -> Color(0xFFFCA5A5)
                                                            msg.sendStatus == MessageSendStatus.READ || msg.isRead -> Color(0xFF7DD3FC)
                                                            else -> Color.White.copy(alpha = 0.82f)
                                                        }
                                                        Text(
                                                            text = tickText,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = tickColor,
                                                            modifier = Modifier.testTag("message_read_status_${msg.id}")
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (msg.reactionEmoji != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                                ) {
                                                    Text(
                                                        text = msg.reactionEmoji,
                                                        fontSize = 12.sp,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (isOwnerBroadcastGroup) {
                            item(key = "broadcast_channel_banner") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "📢 Official LYVEL Developer Channel",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = LyvelSunsetCoral
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (isDeveloper) {
                                                "Developer mode active (${thread.participants.size} members joined). Only you can post updates here."
                                            } else {
                                                "Official app updates from the LYVEL developer. Member contacts and counts are kept private."
                                            },
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Chat Input Bar OUTSIDE the list (sits cleanly above keyboard & navigation bar with zero black gap)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chat_input_bar")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
            if (isOwnerBroadcastGroup && !isDeveloper) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("developer_channel_readonly_banner"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🔒 Official LYVEL Developer Channel — Read-only updates. Member list & replies are private.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (isOtherBlocked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "You blocked @${thread.otherUser.username}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(onClick = { onUnblockUser(thread.otherUser.id) }) {
                        Text("Unblock")
                    }
                }
            } else if (isRecordingVoice) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                    Text(
                        text = "Recording voice note ${ChatFormatUtils.formatVoiceDuration(recordingSeconds)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { cancelVoiceRecording() },
                        modifier = Modifier.testTag("chat_voice_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Cancel Voice Recording",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    IconButton(
                        onClick = { stopAndSendVoiceRecording() },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(LyvelSunsetCoral)
                            .testTag("chat_voice_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send Voice Note",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (inputText.length >= 1500) {
                        Text(
                            text = "${inputText.length}/2000",
                            fontSize = 11.sp,
                            color = if (inputText.length >= 1950) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(end = 18.dp, top = 4.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            enabled = !isUploadingMedia,
                            onClick = {
                                mediaAttachmentLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                        ) {
                            if (isUploadingMedia) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Outlined.Image, contentDescription = "Attach Photo or Video", tint = MaterialTheme.colorScheme.primary)
                            }
                        }

                        IconButton(
                            enabled = !isUploadingMedia,
                            onClick = { showChatCamera = true },
                            modifier = Modifier.testTag("chat_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = "Camera Photo or Video",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { next ->
                                if (next.length <= 2000) {
                                    inputText = next
                                } else {
                                    inputText = next.take(2000)
                                    Toast.makeText(context, "Max message length is 2000 characters", Toast.LENGTH_SHORT).show()
                                }
                            },
                            placeholder = { Text(if (isOwnerBroadcastGroup) "Post developer update..." else "Message...", fontSize = 14.sp) },
                            maxLines = 4,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field")
                        )

                        IconButton(
                            enabled = !isUploadingMedia,
                            onClick = {
                                if (LyvelMediaPermissions.hasMicPermission(context)) {
                                    startVoiceRecording()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("chat_voice_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Record Voice Note",
                                tint = LyvelSunsetCoral,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                if (inputText.isNotBlank()) {
                                    onSendMessage(inputText, null)
                                    inputText = ""
                                }
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            }
        }
    }
    }

        // Message Reaction, Retry, Delete & Report Actions Sheet
        selectedMessageForOptions?.let { targetMsg ->
            ModalBottomSheet(
                onDismissRequest = { selectedMessageForOptions = null }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "React with Emoji",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        listOf("❤️", "🔥", "😂", "👍", "😮", "👏").forEach { emoji ->
                            Text(
                                text = emoji,
                                fontSize = 28.sp,
                                modifier = Modifier
                                    .clickable {
                                        onReact(targetMsg.id, emoji)
                                        selectedMessageForOptions = null
                                    }
                                    .padding(6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (targetMsg.sendStatus == MessageSendStatus.FAILED) {
                        Button(
                            onClick = {
                                onRetryMessage(targetMsg.id)
                                selectedMessageForOptions = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Retry Sending")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    OutlinedButton(
                        onClick = {
                            onToggleMessageRead(targetMsg.id, !targetMsg.isRead)
                            selectedMessageForOptions = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (targetMsg.isRead) "Mark as Unread" else "Mark as Read")
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onDelete(targetMsg.id, false)
                            selectedMessageForOptions = null
                            Toast.makeText(context, "Deleted for me", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete for Me")
                    }

                    if (targetMsg.senderId == currentUser.id || targetMsg.senderId == "user_me" || isDeveloper) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                onDelete(targetMsg.id, true)
                                selectedMessageForOptions = null
                                Toast.makeText(context, "Deleted for everyone", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete for Everyone")
                        }
                    }

                    if (targetMsg.senderId != currentUser.id && targetMsg.senderId != "user_me") {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                messageToReport = targetMsg
                                selectedMessageForOptions = null
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("message_report_button")
                        ) {
                            Text("Report Message")
                        }
                    }
                }
            }
        }

        messageToReport?.let { targetMsg ->
            val reasons = listOf(
                "Harassment or Bullying",
                "Spam or Scam",
                "Inappropriate Content",
                "Threats or Violence"
            )
            AlertDialog(
                onDismissRequest = { messageToReport = null },
                title = { Text("Report Message", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Why are you reporting this message?",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        reasons.forEach { reason ->
                            OutlinedButton(
                                onClick = {
                                    onReportMessage(targetMsg, reason)
                                    messageToReport = null
                                    Toast.makeText(context, "Message reported to moderators", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(reason)
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { messageToReport = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Chat Background & Theme Customization Sheet
        if (showChatOptions) {
            ChatCustomizationSheet(
                chatId = thread.id,
                currentSettings = chatAppearance,
                onUpdateSettings = { updated ->
                    chatAppearance = updated
                    ChatAppearanceStore.save(context, thread.id, updated)
                },
                onApplyToAllChats = { updated ->
                    allThreads.forEach { t ->
                        ChatAppearanceStore.save(context, t.id, updated)
                    }
                },
                isMuted = thread.isMutedFor(currentUser.id),
                onToggleMute = onToggleMute,
                onReportChat = { reason ->
                    onReportChat(reason)
                    Toast.makeText(context, "Report submitted to moderators", Toast.LENGTH_SHORT).show()
                },
                isBlocked = isOtherBlocked,
                onBlockUser = {
                    onBlockUser(thread.otherUser.id)
                    Toast.makeText(context, "User blocked", Toast.LENGTH_SHORT).show()
                },
                onUnblockUser = {
                    onUnblockUser(thread.otherUser.id)
                    Toast.makeText(context, "User unblocked", Toast.LENGTH_SHORT).show()
                },
                onDeleteChat = {
                    onDeleteChat()
                    Toast.makeText(context, "Chat deleted", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showChatOptions = false }
            )
        }

        if (showChatCamera) {
            CameraCaptureModal(
                featureName = "Chat Camera & Mic",
                initialVideoMode = false,
                allowPhoto = true,
                allowVideo = true,
                onMediaCaptured = { uriString, isVideo ->
                    showChatCamera = false
                    uploadAndSendChatMedia(uriString, isVideo)
                },
                onClose = { showChatCamera = false }
            )
        }
}

@Composable
private fun VoiceNoteBubblePlayer(
    audioUrl: String,
    isMe: Boolean,
    contentColor: Color
) {
    val context = LocalContext.current
    var isPlaying by remember(audioUrl) { mutableStateOf(false) }
    var isPreparing by remember(audioUrl) { mutableStateOf(false) }
    var durationMs by remember(audioUrl) { mutableIntStateOf(0) }
    var positionMs by remember(audioUrl) { mutableIntStateOf(0) }
    var mediaPlayer by remember(audioUrl) { mutableStateOf<android.media.MediaPlayer?>(null) }

    DisposableEffect(audioUrl) {
        onDispose {
            runCatching { mediaPlayer?.stop() }
            runCatching { mediaPlayer?.release() }
            mediaPlayer = null
        }
    }

    LaunchedEffect(isPlaying, mediaPlayer) {
        while (isPlaying) {
            val mp = mediaPlayer
            if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                positionMs = runCatching { mp.currentPosition }.getOrDefault(positionMs)
                val total = runCatching { mp.duration }.getOrDefault(0)
                if (total > 0) durationMs = total
            }
            kotlinx.coroutines.delay(150L)
        }
    }

    fun togglePlayback() {
        val current = mediaPlayer
        if (current != null) {
            if (isPlaying) {
                runCatching { current.pause() }
                isPlaying = false
            } else {
                runCatching { current.start() }
                isPlaying = true
            }
            return
        }
        isPreparing = true
        val mp = android.media.MediaPlayer()
        mediaPlayer = mp
        runCatching {
            mp.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource(audioUrl)
            mp.setOnPreparedListener { player ->
                isPreparing = false
                durationMs = player.duration.coerceAtLeast(0)
                player.start()
                isPlaying = true
            }
            mp.setOnCompletionListener { player ->
                isPlaying = false
                positionMs = 0
                runCatching { player.seekTo(0) }
            }
            mp.setOnErrorListener { _, _, _ ->
                isPreparing = false
                isPlaying = false
                Toast.makeText(context, "Unable to play voice note", Toast.LENGTH_SHORT).show()
                true
            }
            mp.prepareAsync()
        }.onFailure {
            isPreparing = false
            isPlaying = false
            runCatching { mp.release() }
            mediaPlayer = null
            Toast.makeText(context, "Unable to load voice note", Toast.LENGTH_SHORT).show()
        }
    }

    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val displaySeconds = if (isPlaying || positionMs > 0) {
        (positionMs / 1000)
    } else if (durationMs > 0) {
        (durationMs / 1000)
    } else {
        0
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .widthIn(min = 180.dp, max = 230.dp)
            .padding(vertical = 2.dp)
            .testTag("chat_voice_note_player")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (isMe) Color.White.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                )
                .clickable(enabled = !isPreparing) { togglePlayback() }
        ) {
            if (isPreparing) {
                CircularProgressIndicator(
                    color = contentColor,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause Voice Note" else "Play Voice Note",
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LinearProgressIndicator(
                progress = { progress },
                color = contentColor,
                trackColor = contentColor.copy(alpha = 0.28f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
            )
            Text(
                text = if (durationMs > 0 || isPlaying) {
                    "Voice • ${ChatFormatUtils.formatVoiceDuration(displaySeconds)}"
                } else {
                    "Voice message"
                },
                fontSize = 11.sp,
                color = contentColor.copy(alpha = 0.86f)
            )
        }
    }
}
