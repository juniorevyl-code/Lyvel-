package com.example.model

data class UserSummary(
    val id: String,
    val username: String,
    val fullName: String,
    val avatarUrl: String,
    val isVerified: Boolean = false
)

data class User(
    val id: String,
    val username: String,
    val fullName: String,
    val avatarUrl: String,
    val bio: String,
    val website: String,
    val followersCount: Int,
    val followingCount: Int,
    val postsCount: Int,
    val isVerified: Boolean = false,
    val isFollowing: Boolean = false,
    val isPrivate: Boolean = false,
    val highlights: List<StoryHighlight> = emptyList(),
    val savedPostIds: Set<String> = emptySet(),
    val blockedUserIds: Set<String> = emptySet()
) {
    fun toSummary() = UserSummary(
        id = id,
        username = username,
        fullName = fullName,
        avatarUrl = avatarUrl,
        isVerified = isVerified
    )
}

data class StoryHighlight(
    val id: String,
    val title: String,
    val coverUrl: String,
    val storyIds: List<String> = emptyList()
)

data class Story(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatar: String,
    val isAuthorVerified: Boolean = false,
    val mediaUrl: String,
    val caption: String = "",
    val stickers: List<String> = emptyList(),
    val musicTrack: String? = null,
    val viewsCount: Int = 0,
    val viewers: List<UserSummary> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 86400000L,
    val isViewed: Boolean = false
)

data class Post(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatar: String,
    val isAuthorVerified: Boolean = false,
    val type: String = "image",
    val mediaUrl: String,
    val videoUrl: String? = null,
    val additionalMediaUrls: List<String> = emptyList(),
    val caption: String,
    val hashtags: List<String> = emptyList(),
    val location: String? = null,
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val repostsCount: Int = 0,
    val isReposted: Boolean = false,
    val isSaved: Boolean = false,
    val viewsCount: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val comments: List<Comment> = emptyList()
)

data class Comment(
    val id: String,
    val postId: String,
    val authorId: String,
    val authorName: String,
    val authorAvatar: String,
    val text: String,
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val replies: List<CommentReply> = emptyList()
)

data class CommentReply(
    val id: String,
    val commentId: String,
    val authorId: String,
    val authorName: String,
    val authorAvatar: String,
    val text: String,
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class Reel(
    val id: String,
    val creatorId: String,
    val creatorName: String,
    val creatorAvatar: String,
    val isCreatorVerified: Boolean = false,
    val videoThumbnailUrl: String,
    val videoUrl: String? = null,
    val description: String,
    val hashtags: List<String> = emptyList(),
    val musicTitle: String = "Original Audio",
    val musicArtist: String = "Lyvel Sound",
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val repostsCount: Int = 0,
    val isReposted: Boolean = false,
    val isSaved: Boolean = false,
    val viewsCount: Int = 0,
    val isFollowing: Boolean = false
)

data class DirectMessage(
    val id: String,
    val chatId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val mediaUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = true,
    val reactionEmoji: String? = null
)

data class ChatThread(
    val id: String,
    val otherUser: UserSummary,
    val isGroup: Boolean = false,
    val groupName: String? = null,
    val groupAvatar: String? = null,
    val participants: List<UserSummary> = emptyList(),
    val lastMessage: String = "",
    val lastTimestamp: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0,
    val isOnline: Boolean = true
)

enum class NotificationType {
    LIKE,
    COMMENT,
    FOLLOW,
    MENTION,
    REPOST,
    STORY_REACTION,
    LIVE
}

data class NotificationItem(
    val id: String,
    val type: NotificationType,
    val actor: UserSummary,
    val targetPostId: String? = null,
    val targetMediaUrl: String? = null,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

data class LiveComment(
    val id: String,
    val sender: UserSummary,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class LiveStreamSession(
    val id: String,
    val host: UserSummary,
    val title: String,
    val viewersCount: Int,
    val reactionsCount: Int = 0,
    val comments: List<LiveComment> = emptyList(),
    val isBroadcasting: Boolean = true
)

enum class ReportStatus {
    PENDING,
    RESOLVED,
    DISMISSED
}

data class ReportItem(
    val id: String,
    val entityId: String,
    val entityType: String, // "POST", "USER", "REEL", "COMMENT"
    val entityPreview: String,
    val reportedByUserId: String,
    val reportedByUserName: String,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: ReportStatus = ReportStatus.PENDING
)
