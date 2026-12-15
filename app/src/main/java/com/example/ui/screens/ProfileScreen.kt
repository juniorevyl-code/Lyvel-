package com.example.ui.screens

import android.widget.Toast
import com.example.media.MediaUploadHelper
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Portrait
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
import com.example.model.Post
import com.example.model.PresenceUtils
import com.example.model.StoryHighlight
import com.example.model.User
import com.example.ui.components.LyvelAvatar
import com.example.ui.theme.AppearanceCustomizationSheet
import com.example.ui.theme.LocalLyvelAppearance
import com.example.ui.theme.LyvelCyan
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.lyvelTextBackground
import com.example.ui.viewmodel.LyvelViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: LyvelViewModel,
    onAdminClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onPostClick: (Post) -> Unit,
    onReelClick: () -> Unit = {},
    onOpenOfflineItem: (com.example.media.OfflineSavedItem) -> Unit = {},
    onNavigateToMessages: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val isViewingOther = state.viewingUserProfile != null
    val targetUser = state.viewingUserProfile ?: state.currentUser

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var followListMode by remember { mutableStateOf<Boolean?>(null) } // true = Followers, false = Following

    if (isViewingOther) {
        BackHandler {
            viewModel.setViewingUserProfile(null)
        }
    }

    LaunchedEffect(isViewingOther) {
        if (isViewingOther && selectedTab > 2) {
            selectedTab = 0
        }
    }

    val nowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            kotlinx.coroutines.delay(10_000L)
            value = System.currentTimeMillis()
        }
    }

    val userPosts = remember(state.posts, targetUser.id, targetUser.username, isViewingOther, state.currentUser.isUnder18) {
        state.posts
            .filter {
                (it.authorId == targetUser.id ||
                    (targetUser.username.equals("lyveloficialdeveloper", ignoreCase = true) && it.authorId == "lyveloficialdeveloper")) &&
                    (!isViewingOther || viewModel.isSafeForCurrentUser(it))
            }
            .sortedByDescending { it.createdAt }
    }
    val userReels = remember(state.reels, targetUser.id, targetUser.username, isViewingOther, state.currentUser.isUnder18) {
        state.reels.filter {
            (it.creatorId == targetUser.id ||
                (targetUser.username.equals("lyveloficialdeveloper", ignoreCase = true) && it.creatorId == "lyveloficialdeveloper")) &&
                (!isViewingOther || viewModel.isSafeForCurrentUser(it))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("profile_screen")
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isViewingOther) {
                    IconButton(onClick = { viewModel.setViewingUserProfile(null) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                Text(
                    text = targetUser.username,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (targetUser.isVerified) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Verified",
                        tint = LyvelCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!isViewingOther) {
                    IconButton(
                        onClick = { showAppearanceSheet = true },
                        modifier = Modifier.testTag("profile_appearance_button")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = "Background & Text Colors", tint = MaterialTheme.colorScheme.primary)
                    }
                    if (state.currentUser.isAdmin) {
                        IconButton(
                            onClick = onAdminClick,
                            modifier = Modifier.testTag("profile_admin_button")
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin Dashboard", tint = LyvelSunsetCoral)
                        }
                    }
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.testTag("profile_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                } else {
                    IconButton(
                        onClick = {
                            Toast.makeText(context, "Link to profile copied!", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share Profile")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // Profile Header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LyvelAvatar(
                            avatarUrl = targetUser.avatarUrl,
                            size = 78.dp,
                            isVerified = targetUser.isVerified
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val displayPostsCount = if (!isViewingOther || userPosts.isNotEmpty()) {
                                userPosts.size
                            } else {
                                targetUser.postsCount
                            }
                            StatColumn(count = "$displayPostsCount", label = "Posts")
                            StatColumn(
                                count = if (targetUser.followersCount >= 1000) "${targetUser.followersCount / 1000}k" else "${targetUser.followersCount}",
                                label = "Followers",
                                onClick = {
                                    viewModel.loadFollowList(targetUser.id, showFollowers = true)
                                    followListMode = true
                                },
                                modifier = Modifier.testTag("profile_followers_stat")
                            )
                            StatColumn(
                                count = "${targetUser.followingCount}",
                                label = "Following",
                                onClick = {
                                    viewModel.loadFollowList(targetUser.id, showFollowers = false)
                                    followListMode = false
                                },
                                modifier = Modifier.testTag("profile_following_stat")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = targetUser.fullName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (isViewingOther) {
                        val effectiveOnline = PresenceUtils.isEffectivelyOnline(targetUser.isOnline, targetUser.lastSeenMs, nowMs)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .testTag("profile_presence_status")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (effectiveOnline) LyvelGreen
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                            )
                            Text(
                                text = PresenceUtils.formatChatPresence(targetUser.isOnline, targetUser.lastSeenMs, nowMs),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (effectiveOnline) LyvelGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val appearance = LocalLyvelAppearance.current
                    Text(
                        text = targetUser.bio,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        color = appearance.resolveTextColor(MaterialTheme.colorScheme.onBackground),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .lyvelTextBackground()
                    )
                    if (targetUser.website.isNotBlank()) {
                        Text(
                            text = targetUser.website,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LyvelCyan,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clickable {
                                    Toast.makeText(context, "Opening ${targetUser.website}", Toast.LENGTH_SHORT).show()
                                }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (!isViewingOther) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showEditProfileSheet = true },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("edit_profile_button")
                            ) {
                                Text("Edit Profile", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { Toast.makeText(context, "Profile shared!", Toast.LENGTH_SHORT).show() },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                            ) {
                                Text("Share Profile", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.toggleFollowCreator(targetUser.id) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (targetUser.isFollowing) MaterialTheme.colorScheme.surfaceVariant else LyvelSunsetCoral
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                            ) {
                                Text(
                                    text = if (targetUser.isFollowing) "Following" else "Follow",
                                    color = if (targetUser.isFollowing) MaterialTheme.colorScheme.onSurface else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.openChatWithUser(targetUser.toSummary())
                                    onNavigateToMessages()
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (targetUser.isFollowing) LyvelSunsetCoral else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("profile_message_creator_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Chat,
                                    contentDescription = "Message",
                                    modifier = Modifier.size(16.dp),
                                    tint = if (targetUser.isFollowing) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Message",
                                    color = if (targetUser.isFollowing) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (targetUser.highlights.isNotEmpty()) {
                        Text(
                            text = "Story Highlights",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(targetUser.highlights, key = { it.id }) { highlight ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(62.dp)
                                ) {
                                    AsyncImage(
                                        model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                                            url = highlight.coverUrl,
                                            maxWidth = 300,
                                            isCropFill = true,
                                            height = 300
                                        ),
                                        contentDescription = highlight.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                Toast.makeText(context, "Viewing highlight: ${highlight.title}", Toast.LENGTH_SHORT).show()
                                            }
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = highlight.title,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = LyvelSunsetCoral
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Outlined.GridOn, contentDescription = "Posts Grid") }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Outlined.PlayCircle, contentDescription = "Short Videos") }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Outlined.Portrait, contentDescription = "Tagged") }
                        )
                        if (!isViewingOther) {
                            Tab(
                                selected = selectedTab == 3,
                                onClick = { selectedTab = 3 },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Saved Offline"
                                    )
                                },
                                modifier = Modifier.testTag("profile_tab_saved_offline")
                            )
                        }
                    }
                }
            }

            // Grid Content
            item {
                when (selectedTab) {
                    0 -> {
                        if (userPosts.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No posts published yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            Column {
                                userPosts.chunked(3).forEach { rowPosts ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        rowPosts.forEach { post ->
                                            val isVideo = post.type == "video" || !post.videoUrl.isNullOrBlank()
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .padding(1.dp)
                                                    .clickable { onPostClick(post) }
                                            ) {
                                                AsyncImage(
                                                    model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                                                        url = post.mediaUrl,
                                                        maxWidth = 500,
                                                        isCropFill = true,
                                                        height = 500
                                                    ),
                                                    contentDescription = if (isVideo) "Post video" else "Post photo",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (isVideo) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = "Video",
                                                        tint = Color.White,
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(6.dp)
                                                            .size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (rowPosts.size < 3) {
                                            repeat(3 - rowPosts.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (userReels.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No short videos published yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            Column {
                                userReels.chunked(3).forEach { rowReels ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        rowReels.forEach { reel ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(0.75f)
                                                    .padding(1.dp)
                                                    .clickable { onReelClick() }
                                            ) {
                                                AsyncImage(
                                                    model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                                                        url = reel.displayThumbnailSource(),
                                                        maxWidth = 500,
                                                        isCropFill = true,
                                                        height = 660
                                                    ),
                                                    contentDescription = "Short video",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                    val formattedViews = if (reel.viewsCount >= 1000) "${reel.viewsCount / 1000}k" else "${reel.viewsCount}"
                                                    Text(text = formattedViews, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                        if (rowReels.size < 3) {
                                            repeat(3 - rowReels.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Photos and videos of you will appear here", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    3 -> {
                        val savedItems = state.offlineSavedItems
                        if (savedItems.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 40.dp)
                                    .testTag("profile_saved_offline_empty"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "No Offline Saves Yet",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap Save on any Short Video or Post to cache it on your phone for offline viewing.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Column(modifier = Modifier.testTag("profile_saved_offline_grid")) {
                                savedItems.chunked(3).forEach { rowItems ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        rowItems.forEach { saved ->
                                            val previewSource = saved.localMediaPath
                                                ?.takeIf { java.io.File(it).exists() }
                                                ?.let { android.net.Uri.fromFile(java.io.File(it)).toString() }
                                                ?: saved.remoteMediaUrl
                                            val isVideo = saved.itemType == "REEL" || !saved.remoteVideoUrl.isNullOrBlank() || saved.hasOfflineVideo
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .padding(1.dp)
                                                    .clickable { onOpenOfflineItem(saved) }
                                                    .testTag("offline_saved_tile_${saved.id}")
                                            ) {
                                                AsyncImage(
                                                    model = previewSource,
                                                    contentDescription = if (isVideo) "Saved offline video" else "Saved offline post",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    color = Color.Black.copy(alpha = 0.6f),
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.OfflinePin,
                                                        contentDescription = "Offline Ready",
                                                        tint = if (saved.hasOfflineMedia) Color(0xFF4ADE80) else Color.White,
                                                        modifier = Modifier
                                                            .padding(3.dp)
                                                            .size(13.dp)
                                                    )
                                                }
                                                if (isVideo) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = "Video",
                                                        tint = Color.White,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(5.dp)
                                                            .size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (rowItems.size < 3) {
                                            repeat(3 - rowItems.size) {
                                                Spacer(modifier = Modifier.weight(1f))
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

        if (showEditProfileSheet) {
            EditProfileSheet(
                user = state.currentUser,
                onDismiss = { showEditProfileSheet = false },
                onSave = { name, bio, site, avatar ->
                    viewModel.updateProfile(name, bio, site, avatar)
                    showEditProfileSheet = false
                    Toast.makeText(context, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                }
            )
        }

        if (showAppearanceSheet) {
            AppearanceCustomizationSheet(
                onDismiss = { showAppearanceSheet = false }
            )
        }

        followListMode?.let { showFollowers ->
            FollowListSheet(
                title = if (showFollowers) "Followers" else "Following",
                users = state.followListUsers,
                isLoading = state.isFollowListLoading,
                currentUserId = state.currentUser.id,
                myFollowerIds = state.myFollowerIds,
                onDismiss = { followListMode = null },
                onToggleFollow = { userId -> viewModel.toggleFollowCreator(userId) },
                onUserClick = { clickedUser ->
                    followListMode = null
                    if (clickedUser.id == state.currentUser.id) {
                        viewModel.setViewingUserProfile(null)
                    } else {
                        viewModel.setViewingUserProfile(clickedUser)
                    }
                }
            )
        }
    }
}

@Composable
private fun StatColumn(
    count: String,
    label: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(text = count, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FollowListSheet(
    title: String,
    users: List<User>,
    isLoading: Boolean,
    currentUserId: String,
    myFollowerIds: Set<String>,
    onDismiss: () -> Unit,
    onToggleFollow: (String) -> Unit,
    onUserClick: (User) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredUsers = remember(users, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) users
        else users.filter {
            it.username.contains(q, ignoreCase = true) ||
                it.fullName.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("follow_list_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search $title...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = LyvelSunsetCoral,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("follow_list_search")
            )

            when {
                isLoading && filteredUsers.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = LyvelSunsetCoral)
                    }
                }
                filteredUsers.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "No ${title.lowercase()} yet" else "No matching people",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredUsers, key = { it.id }) { person ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUserClick(person) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                                    .testTag("follow_list_row_${person.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    LyvelAvatar(
                                        avatarUrl = person.avatarUrl,
                                        size = 46.dp,
                                        isVerified = person.isVerified
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "@${person.username}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (person.fullName.isNotBlank()) {
                                            Text(
                                                text = person.fullName,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (person.id != currentUserId) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val buttonText = when {
                                        person.isFollowing -> "Following"
                                        person.id in myFollowerIds -> "Follow back"
                                        else -> "Follow"
                                    }
                                    Button(
                                        onClick = { onToggleFollow(person.id) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (person.isFollowing) {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            } else {
                                                LyvelSunsetCoral
                                            },
                                            contentColor = if (person.isFollowing) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                Color.White
                                            }
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .testTag("follow_list_btn_${person.id}")
                                    ) {
                                        Text(
                                            text = buttonText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    user: User,
    onDismiss: () -> Unit,
    onSave: (fullName: String, bio: String, website: String, avatarUrl: String) -> Unit
) {
    val context = LocalContext.current
    var name by remember(user.id, user.fullName) { mutableStateOf(user.fullName) }
    var bio by remember(user.id, user.bio) { mutableStateOf(user.bio) }
    var website by remember(user.id, user.website) { mutableStateOf(user.website) }
    var avatarUrl by remember(user.id, user.avatarUrl) { mutableStateOf(user.avatarUrl) }

    val coroutineScope = rememberCoroutineScope()
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var pendingAvatarUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var avatarUploadError by remember { mutableStateOf<String?>(null) }

    suspend fun uploadAvatar(uri: android.net.Uri) {
        isUploadingAvatar = true
        avatarUploadError = null
        var compressed: java.io.File? = null
        try {
            compressed = MediaUploadHelper.compressImageToJpeg(context, uri)
            val result = MediaUploadHelper.uploadImageToCloudinary(
                context = context,
                localImageFile = compressed,
                folder = "lyvel_avatars"
            ) { _ -> }
            avatarUrl = result.secureUrl
            pendingAvatarUri = null
            avatarUploadError = null
            Toast.makeText(context, "Profile picture uploaded! Tap Save to keep changes.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            avatarUploadError = MediaUploadHelper.friendlyUploadErrorMessage(e)
        } finally {
            runCatching { compressed?.delete() }
            isUploadingAvatar = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingAvatarUri = uri
            coroutineScope.launch {
                uploadAvatar(uri)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Edit Profile", fontWeight = FontWeight.Bold, fontSize = 18.sp)

            // Current Avatar Preview
            AsyncImage(
                model = MediaUploadHelper.optimizeCloudinaryUrl(
                    url = avatarUrl,
                    maxWidth = 300,
                    isCropFill = true,
                    height = 300
                ),
                contentDescription = "Profile Picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
            )

            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isUploadingAvatar,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = LyvelSunsetCoral)
            ) {
                if (isUploadingAvatar) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Uploading...", fontSize = 12.sp)
                } else {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Change Profile Picture from Phone", fontSize = 12.sp)
                }
            }

            if (avatarUploadError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("avatar_upload_error_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = avatarUploadError!!,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        if (pendingAvatarUri != null) {
                            FilledTonalButton(
                                onClick = {
                                    coroutineScope.launch {
                                        pendingAvatarUri?.let { uploadAvatar(it) }
                                    }
                                },
                                enabled = !isUploadingAvatar,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("avatar_retry_upload_button")
                            ) {
                                Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("edit_name_field")
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Bio") },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("edit_bio_field")
            )

            OutlinedTextField(
                value = website,
                onValueChange = { website = it },
                label = { Text("Website Link") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("edit_website_field")
            )

            Button(
                onClick = { onSave(name, bio, website, avatarUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button")
            ) {
                Text("Save Changes", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
