package com.example.aurescents

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.example.aurescents.ui.SignupScreen
import com.example.aurescents.ui.theme.AureScentsTheme
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.annotations.SupabaseInternal
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SignupActivity : ComponentActivity() {
    @OptIn(SupabaseInternal::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        handleIntent(intent)

        enableEdgeToEdge()
        setContent {
            AureScentsTheme {
                var errorMessage by remember { mutableStateOf<String?>(null) }
                
                SignupScreen(
                    onBackClick = { finish() },
                    onSignupClick = { username, email, password ->
                        performSignup(username, email, password) { error ->
                            errorMessage = error
                        }
                    },
                    onLoginClick = {
                        startActivity(Intent(this, LoginActivity::class.java))
                        finish()
                    },
                    errorMessage = errorMessage
                )
            }
        }
    }

    @OptIn(SupabaseInternal::class)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        supabase.handleDeeplinks(intent, onSessionSuccess = { session ->
            val user = session.user
            if (user != null) {
                // Profile is automatically created by DB Trigger
                navigateToProperScreen(user.id)
            }
        })
    }

    private fun performSignup(username: String, emailText: String, passwordText: String, onError: (String) -> Unit) {
        lifecycleScope.launch {
            try {
                // Sign up the user. Metadata is passed so the Trigger can use it for the Profile name.
                supabase.auth.signUpWith(Email) {
                    email = emailText
                    password = passwordText
                    data = buildJsonObject {
                        put("full_name", username)
                    }
                }

                val user = supabase.auth.currentUserOrNull()
                if (user != null) {
                    navigateToProperScreen(user.id)
                } else {
                    onError("Please check your email to confirm your account.")
                }
            } catch (e: Exception) {
                onError(e.message ?: "Signup failed")
            }
        }
    }

    private fun navigateToProperScreen(userId: String) {
        lifecycleScope.launch {
            try {
                val profile = Repository.getUserProfile(userId)
                if (profile != null && profile.personalizationDone == true) {
                    startActivity(Intent(this@SignupActivity, HomeActivity::class.java))
                } else {
                    startActivity(Intent(this@SignupActivity, PersonalizationActivity::class.java))
                }
                finish()
            } catch (e: Exception) {
                startActivity(Intent(this@SignupActivity, PersonalizationActivity::class.java))
                finish()
            }
        }
    }
}
