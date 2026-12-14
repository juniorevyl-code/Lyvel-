package com.example

import com.example.data.LyvelDemoSeeder
import com.example.data.LyvelSocialRepository
import com.example.model.Post
import com.example.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Step16UptodownCleanDataTest {

    @Test
    fun creatorsContainOnlyCleanApprovedAccountsAndNoTestUsers() {
        val creators = LyvelDemoSeeder.initialCreators
        val usernames = creators.map { it.username }.toSet()

        assertEquals(
            setOf("lyvel_official", "lyveloficialdeveloper", "aleckamani", "juniorevyl"),
            usernames
        )
        assertFalse(creators.any { it.username.contains("test", ignoreCase = true) })
        assertFalse(creators.any { it.fullName.contains("test", ignoreCase = true) })
        assertFalse(creators.any { it.fullName.contains("unknown", ignoreCase = true) })

        val alex = creators.first { it.username == "aleckamani" }
        assertEquals("Alex Amani", alex.fullName)
    }

    @Test
    fun developerAccountHasNonEmptyBioThreePostsAndLyvelLogo() {
        val dev = LyvelDemoSeeder.developerUser
        assertEquals("Kenya • On Lyvel - Welcome to LYVEL", dev.bio)
        assertEquals(3, dev.postsCount)
        assertEquals(LyvelDemoSeeder.LYVEL_LOGO_URI, dev.avatarUrl)

        val devPosts = LyvelDemoSeeder.demoPosts.filter { it.authorId == "lyveloficialdeveloper" }
        assertEquals(3, devPosts.size)
        assertTrue(devPosts.all { it.avatarOrEmptyNotBlank() })
    }

    private fun Post.avatarOrEmptyNotBlank(): Boolean = authorAvatar.isNotBlank() && authorName.isNotBlank()

    @Test
    fun officialAccountHasThreeOriginalWatermarkFreePosts() {
        val officialPosts = LyvelDemoSeeder.demoPosts.filter { it.authorId == "lyvel_official" }
        assertEquals(3, officialPosts.size)
        assertEquals(1, officialPosts.count { it.type == "video" })
        assertEquals(2, officialPosts.count { it.type == "image" })

        officialPosts.forEach { post ->
            assertFalse(LyvelDemoSeeder.isForbiddenPost(post))
            val combined = (
                post.caption + " " +
                    post.authorName + " " +
                    post.mediaUrl + " " +
                    (post.videoUrl ?: "") + " " +
                    post.hashtags.joinToString(" ") + " " +
                    (post.location ?: "")
                ).lowercase()
            assertFalse(combined.contains("test"))
            assertFalse(combined.contains("realbazzy"))
            assertFalse(combined.contains("saloon"))
            assertFalse(combined.contains("tiktok"))
            assertFalse(combined.contains("watermark"))
            assertFalse(combined.contains("unknown"))
        }
    }

    @Test
    fun searchingForTestReturnsZeroMatchingUsersAndPosts() {
        val repo = LyvelSocialRepository()
        val state = repo.state.value

        val matchingUsers = state.creators.filter {
            it.username.contains("test", ignoreCase = true) ||
                it.fullName.contains("test", ignoreCase = true) ||
                it.bio.contains("test", ignoreCase = true)
        }
        assertTrue(matchingUsers.isEmpty())

        val matchingSeedPosts = LyvelDemoSeeder.demoPosts.filter {
            it.caption.contains("test", ignoreCase = true) ||
                it.authorName.contains("test", ignoreCase = true) ||
                it.hashtags.any { tag -> tag.contains("test", ignoreCase = true) } ||
                (it.location?.contains("test", ignoreCase = true) == true)
        }
        assertTrue(matchingSeedPosts.isEmpty())
    }

    @Test
    fun forbiddenFiltersCatchTestlyvelAndWatermarkedVideo() {
        val testUser = User(
            id = "testlyvel",
            username = "testlyvel",
            fullName = "Test User",
            avatarUrl = "",
            bio = "",
            website = "",
            followersCount = 0,
            followingCount = 0,
            postsCount = 0
        )
        assertTrue(LyvelDemoSeeder.isForbiddenUser(testUser))

        val watermarkedPost = Post(
            id = "bad_video",
            authorId = "realbazzy_01",
            authorName = "@realbazzy_01",
            authorAvatar = "",
            type = "video",
            mediaUrl = "https://example.com/thumb.jpg",
            videoUrl = "https://example.com/tiktok_saloon_always.mp4",
            caption = "SALOON ALWAYS"
        )
        assertTrue(LyvelDemoSeeder.isForbiddenPost(watermarkedPost))
    }
}
