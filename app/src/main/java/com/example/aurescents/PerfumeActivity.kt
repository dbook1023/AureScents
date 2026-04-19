package com.example.aurescents

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.aurescents.ui.PerfumeDetailScreen
import com.example.aurescents.ui.theme.AureScentsTheme

class PerfumeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val name = intent.getStringExtra("PERFUME_NAME") ?: "Y EDP"

        setContent {
            AureScentsTheme {
                PerfumeDetailScreen(
                    perfumeName = name,
                    onBackClick = { finish() }
                )
            }
        }
    }
}
