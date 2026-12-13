package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.TextFields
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
import com.example.ui.components.CameraMicPermissionDeniedOverlay
import com.example.ui.components.HeartBurstAnimation
import com.example.ui.components.LiveCameraPreview
import com.example.ui.components.LyvelAvatar
import com.example.ui.components.rememberCameraAndMicPermissionState
import com.example.ui.theme.LyvelFontPreset
import com.example.ui.theme.LyvelGreen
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
    var newLiveDescription by remember { mutableStateOf("") }
    var newLiveOverlayText by remember { mutableStateOf("") }
    var selectedFontPreset by remember { mutableStateOf(LyvelFontPreset.MODERN) }
    var showEditLiveOverlayDialog by remember { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var isMicMuted by remember { mutableStateOf(false) }
    var micLevel by remember { mutableFloatStateOf(0f) }
    val commentsListState = rememberLazyListState()

    val needsHostHardware = session == null || state.isLiveStreamingHost
    val permissionState = rememberCameraAndMicPermissionState(
        autoRequestOnFirstComposition = needsHostHardware
    )

    BackHandler {
        if (state.isLiveStreamingHost) {
            viewModel.endBroadcast()
        }
        onClose()
    }

    if (needsHostHardware && !permissionState.allGranted) {
        CameraMicPermissionDeniedOverlay(
            permissionState = permissionState,
            featureName = "Live Broadcast",
            onDismiss = {
                if (state.isLiveStreamingHost) {
                    viewModel.endBroadcast()
                }
                onClose()
            },
            modifier = modifier
        )
        return
    }

    if (session == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("live_empty_screen")
        ) {
            // Live Camera Preview behind setup controls so user can frame shot & verify mic before going live
            LiveCameraPreview(
                useFrontCamera = useFrontCamera,
                micGranted = permissionState.micGranted,
                isMicMuted = isMicMuted,
                onMicLevelChanged = { micLevel = it },
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.55f),
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )

            // Top Controls: Mic Status + Flip Camera + Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier.testTag("live_mic_status_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "Microphone status",
                            tint = when {
                                isMicMuted -> Color.Red
                                micLevel > 0.05f -> LyvelGreen
                                else -> Color.White
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isMicMuted) "Mic Muted" else "Mic Ready",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { isMicMuted = !isMicMuted },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .testTag("live_setup_mic_toggle")
                    ) {
                        Icon(
                            imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = if (isMicMuted) "Unmute Microphone" else "Mute Microphone",
                            tint = if (isMicMuted) Color.Red else Color.White
                        )
                    }
                    IconButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .testTag("live_setup_flip_camera")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = "Flip Camera",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Live", tint = Color.White)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Ready to Go Live",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Describe what you are live streaming, add on-screen text, and pick a font.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                val darkOverlayFieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.Black.copy(alpha = 0.45f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.35f),
                    focusedBorderColor = LyvelSunsetCoral,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.4f)
                )

                OutlinedTextField(
                    value = newLiveTitle,
                    onValueChange = { newLiveTitle = it },
                    label = { Text("Live Stream Title", color = Color.White.copy(alpha = 0.8f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = darkOverlayFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_setup_title_input")
                )

                OutlinedTextField(
                    value = newLiveDescription,
                    onValueChange = { newLiveDescription = it },
                    label = { Text("What are you live streaming? (Required)", color = Color.White.copy(alpha = 0.8f)) },
                    placeholder = { Text("Describe your live stream...", color = Color.White.copy(alpha = 0.55f)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = darkOverlayFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_setup_description_input")
                )

                OutlinedTextField(
                    value = newLiveOverlayText,
                    onValueChange = { newLiveOverlayText = it },
                    label = { Text("On-screen text banner (Optional)", color = Color.White.copy(alpha = 0.8f)) },
                    textStyle = LocalTextStyle.current.copy(fontFamily = selectedFontPreset.fontFamily),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = darkOverlayFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_setup_overlay_input")
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(LyvelFontPreset.entries) { preset ->
                        FilterChip(
                            selected = selectedFontPreset == preset,
                            onClick = { selectedFontPreset = preset },
                            label = {
                                Text(
                                    text = preset.label,
                                    fontSize = 11.sp,
                                    fontFamily = preset.fontFamily,
                                    color = if (selectedFontPreset == preset) Color.White else Color.White.copy(alpha = 0.85f)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LyvelSunsetCoral,
                                containerColor = Color.Black.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.testTag("live_setup_font_${preset.name.lowercase()}")
                        )
                    }
                }

                Button(
                    onClick = {
                        if (!permissionState.allGranted) {
                            permissionState.requestPermissions()
                        } else if (newLiveDescription.isBlank()) {
                            Toast.makeText(
                                context,
                                "Please describe what you are live streaming.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            viewModel.startBroadcast(
                                title = newLiveTitle,
                                description = newLiveDescription.trim(),
                                overlayText = newLiveOverlayText.trim(),
                                fontPreset = selectedFontPreset.name
                            )
                        }
                    },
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
        // Stream Visual Feed: real CameraX live feed when host, broadcaster backdrop when viewer
        if (state.isLiveStreamingHost) {
            LiveCameraPreview(
                useFrontCamera = useFrontCamera,
                micGranted = permissionState.micGranted,
                isMicMuted = isMicMuted,
                onMicLevelChanged = { micLevel = it },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val backdropUrl = session.host.avatarUrl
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

        val streamFontFamily = remember(session.fontPreset) {
            LyvelFontPreset.fromName(session.fontPreset).fontFamily
        }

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
                        fontFamily = streamFontFamily,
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

        // Live Stream Description & Floating On-Screen Text Banner
        if (session.description.isNotBlank() || session.overlayText.isNotBlank()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 68.dp, start = 16.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (session.description.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("live_stream_description_banner")
                    ) {
                        Text(
                            text = session.description,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            fontFamily = streamFontFamily,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                if (session.overlayText.isNotBlank()) {
                    Surface(
                        color = LyvelSunsetCoral.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("live_overlay_text_banner")
                    ) {
                        Text(
                            text = session.overlayText,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = streamFontFamily,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        HeartBurstAnimation(
            visible = showHeartBurst,
            onAnimationEnd = { showHeartBurst = false },
            modifier = Modifier.align(Alignment.Center)
        )

        // Host Live Camera, Microphone & Text/Font Controls
        if (state.isLiveStreamingHost) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .imePadding()
                    .padding(end = 12.dp, bottom = 84.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = { showEditLiveOverlayDialog = true },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("live_edit_overlay_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.TextFields,
                        contentDescription = "Edit Live Text & Font",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = { isMicMuted = !isMicMuted },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("live_mic_toggle")
                ) {
                    Icon(
                        imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = if (isMicMuted) "Unmute Microphone" else "Mute Microphone",
                        tint = when {
                            isMicMuted -> Color.Red
                            micLevel > 0.05f -> LyvelGreen
                            else -> Color.White
                        }
                    )
                }
                IconButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("live_flip_camera")
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = "Flip Camera",
                        tint = Color.White
                    )
                }
            }
        }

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
                .imePadding()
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

        if (showEditLiveOverlayDialog) {
            var editTitle by remember(session.id) { mutableStateOf(session.title) }
            var editDescription by remember(session.id) { mutableStateOf(session.description) }
            var editOverlay by remember(session.id) { mutableStateOf(session.overlayText) }
            var editFont by remember(session.id) { mutableStateOf(LyvelFontPreset.fromName(session.fontPreset)) }

            AlertDialog(
                onDismissRequest = { showEditLiveOverlayDialog = false },
                title = { Text("Edit Live Details & Font", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        OutlinedTextField(
                            value = editTitle,
                            onValueChange = { editTitle = it },
                            label = { Text("Stream Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_edit_title_input")
                        )
                        OutlinedTextField(
                            value = editDescription,
                            onValueChange = { editDescription = it },
                            label = { Text("What are you live streaming?") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_edit_description_input")
                        )
                        OutlinedTextField(
                            value = editOverlay,
                            onValueChange = { editOverlay = it },
                            label = { Text("On-screen text banner") },
                            textStyle = LocalTextStyle.current.copy(fontFamily = editFont.fontFamily),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_edit_overlay_input")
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
                                    selected = editFont == preset,
                                    onClick = { editFont = preset },
                                    label = {
                                        Text(
                                            text = preset.label,
                                            fontSize = 11.sp,
                                            fontFamily = preset.fontFamily
                                        )
                                    },
                                    modifier = Modifier.testTag("live_edit_font_${preset.name.lowercase()}")
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (editDescription.isBlank()) {
                                Toast.makeText(
                                    context,
                                    "Please describe what you are live streaming.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                viewModel.updateBroadcastDetails(
                                    title = editTitle.trim(),
                                    description = editDescription.trim(),
                                    overlayText = editOverlay.trim(),
                                    fontPreset = editFont.name
                                )
                                showEditLiveOverlayDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                        modifier = Modifier.testTag("live_edit_save_button")
                    ) {
                        Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditLiveOverlayDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
