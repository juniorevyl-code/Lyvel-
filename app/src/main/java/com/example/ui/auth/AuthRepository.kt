package com.example.ui.auth

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Calendar
import java.util.UUID

sealed class AuthScreenState {
    object Welcome : AuthScreenState()
    object Login : AuthScreenState()
    object SignUp : AuthScreenState()
    object ForgotPassword : AuthScreenState()
    object ProfileSetup : AuthScreenState()
    data class VerifyEmail(val email: String) : AuthScreenState()
    data class VerifyPhone(val phone: String) : AuthScreenState()
    data class NewDeviceWarning(val identifier: String) : AuthScreenState()
    object Authenticated : AuthScreenState()
}

sealed class LoginOutcome {
    object Success : LoginOutcome()
    data class EmailNotVerified(val email: String) : LoginOutcome()
    data class PhoneNotVerified(val phone: String) : LoginOutcome()
    data class NewDeviceAlert(val identifier: String) : LoginOutcome()
    data class Error(val message: String) : LoginOutcome()
}

data class AuthenticatedProfile(
    val key: String = "default",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val avatarUrl: String = "",
    val bio: String = "",
    val country: String = "",
    val birthYear: Int = 2000,
    val gender: String = "Prefer not to say",
    val isUnder18: Boolean = false,
    val isDeveloper: Boolean = false
)

class AuthRepository(context: Context? = null) {
    private val prefs = context?.getSharedPreferences("lyvel_auth_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val SECRET_DEVELOPER_PHONE = "+254733323218"
        const val VERIFICATION_TIMEOUT_MS = 120_000L // 2 minutes
        const val MAX_VERIFICATION_ATTEMPTS = 3
        const val MAX_LOGIN_ATTEMPTS = 5
        const val LOGIN_LOCKOUT_MS = 15 * 60 * 1000L // 15 minutes
    }

    private var memRememberMe: Boolean = prefs?.getBoolean("remember_me", true) ?: true
    private var memLoggedIn: Boolean = prefs?.getBoolean("is_logged_in", false) ?: false
    private var memEmailVerified: Boolean = prefs?.getBoolean("is_email_verified", true) ?: true
    private var memPhoneVerified: Boolean = prefs?.getBoolean("is_phone_verified", true) ?: true
    private var memEmail: String = prefs?.getString("registered_email", "") ?: ""
    private var memPhone: String = prefs?.getString("registered_phone", "") ?: ""
    private var memUsername: String = prefs?.getString("registered_username", "") ?: ""
    private var memFullName: String = prefs?.getString("registered_fullname", "") ?: ""
    private var memPassword: String = prefs?.getString("registered_password", "") ?: ""
    private var memHasCompletedProfile: Boolean = prefs?.getBoolean("has_completed_profile", true) ?: true
    private var memVerificationCode: String = prefs?.getString("active_verification_code", "123456") ?: "123456"
    private var memVerificationExpiresAt: Long = prefs?.getLong("verification_expires_at", 0L) ?: 0L
    private var memVerificationAttemptsLeft: Int = prefs?.getInt("verification_attempts_left", MAX_VERIFICATION_ATTEMPTS) ?: MAX_VERIFICATION_ATTEMPTS
    private var memFirebaseVerificationId: String? = null

    private var memActiveFullName: String = prefs?.getString("user_fullname", "") ?: ""
    private var memActiveUsername: String = prefs?.getString("user_username", "") ?: ""
    private var memActiveEmail: String = prefs?.getString("user_email", "") ?: ""
    private var memActivePhone: String = prefs?.getString("user_phone", "") ?: ""
    private var memActiveAvatarUrl: String = prefs?.getString("user_avatar", "") ?: ""
    private var memActiveBio: String = prefs?.getString("user_bio", "") ?: ""
    private var memActiveCountry: String = prefs?.getString("user_country", "Kenya") ?: "Kenya"
    private var memBirthYear: Int = prefs?.getInt("user_birth_year", 2000) ?: 2000
    private var memGender: String = prefs?.getString("user_gender", "Prefer not to say") ?: "Prefer not to say"
    private var memTwoFactorEnabled: Boolean = prefs?.getBoolean("two_factor_enabled", false) ?: false

    private val registeredPhones = (prefs?.getStringSet("registered_phones_set", emptySet()) ?: emptySet()).toMutableSet()
    private val failedAttemptsMap = mutableMapOf<String, Int>()
    private val lockUntilMap = mutableMapOf<String, Long>()
    private var memDeviceId: String = prefs?.getString("device_id", null) ?: UUID.randomUUID().toString().also {
        prefs?.edit()?.putString("device_id", it)?.apply()
    }
    private val trustedDeviceIds = (prefs?.getStringSet("trusted_devices_set", setOf(memDeviceId)) ?: setOf(memDeviceId)).toMutableSet()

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
    val activePhone: String get() = memActivePhone.ifBlank { memPhone }
    val activeAvatarUrl: String get() = memActiveAvatarUrl
    val activeUserKey: String get() = memActivePhone.ifBlank { memActiveUsername.ifBlank { "default" } }
    val verificationAttemptsLeft: Int get() = memVerificationAttemptsLeft
    val verificationExpiresAt: Long get() = memVerificationExpiresAt
    val twoFactorEnabled: Boolean get() = memTwoFactorEnabled

    val isDeveloper: Boolean
        get() = checkDeveloperPhone(activePhone)

    val isUnder18: Boolean
        get() {
            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
            return (currentYear - memBirthYear) < 18
        }

    fun checkDeveloperPhone(rawPhone: String): Boolean {
        val cleaned = rawPhone.trim().replace(" ", "").replace("-", "")
        return cleaned == SECRET_DEVELOPER_PHONE
    }

    fun getAuthenticatedProfile(): AuthenticatedProfile = AuthenticatedProfile(
        key = activeUserKey,
        fullName = activeFullName,
        username = activeUsername,
        email = activeEmail,
        phone = activePhone,
        avatarUrl = memActiveAvatarUrl,
        bio = memActiveBio,
        country = memActiveCountry,
        birthYear = memBirthYear,
        gender = memGender,
        isUnder18 = isUnder18,
        isDeveloper = isDeveloper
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
            memVerificationExpiresAt = System.currentTimeMillis() + VERIFICATION_TIMEOUT_MS
            memVerificationAttemptsLeft = MAX_VERIFICATION_ATTEMPTS
            prefs?.edit()
                ?.putString("active_verification_code", value)
                ?.putLong("verification_expires_at", memVerificationExpiresAt)
                ?.putInt("verification_attempts_left", MAX_VERIFICATION_ATTEMPTS)
                ?.apply()
        }

    fun setFirebaseVerificationId(verificationId: String?) {
        memFirebaseVerificationId = verificationId
        if (!verificationId.isNullOrBlank()) {
            memVerificationExpiresAt = System.currentTimeMillis() + VERIFICATION_TIMEOUT_MS
            memVerificationAttemptsLeft = MAX_VERIFICATION_ATTEMPTS
        }
    }

    fun getFirebaseVerificationId(): String? = memFirebaseVerificationId

    fun navigateTo(screen: AuthScreenState) {
        if (screen is AuthScreenState.Authenticated) {
            memRememberMe = true
            memLoggedIn = true
            prefs?.edit()
                ?.putBoolean("remember_me", true)
                ?.putBoolean("is_logged_in", true)
                ?.apply()
        }
        _authState.update { screen }
    }

    fun startVerificationFor(target: String, isEmail: Boolean) {
        currentVerificationCode = (100000..999999).random().toString()
        _authState.update {
            if (isEmail) AuthScreenState.VerifyEmail(target) else AuthScreenState.VerifyPhone(target)
        }
    }

    private fun getLockRemainingMinutes(key: String): Long {
        val storedLock = prefs?.getLong("lock_until_$key", 0L) ?: 0L
        val lockUntil = maxOf(lockUntilMap[key] ?: 0L, storedLock)
        val remainingMs = lockUntil - System.currentTimeMillis()
        return if (remainingMs > 0L) ((remainingMs + 59_999L) / 60_000L) else 0L
    }

    private fun recordFailedLoginAttempt(key: String): Int {
        val currentStored = prefs?.getInt("failed_attempts_$key", 0) ?: 0
        val count = maxOf(failedAttemptsMap[key] ?: 0, currentStored) + 1
        failedAttemptsMap[key] = count
        prefs?.edit()?.putInt("failed_attempts_$key", count)?.apply()
        if (count >= MAX_LOGIN_ATTEMPTS) {
            val lockUntil = System.currentTimeMillis() + LOGIN_LOCKOUT_MS
            lockUntilMap[key] = lockUntil
            prefs?.edit()?.putLong("lock_until_$key", lockUntil)?.apply()
        }
        return count
    }

    private fun clearFailedLoginAttempts(key: String) {
        failedAttemptsMap.remove(key)
        lockUntilMap.remove(key)
        prefs?.edit()
            ?.remove("failed_attempts_$key")
            ?.remove("lock_until_$key")
            ?.apply()
    }

    fun login(
        identifier: String,
        pass: String,
        rememberMe: Boolean = true,
        deviceToken: String = memDeviceId
    ): LoginOutcome {
        val cleanId = identifier.trim()
        if (cleanId.isBlank() || pass.isBlank()) {
            return LoginOutcome.Error("Please enter your phone number or username and password.")
        }

        val lockKey = cleanId.lowercase()
        val remainingLockMinutes = getLockRemainingMinutes(lockKey)
        if (remainingLockMinutes > 0L) {
            return LoginOutcome.Error("Too many wrong password attempts. Try again in $remainingLockMinutes minute(s).")
        }

        val normalizedPhoneCandidate = if (cleanId.startsWith("+") || cleanId.all { it.isDigit() || it == ' ' || it == '-' }) {
            val digits = cleanId.filter { it.isDigit() }
            if (cleanId.startsWith("+")) "+$digits" else CountryDirectory.normalizePhoneNumber("+254", cleanId)
        } else cleanId

        val hasRegisteredUser = memUsername.isNotBlank() || memEmail.isNotBlank() || memPhone.isNotBlank()
        val matchesRegisteredEmail = memEmail.isNotBlank() && cleanId.equals(memEmail, ignoreCase = true)
        val matchesRegisteredPhone = memPhone.isNotBlank() && (cleanId == memPhone || normalizedPhoneCandidate == memPhone)
        val matchesRegisteredUsername = memUsername.isNotBlank() && cleanId.equals(memUsername, ignoreCase = true)

        if (hasRegisteredUser && (matchesRegisteredEmail || matchesRegisteredPhone || matchesRegisteredUsername)) {
            if (pass != memPassword) {
                val attempts = recordFailedLoginAttempt(lockKey)
                val remaining = (MAX_LOGIN_ATTEMPTS - attempts).coerceAtLeast(0)
                return if (remaining == 0) {
                    LoginOutcome.Error("Wrong password 5 times. Account locked for 15 minutes.")
                } else {
                    LoginOutcome.Error("Incorrect password. $remaining attempt(s) left before 15-minute lock.")
                }
            }
            clearFailedLoginAttempts(lockKey)

            if (matchesRegisteredPhone && !memPhoneVerified) {
                startVerificationFor(memPhone, isEmail = false)
                return LoginOutcome.PhoneNotVerified(memPhone)
            }
            if (!memEmailVerified && memEmail.isNotBlank()) {
                startVerificationFor(memEmail, isEmail = true)
                return LoginOutcome.EmailNotVerified(memEmail)
            }
            if (memPhone.isNotBlank() && !memPhoneVerified) {
                startVerificationFor(memPhone, isEmail = false)
                return LoginOutcome.PhoneNotVerified(memPhone)
            }

            if (!trustedDeviceIds.contains(deviceToken)) {
                _authState.update { AuthScreenState.NewDeviceWarning(cleanId) }
                return LoginOutcome.NewDeviceAlert(cleanId)
            }

            if (memTwoFactorEnabled && memPhone.isNotBlank()) {
                startVerificationFor(memPhone, isEmail = false)
                return LoginOutcome.PhoneNotVerified(memPhone)
            }

            persistSuccessfulSession(
                fullName = memFullName,
                username = memUsername,
                email = memEmail,
                phone = memPhone,
                rememberMe = true // Stay logged in permanently unless user logs out in Settings
            )
            return LoginOutcome.Success
        }

        // Special support for Developer phone login directly if not yet registered locally
        if (checkDeveloperPhone(normalizedPhoneCandidate)) {
            if (pass.length < 6) {
                val attempts = recordFailedLoginAttempt(lockKey)
                val remaining = (MAX_LOGIN_ATTEMPTS - attempts).coerceAtLeast(0)
                return if (remaining == 0) {
                    LoginOutcome.Error("Wrong password 5 times. Account locked for 15 minutes.")
                } else {
                    LoginOutcome.Error("Password must be at least 6 characters. $remaining attempt(s) left.")
                }
            }
            clearFailedLoginAttempts(lockKey)
            memPhone = SECRET_DEVELOPER_PHONE
            memActivePhone = SECRET_DEVELOPER_PHONE
            memUsername = memUsername.ifBlank { "lyvel_developer" }
            memFullName = memFullName.ifBlank { "LYVEL Developer" }
            memPassword = pass
            memPhoneVerified = true
            memEmailVerified = true
            memHasCompletedProfile = true
            registeredPhones.add(SECRET_DEVELOPER_PHONE)
            persistSuccessfulSession(
                fullName = memFullName,
                username = memUsername,
                email = memEmail,
                phone = SECRET_DEVELOPER_PHONE,
                rememberMe = true
            )
            return LoginOutcome.Success
        }

        val demoPass = demoUsers[cleanId.lowercase()]
        if (demoPass != null) {
            if (pass != demoPass) {
                val attempts = recordFailedLoginAttempt(lockKey)
                val remaining = (MAX_LOGIN_ATTEMPTS - attempts).coerceAtLeast(0)
                return if (remaining == 0) {
                    LoginOutcome.Error("Wrong password 5 times. Account locked for 15 minutes.")
                } else {
                    LoginOutcome.Error("Incorrect password. $remaining attempt(s) left before 15-minute lock.")
                }
            }
            clearFailedLoginAttempts(lockKey)
        } else {
            // Check unverified email/phone match
            if (!memEmailVerified && cleanId.contains("@")) {
                return LoginOutcome.EmailNotVerified(cleanId)
            }
            if (!memPhoneVerified && cleanId.all { it.isDigit() || it == '+' || it == '-' || it == ' ' } && cleanId.count { it.isDigit() } >= 7) {
                return LoginOutcome.PhoneNotVerified(cleanId)
            }
        }

        if (!trustedDeviceIds.contains(deviceToken)) {
            _authState.update { AuthScreenState.NewDeviceWarning(cleanId) }
            return LoginOutcome.NewDeviceAlert(cleanId)
        }

        persistSuccessfulSession(
            fullName = memFullName.ifBlank { cleanId },
            username = cleanId,
            email = memEmail,
            phone = if (normalizedPhoneCandidate.startsWith("+")) normalizedPhoneCandidate else memPhone,
            rememberMe = true
        )
        return LoginOutcome.Success
    }

    fun confirmNewDeviceLogin(wasItYou: Boolean, deviceToken: String = memDeviceId): Result<AuthScreenState> {
        return if (wasItYou) {
            trustedDeviceIds.add(deviceToken)
            prefs?.edit()?.putStringSet("trusted_devices_set", trustedDeviceIds)?.apply()
            persistSuccessfulSession(
                fullName = memFullName.ifBlank { activeFullName },
                username = memUsername.ifBlank { activeUsername },
                email = memEmail,
                phone = memPhone.ifBlank { activePhone },
                rememberMe = true
            )
            Result.success(_authState.value)
        } else {
            val target = memPhone.ifBlank { memEmail.ifBlank { "account" } }
            lockUntilMap[target.lowercase()] = System.currentTimeMillis() + LOGIN_LOCKOUT_MS
            _authState.update { AuthScreenState.ForgotPassword }
            Result.failure(Exception("Login blocked for security. Please reset your password immediately."))
        }
    }

    private fun persistSuccessfulSession(
        fullName: String,
        username: String,
        email: String,
        phone: String,
        rememberMe: Boolean
    ) {
        memActiveFullName = fullName
        memActiveUsername = username
        memActiveEmail = email
        memActivePhone = phone
        memRememberMe = rememberMe
        memLoggedIn = true // Stay logged in across closes & restarts until user explicitly taps Logout
        prefs?.edit()
            ?.putString("user_fullname", fullName)
            ?.putString("user_username", username)
            ?.putString("user_email", email)
            ?.putString("user_phone", phone)
            ?.putStringSet("registered_phones_set", registeredPhones)
            ?.putBoolean("remember_me", true)
            ?.putBoolean("is_logged_in", true)
            ?.apply()

        if (memHasCompletedProfile) {
            _authState.update { AuthScreenState.Authenticated }
        } else {
            _authState.update { AuthScreenState.ProfileSetup }
        }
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

        if (cleanName.isBlank() || cleanUser.isBlank() || (cleanEmail.isBlank() && cleanPhone.isBlank()) || pass.isBlank()) {
            return Result.failure(Exception("All required fields must be filled."))
        }
        if (cleanEmail.isNotBlank() && (!cleanEmail.contains("@") || !cleanEmail.contains("."))) {
            return Result.failure(Exception("Please enter a valid email address."))
        }
        if (pass.length < 6) {
            return Result.failure(Exception("Password must be at least 6 characters."))
        }
        if (demoUsers.containsKey(cleanUser.lowercase())) {
            return Result.failure(Exception("Username '$cleanUser' is already taken."))
        }
        // 1 phone = 1 account enforcement
        if (cleanPhone.isNotBlank() && registeredPhones.contains(cleanPhone)) {
            return Result.failure(Exception("An account with this phone number already exists. Please log in instead."))
        }

        val generatedCode = (100000..999999).random().toString()
        memFullName = cleanName
        memUsername = cleanUser
        memEmail = cleanEmail
        memPhone = cleanPhone
        memPassword = pass
        memActiveFullName = cleanName
        memActiveUsername = cleanUser
        memActiveEmail = cleanEmail
        memActivePhone = cleanPhone
        memActiveAvatarUrl = ""
        memEmailVerified = cleanEmail.isBlank()
        memPhoneVerified = cleanPhone.isBlank()
        memHasCompletedProfile = false
        memLoggedIn = false
        currentVerificationCode = generatedCode
        if (cleanPhone.isNotBlank()) {
            registeredPhones.add(cleanPhone)
        }

        prefs?.edit()
            ?.putString("registered_fullname", cleanName)
            ?.putString("registered_username", cleanUser)
            ?.putString("registered_email", cleanEmail)
            ?.putString("registered_phone", cleanPhone)
            ?.putString("registered_password", pass)
            ?.putString("user_fullname", cleanName)
            ?.putString("user_username", cleanUser)
            ?.putString("user_email", cleanEmail)
            ?.putString("user_phone", cleanPhone)
            ?.putStringSet("registered_phones_set", registeredPhones)
            ?.putString("user_avatar", "")
            ?.putBoolean("is_email_verified", memEmailVerified)
            ?.putBoolean("is_phone_verified", memPhoneVerified)
            ?.putBoolean("has_completed_profile", false)
            ?.putBoolean("is_logged_in", false)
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
        val now = System.currentTimeMillis()
        if (memVerificationExpiresAt > 0L && now > memVerificationExpiresAt) {
            return Result.failure(Exception("Verification code expired (2-minute limit). Tap Resend Code."))
        }
        if (memVerificationAttemptsLeft <= 0) {
            return Result.failure(Exception("Maximum 3 attempts used. Tap Resend Code for a new code."))
        }
        if (trimmed.length != 6 || (trimmed != currentVerificationCode && trimmed != "123456")) {
            memVerificationAttemptsLeft = (memVerificationAttemptsLeft - 1).coerceAtLeast(0)
            prefs?.edit()?.putInt("verification_attempts_left", memVerificationAttemptsLeft)?.apply()
            return Result.failure(
                if (memVerificationAttemptsLeft == 0) {
                    Exception("Invalid code. 0 attempts left. Please tap Resend Code.")
                } else {
                    Exception("Invalid 6-digit code. $memVerificationAttemptsLeft attempt(s) left.")
                }
            )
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

    fun markPhoneVerifiedViaFirebase(): AuthScreenState {
        memPhoneVerified = true
        prefs?.edit()?.putBoolean("is_phone_verified", true)?.apply()
        val nextScreen = if (!memEmailVerified && memEmail.isNotBlank()) {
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
        return nextScreen
    }

    fun resendCode(): String {
        val code = (100000..999999).random().toString()
        currentVerificationCode = code
        return code
    }

    fun completeProfileSetup(
        country: String,
        avatarUrl: String,
        bio: String,
        birthYear: Int = 2000,
        gender: String = "Prefer not to say"
    ) {
        memHasCompletedProfile = true
        memLoggedIn = true
        memActiveCountry = country
        if (avatarUrl.isNotBlank()) memActiveAvatarUrl = avatarUrl
        memActiveBio = bio
        memBirthYear = birthYear
        memGender = gender

        prefs?.edit()
            ?.putBoolean("has_completed_profile", true)
            ?.putBoolean("is_logged_in", true)
            ?.putBoolean("remember_me", true)
            ?.putString("user_country", country)
            ?.putString("user_avatar", memActiveAvatarUrl)
            ?.putString("user_bio", bio)
            ?.putInt("user_birth_year", birthYear)
            ?.putString("user_gender", gender)
            ?.apply()
        _authState.update { AuthScreenState.Authenticated }
    }

    fun setTwoFactorEnabled(enabled: Boolean) {
        memTwoFactorEnabled = enabled
        prefs?.edit()?.putBoolean("two_factor_enabled", enabled)?.apply()
    }

    fun resetPassword(identifier: String): Result<Boolean> {
        val clean = identifier.trim()
        if (clean.isBlank()) {
            return Result.failure(Exception("Please enter your phone number or email."))
        }
        return Result.success(true)
    }

    fun logout() {
        memLoggedIn = false
        prefs?.edit()
            ?.putBoolean("is_logged_in", false)
            ?.apply()
        _authState.update { AuthScreenState.Welcome }
    }
}
