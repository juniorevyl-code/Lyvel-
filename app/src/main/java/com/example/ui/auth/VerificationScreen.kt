package com.example.ui.auth

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelSunsetCoral
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerificationScreen(
    target: String,
    isEmail: Boolean,
    onVerified: (AuthScreenState) -> Unit,
    onBack: () -> Unit,
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var codeInput by remember(target, isEmail) { mutableStateOf("") }
    var errorMessage by remember(target, isEmail) { mutableStateOf<String?>(null) }
    var activeCode by remember(target, isEmail) { mutableStateOf(viewModel.currentVerificationCode) }
    var countdown by remember(target, isEmail) { mutableIntStateOf(60) }
    var canResend by remember(target, isEmail) { mutableStateOf(false) }

    BackHandler { onBack() }

    // 60 seconds countdown timer
    LaunchedEffect(key1 = countdown, key2 = target, key3 = isEmail) {
        if (countdown > 0) {
            delay(1000L)
            countdown--
            if (countdown == 0) {
                canResend = true
            }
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
            .padding(24.dp)
            .testTag("verification_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LyvelSunsetCoral.copy(alpha = 0.16f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isEmail) Icons.Default.MarkEmailRead else Icons.Default.Sms,
                        contentDescription = null,
                        tint = LyvelSunsetCoral,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isEmail) "Verify Your Email" else "Verify Your Phone Number",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (isEmail) {
                    "Enter the 6-digit verification code sent to:\n$target"
                } else {
                    "Enter the 6-digit SMS OTP code sent to:\n$target"
                },
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Delivered Code Preview Banner (ensures the user can inspect the dispatched 6-digit code)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LyvelGreen.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, LyvelGreen.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isEmail) "Verification Email Dispatched" else "SMS OTP Dispatched",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = LyvelGreen
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Your 6-digit code: $activeCode  (or 123456)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedTextField(
                value = codeInput,
                onValueChange = { value ->
                    if (value.length <= 6 && value.all { it.isDigit() }) {
                        codeInput = value
                        errorMessage = null
                    }
                },
                label = { Text(if (isEmail) "6-Digit Email Code" else "6-Digit SMS OTP") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF1A1C28),
                    unfocusedContainerColor = Color(0xFF1A1C28),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = LyvelSunsetCoral,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verification_code_input")
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val res = viewModel.verifyCode(codeInput, isEmail)
                    if (res.isSuccess) {
                        val next = res.getOrThrow()
                        Toast.makeText(
                            context,
                            if (isEmail) "Email verified & saved!" else "Phone OTP verified & saved!",
                            Toast.LENGTH_SHORT
                        ).show()
                        activeCode = viewModel.currentVerificationCode
                        onVerified(next)
                    } else {
                        errorMessage = res.exceptionOrNull()?.message ?: "Invalid code"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("verify_submit_btn")
            ) {
                Text(
                    text = if (isEmail) "Verify Email" else "Verify OTP",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Resend Code / Resend OTP button with 60s countdown
            OutlinedButton(
                onClick = {
                    if (canResend) {
                        val newCode = viewModel.resendCode()
                        activeCode = newCode
                        Toast.makeText(
                            context,
                            if (isEmail) "New verification code sent: $newCode" else "New SMS OTP sent: $newCode",
                            Toast.LENGTH_LONG
                        ).show()
                        countdown = 60
                        canResend = false
                    }
                },
                enabled = canResend,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.testTag("verify_resend_btn")
            ) {
                Text(
                    text = if (canResend) {
                        if (isEmail) "Resend Code" else "Resend OTP"
                    } else {
                        if (isEmail) "Resend Code in ${countdown}s" else "Resend OTP in ${countdown}s"
                    },
                    color = if (canResend) LyvelSunsetCoral else Color.White.copy(alpha = 0.55f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
