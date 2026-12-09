package com.example.ui.auth

import com.example.model.User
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
    object Authenticated : AuthScreenState()
}

class AuthRepository {
    private val _authState = MutableStateFlow<AuthScreenState>(AuthScreenState.Welcome)
    val authState: StateFlow<AuthScreenState> = _authState.asStateFlow()

    private val registeredUsers = mutableMapOf<String, String>(
        "juniorevyl" to "password123",
        "elena_vogue" to "password123"
    )

    fun navigateTo(screen: AuthScreenState) {
        _authState.update { screen }
    }

    fun login(identifier: String, pass: String): Result<Boolean> {
        if (identifier.isBlank() || pass.isBlank()) {
            return Result.failure(Exception("Please enter username/email and password."))
        }
        // Simulated secure auth lookup
        return Result.success(true)
    }

    fun signUp(fullName: String, username: String, email: String, pass: String): Result<Boolean> {
        if (fullName.isBlank() || username.isBlank() || email.isBlank() || pass.isBlank()) {
            return Result.failure(Exception("All required fields must be filled."))
        }
        if (registeredUsers.containsKey(username.lowercase())) {
            return Result.failure(Exception("Username '$username' is already taken."))
        }
        registeredUsers[username.lowercase()] = pass
        return Result.success(true)
    }

    fun resetPassword(email: String): Result<Boolean> {
        if (email.isBlank() || !email.contains("@")) {
            return Result.failure(Exception("Please enter a valid email address."))
        }
        return Result.success(true)
    }
}
