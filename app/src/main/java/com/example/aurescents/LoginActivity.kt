package com.example.aurescents

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.example.aurescents.ui.LoginScreen
import com.example.aurescents.ui.theme.AureScentsTheme
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.annotations.SupabaseInternal
import kotlinx.coroutines.launch

class LoginActivity : ComponentActivity() {
    @OptIn(SupabaseInternal::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        handleIntent(intent)

        enableEdgeToEdge()
        setContent {
            AureScentsTheme {
                LoginScreen(
                    onBackClick = { finish() },
                    onLoginClick = { email, password ->
                        if (email.isNotEmpty() && password.isNotEmpty()) {
                            performLogin(email, password)
                        } else {
                            Toast.makeText(this, "Please enter credentials", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onSignupClick = {
                        startActivity(Intent(this, SignupActivity::class.java))
                    }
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
                navigateToProperScreen(user.id)
            }
        })
    }

    private fun performLogin(emailText: String, passwordText: String) {
        lifecycleScope.launch {
            try {
                supabase.auth.signInWith(Email) {
                    email = emailText
                    password = passwordText
                }

                val user = supabase.auth.currentUserOrNull()
                if (user != null) {
                    navigateToProperScreen(user.id)
                }
            } catch (e: Exception) {
                Toast.makeText(this@LoginActivity, "Login failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun navigateToProperScreen(userId: String) {
        lifecycleScope.launch {
            try {
                val profile = Repository.getUserProfile(userId)
                
                if (profile != null && profile.personalizationDone == true) {
                    startActivity(Intent(this@LoginActivity, HomeActivity::class.java))
                } else {
                    startActivity(Intent(this@LoginActivity, PersonalizationActivity::class.java))
                }
                finish()
            } catch (e: Exception) {
                startActivity(Intent(this@LoginActivity, PersonalizationActivity::class.java))
                finish()
            }
        }
    }
}
