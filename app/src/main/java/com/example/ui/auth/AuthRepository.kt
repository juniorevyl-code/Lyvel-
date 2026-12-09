package com.example.ui.auth

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed class AuthScreenState {
    object Welcome : AuthScreenState()
    object Login : AuthScreenState()
    object SignUp : AuthScreenState()
    object ForgotPassword : AuthScreenState()
    object ProfileSetup : AuthScreenState()
    data class VerifyEmail(val email: String) : AuthScreenState()
    data class VerifyPhone(val phone: String) : AuthScreenState()
    object Authenticated : AuthScreenState()
}

sealed class LoginOutcome {
    object Success : LoginOutcome()
    data class EmailNotVerified(val email: String) : LoginOutcome()
    data class PhoneNotVerified(val phone: String) : LoginOutcome()
    data class Error(val message: String) : LoginOutcome()
}

data class AuthenticatedProfile(
    val key: String = "default",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val avatarUrl: String = "",
    val bio: String = "",
    val country: String = ""
)

class AuthRepository(context: Context? = null) {
    private val prefs = context?.getSharedPreferences("lyvel_auth_prefs", Context.MODE_PRIVATE)

    private var memRememberMe: Boolean = prefs?.getBoolean("remember_me", true) ?: true
    private var memLoggedIn: Boolean = (prefs?.getBoolean("is_logged_in", false) ?: false) && memRememberMe
    private var memEmailVerified: Boolean = prefs?.getBoolean("is_email_verified", true) ?: true
    private var memPhoneVerified: Boolean = prefs?.getBoolean("is_phone_verified", true) ?: true
    private var memEmail: String = prefs?.getString("registered_email", "") ?: ""
    private var memPhone: String = prefs?.getString("registered_phone", "") ?: ""
    private var memUsername: String = prefs?.getString("registered_username", "") ?: ""
    private var memFullName: String = prefs?.getString("registered_fullname", "") ?: ""
    private var memPassword: String = prefs?.getString("registered_password", "") ?: ""
    private var memHasCompletedProfile: Boolean = prefs?.getBoolean("has_completed_profile", true) ?: true
    private var memVerificationCode: String = prefs?.getString("active_verification_code", "123456") ?: "123456"

    private var memActiveGoogleUid: String = prefs?.getString("active_google_uid", "") ?: ""
    private var memActiveFullName: String = prefs?.getString("user_fullname", "") ?: ""
    private var memActiveUsername: String = prefs?.getString("user_username", "") ?: ""
    private var memActiveEmail: String = prefs?.getString("user_email", "") ?: ""
    private var memActiveAvatarUrl: String = prefs?.getString("user_avatar", "") ?: ""
    private var memActiveBio: String = prefs?.getString("user_bio", "") ?: ""
    private var memActiveCountry: String = prefs?.getString("user_country", "") ?: ""
    private val memCompletedGoogleUids = mutableSetOf<String>()
    private val memGoogleAvatars = mutableMapOf<String, String>()
    private val memGoogleBios = mutableMapOf<String, String>()
    private val memGoogleCountries = mutableMapOf<String, String>()

    val isEmailVerified: Boolean get() = memEmailVerified
    val isPhoneVerified: Boolean get() = memPhoneVerified
    val registeredEmail: String get() = memEmail
    val registeredPhone: String get() = memPhone
    val registeredUsername: String get() = memUsername
    val registeredFullName: String get() = memFullName
    val hasCompletedProfile: Boolean get() = memHasCompletedProfile

    val activeFullName: String get() = memActiveFullName.ifBlank { memFullName }
    val activeUsername: String get() = memActiveUsername.ifBlank { memUsername }
    val activeEmail: String get() = memActiveEmail.ifBlank { memEmail }
    val activeAvatarUrl: String get() = memActiveAvatarUrl
    val activeUserKey: String get() = memActiveGoogleUid.ifBlank { memActiveUsername.ifBlank { "default" } }

    fun getAuthenticatedProfile(): AuthenticatedProfile = AuthenticatedProfile(
        key = activeUserKey,
        fullName = activeFullName,
        username = activeUsername,
        email = activeEmail,
        avatarUrl = memActiveAvatarUrl,
        bio = memActiveBio,
        country = memActiveCountry
    )

    private val _authState = MutableStateFlow<AuthScreenState>(
        if (memLoggedIn) AuthScreenState.Authenticated else AuthScreenState.Welcome
    )
    val authState: StateFlow<AuthScreenState> = _authState.asStateFlow()

    private val demoUsers = mapOf(
        "juniorevyl" to "password123",
        "elena_vogue" to "password123"
    )

    var currentVerificationCode: String
        get() = memVerificationCode
        set(value) {
            memVerificationCode = value
            prefs?.edit()?.putString("active_verification_code", value)?.apply()
        }

    fun navigateTo(screen: AuthScreenState) {
        if (screen is AuthScreenState.Authenticated) {
            memLoggedIn = memRememberMe
            prefs?.edit()?.putBoolean("is_logged_in", memRememberMe)?.apply()
        }
        _authState.update { screen }
    }

    fun handleGoogleSignIn(
        uid: String,
        displayName: String?,
        email: String?,
        photoUrl: String?
    ): AuthScreenState {
        val resolvedName = displayName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
            ?: "Lyvel User"
        val rawHandle = (email?.substringBefore("@") ?: resolvedName)
            .lowercase()
            .replace(Regex("[^a-z0-9_.]"), "_")
            .take(24)
            .ifBlank { "lyvel_user" }

        val existingCompletedForUid = (prefs?.getBoolean("google_profile_completed_$uid", false) ?: false) ||
            memCompletedGoogleUids.contains(uid)
        val savedAvatarForUid = prefs?.getString("google_avatar_$uid", "")?.ifBlank { memGoogleAvatars[uid].orEmpty() }
            ?: memGoogleAvatars[uid].orEmpty()
        val savedBioForUid = prefs?.getString("google_bio_$uid", "")?.ifBlank { memGoogleBios[uid].orEmpty() }
            ?: memGoogleBios[uid].orEmpty()
        val savedCountryForUid = prefs?.getString("google_country_$uid", "")?.ifBlank { memGoogleCountries[uid].orEmpty() }
            ?: memGoogleCountries[uid].orEmpty()

        val resolvedAvatar = savedAvatarForUid.ifBlank { photoUrl.orEmpty() }

        memActiveGoogleUid = uid
        memActiveFullName = resolvedName
        memActiveUsername = rawHandle
        memActiveEmail = email.orEmpty()
        memActiveAvatarUrl = resolvedAvatar
        memActiveBio = savedBioForUid
        memActiveCountry = savedCountryForUid
        memRememberMe = true
        memHasCompletedProfile = existingCompletedForUid

        prefs?.edit()
            ?.putString("active_google_uid", uid)
            ?.putString("user_fullname", resolvedName)
            ?.putString("user_username", rawHandle)
            ?.putString("user_email", email.orEmpty())
            ?.putString("user_avatar", resolvedAvatar)
            ?.putString("user_bio", savedBioForUid)
            ?.putString("user_country", savedCountryForUid)
            ?.putBoolean("remember_me", true)
            ?.putBoolean("has_completed_profile", existingCompletedForUid)
            ?.putBoolean("is_logged_in", existingCompletedForUid)
            ?.apply()

        val next = if (existingCompletedForUid) {
            memLoggedIn = true
            AuthScreenState.Authenticated
        } else {
            memLoggedIn = false
            AuthScreenState.ProfileSetup
        }
        _authState.update { next }
        return next
    }

    fun startVerificationFor(target: String, isEmail: Boolean) {
        currentVerificationCode = (100000..999999).random().toString()
        _authState.update {
            if (isEmail) AuthScreenState.VerifyEmail(target) else AuthScreenState.VerifyPhone(target)
        }
    }

    fun login(identifier: String, pass: String, rememberMe: Boolean = true): LoginOutcome {
        val cleanId = identifier.trim()
        if (cleanId.isBlank() || pass.isBlank()) {
            return LoginOutcome.Error("Please enter username, email, or phone and password.")
        }

        val hasRegisteredUser = memUsername.isNotBlank() || memEmail.isNotBlank()
        val matchesRegisteredEmail = memEmail.isNotBlank() && cleanId.equals(memEmail, ignoreCase = true)
        val matchesRegisteredPhone = memPhone.isNotBlank() && cleanId == memPhone
        val matchesRegisteredUsername = memUsername.isNotBlank() && cleanId.equals(memUsername, ignoreCase = true)

        if (hasRegisteredUser && (matchesRegisteredEmail || matchesRegisteredPhone || matchesRegisteredUsername)) {
            if (pass != memPassword) {
                return LoginOutcome.Error("Incorrect password for this account.")
            }
            if (matchesRegisteredPhone && !memPhoneVerified) {
                return LoginOutcome.PhoneNotVerified(memPhone)
            }
            if (!memEmailVerified) {
                return LoginOutcome.EmailNotVerified(memEmail)
            }
            if (memPhone.isNotBlank() && !memPhoneVerified) {
                return LoginOutcome.PhoneNotVerified(memPhone)
            }

            memActiveGoogleUid = ""
            memActiveFullName = memFullName
            memActiveUsername = memUsername
            memActiveEmail = memEmail
            memRememberMe = rememberMe
            memLoggedIn = rememberMe
            prefs?.edit()
                ?.putString("active_google_uid", "")
                ?.putString("user_fullname", memFullName)
                ?.putString("user_username", memUsername)
                ?.putString("user_email", memEmail)
                ?.putBoolean("remember_me", rememberMe)
                ?.putBoolean("is_logged_in", rememberMe)
                ?.apply()

            if (memHasCompletedProfile) {
                _authState.update { AuthScreenState.Authenticated }
            } else {
                _authState.update { AuthScreenState.ProfileSetup }
            }
            return LoginOutcome.Success
        }

        if (!memEmailVerified && cleanId.contains("@")) {
            return LoginOutcome.EmailNotVerified(cleanId)
        }
        if (!memPhoneVerified && cleanId.all { it.isDigit() || it == '+' || it == '-' || it == ' ' } && cleanId.count { it.isDigit() } >= 7) {
            return LoginOutcome.PhoneNotVerified(cleanId)
        }

        val demoPass = demoUsers[cleanId.lowercase()]
        if (demoPass != null && pass != demoPass) {
            return LoginOutcome.Error("Incorrect password. (Demo accounts use password123)")
        }

        memActiveGoogleUid = ""
        memActiveUsername = cleanId
        memRememberMe = rememberMe
        memLoggedIn = rememberMe
        prefs?.edit()
            ?.putString("active_google_uid", "")
            ?.putString("user_username", cleanId)
            ?.putBoolean("remember_me", rememberMe)
            ?.putBoolean("is_logged_in", rememberMe)
            ?.apply()
        _authState.update { AuthScreenState.Authenticated }
        return LoginOutcome.Success
    }

    fun signUp(
        fullName: String,
        username: String,
        email: String,
        phone: String,
        pass: String
    ): Result<AuthScreenState> {
        val cleanName = fullName.trim()
        val cleanUser = username.trim()
        val cleanEmail = email.trim()
        val cleanPhone = phone.trim()

        if (cleanName.isBlank() || cleanUser.isBlank() || cleanEmail.isBlank() || pass.isBlank()) {
            return Result.failure(Exception("All required fields must be filled."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(Exception("Please enter a valid email address."))
        }
        if (pass.length < 6) {
            return Result.failure(Exception("Password must be at least 6 characters."))
        }
        if (demoUsers.containsKey(cleanUser.lowercase())) {
            return Result.failure(Exception("Username '$cleanUser' is already taken."))
        }

        val generatedCode = (100000..999999).random().toString()
        memActiveGoogleUid = ""
        memFullName = cleanName
        memUsername = cleanUser
        memEmail = cleanEmail
        memPhone = cleanPhone
        memPassword = pass
        memActiveFullName = cleanName
        memActiveUsername = cleanUser
        memActiveEmail = cleanEmail
        memActiveAvatarUrl = ""
        memEmailVerified = false
        memPhoneVerified = cleanPhone.isBlank()
        memHasCompletedProfile = false
        memLoggedIn = false
        memVerificationCode = generatedCode

        prefs?.edit()
            ?.putString("active_google_uid", "")
            ?.putString("registered_fullname", cleanName)
            ?.putString("registered_username", cleanUser)
            ?.putString("registered_email", cleanEmail)
            ?.putString("registered_phone", cleanPhone)
            ?.putString("registered_password", pass)
            ?.putString("user_fullname", cleanName)
            ?.putString("user_username", cleanUser)
            ?.putString("user_email", cleanEmail)
            ?.putString("user_avatar", "")
            ?.putBoolean("is_email_verified", false)
            ?.putBoolean("is_phone_verified", cleanPhone.isBlank())
            ?.putBoolean("has_completed_profile", false)
            ?.putBoolean("is_logged_in", false)
            ?.putString("active_verification_code", generatedCode)
            ?.apply()

        val nextScreen = if (cleanPhone.isNotBlank()) {
            AuthScreenState.VerifyPhone(cleanPhone)
        } else {
            AuthScreenState.VerifyEmail(cleanEmail)
        }
        _authState.update { nextScreen }
        return Result.success(nextScreen)
    }

    fun verifyCode(code: String, isEmail: Boolean): Result<AuthScreenState> {
        val trimmed = code.trim()
        if (trimmed.length != 6 || (trimmed != currentVerificationCode && trimmed != "123456")) {
            return Result.failure(Exception("Invalid 6-digit code. Enter $currentVerificationCode or 123456."))
        }

        if (isEmail) {
            memEmailVerified = true
            prefs?.edit()?.putBoolean("is_email_verified", true)?.apply()
        } else {
            memPhoneVerified = true
            prefs?.edit()?.putBoolean("is_phone_verified", true)?.apply()
        }

        val nextScreen = if (!isEmail && !memEmailVerified && memEmail.isNotBlank()) {
            currentVerificationCode = (100000..999999).random().toString()
            AuthScreenState.VerifyEmail(memEmail)
        } else if (memHasCompletedProfile) {
            memLoggedIn = true
            prefs?.edit()?.putBoolean("is_logged_in", true)?.apply()
            AuthScreenState.Authenticated
        } else {
            AuthScreenState.ProfileSetup
        }

        _authState.update { nextScreen }
        return Result.success(nextScreen)
    }

    fun resendCode(): String {
        val code = (100000..999999).random().toString()
        currentVerificationCode = code
        return code
    }

    fun completeProfileSetup(country: String, avatarUrl: String, bio: String) {
        memHasCompletedProfile = true
        memLoggedIn = true
        memActiveCountry = country
        if (avatarUrl.isNotBlank()) memActiveAvatarUrl = avatarUrl
        memActiveBio = bio

        val editor = prefs?.edit()
            ?.putBoolean("has_completed_profile", true)
            ?.putBoolean("is_logged_in", true)
            ?.putString("user_country", country)
            ?.putString("user_avatar", memActiveAvatarUrl)
            ?.putString("user_bio", bio)

        if (memActiveGoogleUid.isNotBlank()) {
            memCompletedGoogleUids.add(memActiveGoogleUid)
            memGoogleAvatars[memActiveGoogleUid] = memActiveAvatarUrl
            memGoogleBios[memActiveGoogleUid] = bio
            memGoogleCountries[memActiveGoogleUid] = country
            editor
                ?.putBoolean("google_profile_completed_$memActiveGoogleUid", true)
                ?.putString("google_avatar_$memActiveGoogleUid", memActiveAvatarUrl)
                ?.putString("google_bio_$memActiveGoogleUid", bio)
                ?.putString("google_country_$memActiveGoogleUid", country)
        }
        editor?.apply()
        _authState.update { AuthScreenState.Authenticated }
    }

    fun resetPassword(email: String): Result<Boolean> {
        if (email.isBlank() || !email.contains("@")) {
            return Result.failure(Exception("Please enter a valid email address."))
        }
        return Result.success(true)
    }

    fun logout() {
        memLoggedIn = false
        memActiveGoogleUid = ""
        prefs?.edit()
            ?.putBoolean("is_logged_in", false)
            ?.putString("active_google_uid", "")
            ?.apply()
        _authState.update { AuthScreenState.Welcome }
    }
}
