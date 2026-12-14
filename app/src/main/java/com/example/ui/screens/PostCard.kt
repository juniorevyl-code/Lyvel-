package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.model.Post
import com.example.ui.components.HeartBurstAnimation
import com.example.ui.components.LyvelAvatar
import com.example.ui.components.LyvelVideoPlayer
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LyvelCyan
import com.example.ui.theme.LyvelFontPreset
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.TextBackgroundPreset
import com.example.ui.theme.lyvelTextBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCard(
    post: Post,
    currentUserId: String,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onRepostClick: () -> Unit,
    onSaveClick: () -> Unit,
    onUserClick: (String) -> Unit,
    onReportClick: (String, String) -> Unit,
    onDeleteClick: (String) -> Unit,
    onEditClick: (postId: String, caption: String, hashtags: List<String>, location: String?, fontPreset: String?, textBackgroundPreset: String?, learnCategory: String?) -> Unit = { _, _, _, _, _, _, _ -> },
    onShareClick: () -> Unit = {},
    onPostViewed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showHeartBurst by remember { mutableStateOf(false) }
    var isCaptionExpanded by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showEditPostDialog by remember { mutableStateOf(false) }
    var showFullscreenVideo by remember { mutableStateOf(false) }
    val isVideoPost = post.type == "video" || !post.videoUrl.isNullOrBlank()
    val isOwnPost = post.authorId == currentUserId || post.authorId == "user_me"
    val primaryMedia = remember(post.mediaUrl, post.localMediaPath) { post.displayMediaSource() }
    val isTextOnlyPost = !isVideoPost && (post.type == "text" || primaryMedia.isBlank())
    val allMedia = remember(primaryMedia, post.additionalMediaUrls) { listOf(primaryMedia) + post.additionalMediaUrls }
    val hasOfflineCache = remember(post.localMediaPath, post.localVideoPath) {
        (!post.localMediaPath.isNullOrBlank() && java.io.File(post.localMediaPath).exists()) ||
            (!post.localVideoPath.isNullOrBlank() && java.io.File(post.localVideoPath).exists())
    }
    val pagerState = rememberPagerState(pageCount = { allMedia.size })

    if (!isVideoPost) {
        LaunchedEffect(post.id) {
            onPostViewed()
        }
    }

    // Like button bounce animation
    val likeScale by animateFloatAsState(
        targetValue = if (post.isLiked) 1.25f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "like_scale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(bottom = 12.dp)
            .testTag("post_card_${post.id}")
    ) {
        // Author Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.clickable { onUserClick(post.authorId) }
            ) {
                LyvelAvatar(
                    avatarUrl = post.authorAvatar,
                    size = 40.dp,
                    isVerified = post.isAuthorVerified
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = post.authorName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isVideoPost) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = "Video Post",
                                tint = LyvelSunsetCoral,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    val learnBadge = remember(post.learnCategory, post.hashtags) {
                        when (post.resolvedLearnCategory()) {
                            "kcse" -> "KCSE"
                            "kiswahili" -> "Kiswahili"
                            "maths" -> "Maths"
                            "school" -> "School"
                            "business" -> "Business"
                            "farming" -> "Farming"
                            "tech" -> "Tech"
                            else -> null
                        }
                    }
                    if (learnBadge != null || post.location != null || hasOfflineCache) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (learnBadge != null) {
                                Surface(
                                    color = LyvelCyan.copy(alpha = 0.16f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "School • $learnBadge",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LyvelCyan,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (hasOfflineCache) {
                                Surface(
                                    color = Color(0xFF22C55E).copy(alpha = 0.16f),
                                    shape = CircleShape
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.OfflinePin,
                                            contentDescription = "Offline Ready",
                                            tint = Color(0xFF16A34A),
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Offline",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF16A34A)
                                        )
                                    }
                                }
                            }
                            if (post.location != null) {
                                Text(
                                    text = post.location,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isOwnPost) {
                    IconButton(
                        onClick = { onDeleteClick(post.id) },
                        modifier = Modifier.testTag("post_delete_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Remove Post",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                IconButton(
                    onClick = { showOptionsMenu = true },
                    modifier = Modifier.testTag("post_options_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Post Options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val appearance = LocalLyvelAppearance.current
        val postFontPreset = remember(post.fontPreset, appearance.fontPreset) {
            LyvelFontPreset.fromName(post.fontPreset ?: appearance.fontPreset.name)
        }
        val postTextBgPreset = remember(post.textBackgroundPreset) {
            TextBackgroundPreset.entries.firstOrNull { it.name == post.textBackgroundPreset }
        }

        // Media Content: Video Player for video posts, Styled Card for text posts, Image Pager for photo posts
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clipToBounds()
                .background(Color.Black)
                .pointerInput(post.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (!post.isLiked) onLikeClick()
                            showHeartBurst = true
                        }
                    )
                }
        ) {
            if (isVideoPost) {
                val playableUrl = post.playableVideoSource()?.takeIf { it.isNotBlank() } ?: primaryMedia
                LyvelVideoPlayer(
                    videoUrl = playableUrl,
                    autoPlay = false,
                    initiallyMuted = false,
                    showNativeController = false,
                    showCompactFeedControls = true,
                    onFullscreenClick = { showFullscreenVideo = true },
                    onFirstPlaybackStarted = onPostViewed,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isTextOnlyPost) {
                val cardBgPreset = postTextBgPreset?.takeIf { it != TextBackgroundPreset.NONE }
                val cardBrush = remember(cardBgPreset) {
                    if (cardBgPreset != null) {
                        Brush.linearGradient(listOf(cardBgPreset.baseColor, cardBgPreset.baseColor.copy(alpha = 0.85f)))
                    } else {
                        Brush.linearGradient(listOf(Color(0xFFE94057), Color(0xFF9D4EDD)))
                    }
                }
                val cardTextColor = cardBgPreset?.forcedTextColor ?: Color.White
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(cardBrush)
                        .padding(24.dp)
                        .testTag("text_post_card_${post.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = post.caption,
                        color = cardTextColor,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = postFontPreset.fontFamily,
                        textAlign = TextAlign.Center,
                        lineHeight = 30.sp
                    )
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    AsyncImage(
                        model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                            url = allMedia[page],
                            maxWidth = 1080
                        ),
                        contentDescription = "Post Media",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Carousel dots indicator
                if (allMedia.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(allMedia.size) { index ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == index) 7.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (pagerState.currentPage == index) LyvelSunsetCoral else Color.White.copy(alpha = 0.5f)
                                    )
                            )
                        }
                    }
                }
            }

            // Bursting Heart
            HeartBurstAnimation(
                visible = showHeartBurst,
                onAnimationEnd = { showHeartBurst = false },
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Interactive Action Icons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onLikeClick,
                    modifier = Modifier.testTag("post_like_button_${post.id}")
                ) {
                    Icon(
                        imageVector = if (post.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (post.isLiked) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .size(26.dp)
                            .scale(likeScale)
                    )
                }

                IconButton(
                    onClick = onCommentClick,
                    modifier = Modifier.testTag("post_comment_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comment",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onRepostClick,
                    modifier = Modifier.testTag("post_repost_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = "Repost",
                        tint = if (post.isReposted) LyvelCyan else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.testTag("post_share_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            IconButton(
                onClick = onSaveClick,
                modifier = Modifier.testTag("post_save_button_${post.id}")
            ) {
                Icon(
                    imageVector = if (post.isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = "Save",
                    tint = if (post.isSaved) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Real-time Views & Likes Count
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = "Views",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (post.viewsCount == 1L) "1 view" else "${post.viewsCount} views",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("post_views_${post.id}")
                )
            }
            Text(
                text = "•",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (post.likesCount == 1) "1 like" else "${post.likesCount} likes",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Caption with hashtags & custom font / background
        val captionColor = postTextBgPreset?.forcedTextColor
            ?: appearance.resolveTextColor(MaterialTheme.colorScheme.onSurface)
        val captionOverrideBg = postTextBgPreset?.let { preset ->
            if (preset == TextBackgroundPreset.NONE) Color.Transparent else preset.baseColor.copy(alpha = 0.88f)
        }
        val captionString = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = captionColor)) {
                append("${post.authorName} ")
            }
            withStyle(SpanStyle(color = captionColor)) {
                append(post.caption)
            }
        }

        Box(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 2.dp)
                .lyvelTextBackground(overrideColor = captionOverrideBg)
                .clickable { isCaptionExpanded = !isCaptionExpanded }
        ) {
            Text(
                text = captionString,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontFamily = postFontPreset.fontFamily,
                maxLines = if (isCaptionExpanded) Int.MAX_VALUE else 2
            )
        }

        // Comments Count Link
        if (post.commentsCount > 0) {
            Text(
                text = if (post.commentsCount == 1) "View 1 comment" else "View all ${post.commentsCount} comments",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 3.dp)
                    .clickable { onCommentClick() }
            )
        }

        // Options Modal Sheet
        if (showOptionsMenu) {
            ModalBottomSheet(
                onDismissRequest = { showOptionsMenu = false },
                sheetState = rememberModalBottomSheetState()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Post Actions",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    ListItem(
                        headlineContent = { Text("Report Post") },
                        supportingContent = { Text("Flag inappropriate or spam content") },
                        modifier = Modifier.clickable {
                            showOptionsMenu = false
                            onReportClick(post.id, "Inappropriate Content / Policy Violation")
                        }
                    )

                    ListItem(
                        headlineContent = { Text(if (post.isSaved) "Remove from Saved" else "Save to Collection") },
                        modifier = Modifier.clickable {
                            showOptionsMenu = false
                            onSaveClick()
                        }
                    )

                    if (isOwnPost) {
                        ListItem(
                            headlineContent = { Text("Edit Post") },
                            supportingContent = { Text("Update caption, hashtags, or location") },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            modifier = Modifier
                                .clickable {
                                    showOptionsMenu = false
                                    showEditPostDialog = true
                                }
                                .testTag("sheet_edit_post_${post.id}")
                        )

                        ListItem(
                            headlineContent = { Text("Delete Post", color = MaterialTheme.colorScheme.error) },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            modifier = Modifier
                                .clickable {
                                    showOptionsMenu = false
                                    onDeleteClick(post.id)
                                }
                                .testTag("sheet_delete_post_${post.id}")
                        )
                    }
                }
            }
        }

        if (showEditPostDialog) {
            var editCaption by remember(post.id) { mutableStateOf(post.caption) }
            var editHashtags by remember(post.id) { mutableStateOf(post.hashtags.joinToString(" ")) }
            var editLocation by remember(post.id) { mutableStateOf(post.location.orEmpty()) }
            var editFontPreset by remember(post.id) { mutableStateOf(LyvelFontPreset.fromName(post.fontPreset)) }
            var editTextBgPreset by remember(post.id) {
                mutableStateOf(
                    TextBackgroundPreset.entries.firstOrNull { it.name == post.textBackgroundPreset }
                        ?: TextBackgroundPreset.NONE
                )
            }
            var editLearnCategory by remember(post.id) { mutableStateOf(post.learnCategory) }

            AlertDialog(
                onDismissRequest = { showEditPostDialog = false },
                title = { Text("Edit Post", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        OutlinedTextField(
                            value = editCaption,
                            onValueChange = { editCaption = it },
                            label = { Text("Caption / Text") },
                            textStyle = LocalTextStyle.current.copy(fontFamily = editFontPreset.fontFamily),
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_post_caption_input")
                        )
                        Text(
                            text = "Font Style",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(LyvelFontPreset.entries) { preset ->
                                FilterChip(
                                    selected = editFontPreset == preset,
                                    onClick = { editFontPreset = preset },
                                    label = {
                                        Text(
                                            text = preset.label,
                                            fontSize = 11.sp,
                                            fontFamily = preset.fontFamily
                                        )
                                    },
                                    modifier = Modifier.testTag("edit_post_font_${preset.name.lowercase()}")
                                )
                            }
                        }
                        Text(
                            text = "Text Background",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(TextBackgroundPreset.entries) { preset ->
                                FilterChip(
                                    selected = editTextBgPreset == preset,
                                    onClick = { editTextBgPreset = preset },
                                    label = { Text(preset.label, fontSize = 11.sp) },
                                    modifier = Modifier.testTag("edit_post_textbg_${preset.name.lowercase()}")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = editHashtags,
                            onValueChange = { editHashtags = it },
                            label = { Text("Hashtags") },
                            placeholder = { Text("#lyvel #share") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_post_hashtags_input")
                        )
                        OutlinedTextField(
                            value = editLocation,
                            onValueChange = { editLocation = it },
                            label = { Text("Location (Optional)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_post_location_input")
                        )
                        Text(
                            text = "School Topic Tag (Optional)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(com.example.data.LyvelSchoolData.subjectTagOptions) { (key, label) ->
                                FilterChip(
                                    selected = editLearnCategory == key,
                                    onClick = { editLearnCategory = key },
                                    label = { Text(label, fontSize = 11.sp) },
                                    modifier = Modifier.testTag("edit_post_topic_${key ?: "none"}")
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val parsedTags = editHashtags.split(" ")
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                            onEditClick(
                                post.id,
                                editCaption,
                                parsedTags,
                                editLocation.ifBlank { null },
                                editFontPreset.name,
                                editTextBgPreset.name,
                                editLearnCategory
                            )
                            showEditPostDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                        modifier = Modifier.testTag("edit_post_save_button")
                    ) {
                        Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditPostDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showFullscreenVideo && isVideoPost) {
            val playableUrl = post.playableVideoSource()?.takeIf { it.isNotBlank() } ?: primaryMedia
            Dialog(
                onDismissRequest = { showFullscreenVideo = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    LyvelVideoPlayer(
                        videoUrl = playableUrl,
                        autoPlay = true,
                        initiallyMuted = false,
                        showNativeController = true,
                        onFirstPlaybackStarted = onPostViewed,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { showFullscreenVideo = false },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .testTag("close_fullscreen_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Fullscreen Video",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
