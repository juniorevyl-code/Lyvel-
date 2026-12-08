package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import coil.compose.AsyncImage
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChatThread
import com.example.model.DirectMessage
import com.example.model.User
import com.example.ui.components.LyvelAvatar
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelStoryGradient
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.viewmodel.LyvelViewModel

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
        ChatRoomView(
            thread = thread,
            currentUser = state.currentUser,
            messages = state.messagesByChatId[thread.id] ?: emptyList(),
            onBack = { viewModel.setActiveChatThread(null) },
            onSendMessage = { text, mediaUrl ->
                viewModel.sendMessage(thread.id, text, mediaUrl)
            },
            onReact = { msgId, emoji ->
                viewModel.reactToMessage(thread.id, msgId, emoji)
            },
            onDelete = { msgId ->
                viewModel.deleteMessage(thread.id, msgId)
            },
            onReport = { reason ->
                viewModel.reportEntity(thread.id, "CHAT", "Reported conversation", reason)
            }
        )
    } else {
        MessagesInboxView(
            threads = state.chatThreads,
            currentUser = state.currentUser,
            onSelectThread = { thread -> viewModel.setActiveChatThread(thread) },
            modifier = modifier
        )
    }
}

@Composable
private fun MessagesInboxView(
    threads: List<ChatThread>,
    currentUser: User,
    onSelectThread: (ChatThread) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchInbox by remember { mutableStateOf("") }
    val filteredThreads = remember(threads, searchInbox) {
        if (searchInbox.isBlank()) threads
        else threads.filter {
            it.otherUser.username.contains(searchInbox, true) ||
                    it.otherUser.fullName.contains(searchInbox, true) ||
                    (it.groupName?.contains(searchInbox, true) == true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("messages_inbox")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = currentUser.username,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { /* New conversation */ },
                    modifier = Modifier.testTag("new_message_button")
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = "New Message")
                }
            }
        }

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
                        text = if (thread.isGroup) "Group" else thread.otherUser.username,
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
                focusedBorderColor = LyvelSunsetCoral,
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // Threads List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            items(filteredThreads, key = { it.id }) { thread ->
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
                                fontWeight = if (thread.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = thread.lastMessage,
                                fontSize = 12.sp,
                                color = if (thread.unreadCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (thread.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (thread.unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(LyvelSunsetCoral),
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
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatRoomView(
    thread: ChatThread,
    currentUser: User,
    messages: List<DirectMessage>,
    onBack: () -> Unit,
    onSendMessage: (String, String?) -> Unit,
    onReact: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onReport: (String) -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var selectedMessageForOptions by remember { mutableStateOf<DirectMessage?>(null) }
    var showChatOptions by remember { mutableStateOf(false) }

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
                                text = if (thread.isOnline) "Active now" else "Offline",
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
                    IconButton(onClick = { Toast.makeText(context, "Voice call initiated...", Toast.LENGTH_SHORT).show() }) {
                        Icon(Icons.Default.Phone, contentDescription = "Call")
                    }
                    IconButton(onClick = { Toast.makeText(context, "Video call connected...", Toast.LENGTH_SHORT).show() }) {
                        Icon(Icons.Default.Videocam, contentDescription = "Video Call")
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            onSendMessage("", "https://images.unsplash.com/photo-1512453979798-5ea266f8880c?w=500&auto=format&fit=crop&q=80")
                            Toast.makeText(context, "Sent photo", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = "Attach Media", tint = LyvelSunsetCoral)
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Message...", fontSize = 14.sp) },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = LyvelSunsetCoral,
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
                            .background(LyvelSunsetCoral)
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
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMe = msg.senderId == currentUser.id
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedMessageForOptions = msg },
                    horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                ) {
                    // Bubble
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
                                    Modifier.background(LyvelStoryGradient)
                                } else {
                                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Column {
                            if (msg.mediaUrl != null) {
                                AsyncImage(
                                    model = msg.mediaUrl,
                                    contentDescription = "Message media",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            if (msg.text.isNotBlank()) {
                                Text(
                                    text = msg.text,
                                    color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    // Reaction Emoji badge under bubble
                    if (msg.reactionEmoji != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .offset(y = (-8).dp)
                                .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        ) {
                            Text(
                                text = msg.reactionEmoji,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Message Reaction & Actions Sheet
        selectedMessageForOptions?.let { targetMsg ->
            ModalBottomSheet(
                onDismissRequest = { selectedMessageForOptions = null }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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

                    Spacer(modifier = Modifier.height(16.dp))

                    if (targetMsg.senderId == currentUser.id) {
                        Button(
                            onClick = {
                                onDelete(targetMsg.id)
                                selectedMessageForOptions = null
                                Toast.makeText(context, "Message deleted", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete Message")
                        }
                    }
                }
            }
        }

        // Chat Options Sheet
        if (showChatOptions) {
            ModalBottomSheet(onDismissRequest = { showChatOptions = false }) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Chat Details", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
                    ListItem(
                        headlineContent = { Text("Report User / Chat") },
                        modifier = Modifier.clickable {
                            showChatOptions = false
                            onReport("Reported abusive behavior in chat")
                            Toast.makeText(context, "Chat reported to moderation team", Toast.LENGTH_SHORT).show()
                        }
                    )
                    ListItem(
                        headlineContent = { Text("Block @${thread.otherUser.username}", color = MaterialTheme.colorScheme.error) },
                        modifier = Modifier.clickable {
                            showChatOptions = false
                            Toast.makeText(context, "Blocked @${thread.otherUser.username}", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}
