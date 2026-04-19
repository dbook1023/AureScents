package com.example.aurescents

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.aurescents.ui.PersonalizationScreen
import com.example.aurescents.ui.theme.AureScentsTheme

class PersonalizationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AureScentsTheme {
                PersonalizationScreen(
                    onComplete = {
                        startActivity(Intent(this, HomeActivity::class.java))
                        finish()
                    },
                    onSkip = {
                        startActivity(Intent(this, HomeActivity::class.java))
                        finish()
                    }
                )
            }
        }
    }
}
