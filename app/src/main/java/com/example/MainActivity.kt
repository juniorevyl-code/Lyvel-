package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreSocialDataSource
import com.example.data.LyvelFirestoreProvider
import com.example.data.LyvelSocialRepository
import com.example.network.NetworkConnectivityObserver
import com.example.ui.auth.*
import com.example.ui.screens.*
import com.example.ui.theme.AppearanceCustomizationSheet
import com.example.ui.theme.LyvelAppearanceController
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.LyvelTheme
import com.example.ui.viewmodel.LyvelViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

enum class MainTab(val title: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("Explore", Icons.Filled.Search, Icons.Outlined.Search),
    SHORT_VIDEOS("Short Videos", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    MESSAGES("Messages", Icons.Filled.Chat, Icons.Outlined.Chat),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Configure Firestore memory-only cache and call enableNetwork() on app start
        runCatching { LyvelFirestoreProvider.getOnlineDatabase(applicationContext) }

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

            LyvelTheme(darkTheme = isDarkTheme, appearanceController = appearanceController) {
                if (showSplash) {
                    SplashScreen(
                        onSplashFinished = { showSplash = false }
                    )
                } else {
                    val handleGoogleAuth: (FirebaseUser) -> Unit = { firebaseUser ->
                        val next = authViewModel.handleGoogleSignIn(firebaseUser)
                        val label = firebaseUser.displayName ?: firebaseUser.email ?: "Google Account"
                        val message = if (next is AuthScreenState.ProfileSetup) {
                            "Signed in as $label. Complete your profile!"
                        } else {
                            "Welcome back, $label!"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }

                    when (val state = authState) {
                        is AuthScreenState.Welcome -> {
                            WelcomeAuthScreen(
                                onCreateAccount = { authViewModel.navigateTo(AuthScreenState.SignUp) },
                                onLogin = { authViewModel.navigateTo(AuthScreenState.Login) },
                                onGoogleAuthSuccess = handleGoogleAuth
                            )
                        }
                        is AuthScreenState.Login -> {
                            LoginAuthScreen(
                                onLoginSuccess = { authViewModel.navigateTo(AuthScreenState.Authenticated) },
                                onGoogleAuthSuccess = handleGoogleAuth,
                                onForgotPassword = { authViewModel.navigateTo(AuthScreenState.ForgotPassword) },
                                onNavigateSignUp = { authViewModel.navigateTo(AuthScreenState.SignUp) },
                                onBack = { authViewModel.navigateTo(AuthScreenState.Welcome) },
                                viewModel = authViewModel
                            )
                        }
                        is AuthScreenState.SignUp -> {
                            SignUpAuthScreen(
                                onSignUpSuccess = {
                                    // Managed inside signup submission
                                },
                                onGoogleAuthSuccess = handleGoogleAuth,
                                onBack = { authViewModel.navigateTo(AuthScreenState.Welcome) },
                                viewModel = authViewModel
                            )
                        }
                        is AuthScreenState.VerifyEmail -> {
                            VerificationScreen(
                                target = state.email,
                                isEmail = true,
                                onVerified = { nextState -> authViewModel.navigateTo(nextState) },
                                onBack = { authViewModel.navigateTo(AuthScreenState.Login) },
                                viewModel = authViewModel
                            )
                        }
                        is AuthScreenState.VerifyPhone -> {
                            VerificationScreen(
                                target = state.phone,
                                isEmail = false,
                                onVerified = { nextState -> authViewModel.navigateTo(nextState) },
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
                        is AuthScreenState.ProfileSetup -> {
                            ProfileSetupScreen(
                                onCompleteSetup = { authViewModel.navigateTo(AuthScreenState.Authenticated) },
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
                                                    firestoreDataSource = FirestoreSocialDataSource(appContext),
                                                    connectivityObserver = connectivityObserver
                                                )
                                            )
                                        }
                                    }
                                )
                                LaunchedEffect(profile, firebaseUid) {
                                    val resolvedUid = firebaseUid ?: profile.key.ifBlank { "user_me" }
                                    lyvelViewModel.startConnectivityMonitoring()
                                    lyvelViewModel.syncAuthenticatedUser(
                                        fullName = profile.fullName,
                                        username = profile.username,
                                        avatarUrl = profile.avatarUrl,
                                        bio = profile.bio,
                                        country = profile.country,
                                        userId = resolvedUid
                                    )
                                    if (firebaseUid != null) {
                                        lyvelViewModel.startRealtimeSync()
                                        lyvelViewModel.refreshFromServer()
                                    }
                                }
                                LyvelAppRoot(
                                    isDarkTheme = isDarkTheme,
                                    onToggleDarkTheme = { appearanceController.setDarkMode(it) },
                                    onLogout = { authViewModel.logout(context) },
                                    onGoogleAuthSuccess = { fbUser ->
                                        handleGoogleAuth(fbUser)
                                        lyvelViewModel.syncAuthenticatedUser(
                                            fullName = fbUser.displayName.orEmpty(),
                                            username = fbUser.email?.substringBefore("@").orEmpty(),
                                            avatarUrl = fbUser.photoUrl?.toString().orEmpty(),
                                            bio = "",
                                            country = "",
                                            userId = fbUser.uid
                                        )
                                        lyvelViewModel.startRealtimeSync()
                                        lyvelViewModel.refreshFromServer()
                                    },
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
    onLogout: () -> Unit,
    onGoogleAuthSuccess: (FirebaseUser) -> Unit = {},
    viewModel: LyvelViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(MainTab.HOME) }

    var showLiveScreen by remember { mutableStateOf(false) }
    var showCreateModal by remember { mutableStateOf(false) }
    var showNotificationsScreen by remember { mutableStateOf(false) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }

    val unreadMessagesCount = remember(state.chatThreads) {
        state.chatThreads.sumOf { it.unreadCount }
    }

    Scaffold(
        bottomBar = {
            val hideBottomBar = showLiveScreen || showNotificationsScreen ||
                showAdminDashboard || showSettings || state.activeChatThread != null

            if (!hideBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    windowInsets = WindowInsets.navigationBars,
                    modifier = Modifier.testTag("main_bottom_nav_bar")
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab == MainTab.PROFILE) {
                                    viewModel.setViewingUserProfile(null)
                                }
                                currentTab = tab
                            },
                            icon = {
                                Box {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.title,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    if (tab == MainTab.MESSAGES && unreadMessagesCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 6.dp, y = (-4).dp)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(LyvelSunsetCoral)
                                        )
                                    }
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = LyvelSunsetCoral.copy(alpha = 0.2f),
                                selectedIconColor = LyvelSunsetCoral,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_item_${tab.name.lowercase()}")
                        )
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
                        onCreatePostClick = { showCreateModal = true },
                        onNotificationsClick = { showNotificationsScreen = true },
                        onAppearanceClick = { showAppearanceSheet = true },
                        onUserClick = { userId ->
                            val user = state.creators.firstOrNull { it.id == userId }
                            if (user != null) {
                                viewModel.setViewingUserProfile(user)
                                currentTab = MainTab.PROFILE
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
                            val user = state.creators.firstOrNull { it.id == userId }
                            if (user != null) {
                                viewModel.setViewingUserProfile(user)
                                currentTab = MainTab.PROFILE
                            }
                        }
                    )
                }
                MainTab.SHORT_VIDEOS -> {
                    ReelsScreen(
                        viewModel = viewModel,
                        onUserClick = { userId ->
                            val user = state.creators.firstOrNull { it.id == userId }
                            if (user != null) {
                                viewModel.setViewingUserProfile(user)
                                currentTab = MainTab.PROFILE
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
                        onAdminClick = { showAdminDashboard = true },
                        onSettingsClick = { showSettings = true },
                        onPostClick = { post ->
                            viewModel.setSelectedPostDetail(post)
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
                        PostCard(
                            post = detailPost,
                            currentUserId = state.currentUser.id,
                            onLikeClick = { viewModel.toggleLikePost(detailPost.id) },
                            onCommentClick = { viewModel.setSelectedPostComments(detailPost) },
                            onRepostClick = { viewModel.toggleRepost(detailPost.id) },
                            onSaveClick = { viewModel.toggleSavePost(detailPost.id) },
                            onUserClick = { userId ->
                                viewModel.setSelectedPostDetail(null)
                                val user = state.creators.firstOrNull { it.id == userId }
                                if (user != null) {
                                    viewModel.setViewingUserProfile(user)
                                    currentTab = MainTab.PROFILE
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
                            onPostViewed = { viewModel.recordPostView(detailPost.id) }
                        )
                    }
                }
            }

            if (showLiveScreen) {
                LiveStreamScreen(
                    viewModel = viewModel,
                    onClose = { showLiveScreen = false }
                )
            }

            if (showNotificationsScreen) {
                BackHandler { showNotificationsScreen = false }
                NotificationsScreen(
                    viewModel = viewModel,
                    onBack = { showNotificationsScreen = false }
                )
            }

            if (showAdminDashboard) {
                BackHandler { showAdminDashboard = false }
                AdminDashboardScreen(
                    viewModel = viewModel,
                    onBack = { showAdminDashboard = false }
                )
            }

            if (showSettings) {
                BackHandler { showSettings = false }
                SettingsScreen(
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = onToggleDarkTheme,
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
                    onDismiss = { showCreateModal = false },
                    onStartLive = {
                        showCreateModal = false
                        showLiveScreen = true
                    },
                    onGoogleAuthSuccess = onGoogleAuthSuccess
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
