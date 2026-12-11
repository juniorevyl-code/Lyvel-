package com.example.ui.auth

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.LyvelGreen
import com.example.ui.theme.LyvelSunsetCoral
import com.example.ui.theme.LyvelViolet
import kotlinx.coroutines.launch

enum class AuthTab(val title: String) {
    LOGIN("Log In"),
    SIGN_UP("Create Account")
}

@Composable
fun AuthScreen(
    initialTab: AuthTab = AuthTab.LOGIN,
    onLoginSuccess: () -> Unit = {},
    onSignUpSuccess: () -> Unit = {},
    onForgotPassword: () -> Unit = {},
    onBack: () -> Unit = {},
    viewModel: AuthViewModel? = null,
    modifier: Modifier = Modifier
) {
    val effectiveViewModel: AuthViewModel = viewModel ?: viewModel()
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }

    BackHandler { onBack() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0B10), Color(0xFF140510), Color(0xFF0A0B10))
                )
            )
            .testTag("auth_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("auth_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            brush = Brush.linearGradient(listOf(LyvelViolet, LyvelSunsetCoral)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "▶", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "LYVEL",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = 3.sp,
                    color = Color.White
                )
            }

            // Dual Tab Selector: [Log In] | [Create Account]
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF161822),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .testTag("auth_tabs_container")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AuthTab.entries.forEach { tab ->
                        val isSelected = selectedTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isSelected) LyvelSunsetCoral else Color.Transparent
                                )
                                .clickable { selectedTab = tab }
                                .padding(vertical = 10.dp)
                                .testTag(if (tab == AuthTab.LOGIN) "auth_tab_login" else "auth_tab_signup"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.title,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "AuthTabTransition",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    AuthTab.LOGIN -> {
                        LoginFormContent(
                            viewModel = effectiveViewModel,
                            onLoginSuccess = onLoginSuccess,
                            onForgotPassword = onForgotPassword,
                            onSwitchToSignUp = { selectedTab = AuthTab.SIGN_UP }
                        )
                    }
                    AuthTab.SIGN_UP -> {
                        SignUpFormContent(
                            viewModel = effectiveViewModel,
                            onSignUpSuccess = onSignUpSuccess,
                            onSwitchToLogin = { selectedTab = AuthTab.LOGIN }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginFormContent(
    viewModel: AuthViewModel,
    onLoginSuccess: () -> Unit,
    onForgotPassword: () -> Unit,
    onSwitchToSignUp: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var usernameOrEmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
            .testTag("login_auth_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Welcome Back",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Enter your username or email and password",
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.65f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        OutlinedTextField(
            value = usernameOrEmail,
            onValueChange = { usernameOrEmail = it; errorMessage = null },
            label = { Text("Username or Email") },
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

        OutlinedTextField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle password visibility",
                        tint = Color.White.copy(alpha = 0.6f)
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = LyvelGreen, modifier = Modifier.size(14.dp))
                Text("Secure Login", fontSize = 12.sp, color = LyvelGreen)
            }

            TextButton(onClick = onForgotPassword) {
                Text("Forgot Password?", fontSize = 13.sp, color = LyvelSunsetCoral)
            }
        }

        errorMessage?.let { msg ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = msg,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("login_error_text")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val identifier = usernameOrEmail.trim()
                if (identifier.isBlank()) {
                    errorMessage = "Please enter your username or email."
                    return@Button
                }
                if (password.isBlank()) {
                    errorMessage = "Please enter your password."
                    return@Button
                }

                coroutineScope.launch {
                    isLoading = true
                    errorMessage = null
                    when (val outcome = viewModel.login(identifier, password)) {
                        is LoginOutcome.Success -> onLoginSuccess()
                        is LoginOutcome.NeedsEmailVerification -> {
                            Toast.makeText(context, "Please verify your email address first.", Toast.LENGTH_LONG).show()
                            viewModel.navigateTo(AuthScreenState.VerifyEmail(outcome.email))
                        }
                        is LoginOutcome.Error -> errorMessage = outcome.message
                    }
                    isLoading = false
                }
            },
            enabled = !isLoading && !isGoogleLoading,
            colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("login_submit_btn")
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Text("Log In", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedButton(
            onClick = {
                isGoogleLoading = true
                GoogleSignInHelper.performGoogleSignIn(
                    context = context,
                    scope = coroutineScope,
                    onSuccess = {
                        coroutineScope.launch {
                            viewModel.syncGoogleUser()
                            isGoogleLoading = false
                            onLoginSuccess()
                        }
                    },
                    onError = { errorMsg ->
                        isGoogleLoading = false
                        errorMessage = errorMsg
                    },
                    onCancelled = {
                        isGoogleLoading = false
                    }
                )
            },
            enabled = !isLoading && !isGoogleLoading,
            shape = RoundedCornerShape(26.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("google_login_btn")
        ) {
            if (isGoogleLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text("Continue with Google", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .padding(bottom = 24.dp)
                .clickable { onSwitchToSignUp() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Don't have an account? ",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
            Text(
                text = "Create Account",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = LyvelSunsetCoral
            )
        }
    }
}

@Composable
private fun SignUpFormContent(
    viewModel: AuthViewModel,
    onSignUpSuccess: () -> Unit,
    onSwitchToLogin: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
            .testTag("signup_auth_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Create Account",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Join LYVEL – Connect, Share, and Discover",
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.65f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Full Name
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it; errorMessage = null },
            label = { Text("Full Name") },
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
                .testTag("signup_fullname_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Username
        OutlinedTextField(
            value = username,
            onValueChange = { username = it; errorMessage = null },
            label = { Text("Username") },
            placeholder = { Text("e.g. alex_dev", color = Color.Gray) },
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
                .testTag("signup_username_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Email
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; errorMessage = null },
            label = { Text("Email Address") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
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
                .testTag("signup_email_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Password
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            label = { Text("Password (min 6 characters)") },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle password visibility",
                        tint = Color.White.copy(alpha = 0.6f)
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
                .testTag("signup_password_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Confirm Password
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; errorMessage = null },
            label = { Text("Confirm Password") },
            singleLine = true,
            visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                    Icon(
                        imageVector = if (confirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle confirm password visibility",
                        tint = Color.White.copy(alpha = 0.6f)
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
                .testTag("signup_confirm_password_input")
        )

        errorMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = msg,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("signup_error_text")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val name = fullName.trim()
                val uname = username.trim()
                val mail = email.trim()
                val pass = password.trim()
                val confirmPass = confirmPassword.trim()

                if (name.isBlank()) {
                    errorMessage = "Please enter your full name."
                    return@Button
                }
                if (uname.length < 3) {
                    errorMessage = "Username must be at least 3 characters."
                    return@Button
                }
                if (mail.isBlank() || !mail.contains("@")) {
                    errorMessage = "Please enter a valid email address."
                    return@Button
                }
                if (pass.length < 6) {
                    errorMessage = "Password must be at least 6 characters."
                    return@Button
                }
                if (pass != confirmPass) {
                    errorMessage = "Passwords do not match. Please re-enter confirm password."
                    return@Button
                }

                coroutineScope.launch {
                    isLoading = true
                    errorMessage = null
                    when (val outcome = viewModel.signUp(name, uname, mail, pass, confirmPass)) {
                        is LoginOutcome.Success, is LoginOutcome.NeedsEmailVerification -> onSignUpSuccess()
                        is LoginOutcome.Error -> errorMessage = outcome.message
                    }
                    isLoading = false
                }
            },
            enabled = !isLoading && !isGoogleLoading,
            colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("signup_submit_btn")
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Text("Create Account", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                isGoogleLoading = true
                GoogleSignInHelper.performGoogleSignIn(
                    context = context,
                    scope = coroutineScope,
                    onSuccess = {
                        coroutineScope.launch {
                            viewModel.syncGoogleUser()
                            isGoogleLoading = false
                            onSignUpSuccess()
                        }
                    },
                    onError = { errorMsg ->
                        isGoogleLoading = false
                        errorMessage = errorMsg
                    },
                    onCancelled = {
                        isGoogleLoading = false
                    }
                )
            },
            enabled = !isLoading && !isGoogleLoading,
            shape = RoundedCornerShape(26.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("google_signup_btn")
        ) {
            if (isGoogleLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text("Sign up with Google", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier
                .padding(bottom = 24.dp)
                .clickable { onSwitchToLogin() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Already have an account? ",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
            Text(
                text = "Log In",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = LyvelSunsetCoral
            )
        }
    }
}
