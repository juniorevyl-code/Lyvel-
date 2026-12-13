package com.example.media

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.FirestoreSocialDataSource
import com.example.model.DirectMessage
import com.example.model.MessageSendStatus
import com.example.model.Post
import com.example.model.Reel
import com.example.model.Story
import com.example.model.User
import com.example.model.UserSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

private const val QUEUE_TAG = "LyvelPendingQueue"
private const val UNIQUE_UPLOAD_WORK_NAME = "lyvel_media_upload_queue"

enum class PendingUploadKind {
    POST,
    STORY,
    CHAT_MEDIA
}

enum class PendingUploadStatus {
    QUEUED,
    UPLOADING,
    FAILED
}

data class PendingMediaUpload(
    val id: String,
    val kind: PendingUploadKind,
    val localFilePath: String,
    val isVideo: Boolean,
    val cloudinaryFolder: String,
    val cloudName: String = DEFAULT_CLOUDINARY_CLOUD_NAME,
    val uploadPreset: String = DEFAULT_CLOUDINARY_UPLOAD_PRESET,
    val status: PendingUploadStatus = PendingUploadStatus.QUEUED,
    val errorMessage: String = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE,
    val attempts: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis(),
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val authorVerified: Boolean = false,
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val location: String? = null,
    val alsoAddReel: Boolean = false,
    val learnCategory: String? = null,
    val isAgeRestricted: Boolean = false,
    val stickers: List<String> = emptyList(),
    val musicTrack: String? = null,
    val expiresAtMs: Long = 0L,
    val chatId: String? = null,
    val otherUserId: String? = null,
    val otherUsername: String? = null,
    val otherFullName: String? = null,
    val otherAvatarUrl: String? = null,
    val otherVerified: Boolean = false,
    val isGroupChat: Boolean = false,
    val groupName: String? = null,
    val fontPreset: String? = null,
    val textBackgroundPreset: String? = null
)

sealed class CompletedUploadResult {
    data class PostCreated(
        val uploadId: String,
        val post: Post,
        val alsoAddReel: Boolean,
        val reel: Reel?,
        val writtenToCloud: Boolean
    ) : CompletedUploadResult()

    data class StoryCreated(
        val uploadId: String,
        val story: Story,
        val writtenToCloud: Boolean
    ) : CompletedUploadResult()

    data class ChatMediaSent(
        val uploadId: String,
        val chatId: String,
        val message: DirectMessage,
        val writtenToCloud: Boolean
    ) : CompletedUploadResult()
}

data class QueueProcessOutcome(
    val processedCount: Int,
    val succeededCount: Int,
    val needsNetworkRetry: Boolean
)

object PendingUploadQueueStore {
    private const val PREFS_NAME = "lyvel_pending_uploads_store"
    private const val KEY_ITEMS = "pending_uploads_json"
    private const val DIR_NAME = "pending_uploads"

    fun getUploadsDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun copyToDurableFile(
        context: Context,
        sourceFile: File,
        uploadId: String,
        isVideo: Boolean
    ): File {
        val ext = if (isVideo) "mp4" else "jpg"
        val destFile = File(getUploadsDir(context), "${uploadId}.$ext")
        if (sourceFile.absolutePath == destFile.absolutePath && destFile.exists()) {
            return destFile
        }
        sourceFile.inputStream().use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        }
        return destFile
    }

    fun copyUriToDurableFile(
        context: Context,
        uri: Uri,
        uploadId: String,
        isVideo: Boolean
    ): File {
        val ext = if (isVideo) "mp4" else "jpg"
        val destFile = File(getUploadsDir(context), "${uploadId}.$ext")
        context.applicationContext.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Unable to read selected media file.")
        return destFile
    }

    fun deleteDurableFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    @Synchronized
    fun loadItems(context: Context): List<PendingMediaUpload> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val hashtagsList = buildList {
                        val arr = obj.optJSONArray("hashtags")
                        if (arr != null) {
                            for (j in 0 until arr.length()) add(arr.optString(j))
                        }
                    }
                    val stickersList = buildList {
                        val arr = obj.optJSONArray("stickers")
                        if (arr != null) {
                            for (j in 0 until arr.length()) add(arr.optString(j))
                        }
                    }
                    val kind = runCatching {
                        PendingUploadKind.valueOf(obj.optString("kind", PendingUploadKind.POST.name))
                    }.getOrDefault(PendingUploadKind.POST)
                    val status = runCatching {
                        PendingUploadStatus.valueOf(obj.optString("status", PendingUploadStatus.QUEUED.name))
                    }.getOrDefault(PendingUploadStatus.QUEUED)

                    add(
                        PendingMediaUpload(
                            id = obj.getString("id"),
                            kind = kind,
                            localFilePath = obj.optString("localFilePath", ""),
                            isVideo = obj.optBoolean("isVideo", false),
                            cloudinaryFolder = obj.optString("cloudinaryFolder", "lyvel_posts"),
                            cloudName = obj.optString("cloudName", DEFAULT_CLOUDINARY_CLOUD_NAME),
                            uploadPreset = obj.optString("uploadPreset", DEFAULT_CLOUDINARY_UPLOAD_PRESET),
                            status = status,
                            errorMessage = obj.optString("errorMessage", MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE)
                                .ifBlank { MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE },
                            attempts = obj.optInt("attempts", 0),
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                            authorId = obj.optString("authorId", ""),
                            authorName = obj.optString("authorName", ""),
                            authorAvatar = obj.optString("authorAvatar", ""),
                            authorVerified = obj.optBoolean("authorVerified", false),
                            caption = obj.optString("caption", ""),
                            hashtags = hashtagsList,
                            location = obj.optString("location", "").takeIf { it.isNotBlank() },
                            alsoAddReel = obj.optBoolean("alsoAddReel", false),
                            learnCategory = obj.optString("learnCategory", "").takeIf { it.isNotBlank() },
                            isAgeRestricted = obj.optBoolean("isAgeRestricted", false),
                            stickers = stickersList,
                            musicTrack = obj.optString("musicTrack", "").takeIf { it.isNotBlank() },
                            expiresAtMs = obj.optLong("expiresAtMs", 0L),
                            chatId = obj.optString("chatId", "").takeIf { it.isNotBlank() },
                            otherUserId = obj.optString("otherUserId", "").takeIf { it.isNotBlank() },
                            otherUsername = obj.optString("otherUsername", "").takeIf { it.isNotBlank() },
                            otherFullName = obj.optString("otherFullName", "").takeIf { it.isNotBlank() },
                            otherAvatarUrl = obj.optString("otherAvatarUrl", "").takeIf { it.isNotBlank() },
                            otherVerified = obj.optBoolean("otherVerified", false),
                            isGroupChat = obj.optBoolean("isGroupChat", false),
                            groupName = obj.optString("groupName", "").takeIf { it.isNotBlank() },
                            fontPreset = obj.optString("fontPreset", "").takeIf { it.isNotBlank() },
                            textBackgroundPreset = obj.optString("textBackgroundPreset", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }.sortedBy { it.createdAtMs }
        }.getOrElse { e ->
            Log.w(QUEUE_TAG, "Failed to parse pending upload queue: ${e.message}")
            emptyList()
        }
    }

    @Synchronized
    fun upsertItem(context: Context, item: PendingMediaUpload): List<PendingMediaUpload> {
        val current = loadItems(context).filterNot { it.id == item.id }
        val updated = (current + item).sortedBy { it.createdAtMs }
        persist(context, updated)
        return updated
    }

    @Synchronized
    fun updateStatus(
        context: Context,
        uploadId: String,
        status: PendingUploadStatus,
        errorMessage: String,
        incrementAttempts: Boolean = false
    ): List<PendingMediaUpload> {
        val updated = loadItems(context).map { item ->
            if (item.id == uploadId) {
                item.copy(
                    status = status,
                    errorMessage = errorMessage,
                    attempts = if (incrementAttempts) item.attempts + 1 else item.attempts
                )
            } else item
        }
        persist(context, updated)
        return updated
    }

    @Synchronized
    fun removeItem(context: Context, uploadId: String, deleteFile: Boolean = true): List<PendingMediaUpload> {
        val existing = loadItems(context)
        val removed = existing.firstOrNull { it.id == uploadId }
        if (deleteFile) {
            deleteDurableFile(removed?.localFilePath)
        }
        val updated = existing.filterNot { it.id == uploadId }
        persist(context, updated)
        return updated
    }

    @Synchronized
    fun clearAll(context: Context, deleteFiles: Boolean = true) {
        if (deleteFiles) {
            loadItems(context).forEach { deleteDurableFile(it.localFilePath) }
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_ITEMS).commit()
    }

    private fun persist(context: Context, items: List<PendingMediaUpload>) {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("kind", item.kind.name)
                put("localFilePath", item.localFilePath)
                put("isVideo", item.isVideo)
                put("cloudinaryFolder", item.cloudinaryFolder)
                put("cloudName", item.cloudName)
                put("uploadPreset", item.uploadPreset)
                put("status", item.status.name)
                put("errorMessage", item.errorMessage)
                put("attempts", item.attempts)
                put("createdAtMs", item.createdAtMs)
                put("authorId", item.authorId)
                put("authorName", item.authorName)
                put("authorAvatar", item.authorAvatar)
                put("authorVerified", item.authorVerified)
                put("caption", item.caption)
                put("hashtags", JSONArray(item.hashtags))
                put("location", item.location ?: "")
                put("alsoAddReel", item.alsoAddReel)
                put("learnCategory", item.learnCategory ?: "")
                put("isAgeRestricted", item.isAgeRestricted)
                put("stickers", JSONArray(item.stickers))
                put("musicTrack", item.musicTrack ?: "")
                put("expiresAtMs", item.expiresAtMs)
                put("chatId", item.chatId ?: "")
                put("otherUserId", item.otherUserId ?: "")
                put("otherUsername", item.otherUsername ?: "")
                put("otherFullName", item.otherFullName ?: "")
                put("otherAvatarUrl", item.otherAvatarUrl ?: "")
                put("otherVerified", item.otherVerified)
                put("isGroupChat", item.isGroupChat)
                put("groupName", item.groupName ?: "")
                put("fontPreset", item.fontPreset ?: "")
                put("textBackgroundPreset", item.textBackgroundPreset ?: "")
            }
            array.put(obj)
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ITEMS, array.toString()).commit()
    }
}

object PendingUploadCoordinator {
    private val queueMutex = Mutex()
    private val coordinatorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _queueFlow = MutableStateFlow<List<PendingMediaUpload>>(emptyList())
    val queueFlow: StateFlow<List<PendingMediaUpload>> = _queueFlow.asStateFlow()

    private val _completedEvents = MutableSharedFlow<CompletedUploadResult>(extraBufferCapacity = 32)
    val completedEvents: SharedFlow<CompletedUploadResult> = _completedEvents.asSharedFlow()

    fun refreshQueue(context: Context): List<PendingMediaUpload> {
        val items = PendingUploadQueueStore.loadItems(context)
        _queueFlow.value = items
        return items
    }

    fun enqueue(context: Context, item: PendingMediaUpload) {
        val updated = PendingUploadQueueStore.upsertItem(context, item)
        _queueFlow.value = updated
        scheduleWorker(context)
    }

    fun dismiss(context: Context, uploadId: String) {
        val updated = PendingUploadQueueStore.removeItem(context, uploadId, deleteFile = true)
        _queueFlow.value = updated
    }

    fun scheduleWorker(context: Context) {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val workRequest = OneTimeWorkRequestBuilder<MediaUploadWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_UPLOAD_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
        }.onFailure { err ->
            Log.d(QUEUE_TAG, "WorkManager scheduling skipped/unavailable: ${err.message}")
        }
    }

    fun processPendingQueueAsync(context: Context, targetUploadId: String? = null) {
        val appCtx = context.applicationContext
        coordinatorScope.launch {
            processPendingQueue(appCtx, targetUploadId)
        }
    }

    suspend fun processPendingQueue(
        context: Context,
        targetUploadId: String? = null
    ): QueueProcessOutcome = queueMutex.withLock {
        val appCtx = context.applicationContext
        val allItems = PendingUploadQueueStore.loadItems(appCtx)
        val candidates = if (targetUploadId != null) {
            allItems.filter { it.id == targetUploadId }
        } else {
            allItems.filter { it.status == PendingUploadStatus.QUEUED }
        }

        if (candidates.isEmpty()) {
            _queueFlow.value = allItems
            return QueueProcessOutcome(0, 0, needsNetworkRetry = false)
        }

        if (!MediaUploadHelper.hasActiveInternet(appCtx)) {
            if (targetUploadId != null) {
                _queueFlow.value = PendingUploadQueueStore.updateStatus(
                    context = appCtx,
                    uploadId = targetUploadId,
                    status = PendingUploadStatus.QUEUED,
                    errorMessage = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE,
                    incrementAttempts = false
                )
            } else {
                _queueFlow.value = allItems
            }
            scheduleWorker(appCtx)
            return QueueProcessOutcome(0, 0, needsNetworkRetry = true)
        }

        var processed = 0
        var succeeded = 0
        var needsNetworkRetry = false

        for (item in candidates) {
            val localFile = File(item.localFilePath)
            if (!localFile.exists()) {
                _queueFlow.value = PendingUploadQueueStore.removeItem(appCtx, item.id, deleteFile = false)
                continue
            }

            processed++
            _queueFlow.value = PendingUploadQueueStore.updateStatus(
                context = appCtx,
                uploadId = item.id,
                status = PendingUploadStatus.UPLOADING,
                errorMessage = "Retrying upload...",
                incrementAttempts = true
            )

            try {
                val uploadResult = if (item.isVideo) {
                    MediaUploadHelper.uploadVideoToCloudinary(
                        context = appCtx,
                        localVideoFile = localFile,
                        folder = item.cloudinaryFolder
                    )
                } else {
                    MediaUploadHelper.uploadImageToCloudinary(
                        context = appCtx,
                        localImageFile = localFile,
                        folder = item.cloudinaryFolder
                    )
                }

                val completedEvent = persistCompletedUpload(appCtx, item, uploadResult)
                _queueFlow.value = PendingUploadQueueStore.removeItem(appCtx, item.id, deleteFile = true)
                _completedEvents.tryEmit(completedEvent)
                succeeded++
            } catch (e: Exception) {
                val isNet = MediaUploadHelper.isNetworkError(e)
                val friendlyMsg = MediaUploadHelper.friendlyUploadErrorMessage(e)
                _queueFlow.value = PendingUploadQueueStore.updateStatus(
                    context = appCtx,
                    uploadId = item.id,
                    status = if (isNet) PendingUploadStatus.QUEUED else PendingUploadStatus.FAILED,
                    errorMessage = friendlyMsg,
                    incrementAttempts = false
                )
                if (isNet) {
                    needsNetworkRetry = true
                }
            }
        }

        if (needsNetworkRetry) {
            scheduleWorker(appCtx)
        }

        QueueProcessOutcome(
            processedCount = processed,
            succeededCount = succeeded,
            needsNetworkRetry = needsNetworkRetry
        )
    }

    private suspend fun persistCompletedUpload(
        context: Context,
        item: PendingMediaUpload,
        uploadResult: CloudinaryMediaResult
    ): CompletedUploadResult {
        val currentFirebaseUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        val dataSource = if (!currentFirebaseUid.isNullOrBlank()) {
            runCatching { FirestoreSocialDataSource(context) }.getOrNull()
        } else null
        val resolvedAuthorId = currentFirebaseUid ?: item.authorId.ifBlank { "user_me" }

        return when (item.kind) {
            PendingUploadKind.POST -> {
                var writtenToCloud = false
                if (dataSource != null) {
                    dataSource.createPost(
                        postId = item.id,
                        authorName = item.authorName.ifBlank { "lyvel_user" },
                        authorAvatar = item.authorAvatar,
                        authorVerified = item.authorVerified,
                        type = if (item.isVideo) "video" else "image",
                        mediaUrl = uploadResult.secureUrl,
                        videoUrl = if (item.isVideo) uploadResult.secureUrl else null,
                        caption = item.caption,
                        hashtags = item.hashtags,
                        location = item.location,
                        learnCategory = item.learnCategory,
                        ageRestricted = item.isAgeRestricted,
                        cloudinaryPublicId = uploadResult.publicId,
                        fontPreset = item.fontPreset,
                        textBackgroundPreset = item.textBackgroundPreset
                    ).getOrThrow()
                    writtenToCloud = true
                }
                val post = Post(
                    id = item.id,
                    authorId = resolvedAuthorId,
                    authorName = item.authorName.ifBlank { "lyvel_user" },
                    authorAvatar = item.authorAvatar,
                    isAuthorVerified = item.authorVerified,
                    type = if (item.isVideo) "video" else "image",
                    mediaUrl = uploadResult.secureUrl,
                    videoUrl = if (item.isVideo) uploadResult.secureUrl else null,
                    cloudinaryPublicId = uploadResult.publicId,
                    caption = item.caption,
                    hashtags = item.hashtags,
                    location = item.location,
                    viewsCount = 0L,
                    learnCategory = item.learnCategory,
                    isAgeRestricted = item.isAgeRestricted,
                    fontPreset = item.fontPreset,
                    textBackgroundPreset = item.textBackgroundPreset,
                    createdAt = System.currentTimeMillis()
                )
                val reel = if (item.alsoAddReel && item.isVideo) {
                    Reel(
                        id = "reel_${item.id}",
                        creatorId = resolvedAuthorId,
                        creatorName = item.authorName.ifBlank { "lyvel_user" },
                        creatorAvatar = item.authorAvatar,
                        isCreatorVerified = item.authorVerified,
                        videoThumbnailUrl = uploadResult.secureUrl,
                        videoUrl = uploadResult.secureUrl,
                        description = item.caption,
                        hashtags = item.hashtags,
                        musicTitle = "Lyvel Original Audio",
                        likesCount = 0,
                        viewsCount = 0,
                        learnCategory = item.learnCategory ?: post.resolvedLearnCategory(),
                        isAgeRestricted = item.isAgeRestricted
                    )
                } else null
                CompletedUploadResult.PostCreated(
                    uploadId = item.id,
                    post = post,
                    alsoAddReel = item.alsoAddReel,
                    reel = reel,
                    writtenToCloud = writtenToCloud
                )
            }

            PendingUploadKind.STORY -> {
                var writtenToCloud = false
                val nowMs = System.currentTimeMillis()
                val expiresAt = if (item.expiresAtMs > nowMs) item.expiresAtMs else nowMs + 86_400_000L
                if (dataSource != null) {
                    dataSource.createStory(
                        storyId = item.id,
                        authorName = item.authorName.ifBlank { "lyvel_user" },
                        authorAvatar = item.authorAvatar,
                        authorVerified = item.authorVerified,
                        mediaType = if (item.isVideo) "video" else "image",
                        mediaUrl = uploadResult.secureUrl,
                        videoUrl = if (item.isVideo) uploadResult.secureUrl else null,
                        caption = item.caption,
                        stickers = item.stickers,
                        musicTrack = item.musicTrack,
                        expiresAtMs = expiresAt,
                        cloudinaryPublicId = uploadResult.publicId
                    ).getOrThrow()
                    writtenToCloud = true
                }
                val story = Story(
                    id = item.id,
                    authorId = resolvedAuthorId,
                    authorName = item.authorName.ifBlank { "lyvel_user" },
                    authorAvatar = item.authorAvatar,
                    isAuthorVerified = item.authorVerified,
                    mediaType = if (item.isVideo) "video" else "image",
                    mediaUrl = uploadResult.secureUrl,
                    videoUrl = if (item.isVideo) uploadResult.secureUrl else null,
                    cloudinaryPublicId = uploadResult.publicId,
                    caption = item.caption,
                    stickers = item.stickers,
                    musicTrack = item.musicTrack,
                    likesCount = 0,
                    viewsCount = 0,
                    timestamp = nowMs,
                    expiresAt = expiresAt,
                    isViewed = false
                )
                CompletedUploadResult.StoryCreated(
                    uploadId = item.id,
                    story = story,
                    writtenToCloud = writtenToCloud
                )
            }

            PendingUploadKind.CHAT_MEDIA -> {
                val targetChatId = item.chatId.orEmpty()
                val msgId = "msg_${item.id}"
                val mediaType = if (item.isVideo) "video" else "image"
                var writtenToCloud = false
                if (dataSource != null && targetChatId.isNotBlank() && !item.otherUserId.isNullOrBlank()) {
                    val senderUser = User(
                        id = resolvedAuthorId,
                        username = item.authorName.ifBlank { "lyvel_user" },
                        fullName = item.authorName.ifBlank { "lyvel_user" },
                        avatarUrl = item.authorAvatar,
                        bio = "",
                        website = "",
                        followersCount = 0,
                        followingCount = 0,
                        postsCount = 0,
                        isVerified = item.authorVerified
                    )
                    val recipient = UserSummary(
                        id = item.otherUserId,
                        username = item.otherUsername.orEmpty(),
                        fullName = item.otherFullName.orEmpty(),
                        avatarUrl = item.otherAvatarUrl.orEmpty(),
                        isVerified = item.otherVerified
                    )
                    dataSource.ensureSharedChatAndSendMessage(
                        chatId = targetChatId,
                        messageId = msgId,
                        clientId = msgId,
                        currentUser = senderUser,
                        otherUser = recipient,
                        text = "",
                        mediaUrl = uploadResult.secureUrl,
                        mediaType = mediaType,
                        cloudinaryPublicId = uploadResult.publicId.takeIf { it.isNotBlank() },
                        isGroup = item.isGroupChat,
                        groupName = item.groupName
                    ).getOrThrow()
                    writtenToCloud = true
                }
                val message = DirectMessage(
                    id = msgId,
                    chatId = targetChatId,
                    senderId = resolvedAuthorId,
                    senderName = item.authorName.ifBlank { "lyvel_user" },
                    text = "",
                    mediaUrl = uploadResult.secureUrl,
                    mediaType = mediaType,
                    cloudinaryPublicId = uploadResult.publicId.takeIf { it.isNotBlank() },
                    timestamp = System.currentTimeMillis(),
                    isRead = false,
                    isDelivered = true,
                    sendStatus = MessageSendStatus.SENT,
                    clientId = msgId
                )
                CompletedUploadResult.ChatMediaSent(
                    uploadId = item.id,
                    chatId = targetChatId,
                    message = message,
                    writtenToCloud = writtenToCloud
                )
            }
        }
    }
}
