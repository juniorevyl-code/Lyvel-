package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.example.model.Post
import com.example.model.User
import com.example.ui.components.LyvelAvatar
import com.example.ui.components.OfflineConnectionBanner
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.viewmodel.LyvelViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    viewModel: LyvelViewModel,
    onPostClick: (Post) -> Unit,
    onUserClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val focusManager = LocalFocusManager.current
    var searchText by remember { mutableStateOf(state.searchQuery) }
    LaunchedEffect(Unit) {
        viewModel.refreshCreatorsFollowStatsAsync()
    }
    val categories = listOf(
        "All",
        "For You ✨",
        "Trending 🔥",
        "Learn 🎓",
        "Tech 💻",
        "Farming 🌱",
        "Business 💼",
        "Fashion 🪡",
        "Audio 🎧",
        "Cuisine 🍽️"
    )

    val followedAuthorIds = remember(state.creators) {
        state.creators.filter { it.isFollowing }.map { it.id }.toSet()
    }

    val filteredPosts = remember(state.posts, searchText, state.searchCategory, state.currentUser.isUnder18, followedAuthorIds) {
        val base = state.posts.filter { post ->
            if (!viewModel.isSafeForCurrentUser(post)) return@filter false

            val matchesQuery = searchText.isBlank() ||
                    post.caption.contains(searchText, ignoreCase = true) ||
                    post.authorName.contains(searchText, ignoreCase = true) ||
                    post.hashtags.any { it.contains(searchText.removePrefix("#"), ignoreCase = true) } ||
                    (post.location?.contains(searchText, ignoreCase = true) == true) ||
                    (post.resolvedLearnCategory()?.contains(searchText, ignoreCase = true) == true)

            val matchesCategory = state.searchCategory == "All" || when (state.searchCategory) {
                "For You ✨" -> true
                "Trending 🔥" -> post.likesCount > 0 || post.viewsCount > 0
                "Learn 🎓" -> post.resolvedLearnCategory() != null
                "Tech 💻" -> post.resolvedLearnCategory() == "tech" ||
                        post.hashtags.any { it.contains("cyber", true) || it.contains("tech", true) || it.contains("desk", true) }
                "Farming 🌱" -> post.resolvedLearnCategory() == "farming" ||
                        post.hashtags.any { it.contains("farm", true) || it.contains("wilderness", true) }
                "Business 💼" -> post.resolvedLearnCategory() == "business" ||
                        post.hashtags.any { it.contains("business", true) || it.contains("startup", true) }
                "Fashion 🪡" -> post.hashtags.any { it.contains("fashion", true) }
                "Audio 🎧" -> post.hashtags.any { it.contains("music", true) }
                "Cuisine 🍽️" -> post.hashtags.any { it.contains("food", true) || it.contains("culinary", true) }
                else -> true
            }
            matchesQuery && matchesCategory
        }
        if (state.searchCategory == "For You ✨") {
            val fromUnfollowed = base.filter { it.authorId !in followedAuthorIds && it.authorId != state.currentUser.id }
            if (fromUnfollowed.isNotEmpty()) fromUnfollowed else base
        } else {
            base
        }
    }

    val recommendedCreators = remember(state.creators, state.currentUser.id) {
        state.creators.filter { it.id != state.currentUser.id }
    }

    val matchingUsers = remember(recommendedCreators, searchText) {
        if (searchText.isBlank()) emptyList()
        else recommendedCreators.filter {
            it.username.contains(searchText, ignoreCase = true) ||
                    it.fullName.contains(searchText, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("explore_screen")
    ) {
        OfflineConnectionBanner(
            connectionStatus = state.connectionStatus,
            onRetryClick = { viewModel.refreshFromServer() }
        )

        // Compact Search Input Bar + Run Search action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    viewModel.setSearchQuery(it)
                },
                placeholder = { Text("Search users or posts...", fontSize = 13.sp) },
                leadingIcon = {
                    IconButton(
                        onClick = {
                            viewModel.setSearchQuery(searchText.trim())
                            focusManager.clearFocus()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = {
                            searchText = ""
                            viewModel.setSearchQuery("")
                        }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        viewModel.setSearchQuery(searchText.trim())
                        focusManager.clearFocus()
                    }
                ),
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = LyvelSunsetCoral,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .testTag("explore_search_field")
            )
        }

        // Categories Chips Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories) { category ->
                val isSelected = state.searchCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.setSearchCategory(category) },
                    label = { Text(category, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LyvelSunsetCoral,
                        selectedLabelColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        // Search Results: Users List if searching
        if (searchText.isNotBlank() && matchingUsers.isNotEmpty()) {
            Text(
                text = "Accounts",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(matchingUsers, key = { it.id }) { creator ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUserClick(creator.id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LyvelAvatar(avatarUrl = creator.avatarUrl, size = 44.dp, isVerified = creator.isVerified)
                            Column {
                                Text(text = creator.username, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(text = creator.fullName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Button(
                            onClick = { viewModel.toggleFollowCreator(creator.id) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (creator.isFollowing) MaterialTheme.colorScheme.surfaceVariant else LyvelSunsetCoral,
                                contentColor = if (creator.isFollowing) MaterialTheme.colorScheme.onSurface else Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(text = if (creator.isFollowing) "Following" else "Follow", fontSize = 11.sp)
                        }
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        }

        // Recommended Creators Section
        if (searchText.isBlank() && state.searchCategory == "All") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recommended Creators",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(recommendedCreators, key = { it.id }) { creator ->
                    ElevatedCard(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(130.dp)
                            .clickable { onUserClick(creator.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LyvelAvatar(avatarUrl = creator.avatarUrl, size = 46.dp, isVerified = creator.isVerified)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = creator.username, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            val fCount = creator.followersCount
                            val followersLabel = when {
                                fCount >= 1000 -> "${fCount / 1000}k followers"
                                fCount == 1 -> "1 follower"
                                else -> "$fCount followers"
                            }
                            Text(text = followersLabel, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.toggleFollowCreator(creator.id) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (creator.isFollowing) MaterialTheme.colorScheme.surfaceVariant else LyvelSunsetCoral,
                                    contentColor = if (creator.isFollowing) MaterialTheme.colorScheme.onSurface else Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                            ) {
                                Text(text = if (creator.isFollowing) "Following" else "Follow", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Explore Media Grid (Mosaic) with Pull-to-Refresh
        PullToRefreshBox(
            isRefreshing = state.connectionStatus.isRefreshing,
            onRefresh = { viewModel.refreshFromServer() },
            modifier = Modifier.fillMaxSize()
        ) {
            if (filteredPosts.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchText.isNotBlank()) {
                                    if (matchingUsers.isEmpty()) "No results" else "No matching posts"
                                } else {
                                    "No posts yet. Tap + on Home to upload a photo or video!"
                                },
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("explore_grid")
                ) {
                    itemsIndexed(filteredPosts, key = { _, post -> post.id }) { _, post ->
                        val isVideo = post.type == "video" || !post.videoUrl.isNullOrBlank()
                        Box(
                            modifier = Modifier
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
                                contentDescription = if (isVideo) "Explore video" else "Explore photo",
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
                }
            }
        }
    }
}
