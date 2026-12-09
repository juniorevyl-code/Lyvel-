package com.example.ui.auth

import android.app.Application
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {
    private val repository = AuthRepository(application)

    val authState: StateFlow<AuthScreenState> = repository.authState

    val isEmailVerified: Boolean get() = repository.isEmailVerified
    val isPhoneVerified: Boolean get() = repository.isPhoneVerified
    val registeredEmail: String get() = repository.registeredEmail
    val registeredPhone: String get() = repository.registeredPhone
    val currentVerificationCode: String get() = repository.currentVerificationCode

    val activeFullName: String get() = repository.activeFullName
    val activeEmail: String get() = repository.activeEmail
    val activeAvatarUrl: String get() = repository.activeAvatarUrl
    val activeUserKey: String get() = repository.activeUserKey

    fun getAuthenticatedProfile(): AuthenticatedProfile = repository.getAuthenticatedProfile()

    fun navigateTo(screen: AuthScreenState) = repository.navigateTo(screen)

    fun handleGoogleSignIn(user: FirebaseUser): AuthScreenState {
        return repository.handleGoogleSignIn(
            uid = user.uid,
            displayName = user.displayName,
            email = user.email,
            photoUrl = user.photoUrl?.toString()
        )
    }

    fun startVerificationFor(target: String, isEmail: Boolean) =
        repository.startVerificationFor(target, isEmail)

    fun login(identifier: String, pass: String, rememberMe: Boolean = true): LoginOutcome {
        return repository.login(identifier, pass, rememberMe)
    }

    fun signUp(
        fullName: String,
        username: String,
        email: String,
        phone: String,
        pass: String
    ): Result<AuthScreenState> {
        return repository.signUp(fullName, username, email, phone, pass)
    }

    fun verifyCode(code: String, isEmail: Boolean): Result<AuthScreenState> {
        return repository.verifyCode(code, isEmail)
    }

    fun resendCode(): String = repository.resendCode()

    fun resetPassword(email: String): Result<Boolean> = repository.resetPassword(email)

    fun completeProfileSetup(
        country: String = "United States",
        avatarUrl: String = "",
        bio: String = ""
    ) {
        repository.completeProfileSetup(country, avatarUrl, bio)
    }

    fun logout(context: Context? = null) {
        if (context != null) {
            val credentialManager = CredentialManager.create(context)
            viewModelScope.launch {
                clearGoogleCredentialAndSignOut(credentialManager)
            }
        }
        repository.logout()
    }
}
