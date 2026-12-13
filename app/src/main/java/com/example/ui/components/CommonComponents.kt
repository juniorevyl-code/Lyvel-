package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ConnectionStatus
import com.example.ui.theme.*
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun ConnectionStatusPill(
    connectionStatus: ConnectionStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (dotColor, bgColor, textColor, label) = when {
        !connectionStatus.isDeviceOnline -> listOf(
            Color(0xFFEF4444),
            Color(0xFFEF4444).copy(alpha = 0.14f),
            Color(0xFFEF4444),
            "Offline"
        )
        connectionStatus.isRefreshing -> listOf(
            LyvelSunsetCoral,
            LyvelSunsetCoral.copy(alpha = 0.14f),
            LyvelSunsetCoral,
            "Syncing"
        )
        connectionStatus.isServerSynced -> listOf(
            LyvelGreen,
            LyvelGreen.copy(alpha = 0.14f),
            LyvelGreen,
            "Online"
        )
        else -> listOf(
            Color(0xFFF59E0B),
            Color(0xFFF59E0B).copy(alpha = 0.14f),
            Color(0xFFD97706),
            "Connecting"
        )
    }

    Surface(
        color = bgColor as Color,
        shape = CircleShape,
        modifier = modifier
            .clip(CircleShape)
            .clickable { onClick() }
            .testTag("online_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor as Color)
            )
            Text(
                text = label as String,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = textColor as Color,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun OfflineConnectionBanner(
    connectionStatus: ConnectionStatus,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showBanner = !connectionStatus.isDeviceOnline || connectionStatus.syncError != null
    AnimatedVisibility(
        visible = showBanner,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = if (!connectionStatus.isDeviceOnline) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                Color(0xFFFEF3C7)
            },
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("offline_status_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = "Connection status",
                        tint = if (!connectionStatus.isDeviceOnline) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            Color(0xFF92400E)
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (!connectionStatus.isDeviceOnline) {
                            "Offline — Waiting for internet to sync"
                        } else {
                            connectionStatus.syncError ?: "Reconnecting to server..."
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (!connectionStatus.isDeviceOnline) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            Color(0xFF92400E)
                        }
                    )
                }

                TextButton(
                    onClick = onRetryClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("retry_connection_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LyvelTopAppBar(
    onNotificationsClick: () -> Unit,
    unreadNotificationsCount: Int = 0,
    connectionStatus: ConnectionStatus = ConnectionStatus(),
    onStatusClick: () -> Unit = {},
    ghostModeEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Lyvel Logo + Online Status Pill + optional Ghost Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 12.dp)
                    .testTag("app_logo_title")
            ) {
                Text(
                    text = "Lyvel",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false
                )
                ConnectionStatusPill(
                    connectionStatus = connectionStatus,
                    onClick = onStatusClick
                )
                if (ghostModeEnabled) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.testTag("top_bar_ghost_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = "Ghost Mode ON",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Ghost",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Notifications Bell with Red Unread Count Badge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(onClick = onNotificationsClick)
                    .testTag("header_notifications_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        imageVector = if (unreadNotificationsCount > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                        contentDescription = if (unreadNotificationsCount > 0) {
                            "$unreadNotificationsCount unread notifications"
                        } else {
                            "Notifications"
                        },
                        tint = if (unreadNotificationsCount > 0) LyvelSunsetCoral else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (unreadNotificationsCount > 0) {
                    val badgeText = if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString()
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 2.dp, end = 2.dp)
                            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                            .padding(horizontal = 4.dp)
                            .testTag("notifications_unread_badge")
                    ) {
                        Text(
                            text = badgeText,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LyvelAvatar(
    avatarUrl: String,
    size: Dp = 48.dp,
    hasStory: Boolean = false,
    isStoryViewed: Boolean = false,
    isVerified: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(if (hasStory) size + 8.dp else size)
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            )
    ) {
        if (hasStory) {
            val ringBrush = if (isStoryViewed) LyvelSeenStoryGradient else LyvelStoryGradient
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(ringBrush)
                    .padding(2.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
            )
        }

        AsyncImage(
            model = com.example.media.MediaUploadHelper.optimizeCloudinaryUrl(
                url = avatarUrl,
                maxWidth = 300,
                isCropFill = true,
                height = 300
            ),
            contentDescription = "Avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    shape = CircleShape
                )
        )

        if (isVerified) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(1.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Verified Badge",
                    tint = LyvelCyan,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun HeartBurstAnimation(
    visible: Boolean,
    onAnimationEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) + fadeIn(),
        exit = scaleOut(tween(300)) + fadeOut(),
        modifier = modifier
    ) {
        LaunchedEffect(visible) {
            if (visible) {
                kotlinx.coroutines.delay(650)
                onAnimationEnd()
            }
        }
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = LyvelSunsetCoral,
            modifier = Modifier.size(110.dp)
        )
    }
}

@Composable
fun PositionedHeartBurst(
    tapOffset: Offset,
    onAnimationEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val heartSize = 104.dp
    val heartPx = with(LocalDensity.current) { heartSize.toPx() }
    val scale = remember { Animatable(0.35f) }
    val alpha = remember { Animatable(1f) }

    LaunchedEffect(tapOffset) {
        scale.snapTo(0.35f)
        alpha.snapTo(1f)
        scale.animateTo(
            targetValue = 1.18f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
        kotlinx.coroutines.delay(280)
        val fadeJob = launch {
            alpha.animateTo(0f, animationSpec = tween(durationMillis = 260))
        }
        val expandJob = launch {
            scale.animateTo(1.32f, animationSpec = tween(durationMillis = 260))
        }
        fadeJob.join()
        expandJob.join()
        onAnimationEnd()
    }

    Icon(
        imageVector = Icons.Filled.Favorite,
        contentDescription = null,
        tint = LyvelSunsetCoral,
        modifier = modifier
            .offset {
                IntOffset(
                    x = (tapOffset.x - heartPx / 2f).roundToInt(),
                    y = (tapOffset.y - heartPx / 2f).roundToInt()
                )
            }
            .size(heartSize)
            .scale(scale.value)
            .alpha(alpha.value)
    )
}
