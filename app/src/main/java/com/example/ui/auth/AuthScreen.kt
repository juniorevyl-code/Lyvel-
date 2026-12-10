package com.example.ui.auth

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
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

enum class AuthTab(val title: String) {
    LOGIN("Log In"),
    SIGN_UP("Create Account")
}

private enum class AuthPendingVerifyType {
    EMAIL,
    PHONE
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
                    Text(text = "▶", color = Color.White, fontSize = 14.sp)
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
private fun CountrySelectorRow(
    selectedCountry: CountryCode,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1A1C28),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenPicker() }
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
            .testTag("country_selector_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Which country are you from?",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = selectedCountry.flag, fontSize = 18.sp)
                    Text(
                        text = "${selectedCountry.name} (${selectedCountry.dialCode})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = "Select country",
                tint = LyvelSunsetCoral
            )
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
    var selectedCountry by remember { mutableStateOf(CountryDirectory.kenyaDefault) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var usePhoneLogin by remember { mutableStateOf(true) }
    var localPhone by remember { mutableStateOf("") }
    var usernameOrEmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val formattedPhone = remember(selectedCountry, localPhone) {
        CountryDirectory.normalizePhoneNumber(selectedCountry.dialCode, localPhone)
    }

    val pendingVerifyType by remember {
        mutableStateOf(
            when {
                !viewModel.isPhoneVerified && viewModel.registeredPhone.isNotBlank() -> AuthPendingVerifyType.PHONE
                !viewModel.isEmailVerified && viewModel.registeredEmail.isNotBlank() -> AuthPendingVerifyType.EMAIL
                else -> null
            }
        )
    }
    val pendingVerifyTarget by remember {
        mutableStateOf(
            when {
                !viewModel.isPhoneVerified && viewModel.registeredPhone.isNotBlank() -> viewModel.registeredPhone
                !viewModel.isEmailVerified && viewModel.registeredEmail.isNotBlank() -> viewModel.registeredEmail
                else -> ""
            }
        )
    }

    if (showCountryPicker) {
        CountryPickerDialog(
            selectedCountry = selectedCountry,
            onSelectCountry = {
                selectedCountry = it
                localPhone = CountryDirectory.sanitizeLocalNumberInput(it.dialCode, localPhone)
            },
            onDismiss = { showCountryPicker = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
            .testTag("login_auth_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Log in to LYVEL",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Phone number, username, or email",
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.65f)
        )

        if (pendingVerifyType != null) {
            Spacer(modifier = Modifier.height(14.dp))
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
                                text = if (pendingVerifyType == AuthPendingVerifyType.EMAIL) "Email Not Verified" else "Phone Not Verified",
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
                                isEmail = pendingVerifyType == AuthPendingVerifyType.EMAIL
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
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Switch between Phone Number and Username/Email
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = usePhoneLogin,
                onClick = { usePhoneLogin = true; errorMessage = null },
                label = { Text("Phone Number") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = LyvelSunsetCoral,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = !usePhoneLogin,
                onClick = { usePhoneLogin = false; errorMessage = null },
                label = { Text("Username / Email") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = LyvelSunsetCoral,
                    selectedLabelColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (usePhoneLogin) {
            CountrySelectorRow(
                selectedCountry = selectedCountry,
                onOpenPicker = { showCountryPicker = true }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = localPhone,
                onValueChange = { raw ->
                    localPhone = CountryDirectory.sanitizeLocalNumberInput(selectedCountry.dialCode, raw)
                    errorMessage = null
                },
                label = { Text("Phone number (e.g. 712345678)") },
                prefix = {
                    Text(
                        text = "${selectedCountry.dialCode} ",
                        color = LyvelSunsetCoral,
                        fontWeight = FontWeight.Bold
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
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
                    .testTag("login_phone_input")
            )

            if (formattedPhone.isNotBlank()) {
                Text(
                    text = "Formatted: $formattedPhone",
                    fontSize = 11.sp,
                    color = LyvelGreen,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .padding(top = 4.dp, start = 4.dp)
                )
            }
        } else {
            OutlinedTextField(
                value = usernameOrEmail,
                onValueChange = {
                    usernameOrEmail = it
                    errorMessage = null
                },
                label = { Text("Username or email") },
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
        }

        Spacer(modifier = Modifier.height(12.dp))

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
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = LyvelGreen, modifier = Modifier.size(14.dp))
                Text("Stay logged in", fontSize = 12.sp, color = LyvelGreen)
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

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                val identifier = if (usePhoneLogin) formattedPhone else usernameOrEmail.trim()
                if (identifier.isBlank()) {
                    errorMessage = if (usePhoneLogin) "Please enter your phone number." else "Please enter your username or email."
                    return@Button
                }
                if (password.isBlank()) {
                    errorMessage = "Please enter your password."
                    return@Button
                }

                when (val outcome = viewModel.login(identifier, password, rememberMe = true)) {
                    is LoginOutcome.Success -> onLoginSuccess()
                    is LoginOutcome.EmailNotVerified -> viewModel.startVerificationFor(outcome.email, isEmail = true)
                    is LoginOutcome.PhoneNotVerified -> viewModel.startVerificationFor(outcome.phone, isEmail = false)
                    is LoginOutcome.NewDeviceAlert -> { /* Handled via AuthScreenState.NewDeviceWarning */ }
                    is LoginOutcome.Error -> errorMessage = outcome.message
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("login_submit_btn")
        ) {
            Text("Log In", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }

        Spacer(modifier = Modifier.height(20.dp))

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
    var selectedCountry by remember { mutableStateOf(CountryDirectory.kenyaDefault) }
    var showCountryPicker by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var localPhone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var agreeTerms by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val formattedPhone = remember(selectedCountry, localPhone) {
        CountryDirectory.normalizePhoneNumber(selectedCountry.dialCode, localPhone)
    }

    val passwordStrength = remember(password) {
        when {
            password.length < 6 -> "Weak"
            password.length < 9 || !password.any { it.isDigit() } -> "Fair"
            else -> "Strong"
        }
    }
    val strengthColor = when (passwordStrength) {
        "Weak" -> Color.Red
        "Fair" -> Color(0xFFF59E0B)
        else -> LyvelGreen
    }

    if (showCountryPicker) {
        CountryPickerDialog(
            selectedCountry = selectedCountry,
            onSelectCountry = {
                selectedCountry = it
                localPhone = CountryDirectory.sanitizeLocalNumberInput(it.dialCode, localPhone)
            },
            onDismiss = { showCountryPicker = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
            .testTag("signup_auth_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Create New Account",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "1 phone number = 1 verified LYVEL account",
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.65f)
        )

        Spacer(modifier = Modifier.height(14.dp))

        CountrySelectorRow(
            selectedCountry = selectedCountry,
            onOpenPicker = { showCountryPicker = true }
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = localPhone,
            onValueChange = { raw ->
                localPhone = CountryDirectory.sanitizeLocalNumberInput(selectedCountry.dialCode, raw)
                errorMessage = null
            },
            label = { Text("Phone number (e.g. 712345678)") },
            prefix = {
                Text(
                    text = "${selectedCountry.dialCode} ",
                    color = LyvelSunsetCoral,
                    fontWeight = FontWeight.Bold
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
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
                .testTag("signup_phone_input")
        )

        if (formattedPhone.isNotBlank()) {
            Text(
                text = "Your LYVEL number: $formattedPhone",
                fontSize = 11.sp,
                color = LyvelGreen,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(top = 4.dp, start = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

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

        OutlinedTextField(
            value = username,
            onValueChange = { username = it; errorMessage = null },
            label = { Text("Username") },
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

        OutlinedTextField(
            value = email,
            onValueChange = { email = it; errorMessage = null },
            label = { Text("Email address (Optional)") },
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

        if (password.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Password strength:", fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                Text(passwordStrength, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = strengthColor)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; errorMessage = null },
            label = { Text("Confirm Password") },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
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

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { agreeTerms = !agreeTerms },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = agreeTerms,
                onCheckedChange = { agreeTerms = it },
                colors = CheckboxDefaults.colors(
                    checkedColor = LyvelSunsetCoral,
                    uncheckedColor = Color.White.copy(alpha = 0.4f),
                    checkmarkColor = Color.White
                ),
                modifier = Modifier.testTag("signup_terms_checkbox")
            )
            Text(
                text = "I agree to the Terms of Service & Privacy Policy",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
        }

        errorMessage?.let { msg ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = msg,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("signup_error_text")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = {
                if (formattedPhone.length < 8) {
                    errorMessage = "Please enter a valid phone number."
                    return@Button
                }
                if (fullName.isBlank()) {
                    errorMessage = "Please enter your full name."
                    return@Button
                }
                if (username.isBlank()) {
                    errorMessage = "Please choose a username."
                    return@Button
                }
                if (email.isNotBlank() && (!email.contains("@") || !email.contains("."))) {
                    errorMessage = "Please enter a valid email address."
                    return@Button
                }
                if (password.length < 6) {
                    errorMessage = "Password must be at least 6 characters."
                    return@Button
                }
                if (password != confirmPassword) {
                    errorMessage = "Passwords do not match."
                    return@Button
                }
                if (!agreeTerms) {
                    errorMessage = "Please agree to the Terms of Service."
                    return@Button
                }

                val result = viewModel.signUp(
                    fullName = fullName.trim(),
                    username = username.trim().lowercase(),
                    email = email.trim(),
                    phone = formattedPhone,
                    pass = password
                )
                if (result.isSuccess) {
                    val nextScreen = result.getOrNull()
                    if (nextScreen != null) {
                        viewModel.navigateTo(nextScreen)
                    } else {
                        onSignUpSuccess()
                    }
                    Toast.makeText(context, "SMS verification sent to $formattedPhone", Toast.LENGTH_SHORT).show()
                } else {
                    errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Failed to create account."
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("signup_submit_btn")
        ) {
            Text("Create Account", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }

        Spacer(modifier = Modifier.height(16.dp))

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

@Composable
fun NewDeviceWarningScreen(
    identifier: String,
    onConfirmYes: () -> Unit,
    onConfirmNo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0B10), Color(0xFF140510), Color(0xFF0A0B10))
                )
            )
            .padding(24.dp)
            .testTag("new_device_warning_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1A1520),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, LyvelSunsetCoral.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = "Security Warning",
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "New Device Login Alert",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Someone tried to login to $identifier from a new phone. Was it you?",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onConfirmNo,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("new_device_no_btn")
                    ) {
                        Text("No, Lock It", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onConfirmYes,
                        colors = ButtonDefaults.buttonColors(containerColor = LyvelSunsetCoral),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("new_device_yes_btn")
                    ) {
                        Text("Yes, Was Me", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
