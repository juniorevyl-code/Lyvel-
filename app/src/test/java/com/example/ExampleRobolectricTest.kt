package com.example

import com.example.data.LyvelSocialRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
