package com.example.data

import com.example.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class LyvelSocialState(
    val currentUser: User = SampleData.currentUser,
    val creators: List<User> = SampleData.creators,
    val stories: List<Story> = SampleData.stories,
    val posts: List<Post> = SampleData.posts,
    val reels: List<Reel> = SampleData.reels,
    val chatThreads: List<ChatThread> = SampleData.chatThreads,
    val messagesByChatId: Map<String, List<DirectMessage>> = SampleData.initialMessages,
    val notifications: List<NotificationItem> = SampleData.notifications,
    val activeLiveStream: LiveStreamSession? = SampleData.activeLiveStream,
    val reports: List<ReportItem> = SampleData.initialReports,
    val selectedPostComments: Post? = null,
    val selectedStory: Story? = null,
    val activeChatThread: ChatThread? = null,
    val viewingUserProfile: User? = null,
    val isLiveStreamingHost: Boolean = false,
    val searchQuery: String = "",
    val searchCategory: String = "All"
)

class LyvelSocialRepository {
    private val _state = MutableStateFlow(LyvelSocialState())
    val state: StateFlow<LyvelSocialState> = _state.asStateFlow()

    // --- Post Operations ---

    fun toggleLikePost(postId: String) {
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) {
                    val newLiked = !post.isLiked
                    val newCount = if (newLiked) post.likesCount + 1 else maxOf(0, post.likesCount - 1)
                    post.copy(isLiked = newLiked, likesCount = newCount)
                } else post
            }
            current.copy(posts = updatedPosts)
        }
    }

    fun addComment(postId: String, text: String): Comment? {
        if (text.isBlank()) return null
        val currentMe = _state.value.currentUser
        val newComment = Comment(
            id = "c_${UUID.randomUUID()}",
            postId = postId,
            authorId = currentMe.id,
            authorName = currentMe.username,
            authorAvatar = currentMe.avatarUrl,
            text = text.trim()
        )
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) {
                    post.copy(
                        comments = listOf(newComment) + post.comments,
                        commentsCount = post.commentsCount + 1
                    )
                } else post
            }
            val updatedSelected = if (current.selectedPostComments?.id == postId) {
                updatedPosts.firstOrNull { it.id == postId }
            } else current.selectedPostComments
            current.copy(posts = updatedPosts, selectedPostComments = updatedSelected)
        }
        return newComment
    }

    fun addCommentReply(postId: String, commentId: String, text: String): CommentReply? {
        if (text.isBlank()) return null
        val currentMe = _state.value.currentUser
        val newReply = CommentReply(
            id = "r_${UUID.randomUUID()}",
            commentId = commentId,
            authorId = currentMe.id,
            authorName = currentMe.username,
            authorAvatar = currentMe.avatarUrl,
            text = text.trim()
        )
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) {
                    val updatedComments = post.comments.map { comment ->
                        if (comment.id == commentId) {
                            comment.copy(replies = comment.replies + newReply)
                        } else comment
                    }
                    post.copy(comments = updatedComments)
                } else post
            }
            val updatedSelected = if (current.selectedPostComments?.id == postId) {
                updatedPosts.firstOrNull { it.id == postId }
            } else current.selectedPostComments
            current.copy(posts = updatedPosts, selectedPostComments = updatedSelected)
        }
        return newReply
    }

    fun toggleSavePost(postId: String) {
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) {
                    post.copy(isSaved = !post.isSaved)
                } else post
            }
            val post = updatedPosts.firstOrNull { it.id == postId }
            val newSavedSet = if (post?.isSaved == true) {
                current.currentUser.savedPostIds + postId
            } else {
                current.currentUser.savedPostIds - postId
            }
            current.copy(
                posts = updatedPosts,
                currentUser = current.currentUser.copy(savedPostIds = newSavedSet)
            )
        }
    }

    fun toggleRepost(postId: String) {
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) {
                    val newReposted = !post.isReposted
                    val newCount = if (newReposted) post.repostsCount + 1 else maxOf(0, post.repostsCount - 1)
                    post.copy(isReposted = newReposted, repostsCount = newCount)
                } else post
            }
            current.copy(posts = updatedPosts)
        }
    }

    fun createPost(
        caption: String,
        mediaUrl: String,
        hashtags: List<String> = emptyList(),
        location: String? = null
    ): Post {
        val me = _state.value.currentUser
        val newPost = Post(
            id = "post_${UUID.randomUUID()}",
            authorId = me.id,
            authorName = me.username,
            authorAvatar = me.avatarUrl,
            isAuthorVerified = me.isVerified,
            mediaUrl = mediaUrl,
            caption = caption,
            hashtags = hashtags,
            location = location,
            createdAt = System.currentTimeMillis()
        )
        _state.update { current ->
            current.copy(
                posts = listOf(newPost) + current.posts,
                currentUser = current.currentUser.copy(postsCount = current.currentUser.postsCount + 1)
            )
        }
        return newPost
    }

    fun deletePost(postId: String) {
        _state.update { current ->
            current.copy(
                posts = current.posts.filterNot { it.id == postId },
                currentUser = current.currentUser.copy(postsCount = maxOf(0, current.currentUser.postsCount - 1))
            )
        }
    }

    fun reportEntity(entityId: String, entityType: String, preview: String, reason: String) {
        val me = _state.value.currentUser
        val newReport = ReportItem(
            id = "rep_${UUID.randomUUID()}",
            entityId = entityId,
            entityType = entityType,
            entityPreview = preview,
            reportedByUserId = me.id,
            reportedByUserName = me.username,
            reason = reason,
            timestamp = System.currentTimeMillis(),
            status = ReportStatus.PENDING
        )
        _state.update { current ->
            current.copy(reports = listOf(newReport) + current.reports)
        }
    }

    // --- Story Operations ---

    fun viewStory(storyId: String) {
        _state.update { current ->
            val updatedStories = current.stories.map { story ->
                if (story.id == storyId && !story.isViewed) {
                    story.copy(isViewed = true, viewsCount = story.viewsCount + 1)
                } else story
            }
            current.copy(stories = updatedStories)
        }
    }

    fun createStory(
        mediaUrl: String,
        caption: String = "",
        stickers: List<String> = emptyList(),
        musicTrack: String? = null
    ): Story {
        val me = _state.value.currentUser
        val newStory = Story(
            id = "story_${UUID.randomUUID()}",
            authorId = me.id,
            authorName = me.username,
            authorAvatar = me.avatarUrl,
            isAuthorVerified = me.isVerified,
            mediaUrl = mediaUrl,
            caption = caption,
            stickers = stickers,
            musicTrack = musicTrack,
            viewsCount = 1,
            isViewed = false
        )
        _state.update { current ->
            current.copy(stories = listOf(newStory) + current.stories)
        }
        return newStory
    }

    // --- Reel Operations ---

    fun toggleLikeReel(reelId: String) {
        _state.update { current ->
            val updatedReels = current.reels.map { reel ->
                if (reel.id == reelId) {
                    val newLiked = !reel.isLiked
                    val newCount = if (newLiked) reel.likesCount + 1 else maxOf(0, reel.likesCount - 1)
                    reel.copy(isLiked = newLiked, likesCount = newCount)
                } else reel
            }
            current.copy(reels = updatedReels)
        }
    }

    fun toggleFollowCreator(creatorId: String) {
        _state.update { current ->
            val updatedCreators = current.creators.map { creator ->
                if (creator.id == creatorId) {
                    val newFollowing = !creator.isFollowing
                    val newFollowers = if (newFollowing) creator.followersCount + 1 else maxOf(0, creator.followersCount - 1)
                    creator.copy(isFollowing = newFollowing, followersCount = newFollowers)
                } else creator
            }
            val isTargetFollowing = updatedCreators.firstOrNull { it.id == creatorId }?.isFollowing ?: false
            val updatedReels = current.reels.map { reel ->
                if (reel.creatorId == creatorId) {
                    reel.copy(isFollowing = isTargetFollowing)
                } else reel
            }
            val myNewFollowingCount = if (isTargetFollowing) {
                current.currentUser.followingCount + 1
            } else {
                maxOf(0, current.currentUser.followingCount - 1)
            }
            current.copy(
                creators = updatedCreators,
                reels = updatedReels,
                currentUser = current.currentUser.copy(followingCount = myNewFollowingCount)
            )
        }
    }

    fun createReel(
        thumbnailUrl: String,
        description: String,
        hashtags: List<String>,
        musicTitle: String
    ): Reel {
        val me = _state.value.currentUser
        val newReel = Reel(
            id = "reel_${UUID.randomUUID()}",
            creatorId = me.id,
            creatorName = me.username,
            creatorAvatar = me.avatarUrl,
            isCreatorVerified = me.isVerified,
            videoThumbnailUrl = thumbnailUrl,
            description = description,
            hashtags = hashtags,
            musicTitle = musicTitle,
            likesCount = 0,
            viewsCount = 1
        )
        _state.update { current ->
            current.copy(reels = listOf(newReel) + current.reels)
        }
        return newReel
    }

    // --- Direct Messaging Operations ---

    fun sendMessage(chatId: String, text: String, mediaUrl: String? = null) {
        if (text.isBlank() && mediaUrl == null) return
        val me = _state.value.currentUser
        val newMsg = DirectMessage(
            id = "msg_${UUID.randomUUID()}",
            chatId = chatId,
            senderId = me.id,
            senderName = me.username,
            text = text,
            mediaUrl = mediaUrl,
            timestamp = System.currentTimeMillis()
        )
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: emptyList()
            val updatedMap = current.messagesByChatId + (chatId to (existing + newMsg))
            val updatedThreads = current.chatThreads.map { thread ->
                if (thread.id == chatId) {
                    thread.copy(
                        lastMessage = if (text.isNotBlank()) text else "📷 Shared media",
                        lastTimestamp = System.currentTimeMillis()
                    )
                } else thread
            }
            current.copy(
                messagesByChatId = updatedMap,
                chatThreads = updatedThreads
            )
        }
    }

    fun reactToMessage(chatId: String, messageId: String, emoji: String) {
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: return@update current
            val updated = existing.map { msg ->
                if (msg.id == messageId) {
                    val newEmoji = if (msg.reactionEmoji == emoji) null else emoji
                    msg.copy(reactionEmoji = newEmoji)
                } else msg
            }
            current.copy(messagesByChatId = current.messagesByChatId + (chatId to updated))
        }
    }

    fun deleteMessage(chatId: String, messageId: String) {
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: return@update current
            val updated = existing.filterNot { it.id == messageId }
            current.copy(messagesByChatId = current.messagesByChatId + (chatId to updated))
        }
    }

    // --- Live Stream Operations ---

    fun sendLiveComment(message: String) {
        if (message.isBlank()) return
        val me = _state.value.currentUser
        val newComment = LiveComment(
            id = "lc_${UUID.randomUUID()}",
            sender = me.toSummary(),
            message = message.trim(),
            timestamp = System.currentTimeMillis()
        )
        _state.update { current ->
            val active = current.activeLiveStream ?: return@update current
            current.copy(
                activeLiveStream = active.copy(
                    comments = active.comments + newComment,
                    viewersCount = active.viewersCount + 1
                )
            )
        }
    }

    fun incrementLiveReactions() {
        _state.update { current ->
            val active = current.activeLiveStream ?: return@update current
            current.copy(activeLiveStream = active.copy(viewersCount = active.viewersCount + 2))
        }
    }

    fun startBroadcast(title: String) {
        val me = _state.value.currentUser
        val newSession = LiveStreamSession(
            id = "live_user_${UUID.randomUUID()}",
            host = me.toSummary(),
            title = title.ifBlank { "Live with ${me.fullName} ✨" },
            viewersCount = 124,
            isBroadcasting = true
        )
        _state.update { current ->
            current.copy(
                activeLiveStream = newSession,
                isLiveStreamingHost = true
            )
        }
    }

    fun endBroadcast() {
        _state.update { current ->
            current.copy(
                isLiveStreamingHost = false,
                activeLiveStream = SampleData.activeLiveStream
            )
        }
    }

    // --- Profile Operations ---

    fun updateProfile(fullName: String, bio: String, website: String, avatarUrl: String) {
        _state.update { current ->
            current.copy(
                currentUser = current.currentUser.copy(
                    fullName = fullName,
                    bio = bio,
                    website = website,
                    avatarUrl = avatarUrl
                )
            )
        }
    }

    fun syncAuthenticatedUser(
        fullName: String,
        username: String,
        avatarUrl: String,
        bio: String,
        country: String
    ) {
        if (fullName.isBlank() && username.isBlank() && avatarUrl.isBlank()) return
        _state.update { current ->
            val currentBio = if (bio.isNotBlank()) {
                if (country.isNotBlank()) "$bio\n📍 $country" else bio
            } else if (country.isNotBlank()) {
                "📍 $country • On Lyvel"
            } else {
                current.currentUser.bio
            }
            current.copy(
                currentUser = current.currentUser.copy(
                    fullName = fullName.ifBlank { current.currentUser.fullName },
                    username = username.ifBlank { current.currentUser.username },
                    avatarUrl = avatarUrl.ifBlank { current.currentUser.avatarUrl },
                    bio = currentBio
                )
            )
        }
    }

    // --- Admin Dashboard Operations ---

    fun resolveReport(reportId: String) {
        _state.update { current ->
            current.copy(
                reports = current.reports.map {
                    if (it.id == reportId) it.copy(status = ReportStatus.RESOLVED) else it
                }
            )
        }
    }

    fun dismissReport(reportId: String) {
        _state.update { current ->
            current.copy(
                reports = current.reports.map {
                    if (it.id == reportId) it.copy(status = ReportStatus.DISMISSED) else it
                }
            )
        }
    }

    fun suspendUser(userId: String) {
        _state.update { current ->
            current.copy(
                creators = current.creators.filterNot { it.id == userId },
                posts = current.posts.filterNot { it.authorId == userId },
                reels = current.reels.filterNot { it.creatorId == userId },
                reports = current.reports.map {
                    if (it.reportedByUserId == userId || it.entityId == userId) {
                        it.copy(status = ReportStatus.RESOLVED)
                    } else it
                }
            )
        }
    }

    // --- Selection & Navigation Helper State ---

    fun setSelectedPostComments(post: Post?) {
        _state.update { it.copy(selectedPostComments = post) }
    }

    fun setSelectedStory(story: Story?) {
        _state.update { it.copy(selectedStory = story) }
    }

    fun setActiveChatThread(thread: ChatThread?) {
        _state.update { it.copy(activeChatThread = thread) }
    }

    fun setViewingUserProfile(user: User?) {
        _state.update { it.copy(viewingUserProfile = user) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun setSearchCategory(category: String) {
        _state.update { it.copy(searchCategory = category) }
    }

    fun markNotificationAsRead(id: String) {
        _state.update { current ->
            current.copy(
                notifications = current.notifications.map {
                    if (it.id == id) it.copy(isRead = true) else it
                }
            )
        }
    }

    fun markAllNotificationsRead() {
        _state.update { current ->
            current.copy(notifications = current.notifications.map { it.copy(isRead = true) })
        }
    }
}
