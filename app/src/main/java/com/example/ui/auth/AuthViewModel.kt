package com.example.ui.auth

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.StateFlow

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

    fun logout(@Suppress("UNUSED_PARAMETER") context: Context? = null) {
        runCatching { Firebase.auth.signOut() }
        repository.logout()
    }
}
