package com.example.aurescents

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.aurescents.ui.*
import com.example.aurescents.ui.theme.AureScentsTheme
import com.example.aurescents.ui.theme.GoldAccent
import com.example.aurescents.ui.theme.LuxuryBlue
import io.github.jan.supabase.auth.handleDeeplinks

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // COORDINATED INITIALIZATION:
        // Check if this is an OAuth/Google redirect before starting the session check
        val isAuthRedirect = intent?.data?.scheme == "com.example.aurescents"
        
        supabase.handleDeeplinks(intent) { session ->
            // This runs after Google login succeeds
            authViewModel.checkSession()
        }

        // Only do the "Initial" session check if we aren't waiting for a Google Redirect callback
        if (!isAuthRedirect) {
            authViewModel.checkSession()
        }

        enableEdgeToEdge()
        setContent {
            AureScentsTheme {
                val authState by authViewModel.authState.collectAsState()
                val currentScreen by authViewModel.currentScreen.collectAsState()

                Box(modifier = Modifier.fillMaxSize().background(LuxuryBlue)) {
                    when (authState) {
                        is AuthState.Initializing -> {
                            // STAY HERE while Google is redirecting or App is starting
                            AuthSplashScreen()
                        }
                        is AuthState.Authenticated -> {
                            MainContainer(onLogout = { authViewModel.signOut() })
                        }
                        is AuthState.RequiresPersonalization -> {
                            PersonalizationScreen(
                                onComplete = { authViewModel.checkSession() },
                                onSkip = { authViewModel.checkSession() }
                            )
                        }
                        else -> {
                            // Only show Welcome/Login if we are CERTAIN there is no user
                            AuthEntryPoint(authViewModel, currentScreen, authState)
                        }
                    }

                    // Global Loading Overlay for Sign In / Sign Up actions
                    if (authState is AuthState.Loading) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = GoldAccent)
                            }
                        }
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
fun AuthSplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(LuxuryBlue),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.ic_logo),
                contentDescription = null,
                modifier = Modifier.size(120.dp),
                colorFilter = ColorFilter.tint(GoldAccent)
            )
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator(color = GoldAccent, modifier = Modifier.size(32.dp))
        }
    }
}

@Composable
fun AuthEntryPoint(
    viewModel: AuthViewModel,
    currentScreen: AuthScreen,
    authState: AuthState
) {
    val errorMessage = (authState as? AuthState.Error)?.message

    when (currentScreen) {
        AuthScreen.LOGIN -> LoginScreen(
            onBackClick = { viewModel.navigateTo(AuthScreen.WELCOME) },
            onLoginClick = { email, password -> viewModel.signIn(email, password) },
            onSignupClick = { viewModel.navigateTo(AuthScreen.SIGNUP) },
            errorMessage = errorMessage
        )
        AuthScreen.SIGNUP -> SignupScreen(
            onBackClick = { viewModel.navigateTo(AuthScreen.WELCOME) },
            onSignupClick = { username, email, password -> viewModel.signUp(email, password, username) },
            onLoginClick = { viewModel.navigateTo(AuthScreen.LOGIN) },
            errorMessage = errorMessage
        )
        else -> WelcomeScreen(
            onLoginClick = { viewModel.navigateTo(AuthScreen.LOGIN) },
            onSignupClick = { viewModel.navigateTo(AuthScreen.SIGNUP) }
        )
    }
}
