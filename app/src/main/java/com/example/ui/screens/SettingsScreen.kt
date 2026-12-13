package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notifications.LyvelNotificationHelper
import com.example.ui.theme.AppearanceCustomizationSheet
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.viewmodel.LyvelViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: LyvelViewModel,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onBack: () -> Unit,
    onLogout: (() -> Unit)? = null,
    initialTwoFactorEnabled: Boolean = false,
    onToggleTwoFactor: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsState()
    val isPrivateAccount = state.currentUser.isPrivate
    val ghostModeEnabled = state.ghostModeEnabled
    val notifPrefs = remember(context) {
        context.getSharedPreferences("lyvel_notif_prefs", Context.MODE_PRIVATE)
    }
    var notificationsEnabled by remember {
        mutableStateOf(
            notifPrefs.getBoolean("push_notifications_enabled", true) &&
                LyvelNotificationHelper.hasNotificationPermission(context)
        )
    }
    var twoFactorAuth by remember(initialTwoFactorEnabled) { mutableStateOf(initialTwoFactorEnabled) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showBlockedSheet by remember { mutableStateOf(false) }
    val appearance = LocalLyvelAppearance.current

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = granted
        LyvelNotificationHelper.setPushNotificationsEnabledInPrefs(context, granted)
        viewModel.updateNotificationsEnabled(granted)
        if (granted) {
            scope.launch { LyvelNotificationHelper.syncCurrentFcmToken(context) }
            Toast.makeText(context, "Push notifications enabled", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Notification permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Privacy", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        modifier = modifier.testTag("settings_screen")
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                Text(
                    text = "Preferences",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            // Dark Mode Toggle
            item {
                ListItem(
                    headlineContent = { Text("Dark Theme") },
                    supportingContent = { Text("Current: ${appearance.backgroundPreset.label}") },
                    leadingContent = { Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = {
                        Switch(
                            checked = isDarkTheme,
                            onCheckedChange = { onToggleDarkTheme(it) }
                        )
                    }
                )
            }

            // Global Text Background & App Colors
            item {
                ListItem(
                    headlineContent = { Text("Text & App Background Colors") },
                    supportingContent = {
                        Text("Text Highlight: ${appearance.textBackgroundPreset.label} • Accent: ${appearance.accentPreset.label}")
                    },
                    leadingContent = { Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = "Open") },
                    modifier = Modifier
                        .clickable { showAppearanceSheet = true }
                        .testTag("settings_appearance_row")
                )
            }

            // Notifications
            item {
                ListItem(
                    headlineContent = { Text("Push Notifications") },
                    supportingContent = { Text("Direct messages, likes, comments, and live streams") },
                    leadingContent = { Icon(Icons.Default.Notifications, contentDescription = null, tint = LyvelSunsetCoral) },
                    trailingContent = {
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !LyvelNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    notificationsEnabled = enabled
                                    LyvelNotificationHelper.setPushNotificationsEnabledInPrefs(context, enabled)
                                    viewModel.updateNotificationsEnabled(enabled)
                                    if (enabled) {
                                        scope.launch { LyvelNotificationHelper.syncCurrentFcmToken(context) }
                                    }
                                    Toast.makeText(
                                        context,
                                        if (enabled) "Notifications enabled" else "Notifications paused",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "Account & Privacy",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            // LYVEL Ghost Mode
            item {
                ListItem(
                    headlineContent = { Text("LYVEL Ghost Mode") },
                    supportingContent = {
                        Text("Watch Stories and stay online privately without sending Seen receipts")
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = "Ghost Mode",
                            tint = if (ghostModeEnabled) MaterialTheme.colorScheme.primary else LyvelSunsetCoral
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = ghostModeEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setGhostMode(context, enabled)
                                Toast.makeText(
                                    context,
                                    if (enabled) "Ghost Mode ON — Views & Seen hidden" else "Ghost Mode OFF",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier.testTag("settings_ghost_mode_switch")
                        )
                    }
                )
            }

            // Private Account
            item {
                ListItem(
                    headlineContent = { Text("Private Account") },
                    supportingContent = { Text("Only approved followers can see your photos & short videos") },
                    leadingContent = { Icon(Icons.Default.Lock, contentDescription = null, tint = LyvelSunsetCoral) },
                    trailingContent = {
                        Switch(
                            checked = isPrivateAccount,
                            onCheckedChange = {
                                viewModel.setPrivateAccount(context, it)
                                Toast.makeText(context, if (it) "Account set to private" else "Account is now public", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                )
            }

            // Two-Factor Authentication
            item {
                ListItem(
                    headlineContent = { Text("Two-Factor Authentication") },
                    supportingContent = { Text("Enhanced account login security") },
                    leadingContent = { Icon(Icons.Default.Security, contentDescription = null, tint = LyvelSunsetCoral) },
                    trailingContent = {
                        Switch(
                            checked = twoFactorAuth,
                            onCheckedChange = {
                                twoFactorAuth = it
                                onToggleTwoFactor?.invoke(it)
                                Toast.makeText(context, if (it) "Two-step email verification enabled" else "2-step verification disabled", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                )
            }

            // Blocked Accounts
            item {
                val blockedCount = state.currentUser.blockedUserIds.size
                ListItem(
                    headlineContent = { Text("Blocked Accounts") },
                    supportingContent = {
                        Text(
                            if (blockedCount == 0) "No blocked accounts"
                            else "$blockedCount blocked account${if (blockedCount == 1) "" else "s"} — tap to manage"
                        )
                    },
                    leadingContent = { Icon(Icons.Default.Block, contentDescription = null) },
                    trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = "Manage") },
                    modifier = Modifier.clickable {
                        showBlockedSheet = true
                    }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "Support & Actions",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            // Help & Support
            item {
                ListItem(
                    headlineContent = { Text("Help & Community Support") },
                    leadingContent = { Icon(Icons.Filled.HelpOutline, contentDescription = null) },
                    modifier = Modifier.clickable {
                        Toast.makeText(context, "Support desk: support@lyvel.social", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // Report a Problem
            item {
                ListItem(
                    headlineContent = { Text("Report a Problem") },
                    leadingContent = { Icon(Icons.Default.ReportProblem, contentDescription = null) },
                    modifier = Modifier.clickable {
                        Toast.makeText(context, "Feedback report sent to developers", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // Log Out
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        Toast.makeText(context, "Logged out of Lyvel session", Toast.LENGTH_SHORT).show()
                        onLogout?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("logout_button")
                ) {
                    Text("Log Out", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (showAppearanceSheet) {
            AppearanceCustomizationSheet(
                onDismiss = { showAppearanceSheet = false }
            )
        }

        if (showBlockedSheet) {
            val blockedList = state.currentUser.blockedUserIds.toList()
            ModalBottomSheet(
                onDismissRequest = { showBlockedSheet = false }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Blocked Accounts", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    if (blockedList.isEmpty()) {
                        Text(
                            text = "You haven't blocked anyone yet.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                        ) {
                            items(blockedList, key = { it }) { blockedUid ->
                                val matchedCreator = state.creators.firstOrNull { it.id == blockedUid }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = matchedCreator?.fullName ?: "Blocked User",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = matchedCreator?.let { "@${it.username}" } ?: blockedUid,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.unblockUser(blockedUid)
                                            Toast.makeText(context, "User unblocked", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Text("Unblock")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
