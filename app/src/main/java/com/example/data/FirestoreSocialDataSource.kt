package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

object LyvelFirestoreProvider {
    private val configured = AtomicBoolean(false)

    /**
     * Initializes the configured named Firestore database with memory-only cache
     * (disabling stale persistent disk cache) and enables Firestore networking.
     */
    fun getOnlineDatabase(context: Context): FirebaseFirestore {
        val app = if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            val fromRes = com.google.firebase.FirebaseOptions.fromResource(context.applicationContext)
            if (fromRes != null) {
                com.google.firebase.FirebaseApp.initializeApp(context.applicationContext, fromRes)
            } else {
                val options = com.google.firebase.FirebaseOptions.Builder()
                    .setApplicationId("1:381026126013:android:ac4deed9780c00bb894fd4")
                    .setApiKey("AIzaSyBcM_-Kijmfvai2_MOrFrtAVAaNtlWoa3I")
                    .setProjectId("gen-lang-client-0684453614")
                    .setStorageBucket("gen-lang-client-0684453614.firebasestorage.app")
                    .build()
                com.google.firebase.FirebaseApp.initializeApp(context.applicationContext, options)
            }
        } else {
            com.google.firebase.FirebaseApp.getInstance()
        }

        val dbId = runCatching {
            context.applicationContext.getString(R.string.firestore_database_id)
        }.getOrNull()?.trim()

        val db = try {
            if (!dbId.isNullOrBlank() && dbId != "(default)") {
                FirebaseFirestore.getInstance(app, dbId)
            } else {
                FirebaseFirestore.getInstance(app)
            }
        } catch (e: Exception) {
            Log.w("LyvelFirestore", "Failed to get named database ($dbId), using default instance: ${e.message}")
            FirebaseFirestore.getInstance(app)
        }

        if (configured.compareAndSet(false, true)) {
            runCatching {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                    .build()
                db.firestoreSettings = settings
            }.onFailure { e ->
                Log.w("LyvelFirestore", "Firestore settings already initialized: ${e.message}")
            }
        }
        runCatching { db.enableNetwork() }
        return db
    }
}

data class ServerSnapshotResult<T>(
    val items: List<T>,
    val isFromCache: Boolean,
    val hasPendingWrites: Boolean
)

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class FirestorePost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val authorVerified: Boolean = false,
    val type: String = "image",
    val mediaUrl: String = "",
    val videoUrl: String? = null,
    val cloudinaryPublicId: String? = null,
    val additionalMediaUrls: List<String> = emptyList(),
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val location: String? = null,
    val visibility: String = "public",
    val learnCategory: String? = null,
    val ageRestricted: Boolean = false,
    val fontPreset: String? = null,
    val textBackgroundPreset: String? = null,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val repostsCount: Long = 0L,
    val viewsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(
        likedPostIds: Set<String> = emptySet(),
        repostedPostIds: Set<String> = emptySet(),
        savedPostIds: Set<String> = emptySet()
    ): Post {
        val resolvedType = when {
            type == "video" || !videoUrl.isNullOrBlank() -> "video"
            type == "text" || mediaUrl.isBlank() -> "text"
            else -> "image"
        }
        val resolvedMedia = mediaUrl.ifBlank { videoUrl.orEmpty() }
        return Post(
            id = id,
            authorId = authorId,
            authorName = authorName,
            authorAvatar = authorAvatar,
            isAuthorVerified = authorVerified,
            type = resolvedType,
            mediaUrl = resolvedMedia,
            videoUrl = videoUrl ?: if (resolvedType == "video") resolvedMedia else null,
            cloudinaryPublicId = cloudinaryPublicId,
            additionalMediaUrls = additionalMediaUrls,
            caption = caption,
            hashtags = hashtags,
            location = location,
            likesCount = likesCount.toInt(),
            isLiked = likedPostIds.contains(id),
            commentsCount = commentsCount.toInt(),
            sharesCount = sharesCount.toInt(),
            repostsCount = repostsCount.toInt(),
            isReposted = repostedPostIds.contains(id),
            isSaved = savedPostIds.contains(id),
            viewsCount = viewsCount,
            learnCategory = learnCategory,
            isAgeRestricted = ageRestricted,
            fontPreset = fontPreset,
            textBackgroundPreset = textBackgroundPreset,
            createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreStory(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val authorVerified: Boolean = false,
    val mediaType: String = "image",
    val mediaUrl: String = "",
    val videoUrl: String? = null,
    val cloudinaryPublicId: String? = null,
    val caption: String = "",
    val stickers: List<String> = emptyList(),
    val musicTrack: String? = null,
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val viewsCount: Long = 0L,
    val expiresAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(
        likedStoryIds: Set<String> = emptySet(),
        viewedStoryIds: Set<String> = emptySet()
    ): Story {
        val resolvedType = if (mediaType == "video" || !videoUrl.isNullOrBlank()) "video" else "image"
        val resolvedMedia = mediaUrl.ifBlank { videoUrl.orEmpty() }
        val resolvedCreated = createdAt?.toDate()?.time ?: System.currentTimeMillis()
        val resolvedExpires = if (expiresAtMs > 0L) expiresAtMs else resolvedCreated + 86_400_000L
        return Story(
            id = id,
            authorId = authorId,
            authorName = authorName,
            authorAvatar = authorAvatar,
            isAuthorVerified = authorVerified,
            mediaType = resolvedType,
            mediaUrl = resolvedMedia,
            videoUrl = videoUrl ?: if (resolvedType == "video") resolvedMedia else null,
            cloudinaryPublicId = cloudinaryPublicId,
            caption = caption,
            stickers = stickers,
            musicTrack = musicTrack,
            likesCount = likesCount.toInt(),
            isLiked = likedStoryIds.contains(id),
            viewsCount = viewsCount.toInt(),
            timestamp = resolvedCreated,
            expiresAt = resolvedExpires,
            isViewed = viewedStoryIds.contains(id)
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestorePostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val text: String = "",
    val likesCount: Long = 0L,
    val postVisibility: String = "public",
    val postAuthorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(likedCommentIds: Set<String> = emptySet()) = Comment(
        id = id,
        postId = postId,
        authorId = authorId,
        authorName = authorName,
        authorAvatar = authorAvatar,
        text = text,
        likesCount = likesCount.toInt().coerceAtLeast(0),
        isLiked = likedCommentIds.contains(id),
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreLiveSession(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostUsername: String = "",
    val hostAvatar: String = "",
    val hostVerified: Boolean = false,
    val title: String = "",
    val description: String = "",
    val overlayText: String = "",
    val fontPreset: String = "MODERN",
    val viewersCount: Long = 0L,
    val reactionsCount: Long = 0L,
    val active: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(comments: List<LiveComment> = emptyList()) = LiveStreamSession(
        id = id,
        host = UserSummary(
            id = hostId,
            username = hostUsername,
            fullName = hostUsername,
            avatarUrl = hostAvatar,
            isVerified = hostVerified
        ),
        title = title,
        description = description,
        overlayText = overlayText,
        fontPreset = fontPreset.ifBlank { "MODERN" },
        viewersCount = viewersCount.toInt(),
        reactionsCount = reactionsCount.toInt(),
        comments = comments,
        isBroadcasting = active
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreLiveComment(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val senderId: String = "",
    val senderUsername: String = "",
    val senderAvatar: String = "",
    val senderVerified: Boolean = false,
    val message: String = "",
    val sessionActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomain() = LiveComment(
        id = id,
        sender = UserSummary(
            id = senderId,
            username = senderUsername,
            fullName = senderUsername,
            avatarUrl = senderAvatar,
            isVerified = senderVerified
        ),
        message = message,
        timestamp = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreStudyGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val schoolName: String = "",
    val subjectKey: String = "kcse",
    val subjectLabel: String = "KCSE",
    val level: String = "KCSE / High School",
    val description: String = "",
    val creatorId: String = "",
    val memberIds: List<String> = emptyList(),
    val membersCount: Long = 1L,
    val lastMessage: String = "",
    val lastTimestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(currentUserId: String) = StudyGroup(
        id = id,
        name = name.ifBlank { "Study Group" },
        schoolName = schoolName.ifBlank { "Kenyan Schools" },
        subjectKey = subjectKey.ifBlank { "kcse" },
        subjectLabel = subjectLabel.ifBlank { LyvelSchoolData.subjectLabelForKey(subjectKey) },
        level = level.ifBlank { "KCSE / High School" },
        description = description,
        memberIds = memberIds,
        membersCount = maxOf(membersCount.toInt(), memberIds.size),
        lastMessage = lastMessage,
        lastTimestamp = lastTimestampMs.takeIf { it > 0L } ?: (updatedAt?.toDate()?.time ?: System.currentTimeMillis()),
        isJoined = currentUserId.isNotBlank() && memberIds.contains(currentUserId)
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreStudyGroupMessage(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatar: String = "",
    val text: String = "",
    val timestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = StudyGroupMessage(
        id = id,
        groupId = groupId,
        senderId = senderId,
        senderName = senderName.ifBlank { "lyvel_student" },
        senderAvatar = senderAvatar,
        text = text,
        timestamp = timestampMs.takeIf { it > 0L } ?: (createdAt?.toDate()?.time ?: System.currentTimeMillis())
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreChatThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val otherUserId: String = "",
    val otherUsername: String = "",
    val otherFullName: String = "",
    val otherAvatarUrl: String = "",
    val otherVerified: Boolean = false,
    val groupThread: Boolean = false,
    val groupName: String? = null,
    val lastMessage: String = "",
    val lastTimestampMs: Long = 0L,
    val unreadCount: Long = 0L,
    val online: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = ChatThread(
        id = id,
        otherUser = UserSummary(
            id = otherUserId,
            username = otherUsername,
            fullName = otherFullName,
            avatarUrl = otherAvatarUrl,
            isVerified = otherVerified
        ),
        isGroup = groupThread,
        groupName = groupName,
        lastMessage = lastMessage,
        lastTimestamp = lastTimestampMs,
        unreadCount = unreadCount.toInt(),
        isOnline = false,
        otherLastSeenMs = 0L
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreDirectMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val mediaUrl: String? = null,
    val mediaType: String? = null,
    val cloudinaryPublicId: String? = null,
    val read: Boolean = false,
    val delivered: Boolean = true,
    val reactionEmoji: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = DirectMessage(
        id = id,
        chatId = chatId,
        senderId = senderId,
        senderName = senderName,
        text = text,
        mediaUrl = mediaUrl,
        mediaType = mediaType,
        cloudinaryPublicId = cloudinaryPublicId,
        timestamp = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        isRead = read,
        isDelivered = delivered,
        reactionEmoji = reactionEmoji
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSharedChat(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantProfiles: Map<String, Map<String, Any?>> = emptyMap(),
    val groupThread: Boolean = false,
    val groupName: String? = null,
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val lastTimestampMs: Long = 0L,
    val unreadCounts: Map<String, Long> = emptyMap(),
    val mutedBy: List<String> = emptyList(),
    val hiddenFor: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(currentUid: String): ChatThread? {
        if (hiddenFor.contains(currentUid)) return null
        val otherUid = participantIds.firstOrNull { it != currentUid }
            ?: participantIds.firstOrNull()
            ?: ""
        val otherProfileMap = participantProfiles[otherUid]
        val otherUsername = (otherProfileMap?.get("username") as? String)?.takeIf { it.isNotBlank() }
            ?: if (groupThread) "lyvel_group" else "lyvel_user"
        val otherFullName = (otherProfileMap?.get("fullName") as? String)?.takeIf { it.isNotBlank() }
            ?: groupName
            ?: otherUsername
        val otherAvatarUrl = (otherProfileMap?.get("avatarUrl") as? String).orEmpty()
        val otherVerified = (otherProfileMap?.get("verified") as? Boolean) ?: false
        val unreadForMe = (unreadCounts[currentUid] ?: 0L).toInt().coerceAtLeast(0)
        val intUnreadCounts = unreadCounts.mapValues { (_, v) -> v.toInt().coerceAtLeast(0) }
        return ChatThread(
            id = id,
            otherUser = UserSummary(
                id = otherUid,
                username = otherUsername,
                fullName = otherFullName,
                avatarUrl = otherAvatarUrl,
                isVerified = otherVerified
            ),
            isGroup = groupThread,
            groupName = groupName,
            lastMessage = lastMessage,
            lastTimestamp = lastTimestampMs,
            unreadCount = unreadForMe,
            isOnline = false,
            otherLastSeenMs = 0L,
            mutedBy = mutedBy,
            unreadCounts = intUnreadCounts,
            lastSenderId = lastSenderId
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreSharedMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val participantIds: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val mediaUrl: String? = null,
    val mediaType: String? = null,
    val cloudinaryPublicId: String? = null,
    val clientId: String? = null,
    val read: Boolean = false,
    val readBy: List<String> = emptyList(),
    val deliveredTo: List<String> = emptyList(),
    val deletedFor: List<String> = emptyList(),
    val deletedForEveryone: Boolean = false,
    val reactionEmoji: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(currentUid: String): DirectMessage? {
        if (deletedFor.contains(currentUid)) return null
        val otherParticipants = participantIds.filter { it != senderId }
        val isReadByOther = read || (otherParticipants.isNotEmpty() && otherParticipants.any { readBy.contains(it) })
        val isDeliveredToOther = otherParticipants.isNotEmpty() && otherParticipants.any { deliveredTo.contains(it) }
        val status = when {
            senderId != currentUid -> if (readBy.contains(currentUid) || read) MessageSendStatus.READ else MessageSendStatus.DELIVERED
            isReadByOther -> MessageSendStatus.READ
            isDeliveredToOther -> MessageSendStatus.DELIVERED
            else -> MessageSendStatus.SENT
        }
        return DirectMessage(
            id = id,
            chatId = chatId,
            senderId = senderId,
            senderName = senderName,
            text = if (deletedForEveryone) "This message was deleted" else text,
            mediaUrl = if (deletedForEveryone) null else mediaUrl,
            mediaType = if (deletedForEveryone) null else mediaType,
            cloudinaryPublicId = if (deletedForEveryone) null else cloudinaryPublicId,
            timestamp = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            isRead = if (senderId == currentUid) isReadByOther else (readBy.contains(currentUid) || read),
            isDelivered = true,
            reactionEmoji = if (deletedForEveryone) null else reactionEmoji,
            sendStatus = status,
            clientId = clientId ?: id,
            deletedFor = deletedFor,
            deletedForEveryone = deletedForEveryone,
            readBy = readBy,
            deliveredTo = deliveredTo
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestorePublicProfile(
    @DocumentId val documentId: String = "",
    val username: String = "",
    val fullName: String = "",
    val avatarUrl: String = "",
    val bio: String = "",
    @get:com.google.firebase.firestore.PropertyName("isVerified")
    @set:com.google.firebase.firestore.PropertyName("isVerified")
    var isVerified: Boolean = false,
    val online: Boolean = false,
    val status: String = "offline",
    @ServerTimestamp val lastSeen: Timestamp? = null,
    val lastSeenMs: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(nowMs: Long = System.currentTimeMillis()): User {
        val serverLastSeenMs = lastSeen?.toDate()?.time ?: lastSeenMs
        val isExplicitOnline = (status == "online") || online
        val resolvedOnline = PresenceUtils.isEffectivelyOnline(isExplicitOnline, serverLastSeenMs, nowMs)
        return User(
            id = documentId,
            username = username,
            fullName = fullName.ifBlank { username },
            avatarUrl = avatarUrl,
            bio = bio,
            website = "",
            followersCount = followersCount.toInt().coerceAtLeast(0),
            followingCount = followingCount.toInt().coerceAtLeast(0),
            postsCount = 0,
            isVerified = isVerified,
            isOnline = resolvedOnline,
            lastSeenMs = serverLastSeenMs
        )
    }
}

data class UserFollowStats(
    val followersCount: Int,
    val followingCount: Int,
    val isFollowing: Boolean
)

@Keep
@IgnoreExtraProperties
data class FirestoreReport(
    @DocumentId val id: String = "",
    val entityId: String = "",
    val entityType: String = "POST",
    val entityPreview: String = "",
    val reportedByUserId: String = "",
    val reportedByUserName: String = "",
    val targetUserId: String? = null,
    val chatId: String? = null,
    val reason: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomain(): ReportItem {
        val resolvedStatus = ReportStatus.entries.firstOrNull { it.name == status } ?: ReportStatus.PENDING
        return ReportItem(
            id = id,
            entityId = entityId,
            entityType = entityType,
            entityPreview = entityPreview,
            reportedByUserId = reportedByUserId,
            reportedByUserName = reportedByUserName,
            reason = reason,
            timestamp = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            status = resolvedStatus,
            targetUserId = targetUserId,
            chatId = chatId
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreUserNotification(
    @DocumentId val id: String = "",
    val type: String = "LIKE",
    val actorId: String = "",
    val actorName: String = "",
    val actorAvatar: String = "",
    val actorVerified: Boolean = false,
    val message: String = "",
    val targetPostId: String? = null,
    val targetChatId: String? = null,
    val targetUserId: String? = null,
    val read: Boolean = false,
    val createdAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): NotificationItem {
        val resolvedType = NotificationType.entries.firstOrNull { it.name == type } ?: NotificationType.LIKE
        val resolvedTs = createdAt?.toDate()?.time
            ?: createdAtMs.takeIf { it > 0L }
            ?: System.currentTimeMillis()
        return NotificationItem(
            id = id,
            type = resolvedType,
            actor = UserSummary(
                id = actorId,
                username = actorName.ifBlank { "user" },
                fullName = actorName.ifBlank { "LYVEL User" },
                avatarUrl = actorAvatar,
                isVerified = actorVerified
            ),
            targetPostId = targetPostId,
            targetChatId = targetChatId,
            targetUserId = targetUserId,
            message = message,
            timestamp = resolvedTs,
            isRead = read
        )
    }
}

private fun isTemporaryLocalUri(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val lower = url.trim().lowercase()
    return lower.startsWith("content://") ||
        lower.startsWith("file://") ||
        lower.startsWith("/data/") ||
        lower.startsWith("/storage/")
}

class FirestoreSocialDataSource(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) {
    constructor(context: Context) : this(
        LyvelFirestoreProvider.getOnlineDatabase(context)
    )

    suspend fun ensureNetworkEnabled(): Result<Unit> {
        return try {
            db.enableNetwork().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("LyvelFirestore", "Failed to enable Firestore network: ${e.message}")
            Result.failure(e)
        }
    }

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("User must be logged in before accessing Firestore.")
    }

    private fun unwrapSnapshotError(error: Throwable, operationType: OperationType, path: String, expectedUid: String? = null): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth?.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        return firestoreError ?: error
    }

    fun observePublicPosts(): Flow<ServerSnapshotResult<FirestorePost>> = flow {
        val uid = requireUserId()
        val path = "posts"
        db.enableNetwork()
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .limit(50)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    ServerSnapshotResult(
                        items = snap.toObjects(FirestorePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
                        isFromCache = snap.metadata.isFromCache,
                        hasPendingWrites = snap.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun fetchPublicPostsFromServer(): Result<List<FirestorePost>> {
        val path = "posts"
        return try {
            requireUserId()
            db.enableNetwork().await()
            val snap = db.collection(path)
                .whereEqualTo("visibility", "public")
                .limit(50)
                .get(Source.SERVER)
                .await()
            val list = snap.toObjects(FirestorePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observePublicStories(): Flow<ServerSnapshotResult<FirestoreStory>> = flow {
        val uid = requireUserId()
        val path = "stories"
        db.enableNetwork()
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .limit(50)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    val nowMs = System.currentTimeMillis()
                    ServerSnapshotResult(
                        items = snap.toObjects(FirestoreStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .filter { it.expiresAtMs > nowMs }
                            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
                        isFromCache = snap.metadata.isFromCache,
                        hasPendingWrites = snap.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun fetchPublicStoriesFromServer(): Result<List<FirestoreStory>> {
        val path = "stories"
        return try {
            requireUserId()
            db.enableNetwork().await()
            val snap = db.collection(path)
                .whereEqualTo("visibility", "public")
                .limit(50)
                .get(Source.SERVER)
                .await()
            val nowMs = System.currentTimeMillis()
            val list = snap.toObjects(FirestoreStory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.expiresAtMs > nowMs }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeActiveLiveSessions(): Flow<ServerSnapshotResult<FirestoreLiveSession>> = flow {
        val uid = requireUserId()
        val path = "live_sessions"
        db.enableNetwork()
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .limit(10)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    ServerSnapshotResult(
                        items = snap.toObjects(FirestoreLiveSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
                        isFromCache = snap.metadata.isFromCache,
                        hasPendingWrites = snap.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun fetchActiveLiveSessionsFromServer(): Result<List<FirestoreLiveSession>> {
        val path = "live_sessions"
        return try {
            requireUserId()
            db.enableNetwork().await()
            val snap = db.collection(path)
                .whereEqualTo("active", true)
                .limit(10)
                .get(Source.SERVER)
                .await()
            val list = snap.toObjects(FirestoreLiveSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeLiveComments(sessionId: String): Flow<List<LiveComment>> = flow {
        val uid = requireUserId()
        val path = "live_sessions/$sessionId/comments"
        emitAll(
            db.collection("live_sessions").document(sessionId).collection("comments")
                .whereEqualTo("sessionActive", true)
                .limit(100)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(FirestoreLiveComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                        .map { it.toDomain() }
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    fun observePostComments(postId: String): Flow<List<Comment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postVisibility", "public")
                .limit(100)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(FirestorePostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .map { it.toDomain() }
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    fun observeUserChats(): Flow<ServerSnapshotResult<ChatThread>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chats"
        db.enableNetwork()
        emitAll(
            db.collection("users").document(uid).collection("chats")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    ServerSnapshotResult(
                        items = snap.toObjects(FirestoreChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.lastTimestampMs }
                            .map { it.toDomain() },
                        isFromCache = snap.metadata.isFromCache,
                        hasPendingWrites = snap.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun fetchUserChatsFromServer(): Result<List<ChatThread>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/chats"
        return try {
            db.enableNetwork().await()
            val snap = db.collection("users").document(uid).collection("chats")
                .get(Source.SERVER)
                .await()
            val list = snap.toObjects(FirestoreChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.lastTimestampMs }
                .map { it.toDomain() }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeChatMessages(chatId: String): Flow<List<DirectMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chats/$chatId/messages"
        emitAll(
            db.collection("users").document(uid).collection("chats").document(chatId).collection("messages")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(FirestoreDirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                        .map { it.toDomain() }
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun fetchChatMessagesFromServer(chatId: String): Result<List<DirectMessage>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/chats/$chatId/messages"
        return try {
            db.enableNetwork().await()
            val snap = db.collection("users").document(uid)
                .collection("chats").document(chatId)
                .collection("messages")
                .get(Source.SERVER)
                .await()
            val list = snap.toObjects(FirestoreDirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                .map { it.toDomain() }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        postId: String,
        authorName: String,
        authorAvatar: String,
        authorVerified: Boolean,
        type: String,
        mediaUrl: String,
        videoUrl: String?,
        caption: String,
        hashtags: List<String>,
        location: String?,
        learnCategory: String? = null,
        ageRestricted: Boolean = false,
        cloudinaryPublicId: String? = null,
        fontPreset: String? = null,
        textBackgroundPreset: String? = null
    ): Result<Unit> {
        var docPath = "posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid post ID" }
            require(!isTemporaryLocalUri(mediaUrl) && !isTemporaryLocalUri(videoUrl)) {
                "Temporary local URI cannot be stored in Firestore. Upload media to Cloudinary first."
            }
            db.enableNetwork().await()
            val cleanType = when {
                type == "video" -> "video"
                type == "text" || mediaUrl.isBlank() -> "text"
                else -> "image"
            }
            val validLearnCategory = learnCategory?.trim()?.lowercase()
                ?.takeIf { it in setOf("kcse", "kiswahili", "maths", "school", "business", "farming", "tech") }
            val docRef = db.collection("posts").document(postId)
            docPath = docRef.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.take(64).ifBlank { "lyvel_user" },
                "authorAvatar" to authorAvatar.take(2048),
                "authorVerified" to authorVerified,
                "type" to cleanType,
                "mediaUrl" to mediaUrl.take(2048),
                "videoUrl" to if (cleanType == "video") (videoUrl ?: mediaUrl).take(2048) else null,
                "cloudinaryPublicId" to cloudinaryPublicId?.take(256),
                "caption" to caption.take(2200),
                "hashtags" to hashtags.take(30),
                "location" to location?.takeIf { it.isNotBlank() }?.take(120),
                "visibility" to "public",
                "learnCategory" to validLearnCategory,
                "ageRestricted" to ageRestricted,
                "fontPreset" to fontPreset?.takeIf { it.isNotBlank() }?.take(32),
                "textBackgroundPreset" to textBackgroundPreset?.takeIf { it.isNotBlank() }?.take(32),
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "repostsCount" to 0L,
                "viewsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        fullName: String,
        bio: String,
        website: String,
        avatarUrl: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            if (uid != userId) {
                return Result.failure(IllegalStateException("Cannot modify another user's profile."))
            }
            require(!isTemporaryLocalUri(avatarUrl)) {
                "Temporary local avatar URI cannot be stored in Firestore. Upload photo to Cloudinary first."
            }
            db.enableNetwork().await()
            val cleanName = fullName.trim().take(64).ifBlank { "Lyvel User" }
            val cleanBio = bio.trim().take(500)
            val cleanWebsite = website.trim().take(200)
            val cleanAvatar = avatarUrl.trim().take(2048)
            val updates = mapOf(
                "fullName" to cleanName,
                "bio" to cleanBio,
                "website" to cleanWebsite,
                "avatarUrl" to cleanAvatar,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("users").document(userId)
            val existingSnap = runCatching { docRef.get().await() }.getOrNull()
            if (existingSnap != null && existingSnap.exists()) {
                docRef.update(updates).await()
            } else {
                val authUser = auth?.currentUser
                val email = authUser?.email.orEmpty()
                val rawUsername = email.substringBefore("@")
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .ifBlank { "user_${userId.take(6)}" }
                    .take(30)
                val fullDoc = hashMapOf<String, Any>(
                    "id" to userId,
                    "username" to rawUsername,
                    "fullName" to cleanName,
                    "email" to email.take(256),
                    "avatarUrl" to cleanAvatar,
                    "bio" to cleanBio,
                    "website" to cleanWebsite,
                    "isVerified" to (authUser?.isEmailVerified == true),
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(fullDoc, SetOptions.merge()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePostDetails(
        postId: String,
        caption: String,
        hashtags: List<String>,
        location: String?,
        fontPreset: String? = null,
        textBackgroundPreset: String? = null,
        learnCategory: String? = null,
        updateLearnCategory: Boolean = false
    ): Result<Unit> {
        val docPath = "posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            db.enableNetwork().await()
            val updates = mutableMapOf<String, Any>(
                "caption" to caption.take(2200),
                "hashtags" to hashtags.take(30),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!location.isNullOrBlank()) {
                updates["location"] = location.trim().take(120)
            } else {
                updates["location"] = FieldValue.delete()
            }
            if (!fontPreset.isNullOrBlank()) {
                updates["fontPreset"] = fontPreset.trim().take(32)
            }
            if (!textBackgroundPreset.isNullOrBlank()) {
                updates["textBackgroundPreset"] = textBackgroundPreset.trim().take(32)
            }
            if (updateLearnCategory) {
                val validCategory = learnCategory?.trim()?.lowercase()
                    ?.takeIf { it in setOf("kcse", "kiswahili", "maths", "school", "business", "farming", "tech") }
                if (validCategory != null) {
                    updates["learnCategory"] = validCategory
                } else {
                    updates["learnCategory"] = FieldValue.delete()
                }
            }
            db.collection("posts").document(postId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val docPath = "posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            db.enableNetwork().await()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementPostCounter(postId: String, field: String, delta: Long = 1L): Result<Unit> {
        val docPath = "posts/$postId"
        return try {
            requireUserId()
            if (postId.isBlank() || field !in setOf("likesCount", "commentsCount", "sharesCount", "repostsCount", "viewsCount")) {
                return Result.success(Unit)
            }
            val docRef = db.collection("posts").document(postId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.success(Unit)
            }
            docRef.update(
                mapOf(
                    field to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createStory(
        storyId: String,
        authorName: String,
        authorAvatar: String,
        authorVerified: Boolean,
        mediaType: String,
        mediaUrl: String,
        videoUrl: String?,
        caption: String,
        stickers: List<String>,
        musicTrack: String?,
        expiresAtMs: Long,
        cloudinaryPublicId: String? = null
    ): Result<Unit> {
        var docPath = "stories/$storyId"
        return try {
            val uid = requireUserId()
            require(storyId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid story ID" }
            require(!isTemporaryLocalUri(mediaUrl) && !isTemporaryLocalUri(videoUrl)) {
                "Temporary local URI cannot be stored in Firestore. Upload story media to Cloudinary first."
            }
            db.enableNetwork().await()
            val cleanType = if (mediaType == "video") "video" else "image"
            val docRef = db.collection("stories").document(storyId)
            docPath = docRef.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.take(64).ifBlank { "lyvel_user" },
                "authorAvatar" to authorAvatar.take(2048),
                "authorVerified" to authorVerified,
                "mediaType" to cleanType,
                "mediaUrl" to mediaUrl.take(2048),
                "videoUrl" to if (cleanType == "video") (videoUrl ?: mediaUrl).take(2048) else null,
                "cloudinaryPublicId" to cloudinaryPublicId?.take(256),
                "caption" to caption.take(500),
                "stickers" to stickers.take(10),
                "musicTrack" to musicTrack?.takeIf { it.isNotBlank() }?.take(120),
                "visibility" to "public",
                "likesCount" to 0L,
                "viewsCount" to 0L,
                "expiresAtMs" to expiresAtMs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementStoryCounter(storyId: String, field: String, delta: Long = 1L): Result<Unit> {
        val docPath = "stories/$storyId"
        return try {
            requireUserId()
            if (storyId.isBlank() || field !in setOf("likesCount", "viewsCount")) {
                return Result.success(Unit)
            }
            val docRef = db.collection("stories").document(storyId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.success(Unit)
            }
            docRef.update(
                mapOf(
                    field to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPostComment(
        postId: String,
        postAuthorId: String,
        authorName: String,
        authorAvatar: String,
        text: String,
        commentId: String = "c_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    ): Result<Unit> {
        val docPath = "posts/$postId/comments/$commentId"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Comment must not be empty" }

            val postRef = db.collection("posts").document(postId)
            val postSnap = postRef.get().await()
            if (!postSnap.exists()) {
                return Result.success(Unit)
            }
            val resolvedPostAuthorId = postSnap.getString("authorId").orEmpty().ifBlank { postAuthorId }
            val resolvedPostVisibility = postSnap.getString("visibility").orEmpty().ifBlank { "public" }
            val commentRef = postRef.collection("comments").document(commentId)
            val payload = mapOf(
                "postId" to postId,
                "authorId" to uid,
                "authorName" to authorName.take(64).ifBlank { "lyvel_user" },
                "authorAvatar" to authorAvatar.take(2048),
                "text" to cleanText,
                "likesCount" to 0L,
                "postVisibility" to resolvedPostVisibility,
                "postAuthorId" to resolvedPostAuthorId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.set(commentRef, payload)
                batch.update(
                    postRef,
                    mapOf(
                        "commentsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyLikedPostIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/likedPosts"
        emitAll(
            db.collection("users").document(uid).collection("likedPosts")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun fetchMyLikedPostIdsFromServer(): Result<Set<String>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/likedPosts"
        return try {
            db.enableNetwork().await()
            val snap = db.collection("users").document(uid).collection("likedPosts")
                .get(Source.SERVER)
                .await()
            Result.success(snap.documents.map { it.id }.toSet())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun setPostLikeState(
        postId: String,
        postAuthorId: String,
        likerName: String,
        likerAvatar: String,
        liked: Boolean
    ): Result<Long?> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "posts/$postId/likes/$uid"
        return try {
            require(postId.isNotBlank()) { "Invalid post ID" }
            db.enableNetwork().await()
            val postRef = db.collection("posts").document(postId)
            val likeRef = postRef.collection("likes").document(uid)
            val userLikedRef = db.collection("users").document(uid).collection("likedPosts").document(postId)
            val authoritativeCount = db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                if (!postSnap.exists()) return@runTransaction null
                val resolvedAuthorId = postSnap.getString("authorId").orEmpty().ifBlank { postAuthorId }
                val currentLikes = (postSnap.getLong("likesCount") ?: 0L).coerceAtLeast(0L)
                val likeSnap = tx.get(likeRef)
                val userLikedSnap = tx.get(userLikedRef)
                var resultingLikes = currentLikes
                if (liked) {
                    if (!likeSnap.exists()) {
                        val likePayload = mapOf(
                            "userId" to uid,
                            "postId" to postId,
                            "postAuthorId" to resolvedAuthorId,
                            "likerName" to likerName.take(64).ifBlank { "lyvel_user" },
                            "likerAvatar" to likerAvatar.take(2048),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        resultingLikes = currentLikes + 1L
                        tx.set(likeRef, likePayload)
                        tx.update(
                            postRef,
                            mapOf(
                                "likesCount" to resultingLikes,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (!userLikedSnap.exists()) {
                        tx.set(
                            userLikedRef,
                            mapOf(
                                "userId" to uid,
                                "postId" to postId,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                } else {
                    if (likeSnap.exists()) {
                        resultingLikes = (currentLikes - 1L).coerceAtLeast(0L)
                        tx.delete(likeRef)
                        tx.update(
                            postRef,
                            mapOf(
                                "likesCount" to resultingLikes,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (userLikedSnap.exists()) {
                        tx.delete(userLikedRef)
                    }
                }
                resultingLikes
            }.await()
            Result.success(authoritativeCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (liked) OperationType.CREATE else OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMyLikedCommentIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/likedComments"
        emitAll(
            db.collection("users").document(uid).collection("likedComments")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun fetchMyLikedCommentIdsFromServer(): Result<Set<String>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/likedComments"
        return try {
            db.enableNetwork().await()
            val snap = db.collection("users").document(uid).collection("likedComments")
                .get(Source.SERVER)
                .await()
            Result.success(snap.documents.map { it.id }.toSet())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun setCommentLikeState(
        postId: String,
        commentId: String,
        commentAuthorId: String,
        likerName: String,
        likerAvatar: String,
        liked: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "posts/$postId/comments/$commentId/likes/$uid"
        return try {
            require(postId.isNotBlank() && commentId.isNotBlank()) { "Invalid post/comment ID" }
            db.enableNetwork().await()
            val commentRef = db.collection("posts").document(postId).collection("comments").document(commentId)
            val likeRef = commentRef.collection("likes").document(uid)
            val userLikedRef = db.collection("users").document(uid).collection("likedComments").document(commentId)
            db.runTransaction { tx ->
                val commentSnap = tx.get(commentRef)
                if (!commentSnap.exists()) return@runTransaction
                val resolvedCommentAuthor = commentSnap.getString("authorId").orEmpty().ifBlank { commentAuthorId }
                val currentLikes = (commentSnap.getLong("likesCount") ?: 0L).coerceAtLeast(0L)
                val likeSnap = tx.get(likeRef)
                val userLikedSnap = tx.get(userLikedRef)
                if (liked) {
                    if (!likeSnap.exists()) {
                        val likePayload = mapOf(
                            "userId" to uid,
                            "postId" to postId,
                            "commentId" to commentId,
                            "commentAuthorId" to resolvedCommentAuthor,
                            "likerName" to likerName.take(64).ifBlank { "lyvel_user" },
                            "likerAvatar" to likerAvatar.take(2048),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        tx.set(likeRef, likePayload)
                        tx.update(
                            commentRef,
                            mapOf(
                                "likesCount" to (currentLikes + 1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (!userLikedSnap.exists()) {
                        tx.set(
                            userLikedRef,
                            mapOf(
                                "userId" to uid,
                                "postId" to postId,
                                "commentId" to commentId,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                } else {
                    if (likeSnap.exists()) {
                        tx.delete(likeRef)
                        tx.update(
                            commentRef,
                            mapOf(
                                "likesCount" to (currentLikes - 1L).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (userLikedSnap.exists()) {
                        tx.delete(userLikedRef)
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (liked) OperationType.CREATE else OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun startLiveSession(
        sessionId: String,
        hostUsername: String,
        hostAvatar: String,
        hostVerified: Boolean,
        title: String,
        description: String = "",
        overlayText: String = "",
        fontPreset: String = "MODERN"
    ): Result<Unit> {
        val docPath = "live_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            db.enableNetwork().await()
            val payload = mapOf(
                "hostId" to uid,
                "hostUsername" to hostUsername.take(64).ifBlank { "lyvel_user" },
                "hostAvatar" to hostAvatar.take(2048),
                "hostVerified" to hostVerified,
                "title" to title.ifBlank { "Live with $hostUsername" }.take(200),
                "description" to description.trim().take(500),
                "overlayText" to overlayText.trim().take(200),
                "fontPreset" to fontPreset.ifBlank { "MODERN" }.take(32),
                "viewersCount" to 1L,
                "reactionsCount" to 0L,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("live_sessions").document(sessionId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLiveSessionDetails(
        sessionId: String,
        title: String,
        description: String,
        overlayText: String,
        fontPreset: String
    ): Result<Unit> {
        val docPath = "live_sessions/$sessionId"
        return try {
            requireUserId()
            db.collection("live_sessions").document(sessionId).update(
                mapOf(
                    "title" to title.trim().take(200),
                    "description" to description.trim().take(500),
                    "overlayText" to overlayText.trim().take(200),
                    "fontPreset" to fontPreset.ifBlank { "MODERN" }.take(32),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLiveSessionCounter(sessionId: String, field: String, delta: Long): Result<Unit> {
        val docPath = "live_sessions/$sessionId"
        return try {
            requireUserId()
            db.collection("live_sessions").document(sessionId).update(
                mapOf(
                    field to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun endLiveSession(sessionId: String): Result<Unit> {
        val docPath = "live_sessions/$sessionId"
        return try {
            requireUserId()
            db.collection("live_sessions").document(sessionId).update(
                mapOf(
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addLiveComment(
        sessionId: String,
        senderUsername: String,
        senderAvatar: String,
        senderVerified: Boolean,
        message: String
    ): Result<Unit> {
        val commentId = "lc_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "live_sessions/$sessionId/comments/$commentId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "sessionId" to sessionId,
                "senderId" to uid,
                "senderUsername" to senderUsername.take(64).ifBlank { "lyvel_user" },
                "senderAvatar" to senderAvatar.take(2048),
                "senderVerified" to senderVerified,
                "message" to message.trim().take(500),
                "sessionActive" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("live_sessions").document(sessionId)
                .collection("comments").document(commentId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun ensureChatThreadAndSendMessage(
        thread: ChatThread,
        senderId: String,
        senderName: String,
        text: String,
        mediaUrl: String?,
        markRead: Boolean,
        mediaType: String? = null,
        cloudinaryPublicId: String? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val chatPath = "users/$uid/chats/${thread.id}"
        return try {
            require(!isTemporaryLocalUri(mediaUrl)) {
                "Temporary local URI cannot be sent in chat messages. Upload media to Cloudinary first."
            }
            db.enableNetwork().await()
            val chatRef = db.collection("users").document(uid).collection("chats").document(thread.id)
            val existingChat = chatRef.get(Source.SERVER).await()
            val nowMs = System.currentTimeMillis()
            val preview = if (text.isNotBlank()) text.take(1000) else if (mediaType == "video") "Sent a video" else "Shared photo"
            if (!existingChat.exists()) {
                val threadPayload = mapOf(
                    "userId" to uid,
                    "otherUserId" to thread.otherUser.id,
                    "otherUsername" to thread.otherUser.username.take(64),
                    "otherFullName" to thread.otherUser.fullName.take(100),
                    "otherAvatarUrl" to thread.otherUser.avatarUrl.take(2048),
                    "otherVerified" to thread.otherUser.isVerified,
                    "groupThread" to thread.isGroup,
                    "groupName" to thread.groupName?.take(120),
                    "lastMessage" to preview,
                    "lastTimestampMs" to nowMs,
                    "unreadCount" to 0L,
                    "online" to thread.isOnline,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                chatRef.set(threadPayload).await()
            } else {
                chatRef.update(
                    mapOf(
                        "lastMessage" to preview,
                        "lastTimestampMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val msgPayload = mapOf(
                "userId" to uid,
                "chatId" to thread.id,
                "senderId" to senderId,
                "senderName" to senderName.take(64),
                "text" to text.take(2000),
                "mediaUrl" to mediaUrl?.take(2048),
                "mediaType" to mediaType,
                "cloudinaryPublicId" to cloudinaryPublicId?.take(256),
                "read" to markRead,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            chatRef.collection("messages").document(msgId).set(msgPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, chatPath)
            Result.failure(e)
        }
    }

    suspend fun updateChatReadState(
        chatId: String,
        unreadCount: Long,
        messageReadUpdates: Map<String, Boolean>
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val chatPath = "users/$uid/chats/$chatId"
        return try {
            val chatRef = db.collection("users").document(uid).collection("chats").document(chatId)
            val chatSnap = chatRef.get(Source.SERVER).await()
            if (!chatSnap.exists()) return Result.success(Unit)

            val batch = db.batch()
            batch.update(
                chatRef,
                mapOf(
                    "unreadCount" to maxOf(0L, unreadCount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            messageReadUpdates.forEach { (msgId, isRead) ->
                val msgRef = chatRef.collection("messages").document(msgId)
                batch.update(
                    msgRef,
                    mapOf(
                        "read" to isRead,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, chatPath)
            Result.failure(e)
        }
    }

    // --- Shared Real-Time Messaging (/chats/{chatId}), Blocking, Reports & Public Profiles ---

    fun deterministicDmChatId(uid1: String, uid2: String): String {
        val clean1 = uid1.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "u1" }
        val clean2 = uid2.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "u2" }
        val ordered = if (clean1 <= clean2) "dm_${clean1}_${clean2}" else "dm_${clean2}_${clean1}"
        if (ordered.length <= 128) return ordered
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(ordered.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(40)
        return "dm_$digest"
    }

    fun observeSharedUserChats(): Flow<ServerSnapshotResult<ChatThread>> = flow {
        val uid = requireUserId()
        val path = "chats"
        db.enableNetwork()
        emitAll(
            db.collection(path)
                .whereArrayContains("participantIds", uid)
                .limit(100)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    val threads = snap.toObjects(FirestoreSharedChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .mapNotNull { it.toDomain(uid) }
                        .sortedByDescending { it.lastTimestamp }
                    ServerSnapshotResult(
                        items = threads,
                        isFromCache = snap.metadata.isFromCache,
                        hasPendingWrites = snap.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun fetchSharedUserChatsFromServer(): Result<List<ChatThread>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "chats"
        return try {
            db.enableNetwork().await()
            val snap = db.collection(path)
                .whereArrayContains("participantIds", uid)
                .limit(100)
                .get(Source.SERVER)
                .await()
            val list = snap.toObjects(FirestoreSharedChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .mapNotNull { it.toDomain(uid) }
                .sortedByDescending { it.lastTimestamp }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeSharedChatMessages(chatId: String): Flow<List<DirectMessage>> = flow {
        val uid = requireUserId()
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantIds", uid)
                .limit(200)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(FirestoreSharedMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                        .mapNotNull { it.toDomain(uid) }
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun fetchSharedChatMessagesFromServer(chatId: String): Result<List<DirectMessage>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "chats/$chatId/messages"
        return try {
            db.enableNetwork().await()
            val snap = db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantIds", uid)
                .limit(200)
                .get(Source.SERVER)
                .await()
            val list = snap.toObjects(FirestoreSharedMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                .mapNotNull { it.toDomain(uid) }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun ensureSharedChatAndSendMessage(
        chatId: String,
        messageId: String,
        clientId: String,
        currentUser: User,
        otherUser: UserSummary,
        text: String,
        mediaUrl: String?,
        mediaType: String? = null,
        cloudinaryPublicId: String? = null,
        isGroup: Boolean = false,
        groupName: String? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val chatPath = "chats/$chatId"
        return try {
            require(!isTemporaryLocalUri(mediaUrl)) {
                "Temporary local URI cannot be sent in chat messages. Upload media to Cloudinary first."
            }
            val cleanText = text.trim()
            require(cleanText.length <= 2000) {
                "Message cannot exceed 2000 characters."
            }
            require(cleanText.isNotEmpty() || !mediaUrl.isNullOrBlank()) {
                "Message text or media is required."
            }
            require(otherUser.id.isNotBlank() && otherUser.id != uid) {
                "Cannot send message without a valid recipient."
            }
            db.enableNetwork().await()

            val participantIds = listOf(uid, otherUser.id).distinct().sorted()
            val profilesMap = mapOf(
                uid to mapOf(
                    "username" to currentUser.username.take(64),
                    "fullName" to currentUser.fullName.ifBlank { currentUser.username }.take(100),
                    "avatarUrl" to currentUser.avatarUrl.take(2048),
                    "verified" to currentUser.isVerified
                ),
                otherUser.id to mapOf(
                    "username" to otherUser.username.take(64),
                    "fullName" to otherUser.fullName.ifBlank { otherUser.username }.take(100),
                    "avatarUrl" to otherUser.avatarUrl.take(2048),
                    "verified" to otherUser.isVerified
                )
            )
            val nowMs = System.currentTimeMillis()
            val preview = when {
                cleanText.isNotBlank() -> cleanText.take(1000)
                mediaType == "video" -> "Sent a video"
                mediaType == "audio" -> "🎤 Voice message"
                else -> "Shared photo"
            }

            val chatRef = db.collection("chats").document(chatId)
            val existingChat = chatRef.get(Source.SERVER).await()
            var chatJustCreated = false
            if (!existingChat.exists()) {
                val unreadMap = participantIds.associateWith { pId ->
                    if (pId == uid) 0L else 1L
                }
                val chatPayload = mapOf(
                    "participantIds" to participantIds,
                    "participantProfiles" to profilesMap,
                    "groupThread" to isGroup,
                    "groupName" to groupName?.take(120),
                    "lastMessage" to preview,
                    "lastSenderId" to uid,
                    "lastTimestampMs" to nowMs,
                    "unreadCounts" to unreadMap,
                    "mutedBy" to emptyList<String>(),
                    "hiddenFor" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                chatRef.set(chatPayload).await()
                chatJustCreated = true
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "lastMessage" to preview,
                    "lastSenderId" to uid,
                    "lastTimestampMs" to nowMs,
                    "participantProfiles" to profilesMap,
                    "unreadCounts.$uid" to 0L,
                    "hiddenFor" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                participantIds.filter { it != uid }.forEach { otherId ->
                    updatePayload["unreadCounts.$otherId"] = FieldValue.increment(1L)
                }
                chatRef.update(updatePayload).await()
            }

            val msgRef = chatRef.collection("messages").document(messageId)
            val existingMsgExists = if (chatJustCreated) {
                false
            } else {
                runCatching { msgRef.get(Source.SERVER).await().exists() }.getOrDefault(false)
            }
            if (!existingMsgExists) {
                val msgPayload = mapOf(
                    "chatId" to chatId,
                    "participantIds" to participantIds,
                    "senderId" to uid,
                    "senderName" to currentUser.username.take(64).ifBlank { "lyvel_user" },
                    "text" to cleanText,
                    "mediaUrl" to mediaUrl?.takeIf { it.isNotBlank() }?.take(2048),
                    "mediaType" to mediaType?.takeIf { it in setOf("image", "video", "audio") },
                    "cloudinaryPublicId" to cloudinaryPublicId?.takeIf { it.isNotBlank() }?.take(256),
                    "clientId" to clientId.take(128),
                    "read" to false,
                    "readBy" to listOf(uid),
                    "deliveredTo" to listOf(uid),
                    "deletedFor" to emptyList<String>(),
                    "deletedForEveryone" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                msgRef.set(msgPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreEx = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            Log.e(
                "LyvelChat",
                "ensureSharedChatAndSendMessage failed: chatId=$chatId, messageId=$messageId, uid=$uid, otherUserId=${otherUser.id}, code=${firestoreEx?.code}, message=${firestoreEx?.message ?: e.message}",
                e
            )
            handleFirestoreError(e, OperationType.WRITE, chatPath)
            Result.failure(e)
        }
    }

    suspend fun updateSharedChatReadState(
        chatId: String,
        unreadCount: Long,
        messageReadUpdates: Map<String, Boolean>
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val chatPath = "chats/$chatId"
        return try {
            val chatRef = db.collection("chats").document(chatId)
            val chatSnap = chatRef.get(Source.SERVER).await()
            if (!chatSnap.exists()) return Result.success(Unit)

            val batch = db.batch()
            batch.update(
                chatRef,
                mapOf(
                    "unreadCounts.$uid" to maxOf(0L, unreadCount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            messageReadUpdates.forEach { (msgId, isRead) ->
                val msgRef = chatRef.collection("messages").document(msgId)
                val msgUpdate = if (isRead) {
                    mapOf(
                        "read" to true,
                        "readBy" to FieldValue.arrayUnion(uid),
                        "deliveredTo" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf(
                        "read" to false,
                        "readBy" to FieldValue.arrayRemove(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                batch.update(msgRef, msgUpdate)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, chatPath)
            Result.failure(e)
        }
    }

    suspend fun markSharedMessagesDelivered(chatId: String, messageIds: List<String>): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (messageIds.isEmpty()) return Result.success(Unit)
        val chatPath = "chats/$chatId"
        return try {
            val chatRef = db.collection("chats").document(chatId)
            val batch = db.batch()
            messageIds.take(50).forEach { msgId ->
                batch.update(
                    chatRef.collection("messages").document(msgId),
                    mapOf(
                        "deliveredTo" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, chatPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSharedChatMute(chatId: String, mute: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val chatPath = "chats/$chatId"
        return try {
            val update = mapOf(
                "mutedBy" to if (mute) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("chats").document(chatId).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, chatPath)
            Result.failure(e)
        }
    }

    suspend fun reactToSharedMessage(chatId: String, messageId: String, emoji: String?): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val update = mapOf(
                "reactionEmoji" to (emoji ?: FieldValue.delete()),
                "reactedBy" to if (emoji != null) uid else FieldValue.delete(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedMessageForMe(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "deletedFor" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedMessageForEveryone(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to "This message was deleted",
                        "mediaUrl" to FieldValue.delete(),
                        "mediaType" to FieldValue.delete(),
                        "cloudinaryPublicId" to FieldValue.delete(),
                        "deletedForEveryone" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun hideSharedChatThread(chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "hiddenFor" to FieldValue.arrayUnion(uid),
                    "unreadCounts.$uid" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeBlockedUserIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/blockedUsers"
        emitAll(
            db.collection("users").document(uid).collection("blockedUsers")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun blockUser(blockedUserId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/blockedUsers/$blockedUserId"
        return try {
            require(blockedUserId.isNotBlank() && blockedUserId != uid) { "Invalid user to block." }
            db.enableNetwork().await()
            val payload = mapOf(
                "blockedUserId" to blockedUserId,
                "blockedByUserId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("blockedUsers").document(blockedUserId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUserId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/blockedUsers/$blockedUserId"
        return try {
            db.enableNetwork().await()
            db.collection("users").document(uid).collection("blockedUsers").document(blockedUserId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMyFollowingIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/following"
        emitAll(
            db.collection("users").document(uid).collection("following")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    fun observeMyFollowersIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/followers"
        emitAll(
            db.collection("users").document(uid).collection("followers")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun setFollowState(targetUserId: String, follow: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$targetUserId/followers/$uid"
        return try {
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Cannot follow yourself or blank user." }
            db.enableNetwork().await()
            val targetFollowerRef = db.collection("users").document(targetUserId)
                .collection("followers").document(uid)
            val myFollowingRef = db.collection("users").document(uid)
                .collection("following").document(targetUserId)

            val batch = db.batch()
            if (follow) {
                val followPayload = mapOf(
                    "followerId" to uid,
                    "targetUserId" to targetUserId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                batch.set(targetFollowerRef, followPayload)
                batch.set(myFollowingRef, followPayload)
            } else {
                batch.delete(targetFollowerRef)
                batch.delete(myFollowingRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (follow) OperationType.CREATE else OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserFollowStats(targetUserId: String): Result<UserFollowStats> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$targetUserId/followers"
        return try {
            require(targetUserId.isNotBlank()) { "Invalid user ID" }
            val followersSnap = db.collection("users").document(targetUserId)
                .collection("followers").get().await()
            val followingSnap = db.collection("users").document(targetUserId)
                .collection("following").get().await()
            val isFollowing = followersSnap.documents.any { it.id == uid }
            Result.success(
                UserFollowStats(
                    followersCount = followersSnap.size(),
                    followingCount = followingSnap.size(),
                    isFollowing = isFollowing
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun upsertPublicProfile(user: User, isOnline: Boolean = true): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "public_profiles/$uid"
        return try {
            val payload = mapOf(
                "id" to uid,
                "username" to user.username.take(64).ifBlank { "lyvel_user" },
                "fullName" to user.fullName.take(100).ifBlank { "Lyvel User" },
                "avatarUrl" to user.avatarUrl.take(2048),
                "bio" to user.bio.take(500),
                "isVerified" to user.isVerified,
                "online" to isOnline,
                "status" to if (isOnline) "online" else "offline",
                "lastSeen" to FieldValue.serverTimestamp(),
                "lastSeenMs" to System.currentTimeMillis(),
                "followersCount" to user.followersCount.toLong().coerceAtLeast(0L),
                "followingCount" to user.followingCount.toLong().coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("public_profiles").document(uid).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePublicPresence(
        online: Boolean,
        lastSeenMs: Long = System.currentTimeMillis()
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "public_profiles/$uid"
        val statusStr = if (online) "online" else "offline"
        return try {
            val publicUpdates = mapOf(
                "online" to online,
                "status" to statusStr,
                "lastSeen" to FieldValue.serverTimestamp(),
                "lastSeenMs" to lastSeenMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val userUpdates = mapOf(
                "presence" to mapOf(
                    "status" to statusStr,
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "lastSeenMs" to lastSeenMs
                ),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val publicDocRef = db.collection("public_profiles").document(uid)
            val updateRes = runCatching {
                publicDocRef.update(publicUpdates).await()
            }
            if (updateRes.isFailure) {
                val existingPublic = runCatching { publicDocRef.get().await() }.getOrNull()
                if (existingPublic == null || !existingPublic.exists()) {
                    // Only seed missing public_profiles doc, reading existing users/{uid} so edited fields aren't lost
                    val userSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
                    val authUser = auth?.currentUser
                    val rawUsername = userSnap?.getString("username")?.takeIf { it.isNotBlank() }
                        ?: authUser?.email?.substringBefore("@")?.lowercase()?.replace(Regex("[^a-z0-9_]"), "")?.ifBlank { "lyvel_user" }?.take(30)
                        ?: "lyvel_user"
                    val displayName = userSnap?.getString("fullName")?.takeIf { it.isNotBlank() }
                        ?: authUser?.displayName?.takeIf { it.isNotBlank() }
                        ?: (authUser?.email?.substringBefore("@")?.ifBlank { "Lyvel User" } ?: "Lyvel User")
                    val resolvedBio = userSnap?.getString("bio") ?: "Welcome to LYVEL - Share, Watch & Chat"
                    val resolvedAvatar = userSnap?.getString("avatarUrl")?.takeIf { it.isNotBlank() }
                        ?: authUser?.photoUrl?.toString().orEmpty()
                    val fallbackUser = User(
                        id = uid,
                        username = rawUsername,
                        fullName = displayName,
                        avatarUrl = resolvedAvatar,
                        bio = resolvedBio,
                        website = userSnap?.getString("website").orEmpty(),
                        followersCount = 0,
                        followingCount = 0,
                        postsCount = 0,
                        isVerified = userSnap?.getBoolean("isVerified") ?: (authUser?.isEmailVerified == true)
                    )
                    upsertPublicProfile(fallbackUser, isOnline = online).getOrThrow()
                }
            }
            runCatching {
                val userDocRef = db.collection("users").document(uid)
                val userUpdateRes = runCatching {
                    userDocRef.update(userUpdates).await()
                }
                if (userUpdateRes.isFailure) {
                    val existingUserDoc = runCatching { userDocRef.get().await() }.getOrNull()
                    if (existingUserDoc == null || !existingUserDoc.exists()) {
                        val authUser = auth?.currentUser
                        val email = authUser?.email.orEmpty()
                        val rawUsername = email.substringBefore("@")
                            .lowercase()
                            .replace(Regex("[^a-z0-9_]"), "")
                            .ifBlank { "user_${uid.take(6)}" }
                            .take(30)
                        val displayName = authUser?.displayName?.takeIf { it.isNotBlank() }
                            ?: (email.substringBefore("@").ifBlank { "Lyvel User" })
                        val fallbackUserDoc = hashMapOf<String, Any>(
                            "id" to uid,
                            "username" to rawUsername,
                            "fullName" to displayName.take(100),
                            "email" to email.take(256),
                            "isVerified" to (authUser?.isEmailVerified == true),
                            "presence" to mapOf(
                                "status" to statusStr,
                                "lastSeen" to FieldValue.serverTimestamp(),
                                "lastSeenMs" to lastSeenMs
                            ),
                            "notificationsEnabled" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        userDocRef.set(fallbackUserDoc, SetOptions.merge()).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeUserPresence(userId: String): Flow<Pair<Boolean, Long>> = flow {
        if (userId.isBlank()) {
            emit(Pair(false, 0L))
            return@flow
        }
        val path = "public_profiles/$userId"
        emitAll(
            db.collection("public_profiles").document(userId)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    if (!snap.exists()) {
                        Pair(false, 0L)
                    } else {
                        val profile = snap.toObject(FirestorePublicProfile::class.java)
                        val serverMs = profile?.lastSeen?.toDate()?.time ?: (profile?.lastSeenMs ?: 0L)
                        val isOnline = (profile?.status == "online") || (profile?.online == true)
                        Pair(isOnline, serverMs)
                    }
                }
                .catch { emit(Pair(false, 0L)) }
        )
    }

    fun observePublicProfiles(): Flow<List<User>> = flow {
        val uid = requireUserId()
        val path = "public_profiles"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(FirestorePublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.documentId.isNotBlank() && it.documentId != uid }
                        .map { it.toDomain() }
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun createReport(
        reportId: String,
        entityId: String,
        entityType: String,
        entityPreview: String,
        reportedByUserName: String,
        reason: String,
        targetUserId: String? = null,
        chatId: String? = null
    ): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            val uid = requireUserId()
            db.enableNetwork().await()
            val payload = mapOf(
                "entityId" to entityId.take(128).ifBlank { "unknown" },
                "entityType" to entityType.take(32),
                "entityPreview" to entityPreview.take(500),
                "reportedByUserId" to uid,
                "reportedByUserName" to reportedByUserName.take(64).ifBlank { "lyvel_user" },
                "targetUserId" to targetUserId?.takeIf { it.isNotBlank() }?.take(128),
                "chatId" to chatId?.takeIf { it.isNotBlank() }?.take(128),
                "reason" to reason.take(500).ifBlank { "Inappropriate content" },
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("reports").document(reportId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeReports(isAdmin: Boolean): Flow<List<ReportItem>> = flow {
        val uid = requireUserId()
        val path = "reports"
        val query = if (isAdmin) {
            db.collection(path).limit(100)
        } else {
            db.collection(path).whereEqualTo("reportedByUserId", uid).limit(50)
        }
        emitAll(
            query.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(FirestoreReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedByDescending { it.timestamp }
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun updateReportStatus(reportId: String, status: ReportStatus): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val updateRes = runCatching {
                db.collection("users").document(uid).update(
                    mapOf(
                        "notificationsEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (updateRes.isFailure) {
                val authUser = auth?.currentUser
                val email = authUser?.email.orEmpty()
                val rawUsername = email.substringBefore("@")
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .ifBlank { "user_${uid.take(6)}" }
                    .take(30)
                val displayName = authUser?.displayName?.takeIf { it.isNotBlank() }
                    ?: (email.substringBefore("@").ifBlank { "Lyvel User" })
                val fullDoc = hashMapOf<String, Any>(
                    "id" to uid,
                    "username" to rawUsername,
                    "fullName" to displayName.take(100),
                    "email" to email.take(256),
                    "isVerified" to (authUser?.isEmailVerified == true),
                    "notificationsEnabled" to enabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users").document(uid).set(fullDoc).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserProfileFromServer(uid: String): Result<User?> {
        val path = "users/$uid"
        return try {
            requireUserId()
            val doc = db.collection("users").document(uid).get(Source.SERVER).await()
            if (!doc.exists()) return Result.success(null)
            val uname = doc.getString("username").orEmpty()
            val email = doc.getString("email").orEmpty()
            val updatedAtMs = doc.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
            val user = User(
                id = uid,
                username = uname,
                fullName = doc.getString("fullName").orEmpty(),
                avatarUrl = doc.getString("avatarUrl").orEmpty(),
                bio = doc.getString("bio").orEmpty(),
                website = doc.getString("website").orEmpty(),
                followersCount = 0,
                followingCount = 0,
                postsCount = 0,
                isVerified = doc.getBoolean("isVerified") ?: false,
                isAdmin = isAdminIdentity(uname, email, uid),
                profileUpdatedAtMs = updatedAtMs
            )
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    data class AdminUsersSummary(
        val totalJoinedCount: Int,
        val users: List<User>
    )

    suspend fun fetchAdminUsersSummary(): Result<AdminUsersSummary> {
        return try {
            val uid = requireUserId()
            db.enableNetwork().await()
            val publicSnap = db.collection("public_profiles").limit(1000).get(Source.SERVER).await()
            val publicUsers = publicSnap.toObjects(FirestorePublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.documentId.isNotBlank() }
                .map { it.toDomain() }
                .filterNot { LyvelDemoSeeder.isForbiddenUser(it) }

            val usersById = linkedMapOf<String, User>()
            publicUsers.forEach { usersById[it.id] = it }

            // Admin can also list private /users collection to catch accounts that haven't synced public_profiles yet
            runCatching {
                val usersSnap = db.collection("users").limit(1000).get(Source.SERVER).await()
                for (doc in usersSnap.documents) {
                    val docId = doc.id
                    if (docId.isBlank()) continue
                    val uname = doc.getString("username").orEmpty()
                    val full = doc.getString("fullName").orEmpty()
                    val email = doc.getString("email").orEmpty()
                    if (LyvelDemoSeeder.isForbiddenIdentity(docId, uname, full)) continue
                    if (!usersById.containsKey(docId)) {
                        usersById[docId] = User(
                            id = docId,
                            username = uname.ifBlank { email.substringBefore("@").ifBlank { "user_${docId.take(6)}" } },
                            fullName = full.ifBlank { uname.ifBlank { "LYVEL Member" } },
                            avatarUrl = doc.getString("avatarUrl").orEmpty(),
                            bio = doc.getString("bio").orEmpty(),
                            website = doc.getString("website").orEmpty(),
                            followersCount = 0,
                            followingCount = 0,
                            postsCount = 0,
                            isVerified = doc.getBoolean("isVerified") ?: false,
                            isAdmin = isAdminIdentity(uname, email, docId)
                        )
                    }
                }
            }

            // Exclude duplicate seeded placeholders when real UID exists for the same username
            val deduped = usersById.values
                .groupBy { it.username.lowercase().ifBlank { it.id.lowercase() } }
                .values
                .map { group ->
                    group.firstOrNull { it.id != "aleckamani" && it.id != "lyveloficialdeveloper" && it.id != "juniorevyl" }
                        ?: group.first()
                }
                .filter { it.id != uid || usersById.containsKey(uid) }

            Result.success(
                AdminUsersSummary(
                    totalJoinedCount = deduped.size,
                    users = deduped
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }
    }

    fun observeSuspendedUserIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "suspended_users"
        emitAll(
            db.collection(path)
                .limit(500)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap -> snap.documents.map { it.id }.filter { it.isNotBlank() }.toSet() }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    emit(emptySet())
                }
        )
    }

    fun observeSuspendedPostIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "suspended_posts"
        emitAll(
            db.collection(path)
                .limit(500)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap -> snap.documents.map { it.id }.filter { it.isNotBlank() }.toSet() }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    emit(emptySet())
                }
        )
    }

    suspend fun setUserSuspended(
        userId: String,
        username: String,
        fullName: String,
        suspended: Boolean,
        reason: String = "Suspended by administrator"
    ): Result<Unit> {
        val path = "suspended_users/$userId"
        return try {
            requireUserId()
            require(userId.isNotBlank()) { "User ID must not be blank" }
            db.enableNetwork().await()
            val docRef = db.collection("suspended_users").document(userId)
            if (suspended) {
                docRef.set(
                    mapOf(
                        "userId" to userId,
                        "username" to username.take(64),
                        "fullName" to fullName.take(100),
                        "reason" to reason.take(300),
                        "suspendedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (suspended) OperationType.WRITE else OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setPostSuspended(
        postId: String,
        authorId: String,
        preview: String,
        suspended: Boolean
    ): Result<Unit> {
        val path = "suspended_posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID must not be blank" }
            db.enableNetwork().await()
            val docRef = db.collection("suspended_posts").document(postId)
            if (suspended) {
                docRef.set(
                    mapOf(
                        "postId" to postId,
                        "authorId" to authorId.take(128),
                        "preview" to preview.take(300),
                        "suspendedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                runCatching { db.collection("posts").document(postId).delete().await() }
            } else {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (suspended) OperationType.WRITE else OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchPublicProfileById(userId: String): Result<User?> {
        if (userId.isBlank()) return Result.success(null)
        val path = "public_profiles/$userId"
        return try {
            requireUserId()
            val doc = db.collection("public_profiles").document(userId).get().await()
            if (!doc.exists()) return Result.success(null)
            val base = doc.toObject(FirestorePublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDomain() ?: return Result.success(null)
            val stats = fetchUserFollowStats(userId).getOrNull()
            val hydrated = if (stats != null) {
                base.copy(
                    followersCount = stats.followersCount,
                    followingCount = stats.followingCount,
                    isFollowing = stats.isFollowing
                )
            } else base
            Result.success(hydrated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchFollowerUserIds(targetUserId: String): Result<List<String>> {
        val path = "users/$targetUserId/followers"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Invalid target user ID" }
            val snap = db.collection("users").document(targetUserId)
                .collection("followers")
                .limit(200)
                .get()
                .await()
            Result.success(snap.documents.map { it.id }.filter { it.isNotBlank() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchFollowingUserIds(targetUserId: String): Result<List<String>> {
        val path = "users/$targetUserId/following"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Invalid target user ID" }
            val snap = db.collection("users").document(targetUserId)
                .collection("following")
                .limit(200)
                .get()
                .await()
            Result.success(snap.documents.map { it.id }.filter { it.isNotBlank() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchPublicProfilesByIds(userIds: List<String>): Result<List<User>> {
        val distinctIds = userIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) return Result.success(emptyList())
        return try {
            requireUserId()
            val results = mutableListOf<User>()
            for (chunk in distinctIds.chunked(10)) {
                val snap = db.collection("public_profiles")
                    .whereIn(com.google.firebase.firestore.FieldPath.documentId(), chunk)
                    .get()
                    .await()
                snap.toObjects(FirestorePublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapTo(results) { it.toDomain() }
            }
            Result.success(results)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "public_profiles")
            Result.failure(e)
        }
    }

    fun observeMyNotifications(): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .limit(100)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(FirestoreUserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedByDescending { it.timestamp }
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun createUserNotification(
        recipientUserId: String,
        notificationId: String,
        type: NotificationType,
        actor: User,
        message: String,
        targetPostId: String? = null,
        targetChatId: String? = null,
        targetUserId: String? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (recipientUserId.isBlank() || recipientUserId == uid) return Result.success(Unit)
        val cleanId = notificationId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        if (cleanId.isBlank()) return Result.success(Unit)
        val path = "users/$recipientUserId/notifications/$cleanId"
        return try {
            val payload = mapOf(
                "type" to type.name,
                "actorId" to uid,
                "actorName" to actor.username.ifBlank { actor.fullName }.ifBlank { "user" }.take(64),
                "actorAvatar" to actor.avatarUrl.take(2048),
                "actorVerified" to actor.isVerified,
                "message" to message.trim().ifBlank { "interacted with you" }.take(300),
                "targetPostId" to targetPostId?.takeIf { it.isNotBlank() }?.take(128),
                "targetChatId" to targetChatId?.takeIf { it.isNotBlank() }?.take(128),
                "targetUserId" to (targetUserId ?: uid).takeIf { it.isNotBlank() }?.take(128),
                "read" to false,
                "createdAtMs" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val ref = db.collection("users").document(recipientUserId)
                .collection("notifications").document(cleanId)
            val existing = runCatching { ref.get(Source.SERVER).await() }.getOrNull()
            if (existing != null && existing.exists()) {
                val updatePayload = payload.toMutableMap().apply { remove("createdAt") }
                ref.update(updatePayload).await()
            } else {
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationsRead(notificationIds: List<String>): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanIds = notificationIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return Result.success(Unit)
        val path = "users/$uid/notifications"
        return try {
            for (chunk in cleanIds.chunked(200)) {
                val batch = db.batch()
                chunk.forEach { nid ->
                    val ref = db.collection("users").document(uid).collection("notifications").document(nid)
                    batch.update(
                        ref,
                        mapOf(
                            "read" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cleanupForbiddenDataAndSeedRealDemo(): Result<Unit> {
        return try {
            val currentAuthUser = auth?.currentUser ?: return Result.success(Unit)
            val currentEmail = currentAuthUser.email.orEmpty()
            val isAdminUser = currentEmail.equals("juniorevyl@gmail.com", ignoreCase = true) ||
                currentEmail.equals("lyveloficialdeveloper@lyvel.app", ignoreCase = true)
            if (!isAdminUser) {
                return Result.success(Unit)
            }

            val isDevLoggedIn = currentEmail.equals("lyveloficialdeveloper@lyvel.app", ignoreCase = true)
            val devAuthorId = if (isDevLoggedIn && currentAuthUser.uid.isNotBlank()) {
                currentAuthUser.uid
            } else {
                "lyveloficialdeveloper"
            }
            val lyvelLogoUri = LyvelDemoSeeder.LYVEL_LOGO_URI

            // 1. Delete forbidden or legacy placeholder posts from Firestore
            runCatching {
                val postsSnap = db.collection("posts").get().await()
                for (doc in postsSnap.documents) {
                    val caption = doc.getString("caption").orEmpty().lowercase()
                    val videoUrl = doc.getString("videoUrl").orEmpty().lowercase()
                    val mediaUrl = doc.getString("mediaUrl").orEmpty().lowercase()
                    val authorName = doc.getString("authorName").orEmpty().lowercase()
                    val authorId = doc.getString("authorId").orEmpty().lowercase()
                    val isForbidden = doc.id.startsWith("demo_post_") ||
                        caption.contains("realbazzy") || caption.contains("bazzy") ||
                        caption.contains("saloon") || caption.contains("tiktok") ||
                        caption.contains("watermark") || caption.contains("test") ||
                        caption.contains("preview") ||
                        videoUrl.contains("realbazzy") || videoUrl.contains("tiktok") ||
                        videoUrl.contains("saloon") ||
                        mediaUrl.contains("realbazzy") || mediaUrl.contains("tiktok") ||
                        authorName.contains("bazzy") || authorName.contains("test") ||
                        authorName.contains("unknown") ||
                        authorId == "testlyvel" || authorId.contains("test")
                    if (isForbidden) {
                        runCatching { doc.reference.delete().await() }
                    }
                }
            }

            // 2. Delete user "testlyvel" and any test users from Firestore
            var hasRealAleckProfile = false
            runCatching {
                val profilesSnap = db.collection("public_profiles").get().await()
                for (pDoc in profilesSnap.documents) {
                    val pId = pDoc.id.lowercase()
                    val pUsername = pDoc.getString("username").orEmpty().lowercase()
                    val pName = pDoc.getString("fullName").orEmpty().lowercase()
                    if (pUsername == "aleckamani" && pId != "aleckamani") {
                        hasRealAleckProfile = true
                        if (pName.isBlank() || pName.contains("test")) {
                            runCatching {
                                pDoc.reference.update(
                                    mapOf(
                                        "fullName" to "Alex Amani",
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }
                    }
                    if (pId == "testlyvel" || pUsername == "testlyvel" ||
                        pId.contains("test") || pUsername.contains("test") || pName.contains("test") ||
                        pName.contains("unknown")
                    ) {
                        runCatching { pDoc.reference.delete().await() }
                        runCatching { db.collection("users").document(pDoc.id).delete().await() }
                        if (pUsername.isNotBlank()) {
                            runCatching { db.collection("usernames").document(pUsername).delete().await() }
                        }
                    }
                }
            }

            // 3. Ensure lyveloficialdeveloper public profile exists without overwriting user-edited fields
            runCatching {
                val devPublicRef = db.collection("public_profiles").document(devAuthorId)
                val existingPublic = runCatching { devPublicRef.get().await() }.getOrNull()
                if (existingPublic == null || !existingPublic.exists()) {
                    val devProfileData = mapOf(
                        "id" to devAuthorId,
                        "username" to "lyveloficialdeveloper",
                        "fullName" to "LYVEL Developer",
                        "avatarUrl" to lyvelLogoUri,
                        "bio" to "Kenya • On Lyvel - Welcome to LYVEL",
                        "isVerified" to true,
                        "online" to true,
                        "status" to "online",
                        "lastSeen" to FieldValue.serverTimestamp(),
                        "lastSeenMs" to System.currentTimeMillis(),
                        "followersCount" to 450L,
                        "followingCount" to 18L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    devPublicRef.set(devProfileData, SetOptions.merge()).await()
                }
            }
            if (isDevLoggedIn && devAuthorId != "lyveloficialdeveloper") {
                runCatching { db.collection("public_profiles").document("lyveloficialdeveloper").delete().await() }
                runCatching {
                    val devUserRef = db.collection("users").document(devAuthorId)
                    val existingDevUser = runCatching { devUserRef.get().await() }.getOrNull()
                    if (existingDevUser == null || !existingDevUser.exists()) {
                        devUserRef.set(
                            mapOf(
                                "id" to devAuthorId,
                                "username" to "lyveloficialdeveloper",
                                "fullName" to "LYVEL Developer",
                                "avatarUrl" to lyvelLogoUri,
                                "bio" to "Kenya • On Lyvel - Welcome to LYVEL",
                                "isVerified" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            ),
                            SetOptions.merge()
                        ).await()
                    }
                }
            }

            // 4. Ensure aleckamani public profile exists (avoid duplicate if real user already exists)
            if (hasRealAleckProfile) {
                runCatching { db.collection("public_profiles").document("aleckamani").delete().await() }
            } else {
                val alexProfileData = mapOf(
                    "id" to "aleckamani",
                    "username" to "aleckamani",
                    "fullName" to "Alex Amani",
                    "avatarUrl" to "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
                    "bio" to "Creator & Photographer in Mombasa, Kenya 🇰🇪",
                    "isVerified" to false,
                    "online" to false,
                    "status" to "offline",
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "lastSeenMs" to System.currentTimeMillis() - 3600_000L,
                    "followersCount" to 890L,
                    "followingCount" to 112L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                runCatching {
                    db.collection("public_profiles").document("aleckamani").set(alexProfileData, SetOptions.merge()).await()
                }
            }

            // 5. Ensure lyvel_official public profile exists in Firestore
            val officialProfileData = mapOf(
                "id" to "lyvel_official",
                "username" to "lyvel_official",
                "fullName" to "LYVEL Official",
                "avatarUrl" to "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80",
                "bio" to "Welcome to LYVEL - Share, Watch & Chat",
                "isVerified" to true,
                "online" to true,
                "status" to "online",
                "lastSeen" to FieldValue.serverTimestamp(),
                "lastSeenMs" to System.currentTimeMillis(),
                "followersCount" to 1250L,
                "followingCount" to 42L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            runCatching {
                db.collection("public_profiles").document("lyvel_official").set(officialProfileData, SetOptions.merge()).await()
            }

            // 5b. Ensure username lookups exist for clean creator logins
            runCatching {
                val creatorsToSeed = listOf(
                    Triple("aleckamani", "aleckamani@gmail.com", "aleckamani@lyvel.app"),
                    Triple("juniorevyl", "juniorevyl@gmail.com", "juniorevyl@lyvel.app"),
                    Triple("lyveloficialdeveloper", "lyveloficialdeveloper@lyvel.app", null),
                    Triple("lyvel_official", "lyvel_official@lyvel.app", null)
                )
                for ((uName, email, altEmail) in creatorsToSeed) {
                    val map = mutableMapOf<String, Any>(
                        "uid" to uName,
                        "email" to email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (altEmail != null) map["altEmail"] = altEmail
                    db.collection("usernames").document(uName).set(map, SetOptions.merge()).await()
                }
            }

            // 6. Seed the 3 original posts for lyvel_official and 3 posts for lyveloficialdeveloper
            for (post in LyvelDemoSeeder.demoPosts) {
                val resolvedAuthorId = if (post.authorId == "lyveloficialdeveloper") devAuthorId else post.authorId
                val resolvedAvatar = if (post.authorId == "lyveloficialdeveloper") lyvelLogoUri else post.authorAvatar
                runCatching {
                    val docRef = db.collection("posts").document(post.id)
                    val existingSnap = runCatching { docRef.get().await() }.getOrNull()
                    if (existingSnap == null || !existingSnap.exists()) {
                        val postMap = hashMapOf<String, Any>(
                            "authorId" to resolvedAuthorId,
                            "authorName" to post.authorName,
                            "authorAvatar" to resolvedAvatar,
                            "authorVerified" to post.isAuthorVerified,
                            "type" to post.type,
                            "mediaUrl" to post.mediaUrl,
                            "caption" to post.caption,
                            "hashtags" to post.hashtags,
                            "location" to (post.location ?: "Kenya"),
                            "visibility" to "public",
                            "likesCount" to post.likesCount.toLong(),
                            "commentsCount" to post.commentsCount.toLong(),
                            "sharesCount" to post.sharesCount.toLong(),
                            "repostsCount" to post.repostsCount.toLong(),
                            "viewsCount" to post.viewsCount,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        post.videoUrl?.takeIf { it.isNotBlank() }?.let { postMap["videoUrl"] = it }
                        docRef.set(postMap).await()
                    } else {
                        val existingVideo = existingSnap.getString("videoUrl").orEmpty()
                        val existingMedia = existingSnap.getString("mediaUrl").orEmpty()
                        val needsVideoFix = post.videoUrl != null &&
                            (existingVideo.isBlank() ||
                                existingVideo.contains("mixkit", ignoreCase = true) ||
                                existingVideo.contains("commondatastorage", ignoreCase = true))
                        val needsPhotoFix = existingMedia.contains("1544735716") || existingMedia.contains("1506744038136")
                        if (needsVideoFix || needsPhotoFix) {
                            val updateFields = mutableMapOf<String, Any>(
                                "mediaUrl" to post.mediaUrl,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                            if (post.videoUrl != null) {
                                updateFields["videoUrl"] = post.videoUrl
                            }
                            docRef.update(updateFields).await()
                        }
                    }
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.w("LyvelCleanup", "Cleanup error: ${e.message}")
            Result.failure(e)
        }
    }

    // --- LYVEL School Study Groups ---

    fun observeStudyGroups(): Flow<List<StudyGroup>> = flow {
        val uid = requireUserId()
        val path = "study_groups"
        emitAll(
            db.collection("study_groups")
                .limit(60)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(FirestoreStudyGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain(uid) }
                        .sortedByDescending { it.lastTimestamp }
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun createStudyGroup(group: StudyGroup): Result<Unit> {
        val docPath = "study_groups/${group.id}"
        return try {
            val uid = requireUserId()
            require(group.id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid study group ID" }
            val validSubject = group.subjectKey.trim().lowercase()
                .takeIf { it in setOf("kcse", "kiswahili", "maths", "school", "business", "farming", "tech") }
                ?: "kcse"
            db.enableNetwork().await()
            val payload = mapOf(
                "name" to group.name.trim().take(100).ifBlank { "Study Group" },
                "schoolName" to group.schoolName.trim().take(100).ifBlank { "Kenyan Schools" },
                "subjectKey" to validSubject,
                "subjectLabel" to LyvelSchoolData.subjectLabelForKey(validSubject).take(32),
                "level" to group.level.trim().take(64).ifBlank { "KCSE / High School" },
                "description" to group.description.trim().take(400),
                "creatorId" to uid,
                "memberIds" to (group.memberIds + uid).distinct().take(500),
                "membersCount" to maxOf(group.membersCount.toLong(), 1L),
                "lastMessage" to group.lastMessage.take(500),
                "lastTimestampMs" to group.lastTimestamp.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("study_groups").document(group.id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleJoinStudyGroup(group: StudyGroup, join: Boolean): Result<Unit> {
        val docPath = "study_groups/${group.id}"
        return try {
            val uid = requireUserId()
            db.enableNetwork().await()
            val ref = db.collection("study_groups").document(group.id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                if (!join) return Result.success(Unit)
                val validSubject = group.subjectKey.trim().lowercase()
                    .takeIf { it in setOf("kcse", "kiswahili", "maths", "school", "business", "farming", "tech") }
                    ?: "kcse"
                val seededMembers = (group.memberIds + uid).distinct().take(500)
                val payload = mapOf(
                    "name" to group.name.trim().take(100).ifBlank { "Study Group" },
                    "schoolName" to group.schoolName.trim().take(100).ifBlank { "Kenyan Schools" },
                    "subjectKey" to validSubject,
                    "subjectLabel" to LyvelSchoolData.subjectLabelForKey(validSubject).take(32),
                    "level" to group.level.trim().take(64).ifBlank { "KCSE / High School" },
                    "description" to group.description.trim().take(400),
                    "creatorId" to uid,
                    "memberIds" to seededMembers,
                    "membersCount" to maxOf(group.membersCount.toLong() + 1L, seededMembers.size.toLong()),
                    "lastMessage" to group.lastMessage.take(500),
                    "lastTimestampMs" to group.lastTimestamp.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                db.runTransaction { tx ->
                    val currentSnap = tx.get(ref)
                    if (!currentSnap.exists()) return@runTransaction Unit
                    val currentMembers = (currentSnap.get("memberIds") as? List<*>)
                        ?.filterIsInstance<String>()
                        .orEmpty()
                    val currentCount = (currentSnap.getLong("membersCount") ?: currentMembers.size.toLong()).coerceAtLeast(0L)
                    val updatedMembers = if (join) {
                        (currentMembers + uid).distinct().take(500)
                    } else {
                        currentMembers.filterNot { it == uid }
                    }
                    val nextCount = when {
                        join && !currentMembers.contains(uid) -> currentCount + 1L
                        !join && currentMembers.contains(uid) -> (currentCount - 1L).coerceAtLeast(0L)
                        else -> currentCount
                    }
                    tx.update(
                        ref,
                        mapOf(
                            "memberIds" to updatedMembers,
                            "membersCount" to nextCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    Unit
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeStudyGroupMessages(groupId: String): Flow<List<StudyGroupMessage>> = flow {
        val uid = requireUserId()
        val path = "study_groups/$groupId/messages"
        emitAll(
            db.collection("study_groups").document(groupId).collection("messages")
                .limit(150)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(FirestoreStudyGroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedBy { it.timestamp }
                }
                .catch { error ->
                    val unwrapped = unwrapSnapshotError(error, OperationType.LIST, path, uid)
                    if (unwrapped is CancellationException) throw unwrapped
                    throw unwrapped
                }
        )
    }

    suspend fun sendStudyGroupMessage(
        group: StudyGroup,
        messageId: String,
        senderName: String,
        senderAvatar: String,
        text: String
    ): Result<Unit> {
        val docPath = "study_groups/${group.id}/messages/$messageId"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Message must not be empty" }
            db.enableNetwork().await()
            val groupRef = db.collection("study_groups").document(group.id)
            val snap = groupRef.get().await()
            val nowMs = System.currentTimeMillis()
            if (!snap.exists()) {
                toggleJoinStudyGroup(group, join = true).getOrThrow()
            }
            val msgRef = groupRef.collection("messages").document(messageId)
            val msgPayload = mapOf(
                "groupId" to group.id,
                "senderId" to uid,
                "senderName" to senderName.take(64).ifBlank { "lyvel_student" },
                "senderAvatar" to senderAvatar.take(2048),
                "text" to cleanText,
                "timestampMs" to nowMs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.set(msgRef, msgPayload)
                batch.update(
                    groupRef,
                    mapOf(
                        "lastMessage" to cleanText.take(500),
                        "lastTimestampMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
