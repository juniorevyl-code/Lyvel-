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
    fun repository_initialState_startsEmpty() {
        val repo = LyvelSocialRepository()
        val state = repo.state.value

        assertTrue(state.posts.isEmpty())
        assertTrue(state.reels.isEmpty())
        assertNull(state.activeLiveStream)
        assertEquals(0, state.currentUser.postsCount)
        assertTrue(state.stories.isEmpty())
        assertTrue(state.chatThreads.isEmpty())
    }

    @Test
    fun repository_chatControls_blockAndDeleteWorkAccurately() {
        val repo = LyvelSocialRepository()
        val targetUser = com.example.model.UserSummary(
            id = "user_test_99",
            username = "testuser",
            fullName = "Test User",
            avatarUrl = ""
        )
        val thread = repo.getOrCreateChatWithUser(targetUser)
        assertEquals(1, repo.state.value.chatThreads.size)

        // Send message
        repo.sendMessage(thread.id, "Hello test message")
        assertEquals(1, repo.state.value.messagesByChatId[thread.id]?.size)

        // Delete message for everyone
        val msgId = repo.state.value.messagesByChatId[thread.id]!!.first().id
        repo.deleteMessage(thread.id, msgId, forEveryone = true)
        assertEquals("This message was deleted", repo.state.value.messagesByChatId[thread.id]!!.first().text)

        // Delete chat thread
        repo.deleteChatThread(thread.id)
        assertTrue(repo.state.value.chatThreads.isEmpty())

        // Block user
        repo.blockUser(targetUser.id)
        assertTrue(repo.state.value.currentUser.blockedUserIds.contains(targetUser.id))

        // Unblock user
        repo.unblockUser(targetUser.id)
        assertFalse(repo.state.value.currentUser.blockedUserIds.contains(targetUser.id))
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
    fun auth_validationAndErrorHandling_workCorrectly() = kotlinx.coroutines.runBlocking {
        val authRepo = AuthRepository(null)
        
        // Blank fields should fail with clear message
        val blankOutcome = authRepo.signUp("", "alex", "alex@example.com", "pass123", "pass123")
        assertTrue(blankOutcome is LoginOutcome.Error)
        assertEquals("Please enter your full name.", (blankOutcome as LoginOutcome.Error).message)

        // Invalid username format
        val invalidUserOutcome = authRepo.signUp("Alex", "al", "alex@example.com", "pass123", "pass123")
        assertTrue(invalidUserOutcome is LoginOutcome.Error)

        // Password mismatch
        val mismatchOutcome = authRepo.signUp("Alex", "alex_dev", "alex@example.com", "pass123", "different")
        assertTrue(mismatchOutcome is LoginOutcome.Error)
        assertEquals("Passwords do not match. Please re-enter confirm password.", (mismatchOutcome as LoginOutcome.Error).message)

        // Empty login credentials
        val emptyLogin = authRepo.login("", "")
        assertTrue(emptyLogin is LoginOutcome.Error)
    }
}
