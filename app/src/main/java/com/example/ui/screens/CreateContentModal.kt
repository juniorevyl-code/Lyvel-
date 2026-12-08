package com.example.ui.screens

import android.widget.Toast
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
import com.example.ui.theme.LyvelSunsetCoral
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
    var selectedType by remember { mutableIntStateOf(0) } // 0: Post, 1: Story, 2: Reel, 3: Live

    // Post Fields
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

    // Live Title
    var liveTitle by remember { mutableStateOf("Live with friends ✨ Ask me anything!") }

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

            // Tab Selector: Post / Story / Reel / Live
            TabRow(
                selectedTabIndex = selectedType,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = LyvelSunsetCoral,
                modifier = Modifier.clip(RoundedCornerShape(10.dp))
            ) {
                listOf("Post", "Story", "Reel", "Live").forEachIndexed { index, title ->
                    Tab(
                        selected = selectedType == index,
                        onClick = { selectedType = index },
                        text = { Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    )
                }
            }

            when (selectedType) {
                0 -> {
                    // New Post View
                    Text("Select Media Preset or Enter URL", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(photoPresets) { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { selectedPhotoUrl = url }
                            )
                        }
                    }

                    // Preview selected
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
                        modifier = Modifier.fillMaxWidth().testTag("create_caption_input")
                    )

                    OutlinedTextField(
                        value = locationText,
                        onValueChange = { locationText = it },
                        label = { Text("Add Location (Optional)") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_location_input")
                    )

                    OutlinedTextField(
                        value = hashtagsText,
                        onValueChange = { hashtagsText = it },
                        label = { Text("Hashtags") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val tags = hashtagsText.split(" ").filter { it.isNotBlank() }
                            viewModel.createPost(
                                caption = captionText.ifBlank { "Sharing a beautiful moment with the Lyvel community! ✨" },
                                mediaUrl = selectedPhotoUrl,
                                hashtags = tags,
                                location = locationText.ifBlank { null }
                            )
                            Toast.makeText(context, "Post shared to your feed!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("publish_post_button")
                    ) {
                        Text("Share Post", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                1 -> {
                    // New Story View
                    Text("Share to 24h Story", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Publish Story (24h)", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                2 -> {
                    // New Reel View
                    Text("Upload Short Video Reel", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = captionText,
                        onValueChange = { captionText = it },
                        label = { Text("Reel description & caption...") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            viewModel.createReel(
                                thumbnailUrl = selectedPhotoUrl,
                                description = captionText.ifBlank { "Fresh new reel clip! Feel the energy ⚡" },
                                hashtags = listOf("lyvelreels", "trending", "explore"),
                                musicTitle = "Lyvel Original Audio"
                            )
                            Toast.makeText(context, "Reel posted to video feed!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Publish Reel", fontWeight = FontWeight.Bold, color = Color.White)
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
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            viewModel.startBroadcast(liveTitle)
                            onDismiss()
                            onStartLive()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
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
