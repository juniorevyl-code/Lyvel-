package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LiveStreamSession
import com.example.model.Story
import com.example.model.User
import com.example.ui.components.LyvelAvatar
import com.example.ui.theme.LyvelSunsetCoral

@Composable
fun StoriesTray(
    currentUser: User,
    stories: List<Story>,
    onStoryClick: (Story) -> Unit,
    onAddStoryClick: () -> Unit,
    activeLiveStream: LiveStreamSession? = null,
    onLiveClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val nowMs = System.currentTimeMillis()
    val activeStories = stories.filterNot { it.isExpired(nowMs) }
    val myStory = activeStories.firstOrNull { it.authorId == currentUser.id }
    val otherStories = activeStories.filterNot { it.authorId == currentUser.id }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .testTag("stories_tray")
    ) {
        // Current User Story item
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable {
                        if (myStory != null) onStoryClick(myStory) else onAddStoryClick()
                    }
                    .testTag("my_story_item")
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    LyvelAvatar(
                        avatarUrl = currentUser.avatarUrl,
                        size = 62.dp,
                        hasStory = myStory != null,
                        isStoryViewed = myStory?.isViewed ?: false
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(LyvelSunsetCoral)
                            .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape)
                            .clickable { onAddStoryClick() }
                            .padding(2.dp)
                            .testTag("add_story_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Story",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (myStory != null) "Your story" else "Add story",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Active Live Broadcast Pill
        if (activeLiveStream != null && activeLiveStream.isBroadcasting && onLiveClick != null) {
            item(key = "live_${activeLiveStream.id}") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(72.dp)
                        .clickable { onLiveClick() }
                        .testTag("live_story_tray_item")
                ) {
                    Box(contentAlignment = Alignment.BottomCenter) {
                        LyvelAvatar(
                            avatarUrl = activeLiveStream.host.avatarUrl,
                            size = 62.dp,
                            hasStory = true,
                            isStoryViewed = false
                        )
                        Surface(
                            color = Color.Red,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.background, RoundedCornerShape(6.dp))
                        ) {
                            Text(
                                text = "LIVE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = activeLiveStream.host.username,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Red,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Creator Stories
        items(otherStories, key = { it.id }) { story ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable { onStoryClick(story) }
                    .testTag("story_item_${story.id}")
            ) {
                LyvelAvatar(
                    avatarUrl = story.authorAvatar,
                    size = 62.dp,
                    hasStory = true,
                    isStoryViewed = story.isViewed
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = story.authorName,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

