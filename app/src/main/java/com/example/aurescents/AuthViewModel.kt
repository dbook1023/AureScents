package com.example.aurescents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

sealed class AuthState {
    object Initializing : AuthState()
    object Idle : AuthState()
    object Loading : AuthState()
    object Authenticated : AuthState()
    object RequiresPersonalization : AuthState()
    object Unauthenticated : AuthState()
    data class Error(val message: String) : AuthState()
}

enum class AuthScreen {
    WELCOME, LOGIN, SIGNUP
}

class AuthViewModel : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Initializing)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _currentScreen = MutableStateFlow(AuthScreen.WELCOME)
    val currentScreen: StateFlow<AuthScreen> = _currentScreen.asStateFlow()

    init {
        checkSession()
    }

    fun navigateTo(screen: AuthScreen) {
        _currentScreen.value = screen
        clearError()
    }

    fun checkSession() {
        viewModelScope.launch {
            // Only set to Loading if we've already initialized once
            if (_authState.value !is AuthState.Initializing) {
                _authState.value = AuthState.Loading
            }
            
            try {
                val user = supabase.auth.currentUserOrNull()
                if (user != null) {
                    val profile = try { Repository.getUserProfile(user.id) } catch (e: Exception) { null }
                    if (profile?.personalizationDone == true) {
                        _authState.value = AuthState.Authenticated
                    } else {
                        _authState.value = AuthState.RequiresPersonalization
                    }
                } else {
                    _authState.value = AuthState.Unauthenticated
                }
            } catch (e: Exception) {
                // If anything fails during check, allow user to try manual login
                _authState.value = AuthState.Unauthenticated
            }
        }
    }

    fun signIn(emailText: String, passwordText: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                supabase.auth.signInWith(Email) {
                    email = emailText
                    password = passwordText
                }
                checkSession()
            } catch (e: Exception) {
                val userFriendlyError = when {
                    e.message?.contains("invalid_credentials", ignoreCase = true) == true -> "Invalid email or password"
                    e.message?.contains("Email not confirmed", ignoreCase = true) == true -> "Please confirm your email address"
                    else -> "Sign in failed. Please try again."
                }
                _authState.value = AuthState.Error(userFriendlyError)
            }
        }
    }

    fun signUp(emailText: String, passwordText: String, username: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                supabase.auth.signUpWith(Email) {
                    email = emailText
                    password = passwordText
                    data = buildJsonObject {
                        put("full_name", username)
                    }
                }
                
                val user = supabase.auth.currentUserOrNull()
                if (user != null) {
                    checkSession()
                } else {
                    _authState.value = AuthState.Error("Success! Please check your email to verify your account.")
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Signup failed")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                supabase.auth.signOut()
                _authState.value = AuthState.Unauthenticated
                _currentScreen.value = AuthScreen.WELCOME
            } catch (e: Exception) {
                _authState.value = AuthState.Unauthenticated
                _currentScreen.value = AuthScreen.WELCOME
            }
        }
    }
    
    fun clearError() {
        if (_authState.value is AuthState.Error || _authState.value is AuthState.Idle) {
            _authState.value = AuthState.Idle
        }
    }
}
