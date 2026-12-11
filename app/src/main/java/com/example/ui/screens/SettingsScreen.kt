package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.ui.theme.AppearanceCustomizationSheet
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.viewmodel.LyvelViewModel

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
    val state by viewModel.state.collectAsState()
    val isPrivateAccount = state.currentUser.isPrivate
    val ghostModeEnabled = state.ghostModeEnabled
    var notificationsEnabled by remember { mutableStateOf(true) }
    var twoFactorAuth by remember(initialTwoFactorEnabled) { mutableStateOf(initialTwoFactorEnabled) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    val appearance = LocalLyvelAppearance.current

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
                    supportingContent = { Text("Likes, comments, story reactions, and live streams") },
                    leadingContent = { Icon(Icons.Default.Notifications, contentDescription = null, tint = LyvelSunsetCoral) },
                    trailingContent = {
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = {
                                notificationsEnabled = it
                                Toast.makeText(context, if (it) "Notifications enabled" else "Notifications paused", Toast.LENGTH_SHORT).show()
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
                    supportingContent = { Text("Only approved followers can see your photos & reels") },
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
                ListItem(
                    headlineContent = { Text("Blocked Accounts") },
                    supportingContent = { Text("Manage accounts you've blocked from seeing your profile") },
                    leadingContent = { Icon(Icons.Default.Block, contentDescription = null) },
                    modifier = Modifier.clickable {
                        Toast.makeText(context, "0 active blocked accounts", Toast.LENGTH_SHORT).show()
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
    }
}
