package com.example.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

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
        fullName: String,
        username: String,
        email: String,
        pass: String,
        confirmPass: String
    ): LoginOutcome {
        return repository.signUp(fullName, username, email, pass, confirmPass)
    }

    suspend fun syncGoogleUser(): Result<Unit> {
        return repository.syncGoogleUser()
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
        runCatching { Firebase.auth.signOut() }
        repository.logout()
    }
}
