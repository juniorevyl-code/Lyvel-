package com.example

import com.example.data.LyvelSocialRepository
import com.example.ui.auth.AuthRepository
import com.example.ui.auth.AuthScreenState
import com.example.ui.auth.LoginOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyvelSocialRepositoryTest {

    @Test
    fun repository_initialState_startsWithNoPostsAndNoLiveStream() {
        val repo = LyvelSocialRepository()
        val state = repo.state.value

        assertEquals("juniorevyl", state.currentUser.username)
        assertTrue(state.posts.isEmpty())
        assertTrue(state.reels.isEmpty())
        assertNull(state.activeLiveStream)
        assertEquals(0, state.currentUser.postsCount)
        assertTrue(state.stories.isNotEmpty())
        assertTrue(state.chatThreads.isNotEmpty())
    }

    @Test
    fun repository_createAndDeleteImageAndVideoPosts_andTrackViews() {
        val repo = LyvelSocialRepository()

        val imagePost = repo.createPost(
            caption = "Sunset photo",
            mediaUrl = "https://example.com/photo.jpg",
            hashtags = listOf("#photo"),
            location = "London",
            type = "image"
        )
        val videoPost = repo.createPost(
            caption = "Skate video",
            mediaUrl = "https://firebasestorage.googleapis.com/v0/b/demo/o/vid.mp4",
            hashtags = listOf("#video"),
            location = null,
            type = "video",
            videoUrl = "https://firebasestorage.googleapis.com/v0/b/demo/o/vid.mp4"
        )

        assertEquals("image", imagePost.type)
        assertEquals("video", videoPost.type)
        assertNotNull(videoPost.videoUrl)
        assertEquals(2, repo.state.value.posts.size)
        assertEquals(2, repo.state.value.currentUser.postsCount)

        // Recording view increments once per session
        repo.recordPostView(videoPost.id)
        repo.recordPostView(videoPost.id)
        assertEquals(1L, repo.state.value.posts.first { it.id == videoPost.id }.viewsCount)

        // Like & comment
        repo.toggleLikePost(videoPost.id)
        assertEquals(1, repo.state.value.posts.first { it.id == videoPost.id }.likesCount)
        val comment = repo.addComment(videoPost.id, "Awesome clip!")
        assertNotNull(comment)
        assertEquals(1, repo.state.value.posts.first { it.id == videoPost.id }.commentsCount)

        // Delete uploaded video post
        repo.deletePost(videoPost.id)
        assertEquals(1, repo.state.value.posts.size)
        assertEquals(imagePost.id, repo.state.value.posts.first().id)
        assertEquals(1, repo.state.value.currentUser.postsCount)
    }

    @Test
    fun repository_chatReadAndUnreadReceipts_workAccurately() {
        val repo = LyvelSocialRepository()

        // Unread thread remains unread until explicitly read
        val initialChat1 = repo.state.value.chatThreads.first { it.id == "chat_1" }
        assertTrue(initialChat1.unreadCount > 0)
        assertFalse(repo.state.value.messagesByChatId["chat_1"]!!.last().isRead)

        // Reading chat marks its messages read and clears unread count
        repo.markChatAsRead("chat_1")
        assertEquals(0, repo.state.value.chatThreads.first { it.id == "chat_1" }.unreadCount)
        assertTrue(repo.state.value.messagesByChatId["chat_1"]!!.all { it.isRead })

        // Marking a chat unread restores unread state
        repo.markChatAsUnread("chat_1")
        assertTrue(repo.state.value.chatThreads.first { it.id == "chat_1" }.unreadCount >= 1)
        assertFalse(repo.state.value.messagesByChatId["chat_1"]!!.any { !it.isRead }.not())

        // Sending a new message creates an unread message until read
        repo.sendMessage("chat_2", "Hello there!")
        assertFalse(repo.state.value.messagesByChatId["chat_2"]!!.last().isRead)

        // Read All clears unread counts across every thread and message
        repo.markAllChatsRead()
        assertTrue(repo.state.value.chatThreads.all { it.unreadCount == 0 })
        assertTrue(repo.state.value.messagesByChatId.values.flatten().all { it.isRead })
    }

    @Test
    fun repository_liveBroadcast_updatesViewersAndEndsCleanly() {
        val repo = LyvelSocialRepository()
        assertNull(repo.state.value.activeLiveStream)

        repo.startBroadcast("Q&A Live")
        val live = repo.state.value.activeLiveStream
        assertNotNull(live)
        assertEquals(1, live!!.viewersCount)

        repo.incrementLiveReactions()
        assertEquals(1, repo.state.value.activeLiveStream!!.reactionsCount)

        repo.endBroadcast()
        assertNull(repo.state.value.activeLiveStream)
        assertFalse(repo.state.value.isLiveStreamingHost)
    }

    @Test
    fun auth_blocksUnverifiedEmailAndPhone_untilCodeVerified() {
        val authRepo = AuthRepository(null)
        val signUpRes = authRepo.signUp(
            fullName = "Alex Rivera",
            username = "alex_r",
            email = "alex@example.com",
            phone = "+15551234567",
            pass = "secret123"
        )
        assertTrue(signUpRes.isSuccess)
        assertTrue(signUpRes.getOrNull() is AuthScreenState.VerifyPhone)
        assertFalse(authRepo.isEmailVerified)
        assertFalse(authRepo.isPhoneVerified)

        val blockedPhone = authRepo.login("+15551234567", "secret123")
        assertTrue(blockedPhone is LoginOutcome.PhoneNotVerified)

        val blockedEmail = authRepo.login("alex@example.com", "secret123")
        assertTrue(blockedEmail is LoginOutcome.EmailNotVerified)

        val otpCode = authRepo.currentVerificationCode
        val phoneVerifyRes = authRepo.verifyCode(otpCode, isEmail = false)
        assertTrue(phoneVerifyRes.isSuccess)
        assertTrue(authRepo.isPhoneVerified)
        assertTrue(phoneVerifyRes.getOrNull() is AuthScreenState.VerifyEmail)

        val stillBlockedEmail = authRepo.login("alex@example.com", "secret123")
        assertTrue(stillBlockedEmail is LoginOutcome.EmailNotVerified)

        val emailCode = authRepo.currentVerificationCode
        val emailVerifyRes = authRepo.verifyCode(emailCode, isEmail = true)
        assertTrue(emailVerifyRes.isSuccess)
        assertTrue(authRepo.isEmailVerified)
        assertTrue(emailVerifyRes.getOrNull() is AuthScreenState.ProfileSetup)

        val allowedLogin = authRepo.login("alex@example.com", "secret123")
        assertTrue(allowedLogin is LoginOutcome.Success)
    }

    @Test
    fun auth_googleSignIn_importsProfile_andRoutesNewVsReturningUser() {
        val authRepo = AuthRepository(null)

        val firstNext = authRepo.handleGoogleSignIn(
            uid = "google-uid-123",
            displayName = "Maya Lin",
            email = "maya.lin@gmail.com",
            photoUrl = "https://lh3.googleusercontent.com/maya.jpg"
        )
        assertTrue(firstNext is AuthScreenState.ProfileSetup)
        val initialProfile = authRepo.getAuthenticatedProfile()
        assertEquals("google-uid-123", initialProfile.key)
        assertEquals("Maya Lin", initialProfile.fullName)
        assertEquals("maya.lin", initialProfile.username)
        assertEquals("maya.lin@gmail.com", initialProfile.email)
        assertEquals("https://lh3.googleusercontent.com/maya.jpg", initialProfile.avatarUrl)

        authRepo.completeProfileSetup(
            country = "Canada",
            avatarUrl = "",
            bio = "Photographer & traveler"
        )
        assertTrue(authRepo.authState.value is AuthScreenState.Authenticated)
        assertEquals("Canada", authRepo.getAuthenticatedProfile().country)
        assertEquals("Photographer & traveler", authRepo.getAuthenticatedProfile().bio)

        authRepo.logout()
        assertTrue(authRepo.authState.value is AuthScreenState.Welcome)

        val returningNext = authRepo.handleGoogleSignIn(
            uid = "google-uid-123",
            displayName = "Maya Lin",
            email = "maya.lin@gmail.com",
            photoUrl = "https://lh3.googleusercontent.com/maya.jpg"
        )
        assertTrue(returningNext is AuthScreenState.Authenticated)
        assertEquals("Canada", authRepo.getAuthenticatedProfile().country)
    }

    @Test
    fun repository_onlineFirstConnectionStatus_handlesOfflineAndReconnectRefresh() {
        val repo = LyvelSocialRepository()

        // Default status is online & synced
        val initialStatus = repo.state.value.connectionStatus
        assertTrue(initialStatus.isDeviceOnline)
        assertTrue(initialStatus.isServerSynced)
        assertFalse(initialStatus.isRefreshing)
        assertNull(initialStatus.syncError)

        // Dropping network marks offline & prevents server sync
        repo.updateDeviceOnlineState(false)
        assertFalse(repo.state.value.connectionStatus.isDeviceOnline)
        assertFalse(repo.state.value.connectionStatus.isServerSynced)
        assertNotNull(repo.state.value.connectionStatus.syncError)

        val offlineResult = kotlinx.coroutines.runBlocking { repo.refreshFromServer() }
        assertTrue(offlineResult.isFailure)
        assertFalse(repo.state.value.connectionStatus.isDeviceOnline)
        assertFalse(repo.state.value.connectionStatus.isRefreshing)

        // Restoring network allows refreshFromServer() to sync cleanly
        repo.updateDeviceOnlineState(true)
        val onlineResult = kotlinx.coroutines.runBlocking { repo.refreshFromServer() }
        assertTrue(onlineResult.isSuccess)
        assertTrue(repo.state.value.connectionStatus.isDeviceOnline)
        assertTrue(repo.state.value.connectionStatus.isServerSynced)
        assertFalse(repo.state.value.connectionStatus.isRefreshing)
        assertNull(repo.state.value.connectionStatus.syncError)
    }
}
