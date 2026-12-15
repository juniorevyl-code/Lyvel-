package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LyvelSocialRepository
import com.example.data.LyvelSocialState
import com.example.model.*
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class LyvelViewModel(
    private val repository: LyvelSocialRepository = LyvelSocialRepository()
) : ViewModel() {

    val state: StateFlow<LyvelSocialState> = repository.state

    fun startRealtimeSync() {
        repository.startRealtimeSync(viewModelScope)
    }

    fun startConnectivityMonitoring() {
        repository.startConnectivityMonitoring(viewModelScope)
    }

    fun refreshFromServer() {
        viewModelScope.launch {
            repository.refreshFromServer()
        }
    }

    // Post Interactions
    fun toggleLikePost(postId: String) = repository.toggleLikePost(postId)
    fun toggleLikeComment(postId: String, commentId: String) = repository.toggleLikeComment(postId, commentId)
    fun recordPostView(postId: String) = repository.recordPostView(postId)
    fun addComment(postId: String, text: String) = repository.addComment(postId, text)
    fun addCommentReply(postId: String, commentId: String, text: String) = repository.addCommentReply(postId, commentId, text)
    fun toggleSavePost(postId: String) = repository.toggleSavePost(postId)
    fun toggleRepost(postId: String) = repository.toggleRepost(postId)
    fun sharePost(postId: String) = repository.sharePost(postId)
    fun createPost(
        caption: String,
        mediaUrl: String,
        hashtags: List<String>,
        location: String?,
        type: String = "image",
        videoUrl: String? = null,
        learnCategory: String? = null,
        isAgeRestricted: Boolean = false,
        fontPreset: String? = null,
        textBackgroundPreset: String? = null
    ) = repository.createPost(
        caption = caption,
        mediaUrl = mediaUrl,
        hashtags = hashtags,
        location = location,
        type = type,
        videoUrl = videoUrl,
        learnCategory = learnCategory,
        isAgeRestricted = isAgeRestricted,
        fontPreset = fontPreset,
        textBackgroundPreset = textBackgroundPreset
    )

    suspend fun publishMediaPost(
        context: Context,
        mediaUriString: String,
        isVideo: Boolean,
        caption: String,
        hashtags: List<String>,
        location: String?,
        alsoAddReel: Boolean = false,
        learnCategory: String? = null,
        isAgeRestricted: Boolean = false,
        photoRotationDegrees: Int = 0,
        photoCropRatio: Float? = null,
        videoTrimStartMs: Long = 0L,
        videoTrimEndMs: Long? = null,
        fontPreset: String? = null,
        textBackgroundPreset: String? = null
    ): Result<Post> = repository.publishMediaPost(
        context = context,
        mediaUriString = mediaUriString,
        isVideo = isVideo,
        caption = caption,
        hashtags = hashtags,
        location = location,
        alsoAddReel = alsoAddReel,
        learnCategory = learnCategory,
        isAgeRestricted = isAgeRestricted,
        photoRotationDegrees = photoRotationDegrees,
        photoCropRatio = photoCropRatio,
        videoTrimStartMs = videoTrimStartMs,
        videoTrimEndMs = videoTrimEndMs,
        fontPreset = fontPreset,
        textBackgroundPreset = textBackgroundPreset
    )

    fun clearUploadError() = repository.clearUploadError()
    fun loadPendingUploads(context: Context) = repository.loadPendingUploads(context)
    suspend fun retryPendingUpload(context: Context, uploadId: String): Result<Unit> =
        repository.retryPendingUpload(context, uploadId)
    fun retryAllPendingUploads(context: Context) = repository.retryAllPendingUploads(context)
    fun dismissPendingUpload(context: Context, uploadId: String) =
        repository.dismissPendingUpload(context, uploadId)
    fun editPost(
        postId: String,
        caption: String,
        hashtags: List<String>,
        location: String?,
        fontPreset: String? = null,
        textBackgroundPreset: String? = null,
        learnCategory: String? = null,
        updateLearnCategory: Boolean = false
    ) = repository.editPost(
        postId = postId,
        caption = caption,
        hashtags = hashtags,
        location = location,
        fontPreset = fontPreset,
        textBackgroundPreset = textBackgroundPreset,
        learnCategory = learnCategory,
        updateLearnCategory = updateLearnCategory
    )
    fun deletePost(postId: String) = repository.deletePost(postId)
    fun reportEntity(
        entityId: String,
        entityType: String,
        preview: String,
        reason: String,
        targetUserId: String? = null,
        chatId: String? = null
    ) = repository.reportEntity(
        entityId = entityId,
        entityType = entityType,
        preview = preview,
        reason = reason,
        targetUserId = targetUserId,
        chatId = chatId
    )

    // Story & Privacy Interactions
    fun loadPrivacyPreferences(context: Context) = repository.loadPrivacyPreferences(context)
    fun loadProfilePreferences(context: Context) = repository.loadProfilePreferences(context)
    fun setGhostMode(context: Context? = null, enabled: Boolean) = repository.setGhostMode(context, enabled)
    fun setPrivateAccount(context: Context? = null, isPrivate: Boolean) = repository.setPrivateAccount(context, isPrivate)
    fun pruneExpiredStories() = repository.pruneExpiredStories()
    fun viewStory(storyId: String) = repository.viewStory(storyId)
    fun toggleLikeStory(storyId: String) = repository.toggleLikeStory(storyId)
    fun replyToStory(storyId: String, replyText: String) = repository.replyToStory(storyId, replyText)
    fun createStory(
        mediaUrl: String,
        caption: String,
        stickers: List<String>,
        musicTrack: String?,
        mediaType: String = "image",
        videoUrl: String? = null
    ) = repository.createStory(mediaUrl, caption, stickers, musicTrack, mediaType, videoUrl)

    suspend fun publishStory(
        context: Context,
        mediaUriString: String,
        isVideo: Boolean,
        caption: String,
        stickers: List<String>,
        musicTrack: String?,
        photoRotationDegrees: Int = 0,
        photoCropRatio: Float? = null,
        videoTrimStartMs: Long = 0L,
        videoTrimEndMs: Long? = null
    ): Result<Story> = repository.publishStory(
        context = context,
        mediaUriString = mediaUriString,
        isVideo = isVideo,
        caption = caption,
        stickers = stickers,
        musicTrack = musicTrack,
        photoRotationDegrees = photoRotationDegrees,
        photoCropRatio = photoCropRatio,
        videoTrimStartMs = videoTrimStartMs,
        videoTrimEndMs = videoTrimEndMs
    )

    // Reel & Offline Save Interactions
    fun loadOfflineSaves(context: Context) = repository.loadOfflineSaves(context)
    fun toggleSavePostOffline(context: Context, post: Post) = repository.toggleSavePostOffline(context, post)
    fun toggleSaveReelOffline(context: Context, reel: Reel) = repository.toggleSaveReelOffline(context, reel)
    fun toggleLikeReel(reelId: String) = repository.toggleLikeReel(reelId)
    fun likeReelOnly(reelId: String) = repository.likeReelOnly(reelId)
    fun toggleRepostReel(reelId: String) = repository.toggleRepostReel(reelId)
    fun shareReel(reelId: String) = repository.shareReel(reelId)
    fun recordReelView(reelId: String) = repository.recordReelView(reelId)
    fun addReelComment(reelId: String, text: String) = repository.addReelComment(reelId, text)
    fun addReelCommentReply(reelId: String, commentId: String, text: String) =
        repository.addReelCommentReply(reelId, commentId, text)
    fun toggleFollowCreator(creatorId: String) = repository.toggleFollowCreator(creatorId)
    fun createReel(
        thumbnailUrl: String,
        description: String,
        hashtags: List<String>,
        musicTitle: String,
        videoUrl: String? = null,
        learnCategory: String? = null,
        isAgeRestricted: Boolean = false
    ) = repository.createReel(thumbnailUrl, description, hashtags, musicTitle, videoUrl, learnCategory, isAgeRestricted)

    // Messaging & Read/Unread Interactions
    suspend fun sendMediaMessage(
        context: Context,
        chatId: String,
        mediaUriString: String,
        isVideo: Boolean
    ): Result<Unit> = repository.sendMediaMessage(context, chatId, mediaUriString, isVideo)

    suspend fun sendVoiceNoteMessage(
        context: Context,
        chatId: String,
        audioFilePath: String
    ): Result<Unit> = repository.sendVoiceNoteMessage(context, chatId, audioFilePath)

    fun sendMessage(chatId: String, text: String, mediaUrl: String? = null) =
        repository.sendMessage(chatId, text, mediaUrl)
    fun markChatAsRead(chatId: String) = repository.markChatAsRead(chatId)
    fun markChatAsUnread(chatId: String) = repository.markChatAsUnread(chatId)
    fun markMessageRead(chatId: String, messageId: String, isRead: Boolean) =
        repository.markMessageRead(chatId, messageId, isRead)
    fun markAllChatsRead() = repository.markAllChatsRead()
    fun reactToMessage(chatId: String, messageId: String, emoji: String) =
        repository.reactToMessage(chatId, messageId, emoji)
    fun deleteMessage(chatId: String, messageId: String, forEveryone: Boolean = false) =
        repository.deleteMessage(chatId, messageId, forEveryone)
    fun deleteChatThread(chatId: String) = repository.deleteChatThread(chatId)
    fun retryMessage(chatId: String, messageId: String) =
        repository.retryMessage(chatId, messageId)
    fun toggleMuteChat(chatId: String) = repository.toggleMuteChat(chatId)
    fun openChatFromNotification(chatId: String, senderId: String?, senderName: String?) =
        repository.openChatFromNotification(chatId, senderId, senderName)
    fun updateNotificationsEnabled(enabled: Boolean) =
        repository.updateNotificationsEnabled(enabled)
    fun blockUser(userId: String) = repository.blockUser(userId)
    fun unblockUser(userId: String) = repository.unblockUser(userId)

    // Live Stream
    fun joinLiveSession(sessionId: String) = repository.joinLiveSession(sessionId)
    fun leaveLiveSession(sessionId: String) = repository.leaveLiveSession(sessionId)
    fun sendLiveComment(message: String) = repository.sendLiveComment(message)
    fun incrementLiveReactions() = repository.incrementLiveReactions()
    fun startBroadcast(
        title: String,
        description: String = "",
        overlayText: String = "",
        fontPreset: String = "MODERN"
    ) = repository.startBroadcast(title, description, overlayText, fontPreset)
    fun updateBroadcastDetails(
        title: String,
        description: String,
        overlayText: String,
        fontPreset: String
    ) = repository.updateBroadcastDetails(title, description, overlayText, fontPreset)
    fun endBroadcast() = repository.endBroadcast()

    // Profile & Settings
    fun updateProfile(fullName: String, bio: String, website: String, avatarUrl: String) =
        repository.updateProfile(fullName, bio, website, avatarUrl)

    fun setPresenceOnline(online: Boolean) = repository.setPresenceOnline(online)

    fun syncAuthenticatedUser(
        fullName: String,
        username: String,
        avatarUrl: String,
        bio: String,
        country: String,
        userId: String = "",
        isDeveloper: Boolean = false,
        birthYear: Int = 2000,
        gender: String = "Prefer not to say",
        isUnder18: Boolean = false,
        isAdmin: Boolean = false
    ) = repository.syncAuthenticatedUser(
        fullName = fullName,
        username = username,
        avatarUrl = avatarUrl,
        bio = bio,
        country = country,
        userId = userId,
        isDeveloper = isDeveloper,
        birthYear = birthYear,
        gender = gender,
        isUnder18 = isUnder18,
        isAdmin = isAdmin
    )

    // Admin Dashboard
    fun refreshAdminMetrics() = repository.refreshAdminMetrics()
    fun resolveReport(reportId: String) = repository.resolveReport(reportId)
    fun dismissReport(reportId: String) = repository.dismissReport(reportId)
    fun suspendUser(userId: String) = repository.suspendUser(userId)
    fun unsuspendUser(userId: String) = repository.unsuspendUser(userId)
    fun suspendPost(postId: String) = repository.suspendPost(postId)

    // Navigation & Modals State
    fun setSelectedPostComments(post: Post?) = repository.setSelectedPostComments(post)
    fun setSelectedReelComments(reel: Reel?) = repository.setSelectedReelComments(reel)
    fun setSelectedPostDetail(post: Post?) = repository.setSelectedPostDetail(post)
    fun setSelectedStory(story: Story?) = repository.setSelectedStory(story)
    fun setActiveChatThread(thread: ChatThread?) = repository.setActiveChatThread(thread)
    fun openChatWithUser(user: UserSummary): ChatThread = repository.getOrCreateChatWithUser(user)
    fun setViewingUserProfile(user: User?) = repository.setViewingUserProfile(user)
    fun loadFollowList(targetUserId: String, showFollowers: Boolean) =
        repository.loadFollowList(targetUserId, showFollowers)
    fun refreshCreatorsFollowStatsAsync() = repository.refreshCreatorsFollowStatsAsync()
    suspend fun loadUserProfileById(userId: String): User? = repository.loadUserProfileById(userId)
    fun setSearchQuery(query: String) = repository.setSearchQuery(query)
    fun setSearchCategory(category: String) = repository.setSearchCategory(category)
    fun setHomeFeedMode(mode: HomeFeedMode) = repository.setHomeFeedMode(mode)
    fun setLearnTopic(topic: LearnTopic) = repository.setLearnTopic(topic)
    fun setLearnSubTab(subTab: LearnSubTab) = repository.setLearnSubTab(subTab)
    fun toggleLessonCompleted(lessonId: String) = repository.toggleLessonCompleted(lessonId)
    fun recordQuizScore(quizId: String, score: Int, total: Int) = repository.recordQuizScore(quizId, score, total)
    fun toggleJoinStudyGroup(groupId: String) = repository.toggleJoinStudyGroup(groupId)
    fun createStudyGroup(
        name: String,
        schoolName: String,
        subjectKey: String,
        level: String,
        description: String
    ): StudyGroup? = repository.createStudyGroup(name, schoolName, subjectKey, level, description)
    fun openStudyGroup(group: StudyGroup?) = repository.openStudyGroup(group)
    fun sendStudyGroupMessage(groupId: String, text: String) = repository.sendStudyGroupMessage(groupId, text)
    fun isSafeForCurrentUser(post: Post): Boolean = repository.isSafeForCurrentUser(post)
    fun isSafeForCurrentUser(reel: Reel): Boolean = repository.isSafeForCurrentUser(reel)
    fun markNotificationAsRead(id: String) = repository.markNotificationAsRead(id)
    fun markAllNotificationsRead() = repository.markAllNotificationsRead()
}
