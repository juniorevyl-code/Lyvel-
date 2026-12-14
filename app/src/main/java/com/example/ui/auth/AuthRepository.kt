package com.example.ui.auth

import android.content.Context
import android.util.Patterns
import com.example.data.LyvelFirestoreProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed class AuthScreenState {
    object Welcome : AuthScreenState()
    object Login : AuthScreenState()
    object SignUp : AuthScreenState()
    data class VerifyEmail(val email: String) : AuthScreenState()
    object ForgotPassword : AuthScreenState()
    object Authenticated : AuthScreenState()
}

sealed class LoginOutcome {
    object Success : LoginOutcome()
    data class NeedsEmailVerification(val email: String) : LoginOutcome()
    data class Error(val message: String) : LoginOutcome()
}

data class AuthenticatedProfile(
    val key: String = "default",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val avatarUrl: String = "",
    val bio: String = "",
    val country: String = "Kenya",
    val birthYear: Int = 2000,
    val gender: String = "Prefer not to say",
    val isUnder18: Boolean = false,
    val isDeveloper: Boolean = false
)

class AuthRepository(
    private val context: Context? = null,
    injectedAuth: FirebaseAuth? = null
) {
    private val auth: FirebaseAuth? by lazy {
        injectedAuth ?: runCatching { Firebase.auth }.getOrNull()
    }
    private val prefs = context?.getSharedPreferences("lyvel_auth_prefs", Context.MODE_PRIVATE)

    companion object {
        const val MAX_LOGIN_ATTEMPTS = 5
        const val LOGIN_LOCKOUT_MS = 15 * 60 * 1000L // 15 minutes
    }

    private val failedAttemptsMap = mutableMapOf<String, Int>()
    private val lockUntilMap = mutableMapOf<String, Long>()

    // Persistent session management: if already logged in, enter directly into Authenticated
    private val _authState = MutableStateFlow<AuthScreenState>(
        if (runCatching { auth?.currentUser }.getOrNull() != null) AuthScreenState.Authenticated else AuthScreenState.Welcome
    )
    val authState: StateFlow<AuthScreenState> = _authState.asStateFlow()

    init {
        runCatching {
            auth?.addAuthStateListener { firebaseAuth ->
                val user = firebaseAuth.currentUser
                if (user != null && _authState.value !is AuthScreenState.Authenticated) {
                    _authState.update { AuthScreenState.Authenticated }
                }
            }
        }
    }

    fun navigateTo(screen: AuthScreenState) {
        _authState.update { screen }
    }

    fun logout() {
        runCatching { auth?.signOut() }
        prefs?.edit()?.clear()?.apply()
        _authState.update { AuthScreenState.Welcome }
    }

    private fun checkLockout(key: String): String? {
        val lockUntil = lockUntilMap[key] ?: prefs?.getLong("lock_until_$key", 0L) ?: 0L
        val remaining = lockUntil - System.currentTimeMillis()
        if (remaining > 0) {
            val mins = (remaining + 59999L) / 60000L
            return "Too many failed attempts. Account locked for $mins more minutes."
        }
        return null
    }

    private fun recordFailedAttempt(key: String) {
        val count = (failedAttemptsMap[key] ?: prefs?.getInt("failed_attempts_$key", 0) ?: 0) + 1
        failedAttemptsMap[key] = count
        prefs?.edit()?.putInt("failed_attempts_$key", count)?.apply()
        if (count >= MAX_LOGIN_ATTEMPTS) {
            val lockUntil = System.currentTimeMillis() + LOGIN_LOCKOUT_MS
            lockUntilMap[key] = lockUntil
            prefs?.edit()?.putLong("lock_until_$key", lockUntil)?.apply()
        }
    }

    private fun clearFailedAttempts(key: String) {
        failedAttemptsMap.remove(key)
        lockUntilMap.remove(key)
        prefs?.edit()?.remove("failed_attempts_$key")?.remove("lock_until_$key")?.apply()
    }

    suspend fun login(identifier: String, pass: String): LoginOutcome = withContext(Dispatchers.IO) {
        val cleanId = identifier.trim().lowercase()
        if (cleanId.isBlank() || pass.isBlank()) {
            return@withContext LoginOutcome.Error("Wrong username or password")
        }

        val lockoutMsg = checkLockout(cleanId)
        if (lockoutMsg != null) {
            return@withContext LoginOutcome.Error(lockoutMsg)
        }

        try {
            val emailToUse = if (cleanId.contains("@")) {
                cleanId
            } else {
                val ctx = context ?: return@withContext LoginOutcome.Error("System context unavailable.")
                val db = LyvelFirestoreProvider.getOnlineDatabase(ctx)
                val usernameDoc = db.collection("usernames").document(cleanId).get().await()
                if (!usernameDoc.exists()) {
                    recordFailedAttempt(cleanId)
                    return@withContext LoginOutcome.Error("Wrong username or password")
                }
                usernameDoc.getString("email") ?: "${cleanId}@lyvel.app"
            }

            val currentAuth = auth ?: return@withContext LoginOutcome.Error("Authentication service is temporarily unavailable.")
            val authResult = currentAuth.signInWithEmailAndPassword(emailToUse, pass).await()
            val user = authResult.user
            if (user != null) {
                ensureUserDocumentsExist(user, cleanId)
            }
            clearFailedAttempts(cleanId)

            _authState.update { AuthScreenState.Authenticated }
            LoginOutcome.Success
        } catch (e: Exception) {
            recordFailedAttempt(cleanId)
            val raw = e.message.orEmpty()
            val msg = when {
                raw.contains("network", true) ->
                    "Network error. Please check your internet connection and try again."
                raw.contains("too many", true) ->
                    "Too many attempts. Please wait a few moments and try again."
                else -> "Wrong username or password"
            }
            LoginOutcome.Error(msg)
        }
    }

    suspend fun signUp(
        username: String,
        pass: String
    ): LoginOutcome = withContext(Dispatchers.IO) {
        val cleanUsername = username.trim().lowercase()

        if (cleanUsername.length < 3) {
            return@withContext LoginOutcome.Error("Username must be at least 3 characters.")
        }
        if (!cleanUsername.matches(Regex("^[a-z0-9_]{3,30}$"))) {
            return@withContext LoginOutcome.Error("Username must be 3-30 characters using only lowercase letters, numbers, and underscores (_).")
        }
        if (pass.length < 6) {
            return@withContext LoginOutcome.Error("Password must be at least 6 characters.")
        }

        try {
            val ctx = context ?: return@withContext LoginOutcome.Error("System context unavailable.")
            val db = LyvelFirestoreProvider.getOnlineDatabase(ctx)

            val usernameRef = db.collection("usernames").document(cleanUsername)
            val usernameSnapshot = usernameRef.get().await()
            if (usernameSnapshot.exists()) {
                return@withContext LoginOutcome.Error("Username already taken")
            }

            val currentAuth = auth ?: return@withContext LoginOutcome.Error("Authentication service is temporarily unavailable.")
            val internalEmail = "${cleanUsername}@lyvel.app"
            val authResult = try {
                currentAuth.createUserWithEmailAndPassword(internalEmail, pass).await()
            } catch (authEx: Exception) {
                val rawAuth = authEx.message.orEmpty()
                if (rawAuth.contains("already in use", true) || rawAuth.contains("exists", true)) {
                    return@withContext LoginOutcome.Error("Username already taken")
                } else if (rawAuth.contains("weak", true) || pass.length < 6) {
                    return@withContext LoginOutcome.Error("Password must be at least 6 characters.")
                } else if (rawAuth.contains("network", true)) {
                    return@withContext LoginOutcome.Error("Network error. Please check your internet connection and try again.")
                } else {
                    return@withContext LoginOutcome.Error(authEx.localizedMessage ?: "Account creation failed. Please try again.")
                }
            }
            val user = authResult.user ?: throw IllegalStateException("Failed to create user account.")

            val usernameData = mapOf(
                "uid" to user.uid,
                "email" to internalEmail,
                "createdAt" to FieldValue.serverTimestamp()
            )
            usernameRef.set(usernameData).await()

            val defaultAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80"
            val defaultBio = "New on Lyvel 🌟"
            val profileData = mapOf(
                "id" to user.uid,
                "username" to cleanUsername,
                "fullName" to cleanUsername,
                "email" to internalEmail,
                "avatarUrl" to defaultAvatar,
                "bio" to defaultBio,
                "isVerified" to false,
                "notificationsEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(user.uid).set(profileData).await()

            val publicProfileData = mapOf(
                "id" to user.uid,
                "username" to cleanUsername,
                "fullName" to cleanUsername,
                "avatarUrl" to defaultAvatar,
                "bio" to defaultBio,
                "isVerified" to false,
                "online" to true,
                "status" to "online",
                "lastSeen" to FieldValue.serverTimestamp(),
                "lastSeenMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            runCatching {
                db.collection("public_profiles").document(user.uid).set(publicProfileData).await()
            }

            _authState.update { AuthScreenState.Authenticated }
            LoginOutcome.Success
        } catch (e: Exception) {
            val raw = e.message.orEmpty()
            val msg = when {
                raw.contains("already in use", true) || raw.contains("exists", true) -> "Username already taken"
                raw.contains("network", true) -> "Network error. Please check your internet connection and try again."
                raw.contains("weak", true) -> "Password must be at least 6 characters."
                else -> e.localizedMessage ?: "Account creation failed. Please try again."
            }
            LoginOutcome.Error(msg)
        }
    }

    suspend fun signUp(
        fullName: String,
        username: String,
        email: String,
        pass: String,
        confirmPass: String
    ): LoginOutcome = withContext(Dispatchers.IO) {
        val cleanUsername = username.trim().lowercase()
        val cleanName = fullName.trim().ifBlank { cleanUsername }
        val cleanEmail = email.trim().lowercase().ifBlank { "${cleanUsername}@lyvel.app" }

        if (cleanUsername.length < 3) {
            return@withContext LoginOutcome.Error("Username must be at least 3 characters.")
        }
        if (email.isNotBlank() && !email.trim().matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))) {
            return@withContext LoginOutcome.Error("Please enter a valid email address.")
        }
        if (pass.length < 6) {
            return@withContext LoginOutcome.Error("Password must be at least 6 characters.")
        }
        if (pass != confirmPass) {
            return@withContext LoginOutcome.Error("Passwords do not match. Please re-enter confirm password.")
        }

        try {
            val ctx = context ?: return@withContext LoginOutcome.Error("System context unavailable.")
            val db = LyvelFirestoreProvider.getOnlineDatabase(ctx)

            val usernameRef = db.collection("usernames").document(cleanUsername)
            val usernameSnapshot = usernameRef.get().await()
            if (usernameSnapshot.exists()) {
                return@withContext LoginOutcome.Error("Username already taken")
            }

            val currentAuth = auth ?: return@withContext LoginOutcome.Error("Authentication service is temporarily unavailable.")
            val authResult = try {
                currentAuth.createUserWithEmailAndPassword(cleanEmail, pass).await()
            } catch (authEx: Exception) {
                val rawAuth = authEx.message.orEmpty()
                if (rawAuth.contains("already in use", true) || rawAuth.contains("exists", true)) {
                    return@withContext LoginOutcome.Error("Username already taken")
                } else if (rawAuth.contains("weak", true) || pass.length < 6) {
                    return@withContext LoginOutcome.Error("Password must be at least 6 characters.")
                } else if (rawAuth.contains("network", true)) {
                    return@withContext LoginOutcome.Error("Network error. Please check your internet connection and try again.")
                } else {
                    return@withContext LoginOutcome.Error(authEx.localizedMessage ?: "Account creation failed. Please try again.")
                }
            }
            val user = authResult.user ?: throw IllegalStateException("Failed to create user account.")

            val usernameData = mapOf(
                "uid" to user.uid,
                "email" to cleanEmail,
                "createdAt" to FieldValue.serverTimestamp()
            )
            usernameRef.set(usernameData).await()

            val defaultAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80"
            val defaultBio = "New on Lyvel 🌟"
            val profileData = mapOf(
                "id" to user.uid,
                "username" to cleanUsername,
                "fullName" to cleanName,
                "email" to cleanEmail,
                "avatarUrl" to defaultAvatar,
                "bio" to defaultBio,
                "isVerified" to false,
                "notificationsEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(user.uid).set(profileData).await()

            val publicProfileData = mapOf(
                "id" to user.uid,
                "username" to cleanUsername,
                "fullName" to cleanName,
                "avatarUrl" to defaultAvatar,
                "bio" to defaultBio,
                "isVerified" to false,
                "online" to true,
                "status" to "online",
                "lastSeen" to FieldValue.serverTimestamp(),
                "lastSeenMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            runCatching {
                db.collection("public_profiles").document(user.uid).set(publicProfileData).await()
            }

            _authState.update { AuthScreenState.Authenticated }
            LoginOutcome.Success
        } catch (e: Exception) {
            val raw = e.message.orEmpty()
            val msg = when {
                raw.contains("already in use", true) || raw.contains("exists", true) -> "Username already taken"
                raw.contains("network", true) -> "Network error. Please check your internet connection and try again."
                raw.contains("weak", true) -> "Password must be at least 6 characters."
                else -> e.localizedMessage ?: "Account creation failed. Please try again."
            }
            LoginOutcome.Error(msg)
        }
    }

    suspend fun resendVerificationEmail(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val user = auth?.currentUser ?: throw IllegalStateException("No active user session to send email verification.")
            user.sendEmailVerification().await()
            Unit
        }
    }

    suspend fun checkEmailVerification(): Boolean = withContext(Dispatchers.IO) {
        val user = auth?.currentUser ?: return@withContext false
        user.reload().await()
        val isVerified = user.isEmailVerified
        if (isVerified) {
            val ctx = context ?: return@withContext true
            val db = LyvelFirestoreProvider.getOnlineDatabase(ctx)
            runCatching {
                db.collection("users").document(user.uid).update("isVerified", true).await()
            }
            _authState.update { AuthScreenState.Authenticated }
        }
        isVerified
    }

    suspend fun resetPassword(identifier: String): LoginOutcome = withContext(Dispatchers.IO) {
        val cleanId = identifier.trim().lowercase()
        if (cleanId.isBlank()) {
            return@withContext LoginOutcome.Error("Please enter your username or email.")
        }

        try {
            val emailToUse = if (cleanId.contains("@")) {
                cleanId
            } else {
                val ctx = context ?: return@withContext LoginOutcome.Error("System context unavailable.")
                val db = LyvelFirestoreProvider.getOnlineDatabase(ctx)
                val doc = db.collection("usernames").document(cleanId).get().await()
                if (!doc.exists()) {
                    return@withContext LoginOutcome.Error("No account found with username '@$cleanId'.")
                }
                doc.getString("email") ?: return@withContext LoginOutcome.Error("Associated email not found.")
            }

            val currentAuth = auth ?: return@withContext LoginOutcome.Error("Authentication service is temporarily unavailable.")
            currentAuth.sendPasswordResetEmail(emailToUse).await()
            LoginOutcome.Success
        } catch (e: Exception) {
            LoginOutcome.Error(e.localizedMessage ?: "Failed to send password reset email. Please try again.")
        }
    }

    private suspend fun ensureUserDocumentsExist(user: FirebaseUser, identifier: String) {
        val ctx = context ?: return
        val db = LyvelFirestoreProvider.getOnlineDatabase(ctx)
        val uid = user.uid
        val email = user.email.orEmpty().ifBlank { if (identifier.contains("@")) identifier else "${identifier}@lyvel.app" }
        val rawUsername = if (identifier.contains("@")) {
            identifier.substringBefore("@").lowercase().replace(Regex("[^a-z0-9_]"), "").ifBlank { "user_${uid.take(6)}" }.take(30)
        } else {
            identifier.lowercase().replace(Regex("[^a-z0-9_]"), "").ifBlank { "user_${uid.take(6)}" }.take(30)
        }
        val defaultAvatar = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80"
        val defaultBio = "Welcome to LYVEL - Share, Watch & Chat"
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: (if (identifier.contains("@")) identifier.substringBefore("@") else identifier).ifBlank { "Lyvel User" }

        // 1. Ensure users/{uid} exists
        runCatching {
            val userDoc = db.collection("users").document(uid).get().await()
            if (!userDoc.exists()) {
                val profileData = mapOf(
                    "id" to uid,
                    "username" to rawUsername,
                    "fullName" to displayName,
                    "email" to email,
                    "avatarUrl" to defaultAvatar,
                    "bio" to defaultBio,
                    "isVerified" to (user.isEmailVerified),
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users").document(uid).set(profileData).await()
            }
        }

        // 2. Ensure public_profiles/{uid} exists
        runCatching {
            val publicDoc = db.collection("public_profiles").document(uid).get().await()
            if (!publicDoc.exists()) {
                val publicProfileData = mapOf(
                    "id" to uid,
                    "username" to rawUsername,
                    "fullName" to displayName,
                    "avatarUrl" to defaultAvatar,
                    "bio" to defaultBio,
                    "isVerified" to (user.isEmailVerified),
                    "online" to true,
                    "status" to "online",
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "lastSeenMs" to System.currentTimeMillis(),
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("public_profiles").document(uid).set(publicProfileData).await()
            }
        }
    }

    fun getAuthenticatedProfile(): AuthenticatedProfile {
        val user = auth?.currentUser
        val isVerifiedAdmin = user?.email.equals("juniorevyl@gmail.com", ignoreCase = true) && user?.isEmailVerified == true
        return AuthenticatedProfile(
            key = user?.uid ?: "default",
            fullName = user?.displayName ?: user?.email?.substringBefore("@") ?: "Lyvel User",
            username = user?.email?.substringBefore("@") ?: "user",
            email = user?.email ?: "",
            avatarUrl = user?.photoUrl?.toString() ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80",
            isDeveloper = isVerifiedAdmin
        )
    }
}
