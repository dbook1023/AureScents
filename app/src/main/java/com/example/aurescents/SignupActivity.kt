package com.example.aurescents

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.aurescents.ui.SignupScreen
import com.example.aurescents.ui.theme.AureScentsTheme

class SignupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AureScentsTheme {
                SignupScreen(
                    onBackClick = { finish() },
                    onSignupClick = { username, email, password, confirmPassword ->
                        if (username.isNotEmpty() && email.isNotEmpty() && password.isNotEmpty()) {
                            if (password == confirmPassword) {
                                // Navigate to PersonalizationActivity after successful signup
                                val intent = Intent(this, PersonalizationActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                startActivity(intent)
                                finish()
                            } else {
                                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onLoginClick = {
                        startActivity(Intent(this, LoginActivity::class.java))
                        finish()
                    }
                )
            }
        }
    }
}
