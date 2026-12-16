package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiStudyViewModel
import com.example.ai.AiStudyViewModelFactory
import com.example.data.FirestoreSocialDataSource
import com.example.data.LyvelFirestoreProvider
import com.example.data.LyvelSocialRepository
import com.example.network.NetworkConnectivityObserver
import com.example.notifications.ActiveChatTracker
import com.example.notifications.LyvelNotificationHelper
import com.example.ui.auth.*
import com.example.ui.screens.*
import com.example.ui.theme.AppearanceCustomizationSheet
import com.example.ui.theme.LyvelAppearanceController
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.LyvelTheme
import com.example.ui.viewmodel.LyvelViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow

import kotlinx.coroutines.launch

enum class MainTab(val title: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("Explore", Icons.Filled.Search, Icons.Outlined.Search),
    SHORT_VIDEOS("Short Videos", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    MESSAGES("Messages", Icons.Filled.Chat, Icons.Outlined.Chat),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

data class NotificationNavTarget(
    val chatId: String? = null,
    val postId: String? = null,
    val userId: String? = null,
    val senderId: String? = null,
    val senderName: String? = null,
    val type: String? = null
)

class MainActivity : ComponentActivity() {
    private val pendingNotificationTarget = MutableStateFlow<NotificationNavTarget?>(null)

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val chatId = intent.getStringExtra(LyvelNotificationHelper.EXTRA_OPEN_CHAT_ID)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val postId = intent.getStringExtra(LyvelNotificationHelper.EXTRA_OPEN_POST_ID)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val userId = intent.getStringExtra(LyvelNotificationHelper.EXTRA_OPEN_USER_ID)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val senderId = intent.getStringExtra(LyvelNotificationHelper.EXTRA_CHAT_SENDER_ID)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val senderName = intent.getStringExtra(LyvelNotificationHelper.EXTRA_CHAT_SENDER_NAME)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val type = intent.getStringExtra(LyvelNotificationHelper.EXTRA_NOTIFICATION_TYPE)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        if (chatId == null && postId == null && userId == null && senderId == null) return
        pendingNotificationTarget.value = NotificationNavTarget(
            chatId = chatId,
            postId = postId,
            userId = userId,
            senderId = senderId,
            senderName = senderName,
            type = type
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
        handleNotificationIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        // Defensive Firebase initialization
        runCatching {
            if (com.google.firebase.FirebaseApp.getApps(this).isNotEmpty()) {
                LyvelFirestoreProvider.getOnlineDatabase(applicationContext)
            }
        }
        handleNotificationIntent(intent)

        setContent {
            var showSplash by remember { mutableStateOf(true) }
            val authViewModel: AuthViewModel = viewModel()
            val authState by authViewModel.authState.collectAsState()
            val context = LocalContext.current
            val appContext = context.applicationContext
            val connectivityObserver = remember(appContext) { NetworkConnectivityObserver(appContext) }
            DisposableEffect(connectivityObserver) {
                onDispose { connectivityObserver.stop() }
            }
            val appearanceController = remember { LyvelAppearanceController(appContext) }
            val isDarkTheme = appearanceController.config.backgroundPreset.isDark
            val isOnline by connectivityObserver.isOnline.collectAsState()

            LyvelTheme(darkTheme = isDarkTheme, appearanceController = appearanceController) {
                if (showSplash) {
                    SplashScreen(
                        isOnline = isOnline,
                        onRetryConnection = { connectivityObserver.checkNow() },
                        onSplashFinished = { showSplash = false }
                    )
                } else {
                    when (val state = authState) {
                        is AuthScreenState.Welcome -> {
                            WelcomeAuthScreen(
                                onCreateAccount = { authViewModel.navigateTo(AuthScreenState.SignUp) },
                                onLogin = { authViewModel.navigateTo(AuthScreenState.Login) },
                                viewModel = authViewModel
                            )
                        }
                        is AuthScreenState.Login -> {
                            AuthScreen(
                                initialTab = AuthTab.LOGIN,
                                viewModel = authViewModel,
                                onLoginSuccess = { authViewModel.navigateTo(AuthScreenState.Authenticated) },
                                onForgotPassword = { authViewModel.navigateTo(AuthScreenState.ForgotPassword) },
                                onBack = { authViewModel.navigateTo(AuthScreenState.Welcome) }
                            )
                        }
                        is AuthScreenState.SignUp -> {
                            AuthScreen(
                                initialTab = AuthTab.SIGN_UP,
                                viewModel = authViewModel,
                                onLoginSuccess = { authViewModel.navigateTo(AuthScreenState.Authenticated) },
                                onForgotPassword = { authViewModel.navigateTo(AuthScreenState.ForgotPassword) },
                                onBack = { authViewModel.navigateTo(AuthScreenState.Welcome) }
                            )
                        }
                        is AuthScreenState.VerifyEmail -> {
                            EmailVerificationScreen(
                                email = state.email,
                                onVerified = { authViewModel.navigateTo(AuthScreenState.Authenticated) },
                                onBack = { authViewModel.navigateTo(AuthScreenState.Login) },
                                viewModel = authViewModel
                            )
                        }
                        is AuthScreenState.ForgotPassword -> {
                            ForgotPasswordScreen(
                                onBack = { authViewModel.navigateTo(AuthScreenState.Login) },
                                viewModel = authViewModel
                            )
                        }
                        is AuthScreenState.Authenticated -> {
                            val profile = remember(authState) { authViewModel.getAuthenticatedProfile() }
                            val firebaseUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                            key(profile.key) {
                                val lyvelViewModel: LyvelViewModel = viewModel(
                                    key = profile.key,
                                    factory = viewModelFactory {
                                        initializer {
                                            LyvelViewModel(
                                                LyvelSocialRepository(
                                                    firestoreDataSource = runCatching { FirestoreSocialDataSource(appContext) }.getOrNull(),
                                                    connectivityObserver = connectivityObserver
                                                )
                                            )
                                        }
                                    }
                                )
                                val coroutineScope = rememberCoroutineScope()
                                val lifecycleOwner = LocalLifecycleOwner.current
                                val notifPermissionLauncher = rememberLauncherForActivityResult(
                                    contract = ActivityResultContracts.RequestPermission()
                                ) { granted ->
                                    if (granted) {
                                        LyvelNotificationHelper.setPushNotificationsEnabledInPrefs(appContext, true)
                                        LyvelNotificationHelper.createNotificationChannel(appContext)
                                        lyvelViewModel.updateNotificationsEnabled(true)
                                        coroutineScope.launch {
                                            LyvelNotificationHelper.syncCurrentFcmToken(appContext)
                                        }
                                    }
                                }

                                DisposableEffect(lifecycleOwner, firebaseUid) {
                                    val observer = LifecycleEventObserver { _, event ->
                                        if (firebaseUid == null) return@LifecycleEventObserver
                                        when (event) {
                                            Lifecycle.Event.ON_START -> {
                                                lyvelViewModel.setPresenceOnline(true)
                                                coroutineScope.launch {
                                                    LyvelNotificationHelper.syncCurrentFcmToken(appContext)
                                                }
                                            }
                                            Lifecycle.Event.ON_STOP -> {
                                                lyvelViewModel.setPresenceOnline(false)
                                            }
                                            else -> Unit
                                        }
                                    }
                                    val processLifecycle = runCatching { ProcessLifecycleOwner.get().lifecycle }.getOrNull()
                                    processLifecycle?.addObserver(observer)
                                    val activityLifecycle = lifecycleOwner.lifecycle
                                    activityLifecycle.addObserver(observer)
                                    onDispose {
                                        processLifecycle?.removeObserver(observer)
                                        activityLifecycle.removeObserver(observer)
                                        if (firebaseUid != null) {
                                            lyvelViewModel.setPresenceOnline(false)
                                        }
                                    }
                                }

                                LaunchedEffect(profile, firebaseUid) {
                                    val resolvedUid = firebaseUid ?: profile.key.ifBlank { "user_me" }
                                    lyvelViewModel.startConnectivityMonitoring()
                                    lyvelViewModel.loadPrivacyPreferences(appContext)
                                    lyvelViewModel.loadProfilePreferences(appContext)
                                    lyvelViewModel.pruneExpiredStories()
                                    lyvelViewModel.loadOfflineSaves(appContext)
                                    lyvelViewModel.loadPendingUploads(appContext)
                                    lyvelViewModel.syncAuthenticatedUser(
                                        fullName = profile.fullName,
                                        username = profile.username,
                                        avatarUrl = profile.avatarUrl,
                                        bio = profile.bio,
                                        country = profile.country,
                                        userId = resolvedUid,
                                        isDeveloper = profile.isDeveloper,
                                        birthYear = profile.birthYear,
                                        gender = profile.gender,
                                        isUnder18 = profile.isUnder18,
                                        isAdmin = profile.isAdmin
                                    )
                                    LyvelNotificationHelper.createNotificationChannel(appContext)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !LyvelNotificationHelper.hasNotificationPermission(appContext)
                                    ) {
                                        val prefs = appContext.getSharedPreferences("lyvel_notif_prefs", Context.MODE_PRIVATE)
                                        if (!prefs.getBoolean("prompted_root_notif", false)) {
                                            prefs.edit().putBoolean("prompted_root_notif", true).apply()
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                    if (firebaseUid != null) {
                                        lyvelViewModel.startRealtimeSync()
                                        lyvelViewModel.refreshFromServer()
                                        lyvelViewModel.setPresenceOnline(true)
                                        LyvelNotificationHelper.syncCurrentFcmToken(appContext)
                                    }
                                }
                                val pendingTarget by pendingNotificationTarget.collectAsState()
                                LyvelAppRoot(
                                    isDarkTheme = isDarkTheme,
                                    onToggleDarkTheme = { appearanceController.setDarkMode(it) },
                                    twoFactorEnabled = false,
                                    onToggleTwoFactor = {},
                                    onLogout = { authViewModel.logout() },
                                    pendingNotificationTarget = pendingTarget,
                                    onClearPendingNotificationTarget = { pendingNotificationTarget.value = null },
                                    viewModel = lyvelViewModel
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LyvelAppRoot(
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    twoFactorEnabled: Boolean = false,
    onToggleTwoFactor: (Boolean) -> Unit = {},
    onLogout: () -> Unit,
    pendingNotificationTarget: NotificationNavTarget? = null,
    onClearPendingNotificationTarget: () -> Unit = {},
    viewModel: LyvelViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiStudyViewModel: AiStudyViewModel = viewModel(
        factory = remember(context.applicationContext) {
            AiStudyViewModelFactory(context.applicationContext)
        }
    )
    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var openReelsOffline by remember { mutableStateOf(false) }

    var showLiveScreen by remember { mutableStateOf(false) }
    var showLyvelAiScreen by remember { mutableStateOf(false) }
    var showCreateModal by remember { mutableStateOf(false) }
    var initialCreateTab by remember { mutableIntStateOf(0) }
    var showNotificationsScreen by remember { mutableStateOf(false) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }

    LaunchedEffect(pendingNotificationTarget, state.posts, state.reels, state.creators) {
        val target = pendingNotificationTarget ?: return@LaunchedEffect
        showLiveScreen = false
        showLyvelAiScreen = false
        showNotificationsScreen = false
        showAdminDashboard = false
        showSettings = false
        showCreateModal = false

        when {
            !target.chatId.isNullOrBlank() -> {
                currentTab = MainTab.MESSAGES
                viewModel.openChatFromNotification(
                    chatId = target.chatId,
                    senderId = target.senderId,
                    senderName = target.senderName
                )
                onClearPendingNotificationTarget()
            }
            !target.postId.isNullOrBlank() -> {
                val matchingPost = state.posts.firstOrNull { it.id == target.postId }
                val matchingReel = state.reels.firstOrNull {
                    it.id == target.postId || it.id == "reel_${target.postId}"
                }
                if (matchingPost != null) {
                    viewModel.setSelectedPostDetail(matchingPost)
                    if (target.type == "COMMENT" || target.type == "COMMENT_LIKE") {
                        viewModel.setSelectedPostComments(matchingPost)
                    }
                    onClearPendingNotificationTarget()
                } else if (matchingReel != null) {
                    currentTab = MainTab.SHORT_VIDEOS
                    if (target.type == "COMMENT" || target.type == "COMMENT_LIKE") {
                        viewModel.setSelectedReelComments(matchingReel)
                    }
                    onClearPendingNotificationTarget()
                } else if (state.connectionStatus.isServerSynced) {
                    currentTab = MainTab.HOME
                    onClearPendingNotificationTarget()
                }
            }
            !target.userId.isNullOrBlank() || !target.senderId.isNullOrBlank() -> {
                val targetUserId = (target.userId ?: target.senderId).orEmpty()
                val matchingUser = state.creators.firstOrNull { it.id == targetUserId }
                    ?: viewModel.loadUserProfileById(targetUserId)
                if (matchingUser != null) {
                    viewModel.setViewingUserProfile(matchingUser)
                    currentTab = MainTab.PROFILE
                    onClearPendingNotificationTarget()
                } else if (state.connectionStatus.isServerSynced) {
                    onClearPendingNotificationTarget()
                }
            }
            else -> onClearPendingNotificationTarget()
        }
    }

    LaunchedEffect(currentTab, state.activeChatThread?.id) {
        ActiveChatTracker.activeChatId = if (currentTab == MainTab.MESSAGES) {
            state.activeChatThread?.id
        } else null
    }

    DisposableEffect(Unit) {
        onDispose { ActiveChatTracker.activeChatId = null }
    }

    val unreadMessagesCount = remember(state.chatThreads) {
        state.chatThreads.sumOf { it.unreadCount }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val hideBottomBar = showLiveScreen || showLyvelAiScreen || showNotificationsScreen ||
                showAdminDashboard || showSettings || state.activeChatThread != null

            if (!hideBottomBar) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("main_bottom_nav_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .height(66.dp)
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val navItems: List<@Composable RowScope.() -> Unit> = listOf(
                            {
                                BottomNavIconItem(
                                    selected = currentTab == MainTab.HOME,
                                    selectedIcon = Icons.Filled.Home,
                                    unselectedIcon = Icons.Outlined.Home,
                                    contentDescription = "Home",
                                    onClick = { currentTab = MainTab.HOME },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("nav_item_home")
                                )
                            },
                            {
                                BottomNavIconItem(
                                    selected = currentTab == MainTab.EXPLORE,
                                    selectedIcon = Icons.Filled.Search,
                                    unselectedIcon = Icons.Outlined.Search,
                                    contentDescription = "Search",
                                    onClick = { currentTab = MainTab.EXPLORE },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("nav_item_explore")
                                )
                            },
                            {
                                BottomNavIconItem(
                                    selected = currentTab == MainTab.SHORT_VIDEOS,
                                    selectedIcon = Icons.Filled.PlayCircle,
                                    unselectedIcon = Icons.Outlined.PlayCircle,
                                    contentDescription = "Short Videos",
                                    onClick = {
                                        openReelsOffline = false
                                        currentTab = MainTab.SHORT_VIDEOS
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("nav_item_short_videos")
                                )
                            },
                            {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("nav_item_create")
                                ) {
                                    IconButton(
                                        onClick = {
                                            initialCreateTab = 0
                                            showCreateModal = true
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(LyvelSunsetCoral)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Create Post",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            },
                            {
                                BottomNavIconItem(
                                    selected = showLiveScreen,
                                    selectedIcon = Icons.Filled.Videocam,
                                    unselectedIcon = Icons.Outlined.Videocam,
                                    contentDescription = "Live",
                                    showLiveDot = true,
                                    onClick = { showLiveScreen = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("nav_item_live")
                                )
                            },
                            {
                                BottomNavIconItem(
                                    selected = currentTab == MainTab.MESSAGES,
                                    selectedIcon = Icons.Filled.Chat,
                                    unselectedIcon = Icons.Outlined.Chat,
                                    contentDescription = "Chat",
                                    showUnreadDot = unreadMessagesCount > 0,
                                    onClick = { currentTab = MainTab.MESSAGES },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("nav_item_messages")
                                )
                            },
                            {
                                BottomNavIconItem(
                                    selected = currentTab == MainTab.PROFILE,
                                    selectedIcon = Icons.Filled.Person,
                                    unselectedIcon = Icons.Outlined.Person,
                                    contentDescription = "Profile",
                                    onClick = {
                                        viewModel.setViewingUserProfile(null)
                                        currentTab = MainTab.PROFILE
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("nav_item_profile")
                                )
                            }
                        )
                        navItems.forEach { item -> item() }
                    }
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (currentTab) {
                MainTab.HOME -> {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigateToLive = { showLiveScreen = true },
                        onCreatePostClick = {
                            initialCreateTab = 0
                            showCreateModal = true
                        },
                        onAddStoryClick = {
                            initialCreateTab = 1
                            showCreateModal = true
                        },
                        onNotificationsClick = {
                            viewModel.markAllNotificationsRead()
                            showNotificationsScreen = true
                        },
                        onAppearanceClick = { showAppearanceSheet = true },
                        onOpenLyvelAi = { showLyvelAiScreen = true },
                        onUserClick = { userId ->
                            if (userId == state.currentUser.id) {
                                viewModel.setViewingUserProfile(null)
                                currentTab = MainTab.PROFILE
                            } else {
                                val user = state.creators.firstOrNull { it.id == userId }
                                    ?: state.posts.firstOrNull { it.authorId == userId }?.let { p ->
                                        com.example.model.User(
                                            id = p.authorId,
                                            username = p.authorName,
                                            fullName = p.authorName,
                                            avatarUrl = p.authorAvatar,
                                            bio = "",
                                            website = "",
                                            followersCount = 0,
                                            followingCount = 0,
                                            postsCount = state.posts.count { it.authorId == userId },
                                            isVerified = p.isAuthorVerified
                                        )
                                    }
                                if (user != null) {
                                    viewModel.setViewingUserProfile(user)
                                    currentTab = MainTab.PROFILE
                                }
                            }
                        }
                    )
                }
                MainTab.EXPLORE -> {
                    ExploreScreen(
                        viewModel = viewModel,
                        onPostClick = { post ->
                            viewModel.setSelectedPostDetail(post)
                        },
                        onUserClick = { userId ->
                            if (userId == state.currentUser.id) {
                                viewModel.setViewingUserProfile(null)
                                currentTab = MainTab.PROFILE
                            } else {
                                val user = state.creators.firstOrNull { it.id == userId }
                                    ?: state.posts.firstOrNull { it.authorId == userId }?.let { p ->
                                        com.example.model.User(
                                            id = p.authorId,
                                            username = p.authorName,
                                            fullName = p.authorName,
                                            avatarUrl = p.authorAvatar,
                                            bio = "",
                                            website = "",
                                            followersCount = 0,
                                            followingCount = 0,
                                            postsCount = state.posts.count { it.authorId == userId },
                                            isVerified = p.isAuthorVerified
                                        )
                                    }
                                if (user != null) {
                                    viewModel.setViewingUserProfile(user)
                                    currentTab = MainTab.PROFILE
                                }
                            }
                        }
                    )
                }
                MainTab.SHORT_VIDEOS -> {
                    ReelsScreen(
                        viewModel = viewModel,
                        initialFilter = if (openReelsOffline) ReelsFeedFilter.OFFLINE else ReelsFeedFilter.FOR_YOU,
                        onUserClick = { userId ->
                            if (userId == state.currentUser.id) {
                                viewModel.setViewingUserProfile(null)
                                currentTab = MainTab.PROFILE
                            } else {
                                val user = state.creators.firstOrNull { it.id == userId }
                                    ?: state.reels.firstOrNull { it.creatorId == userId }?.let { r ->
                                        com.example.model.User(
                                            id = r.creatorId,
                                            username = r.creatorName,
                                            fullName = r.creatorName,
                                            avatarUrl = r.creatorAvatar,
                                            bio = "",
                                            website = "",
                                            followersCount = 0,
                                            followingCount = 0,
                                            postsCount = state.posts.count { it.authorId == userId },
                                            isVerified = r.isCreatorVerified,
                                            isFollowing = r.isFollowing
                                        )
                                    }
                                if (user != null) {
                                    viewModel.setViewingUserProfile(user)
                                    currentTab = MainTab.PROFILE
                                }
                            }
                        }
                    )
                }
                MainTab.MESSAGES -> {
                    MessagesScreen(viewModel = viewModel)
                }
                MainTab.PROFILE -> {
                    ProfileScreen(
                        viewModel = viewModel,
                        onAdminClick = {
                            if (state.currentUser.isAdmin) {
                                viewModel.refreshAdminMetrics()
                                showAdminDashboard = true
                            }
                        },
                        onSettingsClick = { showSettings = true },
                        onPostClick = { post ->
                            viewModel.setSelectedPostDetail(post)
                        },
                        onReelClick = {
                            openReelsOffline = false
                            currentTab = MainTab.SHORT_VIDEOS
                        },
                        onOpenOfflineItem = { savedItem ->
                            if (savedItem.itemType == "REEL") {
                                openReelsOffline = true
                                currentTab = MainTab.SHORT_VIDEOS
                            } else {
                                val matchingPost = state.posts.firstOrNull { it.id == savedItem.id }
                                if (matchingPost != null) {
                                    viewModel.setSelectedPostDetail(matchingPost)
                                } else {
                                    openReelsOffline = true
                                    currentTab = MainTab.SHORT_VIDEOS
                                }
                            }
                        },
                        onNavigateToMessages = {
                            currentTab = MainTab.MESSAGES
                        }
                    )
                }
            }

            // Post Detail Overlay (for playing/deleting posts opened from Profile or Explore)
            state.selectedPostDetail?.let { detailPost ->
                BackHandler { viewModel.setSelectedPostDetail(null) }
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.setSelectedPostDetail(null) }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Post")
                            }
                            Text(
                                text = detailPost.authorName,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 96.dp)
                        ) {
                            PostCard(
                                post = detailPost,
                                currentUserId = state.currentUser.id,
                                onLikeClick = { viewModel.toggleLikePost(detailPost.id) },
                                onCommentClick = { viewModel.setSelectedPostComments(detailPost) },
                                onRepostClick = { viewModel.toggleRepost(detailPost.id) },
                                onShareClick = {
                                    viewModel.sharePost(detailPost.id)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${detailPost.authorName} on LYVEL: ${detailPost.caption}"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share via LYVEL"))
                                },
                                onSaveClick = {
                                    val wasSaved = detailPost.isSaved
                                    viewModel.toggleSavePostOffline(context, detailPost)
                                    Toast.makeText(
                                        context,
                                        if (!wasSaved) "Saving post for offline viewing..." else "Removed from Saved & Offline",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onUserClick = { userId ->
                                    viewModel.setSelectedPostDetail(null)
                                    val user = state.creators.firstOrNull { it.id == userId }
                                    if (user != null) {
                                        viewModel.setViewingUserProfile(user)
                                        currentTab = MainTab.PROFILE
                                    } else {
                                        scope.launch {
                                            viewModel.loadUserProfileById(userId)?.let { fetched ->
                                                viewModel.setViewingUserProfile(fetched)
                                                currentTab = MainTab.PROFILE
                                            }
                                        }
                                    }
                                },
                                onReportClick = { id, reason ->
                                    viewModel.reportEntity(id, "POST", detailPost.caption.take(40), reason)
                                    Toast.makeText(context, "Report submitted", Toast.LENGTH_SHORT).show()
                                },
                                onDeleteClick = { id ->
                                    viewModel.deletePost(id)
                                    viewModel.setSelectedPostDetail(null)
                                    Toast.makeText(context, "Post removed", Toast.LENGTH_SHORT).show()
                                },
                                onEditClick = { id, caption, hashtags, location, fontPreset, textBackgroundPreset, learnCategory ->
                                    viewModel.editPost(
                                        postId = id,
                                        caption = caption,
                                        hashtags = hashtags,
                                        location = location,
                                        fontPreset = fontPreset,
                                        textBackgroundPreset = textBackgroundPreset,
                                        learnCategory = learnCategory,
                                        updateLearnCategory = true
                                    )
                                    Toast.makeText(context, "Post updated", Toast.LENGTH_SHORT).show()
                                },
                                onPostViewed = { viewModel.recordPostView(detailPost.id) }
                            )
                        }
                    }
                }
            }

            if (currentTab != MainTab.HOME) {
                val followingIds = remember(state.creators) {
                    state.creators.filter { it.isFollowing }.map { it.id }.toSet()
                }
                state.selectedPostComments?.let { activePost ->
                    CommentsSheet(
                        post = activePost,
                        currentUser = state.currentUser,
                        onDismiss = { viewModel.setSelectedPostComments(null) },
                        onAddComment = { text -> viewModel.addComment(activePost.id, text) },
                        onAddReply = { commentId, text -> viewModel.addCommentReply(activePost.id, commentId, text) },
                        followingIds = followingIds,
                        onFollowClick = { authorId -> viewModel.toggleFollowCreator(authorId) },
                        onLikeCommentClick = { commentId -> viewModel.toggleLikeComment(activePost.id, commentId) }
                    )
                }
            }

            if (showLiveScreen) {
                LiveStreamScreen(
                    viewModel = viewModel,
                    onClose = { showLiveScreen = false }
                )
            }

            if (showLyvelAiScreen) {
                BackHandler { showLyvelAiScreen = false }
                AiStudyScreen(
                    viewModel = aiStudyViewModel,
                    isOnline = state.connectionStatus.isDeviceOnline,
                    onBack = { showLyvelAiScreen = false }
                )
            }

            if (showNotificationsScreen) {
                BackHandler { showNotificationsScreen = false }
                NotificationsScreen(
                    viewModel = viewModel,
                    onBack = { showNotificationsScreen = false },
                    onNotificationClick = { notif ->
                        showNotificationsScreen = false
                        when (notif.type) {
                            com.example.model.NotificationType.MESSAGE,
                            com.example.model.NotificationType.DEVELOPER_UPDATE,
                            com.example.model.NotificationType.CHANNEL_POST -> {
                                val targetChat = notif.targetChatId?.let { cid ->
                                    state.chatThreads.firstOrNull { it.id == cid }
                                } ?: viewModel.openChatWithUser(notif.actor)
                                viewModel.setActiveChatThread(targetChat)
                                viewModel.markChatAsRead(targetChat.id)
                                currentTab = MainTab.MESSAGES
                            }
                            com.example.model.NotificationType.LIVE -> {
                                if (state.activeLiveStream != null) {
                                    showLiveScreen = true
                                } else {
                                    val hostUser = state.creators.firstOrNull { it.id == (notif.targetUserId ?: notif.actor.id) }
                                    if (hostUser != null) {
                                        viewModel.setViewingUserProfile(hostUser)
                                        currentTab = MainTab.PROFILE
                                    } else {
                                        Toast.makeText(context, "${notif.actor.username}'s live broadcast has ended", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            com.example.model.NotificationType.FOLLOW -> {
                                val targetUid = notif.targetUserId ?: notif.actor.id
                                val targetUser = state.creators.firstOrNull { it.id == targetUid }
                                if (targetUser != null) {
                                    viewModel.setViewingUserProfile(targetUser)
                                    currentTab = MainTab.PROFILE
                                } else {
                                    scope.launch {
                                        val fetched = viewModel.loadUserProfileById(targetUid)
                                        if (fetched != null) {
                                            viewModel.setViewingUserProfile(fetched)
                                            currentTab = MainTab.PROFILE
                                        } else {
                                            Toast.makeText(context, "Opening @${notif.actor.username}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                            else -> {
                                val targetPost = notif.targetPostId?.let { pid ->
                                    state.posts.firstOrNull { it.id == pid }
                                }
                                if (targetPost != null) {
                                    viewModel.setSelectedPostDetail(targetPost)
                                } else {
                                    val targetUid = notif.targetUserId ?: notif.actor.id
                                    val creator = state.creators.firstOrNull { it.id == targetUid }
                                    if (creator != null) {
                                        viewModel.setViewingUserProfile(creator)
                                        currentTab = MainTab.PROFILE
                                    } else {
                                        scope.launch {
                                            val fetched = viewModel.loadUserProfileById(targetUid)
                                            if (fetched != null) {
                                                viewModel.setViewingUserProfile(fetched)
                                                currentTab = MainTab.PROFILE
                                            } else {
                                                Toast.makeText(context, "Opening ${notif.actor.username}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                )
            }

            if (showAdminDashboard && state.currentUser.isAdmin) {
                BackHandler { showAdminDashboard = false }
                AdminDashboardScreen(
                    viewModel = viewModel,
                    onBack = { showAdminDashboard = false }
                )
            }

            if (state.suspendedUserIds.contains(state.currentUser.id) && !state.currentUser.isAdmin) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("account_suspended_overlay")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ElevatedCard(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Account Suspended",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "Your account (@${state.currentUser.username}) has been suspended by the LYVEL administrator.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onLogout,
                                    colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral)
                                ) {
                                    Text("Sign Out", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (showSettings) {
                BackHandler { showSettings = false }
                SettingsScreen(
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = onToggleDarkTheme,
                    initialTwoFactorEnabled = twoFactorEnabled,
                    onToggleTwoFactor = onToggleTwoFactor,
                    onBack = { showSettings = false },
                    onLogout = {
                        showSettings = false
                        onLogout()
                    }
                )
            }

            if (showCreateModal) {
                CreateContentModal(
                    viewModel = viewModel,
                    initialTab = initialCreateTab,
                    onDismiss = { showCreateModal = false },
                    onStartLive = {
                        showCreateModal = false
                        showLiveScreen = true
                    }
                )
            }

            if (showAppearanceSheet) {
                AppearanceCustomizationSheet(
                    onDismiss = { showAppearanceSheet = false }
                )
            }
        }
    }
}

@Composable
private fun BottomNavIconItem(
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    showLiveDot: Boolean = false,
    showUnreadDot: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 38.dp, height = if (label != null) 28.dp else 34.dp)
                .clip(CircleShape)
                .background(if (selected) LyvelSunsetCoral.copy(alpha = 0.16f) else Color.Transparent)
        ) {
            Box {
                Icon(
                    imageVector = if (selected) selectedIcon else unselectedIcon,
                    contentDescription = contentDescription,
                    tint = if (selected) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(if (label != null) 21.dp else 23.dp)
                )
                if (showLiveDot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-2).dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                } else if (showUnreadDot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-3).dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(LyvelSunsetCoral)
                    )
                }
            }
        }
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}
