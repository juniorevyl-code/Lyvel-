package com.example

import com.example.data.LyvelSocialRepository
import com.example.model.PresenceUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step12LikesPresenceAndNotificationsTest {

    @Test
    fun presenceUtils_enforcesOnlineTtlAndFormatsLastSeen() {
        val now = 1_700_000_000_000L

        assertTrue(PresenceUtils.isEffectivelyOnline(true, now - 30_000L, now))
        assertTrue(PresenceUtils.isEffectivelyOnline(true, now - PresenceUtils.ONLINE_TTL_MS, now))
        assertFalse(PresenceUtils.isEffectivelyOnline(true, now - PresenceUtils.ONLINE_TTL_MS - 1L, now))
        assertFalse(PresenceUtils.isEffectivelyOnline(false, now - 1_000L, now))
        assertFalse(PresenceUtils.isEffectivelyOnline(true, 0L, now))

        assertEquals("Active now", PresenceUtils.formatLastSeen(true, now - 5_000L, now))
        assertEquals("Offline", PresenceUtils.formatLastSeen(false, 0L, now))
        assertEquals("Offline • Last seen just now", PresenceUtils.formatLastSeen(false, now - 20_000L, now))
        assertEquals("Offline • Last seen 5m ago", PresenceUtils.formatLastSeen(false, now - 5 * 60_000L, now))
        assertEquals("Offline • Last seen 3h ago", PresenceUtils.formatLastSeen(false, now - 3 * 3_600_000L, now))
        assertEquals("Offline • Last seen 2d ago", PresenceUtils.formatLastSeen(false, now - 2 * 86_400_000L, now))

        assertEquals("Online", PresenceUtils.formatChatPresence(true, now - 5_000L, now))
        assertEquals("Online", PresenceUtils.formatChatPresence(true, now - PresenceUtils.ONLINE_TTL_MS, now))
        assertEquals("Last seen 2m ago", PresenceUtils.formatChatPresence(true, now - PresenceUtils.ONLINE_TTL_MS - 1L, now))
        assertEquals("Offline", PresenceUtils.formatChatPresence(false, 0L, now))
        assertEquals("Last seen just now", PresenceUtils.formatChatPresence(false, now - 20_000L, now))
        assertEquals("Last seen 5m ago", PresenceUtils.formatChatPresence(false, now - 5 * 60_000L, now))
        assertEquals("Last seen 3h ago", PresenceUtils.formatChatPresence(false, now - 3 * 3_600_000L, now))
        assertEquals("Last seen 2d ago", PresenceUtils.formatChatPresence(false, now - 2 * 86_400_000L, now))
    }

    @Test
    fun persistentPostAndReelLikes_hydrateAndToggleBothDirections() {
        val repo = LyvelSocialRepository()
        val post = repo.createPost(
            caption = "Video lesson",
            mediaUrl = "https://res.cloudinary.com/demo/image/upload/thumb.jpg",
            hashtags = listOf("#learn"),
            location = null,
            type = "video",
            videoUrl = "https://res.cloudinary.com/demo/video/upload/lesson.mp4"
        )
        val reel = repo.createReel(
            thumbnailUrl = "https://res.cloudinary.com/demo/image/upload/thumb.jpg",
            description = "Reel lesson",
            hashtags = listOf("#learn"),
            musicTitle = "Original Audio",
            videoUrl = "https://res.cloudinary.com/demo/video/upload/lesson.mp4"
        )
        val reelId = reel.id
        val linkedReelPostId = reelId.removePrefix("reel_")

        // Hydrating from persisted likedPostIds marks both post and reel liked
        repo.applyLoadedLikedPostIds(setOf(post.id, linkedReelPostId))
        assertTrue(repo.state.value.posts.first { it.id == post.id }.isLiked)
        assertTrue(repo.state.value.reels.first { it.id == reelId }.isLiked)

        // Toggle post off then back on
        repo.toggleLikePost(post.id)
        assertFalse(repo.state.value.posts.first { it.id == post.id }.isLiked)
        repo.toggleLikePost(post.id)
        assertTrue(repo.state.value.posts.first { it.id == post.id }.isLiked)

        // Toggle reel off from hydrated liked state
        repo.toggleLikeReel(reelId)
        assertFalse(repo.state.value.reels.first { it.id == reelId }.isLiked)
        assertEquals(0, repo.state.value.reels.first { it.id == reelId }.likesCount)

        // 1st double-tap / like: likes and increments count
        repo.toggleLikeReel(reelId)
        assertTrue(repo.state.value.reels.first { it.id == reelId }.isLiked)
        assertEquals(1, repo.state.value.reels.first { it.id == reelId }.likesCount)

        // 2nd double-tap / unlike: unlikes and decrements back to 0 (never negative)
        repo.toggleLikeReel(reelId)
        assertFalse(repo.state.value.reels.first { it.id == reelId }.isLiked)
        assertEquals(0, repo.state.value.reels.first { it.id == reelId }.likesCount)
    }

    @Test
    fun persistentCommentLikes_hydrateAndToggleAcrossPostAndReel() {
        val repo = LyvelSocialRepository()
        val post = repo.createPost(
            caption = "Chemistry notes",
            mediaUrl = "https://res.cloudinary.com/demo/image/upload/chem.jpg",
            hashtags = listOf("#school"),
            location = null,
            type = "video",
            videoUrl = "https://res.cloudinary.com/demo/video/upload/chem.mp4"
        )
        val reelId = "reel_${post.id}"
        val comment = repo.addComment(post.id, "Super helpful explanation!")
        assertNotNull(comment)
        val commentId = comment!!.id

        // Hydrate comment likes from Firestore user likedComments
        repo.applyLoadedLikedCommentIds(setOf(commentId))
        assertTrue(
            repo.state.value.posts.first { it.id == post.id }.comments.first { it.id == commentId }.isLiked
        )

        // Toggle off
        repo.toggleLikeComment(post.id, commentId)
        assertFalse(
            repo.state.value.posts.first { it.id == post.id }.comments.first { it.id == commentId }.isLiked
        )
        assertEquals(
            0,
            repo.state.value.posts.first { it.id == post.id }.comments.first { it.id == commentId }.likesCount
        )

        // Toggle back on via reel id
        repo.toggleLikeComment(reelId, commentId)
        assertTrue(
            repo.state.value.posts.first { it.id == post.id }.comments.first { it.id == commentId }.isLiked
        )
        assertEquals(
            1,
            repo.state.value.posts.first { it.id == post.id }.comments.first { it.id == commentId }.likesCount
        )
    }

    @Test
    fun shortVideoDoubleTapLike_likesOnceAndDoesNotUnlikeWhenAlreadyLiked() {
        val repo = LyvelSocialRepository()
        val reel = repo.createReel(
            thumbnailUrl = "https://res.cloudinary.com/demo/image/upload/thumb.jpg",
            description = "Double tap short video",
            hashtags = listOf("#shorts"),
            musicTitle = "Original Audio",
            videoUrl = "https://res.cloudinary.com/demo/video/upload/short.mp4"
        )
        assertFalse(repo.state.value.reels.first { it.id == reel.id }.isLiked)
        assertEquals(0, repo.state.value.reels.first { it.id == reel.id }.likesCount)

        // 1st double-tap: likes and increments count by 1
        repo.likeReelOnly(reel.id)
        assertTrue(repo.state.value.reels.first { it.id == reel.id }.isLiked)
        assertEquals(1, repo.state.value.reels.first { it.id == reel.id }.likesCount)

        // 2nd double-tap: stays liked and count does NOT unlike or double-increment
        repo.likeReelOnly(reel.id)
        assertTrue(repo.state.value.reels.first { it.id == reel.id }.isLiked)
        assertEquals(1, repo.state.value.reels.first { it.id == reel.id }.likesCount)

        // Side heart button still toggles off when tapped directly
        repo.toggleLikeReel(reel.id)
        assertFalse(repo.state.value.reels.first { it.id == reel.id }.isLiked)
        assertEquals(0, repo.state.value.reels.first { it.id == reel.id }.likesCount)
    }
}
