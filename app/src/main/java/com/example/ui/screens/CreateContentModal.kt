package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LocalLyvelAppearanceController
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.TextBackgroundPreset
import com.example.ui.theme.lyvelTextBackground
import com.example.ui.viewmodel.LyvelViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateContentModal(
    viewModel: LyvelViewModel,
    onDismiss: () -> Unit,
    onStartLive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedType by remember { mutableIntStateOf(0) } // 0: Post, 1: Story, 2: Short Video, 3: Live

    val photoPresets = listOf(
        "https://images.unsplash.com/photo-1534447677768-be436bb09401?w=800&auto=format&fit=crop&q=80",
        "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800&auto=format&fit=crop&q=80",
        "https://images.unsplash.com/photo-1518791841217-8f162f1e1131?w=800&auto=format&fit=crop&q=80",
        "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800&auto=format&fit=crop&q=80"
    )
    var selectedPhotoUrl by remember { mutableStateOf(photoPresets[0]) }
    var captionText by remember { mutableStateOf("") }
    var locationText by remember { mutableStateOf("") }
    var hashtagsText by remember { mutableStateOf("#lyvel #moment #vibes") }
    var liveTitle by remember { mutableStateOf("Live broadcast ✨ Ask me anything!") }

    // Android Photo Picker Launcher
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUrl = uri.toString()
            Toast.makeText(context, "Media loaded from phone gallery!", Toast.LENGTH_SHORT).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("create_content_modal")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Create New",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            // Tab Selector: Post / Story / Short Video / Live
            TabRow(
                selectedTabIndex = selectedType,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = LyvelSunsetCoral,
                modifier = Modifier.clip(RoundedCornerShape(10.dp))
            ) {
                listOf("Post", "Story", "Short Video", "Live").forEachIndexed { index, title ->
                    Tab(
                        selected = selectedType == index,
                        onClick = { selectedType = index },
                        text = { Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    )
                }
            }

            // Phone Gallery / Camera Upload Button
            if (selectedType != 3) {
                OutlinedButton(
                    onClick = {
                        mediaPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LyvelSunsetCoral)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Upload Photo or Video from Phone", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Text Background Style Selector (applies across app)
            if (selectedType != 3) {
                val appearance = LocalLyvelAppearance.current
                val appearanceController = LocalLyvelAppearanceController.current
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Text Background Color",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TextBackgroundPreset.entries) { preset ->
                            val selected = appearance.textBackgroundPreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { appearanceController?.setTextBackgroundPreset(preset) },
                                label = { Text(preset.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    if (captionText.isNotBlank()) {
                        Text(
                            text = captionText,
                            fontSize = 13.sp,
                            color = appearance.resolveTextColor(MaterialTheme.colorScheme.onSurface),
                            modifier = Modifier.lyvelTextBackground()
                        )
                    }
                }
            }

            when (selectedType) {
                0 -> {
                    // New Post View
                    AsyncImage(
                        model = selectedPhotoUrl,
                        contentDescription = "Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )

                    OutlinedTextField(
                        value = captionText,
                        onValueChange = { captionText = it },
                        label = { Text("Write a caption...") },
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("create_caption_input")
                    )

                    OutlinedTextField(
                        value = locationText,
                        onValueChange = { locationText = it },
                        label = { Text("Add Location (Optional)") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("create_location_input")
                    )

                    OutlinedTextField(
                        value = hashtagsText,
                        onValueChange = { hashtagsText = it },
                        label = { Text("Hashtags") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val tags = hashtagsText.split(" ").filter { it.isNotBlank() }
                            viewModel.createPost(
                                caption = captionText.ifBlank { "Sharing a moment with the Lyvel community! ✨" },
                                mediaUrl = selectedPhotoUrl,
                                hashtags = tags,
                                location = locationText.ifBlank { null }
                            )
                            Toast.makeText(context, "Post shared to your feed!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("publish_post_button")
                    ) {
                        Text("Share Post", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                1 -> {
                    // New Story View
                    AsyncImage(
                        model = selectedPhotoUrl,
                        contentDescription = "Story Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )

                    OutlinedTextField(
                        value = captionText,
                        onValueChange = { captionText = it },
                        label = { Text("Add text or sticker to story...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            viewModel.createStory(
                                mediaUrl = selectedPhotoUrl,
                                caption = captionText.ifBlank { "Daily vibes on Lyvel ✨" },
                                stickers = listOf("✨ New Story", "🔥 Lyvel Vibe"),
                                musicTrack = "Golden Hour Sound"
                            )
                            Toast.makeText(context, "Story published! Disappears in 24 hours.", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Publish Story (24h)", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                2 -> {
                    // New Short Video View
                    AsyncImage(
                        model = selectedPhotoUrl,
                        contentDescription = "Video Thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )

                    OutlinedTextField(
                        value = captionText,
                        onValueChange = { captionText = it },
                        label = { Text("Short video caption & description...") },
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            viewModel.createReel(
                                thumbnailUrl = selectedPhotoUrl,
                                description = captionText.ifBlank { "Fresh short video clip! Feel the energy ⚡" },
                                hashtags = listOf("lyvelshorts", "trending", "explore"),
                                musicTitle = "Lyvel Original Audio"
                            )
                            Toast.makeText(context, "Short video posted to feed!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Publish Short Video", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                3 -> {
                    // Go Live View
                    Text("Start Live Broadcast", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Broadcast live video to your followers. Live comments and reactions are enabled.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    OutlinedTextField(
                        value = liveTitle,
                        onValueChange = { liveTitle = it },
                        label = { Text("Stream Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            viewModel.startBroadcast(liveTitle)
                            onDismiss()
                            onStartLive()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Go Live Now", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
