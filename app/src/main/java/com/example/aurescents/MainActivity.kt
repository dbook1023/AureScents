package com.example.aurescents

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.aurescents.ui.*
import com.example.aurescents.ui.theme.AureScentsTheme
import com.example.aurescents.ui.theme.LuxuryBlue
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Handle deep links for OAuth redirects
        supabase.handleDeeplinks(intent) { session ->
            authViewModel.checkSession()
        }

        enableEdgeToEdge()
        setContent {
            AureScentsTheme {
                val authState by authViewModel.authState.collectAsState()

                when (authState) {
                    is AuthState.Authenticated -> {
                        MainContainer(
                            onLogout = {
                                authViewModel.signOut()
                            }
                        )
                    }
                    is AuthState.RequiresPersonalization -> {
                        PersonalizationScreen(
                            onComplete = { authViewModel.checkSession() },
                            onSkip = { authViewModel.checkSession() }
                        )
                    }
                    is AuthState.Unauthenticated, is AuthState.Error -> {
                        AuthEntryPoint(authViewModel)
                    }
                    else -> {
                        // Splash / Loading
                        Box(modifier = Modifier.fillMaxSize().background(LuxuryBlue))
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        supabase.handleDeeplinks(intent) { session ->
            authViewModel.checkSession()
        }
    }
}

@Composable
fun AuthEntryPoint(viewModel: AuthViewModel) {
    var currentScreen by remember { mutableStateOf("welcome") }
    val authState by viewModel.authState.collectAsState()
    val errorMessage = (authState as? AuthState.Error)?.message

    when (currentScreen) {
        "login" -> LoginScreen(
            onBackClick = { currentScreen = "welcome" },
            onLoginClick = { email, password -> viewModel.signIn(email, password) },
            onSignupClick = { currentScreen = "signup" },
            errorMessage = errorMessage
        )
        "signup" -> SignupScreen(
            onBackClick = { currentScreen = "welcome" },
            onSignupClick = { username, email, password -> viewModel.signUp(email, password, username) },
            onLoginClick = { currentScreen = "login" },
            errorMessage = errorMessage
        )
        else -> WelcomeScreen(
            onLoginClick = { currentScreen = "login" },
            onSignupClick = { currentScreen = "signup" }
        )
    }
}
