package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.LyvelViolet
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    isOnline: Boolean = true,
    onRetryConnection: () -> Boolean = { true },
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var startAnimation by remember { mutableStateOf(false) }
    var splashDelayComplete by remember { mutableStateOf(false) }
    var retryingFeedback by remember { mutableStateOf<String?>(null) }

    val alphaAnim = animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "alpha_anim"
    )

    val scaleAnim = animateFloatAsState(
        targetValue = if (startAnimation) 1.05f else 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale_anim"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        delay(2000L)
        splashDelayComplete = true
    }

    // Only leave Splash Screen when splash delay is complete AND device is online
    LaunchedEffect(splashDelayComplete, isOnline) {
        if (splashDelayComplete && isOnline) {
            onSplashFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0B10), Color(0xFF140510), Color(0xFF0A0B10))
                )
            )
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(alphaAnim.value)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            // LYVEL Logo Mark
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .scale(scaleAnim.value)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(LyvelSunsetCoral.copy(alpha = 0.4f), Color.Transparent)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(
                            brush = Brush.linearGradient(listOf(LyvelViolet, LyvelSunsetCoral)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "▶",
                        color = Color.White,
                        fontSize = 32.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "LYVEL",
                fontSize = 40.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = 5.sp,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Connect. Create. Experience.",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.2.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        // Bottom area: Loading OR No Internet Gate
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 36.dp)
                .alpha(alphaAnim.value)
        ) {
            AnimatedVisibility(
                visible = splashDelayComplete && !isOnline,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1A1520),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, LyvelSunsetCoral.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .testTag("splash_no_internet_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = "No internet connection",
                            tint = LyvelSunsetCoral,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Connect to internet",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = retryingFeedback ?: "Please check your Wi-Fi or mobile data to continue to LYVEL.",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                val onlineNow = onRetryConnection()
                                if (onlineNow) {
                                    retryingFeedback = null
                                    onSplashFinished()
                                } else {
                                    retryingFeedback = "Still offline. Please turn on data or Wi-Fi and try again."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("splash_try_again_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Try Again",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            if (!splashDelayComplete || isOnline) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = LyvelSunsetCoral,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = if (isOnline) "Getting everything ready..." else "Checking internet connection...",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}
