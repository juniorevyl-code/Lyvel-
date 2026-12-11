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
        val resolvedType = if (type == "video" || !videoUrl.isNullOrBlank()) "video" else "image"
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
    val postVisibility: String = "public",
    val postAuthorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain() = Comment(
        id = id,
        postId = postId,
        authorId = authorId,
        authorName = authorName,
        authorAvatar = authorAvatar,
        text = text,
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
    val online: Boolean = true,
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
        isOnline = online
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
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
        cloudinaryPublicId: String? = null
    ): Result<Unit> {
        var docPath = "posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid post ID" }
            require(!isTemporaryLocalUri(mediaUrl) && !isTemporaryLocalUri(videoUrl)) {
                "Temporary local URI cannot be stored in Firestore. Upload media to Cloudinary first."
            }
            db.enableNetwork().await()
            val cleanType = if (type == "video") "video" else "image"
            val validLearnCategory = learnCategory?.trim()?.lowercase()
                ?.takeIf { it in setOf("school", "business", "farming", "tech") }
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
            val updates = mapOf(
                "fullName" to fullName.take(64).ifBlank { "Lyvel User" },
                "bio" to bio.take(500),
                "website" to website.take(200),
                "avatarUrl" to avatarUrl.take(2048),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).update(updates).await()
            Result.success(Unit)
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
            db.collection("posts").document(postId).update(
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
            db.collection("stories").document(storyId).update(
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
        text: String
    ): Result<Unit> {
        val commentId = "c_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "posts/$postId/comments/$commentId"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Comment must not be empty" }

            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document(commentId)
            val payload = mapOf(
                "postId" to postId,
                "authorId" to uid,
                "authorName" to authorName.take(64).ifBlank { "lyvel_user" },
                "authorAvatar" to authorAvatar.take(2048),
                "text" to cleanText,
                "postVisibility" to "public",
                "postAuthorId" to postAuthorId,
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

    suspend fun startLiveSession(
        sessionId: String,
        hostUsername: String,
        hostAvatar: String,
        hostVerified: Boolean,
        title: String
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
}
