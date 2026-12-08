package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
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

            LyvelTheme(darkTheme = isDarkTheme) {
                if (showSplash) {
                    SplashScreen(
                        onSplashFinished = { showSplash = false }
                    )
                } else {
                    LyvelAppRoot(
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = { isDarkTheme = it }
                    )
                }
            }
        }
    }
}

@Composable
fun LyvelAppRoot(
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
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
            // Hide bottom bar during fullscreen video Reels or active chat thread or live screen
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
                                    // Unread messages badge on tab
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
            // 5 Primary Bottom Bar Tabs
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

            // Sub-screen Overlays with BackHandler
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
                    onBack = { showSettings = false }
                )
            }

            // Content Creation Studio Modal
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
