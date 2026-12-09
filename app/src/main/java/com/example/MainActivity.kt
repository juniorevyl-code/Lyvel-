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
import com.example.ui.auth.*
import com.example.ui.screens.*
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.LyvelTheme
import com.example.ui.viewmodel.LyvelViewModel

enum class MainTab(val title: String, val selectedIcon: ImageVector, val unselectedIcon: ImageVector) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("Explore", Icons.Filled.Search, Icons.Outlined.Search),
    REELS("Reels", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    MESSAGES("Messages", Icons.Filled.Chat, Icons.Outlined.Chat),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var isDarkTheme by remember { mutableStateOf(true) }
            var showSplash by remember { mutableStateOf(true) }
            val authViewModel: AuthViewModel = viewModel()
            val authState by authViewModel.authState.collectAsState()
            val context = LocalContext.current

            LyvelTheme(darkTheme = isDarkTheme) {
                if (showSplash) {
                    SplashScreen(
                        onSplashFinished = { showSplash = false }
                    )
                } else {
                    when (authState) {
                        is AuthScreenState.Welcome -> {
                            WelcomeAuthScreen(
                                onCreateAccount = { authViewModel.navigateTo(AuthScreenState.SignUp) },
                                onLogin = { authViewModel.navigateTo(AuthScreenState.Login) },
                                onGoogleAuth = {
                                    Toast.makeText(context, "Google Sign-In successful!", Toast.LENGTH_SHORT).show()
                                    authViewModel.navigateTo(AuthScreenState.Authenticated)
                                }
                            )
                        }
                        is AuthScreenState.Login -> {
                            LoginAuthScreen(
                                onLoginSuccess = { authViewModel.navigateTo(AuthScreenState.Authenticated) },
                                onForgotPassword = { authViewModel.navigateTo(AuthScreenState.ForgotPassword) },
                                onNavigateSignUp = { authViewModel.navigateTo(AuthScreenState.SignUp) },
                                onBack = { authViewModel.navigateTo(AuthScreenState.Welcome) },
                                viewModel = authViewModel
                            )
                        }
                        is AuthScreenState.SignUp -> {
                            SignUpAuthScreen(
                                onSignUpSuccess = { authViewModel.navigateTo(AuthScreenState.ProfileSetup) },
                                onBack = { authViewModel.navigateTo(AuthScreenState.Welcome) },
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
                            LyvelAppRoot(
                                isDarkTheme = isDarkTheme,
                                onToggleDarkTheme = { isDarkTheme = it },
                                onLogout = { authViewModel.logout() }
                            )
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
    viewModel: LyvelViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var currentTab by remember { mutableStateOf(MainTab.HOME) }

    // Modal & Overlay Subscreen states
    var showLiveScreen by remember { mutableStateOf(false) }
    var showCreateModal by remember { mutableStateOf(false) }
    var showNotificationsScreen by remember { mutableStateOf(false) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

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
                            viewModel.setSelectedPostComments(post)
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
                MainTab.REELS -> {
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
                            viewModel.setSelectedPostComments(post)
                        }
                    )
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
                    }
                )
            }
        }
    }
}
