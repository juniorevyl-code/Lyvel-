package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.data.ConnectionStatus
import com.example.data.LyvelSocialRepository
import com.example.model.ChatThread
import com.example.model.DirectMessage
import com.example.model.MessageSendStatus
import com.example.model.User
import com.example.model.UserSummary
import com.example.ui.screens.ChatRoomView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class Step15ChatLayoutAndTypographyTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun chatRoomView_stacksMessagesFromBottomAboveInputBar_withNoGapBelow() {
        val currentUser = User(
            id = "user_me",
            username = "me",
            fullName = "Me",
            avatarUrl = "",
            bio = "",
            website = "",
            followersCount = 0,
            followingCount = 0,
            postsCount = 0
        )
        val otherUser = UserSummary(
            id = "user_alex",
            username = "alex",
            fullName = "Alex",
            avatarUrl = ""
        )
        val now = 1_700_000_000_000L
        val messages = listOf(
            DirectMessage(
                id = "m1",
                chatId = "chat_1",
                senderId = "user_alex",
                senderName = "Alex",
                text = "First message",
                timestamp = now - 120_000L,
                sendStatus = MessageSendStatus.READ,
                isRead = true
            ),
            DirectMessage(
                id = "m2",
                chatId = "chat_1",
                senderId = "user_me",
                senderName = "Me",
                text = "Second reply",
                timestamp = now - 60_000L,
                sendStatus = MessageSendStatus.READ,
                isRead = true
            ),
            DirectMessage(
                id = "m3",
                chatId = "chat_1",
                senderId = "user_me",
                senderName = "Me",
                text = "Latest message at bottom",
                timestamp = now,
                sendStatus = MessageSendStatus.SENT,
                isDelivered = true
            )
        )
        val thread = ChatThread(
            id = "chat_1",
            otherUser = otherUser,
            lastMessage = "Latest message at bottom",
            lastTimestamp = now,
            unreadCount = 0,
            isOnline = true
        )

        composeRule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    ChatRoomView(
                        thread = thread,
                        allThreads = listOf(thread),
                        currentUser = currentUser,
                        messages = messages,
                        pendingUploads = emptyList(),
                        connectionStatus = ConnectionStatus(),
                        onRefresh = {},
                        onBack = {},
                        onMarkChatRead = {},
                        onToggleMessageRead = { _, _ -> },
                        onSendMessage = { _, _ -> },
                        onSendMediaMessage = { _, _ -> Result.success(Unit) },
                        onSendVoiceNote = { _ -> Result.success(Unit) },
                        onRetryPendingUpload = {},
                        onDismissPendingUpload = {},
                        onRetryMessage = {},
                        onReact = { _, _ -> },
                        onDelete = { _, _ -> },
                        onToggleMute = {},
                        onDeleteChat = {},
                        onBlockUser = {},
                        onUnblockUser = {},
                        onReportChat = {},
                        onReportMessage = { _, _ -> }
                    )
                }
            }
        }

        val listBounds = composeRule.onNodeWithTag("chat_messages_list").getUnclippedBoundsInRoot()
        val inputBounds = composeRule.onNodeWithTag("chat_input_bar").getUnclippedBoundsInRoot()
        val m1Bounds = composeRule.onNodeWithTag("chat_message_row_m1").getUnclippedBoundsInRoot()
        val m3Bounds = composeRule.onNodeWithTag("chat_message_row_m3").getUnclippedBoundsInRoot()

        val listHeight = listBounds.bottom - listBounds.top
        assertTrue("Expected chat list to fill screen height, got $listHeight", listHeight > 450.dp)
        assertTrue(
            "Latest message (m3.top=${m3Bounds.top}) must be below oldest (m1.top=${m1Bounds.top})",
            m3Bounds.top > m1Bounds.top
        )
        assertTrue(
            "Latest message (m3.bottom=${m3Bounds.bottom}) must sit above input bar (input.top=${inputBounds.top})",
            m3Bounds.bottom <= inputBounds.top + 1.dp
        )
        val gapToInput = inputBounds.top - m3Bounds.bottom
        assertTrue(
            "Messages must anchor near bottom above input bar without large empty middle space, gap=$gapToInput",
            gapToInput < 40.dp
        )
    }

    @Test
    fun repository_textPostAndFontEditing_persistsFields() {
        val repo = LyvelSocialRepository()
        val created = repo.createPost(
            caption = "Hello styled Lyvel world",
            mediaUrl = "",
            hashtags = listOf("#lyvel"),
            location = null,
            type = "text",
            fontPreset = "SERIF",
            textBackgroundPreset = "VIOLET_PILL"
        )

        assertEquals("text", created.type)
        assertEquals("SERIF", created.fontPreset)
        assertEquals("VIOLET_PILL", created.textBackgroundPreset)

        repo.editPost(
            postId = created.id,
            caption = "Updated cursive post",
            hashtags = listOf("#updated"),
            location = "Austin",
            fontPreset = "CURSIVE",
            textBackgroundPreset = "CORAL_PILL"
        )

        val updated = repo.state.value.posts.first { it.id == created.id }
        assertEquals("Updated cursive post", updated.caption)
        assertEquals("Austin", updated.location)
        assertEquals("CURSIVE", updated.fontPreset)
        assertEquals("CORAL_PILL", updated.textBackgroundPreset)
    }

    @Test
    fun repository_liveBroadcast_supportsDescriptionOverlayTextAndFontUpdates() {
        val repo = LyvelSocialRepository()
        repo.startBroadcast(
            title = "Morning Coding",
            description = "Building new Android Compose features live",
            overlayText = "Ask questions in chat!",
            fontPreset = "MONO"
        )

        val active = repo.state.value.activeLiveStream
        assertNotNull(active)
        assertEquals("Morning Coding", active!!.title)
        assertEquals("Building new Android Compose features live", active.description)
        assertEquals("Ask questions in chat!", active.overlayText)
        assertEquals("MONO", active.fontPreset)

        repo.updateBroadcastDetails(
            title = "Evening Coding Q&A",
            description = "Testing Compose UI layouts",
            overlayText = "Drop your questions below",
            fontPreset = "SERIF"
        )

        val edited = repo.state.value.activeLiveStream!!
        assertEquals("Evening Coding Q&A", edited.title)
        assertEquals("Testing Compose UI layouts", edited.description)
        assertEquals("Drop your questions below", edited.overlayText)
        assertEquals("SERIF", edited.fontPreset)
    }
}
