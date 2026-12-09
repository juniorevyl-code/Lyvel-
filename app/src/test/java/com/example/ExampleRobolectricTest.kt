package com.example

import com.example.data.LyvelSocialRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

import com.example.ui.auth.AuthRepository
import com.example.ui.auth.AuthScreenState
import com.example.ui.auth.LoginOutcome
import org.junit.Assert.assertFalse

class LyvelSocialRepositoryTest {

    @Test
    fun repository_initialState_hasLoadedFeedAndCreators() {
        val repo = LyvelSocialRepository()
        val state = repo.state.value

        assertEquals("juniorevyl", state.currentUser.username)
        assertTrue(state.posts.isNotEmpty())
        assertTrue(state.stories.isNotEmpty())
        assertTrue(state.reels.isNotEmpty())
        assertTrue(state.chatThreads.isNotEmpty())
    }

    @Test
    fun repository_likePost_togglesPostLikeCount() {
        val repo = LyvelSocialRepository()
        val post = repo.state.value.posts.first()
        val initialLiked = post.isLiked
        val initialCount = post.likesCount

        repo.toggleLikePost(post.id)

        val updated = repo.state.value.posts.first { it.id == post.id }
        assertEquals(!initialLiked, updated.isLiked)
        if (!initialLiked) {
            assertEquals(initialCount + 1, updated.likesCount)
        }
    }

    @Test
    fun repository_addComment_addsCommentToPost() {
        val repo = LyvelSocialRepository()
        val post = repo.state.value.posts.first()
        val initialCount = post.commentsCount

        val comment = repo.addComment(post.id, "Stunning photography! 🔥")
        assertNotNull(comment)

        val updated = repo.state.value.posts.first { it.id == post.id }
        assertEquals(initialCount + 1, updated.commentsCount)
        assertEquals("Stunning photography! 🔥", updated.comments.first().text)
    }

    @Test
    fun repository_createPost_incrementsPosts() {
        val repo = LyvelSocialRepository()
        val initialCount = repo.state.value.posts.size

        val newPost = repo.createPost(
            caption = "Test caption",
            mediaUrl = "https://example.com/test.jpg",
            hashtags = listOf("test")
        )
        assertNotNull(newPost)
        assertEquals(initialCount + 1, repo.state.value.posts.size)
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

        // Verify phone OTP with generated code -> chains to VerifyEmail
        val otpCode = authRepo.currentVerificationCode
        val phoneVerifyRes = authRepo.verifyCode(otpCode, isEmail = false)
        assertTrue(phoneVerifyRes.isSuccess)
        assertTrue(authRepo.isPhoneVerified)
        assertTrue(phoneVerifyRes.getOrNull() is AuthScreenState.VerifyEmail)

        // Still blocks login until email is verified
        val stillBlockedEmail = authRepo.login("alex@example.com", "secret123")
        assertTrue(stillBlockedEmail is LoginOutcome.EmailNotVerified)

        // Verify email with generated code -> navigates to ProfileSetup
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

        // First-time Google Sign-In routes to ProfileSetup and imports Google details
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

        // Completing ProfileSetup marks user authenticated & saves country/bio
        authRepo.completeProfileSetup(
            country = "Canada",
            avatarUrl = "",
            bio = "Photographer & traveler"
        )
        assertTrue(authRepo.authState.value is AuthScreenState.Authenticated)
        assertEquals("Canada", authRepo.getAuthenticatedProfile().country)
        assertEquals("Photographer & traveler", authRepo.getAuthenticatedProfile().bio)

        // Logout returns to Welcome
        authRepo.logout()
        assertTrue(authRepo.authState.value is AuthScreenState.Welcome)

        // Returning Google Sign-In skips ProfileSetup and goes straight to Authenticated
        val returningNext = authRepo.handleGoogleSignIn(
            uid = "google-uid-123",
            displayName = "Maya Lin",
            email = "maya.lin@gmail.com",
            photoUrl = "https://lh3.googleusercontent.com/maya.jpg"
        )
        assertTrue(returningNext is AuthScreenState.Authenticated)
        assertEquals("Canada", authRepo.getAuthenticatedProfile().country)
    }
}
