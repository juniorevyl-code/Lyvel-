package com.example.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class AuthViewModel(
    application: Application
) : AndroidViewModel(application) {
    private val repository = AuthRepository(application)

    val authState: StateFlow<AuthScreenState> = repository.authState
    val activeAvatarUrl = MutableStateFlow<String?>(null)

    fun getAuthenticatedProfile(): AuthenticatedProfile = repository.getAuthenticatedProfile()

    fun navigateTo(screen: AuthScreenState) = repository.navigateTo(screen)

    suspend fun login(identifier: String, pass: String): LoginOutcome {
        return repository.login(identifier, pass)
    }

    suspend fun signUp(
        username: String,
        pass: String
    ): LoginOutcome {
        return repository.signUp(username, pass)
    }

    suspend fun signUp(
        fullName: String,
        username: String,
        email: String,
        pass: String,
        confirmPass: String
    ): LoginOutcome {
        return repository.signUp(fullName, username, email, pass, confirmPass)
    }

    suspend fun resendVerificationEmail(): Result<Unit> {
        return repository.resendVerificationEmail()
    }

    suspend fun checkEmailVerification(): Boolean {
        return repository.checkEmailVerification()
    }

    suspend fun resetPassword(identifier: String): LoginOutcome {
        return repository.resetPassword(identifier)
    }

    fun logout() {
        val appContext = getApplication<Application>().applicationContext
        CoroutineScope(NonCancellable + Dispatchers.IO).launch {
            withTimeoutOrNull(2500L) {
                val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                if (!uid.isNullOrBlank()) {
                    runCatching {
                        val db = com.example.data.LyvelFirestoreProvider.getOnlineDatabase(appContext)
                        val nowMs = System.currentTimeMillis()
                        val publicUpdates = mapOf(
                            "online" to false,
                            "status" to "offline",
                            "lastSeen" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                            "lastSeenMs" to nowMs,
                            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                        val userUpdates = mapOf(
                            "presence" to mapOf(
                                "status" to "offline",
                                "lastSeen" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                                "lastSeenMs" to nowMs
                            ),
                            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                        runCatching {
                            db.collection("public_profiles").document(uid).update(publicUpdates).await()
                        }
                        runCatching {
                            db.collection("users").document(uid).update(userUpdates).await()
                        }
                    }
                }
                com.example.notifications.LyvelNotificationHelper.clearFcmTokenBeforeLogout(appContext)
            }
            withContext(Dispatchers.Main) {
                runCatching { Firebase.auth.signOut() }
                repository.logout()
            }
        }
    }
}
