package com.example.ui.auth

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelSunsetCoral
import com.google.firebase.auth.FirebaseUser

private enum class UnverifiedTargetType {
    EMAIL,
    PHONE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginAuthScreen(
    onLoginSuccess: () -> Unit,
    onGoogleAuthSuccess: (FirebaseUser) -> Unit,
    onForgotPassword: () -> Unit,
    onNavigateSignUp: () -> Unit,
    onBack: () -> Unit,
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Track unverified account status clearly on the login screen
    var pendingVerifyType by remember {
        mutableStateOf(
            when {
                !viewModel.isEmailVerified && viewModel.registeredEmail.isNotBlank() -> UnverifiedTargetType.EMAIL
                !viewModel.isPhoneVerified && viewModel.registeredPhone.isNotBlank() -> UnverifiedTargetType.PHONE
                else -> null
            }
        )
    }
    var pendingVerifyTarget by remember {
        mutableStateOf(
            when {
                !viewModel.isEmailVerified && viewModel.registeredEmail.isNotBlank() -> viewModel.registeredEmail
                !viewModel.isPhoneVerified && viewModel.registeredPhone.isNotBlank() -> viewModel.registeredPhone
                else -> ""
            }
        )
    }

    BackHandler { onBack() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0B10), Color(0xFF140510), Color(0xFF0A0B10))
                )
            )
            .padding(24.dp)
            .testTag("login_auth_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Logo & Title
            Text(
                text = "LYVEL",
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = 4.sp,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Welcome back. Log in to continue.",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.7f)
            )

            // Persistent verification status indicator if a user recently signed up or is verified
            if (pendingVerifyType != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF3B1219),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .testTag("login_unverified_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = if (pendingVerifyType == UnverifiedTargetType.EMAIL) {
                                        "Email Not Verified"
                                    } else {
                                        "Phone Not Verified"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = pendingVerifyTarget,
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.75f)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.startVerificationFor(
                                    target = pendingVerifyTarget,
                                    isEmail = pendingVerifyType == UnverifiedTargetType.EMAIL
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("login_verify_now_btn")
                        ) {
                            Text("Verify Now", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            } else if (viewModel.registeredEmail.isNotBlank() && viewModel.isEmailVerified && viewModel.isPhoneVerified) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LyvelGreen.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = LyvelGreen, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Account Verified (${viewModel.registeredEmail})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LyvelGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Identifier Input
            OutlinedTextField(
                value = identifier,
                onValueChange = {
                    identifier = it
                    errorMessage = null
                },
                label = { Text("Username, email, or phone") },
                singleLine = true,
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
                    .testTag("login_identifier_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Password Input
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle Password",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }
                },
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
                    .testTag("login_password_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Remember Me & Forgot Password
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { rememberMe = !rememberMe }
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        colors = CheckboxDefaults.colors(checkedColor = LyvelSunsetCoral)
                    )
                    Text(
                        text = "Remember me",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }

                TextTextButton(
                    onClick = onForgotPassword,
                    modifier = Modifier.testTag("forgot_password_link")
                ) {
                    Text(
                        text = "Forgot password?",
                        fontSize = 13.sp,
                        color = LyvelSunsetCoral,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Login Button
            Button(
                onClick = {
                    when (val outcome = viewModel.login(identifier, password, rememberMe)) {
                        is LoginOutcome.Success -> {
                            Toast.makeText(context, "Logged in successfully!", Toast.LENGTH_SHORT).show()
                            onLoginSuccess()
                        }
                        is LoginOutcome.EmailNotVerified -> {
                            pendingVerifyType = UnverifiedTargetType.EMAIL
                            pendingVerifyTarget = outcome.email
                            errorMessage = "Email Not Verified. Verify your email before logging in."
                        }
                        is LoginOutcome.PhoneNotVerified -> {
                            pendingVerifyType = UnverifiedTargetType.PHONE
                            pendingVerifyTarget = outcome.phone
                            errorMessage = "Phone Not Verified. Verify your phone OTP before logging in."
                        }
                        is LoginOutcome.Error -> {
                            errorMessage = outcome.message
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("login_submit_btn")
            ) {
                Text(
                    text = "Log In",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.16f))
                Text(
                    text = "  OR  ",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.5f),
                    fontWeight = FontWeight.SemiBold
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.16f))
            }

            Spacer(modifier = Modifier.height(16.dp))

            GoogleSignInButton(
                onAuthSuccess = { user ->
                    errorMessage = null
                    onGoogleAuthSuccess(user)
                },
                onAuthError = { msg ->
                    errorMessage = msg
                },
                label = "Sign in with Google",
                testTag = "login_google_btn"
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Sign Up Redirect
            Row(
                modifier = Modifier
                    .padding(bottom = 24.dp)
                    .testTag("navigate_signup_link"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Don't have an account? ",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Text(
                    text = "Sign Up.",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = LyvelSunsetCoral,
                    modifier = Modifier.clickable { onNavigateSignUp() }
                )
            }
        }
    }
}

@Composable
private fun TextTextButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .clickable { onClick() }
            .padding(4.dp)
    ) {
        content()
    }
}
