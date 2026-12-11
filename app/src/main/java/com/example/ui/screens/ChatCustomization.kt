package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.TextBackgroundPreset
import java.io.File

data class NaturalResourceWallpaper(
    val id: String,
    val title: String,
    val imageUrl: String
)

data class ChatColorBackground(
    val id: String,
    val title: String,
    val color: Color,
    val isLight: Boolean = false
)

enum class ChatBgMode {
    DEFAULT,
    COLOR,
    NATURE,
    CUSTOM_PHOTO
}

data class ChatAppearanceState(
    val themeIndex: Int = 0,
    val bgMode: ChatBgMode = ChatBgMode.DEFAULT,
    val bgColorId: String = "default",
    val bgImageUri: String = "",
    val overlayDim: Float = 0.35f,
    val incomingTextBgPreset: TextBackgroundPreset = TextBackgroundPreset.NONE
)

val naturalResourceWallpapers = listOf(
    NaturalResourceWallpaper(
        id = "nat_waterfall",
        title = "Waterfall",
        imageUrl = "https://images.unsplash.com/photo-1432405972618-c60b0225b8f9?w=900&auto=format&fit=crop&q=80"
    ),
    NaturalResourceWallpaper(
        id = "nat_forest",
        title = "Pine Forest",
        imageUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=900&auto=format&fit=crop&q=80"
    ),
    NaturalResourceWallpaper(
        id = "nat_ocean",
        title = "Ocean Waves",
        imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=900&auto=format&fit=crop&q=80"
    ),
    NaturalResourceWallpaper(
        id = "nat_mountains",
        title = "Alpine Peaks",
        imageUrl = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=900&auto=format&fit=crop&q=80"
    ),
    NaturalResourceWallpaper(
        id = "nat_desert",
        title = "Desert Dunes",
        imageUrl = "https://images.unsplash.com/photo-1509316785289-025f5b846b35?w=900&auto=format&fit=crop&q=80"
    ),
    NaturalResourceWallpaper(
        id = "nat_aurora",
        title = "Aurora Sky",
        imageUrl = "https://images.unsplash.com/photo-1531366936337-7c912a4589a7?w=900&auto=format&fit=crop&q=80"
    ),
    NaturalResourceWallpaper(
        id = "nat_valley",
        title = "Misty Valley",
        imageUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=900&auto=format&fit=crop&q=80"
    ),
    NaturalResourceWallpaper(
        id = "nat_meadow",
        title = "Sunlit Meadow",
        imageUrl = "https://images.unsplash.com/photo-1500534623283-312aade485b7?w=900&auto=format&fit=crop&q=80"
    )
)

val chatColorBackgrounds = listOf(
    ChatColorBackground("midnight", "Midnight", Color(0xFF0B1120)),
    ChatColorBackground("forest", "Forest", Color(0xFF06281E)),
    ChatColorBackground("ocean", "Deep Ocean", Color(0xFF09253B)),
    ChatColorBackground("plum", "Velvet Plum", Color(0xFF211033)),
    ChatColorBackground("terracotta", "Terracotta", Color(0xFF331715)),
    ChatColorBackground("slate_blue", "Slate Blue", Color(0xFF1E293B)),
    ChatColorBackground("mint_light", "Soft Mint", Color(0xFFE6F4EA), isLight = true),
    ChatColorBackground("sand_light", "Warm Sand", Color(0xFFF6EFE5), isLight = true)
)

val chatBubbleThemes = listOf(
    "Default Violet/Coral" to Brush.linearGradient(listOf(Color(0xFF8A2387), Color(0xFFE94057))),
    "Cyberpunk Neon" to Brush.linearGradient(listOf(Color(0xFF00C6FF), Color(0xFF0072FF))),
    "Emerald Mint" to Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF059669))),
    "Sunset Gold" to Brush.linearGradient(listOf(Color(0xFFF27121), Color(0xFFE94057))),
    "Midnight Rose" to Brush.linearGradient(listOf(Color(0xFFFF3366), Color(0xFF9D4EDD))),
    "Deep Charcoal" to Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
)

object ChatAppearanceStore {
    private const val PREF_NAME = "lyvel_chat_appearance_prefs"

    fun load(context: Context, chatId: String): ChatAppearanceState {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val prefix = "chat_${chatId}_"
        val themeIndex = prefs.getInt("${prefix}theme_idx", 0).coerceIn(0, chatBubbleThemes.lastIndex)
        val modeName = prefs.getString("${prefix}bg_mode", ChatBgMode.DEFAULT.name)
        val mode = ChatBgMode.entries.firstOrNull { it.name == modeName } ?: ChatBgMode.DEFAULT
        val colorId = prefs.getString("${prefix}bg_color", "default") ?: "default"
        val imageUri = prefs.getString("${prefix}bg_image", "") ?: ""
        val dim = prefs.getFloat("${prefix}dim", 0.35f).coerceIn(0f, 0.75f)
        val textBgName = prefs.getString("${prefix}text_bg", TextBackgroundPreset.NONE.name)
        val textBg = TextBackgroundPreset.entries.firstOrNull { it.name == textBgName } ?: TextBackgroundPreset.NONE
        return ChatAppearanceState(
            themeIndex = themeIndex,
            bgMode = mode,
            bgColorId = colorId,
            bgImageUri = imageUri,
            overlayDim = dim,
            incomingTextBgPreset = textBg
        )
    }

    fun save(context: Context, chatId: String, state: ChatAppearanceState) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val prefix = "chat_${chatId}_"
        prefs.edit()
            .putInt("${prefix}theme_idx", state.themeIndex)
            .putString("${prefix}bg_mode", state.bgMode.name)
            .putString("${prefix}bg_color", state.bgColorId)
            .putString("${prefix}bg_image", state.bgImageUri)
            .putFloat("${prefix}dim", state.overlayDim)
            .putString("${prefix}text_bg", state.incomingTextBgPreset.name)
            .apply()
    }

    fun copyPickedPhotoToInternal(context: Context, chatId: String, uri: Uri): String {
        return try {
            val safeId = chatId.replace(Regex("[^A-Za-z0-9_]"), "_")
            val destFile = File(context.filesDir, "chat_bg_${safeId}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(destFile).toString()
        } catch (_: Exception) {
            uri.toString()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatCustomizationSheet(
    chatId: String,
    currentSettings: ChatAppearanceState,
    onUpdateSettings: (ChatAppearanceState) -> Unit,
    onApplyToAllChats: ((ChatAppearanceState) -> Unit)? = null,
    isMuted: Boolean = false,
    onToggleMute: (() -> Unit)? = null,
    onReportChat: ((String) -> Unit)? = null,
    isBlocked: Boolean = false,
    onBlockUser: (() -> Unit)? = null,
    onUnblockUser: (() -> Unit)? = null,
    onDeleteChat: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showReportReasonDialog by remember { mutableStateOf(false) }

    val customPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedUri = ChatAppearanceStore.copyPickedPhotoToInternal(context, chatId, uri)
            onUpdateSettings(
                currentSettings.copy(
                    bgMode = ChatBgMode.CUSTOM_PHOTO,
                    bgImageUri = savedUri
                )
            )
            Toast.makeText(context, "Chat photo background applied!", Toast.LENGTH_SHORT).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("chat_customization_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Chat Background & Theme", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            // 1. Natural Resources Photos
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Forest, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("Natural Resources Photos", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(naturalResourceWallpapers, key = { it.id }) { item ->
                        val isSelected = currentSettings.bgMode == ChatBgMode.NATURE &&
                                currentSettings.bgImageUri == item.imageUrl
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(84.dp)
                                .clickable {
                                    onUpdateSettings(
                                        currentSettings.copy(
                                            bgMode = ChatBgMode.NATURE,
                                            bgImageUri = item.imageUrl
                                        )
                                    )
                                }
                                .testTag("chat_nature_bg_${item.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 84.dp, height = 112.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                            ) {
                                AsyncImage(
                                    model = item.imageUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.title,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Your Own Photo from Phone
            OutlinedButton(
                onClick = {
                    customPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("chat_pick_own_photo_btn")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Your Own Photo from Phone", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }

            // Dimming Slider when photo is active
            if (currentSettings.bgMode == ChatBgMode.NATURE || currentSettings.bgMode == ChatBgMode.CUSTOM_PHOTO) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Background Photo Dimming", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("${(currentSettings.overlayDim * 100).toInt()}%", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = currentSettings.overlayDim,
                        onValueChange = { onUpdateSettings(currentSettings.copy(overlayDim = it)) },
                        valueRange = 0f..0.75f
                    )
                }
            }

            // 3. Background Solid Colors
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Background Colors", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(chatColorBackgrounds, key = { it.id }) { colorBg ->
                        val isSelected = currentSettings.bgMode == ChatBgMode.COLOR &&
                                currentSettings.bgColorId == colorBg.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(64.dp)
                                .clickable {
                                    onUpdateSettings(
                                        currentSettings.copy(
                                            bgMode = ChatBgMode.COLOR,
                                            bgColorId = colorBg.id
                                        )
                                    )
                                }
                                .testTag("chat_color_bg_${colorBg.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colorBg.color)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = if (colorBg.isLight) Color.Black else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = colorBg.title,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. Message Bubble Theme
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Message Bubble Theme", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(chatBubbleThemes.indices.toList()) { idx ->
                        val (name, brush) = chatBubbleThemes[idx]
                        val selected = currentSettings.themeIndex == idx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .clickable {
                                    onUpdateSettings(currentSettings.copy(themeIndex = idx))
                                }
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = if (selected) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(brush)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // 5. Chat Text Background Color (for incoming messages)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Chat Message Text Background", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TextBackgroundPreset.entries) { preset ->
                        val selected = currentSettings.incomingTextBgPreset == preset
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateSettings(currentSettings.copy(incomingTextBgPreset = preset)) },
                            label = { Text(preset.label, fontSize = 11.sp) }
                        )
                    }
                }
            }

            // Actions Row: Apply to All & Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onUpdateSettings(ChatAppearanceState())
                        Toast.makeText(context, "Reset chat background to default", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", fontSize = 12.sp)
                }

                if (onApplyToAllChats != null) {
                    Button(
                        onClick = {
                            onApplyToAllChats(currentSettings)
                            Toast.makeText(context, "Applied background & theme to all chats!", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply to All", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (onToggleMute != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                ListItem(
                    headlineContent = {
                        Text(if (isMuted) "Unmute Notifications" else "Mute Notifications")
                    },
                    leadingContent = {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier
                        .clickable {
                            onToggleMute()
                            onDismiss()
                        }
                        .testTag("chat_mute_toggle_item")
                )
            }

            if (onBlockUser != null && onUnblockUser != null && onDeleteChat != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                if (isBlocked) {
                    ListItem(
                        headlineContent = { Text("Unblock User", color = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.clickable {
                            onUnblockUser()
                            onDismiss()
                        }
                    )
                } else {
                    ListItem(
                        headlineContent = { Text("Block User", color = MaterialTheme.colorScheme.error) },
                        modifier = Modifier.clickable {
                            onBlockUser()
                            onDismiss()
                        }
                    )
                }
                ListItem(
                    headlineContent = { Text("Delete Chat", color = MaterialTheme.colorScheme.error) },
                    modifier = Modifier.clickable {
                        onDeleteChat()
                        onDismiss()
                    }
                )
            }

            if (onReportChat != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                ListItem(
                    headlineContent = { Text("Report User / Conversation", color = MaterialTheme.colorScheme.error) },
                    leadingContent = {
                        Icon(Icons.Default.Report, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    },
                    modifier = Modifier
                        .clickable { showReportReasonDialog = true }
                        .testTag("chat_report_item")
                )
            }
        }
    }

    if (showReportReasonDialog && onReportChat != null) {
        val reasons = listOf(
            "Harassment or Bullying",
            "Spam or Scam",
            "Inappropriate Content",
            "Impersonation or Fake Account"
        )
        AlertDialog(
            onDismissRequest = { showReportReasonDialog = false },
            title = { Text("Report Conversation", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Select a reason for reporting this conversation to LYVEL Moderation:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    reasons.forEach { reason ->
                        OutlinedButton(
                            onClick = {
                                showReportReasonDialog = false
                                onReportChat(reason)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(reason)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showReportReasonDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
