package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.HeartBurstAnimation
import com.example.ui.components.LyvelAvatar
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.viewmodel.LyvelViewModel

@Composable
fun LiveStreamScreen(
    viewModel: LyvelViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val session = state.activeLiveStream
    val context = LocalContext.current
    var commentText by remember { mutableStateOf("") }
    var newLiveTitle by remember { mutableStateOf("Live with ${state.currentUser.fullName} ✨") }
    var showHeartBurst by remember { mutableStateOf(false) }
    val commentsListState = rememberLazyListState()

    BackHandler {
        if (state.isLiveStreamingHost) {
            viewModel.endBroadcast()
        }
        onClose()
    }

    if (session == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF141829), Color(0xFF1E112A), Color(0xFF0B0D14))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("live_empty_screen")
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close Live", tint = Color.White)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(LyvelSunsetCoral.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = LyvelSunsetCoral,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = "No Live Session Active",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Start a live broadcast to connect with viewers and get real-time viewer counts, comments, and reactions.",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                OutlinedTextField(
                    value = newLiveTitle,
                    onValueChange = { newLiveTitle = it },
                    label = { Text("Live Stream Title", color = Color.White.copy(alpha = 0.75f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = LyvelSunsetCoral,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { viewModel.startBroadcast(newLiveTitle) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("start_live_button")
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Go Live Now", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    // Track real-time viewer attendance in Firestore / repository
    DisposableEffect(session.id) {
        viewModel.joinLiveSession(session.id)
        onDispose {
            viewModel.leaveLiveSession(session.id)
        }
    }

    // Scroll to latest comments
    LaunchedEffect(session.comments.size) {
        if (session.comments.isNotEmpty()) {
            commentsListState.animateScrollToItem(session.comments.size - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .testTag("live_stream_screen")
    ) {
        // Stream Visual Feed (host avatar backdrop or live canvas)
        val backdropUrl = if (state.isLiveStreamingHost) {
            state.currentUser.avatarUrl
        } else {
            session.host.avatarUrl
        }
        if (backdropUrl.isNotBlank()) {
            AsyncImage(
                model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                    url = backdropUrl,
                    maxWidth = 1080
                ),
                contentDescription = "Live Broadcast",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Gradient shadows
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent))
                )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f)))
                )
        )

        // Top Header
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                LyvelAvatar(avatarUrl = session.host.avatarUrl, size = 36.dp, isVerified = session.host.isVerified)
                Column {
                    Text(
                        text = session.host.username,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                    Text(
                        text = session.title.ifBlank {
                            if (state.isLiveStreamingHost) "Host (Broadcasting)" else "Live Broadcaster"
                        },
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // LIVE Badge
                Surface(
                    color = Color.Red,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "LIVE",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }

                // Real-time Viewers count
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = "Live Viewers", tint = Color.White, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${session.viewersCount}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("live_viewers_count")
                        )
                    }
                }

                // Real-time Reactions count
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = "Live Likes", tint = LyvelSunsetCoral, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${session.reactionsCount}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("live_reactions_count")
                        )
                    }
                }

                if (state.isLiveStreamingHost) {
                    Button(
                        onClick = {
                            viewModel.endBroadcast()
                            Toast.makeText(context, "Broadcast ended", Toast.LENGTH_SHORT).show()
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("end_live_button")
                    ) {
                        Text("End Live", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    IconButton(
                        onClick = { onClose() },
                        modifier = Modifier.testTag("leave_live_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Leave Live", tint = Color.White)
                    }
                }
            }
        }

        HeartBurstAnimation(
            visible = showHeartBurst,
            onAnimationEnd = { showHeartBurst = false },
            modifier = Modifier.align(Alignment.Center)
        )

        // Live Chat Comments Ticker
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.8f)
                .padding(start = 14.dp, bottom = 80.dp)
                .heightIn(max = 220.dp)
        ) {
            LazyColumn(
                state = commentsListState,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(session.comments, key = { it.id }) { comment ->
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = comment.sender.username,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = LyvelSunsetCoral
                            )
                            Text(
                                text = comment.message,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Bottom Input & Emoji Reactions Bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = commentText,
                onValueChange = { commentText = it },
                placeholder = { Text("Comment live...", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.White.copy(alpha = 0.15f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.15f),
                    focusedBorderColor = Color.White.copy(alpha = 0.4f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag("live_comment_input")
            )

            IconButton(
                onClick = {
                    if (commentText.isNotBlank()) {
                        viewModel.sendLiveComment(commentText)
                        commentText = ""
                    }
                },
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(LyvelSunsetCoral)
                    .testTag("live_send_comment_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
            }

            // Floating Heart Reaction Trigger
            IconButton(
                onClick = {
                    viewModel.incrementLiveReactions()
                    showHeartBurst = true
                },
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
                    .testTag("live_heart_reaction_button")
            ) {
                Icon(Icons.Filled.Favorite, contentDescription = "Heart", tint = LyvelSunsetCoral, modifier = Modifier.size(22.dp))
            }
        }
    }
}
