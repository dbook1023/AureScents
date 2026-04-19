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
    object Idle : AuthState()
    object Loading : AuthState()
    object Authenticated : AuthState()
    object RequiresPersonalization : AuthState()
    object Unauthenticated : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        checkSession()
    }

    fun checkSession() {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val user = supabase.auth.currentUserOrNull()
            if (user != null) {
                try {
                    val profile = Repository.getUserProfile(user.id)
                    if (profile?.personalizationDone == true) {
                        _authState.value = AuthState.Authenticated
                    } else {
                        _authState.value = AuthState.RequiresPersonalization
                    }
                } catch (e: Exception) {
                    _authState.value = AuthState.RequiresPersonalization
                }
            } else {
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
                
                // After signup, we try to see if we're logged in (auto-login enabled)
                // or if we need to show a confirmation message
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

    fun signInWithGoogle() {
        viewModelScope.launch {
            try {
                supabase.auth.signInWith(Google) {
                    // Force session refresh on callback
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error("Google sign in failed")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                supabase.auth.signOut()
                _authState.value = AuthState.Unauthenticated
            } catch (e: Exception) {
                _authState.value = AuthState.Unauthenticated
            }
        }
    }
    
    fun clearError() {
        _authState.value = AuthState.Idle
    }
}
