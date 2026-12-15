package com.example

import com.example.data.LyvelSocialRepository
import com.example.media.DEFAULT_CLOUDINARY_CLOUD_NAME
import com.example.media.DEFAULT_CLOUDINARY_UPLOAD_PRESET
import com.example.model.ReportStatus
import com.example.model.UserSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step10MessagingAndNotificationsTest {

    @Test
    fun deterministicDmChatId_isOrderIndependentAcrossUsers() {
        val aliceRepo = LyvelSocialRepository()
        aliceRepo.syncAuthenticatedUser("Alice", "alice", "", "", "Kenya", userId = "alice_uid")
        val bobRepo = LyvelSocialRepository()
        bobRepo.syncAuthenticatedUser("Bob", "bob", "", "", "Kenya", userId = "bob_uid")

        val aliceChatWithBob = aliceRepo.getOrCreateChatWithUser(UserSummary("bob_uid", "bob", "Bob", ""))
        val bobChatWithAlice = bobRepo.getOrCreateChatWithUser(UserSummary("alice_uid", "alice", "Alice", ""))

        assertEquals(aliceChatWithBob.id, bobChatWithAlice.id)
        assertEquals("dm_alice_uid_bob_uid", aliceChatWithBob.id)
    }

    @Test
    fun sendMessage_enforcesMax2000CharsAndRateLimit() {
        val repo = LyvelSocialRepository()
        val peer = UserSummary("peer_1", "peer", "Peer User", "")
        val thread = repo.getOrCreateChatWithUser(peer)

        // Exactly 2000 chars succeeds
        val maxText = "a".repeat(2000)
        repo.sendMessage(thread.id, maxText)
        assertEquals(1, repo.state.value.messagesByChatId[thread.id]?.size)

        // Over 2000 chars fails with error
        val tooLongText = "b".repeat(2001)
        repo.sendMessage(thread.id, tooLongText)
        assertEquals(1, repo.state.value.messagesByChatId[thread.id]?.size)
        assertTrue(repo.state.value.uploadError?.contains("2000") == true)
        repo.clearUploadError()

        // Burst rate limit: 7 more messages allowed (total 8 in 10s), 9th rejected
        for (i in 2..8) {
            repo.sendMessage(thread.id, "msg $i")
        }
        assertEquals(8, repo.state.value.messagesByChatId[thread.id]?.size)

        repo.sendMessage(thread.id, "msg 9 burst")
        assertEquals(8, repo.state.value.messagesByChatId[thread.id]?.size)
        assertTrue(repo.state.value.uploadError?.contains("too fast") == true)
    }

    @Test
    fun blockMuteAndNotificationDeepLink_workAccurately() {
        val repo = LyvelSocialRepository()
        repo.syncAuthenticatedUser(
            fullName = "Alice",
            username = "alice",
            avatarUrl = "",
            bio = "",
            country = "Kenya",
            userId = "alice_uid"
        )

        // Deep link from notification when inbox doesn't yet have the thread
        repo.openChatFromNotification("dm_alice_uid_bob_uid", "bob_uid", "bob")
        val opened = repo.state.value.activeChatThread
        assertNotNull(opened)
        assertEquals("dm_alice_uid_bob_uid", opened?.id)
        assertEquals("bob_uid", opened?.otherUser?.id)

        // Mute / Unmute toggle
        repo.toggleMuteChat(opened!!.id)
        assertTrue(repo.state.value.chatThreads.first { it.id == opened.id }.isMutedFor("alice_uid"))
        repo.toggleMuteChat(opened.id)
        assertFalse(repo.state.value.chatThreads.first { it.id == opened.id }.isMutedFor("alice_uid"))

        // Blocking prevents sending and removes thread from inbox
        repo.blockUser("bob_uid")
        repo.sendMessage(opened.id, "Should fail when blocked")
        assertTrue(repo.state.value.messagesByChatId[opened.id].orEmpty().isEmpty())
        assertTrue(repo.state.value.uploadError?.contains("blocked") == true)

        // Unblocking restores ability to send
        repo.clearUploadError()
        repo.unblockUser("bob_uid")
        val reopened = repo.getOrCreateChatWithUser(UserSummary("bob_uid", "bob", "Bob", ""))
        repo.sendMessage(reopened.id, "Hello after unblock!")
        assertEquals(1, repo.state.value.messagesByChatId[reopened.id]?.size)
    }

    @Test
    fun reportMessage_persistsToModerationQueueAndResolves() {
        val repo = LyvelSocialRepository()
        repo.reportEntity(
            entityId = "msg_123",
            entityType = "MESSAGE",
            preview = "Offensive spam link",
            reason = "Spam or Scam",
            targetUserId = "spammer_uid",
            chatId = "dm_me_spammer"
        )
        val report = repo.state.value.reports.firstOrNull { it.entityId == "msg_123" }
        assertNotNull(report)
        assertEquals("MESSAGE", report?.entityType)
        assertEquals("spammer_uid", report?.targetUserId)
        assertEquals("dm_me_spammer", report?.chatId)
        assertEquals(ReportStatus.PENDING, report?.status)

        repo.syncAuthenticatedUser(
            fullName = "Junior Evyl",
            username = "juniorevyl",
            avatarUrl = "",
            bio = "",
            country = "Kenya",
            userId = "juniorevyl",
            isAdmin = true
        )
        repo.resolveReport(report!!.id)
        assertEquals(
            ReportStatus.RESOLVED,
            repo.state.value.reports.first { it.id == report.id }.status
        )
    }

    @Test
    fun cloudinaryDefaults_matchLyvelConfig() {
        assertEquals("slja9szp", DEFAULT_CLOUDINARY_CLOUD_NAME)
        assertEquals("Lyvel_post", DEFAULT_CLOUDINARY_UPLOAD_PRESET)
    }

    @Test
    fun deterministicDmChatId_capsLongUidsWithinFirestoreLimit_andBlockingDoesNotSubstringMatch() {
        val repo = LyvelSocialRepository()
        repo.syncAuthenticatedUser("Alice", "alice", "", "", "Kenya", userId = "alice_uid")
        val longChatId = repo.getOrCreateChatWithUser(UserSummary("u".repeat(90), "long", "Long User", "")).id
        assertTrue(longChatId.length <= 128)

        // Blocking "bob" must NOT block "bob_2"
        repo.blockUser("bob")
        val bob2Chat = repo.getOrCreateChatWithUser(UserSummary("bob_2", "bob2", "Bob Two", ""))
        repo.sendMessage(bob2Chat.id, "Hey Bob 2!")
        assertEquals(1, repo.state.value.messagesByChatId[bob2Chat.id]?.size)
    }
}
