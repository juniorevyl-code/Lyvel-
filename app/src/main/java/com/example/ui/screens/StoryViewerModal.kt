package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.Story
import com.example.ui.components.HeartBurstAnimation
import com.example.ui.components.LyvelAvatar
import com.example.ui.components.LyvelVideoPlayer
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LyvelCyan
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.TextBackgroundPreset
import com.example.ui.theme.lyvelTextBackground
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerModal(
    story: Story,
    ghostModeEnabled: Boolean = false,
    onClose: () -> Unit,
    onLikeStory: () -> Unit = {},
    onReaction: (String) -> Unit,
    onReply: (String) -> Unit,
    onNextStory: () -> Unit,
    onPrevStory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPaused by remember { mutableStateOf(false) }
    var progress by remember(story.id) { mutableFloatStateOf(0f) }
    var replyText by remember { mutableStateOf("") }
    var showViewersSheet by remember { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }

    val durationMs = if (story.mediaType == "video") 12_000L else 5_000L

    // Auto advance progress timer
    LaunchedEffect(story.id, isPaused, showViewersSheet) {
        if (!isPaused && !showViewersSheet) {
            val startTime = System.currentTimeMillis() - (progress * durationMs).toLong()
            while (progress < 1f && !isPaused && !showViewersSheet) {
                val elapsed = System.currentTimeMillis() - startTime
                progress = (elapsed / durationMs.toFloat()).coerceIn(0f, 1f)
                if (progress >= 1f) {
                    onNextStory()
                }
                delay(30)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .testTag("story_viewer_modal")
            .pointerInput(story.id) {
                detectTapGestures(
                    onPress = {
                        isPaused = true
                        tryAwaitRelease()
                        isPaused = false
                    },
                    onDoubleTap = {
                        if (!story.isLiked) {
                            onLikeStory()
                        }
                        showHeartBurst = true
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.35f) {
                            onPrevStory()
                        } else if (offset.x > size.width * 0.65f) {
                            onNextStory()
                        }
                    }
                )
            }
    ) {
        // Story Background Media (Photo or Video)
        val playableVideo = story.videoUrl?.takeIf { story.mediaType == "video" && it.isNotBlank() }
        if (playableVideo != null) {
            LyvelVideoPlayer(
                videoUrl = playableVideo,
                autoPlay = !isPaused && !showViewersSheet,
                initiallyMuted = false,
                showNativeController = false,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                    url = story.mediaUrl,
                    maxWidth = 1080
                ),
                contentDescription = "Story Media",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        HeartBurstAnimation(
            visible = showHeartBurst,
            onAnimationEnd = { showHeartBurst = false },
            modifier = Modifier.align(Alignment.Center)
        )

        // Top Gradient Shadow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                    )
                )
        )

        // Bottom Gradient Shadow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                    )
                )
        )

        // Header Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Segment Progress Indicator Bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Author Info & Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    LyvelAvatar(
                        avatarUrl = story.authorAvatar,
                        size = 38.dp,
                        isVerified = story.isAuthorVerified
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = story.authorName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "• ${story.remainingHoursLabel()}",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        if (story.musicTrack != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = story.musicTrack,
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (ghostModeEnabled) {
                        Surface(
                            shape = CircleShape,
                            color = LyvelCyan.copy(alpha = 0.25f),
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .testTag("story_ghost_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = "Ghost Mode Active",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Ghost",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Viewers count pill
                    if (story.viewers.isNotEmpty() || story.viewsCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.45f),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clickable { showViewersSheet = true }
                                .testTag("story_viewers_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = "Story Views",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${story.viewsCount}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("story_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Story",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Mid-screen Stickers and Caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 16.dp, vertical = 104.dp)
        ) {
            val appearance = LocalLyvelAppearance.current
            story.stickers.forEach { sticker ->
                val stickerBg = if (appearance.textBackgroundPreset != TextBackgroundPreset.NONE) {
                    appearance.resolvedTextBackgroundColor
                } else {
                    Color.Black.copy(alpha = 0.6f)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = stickerBg,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = sticker,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = appearance.resolveTextColor(Color.White),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (story.caption.isNotBlank()) {
                Text(
                    text = story.caption,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = appearance.resolveTextColor(Color.White),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .lyvelTextBackground()
                )
            }
        }

        // Bottom Reaction, Like & Reply Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Quick Emojis
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                listOf("❤️", "🔥", "😂", "👏", "😍", "😮").forEach { emoji ->
                    Text(
                        text = emoji,
                        fontSize = 24.sp,
                        modifier = Modifier
                            .clickable { onReaction(emoji) }
                            .padding(4.dp)
                    )
                }
            }

            // Reply + Like Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    placeholder = {
                        Text(
                            "Reply to ${story.authorName}...",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.White.copy(alpha = 0.15f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.15f),
                        focusedBorderColor = Color.White.copy(alpha = 0.45f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("story_reply_input")
                )

                // Like Story Heart Button
                Surface(
                    shape = CircleShape,
                    color = if (story.isLiked) LyvelSunsetCoral.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.15f),
                    modifier = Modifier
                        .height(46.dp)
                        .clickable {
                            onLikeStory()
                            if (!story.isLiked) showHeartBurst = true
                        }
                        .testTag("story_like_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (story.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (story.isLiked) "Unlike Story" else "Like Story",
                            tint = if (story.isLiked) LyvelSunsetCoral else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        if (story.likesCount > 0) {
                            Text(
                                text = "${story.likesCount}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        if (replyText.isNotBlank()) {
                            onReply(replyText)
                            replyText = ""
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(LyvelSunsetCoral)
                        .testTag("story_send_reply_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Reply",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Viewers Bottom Sheet
        if (showViewersSheet) {
            ModalBottomSheet(
                onDismissRequest = { showViewersSheet = false },
                sheetState = rememberModalBottomSheetState()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Story Views (${story.viewsCount})",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(story.viewers) { viewer ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LyvelAvatar(avatarUrl = viewer.avatarUrl, size = 42.dp)
                                Column {
                                    Text(
                                        text = viewer.username,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = viewer.fullName,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

