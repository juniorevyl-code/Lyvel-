package com.example.model

fun isAdminIdentity(
    username: String?,
    email: String? = null,
    userId: String? = null
): Boolean {
    val cleanUsername = username.orEmpty().trim().lowercase().replace(Regex("\\s+"), "")
    val cleanEmail = email.orEmpty().trim().lowercase()
    val cleanId = userId.orEmpty().trim().lowercase()
    return cleanUsername == "juniorevyl" ||
        cleanEmail == "juniorevyl@gmail.com" ||
        cleanEmail == "juniorevyl@lyvel.app" ||
        cleanId == "juniorevyl"
}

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
    val isDeveloper: Boolean = false,
    val isAdmin: Boolean = false,
    val isSuspended: Boolean = false,
    val profileUpdatedAtMs: Long = 0L,
    val birthYear: Int = 2000,
    val gender: String = "Prefer not to say",
    val isUnder18: Boolean = false,
    val safetyStrikesCount: Int = 0,
    val postingBlockedUntil: Long = 0L,
    val isAccountBlocked: Boolean = false,
    val highlights: List<StoryHighlight> = emptyList(),
    val savedPostIds: Set<String> = emptySet(),
    val blockedUserIds: Set<String> = emptySet(),
    val isOnline: Boolean = false,
    val lastSeenMs: Long = 0L
) {
    fun toSummary() = UserSummary(
        id = id,
        username = username,
        fullName = fullName,
        avatarUrl = avatarUrl,
        isVerified = isVerified
    )
}

object PresenceUtils {
    const val ONLINE_TTL_MS = 120_000L

    fun isEffectivelyOnline(
        onlineFlag: Boolean,
        lastSeenMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!onlineFlag || lastSeenMs <= 0L) return false
        return (nowMs - lastSeenMs) <= ONLINE_TTL_MS
    }

    fun formatChatPresence(
        isOnline: Boolean,
        lastSeenMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val effectiveOnline = isEffectivelyOnline(isOnline, lastSeenMs, nowMs)
        if (effectiveOnline) return "Online"
        if (lastSeenMs <= 0L) return "Offline"
        val diffMs = (nowMs - lastSeenMs).coerceAtLeast(0L)
        val mins = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        val days = diffMs / 86_400_000L
        val ago = when {
            mins < 1L -> "just now"
            mins < 60L -> "${mins}m ago"
            hours < 24L -> "${hours}h ago"
            days < 7L -> "${days}d ago"
            else -> "${days / 7L}w ago"
        }
        return "Last seen $ago"
    }

    fun formatLastSeen(
        isOnline: Boolean,
        lastSeenMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val effectiveOnline = isEffectivelyOnline(isOnline, lastSeenMs, nowMs)
        if (effectiveOnline) return "Active now"
        if (lastSeenMs <= 0L) return "Offline"
        val diffMs = (nowMs - lastSeenMs).coerceAtLeast(0L)
        val mins = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        val days = diffMs / 86_400_000L
        val ago = when {
            mins < 1L -> "just now"
            mins < 60L -> "${mins}m ago"
            hours < 24L -> "${hours}h ago"
            days < 7L -> "${days}d ago"
            else -> "${days / 7L}w ago"
        }
        return "Offline • Last seen $ago"
    }
}

object ChatFormatUtils {
    fun isSameCalendarDay(ts1Ms: Long, ts2Ms: Long): Boolean {
        val cal1 = java.util.Calendar.getInstance().apply { timeInMillis = ts1Ms }
        val cal2 = java.util.Calendar.getInstance().apply { timeInMillis = ts2Ms }
        return cal1.get(java.util.Calendar.YEAR) == cal2.get(java.util.Calendar.YEAR) &&
            cal1.get(java.util.Calendar.DAY_OF_YEAR) == cal2.get(java.util.Calendar.DAY_OF_YEAR)
    }

    fun formatChatDayLabel(
        timestampMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        if (isSameCalendarDay(timestampMs, nowMs)) return "Today"
        val yesterdayCal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        if (isSameCalendarDay(timestampMs, yesterdayCal.timeInMillis)) return "Yesterday"
        return java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
            .format(java.util.Date(timestampMs))
    }

    fun formatChatMessageTime(timestampMs: Long): String {
        return java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
            .format(java.util.Date(timestampMs))
    }

    fun formatVoiceDuration(totalSeconds: Int): String {
        val safeSecs = totalSeconds.coerceAtLeast(0)
        val mins = safeSecs / 60
        val secs = safeSecs % 60
        return "$mins:${secs.toString().padStart(2, '0')}"
    }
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
    val mediaType: String = "image",
    val mediaUrl: String,
    val videoUrl: String? = null,
    val cloudinaryPublicId: String? = null,
    val caption: String = "",
    val stickers: List<String> = emptyList(),
    val musicTrack: String? = null,
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val viewsCount: Int = 0,
    val viewers: List<UserSummary> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 86_400_000L,
    val isViewed: Boolean = false
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean = expiresAt <= nowMs

    fun remainingHoursLabel(nowMs: Long = System.currentTimeMillis()): String {
        val diffMs = (expiresAt - nowMs).coerceAtLeast(0L)
        val hours = diffMs / 3_600_000L
        val minutes = (diffMs % 3_600_000L) / 60_000L
        return when {
            hours >= 1L -> "${hours}h left"
            minutes >= 1L -> "${minutes}m left"
            else -> "Expiring"
        }
    }
}

data class Post(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatar: String,
    val isAuthorVerified: Boolean = false,
    val type: String = "image",
    val mediaUrl: String,
    val videoUrl: String? = null,
    val cloudinaryPublicId: String? = null,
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
    val learnCategory: String? = null,
    val isAgeRestricted: Boolean = false,
    val localMediaPath: String? = null,
    val localVideoPath: String? = null,
    val fontPreset: String? = null,
    val textBackgroundPreset: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val comments: List<Comment> = emptyList()
) {
    fun displayMediaSource(): String {
        val local = localMediaPath?.takeIf { it.isNotBlank() && java.io.File(it).exists() }
        return if (local != null) java.io.File(local).toURI().toString() else mediaUrl
    }

    fun playableVideoSource(): String? {
        val local = localVideoPath?.takeIf { it.isNotBlank() && java.io.File(it).exists() }
        return if (local != null) java.io.File(local).toURI().toString() else videoUrl
    }

    fun resolvedLearnCategory(): String? {
        val explicit = learnCategory?.trim()?.lowercase()
        if (explicit in setOf("kcse", "kiswahili", "maths", "school", "business", "farming", "tech")) return explicit
        val tokens = hashtags.map { it.trim().removePrefix("#").lowercase() }
        return when {
            tokens.any { it in setOf("kcse", "knec", "pastpapers", "revision") } -> "kcse"
            tokens.any { it in setOf("kiswahili", "insha", "fasihi", "lugha", "ngeli") } -> "kiswahili"
            tokens.any { it in setOf("maths", "math", "algebra", "trigonometry", "geometry", "calculus") } -> "maths"
            tokens.any { it in setOf("school", "study", "science", "education", "exam", "biology", "chemistry", "physics") } -> "school"
            tokens.any { it in setOf("business", "entrepreneur", "finance", "marketing", "startup") } -> "business"
            tokens.any { it in setOf("farming", "agriculture", "agri", "crops", "harvest") } -> "farming"
            tokens.any { it in setOf("tech", "coding", "cyber", "ai", "programming", "software") } -> "tech"
            tokens.any { it == "learn" || it == "lyvelschool" } -> "school"
            else -> null
        }
    }
}

enum class HomeFeedMode {
    FEED,
    LEARN
}

enum class LearnSubTab(val label: String) {
    LESSONS("Lessons"),
    QUIZZES("Quizzes"),
    STUDY_GROUPS("Study Groups"),
    POSTS("Feed")
}

enum class LearnTopic(val label: String, val key: String?) {
    ALL("All", null),
    KCSE("KCSE", "kcse"),
    KISWAHILI("Kiswahili", "kiswahili"),
    MATHS("Maths", "maths"),
    SCHOOL("School", "school"),
    BUSINESS("Business", "business"),
    FARMING("Farming", "farming"),
    TECH("Tech", "tech")
}

data class SchoolLessonSection(
    val heading: String,
    val body: String,
    val examTip: String? = null
)

data class SchoolLesson(
    val id: String,
    val subjectKey: String,
    val subjectLabel: String,
    val title: String,
    val level: String,
    val durationMinutes: Int,
    val summary: String,
    val sections: List<SchoolLessonSection>,
    val relatedQuizId: String? = null
)

data class QuizQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class SchoolQuiz(
    val id: String,
    val subjectKey: String,
    val subjectLabel: String,
    val title: String,
    val level: String,
    val questions: List<QuizQuestion>
)

data class StudyGroup(
    val id: String,
    val name: String,
    val schoolName: String,
    val subjectKey: String,
    val subjectLabel: String,
    val level: String = "KCSE / High School",
    val description: String = "",
    val memberIds: List<String> = emptyList(),
    val membersCount: Int = 1,
    val lastMessage: String = "",
    val lastTimestamp: Long = System.currentTimeMillis(),
    val isJoined: Boolean = false
)

data class StudyGroupMessage(
    val id: String,
    val groupId: String,
    val senderId: String,
    val senderName: String,
    val senderAvatar: String = "",
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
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
    val localVideoPath: String? = null,
    val localThumbnailPath: String? = null,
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
    val isFollowing: Boolean = false,
    val learnCategory: String? = null,
    val isAgeRestricted: Boolean = false,
    val comments: List<Comment> = emptyList()
) {
    fun playableVideoSource(): String? {
        val local = localVideoPath?.takeIf { it.isNotBlank() && java.io.File(it).exists() }
        return if (local != null) java.io.File(local).toURI().toString() else videoUrl
    }

    fun displayThumbnailSource(): String {
        val local = localThumbnailPath?.takeIf { it.isNotBlank() && java.io.File(it).exists() }
        return if (local != null) java.io.File(local).toURI().toString() else videoThumbnailUrl
    }

    fun isOfflineReady(): Boolean {
        return !localVideoPath.isNullOrBlank() && java.io.File(localVideoPath).exists()
    }
}

enum class MessageSendStatus {
    SENDING,
    SENT,
    DELIVERED,
    READ,
    FAILED
}

data class DirectMessage(
    val id: String,
    val chatId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val mediaUrl: String? = null,
    val mediaType: String? = null,
    val cloudinaryPublicId: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val isDelivered: Boolean = true,
    val reactionEmoji: String? = null,
    val sendStatus: MessageSendStatus = when {
        isRead -> MessageSendStatus.READ
        isDelivered -> MessageSendStatus.DELIVERED
        else -> MessageSendStatus.SENT
    },
    val clientId: String = id,
    val deletedFor: List<String> = emptyList(),
    val deletedForEveryone: Boolean = false,
    val readBy: List<String> = emptyList(),
    val deliveredTo: List<String> = emptyList()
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
    val isOnline: Boolean = false,
    val otherLastSeenMs: Long = 0L,
    val mutedBy: List<String> = emptyList(),
    val unreadCounts: Map<String, Int> = emptyMap(),
    val lastSenderId: String = ""
) {
    fun isMutedFor(userId: String): Boolean = mutedBy.contains(userId)
}

enum class NotificationType {
    LIKE,
    COMMENT,
    FOLLOW,
    MESSAGE,
    MENTION,
    REPOST,
    STORY_REACTION,
    LIVE,
    CHANNEL_POST,
    DEVELOPER_UPDATE
}

data class NotificationItem(
    val id: String,
    val type: NotificationType,
    val actor: UserSummary,
    val targetPostId: String? = null,
    val targetChatId: String? = null,
    val targetUserId: String? = null,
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
    val description: String = "",
    val overlayText: String = "",
    val fontPreset: String = "MODERN",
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
    val entityType: String, // "POST", "USER", "REEL", "COMMENT", "CHAT", "MESSAGE"
    val entityPreview: String,
    val reportedByUserId: String,
    val reportedByUserName: String,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: ReportStatus = ReportStatus.PENDING,
    val targetUserId: String? = null,
    val chatId: String? = null
)
