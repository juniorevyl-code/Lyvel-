package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.LyvelSocialRepository
import com.example.data.LyvelSocialState
import com.example.model.*
import kotlinx.coroutines.flow.StateFlow

class LyvelViewModel(
    private val repository: LyvelSocialRepository = LyvelSocialRepository()
) : ViewModel() {

    val state: StateFlow<LyvelSocialState> = repository.state

    // Post Interactions
    fun toggleLikePost(postId: String) = repository.toggleLikePost(postId)
    fun addComment(postId: String, text: String) = repository.addComment(postId, text)
    fun addCommentReply(postId: String, commentId: String, text: String) = repository.addCommentReply(postId, commentId, text)
    fun toggleSavePost(postId: String) = repository.toggleSavePost(postId)
    fun toggleRepost(postId: String) = repository.toggleRepost(postId)
    fun createPost(caption: String, mediaUrl: String, hashtags: List<String>, location: String?) =
        repository.createPost(caption, mediaUrl, hashtags, location)
    fun deletePost(postId: String) = repository.deletePost(postId)
    fun reportEntity(entityId: String, entityType: String, preview: String, reason: String) =
        repository.reportEntity(entityId, entityType, preview, reason)

    // Story Interactions
    fun viewStory(storyId: String) = repository.viewStory(storyId)
    fun createStory(mediaUrl: String, caption: String, stickers: List<String>, musicTrack: String?) =
        repository.createStory(mediaUrl, caption, stickers, musicTrack)

    // Reel Interactions
    fun toggleLikeReel(reelId: String) = repository.toggleLikeReel(reelId)
    fun toggleFollowCreator(creatorId: String) = repository.toggleFollowCreator(creatorId)
    fun createReel(thumbnailUrl: String, description: String, hashtags: List<String>, musicTitle: String) =
        repository.createReel(thumbnailUrl, description, hashtags, musicTitle)

    // Messaging Interactions
    fun sendMessage(chatId: String, text: String, mediaUrl: String? = null) =
        repository.sendMessage(chatId, text, mediaUrl)
    fun reactToMessage(chatId: String, messageId: String, emoji: String) =
        repository.reactToMessage(chatId, messageId, emoji)
    fun deleteMessage(chatId: String, messageId: String) =
        repository.deleteMessage(chatId, messageId)

    // Live Stream
    fun sendLiveComment(message: String) = repository.sendLiveComment(message)
    fun incrementLiveReactions() = repository.incrementLiveReactions()
    fun startBroadcast(title: String) = repository.startBroadcast(title)
    fun endBroadcast() = repository.endBroadcast()

    // Profile & Settings
    fun updateProfile(fullName: String, bio: String, website: String, avatarUrl: String) =
        repository.updateProfile(fullName, bio, website, avatarUrl)

    fun syncAuthenticatedUser(
        fullName: String,
        username: String,
        avatarUrl: String,
        bio: String,
        country: String
    ) = repository.syncAuthenticatedUser(fullName, username, avatarUrl, bio, country)

    // Admin Dashboard
    fun resolveReport(reportId: String) = repository.resolveReport(reportId)
    fun dismissReport(reportId: String) = repository.dismissReport(reportId)
    fun suspendUser(userId: String) = repository.suspendUser(userId)

    // Navigation & Modals State
    fun setSelectedPostComments(post: Post?) = repository.setSelectedPostComments(post)
    fun setSelectedStory(story: Story?) = repository.setSelectedStory(story)
    fun setActiveChatThread(thread: ChatThread?) = repository.setActiveChatThread(thread)
    fun setViewingUserProfile(user: User?) = repository.setViewingUserProfile(user)
    fun setSearchQuery(query: String) = repository.setSearchQuery(query)
    fun setSearchCategory(category: String) = repository.setSearchCategory(category)
    fun markNotificationAsRead(id: String) = repository.markNotificationAsRead(id)
    fun markAllNotificationsRead() = repository.markAllNotificationsRead()
}
