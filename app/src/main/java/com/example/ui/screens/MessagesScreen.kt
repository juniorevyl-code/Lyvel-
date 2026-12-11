package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ConnectionStatus
import com.example.model.ChatThread
import com.example.model.DirectMessage
import com.example.model.User
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.LyvelAvatar
import com.example.ui.components.OfflineConnectionBanner
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.TextBackgroundPreset
import com.example.ui.theme.lyvelTextBackground
import com.example.ui.viewmodel.LyvelViewModel
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import kotlinx.coroutines.launch

@Composable
fun MessagesScreen(
    viewModel: LyvelViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()

    if (state.activeChatThread != null) {
        val thread = state.activeChatThread!!
        BackHandler {
            viewModel.setActiveChatThread(null)
        }
        val context = LocalContext.current
        ChatRoomView(
            thread = thread,
            allThreads = state.chatThreads,
            currentUser = state.currentUser,
            messages = state.messagesByChatId[thread.id] ?: emptyList(),
            connectionStatus = state.connectionStatus,
            onRefresh = { viewModel.refreshFromServer() },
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
            onReact = { msgId, emoji ->
                viewModel.reactToMessage(thread.id, msgId, emoji)
            },
            onDelete = { msgId, forEveryone ->
                viewModel.deleteMessage(thread.id, msgId, forEveryone)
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
            onReport = { reason ->
                viewModel.reportEntity(thread.id, "CHAT", "Reported conversation", reason)
            }
        )
    } else {
        MessagesInboxView(
            threads = state.chatThreads,
            currentUser = state.currentUser,
            connectionStatus = state.connectionStatus,
            onRefresh = { viewModel.refreshFromServer() },
            onSelectThread = { thread -> viewModel.setActiveChatThread(thread) },
            onMarkAllRead = { viewModel.markAllChatsRead() },
            onMarkThreadUnread = { threadId -> viewModel.markChatAsUnread(threadId) },
            onMarkThreadRead = { threadId -> viewModel.markChatAsRead(threadId) },
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessagesInboxView(
    threads: List<ChatThread>,
    currentUser: User,
    connectionStatus: ConnectionStatus,
    onRefresh: () -> Unit,
    onSelectThread: (ChatThread) -> Unit,
    onMarkAllRead: () -> Unit,
    onMarkThreadUnread: (String) -> Unit,
    onMarkThreadRead: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchInbox by remember { mutableStateOf("") }
    var showUnreadOnly by remember { mutableStateOf(false) }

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
                    onClick = {
                        threads.firstOrNull()?.let { onSelectThread(it) }
                    },
                    modifier = Modifier.testTag("new_message_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Open Top Chat")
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
                        if (thread.isOnline) {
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
                                    if (thread.isOnline) {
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
                                    Text(
                                        text = thread.groupName ?: thread.otherUser.fullName,
                                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatRoomView(
    thread: ChatThread,
    allThreads: List<ChatThread>,
    currentUser: User,
    messages: List<DirectMessage>,
    connectionStatus: ConnectionStatus,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onMarkChatRead: () -> Unit,
    onToggleMessageRead: (String, Boolean) -> Unit,
    onSendMessage: (String, String?) -> Unit,
    onSendMediaMessage: suspend (String, Boolean) -> Result<Unit>,
    onReact: (String, String) -> Unit,
    onDelete: (String, Boolean) -> Unit,
    onDeleteChat: () -> Unit,
    onBlockUser: (String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onReport: (String) -> Unit
) {
    val context = LocalContext.current
    val globalAppearance = LocalLyvelAppearance.current
    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var selectedMessageForOptions by remember { mutableStateOf<DirectMessage?>(null) }
    var showChatOptions by remember { mutableStateOf(false) }
    var isUploadingMedia by remember { mutableStateOf(false) }

    // Mark messages in this chat as read only once the user opens/views the chat room
    LaunchedEffect(thread.id, messages.size) {
        onMarkChatRead()
    }

    var chatAppearance by remember(thread.id) {
        mutableStateOf(ChatAppearanceStore.load(context, thread.id))
    }

    val mediaAttachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isUploadingMedia = true
                val uriStr = uri.toString()
                val isVideo = com.example.media.MediaUploadHelper.isVideoUri(context, uriStr)
                val result = onSendMediaMessage(uriStr, isVideo)
                isUploadingMedia = false
                if (result.isSuccess) {
                    Toast.makeText(
                        context,
                        if (isVideo) "Video uploaded & sent!" else "Photo uploaded & sent!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        "Upload failed: ${result.exceptionOrNull()?.localizedMessage ?: "Please check your internet connection."}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val isOwnerBroadcastGroup = thread.id == "chat_group"
    val isDeveloper = currentUser.isDeveloper

    val selectedBgColor = remember(chatAppearance.bgColorId) {
        chatColorBackgrounds.firstOrNull { it.id == chatAppearance.bgColorId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LyvelAvatar(avatarUrl = thread.otherUser.avatarUrl, size = 36.dp)
                        Column {
                            Text(
                                text = thread.groupName ?: thread.otherUser.username,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    isOwnerBroadcastGroup && isDeveloper -> "Developer Controls • ${thread.participants.size} members joined"
                                    isOwnerBroadcastGroup -> "Official LYVEL Updates (Read-Only)"
                                    thread.isOnline -> "Active now"
                                    else -> "Offline"
                                },
                                fontSize = 11.sp,
                                color = if (thread.isOnline) LyvelGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    ConnectionStatusPill(
                        connectionStatus = connectionStatus,
                        onClick = onRefresh
                    )
                    IconButton(
                        onClick = { showChatOptions = true },
                        modifier = Modifier.testTag("chat_customize_bg_button")
                    ) {
                        Icon(Icons.Default.Wallpaper, contentDescription = "Change Chat Background")
                    }
                    if (!isOwnerBroadcastGroup) {
                        IconButton(onClick = { Toast.makeText(context, "Voice call initiated...", Toast.LENGTH_SHORT).show() }) {
                            Icon(Icons.Default.Phone, contentDescription = "Call")
                        }
                    }
                    IconButton(onClick = { showChatOptions = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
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
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text(if (isOwnerBroadcastGroup) "Post developer update..." else "Message...", fontSize = 14.sp) },
                            singleLine = true,
                            shape = CircleShape,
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
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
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
                PullToRefreshBox(
                    isRefreshing = connectionStatus.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                if (isOwnerBroadcastGroup) {
                    item {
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

                items(messages, key = { it.id }) { msg ->
                    val isMe = msg.senderId == currentUser.id || msg.senderId == "user_me"
                    val effectiveTextBgPreset = if (chatAppearance.incomingTextBgPreset != TextBackgroundPreset.NONE) {
                        chatAppearance.incomingTextBgPreset
                    } else {
                        globalAppearance.textBackgroundPreset
                    }
                    val incomingBubbleColor = if (effectiveTextBgPreset != TextBackgroundPreset.NONE) {
                        effectiveTextBgPreset.baseColor.copy(alpha = 0.88f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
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
                        if (!isMe && isOwnerBroadcastGroup) {
                            LyvelAvatar(avatarUrl = currentUser.avatarUrl, size = 26.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }

                        Column(
                            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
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
                                    .clickable { selectedMessageForOptions = msg }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Column {
                                    if (msg.mediaUrl != null) {
                                        val isChatVideo = msg.mediaType == "video" ||
                                            com.example.media.MediaUploadHelper.isVideoUri(context, msg.mediaUrl)
                                        if (isChatVideo) {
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
                                        } else {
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
                                        if (msg.text.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                    }
                                    if (msg.text.isNotBlank()) {
                                        Text(
                                            text = msg.text,
                                            color = if (isMe) Color.White else incomingTextColor,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }

                            // Read / Unread / Delivered indicator for sent messages only (zero status label for received messages)
                            if (isMe) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                                ) {
                                    val statusText = when {
                                        msg.isRead -> "Read ✓✓"
                                        msg.isDelivered -> "Delivered ✓"
                                        else -> "Sending..."
                                    }
                                    val statusColor = when {
                                        msg.isRead -> LyvelGreen
                                        msg.isDelivered -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    }

                                    Text(
                                        text = statusText,
                                        fontSize = 10.sp,
                                        color = statusColor,
                                        modifier = Modifier.testTag("message_read_status_${msg.id}")
                                    )

                                    if (msg.reactionEmoji != null) {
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
                            } else if (msg.reactionEmoji != null) {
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
            }
        }
    }

        // Message Reaction & Read/Unread Actions Sheet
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
                }
            }
        }

        // Chat Background & Theme Customization Sheet
        if (showChatOptions) {
            val isUserBlocked = currentUser.blockedUserIds.contains(thread.otherUser.id)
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
                onReportChat = {
                    onReport("Reported content")
                    Toast.makeText(context, "Report submitted", Toast.LENGTH_SHORT).show()
                },
                isBlocked = isUserBlocked,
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
    }
}
