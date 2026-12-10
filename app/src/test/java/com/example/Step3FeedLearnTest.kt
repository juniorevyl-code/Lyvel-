package com.example

import com.example.data.LyvelSocialRepository
import com.example.model.HomeFeedMode
import com.example.model.LearnTopic
import com.example.model.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step3FeedLearnTest {

    @Test
    fun learnCategory_resolvesExplicitAndHashtags() {
        val repo = LyvelSocialRepository()
        val explicitFarming = repo.createPost(
            caption = "Maize harvest tips",
            mediaUrl = "https://example.com/farm.jpg",
            hashtags = listOf("#kenya"),
            learnCategory = "farming"
        )
        assertEquals("farming", explicitFarming.resolvedLearnCategory())

        val inferredTech = repo.createPost(
            caption = "Kotlin Compose basics",
            mediaUrl = "https://example.com/tech.jpg",
            hashtags = listOf("#coding", "#lyvel")
        )
        assertEquals("tech", inferredTech.resolvedLearnCategory())

        val regularPost = repo.createPost(
            caption = "Sunset walk",
            mediaUrl = "https://example.com/sunset.jpg",
            hashtags = listOf("#vibes")
        )
        assertNull(regularPost.resolvedLearnCategory())
    }

    @Test
    fun under18SafeFilter_hidesAgeRestrictedContent() {
        val repo = LyvelSocialRepository()
        val adultPost = repo.createPost(
            caption = "Late night club review",
            mediaUrl = "https://example.com/night.jpg",
            hashtags = listOf("#18+"),
            isAgeRestricted = true
        )
        val schoolPost = repo.createPost(
            caption = "Physics revision notes",
            mediaUrl = "https://example.com/physics.jpg",
            hashtags = listOf("#school"),
            learnCategory = "school",
            isAgeRestricted = false
        )

        // Default adult user sees both
        assertTrue(repo.isSafeForCurrentUser(adultPost))
        assertTrue(repo.isSafeForCurrentUser(schoolPost))

        // Under-18 user sees only safe post
        repo.syncAuthenticatedUser(
            fullName = "Teen User",
            username = "teen_user",
            avatarUrl = "",
            bio = "",
            country = "Kenya",
            userId = "teen_1",
            isUnder18 = true
        )
        assertFalse(repo.isSafeForCurrentUser(adultPost))
        assertTrue(repo.isSafeForCurrentUser(schoolPost))
    }

    @Test
    fun feedMode_shareCount_andDeveloperNotificationWork() {
        val repo = LyvelSocialRepository()
        repo.setHomeFeedMode(HomeFeedMode.LEARN)
        repo.setLearnTopic(LearnTopic.BUSINESS)
        assertEquals(HomeFeedMode.LEARN, repo.state.value.homeFeedMode)
        assertEquals(LearnTopic.BUSINESS, repo.state.value.selectedLearnTopic)

        val post = repo.createPost(
            caption = "Starting a small shop",
            mediaUrl = "https://example.com/biz.jpg",
            learnCategory = "business"
        )
        repo.sharePost(post.id)
        assertEquals(1, repo.state.value.posts.first { it.id == post.id }.sharesCount)

        // Developer posting in chat_group triggers DEVELOPER_UPDATE notification
        repo.syncAuthenticatedUser(
            fullName = "Developer",
            username = "dev_owner",
            avatarUrl = "",
            bio = "",
            country = "Kenya",
            userId = "dev_1",
            isDeveloper = true
        )
        repo.sendMessage("chat_group", "Step 3 update is live!")
        val latest = repo.state.value.notifications.firstOrNull()
        assertNotNull(latest)
        assertEquals(NotificationType.DEVELOPER_UPDATE, latest?.type)
        assertEquals("chat_group", latest?.targetChatId)
        assertFalse(latest?.isRead ?: true)

        repo.markNotificationAsRead(latest!!.id)
        assertTrue(repo.state.value.notifications.first { it.id == latest.id }.isRead)
    }
}
