package com.example.ui.auth

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    val authState: StateFlow<AuthScreenState> = repository.authState

    fun navigateTo(screen: AuthScreenState) = repository.navigateTo(screen)

    fun login(identifier: String, pass: String): Result<Boolean> {
        val result = repository.login(identifier, pass)
        if (result.isSuccess) {
            repository.navigateTo(AuthScreenState.Authenticated)
        }
        return result
    }

    fun signUp(fullName: String, username: String, email: String, pass: String): Result<Boolean> {
        val result = repository.signUp(fullName, username, email, pass)
        if (result.isSuccess) {
            repository.navigateTo(AuthScreenState.ProfileSetup)
        }
        return result
    }

    fun resetPassword(email: String): Result<Boolean> {
        return repository.resetPassword(email)
    }

    fun completeProfileSetup() {
        repository.navigateTo(AuthScreenState.Authenticated)
    }

    fun logout() {
        repository.navigateTo(AuthScreenState.Welcome)
    }
}
