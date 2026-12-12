package com.example.ui.auth

import android.content.Context
import android.util.Patterns
import com.example.data.LyvelFirestoreProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
            return@withContext LoginOutcome.Error("Please enter your username/email and password.")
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
                    return@withContext LoginOutcome.Error("No account found with username '@$cleanId'. Please check your username or register.")
                }
                usernameDoc.getString("email") ?: return@withContext LoginOutcome.Error("Associated email not found for this username.")
            }

            val currentAuth = auth ?: return@withContext LoginOutcome.Error("Authentication service is temporarily unavailable.")
            val authResult = currentAuth.signInWithEmailAndPassword(emailToUse, pass).await()
            val user = authResult.user
            clearFailedAttempts(cleanId)

            _authState.update { AuthScreenState.Authenticated }
            LoginOutcome.Success
        } catch (e: Exception) {
            recordFailedAttempt(cleanId)
            val raw = e.message.orEmpty()
            val msg = when {
                raw.contains("password", true) || raw.contains("wrong", true) || raw.contains("invalid", true) ->
                    "Incorrect password. Please try again or tap Forgot Password."
                raw.contains("no user", true) || raw.contains("not found", true) ->
                    "No account found with this email or username. Please check your credentials or create an account."
                raw.contains("network", true) ->
                    "Network error. Please check your internet connection and try again."
                raw.contains("too many", true) ->
                    "Too many attempts. Please wait a few moments and try again."
                else -> e.localizedMessage ?: "Log in failed. Please check your credentials."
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
        val cleanEmail = email.trim().lowercase()

        if (!cleanUsername.matches(Regex("^[a-z0-9_]{3,30}$"))) {
            return@withContext LoginOutcome.Error("Username must be 3-30 characters using only lowercase letters, numbers, and underscores (_).")
        }
        if (cleanEmail.isBlank() || !cleanEmail.matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))) {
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

            // Direct Firestore get check without runTransaction to avoid unauthenticated transaction permission denial
            val usernameRef = db.collection("usernames").document(cleanUsername)
            val usernameSnapshot = usernameRef.get().await()
            if (usernameSnapshot.exists()) {
                return@withContext LoginOutcome.Error("Username '@$cleanUsername' is already taken. Please choose another username.")
            }

            // Create Firebase Auth user
            val currentAuth = auth ?: return@withContext LoginOutcome.Error("Authentication service is temporarily unavailable.")
            val authResult = currentAuth.createUserWithEmailAndPassword(cleanEmail, pass).await()
            val user = authResult.user ?: throw IllegalStateException("Failed to create user account.")

            // Send email verification link
            runCatching { user.sendEmailVerification().await() }

            // Store unique username mapping
            val usernameData = mapOf(
                "uid" to user.uid,
                "email" to cleanEmail,
                "createdAt" to FieldValue.serverTimestamp()
            )
            usernameRef.set(usernameData).await()

            // Store full user profile in Firestore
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

            // Navigate user to Email Verification screen
            _authState.update { AuthScreenState.VerifyEmail(cleanEmail) }
            LoginOutcome.NeedsEmailVerification(cleanEmail)
        } catch (e: Exception) {
            val raw = e.message.orEmpty()
            val msg = when {
                raw.contains("already in use", true) -> "An account with this email address already exists. Please log in instead."
                raw.contains("network", true) -> "Network error. Please check your internet connection and try again."
                raw.contains("weak", true) -> "Password is too weak. Please choose a stronger password."
                else -> e.localizedMessage ?: "Account creation failed. Please try again."
            }
            LoginOutcome.Error(msg)
        }
    }

    suspend fun syncGoogleUser(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val user = auth?.currentUser ?: throw IllegalStateException("Not authenticated with Google.")
            val ctx = context ?: return@runCatching
            val db = LyvelFirestoreProvider.getOnlineDatabase(ctx)
            val userDoc = db.collection("users").document(user.uid).get().await()

            if (!userDoc.exists()) {
                val email = user.email.orEmpty().lowercase()
                val baseUsername = email.substringBefore("@").replace(Regex("[^a-z0-9_]"), "").ifBlank { "user" }.take(20)
                var candidate = baseUsername
                var counter = 1
                while (db.collection("usernames").document(candidate).get().await().exists()) {
                    candidate = "${baseUsername}_$counter"
                    counter++
                }

                val usernameData = mapOf(
                    "uid" to user.uid,
                    "email" to email,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                db.collection("usernames").document(candidate).set(usernameData).await()

                val resolvedName = (user.displayName ?: candidate).take(100)
                val resolvedAvatar = user.photoUrl?.toString()
                    ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80"
                val defaultBio = "Connected via Google 🚀"

                val profileData = mapOf(
                    "id" to user.uid,
                    "username" to candidate,
                    "fullName" to resolvedName,
                    "email" to email,
                    "avatarUrl" to resolvedAvatar,
                    "bio" to defaultBio,
                    "isVerified" to true,
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users").document(user.uid).set(profileData).await()

                val publicProfileData = mapOf(
                    "id" to user.uid,
                    "username" to candidate,
                    "fullName" to resolvedName,
                    "avatarUrl" to resolvedAvatar,
                    "bio" to defaultBio,
                    "isVerified" to true,
                    "online" to true,
                    "status" to "online",
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "lastSeenMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                runCatching {
                    db.collection("public_profiles").document(user.uid).set(publicProfileData).await()
                }
            } else {
                val existingUsername = userDoc.getString("username")
                    ?: user.email?.substringBefore("@")?.lowercase()
                    ?: "user"
                val existingName = userDoc.getString("fullName")
                    ?: user.displayName
                    ?: existingUsername
                val existingAvatar = userDoc.getString("avatarUrl")
                    ?: user.photoUrl?.toString()
                    ?: ""
                val existingBio = userDoc.getString("bio").orEmpty()
                val existingVerified = userDoc.getBoolean("isVerified") ?: false
                val publicProfileData = mapOf(
                    "id" to user.uid,
                    "username" to existingUsername.take(64),
                    "fullName" to existingName.take(100),
                    "avatarUrl" to existingAvatar.take(2048),
                    "bio" to existingBio.take(500),
                    "isVerified" to existingVerified,
                    "online" to true,
                    "status" to "online",
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "lastSeenMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                runCatching {
                    db.collection("public_profiles").document(user.uid).set(publicProfileData).await()
                }
            }
            _authState.update { AuthScreenState.Authenticated }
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
