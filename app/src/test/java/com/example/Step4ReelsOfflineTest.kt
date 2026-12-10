package com.example

import com.example.data.LyvelSocialRepository
import com.example.media.OfflineSavedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Step4ReelsOfflineTest {

    @Test
    fun reelInteractions_likeRepostShareCommentReplyAndViews_updateState() {
        val repo = LyvelSocialRepository()
        val reel = repo.createReel(
            thumbnailUrl = "https://example.com/thumb.jpg",
            description = "Quick coding tip in Kotlin",
            hashtags = listOf("#tech", "#kotlin"),
            musicTitle = "Focus Beats",
            videoUrl = "https://example.com/reel.mp4",
            learnCategory = "tech"
        )

        // Like & Unlike
        repo.toggleLikeReel(reel.id)
        assertTrue(repo.state.value.reels.first { it.id == reel.id }.isLiked)
        assertEquals(1, repo.state.value.reels.first { it.id == reel.id }.likesCount)

        // Repost
        repo.toggleRepostReel(reel.id)
        assertTrue(repo.state.value.reels.first { it.id == reel.id }.isReposted)
        assertEquals(1, repo.state.value.reels.first { it.id == reel.id }.repostsCount)

        // Share
        repo.shareReel(reel.id)
        assertEquals(1, repo.state.value.reels.first { it.id == reel.id }.sharesCount)

        // Views counted once per session
        repo.recordReelView(reel.id)
        repo.recordReelView(reel.id)
        assertEquals(1, repo.state.value.reels.first { it.id == reel.id }.viewsCount)

        // Comments & replies + selectedReelComments sheet sync
        repo.setSelectedReelComments(repo.state.value.reels.first { it.id == reel.id })
        val comment = repo.addReelComment(reel.id, "Super helpful!")
        assertNotNull(comment)
        assertEquals(1, repo.state.value.reels.first { it.id == reel.id }.commentsCount)
        assertEquals(1, repo.state.value.selectedReelComments?.comments?.size)

        val reply = repo.addReelCommentReply(reel.id, comment!!.id, "Thank you!")
        assertNotNull(reply)
        assertEquals(1, repo.state.value.selectedReelComments?.comments?.first()?.replies?.size)
    }

    @Test
    fun offlineSavedItems_hydratePostsAndReels_withLocalPlaybackPaths() {
        val repo = LyvelSocialRepository()
        val tempVideo = File.createTempFile("lyvel_test_reel", ".mp4").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
            deleteOnExit()
        }
        val tempThumb = File.createTempFile("lyvel_test_thumb", ".jpg").apply {
            writeBytes(byteArrayOf(5, 6, 7, 8))
            deleteOnExit()
        }

        val savedReelItem = OfflineSavedItem(
            id = "reel_offline_1",
            itemType = "REEL",
            authorId = "creator_1",
            authorName = "asha_tech",
            authorAvatar = "https://example.com/avatar.jpg",
            caption = "Offline farming irrigation guide",
            hashtags = listOf("#farming"),
            remoteMediaUrl = "https://example.com/remote_thumb.jpg",
            remoteVideoUrl = "https://example.com/remote_video.mp4",
            localMediaPath = tempThumb.absolutePath,
            localVideoPath = tempVideo.absolutePath,
            learnCategory = "farming",
            likesCount = 12,
            commentsCount = 3
        )
        val savedPostItem = OfflineSavedItem(
            id = "post_offline_1",
            itemType = "POST",
            authorId = "creator_2",
            authorName = "kenya_biz",
            authorAvatar = "https://example.com/avatar2.jpg",
            caption = "Market pricing checklist",
            hashtags = listOf("#business"),
            remoteMediaUrl = "https://example.com/post_remote.jpg",
            localMediaPath = tempThumb.absolutePath,
            learnCategory = "business"
        )

        repo.updateDeviceOnlineState(false)
        repo.applyLoadedOfflineSaves(listOf(savedReelItem, savedPostItem))

        val hydratedReel = repo.state.value.reels.firstOrNull { it.id == "reel_offline_1" }
        assertNotNull(hydratedReel)
        assertTrue(hydratedReel!!.isSaved)
        assertTrue(hydratedReel.isOfflineReady())
        assertTrue(hydratedReel.playableVideoSource()!!.startsWith("file:"))
        assertTrue(hydratedReel.displayThumbnailSource().startsWith("file:"))

        val hydratedPost = repo.state.value.posts.firstOrNull { it.id == "post_offline_1" }
        assertNotNull(hydratedPost)
        assertTrue(hydratedPost!!.isSaved)
        assertTrue(hydratedPost.displayMediaSource().startsWith("file:"))
        assertEquals(2, repo.state.value.offlineSavedItems.size)
    }

    @Test
    fun under18SafeFilter_blocksAgeRestrictedReels() {
        val repo = LyvelSocialRepository()
        val adultReel = repo.createReel(
            thumbnailUrl = "https://example.com/1.jpg",
            description = "Nightclub vlog",
            hashtags = listOf("#nightlife"),
            musicTitle = "Club Mix",
            isAgeRestricted = true
        )
        val schoolReel = repo.createReel(
            thumbnailUrl = "https://example.com/2.jpg",
            description = "Algebra tricks",
            hashtags = listOf("#school"),
            musicTitle = "Study Lo-Fi",
            learnCategory = "school"
        )

        assertTrue(repo.isSafeForCurrentUser(adultReel))
        assertTrue(repo.isSafeForCurrentUser(schoolReel))

        repo.syncAuthenticatedUser(
            fullName = "Student",
            username = "student_ke",
            avatarUrl = "",
            bio = "",
            country = "Kenya",
            userId = "u18_1",
            isUnder18 = true
        )

        assertFalse(repo.isSafeForCurrentUser(adultReel))
        assertTrue(repo.isSafeForCurrentUser(schoolReel))
    }
}
