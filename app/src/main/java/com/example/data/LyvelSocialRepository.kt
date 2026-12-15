package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.media.CloudinaryNetworkException
import com.example.media.CompletedUploadResult
import com.example.media.MediaUploadHelper
import com.example.media.OfflineMediaStore
import com.example.media.OfflineSavedItem
import com.example.media.PendingMediaUpload
import com.example.media.PendingUploadCoordinator
import com.example.media.PendingUploadKind
import com.example.media.PendingUploadQueueStore
import com.example.media.UploadProgressState
import com.example.model.*
import com.example.network.NetworkConnectivityObserver
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import org.json.JSONObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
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

object LyvelDemoSeeder {
    const val LYVEL_LOGO_URI = "android.resource://com.aistudio.lyricpulse.krvwpm/drawable/lyvel_launcher_icon_1796738363945"

    val officialUser = User(
        id = "lyvel_official",
        username = "lyvel_official",
        fullName = "LYVEL Official",
        avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80",
        bio = "Welcome to LYVEL - Share, Watch & Chat",
        website = "https://lyvel.app",
        followersCount = 1250,
        followingCount = 42,
        postsCount = 3,
        isVerified = true
    )

    val developerUser = User(
        id = "lyveloficialdeveloper",
        username = "lyveloficialdeveloper",
        fullName = "LYVEL Developer",
        avatarUrl = LYVEL_LOGO_URI,
        bio = "Kenya • On Lyvel - Welcome to LYVEL",
        website = "https://lyvel.app",
        followersCount = 450,
        followingCount = 18,
        postsCount = 3,
        isVerified = true,
        isDeveloper = true
    )

    val alexAmaniUser = User(
        id = "aleckamani",
        username = "aleckamani",
        fullName = "Alex Amani",
        avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
        bio = "Creator & Photographer in Mombasa, Kenya 🇰🇪",
        website = "",
        followersCount = 890,
        followingCount = 112,
        postsCount = 2,
        isVerified = false
    )

    val juniorEvylUser = User(
        id = "juniorevyl",
        username = "juniorevyl",
        fullName = "Junior Evyl",
        avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
        bio = "Founder & Lead Developer @ LYVEL 🇰🇪",
        website = "https://lyvel.app",
        followersCount = 3200,
        followingCount = 65,
        postsCount = 1,
        isVerified = true,
        isDeveloper = true,
        isAdmin = true
    )

    val initialCreators = listOf(officialUser, developerUser, alexAmaniUser, juniorEvylUser)

    val demoPosts = listOf(
        // Post 1 for lyvel_official: Welcome to LYVEL photo
        Post(
            id = "lyvel_post_1",
            authorId = "lyvel_official",
            authorName = "LYVEL Official",
            authorAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            type = "image",
            mediaUrl = "https://images.unsplash.com/photo-1694786001018-b43efc0a7983?w=1080&auto=format&fit=crop&q=80",
            caption = "Welcome to LYVEL! Share photos, watch Shorts and chat with friends across Kenya and the world. 🌊✨",
            hashtags = listOf("#lyvel", "#mombasa", "#beach", "#kenya"),
            location = "Mombasa, Kenya",
            likesCount = 342,
            commentsCount = 28,
            viewsCount = 1520L,
            createdAt = System.currentTimeMillis() - 3600_000L
        ),
        // Post 2 for lyvel_official: Short video of Kenya / Mombasa (clean, original, no watermark)
        Post(
            id = "lyvel_post_2",
            authorId = "lyvel_official",
            authorName = "LYVEL Official",
            authorAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            type = "video",
            mediaUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=1080&auto=format&fit=crop&q=80",
            videoUrl = "https://res.cloudinary.com/demo/video/upload/samples/sea-turtle.mp4",
            caption = "Breathtaking coastal morning waves along Diani Beach in Mombasa, Kenya 🇰🇪 Enjoy clean and high quality original Shorts on LYVEL!",
            hashtags = listOf("#lyvelshorts", "#coastal", "#mombasa", "#kenya"),
            location = "Diani Beach, Mombasa",
            likesCount = 512,
            commentsCount = 45,
            viewsCount = 2840L,
            createdAt = System.currentTimeMillis() - 7200_000L
        ),
        // Post 3 for lyvel_official: Photo post of Nairobi
        Post(
            id = "lyvel_post_3",
            authorId = "lyvel_official",
            authorName = "LYVEL Official",
            authorAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80",
            isAuthorVerified = true,
            type = "image",
            mediaUrl = "https://images.unsplash.com/photo-1516026672322-bc52d61a55d5?w=1080&auto=format&fit=crop&q=80",
            caption = "Golden hour vibes across Nairobi. Proud to build and grow alongside our vibrant creative community in Kenya! 🇰🇪✨",
            hashtags = listOf("#nairobi", "#kenya", "#community", "#creators"),
            location = "Nairobi, Kenya",
            likesCount = 890,
            commentsCount = 74,
            viewsCount = 4100L,
            createdAt = System.currentTimeMillis() - 14400_000L
        ),
        // Post 1 for lyveloficialdeveloper
        Post(
            id = "dev_post_1",
            authorId = "lyveloficialdeveloper",
            authorName = "LYVEL Developer",
            authorAvatar = LYVEL_LOGO_URI,
            isAuthorVerified = true,
            type = "image",
            mediaUrl = "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=1080&auto=format&fit=crop&q=80",
            caption = "Excited to welcome everyone to LYVEL! We're building new creative tools for creators and communities in Kenya and beyond 🇰🇪🚀",
            hashtags = listOf("#lyvel", "#tech", "#kenya", "#developer"),
            location = "Nairobi, Kenya",
            likesCount = 245,
            commentsCount = 19,
            viewsCount = 1120L,
            createdAt = System.currentTimeMillis() - 18000_000L
        ),
        // Post 2 for lyveloficialdeveloper
        Post(
            id = "dev_post_2",
            authorId = "lyveloficialdeveloper",
            authorName = "LYVEL Developer",
            authorAvatar = LYVEL_LOGO_URI,
            isAuthorVerified = true,
            type = "image",
            mediaUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=1080&auto=format&fit=crop&q=80",
            caption = "Exploring historic Mombasa today. The creative energy across the coast is truly amazing. What are your favorite spots in Kenya? 🌊",
            hashtags = listOf("#mombasa", "#coast", "#creators"),
            location = "Mombasa, Kenya",
            likesCount = 198,
            commentsCount = 14,
            viewsCount = 890L,
            createdAt = System.currentTimeMillis() - 25200_000L
        ),
        // Post 3 for lyveloficialdeveloper
        Post(
            id = "dev_post_3",
            authorId = "lyveloficialdeveloper",
            authorName = "LYVEL Developer",
            authorAvatar = LYVEL_LOGO_URI,
            isAuthorVerified = true,
            type = "image",
            mediaUrl = "https://images.unsplash.com/photo-1534177616072-ef7dc120449d?w=1080&auto=format&fit=crop&q=80",
            caption = "Weekend safari views in Amboseli. Share your best Kenyan nature and wildlife shots on LYVEL! 🦁🌿",
            hashtags = listOf("#safari", "#amboseli", "#wildlife", "#kenya"),
            location = "Amboseli National Park, Kenya",
            likesCount = 310,
            commentsCount = 27,
            viewsCount = 1430L,
            createdAt = System.currentTimeMillis() - 36000_000L
        )
    )

    val demoReels = demoPosts.filter { it.type == "video" }.map { vp ->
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
            likesCount = vp.likesCount,
            commentsCount = vp.commentsCount,
            sharesCount = vp.sharesCount,
            viewsCount = vp.viewsCount.toInt()
        )
    }

    fun isForbiddenPost(post: Post): Boolean {
        val text = (post.caption + " " + post.authorName + " " + (post.videoUrl ?: "") + " " + post.mediaUrl).lowercase()
        return text.contains("test") ||
               text.contains("realbazzy") ||
               text.contains("bazzy") ||
               text.contains("saloon") ||
               text.contains("tiktok") ||
               text.contains("instagram") ||
               text.contains("watermark") ||
               text.contains("unknown") ||
               text.contains("lorem") ||
               text.contains("todo")
    }

    fun isForbiddenIdentity(id: String, username: String, fullName: String): Boolean {
        val lowerId = id.lowercase()
        val lowerUsername = username.lowercase()
        val lowerName = fullName.lowercase()
        if (lowerId == "testlyvel" || lowerUsername == "testlyvel") return true
        if (lowerId.contains("test") || lowerUsername.contains("test") || lowerName.contains("test")) return true
        if (lowerName.contains("unknown") || lowerUsername.contains("unknown")) return true
        return false
    }

    fun isForbiddenUser(u: User): Boolean = isForbiddenIdentity(u.id, u.username, u.fullName)

    fun isForbiddenUser(u: UserSummary): Boolean = isForbiddenIdentity(u.id, u.username, u.fullName)

    fun sanitizePost(post: Post): Post {
        if (isForbiddenPost(post)) {
            return demoPosts.first()
        }
        val name = if (post.authorName.isBlank() || post.authorName.lowercase() in listOf("test", "unknown", "user")) "LYVEL Official" else post.authorName
        val avatar = if (post.authorAvatar.isBlank()) "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80" else post.authorAvatar
        return post.copy(authorName = name, authorAvatar = avatar)
    }
}

data class LyvelSocialState(
    val currentUser: User = User(
        id = "user_me",
        username = "lyvel_user",
        fullName = "LYVEL Member",
        avatarUrl = "",
        bio = "Welcome to LYVEL - Share, Watch & Chat",
        website = "",
        followersCount = 0,
        followingCount = 0,
        postsCount = 0,
        isVerified = false,
        highlights = emptyList()
    ),
    val creators: List<User> = LyvelDemoSeeder.initialCreators,
    val stories: List<Story> = emptyList(),
    val posts: List<Post> = emptyList(),
    val reels: List<Reel> = emptyList(),
    val chatThreads: List<ChatThread> = emptyList(),
    val messagesByChatId: Map<String, List<DirectMessage>> = emptyMap(),
    val notifications: List<NotificationItem> = emptyList(),
    val activeLiveStream: LiveStreamSession? = null,
    val reports: List<ReportItem> = emptyList(),
    val selectedPostComments: Post? = null,
    val selectedReelComments: Reel? = null,
    val selectedPostDetail: Post? = null,
    val selectedStory: Story? = null,
    val activeChatThread: ChatThread? = null,
    val viewingUserProfile: User? = null,
    val isLiveStreamingHost: Boolean = false,
    val searchQuery: String = "",
    val searchCategory: String = "All",
    val homeFeedMode: HomeFeedMode = HomeFeedMode.FEED,
    val selectedLearnTopic: LearnTopic = LearnTopic.ALL,
    val learnSubTab: LearnSubTab = LearnSubTab.LESSONS,
    val schoolLessons: List<SchoolLesson> = LyvelSchoolData.lessons,
    val schoolQuizzes: List<SchoolQuiz> = LyvelSchoolData.quizzes,
    val completedLessonIds: Set<String> = emptySet(),
    val quizBestScores: Map<String, Pair<Int, Int>> = emptyMap(),
    val studyGroups: List<StudyGroup> = LyvelSchoolData.initialStudyGroups,
    val activeStudyGroup: StudyGroup? = null,
    val studyGroupMessagesByGroupId: Map<String, List<StudyGroupMessage>> = LyvelSchoolData.initialMessagesByGroup,
    val offlineSavedItems: List<OfflineSavedItem> = emptyList(),
    val offlineSavingIds: Set<String> = emptySet(),
    val ghostModeEnabled: Boolean = false,
    val uploadState: UploadProgressState = UploadProgressState.Idle,
    val uploadError: String? = null,
    val pendingUploads: List<PendingMediaUpload> = emptyList(),
    val connectionStatus: ConnectionStatus = ConnectionStatus(),
    val myFollowerIds: Set<String> = emptySet(),
    val followListUsers: List<User> = emptyList(),
    val isFollowListLoading: Boolean = false,
    val totalJoinedUsersCount: Int = 0,
    val adminUsersDirectory: List<User> = emptyList(),
    val suspendedUserIds: Set<String> = emptySet(),
    val suspendedPostIds: Set<String> = emptySet()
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
    private val viewedReelIdsInSession = mutableSetOf<String>()
    private val viewedStoryIdsInSession = mutableSetOf<String>()
    private val likedPostIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val likedReelIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val likedCommentIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val likedStoryIds = mutableSetOf<String>()
    private val repostedPostIds = mutableSetOf<String>()
    private val repostedReelIds = mutableSetOf<String>()
    private val savedPostIds = mutableSetOf<String>()
    private val savedReelIds = mutableSetOf<String>()
    private val locallyReadChatIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val locallyReadMessageIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val lastReadTimestampByChat = java.util.Collections.synchronizedMap(mutableMapOf<String, Long>())
    private val pendingOutboxByChat = java.util.Collections.synchronizedMap(mutableMapOf<String, MutableList<DirectMessage>>())
    private val nonRetriableFailedIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val recentMessageTimestamps = java.util.Collections.synchronizedList(mutableListOf<Long>())
    private val followedUserIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val inFlightFollowIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val inFlightPostLikeIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val inFlightCommentLikeIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    private var connectivityJob: Job? = null
    private var postsSyncJob: Job? = null
    private var storiesSyncJob: Job? = null
    private var liveSyncJob: Job? = null
    private var liveCommentsJob: Job? = null
    private var postCommentsJob: Job? = null
    private var chatsSyncJob: Job? = null
    private var chatMessagesJob: Job? = null
    private var blockedSyncJob: Job? = null
    private var profilesSyncJob: Job? = null
    private var followingSyncJob: Job? = null
    private var followersSyncJob: Job? = null
    private var likedPostsSyncJob: Job? = null
    private var likedCommentsSyncJob: Job? = null
    private var presenceHeartbeatJob: Job? = null
    private var activeChatPresenceJob: Job? = null
    private var activeProfilePresenceJob: Job? = null
    private var reportsSyncJob: Job? = null
    private var suspendedUsersSyncJob: Job? = null
    private var suspendedPostsSyncJob: Job? = null
    private var notificationsSyncJob: Job? = null
    private var followListJob: Job? = null
    private var studyGroupsSyncJob: Job? = null
    private var studyGroupMessagesJob: Job? = null
    private var pendingQueueJob: Job? = null
    private var pendingCompletedJob: Job? = null
    private var appContextRef: Context? = null
    private var joinedLiveSessionId: String? = null
    private var activeLiveObservedId: String? = null
    private val hasFollowingSynced = java.util.concurrent.atomic.AtomicBoolean(false)
    private val allowedLearnCategories = setOf("kcse", "kiswahili", "maths", "school", "business", "farming", "tech")
    @Volatile
    private var isForegroundActive: Boolean = false

    private data class LocalProfileOverride(
        val fullName: String,
        val bio: String,
        val website: String,
        val avatarUrl: String,
        val updatedAtMs: Long,
        val pendingCloudSync: Boolean
    )

    private val inMemoryProfileOverrides = java.util.Collections.synchronizedMap(mutableMapOf<String, LocalProfileOverride>())
    private val localSuspendedUserIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val localSuspendedPostIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    companion object {
        const val MAX_MESSAGE_LENGTH = 2000
        const val RATE_LIMIT_MAX_MESSAGES = 8
        const val RATE_LIMIT_WINDOW_MS = 10_000L
        private const val PREFS_PROFILE_OVERRIDES = "lyvel_profile_overrides"
        private const val PREFS_MODERATION = "lyvel_moderation_prefs"
    }

    private fun isCloudAuthenticated(): Boolean {
        return firestoreDataSource != null && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
    }

    private fun isCurrentUserAdmin(): Boolean {
        val current = _state.value.currentUser
        if (current.isAdmin) return true
        val firebaseUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        return isAdminIdentity(
            username = current.username,
            email = firebaseUser?.email,
            userId = current.id.ifBlank { firebaseUser?.uid.orEmpty() }
        )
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
                    retryPendingMessages()
                    retryPendingProfileSync()
                    appContextRef?.let { ctx ->
                        PendingUploadCoordinator.processPendingQueueAsync(ctx)
                    }
                    if (isForegroundActive) {
                        setPresenceOnline(true)
                    }
                    if (wasOnline == false) {
                        // Internet returned: re-attach listeners and force fresh server sync
                        startRealtimeSync(scope)
                        refreshFromServer()
                    }
                } else {
                    presenceHeartbeatJob?.cancel()
                    _state.update { current ->
                        current.copy(
                            currentUser = current.currentUser.copy(
                                isOnline = false,
                                lastSeenMs = System.currentTimeMillis()
                            )
                        )
                    }
                }
                wasOnline = online
            }
        }
    }

    fun setPresenceOnline(online: Boolean) {
        isForegroundActive = online
        val deviceOnline = connectivityObserver?.checkNow() ?: _state.value.connectionStatus.isDeviceOnline
        val effectiveOnline = online && deviceOnline
        val nowMs = System.currentTimeMillis()
        _state.update { current ->
            current.copy(
                currentUser = current.currentUser.copy(
                    isOnline = effectiveOnline,
                    lastSeenMs = nowMs
                )
            )
        }
        presenceHeartbeatJob?.cancel()
        if (!isCloudAuthenticated()) return
        val ds = firestoreDataSource ?: return
        repoScope.launch(NonCancellable) {
            val res = ds.updatePublicPresence(effectiveOnline, nowMs)
            if (res.isFailure && _state.value.currentUser.id.isNotBlank()) {
                ds.upsertPublicProfile(_state.value.currentUser, isOnline = effectiveOnline)
            }
        }
        if (effectiveOnline) {
            presenceHeartbeatJob = repoScope.launch {
                while (isForegroundActive && isCloudAuthenticated()) {
                    delay(30_000L)
                    val stillOnline = connectivityObserver?.checkNow() ?: _state.value.connectionStatus.isDeviceOnline
                    if (isForegroundActive && stillOnline && isCloudAuthenticated()) {
                        ds.updatePublicPresence(true, System.currentTimeMillis())
                    }
                }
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

        val likedPostsResult = ds.fetchMyLikedPostIdsFromServer()
        if (likedPostsResult.isSuccess) {
            applyLoadedLikedPostIds(likedPostsResult.getOrDefault(emptySet()))
        }

        val likedCommentsResult = ds.fetchMyLikedCommentIdsFromServer()
        if (likedCommentsResult.isSuccess) {
            applyLoadedLikedCommentIds(likedCommentsResult.getOrDefault(emptySet()))
        }

        runCatching { ds.cleanupForbiddenDataAndSeedRealDemo() }
        retryPendingProfileSync()

        val postsResult = ds.fetchPublicPostsFromServer()
        if (postsResult.isSuccess) {
            applyRemotePosts(postsResult.getOrDefault(emptyList()), isFromCache = false)
        }

        val storiesResult = ds.fetchPublicStoriesFromServer()
        if (storiesResult.isSuccess) {
            applyRemoteStories(storiesResult.getOrDefault(emptyList()))
        } else {
            pruneExpiredStories()
        }

        val liveResult = ds.fetchActiveLiveSessionsFromServer()
        if (liveResult.isSuccess) {
            applyRemoteLiveSessions(liveResult.getOrDefault(emptyList()))
        }

        val chatsResult = ds.fetchSharedUserChatsFromServer()
        if (chatsResult.isSuccess) {
            applyRemoteChats(chatsResult.getOrDefault(emptyList()), replaceFromServer = true)
        }

        val activeChatId = _state.value.activeChatThread?.id
        if (activeChatId != null) {
            val msgsResult = ds.fetchSharedChatMessagesFromServer(activeChatId)
            if (msgsResult.isSuccess) {
                val remoteMsgs = msgsResult.getOrDefault(emptyList()).map { msg ->
                    if (locallyReadChatIds.contains(activeChatId) || locallyReadMessageIds.contains(msg.id)) {
                        msg.copy(isRead = true, sendStatus = MessageSendStatus.READ)
                    } else msg
                }
                val merged = mergeChatMessagesWithOutbox(activeChatId, remoteMsgs)
                _state.update { current ->
                    current.copy(
                        messagesByChatId = current.messagesByChatId + (activeChatId to merged)
                    )
                }
            }
        }

        val firstError = postsResult.exceptionOrNull() ?: liveResult.exceptionOrNull() ?: chatsResult.exceptionOrNull()
        refreshCreatorsFollowStatsAsync()
        if (isCurrentUserAdmin()) {
            refreshAdminMetrics()
        }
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

    fun refreshCreatorsFollowStatsAsync() {
        val ds = firestoreDataSource ?: return
        if (!isCloudAuthenticated()) return
        val targets = _state.value.creators.take(25)
        if (targets.isEmpty()) return
        repoScope.launch {
            val updates = mutableMapOf<String, UserFollowStats>()
            targets.forEach { creator ->
                val stats = ds.fetchUserFollowStats(creator.id).getOrNull()
                if (stats != null) {
                    updates[creator.id] = stats
                }
            }
            if (updates.isNotEmpty()) {
                _state.update { current ->
                    val updatedCreators = current.creators.map { c ->
                        val stats = updates[c.id]
                        if (stats != null) {
                            c.copy(
                                followersCount = stats.followersCount,
                                followingCount = stats.followingCount,
                                isFollowing = if (hasFollowingSynced.get()) followedUserIds.contains(c.id) else stats.isFollowing
                            )
                        } else c
                    }
                    val updatedViewing = current.viewingUserProfile?.let { viewed ->
                        val stats = updates[viewed.id]
                        if (stats != null) {
                            viewed.copy(
                                followersCount = stats.followersCount,
                                followingCount = stats.followingCount,
                                isFollowing = if (hasFollowingSynced.get()) followedUserIds.contains(viewed.id) else stats.isFollowing
                            )
                        } else viewed
                    }
                    current.copy(creators = updatedCreators, viewingUserProfile = updatedViewing)
                }
            }
        }
    }

    fun startRealtimeSync(scope: CoroutineScope = repoScope) {
        startConnectivityMonitoring(scope)
        val ds = firestoreDataSource ?: return
        scope.launch {
            ds.ensureNetworkEnabled()
            ds.cleanupForbiddenDataAndSeedRealDemo()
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

        storiesSyncJob?.cancel()
        storiesSyncJob = scope.launch {
            ds.observePublicStories()
                .catch { e -> Log.w("LyvelRepo", "Stories sync error: ${e.message}") }
                .collect { snapshotResult ->
                    applyRemoteStories(snapshotResult.items)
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
            ds.observeSharedUserChats()
                .catch { e -> Log.w("LyvelRepo", "Chats sync error: ${e.message}") }
                .collect { snapshotResult ->
                    applyRemoteChats(snapshotResult.items, replaceFromServer = !snapshotResult.isFromCache)
                }
        }

        blockedSyncJob?.cancel()
        blockedSyncJob = scope.launch {
            ds.observeBlockedUserIds()
                .catch { e -> Log.w("LyvelRepo", "Blocked users sync error: ${e.message}") }
                .collect { blockedIds ->
                    _state.update { current ->
                        val updatedUser = current.currentUser.copy(blockedUserIds = blockedIds)
                        val updatedThreads = current.chatThreads.filterNot { blockedIds.contains(it.otherUser.id) }
                        val updatedActive = current.activeChatThread?.takeUnless { blockedIds.contains(it.otherUser.id) }
                        current.copy(
                            currentUser = updatedUser,
                            chatThreads = updatedThreads,
                            activeChatThread = updatedActive
                        )
                    }
                }
        }

        profilesSyncJob?.cancel()
        profilesSyncJob = scope.launch {
            ds.observePublicProfiles()
                .catch { e -> Log.w("LyvelRepo", "Public profiles sync error: ${e.message}") }
                .collect { remoteUsers ->
                    val nowMs = System.currentTimeMillis()
                    _state.update { current ->
                        val existingById = current.creators.associateBy { it.id }
                        val followingSynced = hasFollowingSynced.get()
                        val filteredRemoteUsers = remoteUsers.filterNot { LyvelDemoSeeder.isForbiddenUser(it) }
                        val mergedUsers = filteredRemoteUsers.map { rawRu ->
                            val ru = when {
                                rawRu.username.equals("lyveloficialdeveloper", ignoreCase = true) -> rawRu.copy(
                                    fullName = rawRu.fullName.ifBlank { "LYVEL Developer" },
                                    avatarUrl = rawRu.avatarUrl.ifBlank { LyvelDemoSeeder.LYVEL_LOGO_URI },
                                    bio = if (rawRu.bio.isBlank() || rawRu.bio.contains("Welcome to LYVEL - Share", true) || rawRu.bio.contains("New on Lyvel", true)) {
                                        "Kenya • On Lyvel - Welcome to LYVEL"
                                    } else rawRu.bio,
                                    isVerified = true,
                                    isDeveloper = true
                                )
                                rawRu.username.equals("aleckamani", ignoreCase = true) -> rawRu.copy(
                                    fullName = if (rawRu.fullName.isBlank() || rawRu.fullName.contains("test", true)) "Alex Amani" else rawRu.fullName,
                                    bio = rawRu.bio.ifBlank { "Creator & Photographer in Mombasa, Kenya 🇰🇪" }
                                )
                                else -> rawRu
                            }
                            val existing = existingById[ru.id]
                            val followingState = if (followingSynced || inFlightFollowIds.contains(ru.id)) {
                                followedUserIds.contains(ru.id)
                            } else {
                                followedUserIds.contains(ru.id) || (existing?.isFollowing == true)
                            }
                            val postCountForUser = current.posts.count {
                                it.authorId == ru.id ||
                                    (ru.username.equals("lyveloficialdeveloper", true) && it.authorId == "lyveloficialdeveloper")
                            }
                            val minDevPosts = if (ru.username.equals("lyveloficialdeveloper", ignoreCase = true)) 3 else 0
                            if (existing != null) {
                                ru.copy(
                                    followersCount = maxOf(ru.followersCount, existing.followersCount),
                                    followingCount = maxOf(ru.followingCount, existing.followingCount),
                                    postsCount = maxOf(postCountForUser, maxOf(existing.postsCount, minDevPosts)),
                                    isFollowing = followingState
                                )
                            } else {
                                ru.copy(
                                    postsCount = maxOf(postCountForUser, minDevPosts),
                                    isFollowing = followingState
                                )
                            }
                        }
                        val dedupedMergedUsers = mergedUsers
                            .groupBy { it.username.lowercase().ifBlank { it.id.lowercase() } }
                            .values
                            .map { group ->
                                group.firstOrNull { it.id != "aleckamani" && it.id != "lyveloficialdeveloper" }
                                    ?: group.first()
                            }
                        val remoteIds = dedupedMergedUsers.map { it.id }.toSet()
                        val remoteUsernames = dedupedMergedUsers.map { it.username.lowercase() }.toSet()
                        val remaining = current.creators
                            .filterNot { it.id in remoteIds || it.username.lowercase() in remoteUsernames || LyvelDemoSeeder.isForbiddenUser(it) }
                            .map {
                                val followingState = if (followingSynced) followedUserIds.contains(it.id) else (followedUserIds.contains(it.id) || it.isFollowing)
                                it.copy(isFollowing = followingState)
                            }
                        val allCreatorsRaw = dedupedMergedUsers + remaining
                        val activeSuspended = current.suspendedUserIds + synchronized(localSuspendedUserIds) { localSuspendedUserIds.toSet() }
                        val allCreators = allCreatorsRaw
                            .filterNot { it.id in activeSuspended }
                            .map { it.copy(isSuspended = false) }
                        val directoryMerged = (allCreatorsRaw + current.currentUser)
                            .filterNot { it.id == "user_me" && it.username == "lyvel_user" }
                            .filterNot { LyvelDemoSeeder.isForbiddenUser(it) }
                            .distinctBy { it.id }
                            .map { it.copy(isSuspended = it.id in activeSuspended) }
                        val updatedViewing = current.viewingUserProfile
                            ?.takeUnless { it.id in activeSuspended }
                            ?.let { viewed ->
                                allCreators.firstOrNull { it.id == viewed.id } ?: viewed.copy(
                                    isFollowing = if (followingSynced) followedUserIds.contains(viewed.id) else (followedUserIds.contains(viewed.id) || viewed.isFollowing)
                                )
                            }
                        val updatedThreads = current.chatThreads
                            .filterNot { LyvelDemoSeeder.isForbiddenUser(it.otherUser) || it.otherUser.id in activeSuspended }
                            .map { thread -> hydrateThreadPresence(thread, allCreators, nowMs) }
                        val updatedActiveThread = current.activeChatThread
                            ?.takeUnless { LyvelDemoSeeder.isForbiddenUser(it.otherUser) || it.otherUser.id in activeSuspended }
                            ?.let { active ->
                                hydrateThreadPresence(active, allCreators, nowMs)
                            }
                        current.copy(
                            creators = allCreators,
                            adminUsersDirectory = if (isCurrentUserAdmin()) directoryMerged else emptyList(),
                            totalJoinedUsersCount = maxOf(current.totalJoinedUsersCount, directoryMerged.size),
                            viewingUserProfile = updatedViewing,
                            chatThreads = updatedThreads,
                            activeChatThread = updatedActiveThread
                        )
                    }
                    refreshCreatorsFollowStatsAsync()
                    if (isCurrentUserAdmin()) {
                        refreshAdminMetrics()
                    }
                }
        }

        followingSyncJob?.cancel()
        followingSyncJob = scope.launch {
            ds.observeMyFollowingIds()
                .catch { e -> Log.w("LyvelRepo", "Following sync error: ${e.message}") }
                .collect { remoteFollowing ->
                    hasFollowingSynced.set(true)
                    synchronized(followedUserIds) {
                        followedUserIds.clear()
                        followedUserIds.addAll(remoteFollowing)
                    }
                    _state.update { current ->
                        val updatedCreators = current.creators.map { creator ->
                            creator.copy(isFollowing = remoteFollowing.contains(creator.id))
                        }
                        val updatedReels = current.reels.map { reel ->
                            reel.copy(isFollowing = remoteFollowing.contains(reel.creatorId))
                        }
                        val updatedViewing = current.viewingUserProfile?.let { viewed ->
                            viewed.copy(isFollowing = remoteFollowing.contains(viewed.id))
                        }
                        val updatedFollowList = current.followListUsers.map { u ->
                            u.copy(isFollowing = remoteFollowing.contains(u.id))
                        }
                        current.copy(
                            creators = updatedCreators,
                            reels = updatedReels,
                            viewingUserProfile = updatedViewing,
                            followListUsers = updatedFollowList,
                            currentUser = current.currentUser.copy(followingCount = remoteFollowing.size)
                        )
                    }
                }
        }

        followersSyncJob?.cancel()
        followersSyncJob = scope.launch {
            ds.observeMyFollowersIds()
                .catch { e -> Log.w("LyvelRepo", "Followers sync error: ${e.message}") }
                .collect { remoteFollowers ->
                    _state.update { current ->
                        current.copy(
                            myFollowerIds = remoteFollowers,
                            currentUser = current.currentUser.copy(followersCount = remoteFollowers.size)
                        )
                    }
                }
        }

        notificationsSyncJob?.cancel()
        notificationsSyncJob = scope.launch {
            ds.observeMyNotifications()
                .catch { e -> Log.w("LyvelRepo", "Notifications sync error: ${e.message}") }
                .collect { remoteNotifications ->
                    _state.update { current ->
                        val remoteIds = remoteNotifications.map { it.id }.toSet()
                        val localOnly = current.notifications.filter {
                            it.id !in remoteIds && (it.type == NotificationType.DEVELOPER_UPDATE || it.type == NotificationType.CHANNEL_POST)
                        }
                        val merged = (remoteNotifications + localOnly).sortedByDescending { it.timestamp }
                        current.copy(notifications = merged)
                    }
                }
        }

        likedPostsSyncJob?.cancel()
        likedPostsSyncJob = scope.launch {
            ds.observeMyLikedPostIds()
                .catch { e -> Log.w("LyvelRepo", "Liked posts sync error: ${e.message}") }
                .collect { remoteLikedIds ->
                    applyLoadedLikedPostIds(remoteLikedIds)
                }
        }

        likedCommentsSyncJob?.cancel()
        likedCommentsSyncJob = scope.launch {
            ds.observeMyLikedCommentIds()
                .catch { e -> Log.w("LyvelRepo", "Liked comments sync error: ${e.message}") }
                .collect { remoteLikedCommentIds ->
                    applyLoadedLikedCommentIds(remoteLikedCommentIds)
                }
        }

        reportsSyncJob?.cancel()
        reportsSyncJob = scope.launch {
            ds.observeReports(isAdmin = isCurrentUserAdmin())
                .catch { e -> Log.w("LyvelRepo", "Reports sync error: ${e.message}") }
                .collect { remoteReports ->
                    _state.update { current ->
                        val remoteIds = remoteReports.map { it.id }.toSet()
                        val localUnsynced = current.reports.filterNot { it.id in remoteIds }
                        current.copy(reports = (remoteReports + localUnsynced).sortedByDescending { it.timestamp })
                    }
                }
        }

        suspendedUsersSyncJob?.cancel()
        suspendedUsersSyncJob = scope.launch {
            ds.observeSuspendedUserIds()
                .catch { e -> Log.w("LyvelRepo", "Suspended users sync error: ${e.message}") }
                .collect { remoteSuspendedUsers ->
                    val mergedSuspendedUsers = remoteSuspendedUsers + synchronized(localSuspendedUserIds) { localSuspendedUserIds.toSet() }
                    _state.update { current ->
                        val updatedDirectory = current.adminUsersDirectory.map { u ->
                            u.copy(isSuspended = u.id in mergedSuspendedUsers)
                        }
                        current.copy(
                            suspendedUserIds = mergedSuspendedUsers,
                            creators = current.creators.filterNot { it.id in mergedSuspendedUsers },
                            posts = current.posts.filterNot { it.authorId in mergedSuspendedUsers },
                            reels = current.reels.filterNot { it.creatorId in mergedSuspendedUsers },
                            stories = current.stories.filterNot { it.authorId in mergedSuspendedUsers },
                            chatThreads = current.chatThreads.filterNot { it.otherUser.id in mergedSuspendedUsers },
                            activeChatThread = current.activeChatThread?.takeUnless { it.otherUser.id in mergedSuspendedUsers },
                            viewingUserProfile = current.viewingUserProfile?.takeUnless { it.id in mergedSuspendedUsers },
                            adminUsersDirectory = updatedDirectory
                        )
                    }
                }
        }

        suspendedPostsSyncJob?.cancel()
        suspendedPostsSyncJob = scope.launch {
            ds.observeSuspendedPostIds()
                .catch { e -> Log.w("LyvelRepo", "Suspended posts sync error: ${e.message}") }
                .collect { remoteSuspendedPosts ->
                    val mergedSuspendedPosts = remoteSuspendedPosts + synchronized(localSuspendedPostIds) { localSuspendedPostIds.toSet() }
                    _state.update { current ->
                        current.copy(
                            suspendedPostIds = mergedSuspendedPosts,
                            posts = current.posts.filterNot { it.id in mergedSuspendedPosts },
                            reels = current.reels.filterNot { it.id.removePrefix("reel_") in mergedSuspendedPosts },
                            selectedPostDetail = current.selectedPostDetail?.takeUnless { it.id in mergedSuspendedPosts },
                            selectedPostComments = current.selectedPostComments?.takeUnless { it.id in mergedSuspendedPosts }
                        )
                    }
                }
        }

        studyGroupsSyncJob?.cancel()
        studyGroupsSyncJob = scope.launch {
            ds.observeStudyGroups()
                .catch { e -> Log.w("LyvelRepo", "Study groups sync error: ${e.message}") }
                .collect { remoteGroups ->
                    _state.update { current ->
                        val remoteById = remoteGroups.associateBy { it.id }
                        val mergedDefaults = LyvelSchoolData.initialStudyGroups.map { local ->
                            remoteById[local.id] ?: local
                        }
                        val defaultIds = LyvelSchoolData.initialStudyGroups.map { it.id }.toSet()
                        val customRemote = remoteGroups.filterNot { it.id in defaultIds }
                        val localCustom = current.studyGroups.filterNot { g ->
                            g.id in defaultIds || remoteById.containsKey(g.id)
                        }
                        val combined = (customRemote + mergedDefaults + localCustom)
                            .distinctBy { it.id }
                            .map { g ->
                                val joined = g.memberIds.contains(current.currentUser.id) || g.isJoined
                                g.copy(isJoined = joined)
                            }
                            .sortedByDescending { it.lastTimestamp }
                        val updatedActive = current.activeStudyGroup?.let { active ->
                            combined.firstOrNull { it.id == active.id } ?: active
                        }
                        current.copy(
                            studyGroups = combined,
                            activeStudyGroup = updatedActive
                        )
                    }
                }
        }
    }

    private fun sendNotificationSafe(
        recipientUserId: String,
        notificationId: String,
        type: NotificationType,
        message: String,
        targetPostId: String? = null,
        targetChatId: String? = null,
        targetUserId: String? = null
    ) {
        val ds = firestoreDataSource ?: return
        if (!isCloudAuthenticated()) return
        val actor = _state.value.currentUser
        if (recipientUserId.isBlank() || recipientUserId == actor.id || recipientUserId == "unknown") return
        repoScope.launch {
            runCatching {
                ds.createUserNotification(
                    recipientUserId = recipientUserId,
                    notificationId = notificationId,
                    type = type,
                    actor = actor,
                    message = message,
                    targetPostId = targetPostId,
                    targetChatId = targetChatId,
                    targetUserId = targetUserId ?: actor.id
                )
            }
        }
    }

    internal fun applyLoadedLikedPostIds(remoteLikedIds: Set<String>) {
        synchronized(likedPostIds) {
            val preserved = inFlightPostLikeIds.filter { likedPostIds.contains(it) }.toSet()
            val excludedInFlight = inFlightPostLikeIds.filter { !likedPostIds.contains(it) }.toSet()
            likedPostIds.clear()
            likedPostIds.addAll((remoteLikedIds - excludedInFlight) + preserved)
        }
        synchronized(likedReelIds) {
            val localNonPostReels = likedReelIds.filter { !it.startsWith("reel_") }.toSet()
            likedReelIds.clear()
            likedReelIds.addAll(localNonPostReels)
            likedPostIds.forEach { pid -> likedReelIds.add("reel_$pid") }
        }
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                post.copy(isLiked = likedPostIds.contains(post.id))
            }
            val updatedReels = current.reels.map { reel ->
                val linkedPostId = reel.id.removePrefix("reel_").takeIf { reel.id.startsWith("reel_") }
                val liked = likedReelIds.contains(reel.id) || (linkedPostId != null && likedPostIds.contains(linkedPostId))
                reel.copy(isLiked = liked)
            }
            val updatedDetail = current.selectedPostDetail?.let { sel ->
                updatedPosts.firstOrNull { it.id == sel.id } ?: sel.copy(isLiked = likedPostIds.contains(sel.id))
            }
            val updatedSelectedPostComments = current.selectedPostComments?.let { sel ->
                updatedPosts.firstOrNull { it.id == sel.id } ?: sel.copy(isLiked = likedPostIds.contains(sel.id))
            }
            val updatedSelectedReelComments = current.selectedReelComments?.let { sel ->
                updatedReels.firstOrNull { it.id == sel.id } ?: sel.copy(isLiked = likedReelIds.contains(sel.id))
            }
            current.copy(
                posts = updatedPosts,
                reels = updatedReels,
                selectedPostDetail = updatedDetail,
                selectedPostComments = updatedSelectedPostComments,
                selectedReelComments = updatedSelectedReelComments
            )
        }
    }

    internal fun applyLoadedLikedCommentIds(remoteLikedCommentIds: Set<String>) {
        synchronized(likedCommentIds) {
            val preserved = inFlightCommentLikeIds.filter { likedCommentIds.contains(it) }.toSet()
            val excludedInFlight = inFlightCommentLikeIds.filter { !likedCommentIds.contains(it) }.toSet()
            likedCommentIds.clear()
            likedCommentIds.addAll((remoteLikedCommentIds - excludedInFlight) + preserved)
        }
        _state.update { current ->
            fun hydrateComments(comments: List<Comment>): List<Comment> = comments.map { c ->
                c.copy(isLiked = likedCommentIds.contains(c.id))
            }
            val updatedPosts = current.posts.map { p -> p.copy(comments = hydrateComments(p.comments)) }
            val updatedReels = current.reels.map { r -> r.copy(comments = hydrateComments(r.comments)) }
            val updatedDetail = current.selectedPostDetail?.let { sel ->
                updatedPosts.firstOrNull { it.id == sel.id } ?: sel.copy(comments = hydrateComments(sel.comments))
            }
            val updatedSelectedPostComments = current.selectedPostComments?.let { sel ->
                updatedPosts.firstOrNull { it.id == sel.id } ?: sel.copy(comments = hydrateComments(sel.comments))
            }
            val updatedSelectedReelComments = current.selectedReelComments?.let { sel ->
                updatedReels.firstOrNull { it.id == sel.id } ?: sel.copy(comments = hydrateComments(sel.comments))
            }
            current.copy(
                posts = updatedPosts,
                reels = updatedReels,
                selectedPostDetail = updatedDetail,
                selectedPostComments = updatedSelectedPostComments,
                selectedReelComments = updatedSelectedReelComments
            )
        }
    }

    private fun hydrateThreadPresence(
        thread: ChatThread,
        creators: List<User>,
        nowMs: Long = System.currentTimeMillis()
    ): ChatThread {
        if (thread.isGroup) {
            return thread.copy(isOnline = false, otherLastSeenMs = 0L)
        }
        val other = creators.firstOrNull { it.id == thread.otherUser.id }
            ?: return thread.copy(isOnline = false, otherLastSeenMs = 0L)
        val effectiveOnline = PresenceUtils.isEffectivelyOnline(other.isOnline, other.lastSeenMs, nowMs)
        return thread.copy(
            isOnline = effectiveOnline,
            otherLastSeenMs = other.lastSeenMs
        )
    }

    private fun applyRemoteStories(remoteStories: List<FirestoreStory>) {
        val nowMs = System.currentTimeMillis()
        _state.update { current ->
            val existingById = current.stories.associateBy { it.id }
            val mappedServer = remoteStories
                .filter { it.expiresAtMs > nowMs }
                .map { fs ->
                    val existing = existingById[fs.id]
                    val domain = fs.toDomain(
                        likedStoryIds = likedStoryIds,
                        viewedStoryIds = viewedStoryIdsInSession
                    )
                    val rawVideoUrl = domain.videoUrl
                    val cleanStoryVideoUrl = if (!rawVideoUrl.isNullOrBlank() && (rawVideoUrl.contains("mixkit", ignoreCase = true) || rawVideoUrl.contains("commondatastorage", ignoreCase = true))) {
                        "https://res.cloudinary.com/demo/video/upload/samples/sea-turtle.mp4"
                    } else rawVideoUrl
                    domain.copy(
                        videoUrl = cleanStoryVideoUrl,
                        viewers = existing?.viewers ?: emptyList(),
                        isViewed = domain.isViewed || (existing?.isViewed == true)
                    )
                }.filterNot { s ->
                    val lower = (s.authorId + " " + s.authorName + " " + s.caption).lowercase()
                    lower.contains("test") || lower.contains("unknown") ||
                        lower.contains("realbazzy") || lower.contains("saloon") || lower.contains("tiktok")
                }
            val activeSuspendedUsers = current.suspendedUserIds + synchronized(localSuspendedUserIds) { localSuspendedUserIds.toSet() }
            val serverIds = mappedServer.map { it.id }.toSet()
            val localActive = current.stories.filter { it.id !in serverIds && !it.isExpired(nowMs) }
            val merged = (mappedServer + localActive)
                .filterNot { it.authorId in activeSuspendedUsers }
                .sortedByDescending { it.timestamp }
            val updatedSelected = current.selectedStory?.let { sel ->
                merged.firstOrNull { it.id == sel.id }
            }
            current.copy(
                stories = merged,
                selectedStory = updatedSelected
            )
        }
    }

    private fun applyRemotePosts(remotePosts: List<FirestorePost>, isFromCache: Boolean) {
        _state.update { current ->
            val existingCommentsByPost = current.posts.associate { it.id to it.comments }
            val existingPostsById = current.posts.associateBy { it.id }
            val existingReelsById = current.reels.associateBy { it.id }
            val savedById = current.offlineSavedItems.associateBy { it.id }

            val isDevUser = current.currentUser.username.equals("lyveloficialdeveloper", ignoreCase = true)
            val mappedFromServer = remotePosts.mapNotNull { fp ->
                val savedPost = savedById[fp.id]
                val savedReel = savedById["reel_${fp.id}"]
                val existingPost = existingPostsById[fp.id]
                val rawDomain = fp.toDomain(
                    likedPostIds = likedPostIds,
                    repostedPostIds = repostedPostIds,
                    savedPostIds = savedPostIds
                )
                if (LyvelDemoSeeder.isForbiddenPost(rawDomain) || rawDomain.id.startsWith("demo_post_")) {
                    return@mapNotNull null
                }
                val domain = LyvelDemoSeeder.sanitizePost(rawDomain).let { p ->
                    val cleanMediaUrl = when {
                        p.id == "lyvel_post_1" && p.mediaUrl.contains("1544735716") ->
                            "https://images.unsplash.com/photo-1694786001018-b43efc0a7983?w=1080&auto=format&fit=crop&q=80"
                        p.id == "dev_post_2" && p.mediaUrl.contains("1506744038136") ->
                            "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=1080&auto=format&fit=crop&q=80"
                        else -> p.mediaUrl
                    }
                    val rawVideoUrl = p.videoUrl
                    val needsReliableVideo = rawVideoUrl?.let {
                        it.contains("mixkit", ignoreCase = true) || it.contains("commondatastorage", ignoreCase = true)
                    } == true
                    val cleanVideoUrl = when {
                        p.id == "lyvel_post_2" && (rawVideoUrl.isNullOrBlank() || needsReliableVideo) ->
                            "https://res.cloudinary.com/demo/video/upload/samples/sea-turtle.mp4"
                        needsReliableVideo ->
                            "https://res.cloudinary.com/demo/video/upload/samples/sea-turtle.mp4"
                        else -> rawVideoUrl
                    }
                    val withFixedMedia = p.copy(mediaUrl = cleanMediaUrl, videoUrl = cleanVideoUrl)
                    if (isDevUser && withFixedMedia.authorId == "lyveloficialdeveloper") {
                        withFixedMedia.copy(
                            authorId = current.currentUser.id,
                            authorAvatar = withFixedMedia.authorAvatar.ifBlank { LyvelDemoSeeder.LYVEL_LOGO_URI }
                        )
                    } else withFixedMedia
                }
                val hydratedComments = existingCommentsByPost[fp.id]?.map { c ->
                    c.copy(isLiked = likedCommentIds.contains(c.id))
                } ?: emptyList()
                val resolvedLikesCount = if (inFlightPostLikeIds.contains(fp.id) && existingPost != null) {
                    existingPost.likesCount
                } else {
                    domain.likesCount
                }
                domain.copy(
                    likesCount = resolvedLikesCount,
                    comments = hydratedComments,
                    localMediaPath = savedPost?.localMediaPath ?: existingPost?.localMediaPath,
                    localVideoPath = savedPost?.localVideoPath ?: savedReel?.localVideoPath ?: existingPost?.localVideoPath,
                    isSaved = domain.isSaved || savedPost != null
                )
            }
            val serverPostIds = mappedFromServer.map { it.id }.toSet()
            val offlineOnlyPosts = current.offlineSavedItems
                .filter { it.itemType == "POST" && it.id !in serverPostIds }
                .map { item -> hydrateOfflinePost(item, existingPostsById[item.id]) }
                .filterNot { LyvelDemoSeeder.isForbiddenPost(it) }
                .map { LyvelDemoSeeder.sanitizePost(it) }
            val activeSuspendedUsers = current.suspendedUserIds + synchronized(localSuspendedUserIds) { localSuspendedUserIds.toSet() }
            val activeSuspendedPosts = current.suspendedPostIds + synchronized(localSuspendedPostIds) { localSuspendedPostIds.toSet() }
            val combinedExistingIds = (mappedFromServer + offlineOnlyPosts).map { it.id }.toSet()
            val missingSeededPosts = (LyvelDemoSeeder.demoPosts + LyvelSchoolData.schoolPosts)
                .filter { it.id !in combinedExistingIds }
                .map { p ->
                    if (isDevUser && p.authorId == "lyveloficialdeveloper") {
                        p.copy(authorId = current.currentUser.id)
                    } else p
                }
            val mappedPosts = (mappedFromServer + offlineOnlyPosts + missingSeededPosts)
                .filterNot { it.id in activeSuspendedPosts || it.authorId in activeSuspendedUsers }

            val videoReelsFromServer = mappedPosts
                .filter { it.type == "video" && !it.videoUrl.isNullOrBlank() && !LyvelDemoSeeder.isForbiddenPost(it) }
                .map { vp ->
                    val reelId = "reel_${vp.id}"
                    val existingReel = existingReelsById[reelId]
                    val savedReel = savedById[reelId]
                    val savedPost = savedById[vp.id]
                    Reel(
                        id = reelId,
                        creatorId = vp.authorId,
                        creatorName = vp.authorName,
                        creatorAvatar = vp.authorAvatar,
                        isCreatorVerified = vp.isAuthorVerified,
                        videoThumbnailUrl = vp.mediaUrl,
                        videoUrl = vp.videoUrl,
                        localVideoPath = savedReel?.localVideoPath ?: savedPost?.localVideoPath ?: existingReel?.localVideoPath ?: vp.localVideoPath,
                        localThumbnailPath = savedReel?.localMediaPath ?: savedPost?.localMediaPath ?: existingReel?.localThumbnailPath,
                        description = vp.caption,
                        hashtags = vp.hashtags,
                        musicTitle = existingReel?.musicTitle ?: "Lyvel Original Audio",
                        likesCount = vp.likesCount,
                        isLiked = vp.isLiked || likedReelIds.contains(reelId),
                        commentsCount = maxOf(vp.commentsCount, existingReel?.comments?.size ?: 0),
                        sharesCount = vp.sharesCount,
                        repostsCount = vp.repostsCount,
                        isReposted = vp.isReposted || repostedReelIds.contains(reelId),
                        isSaved = savedReel != null || savedPost != null || savedReelIds.contains(reelId),
                        viewsCount = vp.viewsCount.toInt(),
                        isFollowing = current.creators.firstOrNull { it.id == vp.authorId }?.isFollowing == true,
                        learnCategory = vp.resolvedLearnCategory(),
                        isAgeRestricted = vp.isAgeRestricted,
                        comments = existingReel?.comments?.takeIf { it.isNotEmpty() } ?: vp.comments
                    )
                }
            val serverReelIds = videoReelsFromServer.map { it.id }.toSet()
            val remainingReels = current.reels.filterNot { r ->
                val lower = (r.description + " " + r.creatorName + " " + (r.videoUrl ?: "")).lowercase()
                r.id in serverReelIds ||
                    lower.contains("test") ||
                    lower.contains("realbazzy") ||
                    lower.contains("saloon") ||
                    lower.contains("tiktok") ||
                    lower.contains("watermark") ||
                    lower.contains("unknown")
            }
            val existingRemainingIds = remainingReels.map { it.id }.toSet()
            val offlineOnlyReels = current.offlineSavedItems
                .filter { it.itemType == "REEL" && it.id !in serverReelIds && it.id !in existingRemainingIds }
                .map { item -> hydrateOfflineReel(item) }
                .filterNot { r ->
                    val lower = (r.description + " " + r.creatorName + " " + (r.videoUrl ?: "")).lowercase()
                    lower.contains("test") || lower.contains("realbazzy") || lower.contains("saloon") || lower.contains("tiktok")
                }
            val mergedReels = videoReelsFromServer + remainingReels + offlineOnlyReels

            val myPostsCount = mappedPosts.count {
                it.authorId == current.currentUser.id ||
                    (isDevUser && it.authorId == "lyveloficialdeveloper")
            }
            val selectedCommentsPost = current.selectedPostComments?.let { sel ->
                mappedPosts.firstOrNull { it.id == sel.id } ?: sel
            }
            val selectedCommentsReel = current.selectedReelComments?.let { sel ->
                mergedReels.firstOrNull { it.id == sel.id } ?: sel
            }
            val selectedDetailPost = current.selectedPostDetail?.let { sel ->
                mappedPosts.firstOrNull { it.id == sel.id }
            }
            current.copy(
                posts = mappedPosts,
                reels = mergedReels,
                currentUser = current.currentUser.copy(postsCount = myPostsCount),
                selectedPostComments = selectedCommentsPost,
                selectedReelComments = selectedCommentsReel,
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

    private fun applyRemoteChats(remoteThreads: List<ChatThread>, replaceFromServer: Boolean = false) {
        val currentState = _state.value
        val activeChatId = currentState.activeChatThread?.id
        val meId = currentState.currentUser.id
        val blockedIds = currentState.currentUser.blockedUserIds

        val filteredRemote = remoteThreads.filterNot {
            blockedIds.contains(it.otherUser.id) || LyvelDemoSeeder.isForbiddenUser(it.otherUser)
        }
        if (filteredRemote.isEmpty() && !replaceFromServer) return

        val shouldMarkActiveRead = activeChatId != null &&
            !currentState.ghostModeEnabled &&
            filteredRemote.any { it.id == activeChatId && it.unreadCount > 0 }

        val nowMs = System.currentTimeMillis()
        _state.update { current ->
            val resolvedRemote = filteredRemote.map { rawRemote ->
                val remote = hydrateThreadPresence(rawRemote, current.creators, nowMs)
                val lastReadTs = lastReadTimestampByChat[remote.id] ?: 0L
                val hasNewIncomingSinceRead = remote.lastSenderId != current.currentUser.id &&
                    remote.lastTimestamp > lastReadTs &&
                    remote.unreadCount > 0
                if (hasNewIncomingSinceRead && remote.id != activeChatId) {
                    locallyReadChatIds.remove(remote.id)
                }
                when {
                    remote.id == activeChatId && !current.ghostModeEnabled -> remote.copy(unreadCount = 0)
                    locallyReadChatIds.contains(remote.id) && !hasNewIncomingSinceRead -> remote.copy(unreadCount = 0)
                    else -> remote
                }
            }
            val remoteIds = resolvedRemote.map { it.id }.toSet()
            val localDrafts = current.chatThreads.filter { local ->
                local.id !in remoteIds &&
                    !blockedIds.contains(local.otherUser.id) &&
                    (local.id == "chat_group" || !pendingOutboxByChat[local.id].isNullOrEmpty() || current.activeChatThread?.id == local.id)
            }.map { hydrateThreadPresence(it, current.creators, nowMs) }
            val sorted = (resolvedRemote + localDrafts).sortedByDescending { it.lastTimestamp }
            val updatedActive = current.activeChatThread?.let { active ->
                sorted.firstOrNull { it.id == active.id } ?: hydrateThreadPresence(active, current.creators, nowMs)
            }
            current.copy(
                chatThreads = sorted,
                activeChatThread = updatedActive
            )
        }
        if (shouldMarkActiveRead && activeChatId != null) {
            markChatAsRead(activeChatId)
        }
    }

    private fun mergeChatMessagesWithOutbox(
        chatId: String,
        remoteMessages: List<DirectMessage>
    ): List<DirectMessage> {
        val remoteIds = remoteMessages.map { it.id }.toSet()
        val remoteClientIds = remoteMessages.map { it.clientId }.toSet()
        val outbox = synchronized(pendingOutboxByChat) {
            val list = pendingOutboxByChat[chatId].orEmpty()
            val remaining = list.filter { it.id !in remoteIds && it.clientId !in remoteClientIds }.toMutableList()
            pendingOutboxByChat[chatId] = remaining
            remaining.toList()
        }
        return (remoteMessages + outbox).sortedBy { it.timestamp }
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
                .collectLatest { rawRemoteComments ->
                    val existingByCommentId = _state.value.posts
                        .firstOrNull { it.id == postId }
                        ?.comments
                        ?.associateBy { it.id }
                        .orEmpty()
                    val remoteComments = rawRemoteComments.map { c ->
                        val existing = existingByCommentId[c.id]
                        val resolvedCount = if (inFlightCommentLikeIds.contains(c.id) && existing != null) {
                            existing.likesCount
                        } else {
                            c.likesCount
                        }
                        c.copy(
                            isLiked = likedCommentIds.contains(c.id),
                            likesCount = resolvedCount
                        )
                    }
                    _state.update { current ->
                        val updatedPosts = current.posts.map { post ->
                            if (post.id == postId) {
                                post.copy(
                                    comments = remoteComments,
                                    commentsCount = maxOf(post.commentsCount, remoteComments.size)
                                )
                            } else post
                        }
                        val targetReelId = "reel_$postId"
                        val updatedReels = current.reels.map { reel ->
                            if (reel.id == targetReelId) {
                                reel.copy(
                                    comments = remoteComments,
                                    commentsCount = maxOf(reel.commentsCount, remoteComments.size)
                                )
                            } else reel
                        }
                        val updatedDetail = current.selectedPostDetail?.let { sel ->
                            if (sel.id == postId) updatedPosts.firstOrNull { it.id == postId } ?: sel else sel
                        }
                        val updatedSelectedPost = if (current.selectedPostComments?.id == postId) {
                            updatedPosts.firstOrNull { it.id == postId }
                        } else current.selectedPostComments
                        val updatedSelectedReel = if (current.selectedReelComments?.id == targetReelId) {
                            updatedReels.firstOrNull { it.id == targetReelId }
                        } else current.selectedReelComments
                        current.copy(
                            posts = updatedPosts,
                            reels = updatedReels,
                            selectedPostDetail = updatedDetail,
                            selectedPostComments = updatedSelectedPost,
                            selectedReelComments = updatedSelectedReel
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
            ds.observeSharedChatMessages(chatId)
                .catch { e -> Log.w("LyvelRepo", "Chat messages sync error: ${e.message}") }
                .collect { remoteMessages ->
                    val myUid = _state.value.currentUser.id
                    val undeliveredIncomingIds = remoteMessages
                        .filter { it.senderId != myUid && !it.deliveredTo.contains(myUid) }
                        .map { it.id }
                    if (undeliveredIncomingIds.isNotEmpty()) {
                        launch { ds.markSharedMessagesDelivered(chatId, undeliveredIncomingIds) }
                    }
                    val unreadIncoming = remoteMessages.any {
                        it.senderId != myUid && !it.readBy.contains(myUid) && !it.isRead
                    }
                    _state.update { current ->
                        val resolved = remoteMessages.map { msg ->
                            if (locallyReadMessageIds.contains(msg.id)) {
                                msg.copy(isRead = true, sendStatus = MessageSendStatus.READ)
                            } else msg
                        }
                        val merged = mergeChatMessagesWithOutbox(chatId, resolved)
                        current.copy(
                            messagesByChatId = current.messagesByChatId + (chatId to merged)
                        )
                    }
                    if (unreadIncoming && _state.value.activeChatThread?.id == chatId && !_state.value.ghostModeEnabled) {
                        markChatAsRead(chatId)
                    }
                }
        }
    }

    // --- Media Compression, Upload & Publishing ---

    fun clearUploadError() {
        _state.update { it.copy(uploadError = null) }
    }

    internal fun checkSafetyAndApplyStrikes(caption: String, hashtags: List<String>): Result<Unit> {
        val me = _state.value.currentUser
        val nowMs = System.currentTimeMillis()
        if (me.isAccountBlocked || nowMs < me.postingBlockedUntil) {
            val msg = if (me.isAccountBlocked) {
                "Account blocked due to 3 safety violations."
            } else {
                val hours = (me.postingBlockedUntil - nowMs) / 3_600_000L
                "Posting suspended for safety violation. Try again in ${hours.coerceAtLeast(1L)} hours."
            }
            _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = msg) }
            return Result.failure(IllegalStateException(msg))
        }

        val safety = com.example.util.LyvelSafetyInspector.checkContent(caption, hashtags)
        if (!safety.isSafe) {
            val newStrikes = me.safetyStrikesCount + 1
            val (blockedUntil, blockedAccount, strikeMessage) = when (newStrikes) {
                1 -> Triple(0L, false, "This post is not safe for LYVEL. Please change it. (Strike 1: Warning)")
                2 -> Triple(nowMs + 86_400_000L, false, "This post is not safe for LYVEL. Please change it. (Strike 2: Posting suspended for 1 day)")
                else -> Triple(0L, true, "This post is not safe for LYVEL. Please change it. (Strike 3: Account blocked)")
            }
            _state.update { current ->
                current.copy(
                    currentUser = current.currentUser.copy(
                        safetyStrikesCount = newStrikes,
                        postingBlockedUntil = blockedUntil,
                        isAccountBlocked = blockedAccount
                    ),
                    uploadState = UploadProgressState.Idle,
                    uploadError = strikeMessage
                )
            }
            return Result.failure(IllegalStateException(strikeMessage))
        }
        return Result.success(Unit)
    }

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
    ): Result<Post> {
        val safetyCheck = checkSafetyAndApplyStrikes(caption, hashtags)
        if (safetyCheck.isFailure) {
            return Result.failure(safetyCheck.exceptionOrNull()!!)
        }
        val me = _state.value.currentUser
        val cleanCaption = caption.ifBlank {
            if (isVideo) "New video on Lyvel 🎬" else "Sharing a moment with the Lyvel community! ✨"
        }
        val validLearnCategory = learnCategory?.trim()?.lowercase()
            ?.takeIf { it in allowedLearnCategories }
        val cleanPostId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        appContextRef = context.applicationContext
        if (!isVideo && mediaUriString.isBlank()) {
            return try {
                if (isCloudAuthenticated()) {
                    _state.update { it.copy(uploadState = UploadProgressState.SavingPost, uploadError = null) }
                    firestoreDataSource!!.createPost(
                        postId = cleanPostId,
                        authorName = me.username,
                        authorAvatar = me.avatarUrl,
                        authorVerified = me.isVerified,
                        type = "text",
                        mediaUrl = "",
                        videoUrl = null,
                        caption = cleanCaption,
                        hashtags = hashtags,
                        location = location,
                        learnCategory = validLearnCategory,
                        ageRestricted = isAgeRestricted,
                        fontPreset = fontPreset,
                        textBackgroundPreset = textBackgroundPreset
                    ).getOrThrow()
                }
                val createdPost = Post(
                    id = cleanPostId,
                    authorId = me.id,
                    authorName = me.username,
                    authorAvatar = me.avatarUrl,
                    isAuthorVerified = me.isVerified,
                    type = "text",
                    mediaUrl = "",
                    videoUrl = null,
                    caption = cleanCaption,
                    hashtags = hashtags,
                    location = location,
                    viewsCount = 0L,
                    learnCategory = validLearnCategory,
                    isAgeRestricted = isAgeRestricted,
                    fontPreset = fontPreset,
                    textBackgroundPreset = textBackgroundPreset,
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
                val msg = MediaUploadHelper.friendlyUploadErrorMessage(e)
                _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = msg) }
                Result.failure(e)
            }
        }
        val parsedUri = Uri.parse(mediaUriString)
        val isLocalMedia = parsedUri.scheme == "content" || parsedUri.scheme == "file"

        if (isVideo) {
            if (!isCloudAuthenticated()) {
                val msg = "Please log in to upload and publish videos."
                _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = msg) }
                return Result.failure(IllegalStateException(msg))
            }

            var compressedFile: java.io.File? = null
            return try {
                _state.update {
                    it.copy(uploadState = UploadProgressState.Compressing(0f), uploadError = null)
                }
                compressedFile = MediaUploadHelper.compressVideoToMp4(
                    context = context,
                    inputUri = parsedUri,
                    trimStartMs = videoTrimStartMs,
                    trimEndMs = videoTrimEndMs
                ) { pct ->
                    _state.update { it.copy(uploadState = UploadProgressState.Compressing(pct)) }
                }

                _state.update {
                    it.copy(uploadState = UploadProgressState.Uploading(0f))
                }
                val uploadResult = MediaUploadHelper.uploadVideoToCloudinary(
                    context = context,
                    localVideoFile = compressedFile
                ) { pct ->
                    _state.update { it.copy(uploadState = UploadProgressState.Uploading(pct)) }
                }
                val downloadUrl = uploadResult.secureUrl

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
                    location = location,
                    learnCategory = validLearnCategory,
                    ageRestricted = isAgeRestricted,
                    cloudinaryPublicId = uploadResult.publicId,
                    fontPreset = fontPreset,
                    textBackgroundPreset = textBackgroundPreset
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
                    learnCategory = validLearnCategory,
                    isAgeRestricted = isAgeRestricted,
                    fontPreset = fontPreset,
                    textBackgroundPreset = textBackgroundPreset,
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
                            viewsCount = 0,
                            learnCategory = validLearnCategory ?: createdPost.resolvedLearnCategory(),
                            isAgeRestricted = isAgeRestricted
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
                if (MediaUploadHelper.isNetworkError(e)) {
                    val durableFile = runCatching {
                        when {
                            compressedFile != null && compressedFile.exists() ->
                                PendingUploadQueueStore.copyToDurableFile(context, compressedFile, cleanPostId, isVideo = true)
                            isLocalMedia ->
                                PendingUploadQueueStore.copyUriToDurableFile(context, parsedUri, cleanPostId, isVideo = true)
                            else -> null
                        }
                    }.getOrNull()
                    if (durableFile != null && durableFile.exists()) {
                        PendingUploadCoordinator.enqueue(
                            context = context,
                            item = PendingMediaUpload(
                                id = cleanPostId,
                                kind = PendingUploadKind.POST,
                                localFilePath = durableFile.absolutePath,
                                isVideo = true,
                                cloudinaryFolder = "lyvel_videos",
                                authorId = me.id,
                                authorName = me.username,
                                authorAvatar = me.avatarUrl,
                                authorVerified = me.isVerified,
                                caption = cleanCaption,
                                hashtags = hashtags,
                                location = location,
                                alsoAddReel = alsoAddReel,
                                learnCategory = validLearnCategory,
                                isAgeRestricted = isAgeRestricted,
                                errorMessage = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE,
                                fontPreset = fontPreset,
                                textBackgroundPreset = textBackgroundPreset
                            )
                        )
                    }
                    _state.update {
                        it.copy(
                            uploadState = UploadProgressState.Idle,
                            uploadError = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE
                        )
                    }
                    return Result.failure(CloudinaryNetworkException(MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE, e))
                }
                val msg = MediaUploadHelper.friendlyUploadErrorMessage(e)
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
                var cloudinaryPublicId: String? = null
                if (isLocalMedia) {
                    if (!isCloudAuthenticated()) {
                        val msg = "Please sign in to upload and publish photos."
                        _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = msg) }
                        return Result.failure(IllegalStateException(msg))
                    }
                    _state.update {
                        it.copy(uploadState = UploadProgressState.Compressing(0.5f), uploadError = null)
                    }
                    compressedImage = MediaUploadHelper.compressImageToJpeg(
                        context = context,
                        inputUri = parsedUri,
                        rotationDegrees = photoRotationDegrees,
                        cropAspectRatio = photoCropRatio
                    )
                    _state.update { it.copy(uploadState = UploadProgressState.Uploading(0f)) }
                    val uploadResult = MediaUploadHelper.uploadImageToCloudinary(
                        context = context,
                        localImageFile = compressedImage,
                        folder = "lyvel_posts"
                    ) { pct ->
                        _state.update { it.copy(uploadState = UploadProgressState.Uploading(pct)) }
                    }
                    finalMediaUrl = uploadResult.secureUrl
                    cloudinaryPublicId = uploadResult.publicId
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
                        location = location,
                        learnCategory = validLearnCategory,
                        ageRestricted = isAgeRestricted,
                        cloudinaryPublicId = cloudinaryPublicId,
                        fontPreset = fontPreset,
                        textBackgroundPreset = textBackgroundPreset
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
                    cloudinaryPublicId = cloudinaryPublicId,
                    caption = cleanCaption,
                    hashtags = hashtags,
                    location = location,
                    viewsCount = 0L,
                    learnCategory = validLearnCategory,
                    isAgeRestricted = isAgeRestricted,
                    fontPreset = fontPreset,
                    textBackgroundPreset = textBackgroundPreset,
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
                if (isLocalMedia && MediaUploadHelper.isNetworkError(e)) {
                    val durableFile = runCatching {
                        when {
                            compressedImage != null && compressedImage.exists() ->
                                PendingUploadQueueStore.copyToDurableFile(context, compressedImage, cleanPostId, isVideo = false)
                            else ->
                                PendingUploadQueueStore.copyUriToDurableFile(context, parsedUri, cleanPostId, isVideo = false)
                        }
                    }.getOrNull()
                    if (durableFile != null && durableFile.exists()) {
                        PendingUploadCoordinator.enqueue(
                            context = context,
                            item = PendingMediaUpload(
                                id = cleanPostId,
                                kind = PendingUploadKind.POST,
                                localFilePath = durableFile.absolutePath,
                                isVideo = false,
                                cloudinaryFolder = "lyvel_posts",
                                authorId = me.id,
                                authorName = me.username,
                                authorAvatar = me.avatarUrl,
                                authorVerified = me.isVerified,
                                caption = cleanCaption,
                                hashtags = hashtags,
                                location = location,
                                alsoAddReel = false,
                                learnCategory = validLearnCategory,
                                isAgeRestricted = isAgeRestricted,
                                errorMessage = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE,
                                fontPreset = fontPreset,
                                textBackgroundPreset = textBackgroundPreset
                            )
                        )
                    }
                    _state.update {
                        it.copy(
                            uploadState = UploadProgressState.Idle,
                            uploadError = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE
                        )
                    }
                    return Result.failure(CloudinaryNetworkException(MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE, e))
                }
                val msg = MediaUploadHelper.friendlyUploadErrorMessage(e)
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
        val currentMe = _state.value.currentUser
        val targetPost = _state.value.posts.firstOrNull { it.id == postId }
            ?: _state.value.selectedPostDetail?.takeIf { it.id == postId }
        if (targetPost == null) return
        val newLiked = !targetPost.isLiked
        val linkedReelId = "reel_$postId"

        if (isCloudAuthenticated() && firestoreDataSource != null) {
            if (!inFlightPostLikeIds.add(postId)) return
            repoScope.launch {
                try {
                    val result = firestoreDataSource.setPostLikeState(
                        postId = postId,
                        postAuthorId = targetPost.authorId,
                        likerName = currentMe.username,
                        likerAvatar = currentMe.avatarUrl,
                        liked = newLiked
                    )
                    if (result.isSuccess) {
                        applyPostLikeLocal(
                            postId = postId,
                            linkedReelId = linkedReelId,
                            newLiked = newLiked,
                            authoritativeLikesCount = result.getOrNull()?.toInt()
                        )
                        if (newLiked) {
                            sendNotificationSafe(
                                recipientUserId = targetPost.authorId,
                                notificationId = "like_${postId}_${currentMe.id}",
                                type = NotificationType.LIKE,
                                message = if (targetPost.type == "video") "liked your video" else "liked your post",
                                targetPostId = postId
                            )
                        }
                    }
                } finally {
                    inFlightPostLikeIds.remove(postId)
                }
            }
        } else {
            applyPostLikeLocal(postId, linkedReelId, newLiked)
        }
    }

    private fun applyPostLikeLocal(
        postId: String,
        linkedReelId: String,
        newLiked: Boolean,
        authoritativeLikesCount: Int? = null
    ) {
        if (newLiked) {
            likedPostIds.add(postId)
            likedReelIds.add(linkedReelId)
        } else {
            likedPostIds.remove(postId)
            likedReelIds.remove(linkedReelId)
        }
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) {
                    val newCount = authoritativeLikesCount ?: when {
                        post.isLiked == newLiked -> post.likesCount
                        newLiked -> post.likesCount + 1
                        else -> maxOf(0, post.likesCount - 1)
                    }
                    post.copy(isLiked = newLiked, likesCount = newCount)
                } else post
            }
            val updatedReels = current.reels.map { reel ->
                if (reel.id == linkedReelId) {
                    val newCount = authoritativeLikesCount ?: when {
                        reel.isLiked == newLiked -> reel.likesCount
                        newLiked -> reel.likesCount + 1
                        else -> maxOf(0, reel.likesCount - 1)
                    }
                    reel.copy(isLiked = newLiked, likesCount = newCount)
                } else reel
            }
            val updatedDetail = current.selectedPostDetail?.let { sel ->
                if (sel.id == postId) updatedPosts.firstOrNull { it.id == postId } ?: sel else sel
            }
            val updatedSelectedPostComments = current.selectedPostComments?.let { sel ->
                if (sel.id == postId) updatedPosts.firstOrNull { it.id == postId } ?: sel else sel
            }
            val updatedSelectedReelComments = current.selectedReelComments?.let { sel ->
                if (sel.id == linkedReelId) updatedReels.firstOrNull { it.id == linkedReelId } ?: sel else sel
            }
            current.copy(
                posts = updatedPosts,
                reels = updatedReels,
                selectedPostDetail = updatedDetail,
                selectedPostComments = updatedSelectedPostComments,
                selectedReelComments = updatedSelectedReelComments
            )
        }
    }

    fun toggleLikeComment(postId: String, commentId: String) {
        val currentMe = _state.value.currentUser
        val resolvedPostId = postId.removePrefix("reel_")
        val linkedReelId = "reel_$resolvedPostId"

        var targetComment: Comment? = null
        for (post in _state.value.posts) {
            if (post.id == resolvedPostId) {
                targetComment = post.comments.firstOrNull { it.id == commentId }
                if (targetComment != null) break
            }
        }
        if (targetComment == null) {
            for (reel in _state.value.reels) {
                if (reel.id == postId || reel.id == linkedReelId) {
                    targetComment = reel.comments.firstOrNull { it.id == commentId }
                    if (targetComment != null) break
                }
            }
        }
        if (targetComment == null) return
        val newLiked = !targetComment.isLiked
        val commentAuthorId = targetComment.authorId

        if (isCloudAuthenticated() && firestoreDataSource != null) {
            if (inFlightCommentLikeIds.contains(commentId)) return
            inFlightCommentLikeIds.add(commentId)
            repoScope.launch {
                try {
                    val result = firestoreDataSource.setCommentLikeState(
                        postId = resolvedPostId,
                        commentId = commentId,
                        commentAuthorId = commentAuthorId,
                        likerName = currentMe.username,
                        likerAvatar = currentMe.avatarUrl,
                        liked = newLiked
                    )
                    if (result.isSuccess) {
                        applyCommentLikeLocal(resolvedPostId, linkedReelId, commentId, newLiked)
                        if (newLiked) {
                            sendNotificationSafe(
                                recipientUserId = commentAuthorId,
                                notificationId = "clike_${commentId}_${currentMe.id}",
                                type = NotificationType.LIKE,
                                message = "liked your comment: ${targetComment.text.take(50)}",
                                targetPostId = resolvedPostId
                            )
                        }
                    }
                } finally {
                    inFlightCommentLikeIds.remove(commentId)
                }
            }
        } else {
            applyCommentLikeLocal(resolvedPostId, linkedReelId, commentId, newLiked)
        }
    }

    private fun applyCommentLikeLocal(resolvedPostId: String, linkedReelId: String, commentId: String, newLiked: Boolean) {
        if (newLiked) likedCommentIds.add(commentId) else likedCommentIds.remove(commentId)
        _state.update { current ->
            fun updateComments(comments: List<Comment>): List<Comment> = comments.map { comment ->
                if (comment.id == commentId) {
                    val newCount = if (newLiked) comment.likesCount + 1 else maxOf(0, comment.likesCount - 1)
                    comment.copy(isLiked = newLiked, likesCount = newCount)
                } else comment
            }

            val updatedPosts = current.posts.map { post ->
                if (post.id == resolvedPostId) post.copy(comments = updateComments(post.comments)) else post
            }
            val updatedReels = current.reels.map { reel ->
                if (reel.id == resolvedPostId || reel.id == linkedReelId) reel.copy(comments = updateComments(reel.comments)) else reel
            }
            val updatedDetail = current.selectedPostDetail?.let { sel ->
                if (sel.id == resolvedPostId) {
                    updatedPosts.firstOrNull { it.id == resolvedPostId } ?: sel.copy(comments = updateComments(sel.comments))
                } else sel
            }
            val updatedSelectedPostComments = current.selectedPostComments?.let { sel ->
                if (sel.id == resolvedPostId) {
                    updatedPosts.firstOrNull { it.id == resolvedPostId } ?: sel.copy(comments = updateComments(sel.comments))
                } else sel
            }
            val updatedSelectedReelComments = current.selectedReelComments?.let { sel ->
                if (sel.id == resolvedPostId || sel.id == linkedReelId) {
                    updatedReels.firstOrNull { it.id == sel.id } ?: sel.copy(comments = updateComments(sel.comments))
                } else sel
            }
            current.copy(
                posts = updatedPosts,
                reels = updatedReels,
                selectedPostDetail = updatedDetail,
                selectedPostComments = updatedSelectedPostComments,
                selectedReelComments = updatedSelectedReelComments
            )
        }
    }

    fun addComment(postId: String, text: String): Comment? {
        if (text.isBlank()) return null
        val currentMe = _state.value.currentUser
        val cleanText = text.trim()
        val targetPost = _state.value.posts.firstOrNull { it.id == postId }
        val commentId = "c_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val newComment = Comment(
            id = commentId,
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
                    text = cleanText,
                    commentId = commentId
                )
                sendNotificationSafe(
                    recipientUserId = targetPost.authorId,
                    notificationId = "cmt_${commentId}",
                    type = NotificationType.COMMENT,
                    message = "commented on your post: ${cleanText.take(60)}",
                    targetPostId = postId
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

    fun sharePost(postId: String) {
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) post.copy(sharesCount = post.sharesCount + 1) else post
            }
            val updatedDetail = current.selectedPostDetail?.let { sel ->
                if (sel.id == postId) updatedPosts.firstOrNull { it.id == postId } ?: sel else sel
            }
            current.copy(posts = updatedPosts, selectedPostDetail = updatedDetail)
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.incrementPostCounter(postId, "sharesCount", 1L)
            }
        }
    }

    fun createPost(
        caption: String,
        mediaUrl: String,
        hashtags: List<String> = emptyList(),
        location: String? = null,
        type: String = "image",
        videoUrl: String? = null,
        learnCategory: String? = null,
        isAgeRestricted: Boolean = false,
        fontPreset: String? = null,
        textBackgroundPreset: String? = null
    ): Post {
        val me = _state.value.currentUser
        val resolvedType = when {
            type == "video" || !videoUrl.isNullOrBlank() -> "video"
            type == "text" || mediaUrl.isBlank() -> "text"
            else -> "image"
        }
        val validLearnCategory = learnCategory?.trim()?.lowercase()
            ?.takeIf { it in allowedLearnCategories }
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
            learnCategory = validLearnCategory,
            isAgeRestricted = isAgeRestricted,
            fontPreset = fontPreset,
            textBackgroundPreset = textBackgroundPreset,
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
                    location = location,
                    learnCategory = validLearnCategory,
                    ageRestricted = isAgeRestricted,
                    fontPreset = fontPreset,
                    textBackgroundPreset = textBackgroundPreset
                )
            }
        }
        return newPost
    }

    fun editPost(
        postId: String,
        caption: String,
        hashtags: List<String>,
        location: String?,
        fontPreset: String? = null,
        textBackgroundPreset: String? = null,
        learnCategory: String? = null,
        updateLearnCategory: Boolean = false
    ) {
        val cleanCaption = caption.trim()
        val cleanLocation = location?.trim()?.takeIf { it.isNotBlank() }
        val cleanTags = hashtags
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { if (it.startsWith("#")) it else "#$it" }
        val resolvedLearnCategory = learnCategory?.trim()?.lowercase()?.takeIf { it in allowedLearnCategories }
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                if (post.id == postId) {
                    post.copy(
                        caption = cleanCaption,
                        hashtags = cleanTags,
                        location = cleanLocation,
                        fontPreset = fontPreset ?: post.fontPreset,
                        textBackgroundPreset = textBackgroundPreset ?: post.textBackgroundPreset,
                        learnCategory = if (updateLearnCategory) resolvedLearnCategory else post.learnCategory
                    )
                } else post
            }
            val updatedReels = current.reels.map { reel ->
                if (reel.id == "reel_$postId") {
                    reel.copy(
                        description = cleanCaption,
                        hashtags = cleanTags,
                        learnCategory = if (updateLearnCategory) resolvedLearnCategory else reel.learnCategory
                    )
                } else reel
            }
            current.copy(
                posts = updatedPosts,
                reels = updatedReels,
                selectedPostDetail = current.selectedPostDetail?.let { sel ->
                    if (sel.id == postId) updatedPosts.firstOrNull { it.id == postId } ?: sel else sel
                },
                selectedPostComments = current.selectedPostComments?.let { sel ->
                    if (sel.id == postId) updatedPosts.firstOrNull { it.id == postId } ?: sel else sel
                }
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.updatePostDetails(
                    postId = postId,
                    caption = cleanCaption,
                    hashtags = cleanTags,
                    location = cleanLocation,
                    fontPreset = fontPreset,
                    textBackgroundPreset = textBackgroundPreset,
                    learnCategory = resolvedLearnCategory,
                    updateLearnCategory = updateLearnCategory
                )
            }
        }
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
                // Media cleanup (Cloudinary / legacy Storage) runs strictly server-side via Firestore onDelete Cloud Function
                firestoreDataSource?.deletePost(postId)
            }
        }
    }

    fun reportEntity(
        entityId: String,
        entityType: String,
        preview: String,
        reason: String,
        targetUserId: String? = null,
        chatId: String? = null
    ) {
        val me = _state.value.currentUser
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val resolvedTargetUid = targetUserId ?: when (entityType) {
            "USER" -> entityId
            "CHAT" -> _state.value.chatThreads.firstOrNull { it.id == entityId }?.otherUser?.id
            "POST" -> _state.value.posts.firstOrNull { it.id == entityId }?.authorId
            else -> null
        }
        val newReport = ReportItem(
            id = reportId,
            entityId = entityId,
            entityType = entityType,
            entityPreview = preview,
            reportedByUserId = me.id,
            reportedByUserName = me.username,
            reason = reason,
            timestamp = System.currentTimeMillis(),
            status = ReportStatus.PENDING,
            targetUserId = resolvedTargetUid,
            chatId = chatId
        )
        _state.update { current ->
            current.copy(reports = listOf(newReport) + current.reports)
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.createReport(
                    reportId = reportId,
                    entityId = entityId,
                    entityType = entityType,
                    entityPreview = preview,
                    reportedByUserName = me.username,
                    reason = reason,
                    targetUserId = resolvedTargetUid,
                    chatId = chatId
                )
            }
        }
    }

    // --- Privacy & Ghost Mode ---

    fun loadPrivacyPreferences(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences("lyvel_privacy_prefs", Context.MODE_PRIVATE)
        val ghostEnabled = prefs.getBoolean("ghost_mode_enabled", false)
        val privateAccount = prefs.getBoolean("private_account_enabled", false)
        _state.update { current ->
            current.copy(
                ghostModeEnabled = ghostEnabled,
                currentUser = current.currentUser.copy(isPrivate = privateAccount)
            )
        }
    }

    fun setGhostMode(context: Context? = null, enabled: Boolean) {
        context?.applicationContext
            ?.getSharedPreferences("lyvel_privacy_prefs", Context.MODE_PRIVATE)
            ?.edit()
            ?.putBoolean("ghost_mode_enabled", enabled)
            ?.apply()
        _state.update { it.copy(ghostModeEnabled = enabled) }
    }

    fun setPrivateAccount(context: Context? = null, isPrivate: Boolean) {
        context?.applicationContext
            ?.getSharedPreferences("lyvel_privacy_prefs", Context.MODE_PRIVATE)
            ?.edit()
            ?.putBoolean("private_account_enabled", isPrivate)
            ?.apply()
        _state.update { current ->
            current.copy(currentUser = current.currentUser.copy(isPrivate = isPrivate))
        }
    }

    // --- Story Operations ---

    fun pruneExpiredStories(nowMs: Long = System.currentTimeMillis()) {
        _state.update { current ->
            val activeStories = current.stories.filterNot { it.isExpired(nowMs) }
            val updatedSelected = current.selectedStory?.takeUnless { it.isExpired(nowMs) }
            if (activeStories.size == current.stories.size && updatedSelected == current.selectedStory) {
                current
            } else {
                current.copy(stories = activeStories, selectedStory = updatedSelected)
            }
        }
    }

    fun viewStory(storyId: String) {
        val currentState = _state.value
        if (currentState.ghostModeEnabled) {
            // LYVEL Ghost Mode ON: watch stories with zero Seen / viewer trace
            return
        }
        val target = currentState.stories.firstOrNull { it.id == storyId } ?: return
        if (target.isExpired()) return
        val meSummary = currentState.currentUser.toSummary()
        val firstViewInSession = viewedStoryIdsInSession.add(storyId) && !target.isViewed
        _state.update { current ->
            val updatedStories = current.stories.map { story ->
                if (story.id == storyId) {
                    val alreadyListed = story.viewers.any { it.id == meSummary.id }
                    val updatedViewers = if (alreadyListed) story.viewers else listOf(meSummary) + story.viewers
                    story.copy(
                        isViewed = true,
                        viewsCount = if (firstViewInSession) story.viewsCount + 1 else story.viewsCount,
                        viewers = updatedViewers
                    )
                } else story
            }
            val updatedSelected = current.selectedStory?.let { sel ->
                if (sel.id == storyId) updatedStories.firstOrNull { it.id == storyId } ?: sel else sel
            }
            current.copy(stories = updatedStories, selectedStory = updatedSelected)
        }
        if (firstViewInSession && isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.incrementStoryCounter(storyId, "viewsCount", 1L)
            }
        }
    }

    fun toggleLikeStory(storyId: String) {
        var delta = 0L
        _state.update { current ->
            val updatedStories = current.stories.map { story ->
                if (story.id == storyId) {
                    val newLiked = !story.isLiked
                    if (newLiked) {
                        likedStoryIds.add(storyId)
                        delta = 1L
                    } else {
                        likedStoryIds.remove(storyId)
                        delta = -1L
                    }
                    val newCount = if (newLiked) story.likesCount + 1 else maxOf(0, story.likesCount - 1)
                    story.copy(isLiked = newLiked, likesCount = newCount)
                } else story
            }
            val updatedSelected = current.selectedStory?.let { sel ->
                if (sel.id == storyId) updatedStories.firstOrNull { it.id == storyId } ?: sel else sel
            }
            current.copy(stories = updatedStories, selectedStory = updatedSelected)
        }
        if (delta != 0L && isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.incrementStoryCounter(storyId, "likesCount", delta)
            }
        }
    }

    fun replyToStory(storyId: String, replyText: String) {
        val cleanReply = replyText.trim()
        if (cleanReply.isEmpty()) return
        val story = _state.value.stories.firstOrNull { it.id == storyId } ?: return
        val targetAuthor = _state.value.creators.firstOrNull { it.id == story.authorId }?.toSummary()
            ?: UserSummary(
                id = story.authorId,
                username = story.authorName,
                fullName = story.authorName,
                avatarUrl = story.authorAvatar,
                isVerified = story.isAuthorVerified
            )
        val thread = getOrCreateChatThreadSilently(targetAuthor)
        sendMessage(thread.id, "Replied to story: $cleanReply")
        sendNotificationSafe(
            recipientUserId = story.authorId,
            notificationId = "sreply_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            type = NotificationType.STORY_REACTION,
            message = "replied to your story: ${cleanReply.take(60)}",
            targetChatId = thread.id
        )
    }

    private fun computeDmChatId(otherUserId: String): String {
        val myId = _state.value.currentUser.id.ifBlank { "user_me" }
        return firestoreDataSource?.deterministicDmChatId(myId, otherUserId) ?: run {
            val a = myId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val b = otherUserId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            if (a <= b) "dm_${a}_${b}" else "dm_${b}_${a}"
        }
    }

    private fun getOrCreateChatThreadSilently(user: UserSummary): ChatThread {
        val targetChatId = computeDmChatId(user.id)
        val existing = _state.value.chatThreads.firstOrNull {
            it.id == targetChatId || (!it.isGroup && it.otherUser.id == user.id)
        }
        if (existing != null) return existing
        val newThread = ChatThread(
            id = targetChatId,
            otherUser = user,
            isGroup = false,
            lastMessage = "Started a conversation",
            lastTimestamp = System.currentTimeMillis(),
            unreadCount = 0,
            isOnline = true
        )
        _state.update { current ->
            current.copy(chatThreads = listOf(newThread) + current.chatThreads)
        }
        return newThread
    }

    fun createStory(
        mediaUrl: String,
        caption: String = "",
        stickers: List<String> = emptyList(),
        musicTrack: String? = null,
        mediaType: String = "image",
        videoUrl: String? = null
    ): Story {
        val me = _state.value.currentUser
        val nowMs = System.currentTimeMillis()
        val storyId = "story_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val resolvedType = if (mediaType == "video" || !videoUrl.isNullOrBlank()) "video" else "image"
        val newStory = Story(
            id = storyId,
            authorId = me.id,
            authorName = me.username,
            authorAvatar = me.avatarUrl,
            isAuthorVerified = me.isVerified,
            mediaType = resolvedType,
            mediaUrl = mediaUrl,
            videoUrl = videoUrl ?: if (resolvedType == "video") mediaUrl else null,
            caption = caption,
            stickers = stickers,
            musicTrack = musicTrack,
            likesCount = 0,
            viewsCount = 0,
            timestamp = nowMs,
            expiresAt = nowMs + 86_400_000L,
            isViewed = false
        )
        _state.update { current ->
            val active = current.stories.filterNot { it.isExpired(nowMs) }
            current.copy(stories = listOf(newStory) + active)
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.createStory(
                    storyId = storyId,
                    authorName = me.username,
                    authorAvatar = me.avatarUrl,
                    authorVerified = me.isVerified,
                    mediaType = resolvedType,
                    mediaUrl = mediaUrl,
                    videoUrl = newStory.videoUrl,
                    caption = caption,
                    stickers = stickers,
                    musicTrack = musicTrack,
                    expiresAtMs = newStory.expiresAt
                )
            }
        }
        return newStory
    }

    fun seedStoriesForTesting(stories: List<Story>) {
        _state.update { it.copy(stories = stories) }
    }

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
    ): Result<Story> {
        val me = _state.value.currentUser
        val nowMs = System.currentTimeMillis()
        val expiresAtMs = nowMs + 86_400_000L
        val storyId = "story_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val cleanCaption = caption.ifBlank { if (isVideo) "Video story on Lyvel ✨" else "Daily vibes on Lyvel ✨" }
        val parsedUri = Uri.parse(mediaUriString)
        val isLocalMedia = parsedUri.scheme == "content" || parsedUri.scheme == "file"

        var compressedFile: java.io.File? = null
        return try {
            var finalMediaUrl = mediaUriString
            var finalVideoUrl: String? = if (isVideo) mediaUriString else null
            var cloudinaryPublicId: String? = null
            if (isLocalMedia) {
                if (!isCloudAuthenticated()) {
                    val msg = "Please sign in to upload and publish stories."
                    _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = msg) }
                    return Result.failure(IllegalStateException(msg))
                }
                if (isVideo) {
                    _state.update { it.copy(uploadState = UploadProgressState.Compressing(0f), uploadError = null) }
                    compressedFile = MediaUploadHelper.compressVideoToMp4(
                        context = context,
                        inputUri = parsedUri,
                        trimStartMs = videoTrimStartMs,
                        trimEndMs = videoTrimEndMs
                    ) { pct ->
                        _state.update { it.copy(uploadState = UploadProgressState.Compressing(pct)) }
                    }
                    _state.update { it.copy(uploadState = UploadProgressState.Uploading(0f)) }
                    val uploadResult = MediaUploadHelper.uploadVideoToCloudinary(
                        context = context,
                        localVideoFile = compressedFile,
                        folder = "lyvel_stories"
                    ) { pct ->
                        _state.update { it.copy(uploadState = UploadProgressState.Uploading(pct)) }
                    }
                    val uploadedUrl = uploadResult.secureUrl
                    finalMediaUrl = uploadedUrl
                    finalVideoUrl = uploadedUrl
                    cloudinaryPublicId = uploadResult.publicId
                } else {
                    _state.update { it.copy(uploadState = UploadProgressState.Compressing(0.5f), uploadError = null) }
                    compressedFile = MediaUploadHelper.compressImageToJpeg(
                        context = context,
                        inputUri = parsedUri,
                        rotationDegrees = photoRotationDegrees,
                        cropAspectRatio = photoCropRatio
                    )
                    _state.update { it.copy(uploadState = UploadProgressState.Uploading(0f)) }
                    val uploadResult = MediaUploadHelper.uploadImageToCloudinary(
                        context = context,
                        localImageFile = compressedFile,
                        folder = "lyvel_stories"
                    ) { pct ->
                        _state.update { it.copy(uploadState = UploadProgressState.Uploading(pct)) }
                    }
                    finalMediaUrl = uploadResult.secureUrl
                    cloudinaryPublicId = uploadResult.publicId
                }
            }

            if (isCloudAuthenticated()) {
                _state.update { it.copy(uploadState = UploadProgressState.SavingPost) }
                firestoreDataSource?.createStory(
                    storyId = storyId,
                    authorName = me.username,
                    authorAvatar = me.avatarUrl,
                    authorVerified = me.isVerified,
                    mediaType = if (isVideo) "video" else "image",
                    mediaUrl = finalMediaUrl,
                    videoUrl = finalVideoUrl,
                    caption = cleanCaption,
                    stickers = stickers,
                    musicTrack = musicTrack,
                    expiresAtMs = expiresAtMs,
                    cloudinaryPublicId = cloudinaryPublicId
                )?.getOrThrow()
            }

            val createdStory = Story(
                id = storyId,
                authorId = me.id,
                authorName = me.username,
                authorAvatar = me.avatarUrl,
                isAuthorVerified = me.isVerified,
                mediaType = if (isVideo) "video" else "image",
                mediaUrl = finalMediaUrl,
                videoUrl = finalVideoUrl,
                cloudinaryPublicId = cloudinaryPublicId,
                caption = cleanCaption,
                stickers = stickers,
                musicTrack = musicTrack,
                likesCount = 0,
                viewsCount = 0,
                timestamp = nowMs,
                expiresAt = expiresAtMs,
                isViewed = false
            )
            _state.update { current ->
                val active = current.stories.filterNot { it.isExpired(nowMs) || it.id == storyId }
                current.copy(
                    stories = listOf(createdStory) + active,
                    uploadState = UploadProgressState.Idle,
                    uploadError = null
                )
            }
            Result.success(createdStory)
        } catch (e: Exception) {
            Log.e("LyvelRepo", "Story publish failed", e)
            if (isLocalMedia && MediaUploadHelper.isNetworkError(e)) {
                val durableFile = runCatching {
                    when {
                        compressedFile != null && compressedFile.exists() ->
                            PendingUploadQueueStore.copyToDurableFile(context, compressedFile, storyId, isVideo = isVideo)
                        else ->
                            PendingUploadQueueStore.copyUriToDurableFile(context, parsedUri, storyId, isVideo = isVideo)
                    }
                }.getOrNull()
                if (durableFile != null && durableFile.exists()) {
                    PendingUploadCoordinator.enqueue(
                        context = context,
                        item = PendingMediaUpload(
                            id = storyId,
                            kind = PendingUploadKind.STORY,
                            localFilePath = durableFile.absolutePath,
                            isVideo = isVideo,
                            cloudinaryFolder = "lyvel_stories",
                            authorId = me.id,
                            authorName = me.username,
                            authorAvatar = me.avatarUrl,
                            authorVerified = me.isVerified,
                            caption = cleanCaption,
                            stickers = stickers,
                            musicTrack = musicTrack,
                            expiresAtMs = expiresAtMs,
                            errorMessage = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE
                        )
                    )
                }
                _state.update {
                    it.copy(
                        uploadState = UploadProgressState.Idle,
                        uploadError = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE
                    )
                }
                return Result.failure(CloudinaryNetworkException(MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE, e))
            }
            val msg = MediaUploadHelper.friendlyUploadErrorMessage(e)
            _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = msg) }
            Result.failure(e)
        } finally {
            runCatching { compressedFile?.delete() }
        }
    }

    // --- Reel & Offline Save Operations ---

    private fun hydrateOfflinePost(item: OfflineSavedItem, existing: Post? = null): Post {
        val isVideo = !item.remoteVideoUrl.isNullOrBlank() || item.hasOfflineVideo
        return existing?.copy(
            isSaved = true,
            localMediaPath = item.localMediaPath ?: existing.localMediaPath,
            localVideoPath = item.localVideoPath ?: existing.localVideoPath
        ) ?: Post(
            id = item.id,
            authorId = item.authorId,
            authorName = item.authorName,
            authorAvatar = item.authorAvatar,
            isAuthorVerified = item.isVerified,
            type = if (isVideo) "video" else "image",
            mediaUrl = item.remoteMediaUrl,
            videoUrl = item.remoteVideoUrl,
            caption = item.caption,
            hashtags = item.hashtags,
            likesCount = item.likesCount,
            isLiked = likedPostIds.contains(item.id),
            commentsCount = item.commentsCount,
            sharesCount = item.sharesCount,
            repostsCount = item.repostsCount,
            isReposted = repostedPostIds.contains(item.id),
            isSaved = true,
            viewsCount = item.viewsCount.toLong(),
            learnCategory = item.learnCategory,
            isAgeRestricted = item.isAgeRestricted,
            localMediaPath = item.localMediaPath,
            localVideoPath = item.localVideoPath,
            createdAt = item.savedAt
        )
    }

    private fun hydrateOfflineReel(item: OfflineSavedItem, existing: Reel? = null): Reel {
        return existing?.copy(
            isSaved = true,
            localVideoPath = item.localVideoPath ?: existing.localVideoPath,
            localThumbnailPath = item.localMediaPath ?: existing.localThumbnailPath
        ) ?: Reel(
            id = item.id,
            creatorId = item.authorId,
            creatorName = item.authorName,
            creatorAvatar = item.authorAvatar,
            isCreatorVerified = item.isVerified,
            videoThumbnailUrl = item.remoteMediaUrl,
            videoUrl = item.remoteVideoUrl,
            localVideoPath = item.localVideoPath,
            localThumbnailPath = item.localMediaPath,
            description = item.caption,
            hashtags = item.hashtags,
            musicTitle = item.musicTitle,
            musicArtist = item.musicArtist,
            likesCount = item.likesCount,
            isLiked = likedReelIds.contains(item.id),
            commentsCount = item.commentsCount,
            sharesCount = item.sharesCount,
            repostsCount = item.repostsCount,
            isReposted = repostedReelIds.contains(item.id),
            isSaved = true,
            viewsCount = item.viewsCount,
            learnCategory = item.learnCategory,
            isAgeRestricted = item.isAgeRestricted
        )
    }

    fun loadPendingUploads(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val initialQueue = PendingUploadCoordinator.refreshQueue(appCtx)
        _state.update { it.copy(pendingUploads = initialQueue) }

        if (pendingQueueJob == null || pendingQueueJob?.isActive != true) {
            pendingQueueJob = repoScope.launch {
                PendingUploadCoordinator.queueFlow.collect { items ->
                    _state.update { it.copy(pendingUploads = items) }
                }
            }
        }
        if (pendingCompletedJob == null || pendingCompletedJob?.isActive != true) {
            pendingCompletedJob = repoScope.launch {
                PendingUploadCoordinator.completedEvents.collect { evt ->
                    applyCompletedQueuedUpload(evt)
                }
            }
        }
        if (_state.value.connectionStatus.isDeviceOnline && initialQueue.isNotEmpty()) {
            PendingUploadCoordinator.processPendingQueueAsync(appCtx)
        }
    }

    private fun applyCompletedQueuedUpload(evt: CompletedUploadResult) {
        when (evt) {
            is CompletedUploadResult.PostCreated -> {
                _state.update { current ->
                    val dedupedPosts = listOf(evt.post) + current.posts.filterNot { it.id == evt.post.id }
                    val updatedReels = if (evt.alsoAddReel && evt.reel != null) {
                        listOf(evt.reel) + current.reels.filterNot { it.id == evt.reel.id }
                    } else current.reels
                    current.copy(
                        posts = dedupedPosts,
                        reels = updatedReels,
                        currentUser = current.currentUser.copy(
                            postsCount = dedupedPosts.count { it.authorId == current.currentUser.id }
                        ),
                        uploadError = null
                    )
                }
            }

            is CompletedUploadResult.StoryCreated -> {
                val nowMs = System.currentTimeMillis()
                _state.update { current ->
                    val active = current.stories.filterNot { it.isExpired(nowMs) || it.id == evt.story.id }
                    current.copy(
                        stories = listOf(evt.story) + active,
                        uploadError = null
                    )
                }
            }

            is CompletedUploadResult.ChatMediaSent -> {
                if (evt.writtenToCloud) {
                    _state.update { current ->
                        val existing = current.messagesByChatId[evt.chatId] ?: emptyList()
                        val updatedMessages = existing.filterNot {
                            it.id == evt.message.id || (!evt.message.clientId.isNullOrBlank() && it.clientId == evt.message.clientId)
                        } + evt.message
                        val preview = if (evt.message.mediaType == "video") "🎬 Sent a video" else "📷 Shared photo"
                        val updatedThreads = current.chatThreads.map { t ->
                            if (t.id == evt.chatId) {
                                t.copy(
                                    lastMessage = preview,
                                    lastTimestamp = evt.message.timestamp,
                                    lastSenderId = current.currentUser.id
                                )
                            } else t
                        }.sortedByDescending { it.lastTimestamp }
                        current.copy(
                            messagesByChatId = current.messagesByChatId + (evt.chatId to updatedMessages),
                            chatThreads = updatedThreads,
                            uploadError = null
                        )
                    }
                } else {
                    sendMessage(
                        chatId = evt.chatId,
                        text = "",
                        mediaUrl = evt.message.mediaUrl,
                        mediaType = evt.message.mediaType,
                        cloudinaryPublicId = evt.message.cloudinaryPublicId
                    )
                }
            }
        }
    }

    suspend fun retryPendingUpload(context: Context, uploadId: String): Result<Unit> {
        loadPendingUploads(context)
        val outcome = PendingUploadCoordinator.processPendingQueue(context, targetUploadId = uploadId)
        return if (outcome.succeededCount > 0) {
            _state.update { it.copy(uploadError = null) }
            Result.success(Unit)
        } else {
            val friendly = _state.value.pendingUploads.firstOrNull { it.id == uploadId }?.errorMessage
                ?: MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE
            _state.update { it.copy(uploadError = friendly) }
            Result.failure(CloudinaryNetworkException(friendly))
        }
    }

    fun retryAllPendingUploads(context: Context) {
        loadPendingUploads(context)
        PendingUploadCoordinator.processPendingQueueAsync(context)
    }

    fun dismissPendingUpload(context: Context, uploadId: String) {
        PendingUploadCoordinator.dismiss(context, uploadId)
        _state.update { current ->
            val remaining = current.pendingUploads.filterNot { it.id == uploadId }
            current.copy(
                pendingUploads = remaining,
                uploadError = if (remaining.isEmpty()) null else current.uploadError
            )
        }
    }

    fun loadOfflineSaves(context: Context) {
        appContextRef = context.applicationContext
        repoScope.launch(Dispatchers.IO) {
            val savedItems = OfflineMediaStore.loadSavedItems(context)
            applyLoadedOfflineSaves(savedItems)
        }
    }

    internal fun applyLoadedOfflineSaves(savedItems: List<OfflineSavedItem>) {
        val savedById = savedItems.associateBy { it.id }
        savedItems.forEach { item ->
            if (item.itemType == "REEL") savedReelIds.add(item.id)
            else savedPostIds.add(item.id)
        }
        _state.update { current ->
            val updatedPosts = current.posts.map { post ->
                val saved = savedById[post.id] ?: savedById["reel_${post.id}"]
                if (saved != null) {
                    post.copy(
                        isSaved = post.isSaved || savedById.containsKey(post.id),
                        localMediaPath = saved.localMediaPath ?: post.localMediaPath,
                        localVideoPath = saved.localVideoPath ?: post.localVideoPath
                    )
                } else post
            }
            val existingPostIds = updatedPosts.map { it.id }.toSet()
            val hydratedPosts = savedItems
                .filter { it.itemType == "POST" && it.id !in existingPostIds }
                .map { hydrateOfflinePost(it) }
            val mergedPosts = updatedPosts + hydratedPosts

            val updatedReels = current.reels.map { reel ->
                val saved = savedById[reel.id] ?: savedById[reel.id.removePrefix("reel_")]
                if (saved != null) {
                    reel.copy(
                        isSaved = true,
                        localVideoPath = saved.localVideoPath ?: reel.localVideoPath,
                        localThumbnailPath = saved.localMediaPath ?: reel.localThumbnailPath
                    )
                } else reel
            }
            val existingReelIds = updatedReels.map { it.id }.toSet()
            val hydratedReels = savedItems
                .filter { item ->
                    val targetReelId = if (item.itemType == "REEL") item.id else "reel_${item.id}"
                    (item.itemType == "REEL" || !item.remoteVideoUrl.isNullOrBlank() || item.hasOfflineVideo) &&
                        targetReelId !in existingReelIds && item.id !in existingReelIds
                }
                .map { item ->
                    val reelItem = if (item.itemType == "REEL") item else item.copy(id = "reel_${item.id}")
                    hydrateOfflineReel(reelItem)
                }
            val mergedReels = updatedReels + hydratedReels

            current.copy(
                offlineSavedItems = savedItems,
                posts = mergedPosts,
                reels = mergedReels,
                currentUser = current.currentUser.copy(
                    savedPostIds = current.currentUser.savedPostIds + savedPostIds
                ),
                selectedPostDetail = current.selectedPostDetail?.let { sel ->
                    mergedPosts.firstOrNull { it.id == sel.id } ?: sel
                },
                selectedReelComments = current.selectedReelComments?.let { sel ->
                    mergedReels.firstOrNull { it.id == sel.id } ?: sel
                }
            )
        }
    }

    fun toggleSavePostOffline(context: Context, post: Post) {
        val isCurrentlySaved = post.isSaved ||
            savedPostIds.contains(post.id) ||
            _state.value.offlineSavedItems.any { it.id == post.id }
        if (isCurrentlySaved) {
            savedPostIds.remove(post.id)
            _state.update { current ->
                val updatedPosts = current.posts.map { p ->
                    if (p.id == post.id) p.copy(isSaved = false, localMediaPath = null, localVideoPath = null) else p
                }
                current.copy(
                    posts = updatedPosts,
                    currentUser = current.currentUser.copy(savedPostIds = current.currentUser.savedPostIds - post.id),
                    selectedPostDetail = current.selectedPostDetail?.let { sel ->
                        if (sel.id == post.id) updatedPosts.firstOrNull { it.id == post.id } ?: sel else sel
                    }
                )
            }
            repoScope.launch(Dispatchers.IO) {
                val updatedOffline = OfflineMediaStore.removeSavedItem(context, post.id)
                _state.update { it.copy(offlineSavedItems = updatedOffline) }
            }
            return
        }

        savedPostIds.add(post.id)
        _state.update { current ->
            val updatedPosts = current.posts.map { p ->
                if (p.id == post.id) p.copy(isSaved = true) else p
            }
            current.copy(
                posts = updatedPosts,
                offlineSavingIds = current.offlineSavingIds + post.id,
                currentUser = current.currentUser.copy(savedPostIds = current.currentUser.savedPostIds + post.id),
                selectedPostDetail = current.selectedPostDetail?.let { sel ->
                    if (sel.id == post.id) updatedPosts.firstOrNull { it.id == post.id } ?: sel else sel
                }
            )
        }
        repoScope.launch {
            val item = OfflineSavedItem(
                id = post.id,
                itemType = "POST",
                authorId = post.authorId,
                authorName = post.authorName,
                authorAvatar = post.authorAvatar,
                isVerified = post.isAuthorVerified,
                caption = post.caption,
                hashtags = post.hashtags,
                remoteMediaUrl = post.mediaUrl,
                remoteVideoUrl = post.videoUrl,
                learnCategory = post.learnCategory,
                isAgeRestricted = post.isAgeRestricted,
                likesCount = post.likesCount,
                commentsCount = post.commentsCount,
                sharesCount = post.sharesCount,
                repostsCount = post.repostsCount,
                viewsCount = post.viewsCount.toInt()
            )
            val saved = OfflineMediaStore.saveItemOffline(context, item)
            _state.update { current ->
                val updatedPosts = current.posts.map { p ->
                    if (p.id == post.id) {
                        p.copy(
                            isSaved = true,
                            localMediaPath = saved.localMediaPath ?: p.localMediaPath,
                            localVideoPath = saved.localVideoPath ?: p.localVideoPath
                        )
                    } else p
                }
                val linkedReelId = "reel_${post.id}"
                val updatedReels = current.reels.map { r ->
                    if (r.id == linkedReelId) {
                        r.copy(
                            localVideoPath = saved.localVideoPath ?: r.localVideoPath,
                            localThumbnailPath = saved.localMediaPath ?: r.localThumbnailPath
                        )
                    } else r
                }
                current.copy(
                    posts = updatedPosts,
                    reels = updatedReels,
                    offlineSavingIds = current.offlineSavingIds - post.id,
                    offlineSavedItems = listOf(saved) + current.offlineSavedItems.filterNot { it.id == saved.id },
                    selectedPostDetail = current.selectedPostDetail?.let { sel ->
                        if (sel.id == post.id) updatedPosts.firstOrNull { it.id == post.id } ?: sel else sel
                    }
                )
            }
        }
    }

    fun toggleSaveReelOffline(context: Context, reel: Reel) {
        val isCurrentlySaved = reel.isSaved ||
            savedReelIds.contains(reel.id) ||
            _state.value.offlineSavedItems.any { it.id == reel.id }
        if (isCurrentlySaved) {
            savedReelIds.remove(reel.id)
            _state.update { current ->
                val updatedReels = current.reels.map { r ->
                    if (r.id == reel.id) r.copy(isSaved = false, localVideoPath = null, localThumbnailPath = null) else r
                }
                current.copy(
                    reels = updatedReels,
                    selectedReelComments = current.selectedReelComments?.let { sel ->
                        if (sel.id == reel.id) updatedReels.firstOrNull { it.id == reel.id } ?: sel else sel
                    }
                )
            }
            repoScope.launch(Dispatchers.IO) {
                val updatedOffline = OfflineMediaStore.removeSavedItem(context, reel.id)
                _state.update { it.copy(offlineSavedItems = updatedOffline) }
            }
            return
        }

        savedReelIds.add(reel.id)
        _state.update { current ->
            val updatedReels = current.reels.map { r ->
                if (r.id == reel.id) r.copy(isSaved = true) else r
            }
            current.copy(
                reels = updatedReels,
                offlineSavingIds = current.offlineSavingIds + reel.id,
                selectedReelComments = current.selectedReelComments?.let { sel ->
                    if (sel.id == reel.id) updatedReels.firstOrNull { it.id == reel.id } ?: sel else sel
                }
            )
        }
        repoScope.launch {
            val item = OfflineSavedItem(
                id = reel.id,
                itemType = "REEL",
                authorId = reel.creatorId,
                authorName = reel.creatorName,
                authorAvatar = reel.creatorAvatar,
                isVerified = reel.isCreatorVerified,
                caption = reel.description,
                hashtags = reel.hashtags,
                remoteMediaUrl = reel.videoThumbnailUrl,
                remoteVideoUrl = reel.videoUrl,
                musicTitle = reel.musicTitle,
                musicArtist = reel.musicArtist,
                learnCategory = reel.learnCategory,
                isAgeRestricted = reel.isAgeRestricted,
                likesCount = reel.likesCount,
                commentsCount = reel.commentsCount,
                sharesCount = reel.sharesCount,
                repostsCount = reel.repostsCount,
                viewsCount = reel.viewsCount
            )
            val saved = OfflineMediaStore.saveItemOffline(context, item)
            _state.update { current ->
                val updatedReels = current.reels.map { r ->
                    if (r.id == reel.id) {
                        r.copy(
                            isSaved = true,
                            localVideoPath = saved.localVideoPath ?: r.localVideoPath,
                            localThumbnailPath = saved.localMediaPath ?: r.localThumbnailPath
                        )
                    } else r
                }
                val linkedPostId = reel.id.removePrefix("reel_")
                val updatedPosts = if (reel.id.startsWith("reel_")) {
                    current.posts.map { p ->
                        if (p.id == linkedPostId) {
                            p.copy(
                                localVideoPath = saved.localVideoPath ?: p.localVideoPath,
                                localMediaPath = saved.localMediaPath ?: p.localMediaPath
                            )
                        } else p
                    }
                } else current.posts
                current.copy(
                    reels = updatedReels,
                    posts = updatedPosts,
                    offlineSavingIds = current.offlineSavingIds - reel.id,
                    offlineSavedItems = listOf(saved) + current.offlineSavedItems.filterNot { it.id == saved.id },
                    selectedReelComments = current.selectedReelComments?.let { sel ->
                        if (sel.id == reel.id) updatedReels.firstOrNull { it.id == reel.id } ?: sel else sel
                    }
                )
            }
        }
    }

    fun toggleLikeReel(reelId: String) {
        val currentMe = _state.value.currentUser
        val linkedPostId = reelId.removePrefix("reel_").takeIf { reelId.startsWith("reel_") } ?: reelId
        val targetReel = _state.value.reels.firstOrNull { it.id == reelId }
        val targetPost = _state.value.posts.firstOrNull { it.id == linkedPostId }
        val currentLiked = targetReel?.isLiked ?: targetPost?.isLiked ?: likedReelIds.contains(reelId)
        val newLiked = !currentLiked
        val authorId = targetReel?.creatorId ?: targetPost?.authorId ?: "unknown"

        if (isCloudAuthenticated() && firestoreDataSource != null) {
            if (!inFlightPostLikeIds.add(linkedPostId)) return
            repoScope.launch {
                try {
                    val result = firestoreDataSource.setPostLikeState(
                        postId = linkedPostId,
                        postAuthorId = authorId,
                        likerName = currentMe.username,
                        likerAvatar = currentMe.avatarUrl,
                        liked = newLiked
                    )
                    if (result.isSuccess) {
                        applyPostLikeLocal(
                            postId = linkedPostId,
                            linkedReelId = reelId,
                            newLiked = newLiked,
                            authoritativeLikesCount = result.getOrNull()?.toInt()
                        )
                        if (newLiked) {
                            sendNotificationSafe(
                                recipientUserId = authorId,
                                notificationId = "like_${linkedPostId}_${currentMe.id}",
                                type = NotificationType.LIKE,
                                message = "liked your short video",
                                targetPostId = linkedPostId
                            )
                        }
                    }
                } finally {
                    inFlightPostLikeIds.remove(linkedPostId)
                }
            }
        } else {
            applyPostLikeLocal(linkedPostId, reelId, newLiked)
        }
    }

    fun likeReelOnly(reelId: String) {
        val currentMe = _state.value.currentUser
        val linkedPostId = reelId.removePrefix("reel_").takeIf { reelId.startsWith("reel_") } ?: reelId
        val targetReel = _state.value.reels.firstOrNull { it.id == reelId }
        val targetPost = _state.value.posts.firstOrNull { it.id == linkedPostId }
        val currentLiked = targetReel?.isLiked ?: targetPost?.isLiked ?: likedReelIds.contains(reelId)
        if (currentLiked) return
        val authorId = targetReel?.creatorId ?: targetPost?.authorId ?: "unknown"

        if (isCloudAuthenticated() && firestoreDataSource != null) {
            if (!inFlightPostLikeIds.add(linkedPostId)) return
            repoScope.launch {
                try {
                    val result = firestoreDataSource.setPostLikeState(
                        postId = linkedPostId,
                        postAuthorId = authorId,
                        likerName = currentMe.username,
                        likerAvatar = currentMe.avatarUrl,
                        liked = true
                    )
                    if (result.isSuccess) {
                        applyPostLikeLocal(
                            postId = linkedPostId,
                            linkedReelId = reelId,
                            newLiked = true,
                            authoritativeLikesCount = result.getOrNull()?.toInt()
                        )
                        sendNotificationSafe(
                            recipientUserId = authorId,
                            notificationId = "like_${linkedPostId}_${currentMe.id}",
                            type = NotificationType.LIKE,
                            message = "liked your short video",
                            targetPostId = linkedPostId
                        )
                    }
                } finally {
                    inFlightPostLikeIds.remove(linkedPostId)
                }
            }
        } else {
            applyPostLikeLocal(linkedPostId, reelId, newLiked = true)
        }
    }

    fun toggleRepostReel(reelId: String) {
        var delta = 0L
        val linkedPostId = reelId.removePrefix("reel_").takeIf { reelId.startsWith("reel_") }
        _state.update { current ->
            val updatedReels = current.reels.map { reel ->
                if (reel.id == reelId) {
                    val newReposted = !reel.isReposted
                    if (newReposted) {
                        repostedReelIds.add(reelId)
                        delta = 1L
                    } else {
                        repostedReelIds.remove(reelId)
                        delta = -1L
                    }
                    val newCount = if (newReposted) reel.repostsCount + 1 else maxOf(0, reel.repostsCount - 1)
                    reel.copy(isReposted = newReposted, repostsCount = newCount)
                } else reel
            }
            val updatedPosts = if (linkedPostId != null && delta != 0L) {
                if (delta > 0) repostedPostIds.add(linkedPostId) else repostedPostIds.remove(linkedPostId)
                current.posts.map { post ->
                    if (post.id == linkedPostId) {
                        val newReposted = delta > 0
                        val newCount = if (newReposted) post.repostsCount + 1 else maxOf(0, post.repostsCount - 1)
                        post.copy(isReposted = newReposted, repostsCount = newCount)
                    } else post
                }
            } else current.posts
            current.copy(
                reels = updatedReels,
                posts = updatedPosts,
                selectedReelComments = current.selectedReelComments?.let { sel ->
                    if (sel.id == reelId) updatedReels.firstOrNull { it.id == reelId } ?: sel else sel
                }
            )
        }
        if (delta != 0L && linkedPostId != null && isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.incrementPostCounter(linkedPostId, "repostsCount", delta)
            }
        }
    }

    fun shareReel(reelId: String) {
        val linkedPostId = reelId.removePrefix("reel_").takeIf { reelId.startsWith("reel_") }
        _state.update { current ->
            val updatedReels = current.reels.map { reel ->
                if (reel.id == reelId) reel.copy(sharesCount = reel.sharesCount + 1) else reel
            }
            val updatedPosts = if (linkedPostId != null) {
                current.posts.map { post ->
                    if (post.id == linkedPostId) post.copy(sharesCount = post.sharesCount + 1) else post
                }
            } else current.posts
            current.copy(
                reels = updatedReels,
                posts = updatedPosts,
                selectedReelComments = current.selectedReelComments?.let { sel ->
                    if (sel.id == reelId) updatedReels.firstOrNull { it.id == reelId } ?: sel else sel
                }
            )
        }
        if (linkedPostId != null && isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.incrementPostCounter(linkedPostId, "sharesCount", 1L)
            }
        }
    }

    fun recordReelView(reelId: String) {
        if (!viewedReelIdsInSession.add(reelId)) return
        val linkedPostId = reelId.removePrefix("reel_").takeIf { reelId.startsWith("reel_") }
        val shouldIncrementLinkedPost = linkedPostId != null && viewedPostIdsInSession.add(linkedPostId)
        _state.update { current ->
            val updatedReels = current.reels.map { reel ->
                if (reel.id == reelId) reel.copy(viewsCount = reel.viewsCount + 1) else reel
            }
            val updatedPosts = if (shouldIncrementLinkedPost && linkedPostId != null) {
                current.posts.map { post ->
                    if (post.id == linkedPostId) post.copy(viewsCount = post.viewsCount + 1L) else post
                }
            } else current.posts
            current.copy(
                reels = updatedReels,
                posts = updatedPosts,
                selectedReelComments = current.selectedReelComments?.let { sel ->
                    if (sel.id == reelId) updatedReels.firstOrNull { it.id == reelId } ?: sel else sel
                }
            )
        }
        if (shouldIncrementLinkedPost && linkedPostId != null && isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.incrementPostCounter(linkedPostId, "viewsCount", 1L)
            }
        }
    }

    fun addReelComment(reelId: String, text: String): Comment? {
        if (text.isBlank()) return null
        val currentMe = _state.value.currentUser
        val cleanText = text.trim()
        val linkedPostId = reelId.removePrefix("reel_").takeIf { reelId.startsWith("reel_") }
        val targetPost = linkedPostId?.let { pid -> _state.value.posts.firstOrNull { it.id == pid } }
        val commentId = "c_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val newComment = Comment(
            id = commentId,
            postId = linkedPostId ?: reelId,
            authorId = currentMe.id,
            authorName = currentMe.username,
            authorAvatar = currentMe.avatarUrl,
            text = cleanText
        )
        _state.update { current ->
            val updatedReels = current.reels.map { reel ->
                if (reel.id == reelId) {
                    reel.copy(
                        comments = listOf(newComment) + reel.comments,
                        commentsCount = reel.commentsCount + 1
                    )
                } else reel
            }
            val updatedPosts = if (linkedPostId != null) {
                current.posts.map { post ->
                    if (post.id == linkedPostId) {
                        post.copy(
                            comments = listOf(newComment) + post.comments,
                            commentsCount = post.commentsCount + 1
                        )
                    } else post
                }
            } else current.posts
            current.copy(
                reels = updatedReels,
                posts = updatedPosts,
                selectedReelComments = current.selectedReelComments?.let { sel ->
                    if (sel.id == reelId) updatedReels.firstOrNull { it.id == reelId } ?: sel else sel
                }
            )
        }
        if (linkedPostId != null && targetPost != null && isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.addPostComment(
                    postId = linkedPostId,
                    postAuthorId = targetPost.authorId,
                    authorName = currentMe.username,
                    authorAvatar = currentMe.avatarUrl,
                    text = cleanText,
                    commentId = commentId
                )
                sendNotificationSafe(
                    recipientUserId = targetPost.authorId,
                    notificationId = "cmt_${commentId}",
                    type = NotificationType.COMMENT,
                    message = "commented on your short video: ${cleanText.take(60)}",
                    targetPostId = linkedPostId
                )
            }
        }
        return newComment
    }

    fun addReelCommentReply(reelId: String, commentId: String, text: String): CommentReply? {
        if (text.isBlank()) return null
        val currentMe = _state.value.currentUser
        val cleanText = text.trim()
        val linkedPostId = reelId.removePrefix("reel_").takeIf { reelId.startsWith("reel_") }
        val newReply = CommentReply(
            id = "r_${UUID.randomUUID()}",
            commentId = commentId,
            authorId = currentMe.id,
            authorName = currentMe.username,
            authorAvatar = currentMe.avatarUrl,
            text = cleanText
        )
        _state.update { current ->
            val updatedReels = current.reels.map { reel ->
                if (reel.id == reelId) {
                    val updatedComments = reel.comments.map { comment ->
                        if (comment.id == commentId) {
                            comment.copy(replies = comment.replies + newReply)
                        } else comment
                    }
                    reel.copy(comments = updatedComments)
                } else reel
            }
            val updatedPosts = if (linkedPostId != null) {
                current.posts.map { post ->
                    if (post.id == linkedPostId) {
                        val updatedComments = post.comments.map { comment ->
                            if (comment.id == commentId) {
                                comment.copy(replies = comment.replies + newReply)
                            } else comment
                        }
                        post.copy(comments = updatedComments)
                    } else post
                }
            } else current.posts
            current.copy(
                reels = updatedReels,
                posts = updatedPosts,
                selectedReelComments = current.selectedReelComments?.let { sel ->
                    if (sel.id == reelId) updatedReels.firstOrNull { it.id == reelId } ?: sel else sel
                }
            )
        }
        return newReply
    }

    fun toggleFollowCreator(creatorId: String) {
        val currentSnapshot = _state.value
        val myUid = currentSnapshot.currentUser.id
        // Prevent self-follow and blank IDs
        if (creatorId.isBlank() || creatorId == myUid || creatorId == "user_me") return
        // Prevent double-tap spam while a follow/unfollow transaction is in flight
        if (!inFlightFollowIds.add(creatorId)) return

        val existingCreator = currentSnapshot.creators.firstOrNull { it.id == creatorId }
        val existingViewing = currentSnapshot.viewingUserProfile?.takeIf { it.id == creatorId }
        val existingReel = currentSnapshot.reels.firstOrNull { it.creatorId == creatorId }
        val wasFollowing = followedUserIds.contains(creatorId) ||
            (existingCreator?.isFollowing ?: existingViewing?.isFollowing ?: existingReel?.isFollowing ?: false)
        val targetFollow = !wasFollowing

        if (targetFollow) {
            followedUserIds.add(creatorId)
        } else {
            followedUserIds.remove(creatorId)
        }

        _state.update { current ->
            val updatedCreators = current.creators.map { creator ->
                if (creator.id == creatorId) {
                    val newFollowers = if (targetFollow) creator.followersCount + 1 else maxOf(0, creator.followersCount - 1)
                    creator.copy(isFollowing = targetFollow, followersCount = newFollowers)
                } else creator
            }
            val updatedReels = current.reels.map { reel ->
                if (reel.creatorId == creatorId) {
                    reel.copy(isFollowing = targetFollow)
                } else reel
            }
            val updatedViewing = current.viewingUserProfile?.let { viewed ->
                if (viewed.id == creatorId) {
                    val matchedCreator = updatedCreators.firstOrNull { it.id == creatorId }
                    val newFollowers = matchedCreator?.followersCount
                        ?: if (targetFollow) viewed.followersCount + 1 else maxOf(0, viewed.followersCount - 1)
                    viewed.copy(isFollowing = targetFollow, followersCount = newFollowers)
                } else viewed
            }
            val myNewFollowingCount = if (targetFollow) {
                current.currentUser.followingCount + 1
            } else {
                maxOf(0, current.currentUser.followingCount - 1)
            }
            current.copy(
                creators = updatedCreators,
                reels = updatedReels,
                viewingUserProfile = updatedViewing,
                currentUser = current.currentUser.copy(followingCount = myNewFollowingCount)
            )
        }

        if (!isCloudAuthenticated()) {
            inFlightFollowIds.remove(creatorId)
            return
        }

        repoScope.launch {
            try {
                val result = firestoreDataSource?.setFollowState(creatorId, targetFollow)
                if (result?.isFailure == true) {
                    // Roll back optimistic state if Firestore write failed
                    if (wasFollowing) {
                        followedUserIds.add(creatorId)
                    } else {
                        followedUserIds.remove(creatorId)
                    }
                    _state.update { current ->
                        val revertedCreators = current.creators.map { creator ->
                            if (creator.id == creatorId) {
                                val revertedFollowers = if (wasFollowing) creator.followersCount + 1 else maxOf(0, creator.followersCount - 1)
                                creator.copy(isFollowing = wasFollowing, followersCount = revertedFollowers)
                            } else creator
                        }
                        val revertedReels = current.reels.map { reel ->
                            if (reel.creatorId == creatorId) reel.copy(isFollowing = wasFollowing) else reel
                        }
                        val revertedViewing = current.viewingUserProfile?.let { viewed ->
                            if (viewed.id == creatorId) {
                                val matched = revertedCreators.firstOrNull { it.id == creatorId }
                                viewed.copy(
                                    isFollowing = wasFollowing,
                                    followersCount = matched?.followersCount ?: viewed.followersCount
                                )
                            } else viewed
                        }
                        val revertedCount = if (wasFollowing) {
                            current.currentUser.followingCount + 1
                        } else {
                            maxOf(0, current.currentUser.followingCount - 1)
                        }
                        current.copy(
                            creators = revertedCreators,
                            reels = revertedReels,
                            viewingUserProfile = revertedViewing,
                            currentUser = current.currentUser.copy(followingCount = revertedCount)
                        )
                    }
                } else {
                    // Keep current user's public_profiles counts synced
                    firestoreDataSource?.upsertPublicProfile(_state.value.currentUser)
                    if (targetFollow) {
                        sendNotificationSafe(
                            recipientUserId = creatorId,
                            notificationId = "follow_${myUid}",
                            type = NotificationType.FOLLOW,
                            message = "started following you",
                            targetUserId = myUid
                        )
                    }
                }
            } finally {
                inFlightFollowIds.remove(creatorId)
            }
        }
    }

    fun createReel(
        thumbnailUrl: String,
        description: String,
        hashtags: List<String>,
        musicTitle: String,
        videoUrl: String? = null,
        learnCategory: String? = null,
        isAgeRestricted: Boolean = false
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
            viewsCount = 0,
            learnCategory = learnCategory,
            isAgeRestricted = isAgeRestricted
        )
        _state.update { current ->
            current.copy(reels = listOf(newReel) + current.reels)
        }
        return newReel
    }

    // --- Direct Messaging & Read/Unread Operations ---

    suspend fun sendMediaMessage(
        context: Context,
        chatId: String,
        mediaUriString: String,
        isVideo: Boolean
    ): Result<Unit> {
        val me = _state.value.currentUser
        val thread = _state.value.chatThreads.firstOrNull { it.id == chatId }
        if (thread != null && me.blockedUserIds.contains(thread.otherUser.id)) {
            val msg = "Cannot send message to blocked user."
            _state.update { it.copy(uploadError = msg) }
            return Result.failure(IllegalStateException(msg))
        }
        val parsedUri = Uri.parse(mediaUriString)
        val isLocal = parsedUri.scheme == "content" || parsedUri.scheme == "file"
        if (isLocal && !isCloudAuthenticated()) {
            val msg = "Please sign in to upload and send media in chat."
            _state.update { it.copy(uploadError = msg) }
            return Result.failure(IllegalStateException(msg))
        }
        var compressedFile: java.io.File? = null
        return try {
            val result = if (isLocal) {
                if (isVideo) {
                    _state.update { it.copy(uploadState = UploadProgressState.Compressing(0f), uploadError = null) }
                    compressedFile = MediaUploadHelper.compressVideoToMp4(context, parsedUri) { pct ->
                        _state.update { it.copy(uploadState = UploadProgressState.Compressing(pct)) }
                    }
                    _state.update { it.copy(uploadState = UploadProgressState.Uploading(0f)) }
                    MediaUploadHelper.uploadVideoToCloudinary(
                        context = context,
                        localVideoFile = compressedFile,
                        folder = "lyvel_chats"
                    ) { pct ->
                        _state.update { it.copy(uploadState = UploadProgressState.Uploading(pct)) }
                    }
                } else {
                    _state.update { it.copy(uploadState = UploadProgressState.Compressing(0.5f), uploadError = null) }
                    compressedFile = MediaUploadHelper.compressImageToJpeg(context, parsedUri)
                    _state.update { it.copy(uploadState = UploadProgressState.Uploading(0f)) }
                    MediaUploadHelper.uploadImageToCloudinary(
                        context = context,
                        localImageFile = compressedFile,
                        folder = "lyvel_chats"
                    ) { pct ->
                        _state.update { it.copy(uploadState = UploadProgressState.Uploading(pct)) }
                    }
                }
            } else {
                com.example.media.CloudinaryMediaResult(mediaUriString, "")
            }

            _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = null) }
            sendMessage(
                chatId = chatId,
                text = "",
                mediaUrl = result.secureUrl,
                mediaType = if (isVideo) "video" else "image",
                cloudinaryPublicId = result.publicId.takeIf { it.isNotBlank() }
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("LyvelRepo", "Chat media upload failed", e)
            if (isLocal && MediaUploadHelper.isNetworkError(e)) {
                val uploadId = "chatm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val activeThread = _state.value.chatThreads.firstOrNull { it.id == chatId }
                    ?: _state.value.activeChatThread?.takeIf { it.id == chatId }
                val durableFile = runCatching {
                    when {
                        compressedFile != null && compressedFile.exists() ->
                            PendingUploadQueueStore.copyToDurableFile(context, compressedFile, uploadId, isVideo = isVideo)
                        else ->
                            PendingUploadQueueStore.copyUriToDurableFile(context, parsedUri, uploadId, isVideo = isVideo)
                    }
                }.getOrNull()
                if (durableFile != null && durableFile.exists()) {
                    PendingUploadCoordinator.enqueue(
                        context = context,
                        item = PendingMediaUpload(
                            id = uploadId,
                            kind = PendingUploadKind.CHAT_MEDIA,
                            localFilePath = durableFile.absolutePath,
                            isVideo = isVideo,
                            cloudinaryFolder = "lyvel_chats",
                            authorId = me.id,
                            authorName = me.username,
                            authorAvatar = me.avatarUrl,
                            authorVerified = me.isVerified,
                            chatId = chatId,
                            otherUserId = activeThread?.otherUser?.id,
                            otherUsername = activeThread?.otherUser?.username,
                            otherFullName = activeThread?.otherUser?.fullName,
                            otherAvatarUrl = activeThread?.otherUser?.avatarUrl,
                            otherVerified = activeThread?.otherUser?.isVerified ?: false,
                            isGroupChat = activeThread?.isGroup ?: false,
                            groupName = activeThread?.groupName,
                            errorMessage = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE
                        )
                    )
                }
                _state.update {
                    it.copy(
                        uploadState = UploadProgressState.Idle,
                        uploadError = MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE
                    )
                }
                return Result.failure(CloudinaryNetworkException(MediaUploadHelper.FRIENDLY_NO_INTERNET_MESSAGE, e))
            }
            val msg = MediaUploadHelper.friendlyUploadErrorMessage(e)
            _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = msg) }
            Result.failure(e)
        } finally {
            runCatching { compressedFile?.delete() }
        }
    }

    suspend fun sendVoiceNoteMessage(
        context: Context,
        chatId: String,
        audioFilePath: String
    ): Result<Unit> {
        val me = _state.value.currentUser
        val thread = _state.value.chatThreads.firstOrNull { it.id == chatId }
        if (thread != null && me.blockedUserIds.contains(thread.otherUser.id)) {
            val msg = "Cannot send message to blocked user."
            _state.update { it.copy(uploadError = msg) }
            return Result.failure(IllegalStateException(msg))
        }
        if (!isCloudAuthenticated()) {
            val msg = "Please sign in to send voice notes."
            _state.update { it.copy(uploadError = msg) }
            return Result.failure(IllegalStateException(msg))
        }
        val audioFile = java.io.File(audioFilePath)
        if (!audioFile.exists() || audioFile.length() <= 0L) {
            val msg = "Voice note recording was empty."
            _state.update { it.copy(uploadError = msg) }
            return Result.failure(IllegalStateException(msg))
        }
        return try {
            _state.update { it.copy(uploadState = UploadProgressState.Uploading(0f), uploadError = null) }
            val result = MediaUploadHelper.uploadAudioToCloudinary(
                context = context,
                localAudioFile = audioFile,
                folder = "lyvel_chats"
            ) { pct ->
                _state.update { it.copy(uploadState = UploadProgressState.Uploading(pct)) }
            }
            _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = null) }
            sendMessage(
                chatId = chatId,
                text = "",
                mediaUrl = result.secureUrl,
                mediaType = "audio",
                cloudinaryPublicId = result.publicId.takeIf { it.isNotBlank() }
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("LyvelRepo", "Voice note upload failed", e)
            val msg = MediaUploadHelper.friendlyUploadErrorMessage(e)
            _state.update { it.copy(uploadState = UploadProgressState.Idle, uploadError = msg) }
            Result.failure(e)
        } finally {
            runCatching { audioFile.delete() }
        }
    }

    fun sendMessage(
        chatId: String,
        text: String,
        mediaUrl: String? = null,
        mediaType: String? = null,
        cloudinaryPublicId: String? = null
    ) {
        val cleanText = text.trim()
        if (cleanText.isBlank() && mediaUrl == null) return
        if (cleanText.length > MAX_MESSAGE_LENGTH) {
            _state.update { it.copy(uploadError = "Message exceeds $MAX_MESSAGE_LENGTH characters.") }
            return
        }
        if (mediaUrl != null && (mediaUrl.startsWith("content://") || mediaUrl.startsWith("file://"))) {
            _state.update { it.copy(uploadError = "Temporary media links cannot be sent. Upload to Cloudinary first.") }
            return
        }
        val me = _state.value.currentUser
        val thread = _state.value.chatThreads.firstOrNull { it.id == chatId }
            ?: _state.value.activeChatThread?.takeIf { it.id == chatId }
        val peerId = thread?.otherUser?.id
            ?: if (chatId.startsWith("dm_")) {
                me.blockedUserIds.firstOrNull { uid ->
                    uid.isNotBlank() && (chatId == "dm_${me.id}_${uid}" || chatId == "dm_${uid}_${me.id}")
                }
            } else null
        val isRecipientBlocked = peerId != null && me.blockedUserIds.contains(peerId)
        if (isRecipientBlocked) {
            _state.update { it.copy(uploadError = "Cannot send message to blocked user.") }
            return
        }

        val nowMs = System.currentTimeMillis()
        synchronized(recentMessageTimestamps) {
            recentMessageTimestamps.removeAll { it < nowMs - RATE_LIMIT_WINDOW_MS }
            if (recentMessageTimestamps.size >= RATE_LIMIT_MAX_MESSAGES) {
                _state.update { it.copy(uploadError = "You're sending messages too fast. Please wait a few seconds.") }
                return
            }
            recentMessageTimestamps.add(nowMs)
        }

        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val useCloud = isCloudAuthenticated() && thread != null && thread.otherUser.id.isNotBlank() && thread.otherUser.id != me.id
        val newMsg = DirectMessage(
            id = msgId,
            chatId = chatId,
            senderId = me.id,
            senderName = me.username,
            text = cleanText,
            mediaUrl = mediaUrl,
            mediaType = mediaType,
            cloudinaryPublicId = cloudinaryPublicId,
            timestamp = nowMs,
            isRead = false,
            isDelivered = !useCloud,
            sendStatus = if (useCloud) MessageSendStatus.SENDING else MessageSendStatus.SENT,
            clientId = msgId
        )

        if (useCloud) {
            synchronized(pendingOutboxByChat) {
                val list = pendingOutboxByChat.getOrPut(chatId) { mutableListOf() }
                list.add(newMsg)
            }
        }

        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: emptyList()
            val updatedMessages = existing.filterNot { it.id == msgId || it.clientId == msgId } + newMsg
            val updatedMap = current.messagesByChatId + (chatId to updatedMessages)
            val preview = when {
                cleanText.isNotBlank() -> cleanText
                mediaType == "video" -> "🎬 Sent a video"
                mediaType == "audio" -> "🎤 Voice message"
                else -> "📷 Shared photo"
            }
            val updatedThreads = current.chatThreads.map { t ->
                if (t.id == chatId) {
                    t.copy(
                        lastMessage = preview,
                        lastTimestamp = nowMs,
                        lastSenderId = me.id
                    )
                } else t
            }.sortedByDescending { it.lastTimestamp }
            val devNotification = if (chatId == "chat_group" && me.isDeveloper && cleanText.isNotBlank()) {
                NotificationItem(
                    id = "notif_dev_${UUID.randomUUID().toString().take(8)}",
                    type = NotificationType.DEVELOPER_UPDATE,
                    actor = UserSummary(
                        id = "lyvel_dev",
                        username = "lyvel_official",
                        fullName = "LYVEL Developer Channel",
                        avatarUrl = "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=400&auto=format&fit=crop&q=80",
                        isVerified = true
                    ),
                    targetChatId = "chat_group",
                    message = "posted in LYVEL Developer Channel: ${cleanText.take(60)}",
                    timestamp = nowMs,
                    isRead = false
                )
            } else null

            current.copy(
                messagesByChatId = updatedMap,
                chatThreads = updatedThreads,
                uploadError = null,
                notifications = if (devNotification != null) listOf(devNotification) + current.notifications else current.notifications
            )
        }

        if (useCloud && thread != null) {
            dispatchMessageToFirestore(thread, newMsg)
        }
    }

    private fun dispatchMessageToFirestore(thread: ChatThread, message: DirectMessage) {
        val ds = firestoreDataSource ?: return
        val me = _state.value.currentUser
        repoScope.launch {
            val isOnline = connectivityObserver?.checkNow() ?: _state.value.connectionStatus.isDeviceOnline
            if (!isOnline) {
                markOutboxMessageFailed(thread.id, message.id, retriable = true, errorMsg = "Offline — message queued to retry.")
                return@launch
            }
            val result = ds.ensureSharedChatAndSendMessage(
                chatId = thread.id,
                messageId = message.id,
                clientId = message.clientId,
                currentUser = me,
                otherUser = thread.otherUser,
                text = message.text,
                mediaUrl = message.mediaUrl,
                mediaType = message.mediaType,
                cloudinaryPublicId = message.cloudinaryPublicId,
                isGroup = thread.isGroup,
                groupName = thread.groupName
            )
            if (result.isSuccess) {
                synchronized(pendingOutboxByChat) {
                    pendingOutboxByChat[thread.id]?.removeAll { it.id == message.id }
                }
                _state.update { current ->
                    val list = current.messagesByChatId[thread.id].orEmpty().map { m ->
                        if (m.id == message.id && m.sendStatus != MessageSendStatus.READ && m.sendStatus != MessageSendStatus.DELIVERED) {
                            m.copy(sendStatus = MessageSendStatus.SENT, isDelivered = true)
                        } else m
                    }
                    current.copy(messagesByChatId = current.messagesByChatId + (thread.id to list))
                }
                if (!thread.isGroup && thread.otherUser.id.isNotBlank() && thread.otherUser.id != me.id) {
                    val notifPreview = when {
                        message.text.isNotBlank() -> "sent you a message: ${message.text.take(60)}"
                        message.mediaType == "audio" -> "sent you a voice message"
                        message.mediaType == "video" -> "sent you a video"
                        !message.mediaUrl.isNullOrBlank() -> "sent you a photo"
                        else -> "sent you a message"
                    }
                    sendNotificationSafe(
                        recipientUserId = thread.otherUser.id,
                        notificationId = "msg_${message.id}",
                        type = NotificationType.MESSAGE,
                        message = notifPreview,
                        targetChatId = thread.id
                    )
                }
            } else {
                val exception = result.exceptionOrNull()
                Log.e(
                    "LyvelRepo",
                    "Failed to send chat message chatId=${thread.id} msgId=${message.id}: ${exception?.message}",
                    exception
                )
                val firestoreEx = generateSequence(exception) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                val rawReason = firestoreEx?.let { "${it.code.name}: ${it.message ?: "Permission denied"}" }
                    ?: exception?.message?.takeIf { it.isNotBlank() }
                    ?: "Unknown Firestore error"
                val isLocallyBlocked = thread.otherUser.id in me.blockedUserIds
                markOutboxMessageFailed(
                    chatId = thread.id,
                    messageId = message.id,
                    retriable = !isLocallyBlocked,
                    errorMsg = "Send failed: $rawReason"
                )
            }
        }
    }

    private fun markOutboxMessageFailed(chatId: String, messageId: String, retriable: Boolean, errorMsg: String) {
        if (!retriable) {
            nonRetriableFailedIds.add(messageId)
            synchronized(pendingOutboxByChat) {
                pendingOutboxByChat[chatId]?.removeAll { it.id == messageId }
            }
        } else {
            synchronized(pendingOutboxByChat) {
                pendingOutboxByChat[chatId] = pendingOutboxByChat[chatId].orEmpty().map { m ->
                    if (m.id == messageId) m.copy(sendStatus = MessageSendStatus.FAILED, isDelivered = false) else m
                }.toMutableList()
            }
        }
        _state.update { current ->
            val list = current.messagesByChatId[chatId].orEmpty().map { m ->
                if (m.id == messageId) m.copy(sendStatus = MessageSendStatus.FAILED, isDelivered = false) else m
            }
            current.copy(
                messagesByChatId = current.messagesByChatId + (chatId to list),
                uploadError = errorMsg
            )
        }
    }

    fun retryMessage(chatId: String, messageId: String) {
        if (nonRetriableFailedIds.contains(messageId)) return
        val thread = _state.value.chatThreads.firstOrNull { it.id == chatId }
            ?: _state.value.activeChatThread?.takeIf { it.id == chatId }
            ?: return
        val targetMsg = _state.value.messagesByChatId[chatId]?.firstOrNull { it.id == messageId } ?: return
        val updated = targetMsg.copy(sendStatus = MessageSendStatus.SENDING)
        synchronized(pendingOutboxByChat) {
            val list = pendingOutboxByChat.getOrPut(chatId) { mutableListOf() }
            list.removeAll { it.id == messageId }
            list.add(updated)
        }
        _state.update { current ->
            val list = current.messagesByChatId[chatId].orEmpty().map { m ->
                if (m.id == messageId) updated else m
            }
            current.copy(messagesByChatId = current.messagesByChatId + (chatId to list), uploadError = null)
        }
        if (isCloudAuthenticated()) {
            dispatchMessageToFirestore(thread, updated)
        }
    }

    fun retryPendingMessages() {
        if (!isCloudAuthenticated()) return
        val snapshot = synchronized(pendingOutboxByChat) {
            pendingOutboxByChat.mapValues { (_, list) -> list.filter { it.id !in nonRetriableFailedIds } }
        }
        snapshot.forEach { (chatId, messages) ->
            val thread = _state.value.chatThreads.firstOrNull { it.id == chatId }
                ?: _state.value.activeChatThread?.takeIf { it.id == chatId }
                ?: return@forEach
            messages.filter { it.sendStatus == MessageSendStatus.FAILED || it.sendStatus == MessageSendStatus.SENDING }
                .forEach { msg -> retryMessage(chatId, msg.id) }
        }
    }

    fun getOrCreateChatWithUser(user: UserSummary): ChatThread {
        val targetChatId = computeDmChatId(user.id)
        val existing = _state.value.chatThreads.firstOrNull {
            it.id == targetChatId || (!it.isGroup && it.otherUser.id == user.id)
        }
        if (existing != null) {
            setActiveChatThread(existing)
            return existing
        }
        val creator = _state.value.creators.firstOrNull { it.id == user.id }
        val newThread = ChatThread(
            id = targetChatId,
            otherUser = user,
            isGroup = false,
            lastMessage = "Started a conversation",
            lastTimestamp = System.currentTimeMillis(),
            unreadCount = 0,
            isOnline = creator?.let { PresenceUtils.isEffectivelyOnline(it.isOnline, it.lastSeenMs) } ?: false,
            otherLastSeenMs = creator?.lastSeenMs ?: 0L
        )
        _state.update { current ->
            current.copy(chatThreads = listOf(newThread) + current.chatThreads)
        }
        setActiveChatThread(newThread)
        return newThread
    }

    fun openChatFromNotification(chatId: String, senderId: String?, senderName: String?) {
        if (chatId.isBlank()) return
        val existing = _state.value.chatThreads.firstOrNull { it.id == chatId }
        val targetThread = existing ?: run {
            val creator = senderId?.let { sid ->
                _state.value.creators.firstOrNull { it.id == sid }
            }
            val resolvedUser = creator?.toSummary() ?: UserSummary(
                id = senderId ?: chatId,
                username = senderName?.ifBlank { "user" } ?: "user",
                fullName = senderName?.ifBlank { "LYVEL User" } ?: "LYVEL User",
                avatarUrl = ""
            )
            val created = ChatThread(
                id = chatId,
                otherUser = resolvedUser,
                isGroup = false,
                lastMessage = "",
                lastTimestamp = System.currentTimeMillis(),
                unreadCount = 0,
                isOnline = creator?.let { PresenceUtils.isEffectivelyOnline(it.isOnline, it.lastSeenMs) } ?: false,
                otherLastSeenMs = creator?.lastSeenMs ?: 0L
            )
            _state.update { current ->
                current.copy(chatThreads = listOf(created) + current.chatThreads.filterNot { it.id == chatId })
            }
            created
        }
        setActiveChatThread(targetThread)
        markChatAsRead(targetThread.id)
    }

    fun markChatAsRead(chatId: String) {
        if (_state.value.ghostModeEnabled) {
            // LYVEL Ghost Mode ON: read locally without sending Seen receipts remotely
            _state.update { current ->
                val updatedThreads = current.chatThreads.map { t ->
                    if (t.id == chatId) t.copy(unreadCount = 0) else t
                }
                val updatedActive = if (current.activeChatThread?.id == chatId) {
                    updatedThreads.firstOrNull { it.id == chatId }
                } else current.activeChatThread
                current.copy(
                    chatThreads = updatedThreads,
                    activeChatThread = updatedActive
                )
            }
            return
        }
        val meId = _state.value.currentUser.id
        val threadTs = _state.value.chatThreads.firstOrNull { it.id == chatId }?.lastTimestamp ?: System.currentTimeMillis()
        locallyReadChatIds.add(chatId)
        lastReadTimestampByChat[chatId] = threadTs
        val updates = mutableMapOf<String, Boolean>()
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: emptyList()
            val updatedMessages = existing.map { msg ->
                if (msg.senderId != meId && msg.senderId != "user_me" && (!msg.readBy.contains(meId) || !msg.isRead)) {
                    locallyReadMessageIds.add(msg.id)
                    updates[msg.id] = true
                    msg.copy(
                        isRead = true,
                        readBy = (msg.readBy + meId).distinct(),
                        sendStatus = MessageSendStatus.READ
                    )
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
        val hasUnreadBadge = _state.value.chatThreads.firstOrNull { it.id == chatId }?.unreadCount ?: 0 > 0
        if (isCloudAuthenticated() && (updates.isNotEmpty() || hasUnreadBadge || threadTs > 0L)) {
            repoScope.launch {
                firestoreDataSource?.updateSharedChatReadState(
                    chatId = chatId,
                    unreadCount = 0L,
                    messageReadUpdates = updates
                )
            }
        }
    }

    fun markChatAsUnread(chatId: String) {
        locallyReadChatIds.remove(chatId)
        lastReadTimestampByChat.remove(chatId)
        val meId = _state.value.currentUser.id
        val updates = mutableMapOf<String, Boolean>()
        var newUnreadCount = 1
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: emptyList()
            val targetIdx = existing.indexOfLast { it.senderId != meId && it.senderId != "user_me" }
                .takeIf { it >= 0 } ?: existing.lastIndex
            val updatedMessages = existing.mapIndexed { idx, msg ->
                if (idx == targetIdx && msg.isRead) {
                    locallyReadMessageIds.remove(msg.id)
                    updates[msg.id] = false
                    msg.copy(isRead = false, readBy = msg.readBy - meId, sendStatus = MessageSendStatus.DELIVERED)
                } else msg
            }
            val unreadIncoming = updatedMessages.count { !it.isRead && it.senderId != meId }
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
                firestoreDataSource?.updateSharedChatReadState(
                    chatId = chatId,
                    unreadCount = newUnreadCount.toLong(),
                    messageReadUpdates = updates
                )
            }
        }
    }

    fun markMessageRead(chatId: String, messageId: String, isRead: Boolean) {
        val meId = _state.value.currentUser.id
        var resultingUnread = 0
        if (isRead) locallyReadMessageIds.add(messageId) else locallyReadMessageIds.remove(messageId)
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: return@update current
            val updatedMessages = existing.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(
                        isRead = isRead,
                        readBy = if (isRead) (msg.readBy + meId).distinct() else (msg.readBy - meId),
                        sendStatus = if (isRead) MessageSendStatus.READ else MessageSendStatus.DELIVERED
                    )
                } else msg
            }
            resultingUnread = updatedMessages.count { !it.isRead && it.senderId != meId && it.senderId != "user_me" }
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
                firestoreDataSource?.updateSharedChatReadState(
                    chatId = chatId,
                    unreadCount = resultingUnread.toLong(),
                    messageReadUpdates = mapOf(messageId to isRead)
                )
            }
        }
    }

    fun markAllChatsRead() {
        if (_state.value.ghostModeEnabled) {
            _state.update { current ->
                current.copy(
                    chatThreads = current.chatThreads.map { it.copy(unreadCount = 0) },
                    activeChatThread = current.activeChatThread?.copy(unreadCount = 0)
                )
            }
            return
        }
        val meId = _state.value.currentUser.id
        _state.value.chatThreads.forEach {
            locallyReadChatIds.add(it.id)
            lastReadTimestampByChat[it.id] = it.lastTimestamp
        }
        val updatesByChat = mutableMapOf<String, Map<String, Boolean>>()
        _state.update { current ->
            val updatedMap = current.messagesByChatId.mapValues { (chatId, messages) ->
                val chatUpdates = mutableMapOf<String, Boolean>()
                val readList = messages.map { msg ->
                    if (msg.senderId != meId && msg.senderId != "user_me" && !msg.isRead) {
                        locallyReadMessageIds.add(msg.id)
                        chatUpdates[msg.id] = true
                        msg.copy(
                            isRead = true,
                            readBy = (msg.readBy + meId).distinct(),
                            sendStatus = MessageSendStatus.READ
                        )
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
                    firestoreDataSource?.updateSharedChatReadState(
                        chatId = thread.id,
                        unreadCount = 0L,
                        messageReadUpdates = updatesByChat[thread.id] ?: emptyMap()
                    )
                }
            }
        }
    }

    fun toggleMuteChat(chatId: String) {
        val meId = _state.value.currentUser.id
        var nowMuted = false
        _state.update { current ->
            val updatedThreads = current.chatThreads.map { t ->
                if (t.id == chatId) {
                    val wasMuted = t.mutedBy.contains(meId)
                    nowMuted = !wasMuted
                    t.copy(mutedBy = if (nowMuted) (t.mutedBy + meId).distinct() else (t.mutedBy - meId))
                } else t
            }
            val updatedActive = current.activeChatThread?.let { active ->
                if (active.id == chatId) updatedThreads.firstOrNull { it.id == chatId } else active
            }
            current.copy(chatThreads = updatedThreads, activeChatThread = updatedActive)
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.toggleSharedChatMute(chatId, nowMuted)
            }
        }
    }

    fun reactToMessage(chatId: String, messageId: String, emoji: String) {
        var resolvedEmoji: String? = null
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: return@update current
            val updated = existing.map { msg ->
                if (msg.id == messageId) {
                    val newEmoji = if (msg.reactionEmoji == emoji) null else emoji
                    resolvedEmoji = newEmoji
                    msg.copy(reactionEmoji = newEmoji)
                } else msg
            }
            current.copy(messagesByChatId = current.messagesByChatId + (chatId to updated))
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.reactToSharedMessage(chatId, messageId, resolvedEmoji)
            }
        }
    }

    fun deleteMessage(chatId: String, messageId: String, forEveryone: Boolean = false) {
        val meId = _state.value.currentUser.id
        val targetMsg = _state.value.messagesByChatId[chatId]?.firstOrNull { it.id == messageId }
        val canDeleteForEveryone = forEveryone && (targetMsg == null || targetMsg.senderId == meId || targetMsg.senderId == "user_me" || _state.value.currentUser.isDeveloper)
        synchronized(pendingOutboxByChat) {
            pendingOutboxByChat[chatId]?.removeAll { it.id == messageId }
        }
        _state.update { current ->
            val existing = current.messagesByChatId[chatId] ?: return@update current
            val updated = if (canDeleteForEveryone) {
                existing.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(
                            text = "This message was deleted",
                            mediaUrl = null,
                            mediaType = null,
                            cloudinaryPublicId = null,
                            deletedForEveryone = true
                        )
                    } else msg
                }
            } else {
                existing.filterNot { it.id == messageId }
            }
            current.copy(messagesByChatId = current.messagesByChatId + (chatId to updated))
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                if (canDeleteForEveryone) {
                    firestoreDataSource?.deleteSharedMessageForEveryone(chatId, messageId)
                } else {
                    firestoreDataSource?.deleteSharedMessageForMe(chatId, messageId)
                }
            }
        }
    }

    fun deleteChatThread(chatId: String) {
        synchronized(pendingOutboxByChat) {
            pendingOutboxByChat.remove(chatId)
        }
        _state.update { current ->
            val updatedThreads = current.chatThreads.filterNot { it.id == chatId }
            val updatedMessages = current.messagesByChatId - chatId
            val updatedActive = if (current.activeChatThread?.id == chatId) null else current.activeChatThread
            current.copy(
                chatThreads = updatedThreads,
                messagesByChatId = updatedMessages,
                activeChatThread = updatedActive
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.hideSharedChatThread(chatId)
            }
        }
    }

    fun blockUser(userId: String) {
        _state.update { current ->
            val blocked = current.currentUser.blockedUserIds + userId
            val updatedUser = current.currentUser.copy(blockedUserIds = blocked)
            val updatedThreads = current.chatThreads.filterNot { it.otherUser.id == userId }
            val updatedActive = if (current.activeChatThread?.otherUser?.id == userId) null else current.activeChatThread
            current.copy(
                currentUser = updatedUser,
                chatThreads = updatedThreads,
                activeChatThread = updatedActive
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.blockUser(userId)
            }
        }
    }

    fun unblockUser(userId: String) {
        _state.update { current ->
            val blocked = current.currentUser.blockedUserIds - userId
            val updatedUser = current.currentUser.copy(blockedUserIds = blocked)
            current.copy(currentUser = updatedUser)
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.unblockUser(userId)
            }
        }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.updateNotificationsEnabled(enabled)
            }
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

    fun startBroadcast(
        title: String,
        description: String = "",
        overlayText: String = "",
        fontPreset: String = "MODERN"
    ) {
        val me = _state.value.currentUser
        val sessionId = "live_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val cleanTitle = title.ifBlank { "Live with ${me.fullName} ✨" }
        val cleanDescription = description.trim()
        val cleanOverlay = overlayText.trim()
        val cleanFont = fontPreset.ifBlank { "MODERN" }
        val newSession = LiveStreamSession(
            id = sessionId,
            host = me.toSummary(),
            title = cleanTitle,
            description = cleanDescription,
            overlayText = cleanOverlay,
            fontPreset = cleanFont,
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
                    title = cleanTitle,
                    description = cleanDescription,
                    overlayText = cleanOverlay,
                    fontPreset = cleanFont
                )
            }
        }
    }

    fun updateBroadcastDetails(
        title: String,
        description: String,
        overlayText: String,
        fontPreset: String
    ) {
        val currentSession = _state.value.activeLiveStream ?: return
        val cleanTitle = title.trim().ifBlank { currentSession.title }
        val cleanDescription = description.trim()
        val cleanOverlay = overlayText.trim()
        val cleanFont = fontPreset.ifBlank { "MODERN" }
        _state.update { current ->
            val updated = current.activeLiveStream?.copy(
                title = cleanTitle,
                description = cleanDescription,
                overlayText = cleanOverlay,
                fontPreset = cleanFont
            )
            current.copy(activeLiveStream = updated)
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.updateLiveSessionDetails(
                    sessionId = currentSession.id,
                    title = cleanTitle,
                    description = cleanDescription,
                    overlayText = cleanOverlay,
                    fontPreset = cleanFont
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

    fun loadProfilePreferences(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx

        val modPrefs = appCtx.getSharedPreferences(PREFS_MODERATION, Context.MODE_PRIVATE)
        val savedSuspUsers = modPrefs.getStringSet("suspended_user_ids", emptySet()).orEmpty()
        val savedSuspPosts = modPrefs.getStringSet("suspended_post_ids", emptySet()).orEmpty()
        synchronized(localSuspendedUserIds) {
            localSuspendedUserIds.addAll(savedSuspUsers)
        }
        synchronized(localSuspendedPostIds) {
            localSuspendedPostIds.addAll(savedSuspPosts)
        }

        _state.update { current ->
            val mergedUsers = current.suspendedUserIds + synchronized(localSuspendedUserIds) { localSuspendedUserIds.toSet() }
            val mergedPosts = current.suspendedPostIds + synchronized(localSuspendedPostIds) { localSuspendedPostIds.toSet() }
            val override = loadLocalProfileOverride(current.currentUser.id, current.currentUser.username)
            val updatedUser = if (override != null && override.updatedAtMs >= current.currentUser.profileUpdatedAtMs) {
                current.currentUser.copy(
                    fullName = override.fullName,
                    bio = override.bio,
                    website = override.website,
                    avatarUrl = override.avatarUrl,
                    profileUpdatedAtMs = override.updatedAtMs
                )
            } else current.currentUser

            current.copy(
                currentUser = updatedUser,
                suspendedUserIds = mergedUsers,
                suspendedPostIds = mergedPosts,
                creators = current.creators.filterNot { it.id in mergedUsers },
                posts = current.posts.filterNot { it.id in mergedPosts || it.authorId in mergedUsers },
                reels = current.reels.filterNot { it.id.removePrefix("reel_") in mergedPosts || it.creatorId in mergedUsers },
                stories = current.stories.filterNot { it.authorId in mergedUsers }
            )
        }
    }

    private fun saveModerationPreferences() {
        val ctx = appContextRef ?: return
        val suspUsers = synchronized(localSuspendedUserIds) { localSuspendedUserIds.toSet() }
        val suspPosts = synchronized(localSuspendedPostIds) { localSuspendedPostIds.toSet() }
        ctx.getSharedPreferences(PREFS_MODERATION, Context.MODE_PRIVATE)
            .edit()
            .putStringSet("suspended_user_ids", suspUsers)
            .putStringSet("suspended_post_ids", suspPosts)
            .commit()
    }

    private fun profileOverrideKeys(uid: String, username: String): List<String> {
        val keys = mutableListOf<String>()
        val cleanUid = uid.trim()
        if (cleanUid.isNotBlank() && cleanUid != "user_me") {
            keys.add("uid:$cleanUid")
        } else if (cleanUid == "user_me") {
            keys.add("uid:user_me")
        }
        val cleanUsername = username.trim().lowercase()
        if (cleanUsername.isNotBlank() && cleanUsername != "lyvel_user") {
            keys.add("uname:$cleanUsername")
        }
        return keys
    }

    private fun saveLocalProfileOverride(uid: String, username: String, override: LocalProfileOverride) {
        val keys = profileOverrideKeys(uid, username)
        if (keys.isEmpty()) return
        keys.forEach { key ->
            inMemoryProfileOverrides[key] = override
        }
        val ctx = appContextRef ?: return
        val json = JSONObject().apply {
            put("fullName", override.fullName)
            put("bio", override.bio)
            put("website", override.website)
            put("avatarUrl", override.avatarUrl)
            put("updatedAtMs", override.updatedAtMs)
            put("pendingCloudSync", override.pendingCloudSync)
        }.toString()
        val editor = ctx.getSharedPreferences(PREFS_PROFILE_OVERRIDES, Context.MODE_PRIVATE).edit()
        keys.forEach { key -> editor.putString(key, json) }
        editor.commit()
    }

    private fun loadLocalProfileOverride(uid: String, username: String): LocalProfileOverride? {
        val keys = profileOverrideKeys(uid, username)
        for (key in keys) {
            inMemoryProfileOverrides[key]?.let { return it }
        }
        val ctx = appContextRef ?: return null
        val prefs = ctx.getSharedPreferences(PREFS_PROFILE_OVERRIDES, Context.MODE_PRIVATE)
        for (key in keys) {
            val raw = prefs.getString(key, null) ?: continue
            val parsed = runCatching {
                val obj = JSONObject(raw)
                LocalProfileOverride(
                    fullName = obj.optString("fullName", ""),
                    bio = obj.optString("bio", ""),
                    website = obj.optString("website", ""),
                    avatarUrl = obj.optString("avatarUrl", ""),
                    updatedAtMs = obj.optLong("updatedAtMs", 0L),
                    pendingCloudSync = obj.optBoolean("pendingCloudSync", false)
                )
            }.getOrNull()
            if (parsed != null) {
                keys.forEach { k -> inMemoryProfileOverrides[k] = parsed }
                return parsed
            }
        }
        return null
    }

    private fun pushProfileOverrideToCloud(userId: String, updatedUser: User, override: LocalProfileOverride) {
        if (!isCloudAuthenticated() || userId.isBlank()) return
        val ds = firestoreDataSource ?: return
        repoScope.launch(NonCancellable) {
            runCatching {
                val authUser = Firebase.auth.currentUser
                if (authUser != null && authUser.uid == userId) {
                    val req = userProfileChangeRequest {
                        displayName = override.fullName
                        if (override.avatarUrl.startsWith("http://") || override.avatarUrl.startsWith("https://")) {
                            photoUri = Uri.parse(override.avatarUrl)
                        }
                    }
                    authUser.updateProfile(req).await()
                }
            }
            val userDocRes = ds.updateUserProfile(
                userId = userId,
                fullName = override.fullName,
                bio = override.bio,
                website = override.website,
                avatarUrl = override.avatarUrl
            )
            val publicRes = ds.upsertPublicProfile(updatedUser)
            if (userDocRes.isSuccess && publicRes.isSuccess) {
                saveLocalProfileOverride(
                    uid = userId,
                    username = updatedUser.username,
                    override = override.copy(pendingCloudSync = false)
                )
            }
        }
    }

    private fun retryPendingProfileSync() {
        val current = _state.value.currentUser
        if (!isCloudAuthenticated() || current.id.isBlank()) return
        val override = loadLocalProfileOverride(current.id, current.username) ?: return
        if (!override.pendingCloudSync) return
        val userToPush = current.copy(
            fullName = override.fullName,
            bio = override.bio,
            website = override.website,
            avatarUrl = override.avatarUrl,
            profileUpdatedAtMs = override.updatedAtMs
        )
        pushProfileOverrideToCloud(current.id, userToPush, override)
    }

    fun updateProfile(fullName: String, bio: String, website: String, avatarUrl: String) {
        val me = _state.value.currentUser
        val cleanName = fullName.trim()
        val cleanBio = bio.trim()
        val cleanWebsite = website.trim()
        val cleanAvatar = avatarUrl.trim()
        if (cleanAvatar.startsWith("content://") || cleanAvatar.startsWith("file://")) {
            _state.update { it.copy(uploadError = "Temporary avatar URI cannot be saved. Upload to Cloudinary first.") }
            return
        }
        val nowMs = System.currentTimeMillis()
        val override = LocalProfileOverride(
            fullName = cleanName,
            bio = cleanBio,
            website = cleanWebsite,
            avatarUrl = cleanAvatar,
            updatedAtMs = nowMs,
            pendingCloudSync = true
        )
        saveLocalProfileOverride(me.id, me.username, override)

        var updatedUserSnapshot: User? = null
        _state.update { current ->
            val updatedMe = current.currentUser.copy(
                fullName = cleanName,
                bio = cleanBio,
                website = cleanWebsite,
                avatarUrl = cleanAvatar,
                profileUpdatedAtMs = nowMs
            )
            updatedUserSnapshot = updatedMe
            val updatedPosts = current.posts.map { p ->
                if (p.authorId == updatedMe.id) {
                    p.copy(
                        authorName = cleanName.ifBlank { updatedMe.username },
                        authorAvatar = cleanAvatar.ifBlank { p.authorAvatar }
                    )
                } else p
            }
            val updatedReels = current.reels.map { r ->
                if (r.creatorId == updatedMe.id) {
                    r.copy(
                        creatorName = cleanName.ifBlank { updatedMe.username },
                        creatorAvatar = cleanAvatar.ifBlank { r.creatorAvatar }
                    )
                } else r
            }
            current.copy(
                currentUser = updatedMe,
                posts = updatedPosts,
                reels = updatedReels,
                creators = current.creators.map { c ->
                    if (c.id == updatedMe.id) {
                        c.copy(
                            fullName = cleanName,
                            bio = cleanBio,
                            website = cleanWebsite,
                            avatarUrl = cleanAvatar,
                            profileUpdatedAtMs = nowMs
                        )
                    } else c
                },
                adminUsersDirectory = current.adminUsersDirectory.map { c ->
                    if (c.id == updatedMe.id) {
                        c.copy(
                            fullName = cleanName,
                            bio = cleanBio,
                            website = cleanWebsite,
                            avatarUrl = cleanAvatar,
                            profileUpdatedAtMs = nowMs
                        )
                    } else c
                },
                selectedPostDetail = current.selectedPostDetail?.let { sel ->
                    updatedPosts.firstOrNull { it.id == sel.id } ?: sel
                },
                selectedPostComments = current.selectedPostComments?.let { sel ->
                    updatedPosts.firstOrNull { it.id == sel.id } ?: sel
                }
            )
        }
        val finalUser = updatedUserSnapshot ?: _state.value.currentUser
        if (isCloudAuthenticated() && finalUser.id.isNotBlank()) {
            pushProfileOverrideToCloud(finalUser.id, finalUser, override)
        }
    }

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
    ) {
        if (fullName.isBlank() && username.isBlank() && avatarUrl.isBlank() && userId.isBlank() && !isDeveloper && !isAdmin) return
        val isDevUser = username.equals("lyveloficialdeveloper", ignoreCase = true)
        val firebaseEmail = runCatching { Firebase.auth.currentUser?.email }.getOrNull()

        _state.update { current ->
            val resolvedUid = userId.ifBlank { current.currentUser.id }
            val resolvedUsername = username.ifBlank { current.currentUser.username }
            val resolvedIsAdmin = isAdmin ||
                (current.currentUser.id == resolvedUid && current.currentUser.isAdmin) ||
                isAdminIdentity(resolvedUsername, firebaseEmail, resolvedUid)
            val savedOverride = loadLocalProfileOverride(resolvedUid, resolvedUsername)
            val sameActiveUserWithLocalEdit = current.currentUser.id == resolvedUid && current.currentUser.profileUpdatedAtMs > 0L

            val defaultBio = when {
                isDevUser && (bio.isBlank() || bio.contains("New on Lyvel", true)) ->
                    "Kenya • On Lyvel - Welcome to LYVEL"
                bio.isNotBlank() ->
                    if (country.isNotBlank() && !bio.contains(country, true)) "$bio\n📍 $country" else bio
                isDevUser -> "Kenya • On Lyvel - Welcome to LYVEL"
                country.isNotBlank() -> "📍 $country • On Lyvel"
                else -> current.currentUser.bio
            }
            val defaultAvatar = avatarUrl.ifBlank {
                if (isDevUser) LyvelDemoSeeder.LYVEL_LOGO_URI else current.currentUser.avatarUrl
            }
            val defaultName = fullName.ifBlank { if (isDevUser) "LYVEL Developer" else current.currentUser.fullName }

            val chosenFullName = when {
                savedOverride != null && (!sameActiveUserWithLocalEdit || savedOverride.updatedAtMs >= current.currentUser.profileUpdatedAtMs) -> savedOverride.fullName
                sameActiveUserWithLocalEdit -> current.currentUser.fullName
                else -> defaultName
            }
            val chosenBio = when {
                savedOverride != null && (!sameActiveUserWithLocalEdit || savedOverride.updatedAtMs >= current.currentUser.profileUpdatedAtMs) -> savedOverride.bio
                sameActiveUserWithLocalEdit -> current.currentUser.bio
                else -> defaultBio
            }
            val chosenWebsite = when {
                savedOverride != null && (!sameActiveUserWithLocalEdit || savedOverride.updatedAtMs >= current.currentUser.profileUpdatedAtMs) -> savedOverride.website
                sameActiveUserWithLocalEdit -> current.currentUser.website
                else -> current.currentUser.website
            }
            val chosenAvatar = when {
                savedOverride != null && (!sameActiveUserWithLocalEdit || savedOverride.updatedAtMs >= current.currentUser.profileUpdatedAtMs) -> savedOverride.avatarUrl
                sameActiveUserWithLocalEdit -> current.currentUser.avatarUrl
                else -> defaultAvatar
            }
            val chosenUpdatedAtMs = when {
                savedOverride != null && (!sameActiveUserWithLocalEdit || savedOverride.updatedAtMs >= current.currentUser.profileUpdatedAtMs) -> savedOverride.updatedAtMs
                sameActiveUserWithLocalEdit -> current.currentUser.profileUpdatedAtMs
                else -> current.currentUser.profileUpdatedAtMs
            }

            val updatedPosts = if (isDevUser) {
                current.posts.map { p ->
                    if (p.authorId == "lyveloficialdeveloper") {
                        p.copy(authorId = resolvedUid, authorAvatar = p.authorAvatar.ifBlank { LyvelDemoSeeder.LYVEL_LOGO_URI })
                    } else p
                }
            } else current.posts
            val resolvedPostList = (if (updatedPosts.isEmpty()) {
                (LyvelDemoSeeder.demoPosts + LyvelSchoolData.schoolPosts).map { p ->
                    if (isDevUser && p.authorId == "lyveloficialdeveloper") p.copy(authorId = resolvedUid) else p
                }
            } else updatedPosts).filterNot {
                it.id in current.suspendedPostIds || it.authorId in current.suspendedUserIds
            }
            val resolvedReels = (if (firestoreDataSource != null && current.reels.isEmpty()) {
                LyvelDemoSeeder.demoReels
            } else current.reels).filterNot {
                it.id.removePrefix("reel_") in current.suspendedPostIds || it.creatorId in current.suspendedUserIds
            }

            val syncedUser = current.currentUser.copy(
                id = resolvedUid,
                fullName = chosenFullName,
                username = resolvedUsername,
                avatarUrl = chosenAvatar,
                bio = chosenBio,
                website = chosenWebsite,
                isVerified = isDevUser || resolvedIsAdmin || current.currentUser.isVerified,
                isDeveloper = isDeveloper || isDevUser || resolvedIsAdmin,
                isAdmin = resolvedIsAdmin,
                isSuspended = resolvedUid in current.suspendedUserIds,
                profileUpdatedAtMs = chosenUpdatedAtMs,
                birthYear = birthYear,
                gender = gender,
                isUnder18 = isUnder18,
                postsCount = resolvedPostList.count { it.authorId == resolvedUid }
            )
            val directory = if (resolvedIsAdmin) {
                (current.adminUsersDirectory + current.creators + syncedUser)
                    .filterNot { it.id == "user_me" && it.username == "lyvel_user" }
                    .filterNot { LyvelDemoSeeder.isForbiddenUser(it) }
                    .distinctBy { it.id }
                    .map { it.copy(isSuspended = it.id in current.suspendedUserIds) }
            } else emptyList()

            current.copy(
                posts = resolvedPostList,
                reels = resolvedReels,
                currentUser = syncedUser,
                adminUsersDirectory = directory,
                totalJoinedUsersCount = if (resolvedIsAdmin) maxOf(current.totalJoinedUsersCount, directory.size) else 0
            )
        }

        val uid = userId.ifBlank { _state.value.currentUser.id }
        if (isCloudAuthenticated() && uid.isNotBlank()) {
            repoScope.launch {
                val ds = firestoreDataSource ?: return@launch
                val currentUsername = _state.value.currentUser.username
                val latestOverride = loadLocalProfileOverride(uid, currentUsername)
                val remoteResult = ds.fetchUserProfileFromServer(uid)
                val remoteUser = remoteResult.getOrNull()

                if (latestOverride != null && latestOverride.pendingCloudSync) {
                    val userToPush = _state.value.currentUser.copy(
                        fullName = latestOverride.fullName,
                        bio = latestOverride.bio,
                        website = latestOverride.website,
                        avatarUrl = latestOverride.avatarUrl,
                        profileUpdatedAtMs = latestOverride.updatedAtMs
                    )
                    pushProfileOverrideToCloud(uid, userToPush, latestOverride)
                } else if (remoteUser != null) {
                    val shouldAdoptServer = latestOverride == null ||
                        remoteUser.profileUpdatedAtMs >= latestOverride.updatedAtMs
                    if (shouldAdoptServer) {
                        var adoptedSnapshot: User? = null
                        _state.update { current ->
                            val resolvedBio = if (isDevUser && (remoteUser.bio.isBlank() || remoteUser.bio.contains("New on Lyvel", true))) {
                                "Kenya • On Lyvel - Welcome to LYVEL"
                            } else {
                                remoteUser.bio.ifBlank { current.currentUser.bio }
                            }
                            val resolvedAv = if (isDevUser && remoteUser.avatarUrl.isBlank()) {
                                LyvelDemoSeeder.LYVEL_LOGO_URI
                            } else {
                                remoteUser.avatarUrl.ifBlank { current.currentUser.avatarUrl }
                            }
                            val resolvedFullName = remoteUser.fullName.ifBlank { current.currentUser.fullName }
                            val resolvedWebsite = remoteUser.website.ifBlank { current.currentUser.website }
                            val effectiveAdmin = current.currentUser.isAdmin || remoteUser.isAdmin ||
                                isAdminIdentity(remoteUser.username.ifBlank { current.currentUser.username }, firebaseEmail, uid)
                            val updatedMe = current.currentUser.copy(
                                username = remoteUser.username.ifBlank { current.currentUser.username },
                                fullName = resolvedFullName,
                                avatarUrl = resolvedAv,
                                bio = resolvedBio,
                                website = resolvedWebsite,
                                isVerified = remoteUser.isVerified || isDevUser || effectiveAdmin,
                                isAdmin = effectiveAdmin,
                                profileUpdatedAtMs = maxOf(remoteUser.profileUpdatedAtMs, current.currentUser.profileUpdatedAtMs)
                            )
                            adoptedSnapshot = updatedMe
                            current.copy(currentUser = updatedMe)
                        }
                        adoptedSnapshot?.let { adopted ->
                            saveLocalProfileOverride(
                                uid = uid,
                                username = adopted.username,
                                override = LocalProfileOverride(
                                    fullName = adopted.fullName,
                                    bio = adopted.bio,
                                    website = adopted.website,
                                    avatarUrl = adopted.avatarUrl,
                                    updatedAtMs = maxOf(adopted.profileUpdatedAtMs, System.currentTimeMillis()),
                                    pendingCloudSync = false
                                )
                            )
                            ds.upsertPublicProfile(adopted)
                        }
                    } else {
                        // Local override is strictly newer than server copy -> sync it up
                        val userToPush = _state.value.currentUser
                        pushProfileOverrideToCloud(uid, userToPush, latestOverride)
                    }
                } else if (remoteResult.isSuccess) {
                    // User profile doc does not exist yet -> create initial public profile
                    ds.upsertPublicProfile(_state.value.currentUser)
                }

                if (isCurrentUserAdmin()) {
                    refreshAdminMetrics()
                    reportsSyncJob?.cancel()
                    reportsSyncJob = repoScope.launch {
                        ds.observeReports(isAdmin = true)
                            .catch { e -> Log.w("LyvelRepo", "Admin reports sync error: ${e.message}") }
                            .collect { remoteReports ->
                                _state.update { current ->
                                    val remoteIds = remoteReports.map { it.id }.toSet()
                                    val localUnsynced = current.reports.filterNot { it.id in remoteIds }
                                    current.copy(reports = (remoteReports + localUnsynced).sortedByDescending { it.timestamp })
                                }
                            }
                    }
                }
            }
        }
    }

    // --- Admin Dashboard Operations ---

    fun refreshAdminMetrics() {
        if (!isCurrentUserAdmin()) return
        _state.update { current ->
            val mergedSusp = current.suspendedUserIds + synchronized(localSuspendedUserIds) { localSuspendedUserIds.toSet() }
            val merged = (current.adminUsersDirectory + current.creators + current.currentUser)
                .filterNot { it.id == "user_me" && it.username == "lyvel_user" }
                .filterNot { LyvelDemoSeeder.isForbiddenUser(it) }
                .distinctBy { it.id }
                .groupBy { it.username.lowercase().ifBlank { it.id.lowercase() } }
                .values
                .map { group ->
                    group.firstOrNull { it.id != "aleckamani" && it.id != "lyveloficialdeveloper" && it.id != "juniorevyl" }
                        ?: group.first()
                }
                .map { it.copy(isSuspended = it.id in mergedSusp) }
            current.copy(
                adminUsersDirectory = merged,
                totalJoinedUsersCount = maxOf(current.totalJoinedUsersCount, merged.size)
            )
        }
        val ds = firestoreDataSource ?: return
        if (!isCloudAuthenticated()) return
        repoScope.launch {
            val summary = ds.fetchAdminUsersSummary().getOrNull() ?: return@launch
            _state.update { current ->
                val mergedSusp = current.suspendedUserIds + synchronized(localSuspendedUserIds) { localSuspendedUserIds.toSet() }
                val combined = (summary.users + current.adminUsersDirectory + current.creators + current.currentUser)
                    .filterNot { it.id == "user_me" && it.username == "lyvel_user" }
                    .filterNot { LyvelDemoSeeder.isForbiddenUser(it) }
                    .distinctBy { it.id }
                    .groupBy { it.username.lowercase().ifBlank { it.id.lowercase() } }
                    .values
                    .map { group ->
                        group.firstOrNull { it.id != "aleckamani" && it.id != "lyveloficialdeveloper" && it.id != "juniorevyl" }
                            ?: group.first()
                    }
                    .map { it.copy(isSuspended = it.id in mergedSusp) }
                current.copy(
                    adminUsersDirectory = combined,
                    totalJoinedUsersCount = maxOf(summary.totalJoinedCount, combined.size)
                )
            }
        }
    }

    fun resolveReport(reportId: String) {
        if (!isCurrentUserAdmin()) return
        val targetReport = _state.value.reports.firstOrNull { it.id == reportId }
        _state.update { current ->
            current.copy(
                reports = current.reports.map {
                    if (it.id == reportId) it.copy(status = ReportStatus.RESOLVED) else it
                }
            )
        }
        if (targetReport?.entityType == "POST") {
            suspendPost(targetReport.entityId)
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.updateReportStatus(reportId, ReportStatus.RESOLVED)
            }
        }
    }

    fun dismissReport(reportId: String) {
        if (!isCurrentUserAdmin()) return
        _state.update { current ->
            current.copy(
                reports = current.reports.map {
                    if (it.id == reportId) it.copy(status = ReportStatus.DISMISSED) else it
                }
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.updateReportStatus(reportId, ReportStatus.DISMISSED)
            }
        }
    }

    fun suspendUser(userId: String) {
        if (!isCurrentUserAdmin()) return
        val me = _state.value.currentUser
        if (userId.isBlank() || userId == me.id || isAdminIdentity(userId, null, userId)) return

        val targetUser = _state.value.adminUsersDirectory.firstOrNull { it.id == userId }
            ?: _state.value.creators.firstOrNull { it.id == userId }
        synchronized(localSuspendedUserIds) {
            localSuspendedUserIds.add(userId)
        }
        saveModerationPreferences()

        val affectedReports = _state.value.reports.filter {
            it.status == ReportStatus.PENDING && (it.targetUserId == userId || it.reportedByUserId == userId || it.entityId == userId)
        }
        _state.update { current ->
            val updatedSuspended = current.suspendedUserIds + userId
            current.copy(
                suspendedUserIds = updatedSuspended,
                creators = current.creators.filterNot { it.id == userId },
                posts = current.posts.filterNot { it.authorId == userId },
                reels = current.reels.filterNot { it.creatorId == userId },
                stories = current.stories.filterNot { it.authorId == userId },
                chatThreads = current.chatThreads.filterNot { it.otherUser.id == userId },
                activeChatThread = current.activeChatThread?.takeUnless { it.otherUser.id == userId },
                viewingUserProfile = current.viewingUserProfile?.takeUnless { it.id == userId },
                adminUsersDirectory = current.adminUsersDirectory.map { u ->
                    if (u.id == userId) u.copy(isSuspended = true) else u
                },
                reports = current.reports.map {
                    if (it.targetUserId == userId || it.reportedByUserId == userId || it.entityId == userId) {
                        it.copy(status = ReportStatus.RESOLVED)
                    } else it
                }
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.setUserSuspended(
                    userId = userId,
                    username = targetUser?.username.orEmpty(),
                    fullName = targetUser?.fullName.orEmpty(),
                    suspended = true
                )
                affectedReports.forEach { rep ->
                    firestoreDataSource?.updateReportStatus(rep.id, ReportStatus.RESOLVED)
                }
            }
        }
    }

    fun unsuspendUser(userId: String) {
        if (!isCurrentUserAdmin() || userId.isBlank()) return
        val targetUser = _state.value.adminUsersDirectory.firstOrNull { it.id == userId }
            ?: LyvelDemoSeeder.initialCreators.firstOrNull { it.id == userId }
        synchronized(localSuspendedUserIds) {
            localSuspendedUserIds.remove(userId)
        }
        saveModerationPreferences()

        _state.update { current ->
            val updatedSuspended = current.suspendedUserIds - userId
            val restoredUser = targetUser?.copy(isSuspended = false)
            val updatedCreators = if (restoredUser != null && current.creators.none { it.id == userId }) {
                current.creators + restoredUser
            } else {
                current.creators
            }
            current.copy(
                suspendedUserIds = updatedSuspended,
                creators = updatedCreators,
                adminUsersDirectory = current.adminUsersDirectory.map { u ->
                    if (u.id == userId) u.copy(isSuspended = false) else u
                }
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.setUserSuspended(
                    userId = userId,
                    username = targetUser?.username.orEmpty(),
                    fullName = targetUser?.fullName.orEmpty(),
                    suspended = false
                )
                refreshFromServer()
            }
        }
    }

    fun suspendPost(postId: String) {
        if (!isCurrentUserAdmin() || postId.isBlank()) return
        val targetPost = _state.value.posts.firstOrNull { it.id == postId }
        synchronized(localSuspendedPostIds) {
            localSuspendedPostIds.add(postId)
        }
        saveModerationPreferences()

        val affectedReports = _state.value.reports.filter {
            it.status == ReportStatus.PENDING && it.entityType == "POST" && it.entityId == postId
        }
        _state.update { current ->
            val remaining = current.posts.filterNot { it.id == postId }
            current.copy(
                suspendedPostIds = current.suspendedPostIds + postId,
                posts = remaining,
                reels = current.reels.filterNot { it.id == "reel_$postId" },
                selectedPostComments = current.selectedPostComments?.takeUnless { it.id == postId },
                selectedPostDetail = current.selectedPostDetail?.takeUnless { it.id == postId },
                currentUser = current.currentUser.copy(
                    postsCount = remaining.count { it.authorId == current.currentUser.id }
                ),
                reports = current.reports.map {
                    if (it.entityType == "POST" && it.entityId == postId) {
                        it.copy(status = ReportStatus.RESOLVED)
                    } else it
                }
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.setPostSuspended(
                    postId = postId,
                    authorId = targetPost?.authorId.orEmpty(),
                    preview = targetPost?.caption.orEmpty(),
                    suspended = true
                )
                affectedReports.forEach { rep ->
                    firestoreDataSource?.updateReportStatus(rep.id, ReportStatus.RESOLVED)
                }
            }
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

    fun setSelectedReelComments(reel: Reel?) {
        _state.update { it.copy(selectedReelComments = reel) }
        if (reel != null && reel.id.startsWith("reel_")) {
            observePostComments(reel.id.removePrefix("reel_"))
        } else if (reel == null) {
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
        activeChatPresenceJob?.cancel()
        if (thread != null) {
            observeMessagesForActiveChat(thread.id)
            if (!thread.isGroup && thread.otherUser.id.isNotBlank() && isCloudAuthenticated()) {
                val otherId = thread.otherUser.id
                activeChatPresenceJob = repoScope.launch {
                    val ds = firestoreDataSource ?: return@launch
                    ds.observeUserPresence(otherId).collect { (isOnline, lastSeenMs) ->
                        val now = System.currentTimeMillis()
                        val effective = PresenceUtils.isEffectivelyOnline(isOnline, lastSeenMs, now)
                        _state.update { current ->
                            val updatedActive = current.activeChatThread?.takeIf { it.otherUser.id == otherId }?.copy(
                                isOnline = effective,
                                otherLastSeenMs = lastSeenMs
                            ) ?: current.activeChatThread
                            val updatedThreads = current.chatThreads.map { t ->
                                if (t.otherUser.id == otherId) {
                                    t.copy(isOnline = effective, otherLastSeenMs = lastSeenMs)
                                } else t
                            }
                            current.copy(
                                activeChatThread = updatedActive,
                                chatThreads = updatedThreads
                            )
                        }
                    }
                }
            }
        } else {
            chatMessagesJob?.cancel()
        }
    }

    fun setViewingUserProfile(user: User?) {
        val hydrated = user?.let { target ->
            val isFollowed = followedUserIds.contains(target.id) || target.isFollowing
            val postCount = _state.value.posts.count { it.authorId == target.id }
            target.copy(
                isFollowing = isFollowed,
                postsCount = maxOf(target.postsCount, postCount)
            )
        }
        _state.update { it.copy(viewingUserProfile = hydrated) }
        activeProfilePresenceJob?.cancel()
        if (hydrated != null && isCloudAuthenticated() && hydrated.id.isNotBlank()) {
            val targetId = hydrated.id
            activeProfilePresenceJob = repoScope.launch {
                val ds = firestoreDataSource ?: return@launch
                ds.observeUserPresence(targetId).collect { (isOnline, lastSeenMs) ->
                    val now = System.currentTimeMillis()
                    val effective = PresenceUtils.isEffectivelyOnline(isOnline, lastSeenMs, now)
                    _state.update { current ->
                        val updatedViewing = current.viewingUserProfile?.takeIf { it.id == targetId }?.copy(
                            isOnline = effective,
                            lastSeenMs = lastSeenMs
                        ) ?: current.viewingUserProfile
                        current.copy(viewingUserProfile = updatedViewing)
                    }
                }
            }
            repoScope.launch {
                val stats = firestoreDataSource?.fetchUserFollowStats(hydrated.id)?.getOrNull() ?: return@launch
                if (stats.isFollowing) {
                    followedUserIds.add(hydrated.id)
                } else {
                    followedUserIds.remove(hydrated.id)
                }
                _state.update { current ->
                    val updatedCreators = current.creators.map { creator ->
                        if (creator.id == hydrated.id) {
                            creator.copy(
                                isFollowing = stats.isFollowing,
                                followersCount = stats.followersCount,
                                followingCount = stats.followingCount
                            )
                        } else creator
                    }
                    val updatedViewing = current.viewingUserProfile?.let { viewed ->
                        if (viewed.id == hydrated.id) {
                            viewed.copy(
                                isFollowing = stats.isFollowing,
                                followersCount = stats.followersCount,
                                followingCount = stats.followingCount
                            )
                        } else viewed
                    }
                    current.copy(creators = updatedCreators, viewingUserProfile = updatedViewing)
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun setSearchCategory(category: String) {
        _state.update { it.copy(searchCategory = category) }
    }

    fun setHomeFeedMode(mode: HomeFeedMode) {
        _state.update { it.copy(homeFeedMode = mode) }
    }

    fun setLearnTopic(topic: LearnTopic) {
        _state.update { it.copy(selectedLearnTopic = topic) }
    }

    fun setLearnSubTab(subTab: LearnSubTab) {
        _state.update { it.copy(learnSubTab = subTab) }
    }

    fun toggleLessonCompleted(lessonId: String) {
        _state.update { current ->
            val updated = if (current.completedLessonIds.contains(lessonId)) {
                current.completedLessonIds - lessonId
            } else {
                current.completedLessonIds + lessonId
            }
            current.copy(completedLessonIds = updated)
        }
    }

    fun recordQuizScore(quizId: String, score: Int, total: Int) {
        _state.update { current ->
            val prev = current.quizBestScores[quizId]
            val best = if (prev == null || score >= prev.first) score to total else prev
            current.copy(quizBestScores = current.quizBestScores + (quizId to best))
        }
    }

    fun toggleJoinStudyGroup(groupId: String) {
        val currentSnapshot = _state.value
        val targetGroup = currentSnapshot.studyGroups.firstOrNull { it.id == groupId } ?: return
        val uid = currentSnapshot.currentUser.id.ifBlank { "user_me" }
        val join = !(targetGroup.isJoined || targetGroup.memberIds.contains(uid))
        _state.update { current ->
            val updatedGroups = current.studyGroups.map { group ->
                if (group.id == groupId) {
                    val updatedMembers = if (join) (group.memberIds + uid).distinct() else group.memberIds.filterNot { it == uid }
                    val updatedCount = if (join) {
                        maxOf(group.membersCount + 1, updatedMembers.size)
                    } else {
                        (group.membersCount - 1).coerceAtLeast(updatedMembers.size).coerceAtLeast(0)
                    }
                    group.copy(
                        memberIds = updatedMembers,
                        membersCount = updatedCount,
                        isJoined = join
                    )
                } else group
            }
            current.copy(
                studyGroups = updatedGroups,
                activeStudyGroup = current.activeStudyGroup?.let { active ->
                    if (active.id == groupId) updatedGroups.firstOrNull { it.id == groupId } ?: active else active
                }
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.toggleJoinStudyGroup(targetGroup, join)
            }
        }
    }

    fun createStudyGroup(
        name: String,
        schoolName: String,
        subjectKey: String,
        level: String,
        description: String
    ): StudyGroup? {
        val cleanName = name.trim()
        val cleanSchool = schoolName.trim().ifBlank { "Kenyan High Schools" }
        if (cleanName.isBlank()) return null
        val validSubject = subjectKey.trim().lowercase().takeIf { it in allowedLearnCategories } ?: "kcse"
        val me = _state.value.currentUser
        val uid = me.id.ifBlank { "user_me" }
        val groupId = "sg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val nowMs = System.currentTimeMillis()
        val welcomeText = "Welcome to $cleanName ($cleanSchool)! Share notes, past paper questions, and study tips here."
        val newGroup = StudyGroup(
            id = groupId,
            name = cleanName,
            schoolName = cleanSchool,
            subjectKey = validSubject,
            subjectLabel = LyvelSchoolData.subjectLabelForKey(validSubject),
            level = level.trim().ifBlank { "KCSE / High School" },
            description = description.trim().ifBlank { "Study group for $cleanSchool • ${LyvelSchoolData.subjectLabelForKey(validSubject)}" },
            memberIds = listOf(uid),
            membersCount = 1,
            lastMessage = welcomeText,
            lastTimestamp = nowMs,
            isJoined = true
        )
        val welcomeMsg = StudyGroupMessage(
            id = "sgm_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            groupId = groupId,
            senderId = uid,
            senderName = me.username.ifBlank { "lyvel_student" },
            senderAvatar = me.avatarUrl,
            text = welcomeText,
            timestamp = nowMs
        )
        _state.update { current ->
            current.copy(
                studyGroups = listOf(newGroup) + current.studyGroups,
                studyGroupMessagesByGroupId = current.studyGroupMessagesByGroupId + (groupId to listOf(welcomeMsg))
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.createStudyGroup(newGroup)
                firestoreDataSource?.sendStudyGroupMessage(
                    group = newGroup,
                    messageId = welcomeMsg.id,
                    senderName = welcomeMsg.senderName,
                    senderAvatar = welcomeMsg.senderAvatar,
                    text = welcomeMsg.text
                )
            }
        }
        return newGroup
    }

    fun openStudyGroup(group: StudyGroup?) {
        studyGroupMessagesJob?.cancel()
        _state.update { it.copy(activeStudyGroup = group) }
        val ds = firestoreDataSource
        if (group != null && ds != null && isCloudAuthenticated()) {
            studyGroupMessagesJob = repoScope.launch {
                ds.observeStudyGroupMessages(group.id)
                    .catch { e -> Log.w("LyvelRepo", "Study group messages sync error: ${e.message}") }
                    .collect { remoteMsgs ->
                        _state.update { current ->
                            val seeded = LyvelSchoolData.initialMessagesByGroup[group.id].orEmpty()
                            val existing = current.studyGroupMessagesByGroupId[group.id].orEmpty()
                            val remoteIds = remoteMsgs.map { it.id }.toSet()
                            val merged = (seeded.filter { it.id !in remoteIds } +
                                existing.filter { it.id !in remoteIds && it !in seeded } +
                                remoteMsgs)
                                .distinctBy { it.id }
                                .sortedBy { it.timestamp }
                            current.copy(
                                studyGroupMessagesByGroupId = current.studyGroupMessagesByGroupId + (group.id to merged)
                            )
                        }
                    }
            }
        }
    }

    fun sendStudyGroupMessage(groupId: String, text: String) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        val currentSnapshot = _state.value
        val group = currentSnapshot.studyGroups.firstOrNull { it.id == groupId } ?: return
        val me = currentSnapshot.currentUser
        val uid = me.id.ifBlank { "user_me" }
        val nowMs = System.currentTimeMillis()
        val msg = StudyGroupMessage(
            id = "sgm_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            groupId = groupId,
            senderId = uid,
            senderName = me.username.ifBlank { me.fullName.ifBlank { "lyvel_student" } },
            senderAvatar = me.avatarUrl,
            text = cleanText,
            timestamp = nowMs
        )
        _state.update { current ->
            val existingMsgs = current.studyGroupMessagesByGroupId[groupId].orEmpty()
            val updatedGroups = current.studyGroups.map { g ->
                if (g.id == groupId) {
                    val alreadyJoined = g.isJoined || g.memberIds.contains(uid)
                    val updatedMembers = if (alreadyJoined) g.memberIds else (g.memberIds + uid).distinct()
                    g.copy(
                        isJoined = true,
                        memberIds = updatedMembers,
                        membersCount = if (alreadyJoined) g.membersCount else maxOf(g.membersCount + 1, updatedMembers.size),
                        lastMessage = cleanText,
                        lastTimestamp = nowMs
                    )
                } else g
            }.sortedByDescending { it.lastTimestamp }
            current.copy(
                studyGroups = updatedGroups,
                activeStudyGroup = current.activeStudyGroup?.let { active ->
                    if (active.id == groupId) updatedGroups.firstOrNull { it.id == groupId } ?: active else active
                },
                studyGroupMessagesByGroupId = current.studyGroupMessagesByGroupId + (groupId to (existingMsgs + msg))
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.sendStudyGroupMessage(
                    group = group,
                    messageId = msg.id,
                    senderName = msg.senderName,
                    senderAvatar = msg.senderAvatar,
                    text = cleanText
                )
            }
        }
    }

    fun isSafeForCurrentUser(post: Post): Boolean {
        if (!_state.value.currentUser.isUnder18) return true
        if (post.isAgeRestricted) return false
        val restrictedTags = setOf("18+", "nsfw", "adult", "explicit", "nightlife", "alcohol")
        return post.hashtags.none { it.trim().removePrefix("#").lowercase() in restrictedTags }
    }

    fun isSafeForCurrentUser(reel: Reel): Boolean {
        if (!_state.value.currentUser.isUnder18) return true
        if (reel.isAgeRestricted) return false
        val restrictedTags = setOf("18+", "nsfw", "adult", "explicit", "nightlife", "alcohol")
        return reel.hashtags.none { it.trim().removePrefix("#").lowercase() in restrictedTags }
    }

    fun loadFollowList(targetUserId: String, showFollowers: Boolean) {
        followListJob?.cancel()
        _state.update { it.copy(isFollowListLoading = true, followListUsers = emptyList()) }
        val currentSnapshot = _state.value
        val ds = firestoreDataSource
        if (ds == null || !isCloudAuthenticated()) {
            val fallbackUsers = if (showFollowers) {
                currentSnapshot.creators.filter { it.id in currentSnapshot.myFollowerIds }
            } else {
                currentSnapshot.creators.filter { it.isFollowing }
            }
            _state.update { it.copy(followListUsers = fallbackUsers, isFollowListLoading = false) }
            return
        }
        followListJob = repoScope.launch {
            try {
                val idsRes = if (showFollowers) {
                    ds.fetchFollowerUserIds(targetUserId)
                } else {
                    ds.fetchFollowingUserIds(targetUserId)
                }
                val ids = idsRes.getOrDefault(emptyList())
                if (ids.isEmpty()) {
                    _state.update { it.copy(followListUsers = emptyList(), isFollowListLoading = false) }
                    return@launch
                }
                val fetched = ds.fetchPublicProfilesByIds(ids).getOrDefault(emptyList())
                val fetchedById = fetched.associateBy { it.id }
                val latestState = _state.value
                val creatorsById = latestState.creators.associateBy { it.id }
                val postsByAuthor = latestState.posts.associateBy { it.authorId }
                val resolvedUsers = ids.map { uid ->
                    val base = when {
                        uid == latestState.currentUser.id -> latestState.currentUser
                        fetchedById[uid] != null -> fetchedById[uid]!!
                        creatorsById[uid] != null -> creatorsById[uid]!!
                        postsByAuthor[uid] != null -> {
                            val p = postsByAuthor[uid]!!
                            User(
                                id = p.authorId,
                                username = p.authorName,
                                fullName = p.authorName,
                                avatarUrl = p.authorAvatar,
                                bio = "",
                                website = "",
                                followersCount = 0,
                                followingCount = 0,
                                postsCount = latestState.posts.count { it.authorId == uid },
                                isVerified = p.isAuthorVerified
                            )
                        }
                        else -> User(
                            id = uid,
                            username = "user_${uid.take(6)}",
                            fullName = "LYVEL User",
                            avatarUrl = "",
                            bio = "",
                            website = "",
                            followersCount = 0,
                            followingCount = 0,
                            postsCount = 0
                        )
                    }
                    base.copy(isFollowing = followedUserIds.contains(uid))
                }
                _state.update { it.copy(followListUsers = resolvedUsers, isFollowListLoading = false) }
            } catch (_: Exception) {
                _state.update { it.copy(isFollowListLoading = false) }
            }
        }
    }

    suspend fun loadUserProfileById(userId: String): User? {
        if (userId.isBlank()) return null
        val snapshot = _state.value
        if (userId == snapshot.currentUser.id) return snapshot.currentUser
        val existing = snapshot.creators.firstOrNull { it.id == userId }
        if (existing != null) return existing
        val ds = firestoreDataSource
        val remote = if (ds != null && isCloudAuthenticated()) {
            ds.fetchPublicProfileById(userId).getOrNull()
        } else null
        val fallbackFromPost = snapshot.posts.firstOrNull { it.authorId == userId }?.let { p ->
            User(
                id = p.authorId,
                username = p.authorName,
                fullName = p.authorName,
                avatarUrl = p.authorAvatar,
                bio = "",
                website = "",
                followersCount = 0,
                followingCount = 0,
                postsCount = snapshot.posts.count { it.authorId == userId },
                isVerified = p.isAuthorVerified,
                isFollowing = followedUserIds.contains(userId)
            )
        }
        val resolved = remote ?: fallbackFromPost
        if (resolved != null) {
            val hydrated = resolved.copy(isFollowing = followedUserIds.contains(resolved.id) || resolved.isFollowing)
            _state.update { current ->
                if (current.creators.any { it.id == hydrated.id }) current
                else current.copy(creators = current.creators + hydrated)
            }
            return hydrated
        }
        return null
    }

    fun markNotificationAsRead(id: String) {
        _state.update { current ->
            current.copy(
                notifications = current.notifications.map {
                    if (it.id == id) it.copy(isRead = true) else it
                }
            )
        }
        if (isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.markNotificationsRead(listOf(id))
            }
        }
    }

    fun markAllNotificationsRead() {
        val unreadIds = _state.value.notifications.filter { !it.isRead }.map { it.id }
        _state.update { current ->
            current.copy(notifications = current.notifications.map { it.copy(isRead = true) })
        }
        if (unreadIds.isNotEmpty() && isCloudAuthenticated()) {
            repoScope.launch {
                firestoreDataSource?.markNotificationsRead(unreadIds)
            }
        }
    }
}
