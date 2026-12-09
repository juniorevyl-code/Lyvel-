package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.media.MediaUploadHelper
import com.example.media.UploadProgressState
import com.example.model.*
import com.example.network.NetworkConnectivityObserver
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class ConnectionStatus(
    val isDeviceOnline: Boolean = true,
    val isServerSynced: Boolean = true,
    val isRefreshing: Boolean = false,
    val syncError: String? = null
)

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
    val selectedPostDetail: Post? = null,
    val selectedStory: Story? = null,
    val activeChatThread: ChatThread? = null,
    val viewingUserProfile: User? = null,
    val isLiveStreamingHost: Boolean = false,
    val searchQuery: String = "",
    val searchCategory: String = "All",
    val uploadState: UploadProgressState = UploadProgressState.Idle,
    val uploadError: String? = null,
    val connectionStatus: ConnectionStatus = ConnectionStatus()
)

class LyvelSocialRepository(
    private val firestoreDataSource: FirestoreSocialDataSource? = null,
    private val connectivityObserver: NetworkConnectivityObserver? = null
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(
        LyvelSocialState(
            connectionStatus = ConnectionStatus(
                isDeviceOnline = connectivityObserver?.isOnline?.value ?: true,
                isServerSynced = true
            )
        )
    )
    val state: StateFlow<LyvelSocialState> = _state.asStateFlow()

    private val viewedPostIdsInSession = mutableSetOf<String>()
    private val likedPostIds = mutableSetOf<String>()
    private val repostedPostIds = mutableSetOf<String>()
    private val savedPostIds = mutableSetOf<String>()

    private var connectivityJob: Job? = null
    private var postsSyncJob: Job? = null
    private var liveSyncJob: Job? = null
    private var liveCommentsJob: Job? = null
    private var postCommentsJob: Job? = null
    private var chatsSyncJob: Job? = null
    private var chatMessagesJob: Job? = null
    private var joinedLiveSessionId: String? = null
    private var activeLiveObservedId: String? = null

    private fun isCloudAuthenticated(): Boolean {
        return firestoreDataSource != null && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
    }

    fun startConnectivityMonitoring(scope: CoroutineScope = repoScope) {
        val observer = connectivityObserver ?: return
        connectivityJob?.cancel()
        connectivityJob = scope.launch {
            var wasOnline: Boolean? = null
            observer.isOnline.collect { online ->
                _state.update { current ->
                    current.copy(
                        connectionStatus = current.connectionStatus.copy(
                            isDeviceOnline = online,
                            isServerSynced = if (online) current.connectionStatus.isServerSynced else false,
                            syncError = if (online) null else "No internet connection"
                        )
                    )
                }
                if (online) {
                    firestoreDataSource?.ensureNetworkEnabled()
                    if (wasOnline == false) {
                        // Internet returned: re-attach listeners and force fresh server sync
                        startRealtimeSync(scope)
                        refreshFromServer()
                    }
                }
                wasOnline = online
            }
        }
    }

    fun updateDeviceOnlineState(online: Boolean) {
        _state.update { current ->
            current.copy(
                connectionStatus = current.connectionStatus.copy(
                    isDeviceOnline = online,
                    isServerSynced = online,
                    syncError = if (online) null else "No internet connection"
                )
            )
        }
    }

    suspend fun refreshFromServer(): Result<Unit> {
        val online = connectivityObserver?.checkNow() ?: _state.value.connectionStatus.isDeviceOnline
        if (!online) {
            _state.update { current ->
                current.copy(
                    connectionStatus = current.connectionStatus.copy(
                        isDeviceOnline = false,
                        isServerSynced = false,
                        isRefreshing = false,
                        syncError = "Offline — waiting for internet connection"
                    )
                )
            }
            return Result.failure(IllegalStateException("Device is offline"))
        }

        _state.update { current ->
            current.copy(
                connectionStatus = current.connectionStatus.copy(
                    isDeviceOnline = true,
                    isRefreshing = true,
                    syncError = null
                )
            )
        }

        val ds = firestoreDataSource
        if (ds == null) {
            _state.update { current ->
                current.copy(
                    connectionStatus = current.connectionStatus.copy(
                        isDeviceOnline = true,
                        isServerSynced = true,
                        isRefreshing = false,
                        syncError = null
                    )
                )
            }
            return Result.success(Unit)
        }

        val networkRes = ds.ensureNetworkEnabled()
        if (networkRes.isFailure) {
            val msg = networkRes.exceptionOrNull()?.localizedMessage ?: "Unable to connect to server"
            _state.update { current ->
                current.copy(
                    connectionStatus = current.connectionStatus.copy(
                        isServerSynced = false,
                        isRefreshing = false,
                        syncError = msg
                    )
                )
            }
            return networkRes
        }

        if (!isCloudAuthenticated()) {
            _state.update { current ->
                current.copy(
                    connectionStatus = current.connectionStatus.copy(
                        isDeviceOnline = true,
                        isServerSynced = true,
                        isRefreshing = false,
                        syncError = null
                    )
                )
            }
            return Result.success(Unit)
        }

        val postsResult = ds.fetchPublicPostsFromServer()
        if (postsResult.isSuccess) {
            applyRemotePosts(postsResult.getOrDefault(emptyList()), isFromCache = false)
        }

        val liveResult = ds.fetchActiveLiveSessionsFromServer()
        if (liveResult.isSuccess) {
            applyRemoteLiveSessions(liveResult.getOrDefault(emptyList()))
        }

        val chatsResult = ds.fetchUserChatsFromServer()
        if (chatsResult.isSuccess) {
            applyRemoteChats(chatsResult.getOrDefault(emptyList()))
        }

        val activeChatId = _state.value.activeChatThread?.id
        if (activeChatId != null) {
            val msgsResult = ds.fetchChatMessagesFromServer(activeChatId)
            if (msgsResult.isSuccess) {
                val remoteMsgs = msgsResult.getOrDefault(emptyList())
                if (remoteMsgs.isNotEmpty()) {
                    _state.update { current ->
                        current.copy(
                            messagesByChatId = current.messagesByChatId + (activeChatId to remoteMsgs)
                        )
                    }
                }
            }
        }

        val firstError = postsResult.exceptionOrNull() ?: liveResult.exceptionOrNull() ?: chatsResult.exceptionOrNull()
        _state.update { current ->
            current.copy(
                connectionStatus = current.connectionStatus.copy(
                    isDeviceOnline = true,
                    isServerSynced = firstError == null,
                    isRefreshing = false,
                    syncError = firstError?.localizedMessage
                )
            )
        }
        return if (firstError == null) Result.success(Unit) else Result.failure(firstError)
    }

    fun startRealtimeSync(scope: CoroutineScope = repoScope) {
        startConnectivityMonitoring(scope)
        val ds = firestoreDataSource ?: return
        scope.launch {
            ds.ensureNetworkEnabled()
        }
        if (!isCloudAuthenticated()) return

        postsSyncJob?.cancel()
        postsSyncJob = scope.launch {
            ds.observePublicPosts()
                .catch { e ->
                    Log.w("LyvelRepo", "Posts sync error: ${e.message}")
                    _state.update { current ->
                        current.copy(
                            connectionStatus = current.connectionStatus.copy(
                                isServerSynced = false,
                                syncError = e.localizedMessage
                            )
                        )
                    }
                }
                .collect { snapshotResult ->
                    applyRemotePosts(snapshotResult.items, snapshotResult.isFromCache)
                }
        }

        liveSyncJob?.cancel()
        liveSyncJob = scope.launch {
            ds.observeActiveLiveSessions()
                .catch { e -> Log.w("LyvelRepo", "Live sync error: ${e.message}") }
                .collect { snapshotResult ->
                    applyRemoteLiveSessions(snapshotResult.items, scope)
                }
        }

        chatsSyncJob?.cancel()
        chatsSyncJob = scope.launch {
            ds.observeUserChats()
                .catch { e -> Log.w("LyvelRepo", "Chats sync error: ${e.message}") }
                .collect { snapshotResult ->
                    applyRemoteChats(snapshotResult.items)
                }
        }
    }

    private fun applyRemotePosts(remotePosts: List<FirestorePost>, isFromCache: Boolean) {
        _state.update { current ->
            val existingCommentsByPost = current.posts.associate { it.id to it.comments }
            val mappedPosts = remotePosts.map { fp ->
                fp.toDomain(
                    likedPostIds = likedPostIds,
                    repostedPostIds = repostedPostIds,
                    savedPostIds = savedPostIds
                ).copy(
                    comments = existingCommentsByPost[fp.id] ?: emptyList()
                )
            }
            val videoReelsFromServer = mappedPosts
                .filter { it.type == "video" && !it.videoUrl.isNullOrBlank() }
                .map { vp ->
                    Reel(
                        id = "reel_${vp.id}",
                        creatorId = vp.authorId,
                        creatorName = vp.authorName,
                        creatorAvatar = vp.authorAvatar,
                        isCreatorVerified = vp.isAuthorVerified,
                        videoThumbnailUrl = vp.mediaUrl,
                        videoUrl = vp.videoUrl,
                        description = vp.caption,
                        hashtags = vp.hashtags,
                        musicTitle = "Lyvel Original Audio",
                        likesCount = vp.likesCount,
                        isLiked = vp.isLiked,
                        commentsCount = vp.commentsCount,
                        viewsCount = vp.viewsCount.toInt()
                    )
                }
            val mergedReels = if (videoReelsFromServer.isNotEmpty()) {
                val serverIds = videoReelsFromServer.map { it.id }.toSet()
                videoReelsFromServer + current.reels.filterNot { it.id in serverIds }
            } else current.reels

            val myPostsCount = mappedPosts.count { it.authorId == current.currentUser.id }
            val selectedCommentsPost = current.selectedPostComments?.let { sel ->
                mappedPosts.firstOrNull { it.id == sel.id } ?: sel
            }
            val selectedDetailPost = current.selectedPostDetail?.let { sel ->
                mappedPosts.firstOrNull { it.id == sel.id }
            }
            current.copy(
                posts = mappedPosts,
                reels = mergedReels,
                currentUser = current.currentUser.copy(postsCount = myPostsCount),
                selectedPostComments = selectedCommentsPost,
                selectedPostDetail = selectedDetailPost,
                connectionStatus = current.connectionStatus.copy(
                    isServerSynced = !isFromCache,
                    syncError = null
                )
            )
        }
    }

    private fun applyRemoteLiveSessions(
        sessions: List<FirestoreLiveSession>,
        scope: CoroutineScope = repoScope
    ) {
        val topSession = sessions.firstOrNull()
        if (topSession == null) {
            activeLiveObservedId = null
            liveCommentsJob?.cancel()
            _state.update { current ->
                if (current.isLiveStreamingHost) current
                else current.copy(activeLiveStream = null)
            }
        } else {
            val domainSession = topSession.toDomain(
                comments = _state.value.activeLiveStream
                    ?.takeIf { it.id == topSession.id }
                    ?.comments
                    ?: emptyList()
            )
            _state.update { current ->
                current.copy(
                    activeLiveStream = domainSession,
                    isLiveStreamingHost = topSession.hostId == current.currentUser.id
                )
            }
            if (activeLiveObservedId != topSession.id) {
                activeLiveObservedId = topSession.id
                observeLiveSessionComments(topSession.id, scope)
            }
        }
    }

    private fun applyRemoteChats(remoteThreads: List<ChatThread>) {
        if (remoteThreads.isEmpty()) return
        _state.update { current ->
            val remoteById = remoteThreads.associateBy { it.id }
            val merged = current.chatThreads.map { local ->
                remoteById[local.id] ?: local
            } + remoteThreads.filter { r -> current.chatThreads.none { it.id == r.id } }
            val sorted = merged.sortedByDescending { it.lastTimestamp }
            val updatedActive = current.activeChatThread?.let { active ->
                sorted.firstOrNull { it.id == active.id } ?: active
            }
            current.copy(
                chatThreads = sorted,
                activeChatThread = updatedActive
            )
        }
    }

    private fun observeLiveSessionComments(sessionId: String, scope: CoroutineScope) {
        val ds = firestoreDataSource ?: return
        liveCommentsJob?.cancel()
        liveCommentsJob = scope.launch {
            ds.observeLiveComments(sessionId)
                .catch { e -> Log.w("LyvelRepo", "Live comments sync error: ${e.message}") }
                .collect { comments ->
                    _state.update { current ->
                        val active = current.activeLiveStream
                        if (active != null && active.id == sessionId) {
                            current.copy(activeLiveStream = active.copy(comments = comments))
                        } else current
                    }
                }
        }
    }

    private fun observePostComments(postId: String) {
        val ds = firestoreDataSource ?: return
        if (!isCloudAuthenticated()) return
        postCommentsJob?.cancel()
        postCommentsJob = repoScope.launch {
            ds.observePostComments(postId)
                .catch { e -> Log.w("LyvelRepo", "Post comments sync error: ${e.message}") }
                .collectLatest { remoteComments ->
                    _state.update { current ->
                        val updatedPosts = current.posts.map { post ->
                            if (post.id == postId) {
                                post.copy(
                                    comments = remoteComments,
                                    commentsCount = maxOf(post.commentsCount, remoteComments.size)
                                )
                            } else post
                        }
                        val updatedSelected = if (current.selectedPostComments?.id == postId) {
                            updatedPosts.firstOrNull { it.id == postId }
                        } else current.selectedPostComments
                        current.copy(
                            posts = updatedPosts,
                            selectedPostComments = updatedSelected
                        )
                    }
                }
        }
    }

    private fun observeMessagesForActiveChat(chatId: String) {
        val ds = firestoreDataSource ?: return
        if (!isCloudAuthenticated()) return
        chatMessagesJob?.cancel()
        chatMessagesJob = repoScope.launch {
            ds.observeChatMessages(chatId)
                .catch { e -> Log.w("LyvelRepo", "Chat messages sync error: ${e.message}") }
                .collect { remoteMessages ->
                    if (remoteMessages.isNotEmpty()) {
                        _state.update { current ->
                            val local = current.messagesByChatId[chatId] ?: emptyList()
                            val merged = if (local.isEmpty()) remoteMessages else remoteMessages
                            current.copy(
                                messagesByChatId = current.messagesByChatId + (chatId to merged)
                            )
                        }
                    }
                }
        }
    }

    // --- Media Compression, Upload & Publishing ---

    fun clearUploadError() {
        _state.update { it.copy(uploadError = null) }
    }

    suspend fun publishMediaPost(
        context: Context,
        mediaUriString: String,
        isVideo: Boolean,
        caption: String,
        hashtags: List<String>,
        location: String?,
        alsoAddReel: Boolean = false
    ): Result<Post> {
        val me = _state.value.currentUser
        val cleanCaption = caption.ifBlank {
            if (isVideo) "New video on Lyvel 🎬" else "Sharing a moment with the Lyvel community! ✨"
        }
        val cleanPostId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        val parsedUri = Uri.parse(mediaUriString)
        val isLocalMedia = parsedUri.scheme == "content" || parsedUri.scheme == "file"

        if (isVideo) {
            if (!isCloudAuthenticated()) {
                val msg = "Please sign in with Google to upload and publish videos."
                _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = msg) }
                return Result.failure(IllegalStateException(msg))
            }

            var compressedFile: java.io.File? = null
            return try {
                _state.update {
                    it.copy(uploadState = UploadProgressState.Compressing(0f), uploadError = null)
                }
                compressedFile = MediaUploadHelper.compressVideoToMp4(context, parsedUri) { pct ->
                    _state.update { it.copy(uploadState = UploadProgressState.Compressing(pct)) }
                }

                _state.update {
                    it.copy(uploadState = UploadProgressState.Uploading(0f))
                }
                val downloadUrl = MediaUploadHelper.uploadVideoToFirebaseStorage(
                    context = context,
                    localVideoFile = compressedFile,
                    postId = cleanPostId
                ) { pct ->
                    _state.update { it.copy(uploadState = UploadProgressState.Uploading(pct)) }
                }

                _state.update { it.copy(uploadState = UploadProgressState.SavingPost) }

                val ds = firestoreDataSource
                    ?: throw IllegalStateException("Firestore data source is unavailable.")
                val createResult = ds.createPost(
                    postId = cleanPostId,
                    authorName = me.username,
                    authorAvatar = me.avatarUrl,
                    authorVerified = me.isVerified,
                    type = "video",
                    mediaUrl = downloadUrl,
                    videoUrl = downloadUrl,
                    caption = cleanCaption,
                    hashtags = hashtags,
                    location = location
                )
                createResult.getOrThrow()

                val createdPost = Post(
                    id = cleanPostId,
                    authorId = me.id,
                    authorName = me.username,
                    authorAvatar = me.avatarUrl,
                    isAuthorVerified = me.isVerified,
                    type = "video",
                    mediaUrl = downloadUrl,
                    videoUrl = downloadUrl,
                    caption = cleanCaption,
                    hashtags = hashtags,
                    location = location,
                    viewsCount = 0L,
                    createdAt = System.currentTimeMillis()
                )

                _state.update { current ->
                    val deduped = listOf(createdPost) + current.posts.filterNot { it.id == cleanPostId }
                    val updatedReels = if (alsoAddReel) {
                        val newReel = Reel(
                            id = "reel_${cleanPostId}",
                            creatorId = me.id,
                            creatorName = me.username,
                            creatorAvatar = me.avatarUrl,
                            isCreatorVerified = me.isVerified,
                            videoThumbnailUrl = downloadUrl,
                            videoUrl = downloadUrl,
                            description = cleanCaption,
                            hashtags = hashtags,
                            musicTitle = "Lyvel Original Audio",
                            likesCount = 0,
                            viewsCount = 0
                        )
                        listOf(newReel) + current.reels.filterNot { it.id == newReel.id }
                    } else current.reels

                    current.copy(
                        posts = deduped,
                        reels = updatedReels,
                        currentUser = current.currentUser.copy(
                            postsCount = deduped.count { it.authorId == current.currentUser.id }
                        ),
                        uploadState = UploadProgressState.Idle,
                        uploadError = null
                    )
                }
                Result.success(createdPost)
            } catch (e: Exception) {
                Log.e("LyvelRepo", "Video publish failed", e)
                val msg = e.localizedMessage ?: "Failed to compress and upload video."
                _state.update {
                    it.copy(uploadState = UploadProgressState.Idle, uploadError = msg)
                }
                Result.failure(e)
            } finally {
                runCatching { compressedFile?.delete() }
            }
        } else {
            var compressedImage: java.io.File? = null
            return try {
                var finalMediaUrl = mediaUriString
                if (isLocalMedia && isCloudAuthenticated()) {
                    _state.update {
                        it.copy(uploadState = UploadProgressState.Compressing(0.5f), uploadError = null)
                    }
                    compressedImage = MediaUploadHelper.compressImageToJpeg(context, parsedUri)
                    _state.update { it.copy(uploadState = UploadProgressState.Uploading(0f)) }
                    finalMediaUrl = MediaUploadHelper.uploadImageToFirebaseStorage(
                        context = context,
                        localImageFile = compressedImage,
                        postId = cleanPostId
                    ) { pct ->
                        _state.update { it.copy(uploadState = UploadProgressState.Uploading(pct)) }
                    }
                }

                if (isCloudAuthenticated()) {
                    _state.update { it.copy(uploadState = UploadProgressState.SavingPost) }
                    firestoreDataSource!!.createPost(
                        postId = cleanPostId,
                        authorName = me.username,
                        authorAvatar = me.avatarUrl,
                        authorVerified = me.isVerified,
                        type = "image",
                        mediaUrl = finalMediaUrl,
                        videoUrl = null,
                        caption = cleanCaption,
                        hashtags = hashtags,
                        location = location
                    ).getOrThrow()
                }

                val createdPost = Post(
                    id = cleanPostId,
                    authorId = me.id,
                    authorName = me.username,
                    authorAvatar = me.avatarUrl,
                    isAuthorVerified = me.isVerified,
                    type = "image",
                    mediaUrl = finalMediaUrl,
                    videoUrl = null,
                    caption = cleanCaption,
                    hashtags = hashtags,
                    location = location,
                    viewsCount = 0L,
                    createdAt = System.currentTimeMillis()
                )

                _state.update { current ->
                    val deduped = listOf(createdPost) + current.posts.filterNot { it.id == cleanPostId }
                    current.copy(
                        posts = deduped,
                        currentUser = current.currentUser.copy(
                            postsCount = deduped.count { it.authorId == current.currentUser.id }
                        ),
                        uploadState = UploadProgressState.Idle,
                        uploadError = null
                    )
                }
                Result.success(createdPost)
            } catch (e: Exception) {
                Log.e("LyvelRepo", "Picture publish failed", e)
                val msg = e.localizedMessage ?: "Failed to publish photo."
                _state.update {
                    it.copy(uploadState = UploadProgressState.Idle, uploadError = msg)
                }
                Result.failure(e)
            } finally {
                runCatching { compressedImage?.delete() }
            }
        }
    }

    // --- Post Operations ---

    fun recordPostView(postId: String) {
        if (!viewedPostIdsInSession.add(postId)) return
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) post.copy(viewsCount = post.viewsCount + 1L) else post
            }
            val updatedDetail = current.selectedPostDetail?.let { sel ->
                if (sel.id == postId) sel.copy(viewsCount = sel.viewsCount + 1L) else sel
            }
            current.copy(posts = updatedPosts, selectedPostDetail = updatedDetail)
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.incrementPostCounter(postId, "viewsCount", 1L)
            }
        }
    }

    fun toggleLikePost(postId: String) {
        var delta = 0L
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) {
                    val newLiked = !post.isLiked
                    if (newLiked) {
                        likedPostIds.add(postId)
                        delta = 1L
                    } else {
                        likedPostIds.remove(postId)
                        delta = -1L
                    }
                    val newCount = if (newLiked) post.likesCount + 1 else maxOf(0, post.likesCount - 1)
                    post.copy(isLiked = newLiked, likesCount = newCount)
                } else post
            }
            val updatedDetail = current.selectedPostDetail?.let { sel ->
                if (sel.id == postId) updatedPosts.firstOrNull { it.id == postId } ?: sel else sel
            }
            current.copy(posts = updatedPosts, selectedPostDetail = updatedDetail)
        }
        if (delta != 0L && isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.incrementPostCounter(postId, "likesCount", delta)
            }
        }
    }

    fun addComment(postId: String, text: String): Comment? {
        if (text.isBlank()) return null
        val currentMe = _state.value.currentUser
        val cleanText = text.trim()
        val targetPost = _state.value.posts.firstOrNull { it.id == postId }
        val newComment = Comment(
            id = "c_${UUID.randomUUID()}",
            postId = postId,
            authorId = currentMe.id,
            authorName = currentMe.username,
            authorAvatar = currentMe.avatarUrl,
            text = cleanText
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
        if (isCloudAuthenticated() && targetPost != null) {
            repoScope.launch {
                firestoreDataSource?.addPostComment(
                    postId = postId,
                    postAuthorId = targetPost.authorId,
                    authorName = currentMe.username,
                    authorAvatar = currentMe.avatarUrl,
                    text = cleanText
                )
            }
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
                    val newSaved = !post.isSaved
                    if (newSaved) savedPostIds.add(postId) else savedPostIds.remove(postId)
                    post.copy(isSaved = newSaved)
                } else post
            }
            val post = updatedPosts.firstOrNull { it.id == postId }
            val newSavedSet = if (post?.isSaved == true) {
                current.currentUser.savedPostIds + postId
            } else {
                current.currentUser.savedPostIds - postId
            }
            val updatedDetail = current.selectedPostDetail?.let { sel ->
                if (sel.id == postId) updatedPosts.firstOrNull { it.id == postId } ?: sel else sel
            }
            current.copy(
                posts = updatedPosts,
                currentUser = current.currentUser.copy(savedPostIds = newSavedSet),
                selectedPostDetail = updatedDetail
            )
        }
    }

    fun toggleRepost(postId: String) {
        var delta = 0L
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) {
                    val newReposted = !post.isReposted
                    if (newReposted) {
                        repostedPostIds.add(postId)
                        delta = 1L
                    } else {
                        repostedPostIds.remove(postId)
                        delta = -1L
                    }
                    val newCount = if (newReposted) post.repostsCount + 1 else maxOf(0, post.repostsCount - 1)
                    post.copy(isReposted = newReposted, repostsCount = newCount)
                } else post
            }
            val updatedDetail = current.selectedPostDetail?.let { sel ->
                if (sel.id == postId) updatedPosts.firstOrNull { it.id == postId } ?: sel else sel
            }
            current.copy(posts = updatedPosts, selectedPostDetail = updatedDetail)
        }
        if (delta != 0L && isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.incrementPostCounter(postId, "repostsCount", delta)
            }
        }
    }

    fun createPost(
        caption: String,
        mediaUrl: String,
        hashtags: List<String> = emptyList(),
        location: String? = null,
        type: String = "image",
        videoUrl: String? = null
    ): Post {
        val me = _state.value.currentUser
        val resolvedType = if (type == "video" || !videoUrl.isNullOrBlank()) "video" else "image"
        val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val newPost = Post(
            id = postId,
            authorId = me.id,
            authorName = me.username,
            authorAvatar = me.avatarUrl,
            isAuthorVerified = me.isVerified,
            type = resolvedType,
            mediaUrl = mediaUrl,
            videoUrl = videoUrl ?: if (resolvedType == "video") mediaUrl else null,
            caption = caption,
            hashtags = hashtags,
            location = location,
            viewsCount = 0L,
            createdAt = System.currentTimeMillis()
        )
        _state.update { current ->
            current.copy(
                posts = listOf(newPost) + current.posts,
                currentUser = current.currentUser.copy(postsCount = current.currentUser.postsCount + 1)
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.createPost(
                    postId = postId,
                    authorName = me.username,
                    authorAvatar = me.avatarUrl,
                    authorVerified = me.isVerified,
                    type = resolvedType,
                    mediaUrl = mediaUrl,
                    videoUrl = newPost.videoUrl,
                    caption = caption,
                    hashtags = hashtags,
                    location = location
                )
            }
        }
        return newPost
    }

    fun deletePost(postId: String) {
        val targetPost = _state.value.posts.firstOrNull { it.id == postId }
        _state.update { current ->
            val remaining = current.posts.filterNot { it.id == postId }
            current.copy(
                posts = remaining,
                reels = current.reels.filterNot { it.id == "reel_$postId" },
                currentUser = current.currentUser.copy(
                    postsCount = remaining.count { it.authorId == current.currentUser.id }
                ),
                selectedPostComments = current.selectedPostComments?.takeUnless { it.id == postId },
                selectedPostDetail = current.selectedPostDetail?.takeUnless { it.id == postId }
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.deletePost(postId)
                val urlsToClean = listOfNotNull(targetPost?.mediaUrl, targetPost?.videoUrl)
                    .distinct()
                    .filter { it.startsWith("https://firebasestorage") }
                urlsToClean.forEach { storageUrl ->
                    runCatching { Firebase.storage.getReferenceFromUrl(storageUrl).delete().await() }
                }
            }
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
        musicTitle: String,
        videoUrl: String? = null
    ): Reel {
        val me = _state.value.currentUser
        val newReel = Reel(
            id = "reel_${UUID.randomUUID()}",
            creatorId = me.id,
            creatorName = me.username,
            creatorAvatar = me.avatarUrl,
            isCreatorVerified = me.isVerified,
            videoThumbnailUrl = thumbnailUrl,
            videoUrl = videoUrl,
            description = description,
            hashtags = hashtags,
            musicTitle = musicTitle,
            likesCount = 0,
            viewsCount = 0
        )
        _state.update { current ->
            current.copy(reels = listOf(newReel) + current.reels)
        }
        return newReel
    }

    // --- Direct Messaging & Read/Unread Operations ---

    fun sendMessage(chatId: String, text: String, mediaUrl: String? = null) {
        if (text.isBlank() && mediaUrl == null) return
        val me = _state.value.currentUser
        val thread = _state.value.chatThreads.firstOrNull { it.id == chatId }
        val newMsg = DirectMessage(
            id = "msg_${UUID.randomUUID()}",
            chatId = chatId,
            senderId = me.id,
            senderName = me.username,
            text = text,
            mediaUrl = mediaUrl,
            timestamp = System.currentTimeMillis(),
            isRead = false
        )
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: emptyList()
            val updatedMessages = existing + newMsg
            val updatedMap = current.messagesByChatId + (chatId to updatedMessages)
            val updatedThreads = current.chatThreads.map { t ->
                if (t.id == chatId) {
                    t.copy(
                        lastMessage = if (text.isNotBlank()) text else "📷 Shared media",
                        lastTimestamp = System.currentTimeMillis()
                    )
                } else t
            }
            current.copy(
                messagesByChatId = updatedMap,
                chatThreads = updatedThreads
            )
        }
        if (isCloudAuthenticated() && thread != null) {
            repoScope.launch {
                firestoreDataSource?.ensureChatThreadAndSendMessage(
                    thread = thread,
                    senderId = me.id,
                    senderName = me.username,
                    text = text,
                    mediaUrl = mediaUrl,
                    markRead = false
                )
            }
        }
    }

    fun markChatAsRead(chatId: String) {
        val updates = mutableMapOf<String, Boolean>()
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: emptyList()
            val updatedMessages = existing.map { msg ->
                if (!msg.isRead) {
                    updates[msg.id] = true
                    msg.copy(isRead = true)
                } else msg
            }
            val updatedThreads = current.chatThreads.map { t ->
                if (t.id == chatId) t.copy(unreadCount = 0) else t
            }
            val updatedActive = if (current.activeChatThread?.id == chatId) {
                updatedThreads.firstOrNull { it.id == chatId }
            } else current.activeChatThread
            current.copy(
                messagesByChatId = current.messagesByChatId + (chatId to updatedMessages),
                chatThreads = updatedThreads,
                activeChatThread = updatedActive
            )
        }
        if (isCloudAuthenticated() && updates.isNotEmpty()) {
            repoScope.launch {
                firestoreDataSource?.updateChatReadState(
                    chatId = chatId,
                    unreadCount = 0L,
                    messageReadUpdates = updates
                )
            }
        }
    }

    fun markChatAsUnread(chatId: String) {
        val updates = mutableMapOf<String, Boolean>()
        var newUnreadCount = 1
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: emptyList()
            val targetIdx = existing.indexOfLast { it.senderId != current.currentUser.id && it.senderId != "user_me" }
                .takeIf { it >= 0 } ?: existing.lastIndex
            val updatedMessages = existing.mapIndexed { idx, msg ->
                if (idx == targetIdx && msg.isRead) {
                    updates[msg.id] = false
                    msg.copy(isRead = false)
                } else msg
            }
            val unreadIncoming = updatedMessages.count { !it.isRead }
            newUnreadCount = maxOf(1, unreadIncoming)
            val updatedThreads = current.chatThreads.map { t ->
                if (t.id == chatId) t.copy(unreadCount = newUnreadCount) else t
            }
            val updatedActive = if (current.activeChatThread?.id == chatId) {
                updatedThreads.firstOrNull { it.id == chatId }
            } else current.activeChatThread
            current.copy(
                messagesByChatId = current.messagesByChatId + (chatId to updatedMessages),
                chatThreads = updatedThreads,
                activeChatThread = updatedActive
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.updateChatReadState(
                    chatId = chatId,
                    unreadCount = newUnreadCount.toLong(),
                    messageReadUpdates = updates
                )
            }
        }
    }

    fun markMessageRead(chatId: String, messageId: String, isRead: Boolean) {
        var resultingUnread = 0
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: return@update current
            val updatedMessages = existing.map { msg ->
                if (msg.id == messageId) msg.copy(isRead = isRead) else msg
            }
            resultingUnread = updatedMessages.count { !it.isRead && it.senderId != current.currentUser.id && it.senderId != "user_me" }
            val updatedThreads = current.chatThreads.map { t ->
                if (t.id == chatId) t.copy(unreadCount = resultingUnread) else t
            }
            current.copy(
                messagesByChatId = current.messagesByChatId + (chatId to updatedMessages),
                chatThreads = updatedThreads
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.updateChatReadState(
                    chatId = chatId,
                    unreadCount = resultingUnread.toLong(),
                    messageReadUpdates = mapOf(messageId to isRead)
                )
            }
        }
    }

    fun markAllChatsRead() {
        val updatesByChat = mutableMapOf<String, Map<String, Boolean>>()
        _state.update { current ->
            val updatedMap = current.messagesByChatId.mapValues { (chatId, messages) ->
                val chatUpdates = mutableMapOf<String, Boolean>()
                val readList = messages.map { msg ->
                    if (!msg.isRead) {
                        chatUpdates[msg.id] = true
                        msg.copy(isRead = true)
                    } else msg
                }
                if (chatUpdates.isNotEmpty()) {
                    updatesByChat[chatId] = chatUpdates
                }
                readList
            }
            val updatedThreads = current.chatThreads.map { it.copy(unreadCount = 0) }
            val updatedActive = current.activeChatThread?.copy(unreadCount = 0)
            current.copy(
                messagesByChatId = updatedMap,
                chatThreads = updatedThreads,
                activeChatThread = updatedActive
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                _state.value.chatThreads.forEach { thread ->
                    firestoreDataSource?.updateChatReadState(
                        chatId = thread.id,
                        unreadCount = 0L,
                        messageReadUpdates = updatesByChat[thread.id] ?: emptyMap()
                    )
                }
            }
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

    fun joinLiveSession(sessionId: String) {
        if (joinedLiveSessionId == sessionId) return
        joinedLiveSessionId = sessionId
        _state.update { current ->
            val active = current.activeLiveStream
            if (active != null && active.id == sessionId && !current.isLiveStreamingHost) {
                current.copy(activeLiveStream = active.copy(viewersCount = active.viewersCount + 1))
            } else current
        }
        if (isCloudAuthenticated() && !_state.value.isLiveStreamingHost) {
            repoScope.launch {
                firestoreDataSource?.updateLiveSessionCounter(sessionId, "viewersCount", 1L)
            }
        }
    }

    fun leaveLiveSession(sessionId: String) {
        if (joinedLiveSessionId != sessionId) return
        joinedLiveSessionId = null
        val wasHost = _state.value.isLiveStreamingHost
        _state.update { current ->
            val active = current.activeLiveStream
            if (active != null && active.id == sessionId && !current.isLiveStreamingHost) {
                current.copy(activeLiveStream = active.copy(viewersCount = maxOf(0, active.viewersCount - 1)))
            } else current
        }
        if (isCloudAuthenticated() && !wasHost) {
            repoScope.launch {
                firestoreDataSource?.updateLiveSessionCounter(sessionId, "viewersCount", -1L)
            }
        }
    }

    fun sendLiveComment(message: String) {
        if (message.isBlank()) return
        val me = _state.value.currentUser
        val cleanText = message.trim()
        val activeSession = _state.value.activeLiveStream ?: return
        val newComment = LiveComment(
            id = "lc_${UUID.randomUUID()}",
            sender = me.toSummary(),
            message = cleanText,
            timestamp = System.currentTimeMillis()
        )
        _state.update { current ->
            val active = current.activeLiveStream ?: return@update current
            current.copy(
                activeLiveStream = active.copy(
                    comments = active.comments + newComment
                )
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.addLiveComment(
                    sessionId = activeSession.id,
                    senderUsername = me.username,
                    senderAvatar = me.avatarUrl,
                    senderVerified = me.isVerified,
                    message = cleanText
                )
            }
        }
    }

    fun incrementLiveReactions() {
        val activeSession = _state.value.activeLiveStream ?: return
        _state.update { current ->
            val active = current.activeLiveStream ?: return@update current
            current.copy(
                activeLiveStream = active.copy(
                    reactionsCount = active.reactionsCount + 1
                )
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.updateLiveSessionCounter(activeSession.id, "reactionsCount", 1L)
            }
        }
    }

    fun startBroadcast(title: String) {
        val me = _state.value.currentUser
        val sessionId = "live_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val cleanTitle = title.ifBlank { "Live with ${me.fullName} ✨" }
        val newSession = LiveStreamSession(
            id = sessionId,
            host = me.toSummary(),
            title = cleanTitle,
            viewersCount = 1,
            reactionsCount = 0,
            isBroadcasting = true
        )
        joinedLiveSessionId = sessionId
        _state.update { current ->
            current.copy(
                activeLiveStream = newSession,
                isLiveStreamingHost = true
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.startLiveSession(
                    sessionId = sessionId,
                    hostUsername = me.username,
                    hostAvatar = me.avatarUrl,
                    hostVerified = me.isVerified,
                    title = cleanTitle
                )
            }
        }
    }

    fun endBroadcast() {
        val endingSessionId = _state.value.activeLiveStream?.id
        joinedLiveSessionId = null
        liveCommentsJob?.cancel()
        _state.update { current ->
            current.copy(
                isLiveStreamingHost = false,
                activeLiveStream = null
            )
        }
        if (endingSessionId != null && isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.endLiveSession(endingSessionId)
            }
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
        country: String,
        userId: String = ""
    ) {
        if (fullName.isBlank() && username.isBlank() && avatarUrl.isBlank() && userId.isBlank()) return
        _state.update { current ->
            val currentBio = if (bio.isNotBlank()) {
                if (country.isNotBlank()) "$bio\n📍 $country" else bio
            } else if (country.isNotBlank()) {
                "📍 $country • On Lyvel"
            } else {
                current.currentUser.bio
            }
            val resolvedUid = userId.ifBlank { current.currentUser.id }
            current.copy(
                currentUser = current.currentUser.copy(
                    id = resolvedUid,
                    fullName = fullName.ifBlank { current.currentUser.fullName },
                    username = username.ifBlank { current.currentUser.username },
                    avatarUrl = avatarUrl.ifBlank { current.currentUser.avatarUrl },
                    bio = currentBio,
                    postsCount = current.posts.count { it.authorId == resolvedUid }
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
        if (post != null) {
            observePostComments(post.id)
        } else {
            postCommentsJob?.cancel()
        }
    }

    fun setSelectedPostDetail(post: Post?) {
        _state.update { it.copy(selectedPostDetail = post) }
    }

    fun setSelectedStory(story: Story?) {
        _state.update { it.copy(selectedStory = story) }
    }

    fun setActiveChatThread(thread: ChatThread?) {
        _state.update { it.copy(activeChatThread = thread) }
        if (thread != null) {
            observeMessagesForActiveChat(thread.id)
        } else {
            chatMessagesJob?.cancel()
        }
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
