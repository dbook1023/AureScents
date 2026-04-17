package com.example.aurescents

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.aurescents.ui.LoginScreen
import com.example.aurescents.ui.theme.AureScentsTheme

class LoginActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AureScentsTheme {
                LoginScreen(
                    onBackClick = { finish() },
                    onLoginClick = { username, password ->
                        if (username.isNotEmpty() && password.isNotEmpty()) {
                            startActivity(Intent(this, HomeActivity::class.java))
                            finish()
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
}
