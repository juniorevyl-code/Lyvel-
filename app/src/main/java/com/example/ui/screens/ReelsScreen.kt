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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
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
import com.example.ui.components.LyvelAvatar
import com.example.ui.components.LyvelVideoPlayer
import com.example.ui.components.PositionedHeartBurst
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LyvelCyan
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.lyvelTextBackground
import com.example.ui.viewmodel.LyvelViewModel
import kotlinx.coroutines.launch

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .testTag("short_videos_screen")
    ) {
        if (safeReels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No Short Videos Yet",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Upload a video from Home (+) to watch it play here.",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { safeReels.size })
            VerticalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                key = { safeReels[it].id },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val reel = safeReels[page]
                val isCurrentPage = !pagerState.isScrollInProgress && pagerState.settledPage == page
                ReelItemPage(
                    reel = reel,
                    autoPlay = isCurrentPage,
                    isSavingOffline = reel.id in state.offlineSavingIds,
                    onLikeClick = { viewModel.toggleLikeReel(reel.id) },
                    onDoubleTapLike = { viewModel.likeReelOnly(reel.id) },
                    onCommentClick = { viewModel.setSelectedReelComments(reel) },
                    onRepostClick = {
                        viewModel.toggleRepostReel(reel.id)
                        Toast.makeText(
                            context,
                            if (!reel.isReposted) "Reposted short video to your profile" else "Repost removed",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onShareClick = {
                        viewModel.shareReel(reel.id)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "@${reel.creatorName} on LYVEL Short Videos: ${reel.description}"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Short Video via LYVEL"))
                    },
                    onSaveOfflineClick = {
                        val wasSaved = reel.isSaved
                        viewModel.toggleSaveReelOffline(context, reel)
                        Toast.makeText(
                            context,
                            if (wasSaved) "Removed from Offline Saves" else "Saving Short Video for offline viewing...",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onFollowClick = { viewModel.toggleFollowCreator(reel.creatorId) },
                    onUserClick = { onUserClick(reel.creatorId) },
                    onVideoViewed = { viewModel.recordReelView(reel.id) }
                )
            }
        }

        // Top Overlay Header: Clean Short Videos Label safely below status bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.52f),
                shape = CircleShape,
                modifier = Modifier.testTag("reels_for_you_tab")
            ) {
                Text(
                    text = "Short Videos",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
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
            }
        }

        // Interactive Comments Modal Sheet for Reels
        val followingIds = remember(state.creators) {
            state.creators.filter { it.isFollowing }.map { it.id }.toSet()
        }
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
                },
                followingIds = followingIds,
                onFollowClick = { authorId -> viewModel.toggleFollowCreator(authorId) },
                onLikeCommentClick = { commentId -> viewModel.toggleLikeComment(activeReel.id, commentId) }
            )
        }
    }
}

private data class TapHeartBurst(
    val id: Long,
    val offset: Offset
)

@Composable
private fun ReelItemPage(
    reel: Reel,
    autoPlay: Boolean,
    isSavingOffline: Boolean,
    onLikeClick: () -> Unit,
    onDoubleTapLike: () -> Unit,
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
    val coroutineScope = rememberCoroutineScope()
    var heartBursts by remember(reel.id) { mutableStateOf<List<TapHeartBurst>>(emptyList()) }
    var nextBurstId by remember(reel.id) { mutableLongStateOf(0L) }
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

    val likeButtonScale = remember(reel.id) { Animatable(1f) }
    var lastObservedLiked by remember(reel.id) { mutableStateOf(reel.isLiked) }

    LaunchedEffect(reel.isLiked) {
        if (lastObservedLiked != reel.isLiked) {
            lastObservedLiked = reel.isLiked
            if (!likeButtonScale.isRunning) {
                likeButtonScale.snapTo(1f)
                likeButtonScale.animateTo(
                    targetValue = if (reel.isLiked) 1.38f else 0.85f,
                    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
                )
                likeButtonScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessHigh
                    )
                )
            }
        }
    }

    val currentOnDoubleTapLike by rememberUpdatedState(onDoubleTapLike)
    val handleDoubleTapAt: (Offset) -> Unit = { tapOffset ->
        nextBurstId += 1L
        heartBursts = heartBursts + TapHeartBurst(id = nextBurstId, offset = tapOffset)
        currentOnDoubleTapLike()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Fullscreen Video Player only when page is active; thumbnail otherwise to prevent offscreen stray corner players
        if (!playableSource.isNullOrBlank() && autoPlay) {
            LyvelVideoPlayer(
                videoUrl = playableSource,
                autoPlay = true,
                initiallyMuted = false,
                showNativeController = false,
                onFirstPlaybackStarted = onVideoViewed,
                onDoubleTap = handleDoubleTapAt,
                modifier = Modifier.fillMaxSize()
            )
        } else if (thumbnailSource.isNotBlank()) {
            AsyncImage(
                model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                    url = thumbnailSource,
                    maxWidth = 720
                ),
                contentDescription = "Short Video Content",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(reel.id) {
                        detectTapGestures(onDoubleTap = handleDoubleTapAt)
                    }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(reel.id) {
                        detectTapGestures(onDoubleTap = handleDoubleTapAt)
                    }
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

        // Heart Burst Animations at Double-Tap Coordinates
        heartBursts.forEach { burst ->
            key(burst.id) {
                PositionedHeartBurst(
                    tapOffset = burst.offset,
                    onAnimationEnd = {
                        heartBursts = heartBursts.filterNot { it.id == burst.id }
                    }
                )
            }
        }

        // Right-side Action Column
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                    onClick = {
                        coroutineScope.launch {
                            likeButtonScale.snapTo(1f)
                            likeButtonScale.animateTo(
                                targetValue = 1.38f,
                                animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing)
                            )
                            likeButtonScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessHigh
                                )
                            )
                        }
                        onLikeClick()
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("reel_like_${reel.id}")
                ) {
                    Icon(
                        imageVector = if (reel.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Like Short Video",
                        tint = if (reel.isLiked) LyvelSunsetCoral else Color.White,
                        modifier = Modifier
                            .size(28.dp)
                            .scale(likeButtonScale.value)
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
                        contentDescription = "Short Video Comments",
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
                        contentDescription = "Repost Short Video",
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
                        contentDescription = "Share Short Video",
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
                            contentDescription = "Save Short Video Offline",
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
