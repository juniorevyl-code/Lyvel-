package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.Reel
import com.example.ui.components.HeartBurstAnimation
import com.example.ui.components.LyvelAvatar
import com.example.ui.components.LyvelVideoPlayer
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LyvelCyan
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.lyvelTextBackground
import com.example.ui.viewmodel.LyvelViewModel

enum class ReelsFeedFilter {
    FOR_YOU,
    OFFLINE
}

@Composable
fun ReelsScreen(
    viewModel: LyvelViewModel,
    onUserClick: (String) -> Unit,
    initialFilter: ReelsFeedFilter = ReelsFeedFilter.FOR_YOU,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(initialFilter) }

    LaunchedEffect(initialFilter) {
        selectedFilter = initialFilter
    }

    val safeReels = remember(state.reels, state.currentUser.isUnder18) {
        state.reels.filter { viewModel.isSafeForCurrentUser(it) }
    }
    val offlineReels = remember(safeReels, state.offlineSavedItems) {
        val offlineIds = state.offlineSavedItems.map { it.id }.toSet()
        safeReels.filter { reel ->
            reel.isSaved ||
                reel.isOfflineReady() ||
                reel.id in offlineIds ||
                reel.id.removePrefix("reel_") in offlineIds
        }
    }

    val displayedReels = if (selectedFilter == ReelsFeedFilter.FOR_YOU) safeReels else offlineReels

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("short_videos_screen")
    ) {
        if (displayedReels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (selectedFilter == ReelsFeedFilter.OFFLINE) {
                        Icons.Outlined.DownloadForOffline
                    } else {
                        Icons.Default.MusicNote
                    },
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (selectedFilter == ReelsFeedFilter.OFFLINE) {
                        "No Offline Reels Saved Yet"
                    } else {
                        "No Short Videos Yet"
                    },
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (selectedFilter == ReelsFeedFilter.OFFLINE) {
                        "Tap Save Offline on any Reel to watch it anytime without internet."
                    } else {
                        "Upload a video from Home (+) to watch it play here."
                    },
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                if (selectedFilter == ReelsFeedFilter.OFFLINE && safeReels.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { selectedFilter = ReelsFeedFilter.FOR_YOU },
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Browse Reels", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else if (selectedFilter == ReelsFeedFilter.FOR_YOU && !state.connectionStatus.isDeviceOnline && offlineReels.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { selectedFilter = ReelsFeedFilter.OFFLINE },
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelCyan),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Watch ${offlineReels.size} Saved Offline", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            key(selectedFilter) {
                val pagerState = rememberPagerState(pageCount = { displayedReels.size })
                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val reel = displayedReels[page]
                    val isCurrentPage = pagerState.currentPage == page
                    ReelItemPage(
                        reel = reel,
                        autoPlay = isCurrentPage,
                        isSavingOffline = reel.id in state.offlineSavingIds,
                        onLikeClick = { viewModel.toggleLikeReel(reel.id) },
                        onCommentClick = { viewModel.setSelectedReelComments(reel) },
                        onRepostClick = {
                            viewModel.toggleRepostReel(reel.id)
                            Toast.makeText(
                                context,
                                if (!reel.isReposted) "Reposted reel to your profile" else "Repost removed",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onShareClick = {
                            viewModel.shareReel(reel.id)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "@${reel.creatorName} on LYVEL Reels: ${reel.description}"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Reel via LYVEL"))
                        },
                        onSaveOfflineClick = {
                            val wasSaved = reel.isSaved
                            viewModel.toggleSaveReelOffline(context, reel)
                            Toast.makeText(
                                context,
                                if (wasSaved) "Removed from Offline Saves" else "Saving Reel for offline viewing...",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onFollowClick = { viewModel.toggleFollowCreator(reel.creatorId) },
                        onUserClick = { onUserClick(reel.creatorId) },
                        onVideoViewed = { viewModel.recordReelView(reel.id) }
                    )
                }
            }
        }

        // Top Overlay Switcher: For You | Offline (count) + Views / Offline status
        val activeReelIndex = if (displayedReels.isNotEmpty()) 0 else -1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReelsModePill(
                    label = "For You",
                    selected = selectedFilter == ReelsFeedFilter.FOR_YOU,
                    onClick = { selectedFilter = ReelsFeedFilter.FOR_YOU },
                    modifier = Modifier.testTag("reels_for_you_tab")
                )
                ReelsModePill(
                    label = "Offline (${offlineReels.size})",
                    selected = selectedFilter == ReelsFeedFilter.OFFLINE,
                    onClick = { selectedFilter = ReelsFeedFilter.OFFLINE },
                    modifier = Modifier.testTag("reels_offline_tab")
                )
            }

            if (!state.connectionStatus.isDeviceOnline) {
                Surface(
                    color = Color(0xFFB45309).copy(alpha = 0.85f),
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = "Offline Mode",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Offline",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            } else if (activeReelIndex >= 0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = CircleShape
                ) {
                    Text(
                        text = "Reels",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Interactive Comments Modal Sheet for Reels
        state.selectedReelComments?.let { activeReel ->
            ReelCommentsSheet(
                reel = activeReel,
                currentUser = state.currentUser,
                onDismiss = { viewModel.setSelectedReelComments(null) },
                onAddComment = { text ->
                    viewModel.addReelComment(activeReel.id, text)
                },
                onAddReply = { commentId, text ->
                    viewModel.addReelCommentReply(activeReel.id, commentId, text)
                }
            )
        }
    }
}

@Composable
private fun ReelsModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) LyvelSunsetCoral else Color.Black.copy(alpha = 0.52f),
        shape = CircleShape,
        modifier = modifier.heightIn(min = 34.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ReelItemPage(
    reel: Reel,
    autoPlay: Boolean,
    isSavingOffline: Boolean,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onRepostClick: () -> Unit,
    onShareClick: () -> Unit,
    onSaveOfflineClick: () -> Unit,
    onFollowClick: () -> Unit,
    onUserClick: () -> Unit,
    onVideoViewed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showHeartBurst by remember { mutableStateOf(false) }
    var isExpanded by remember { mutableStateOf(false) }

    val playableSource = remember(reel.videoUrl, reel.localVideoPath) {
        reel.playableVideoSource()
    }
    val thumbnailSource = remember(reel.videoThumbnailUrl, reel.localThumbnailPath) {
        reel.displayThumbnailSource()
    }

    if (playableSource.isNullOrBlank() && autoPlay) {
        LaunchedEffect(reel.id, autoPlay) {
            onVideoViewed()
        }
    }

    // Vinyl spinning rotation
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl_spin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_rotation"
    )

    val likeScale by animateFloatAsState(
        targetValue = if (reel.isLiked) 1.25f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "reel_like_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(reel.id) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!reel.isLiked) onLikeClick()
                        showHeartBurst = true
                    }
                )
            }
    ) {
        // Fullscreen Video Player (prefers offline cached file when saved) or Thumbnail
        if (!playableSource.isNullOrBlank()) {
            LyvelVideoPlayer(
                videoUrl = playableSource,
                autoPlay = autoPlay,
                initiallyMuted = false,
                showNativeController = false,
                onFirstPlaybackStarted = onVideoViewed,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                    url = thumbnailSource,
                    maxWidth = 720
                ),
                contentDescription = "Reel Content",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Gradient Vignette Overlays
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f))
                    )
                )
        )

        // Heart Burst Animation on Double Tap
        HeartBurstAnimation(
            visible = showHeartBurst,
            onAnimationEnd = { showHeartBurst = false },
            modifier = Modifier.align(Alignment.Center)
        )

        // Right-side Action Column
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Creator Avatar with Follow badge
            Box(contentAlignment = Alignment.BottomCenter) {
                LyvelAvatar(
                    avatarUrl = reel.creatorAvatar,
                    size = 46.dp,
                    isVerified = reel.isCreatorVerified,
                    onClick = onUserClick
                )
                if (!reel.isFollowing) {
                    Box(
                        modifier = Modifier
                            .offset(y = 6.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(LyvelSunsetCoral)
                            .clickable { onFollowClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Follow",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Like
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onLikeClick,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("reel_like_${reel.id}")
                ) {
                    Icon(
                        imageVector = if (reel.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Like Reel",
                        tint = if (reel.isLiked) LyvelSunsetCoral else Color.White,
                        modifier = Modifier
                            .size(28.dp)
                            .scale(likeScale)
                    )
                }
                Text(
                    text = "${reel.likesCount}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Comment
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onCommentClick,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("reel_comment_${reel.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Reel Comments",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = "${reel.commentsCount}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Repost
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onRepostClick,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("reel_repost_${reel.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = "Repost Reel",
                        tint = if (reel.isReposted) LyvelCyan else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = "${reel.repostsCount}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Share
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("reel_share_${reel.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share Reel",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = "${reel.sharesCount}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Save Offline
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onSaveOfflineClick,
                    enabled = !isSavingOffline,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("reel_save_offline_${reel.id}")
                ) {
                    if (isSavingOffline) {
                        CircularProgressIndicator(
                            color = LyvelCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = when {
                                reel.isOfflineReady() -> Icons.Filled.DownloadDone
                                reel.isSaved -> Icons.Filled.Bookmark
                                else -> Icons.Outlined.BookmarkBorder
                            },
                            contentDescription = "Save Reel Offline",
                            tint = when {
                                reel.isOfflineReady() -> Color(0xFF22C55E)
                                reel.isSaved -> LyvelSunsetCoral
                                else -> Color.White
                            },
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Text(
                    text = when {
                        isSavingOffline -> "Saving"
                        reel.isOfflineReady() -> "Offline"
                        reel.isSaved -> "Saved"
                        else -> "Save"
                    },
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Rotating Vinyl Sound Disc
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF222222))
                    .rotate(rotation)
                    .clickable {
                        Toast.makeText(context, "Audio track: ${reel.musicTitle}", Toast.LENGTH_SHORT).show()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "Audio Disc",
                    tint = LyvelSunsetCoral,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Bottom Left Creator & Caption Details
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.78f)
                .padding(start = 16.dp, bottom = 84.dp)
        ) {
            // Optional Learn / Offline Ready / Views Pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                if (reel.learnCategory != null) {
                    Surface(
                        color = LyvelCyan.copy(alpha = 0.25f),
                        shape = CircleShape
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = LyvelCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Learn • ${reel.learnCategory.replaceFirstChar { it.uppercase() }}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                if (reel.isOfflineReady()) {
                    Surface(
                        color = Color(0xFF22C55E).copy(alpha = 0.25f),
                        shape = CircleShape,
                        modifier = Modifier.testTag("reel_offline_ready_${reel.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OfflinePin,
                                contentDescription = "Offline Ready",
                                tint = Color(0xFF4ADE80),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Offline Ready",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.48f),
                    shape = CircleShape
                ) {
                    Text(
                        text = "${formatReelCompactCount(reel.viewsCount)} views",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Creator Handle & Follow pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "@${reel.creatorName}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.clickable { onUserClick() }
                )

                if (!reel.isFollowing) {
                    OutlinedButton(
                        onClick = onFollowClick,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(26.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text(text = "Follow", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.height(24.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(text = "Following", fontSize = 10.sp, color = Color.White)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Caption
            val appearance = LocalLyvelAppearance.current
            Text(
                text = reel.description,
                fontSize = 13.sp,
                color = appearance.resolveTextColor(Color.White),
                lineHeight = 17.sp,
                maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                modifier = Modifier
                    .lyvelTextBackground()
                    .clickable { isExpanded = !isExpanded }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Music Ticker Pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.5f),
                modifier = Modifier.clickable {
                    Toast.makeText(context, "Audio track: ${reel.musicTitle} by ${reel.musicArtist}", Toast.LENGTH_SHORT).show()
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${reel.musicTitle} • ${reel.musicArtist}",
                        fontSize = 11.sp,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun formatReelCompactCount(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f).removeSuffix(".0M").let {
            if (it.endsWith("M")) it else "${it}M"
        }
        count >= 1_000 -> "${count / 1000}k"
        else -> "$count"
    }
}
