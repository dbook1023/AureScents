package com.example.aurescents

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.example.aurescents.ui.HomeScreen
import com.example.aurescents.ui.theme.AureScentsTheme

class HomeFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setContent {
                AureScentsTheme {
                    HomeScreen(
                        onPerfumeClick = { perfume ->
                            // Handle navigation if needed, though this is a fragment
                        },
                        onSearchClick = {
                            // Handle search click
                        }
                    )
                }
            }
        }
    }
}
