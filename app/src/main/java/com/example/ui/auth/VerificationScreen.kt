package com.example.ui.auth

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
    val activity = context as? Activity
    var codeInput by remember(target, isEmail) { mutableStateOf("") }
    var errorMessage by remember(target, isEmail) { mutableStateOf<String?>(null) }
    var smsStatusMessage by remember(target, isEmail) { mutableStateOf<String?>(null) }
    var smsStatusIsWarning by remember(target, isEmail) { mutableStateOf(false) }
    var attemptsLeft by remember(target, isEmail) { mutableIntStateOf(viewModel.verificationAttemptsLeft) }
    var countdown by remember(target, isEmail) { mutableIntStateOf(120) } // 2 minutes (120s)
    var timerSession by remember(target, isEmail) { mutableIntStateOf(0) }
    var canResend by remember(target, isEmail) { mutableStateOf(false) }
    var isVerifying by remember(target, isEmail) { mutableStateOf(false) }

    BackHandler { onBack() }

    val triggerSmsVerification: (Boolean, Boolean) -> Unit = { isResend, forceAttempt ->
        viewModel.sendPhoneVerificationSms(
            activity = activity,
            phoneNumber = target,
            isResend = isResend,
            forceAttempt = forceAttempt,
            onCodeSent = {
                smsStatusIsWarning = false
                smsStatusMessage = "SMS code sent to $target via Firebase Auth."
            },
            onAutoVerified = { nextState ->
                Toast.makeText(context, "Phone verified automatically!", Toast.LENGTH_SHORT).show()
                onVerified(nextState)
            },
            onFallbackInfo = { info, isWarning ->
                smsStatusIsWarning = isWarning
                smsStatusMessage = info
            }
        )
    }

    // Trigger Firebase Phone Auth SMS OTP when verifying a phone number
    LaunchedEffect(target, isEmail) {
        if (!isEmail) {
            triggerSmsVerification(false, false)
        }
    }

    // 120 seconds (2-minute) expiration timer
    LaunchedEffect(target, isEmail, timerSession) {
        countdown = 120
        canResend = false
        while (countdown > 0) {
            delay(1000L)
            countdown--
        }
        canResend = true
    }

    val mins = countdown / 60
    val secs = countdown % 60
    val timerFormatted = "%02d:%02d".format(mins, secs)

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
                    "Enter the 6-digit verification code sent to $target."
                } else {
                    "Firebase sent an SMS code to $target.\nCode expires in $timerFormatted • $attemptsLeft tries remaining."
                },
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )

            smsStatusMessage?.let { info ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = info,
                    fontSize = 11.sp,
                    color = if (smsStatusIsWarning) Color(0xFFFBBF24) else LyvelGreen,
                    textAlign = TextAlign.Center
                )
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
                label = { Text("6-Digit Verification Code") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("verification_error_text")
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (isVerifying) return@Button
                    isVerifying = true
                    if (isEmail) {
                        val res = viewModel.verifyCode(codeInput, isEmail = true)
                        attemptsLeft = viewModel.verificationAttemptsLeft
                        isVerifying = false
                        if (res.isSuccess) {
                            Toast.makeText(context, "Verified successfully!", Toast.LENGTH_SHORT).show()
                            onVerified(res.getOrNull() ?: AuthScreenState.ProfileSetup)
                        } else {
                            errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Invalid verification code."
                        }
                    } else {
                        viewModel.verifyPhoneOtp(codeInput) { res ->
                            attemptsLeft = viewModel.verificationAttemptsLeft
                            isVerifying = false
                            if (res.isSuccess) {
                                Toast.makeText(context, "Phone verified!", Toast.LENGTH_SHORT).show()
                                onVerified(res.getOrNull() ?: AuthScreenState.ProfileSetup)
                            } else {
                                errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Invalid SMS code."
                            }
                        }
                    }
                },
                enabled = !isVerifying,
                colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("verification_submit_btn")
            ) {
                if (isVerifying) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text("Verify Code", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(
                onClick = {
                    if (canResend || countdown == 0 || attemptsLeft == 0) {
                        viewModel.resendCode()
                        attemptsLeft = viewModel.verificationAttemptsLeft
                        timerSession++
                        errorMessage = null
                        if (!isEmail) {
                            triggerSmsVerification(true, false)
                        }
                        Toast.makeText(context, "New verification code sent to $target", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = canResend || countdown == 0 || attemptsLeft == 0
            ) {
                Text(
                    text = if (canResend || countdown == 0 || attemptsLeft == 0) {
                        "Resend Code"
                    } else {
                        "Expires in $timerFormatted"
                    },
                    color = if (canResend || countdown == 0 || attemptsLeft == 0) LyvelSunsetCoral else Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (!isEmail && smsStatusIsWarning && viewModel.canUseLiveFirebaseSms(context)) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = { triggerSmsVerification(false, true) },
                    modifier = Modifier.testTag("verification_send_live_sms_btn")
                ) {
                    Text(
                        text = "Try Sending Live Firebase SMS",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
