package com.example.aurescents

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.example.aurescents.ui.FavoritesScreen
import com.example.aurescents.ui.theme.AureScentsTheme

class FavoritesFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setContent {
                AureScentsTheme {
                    FavoritesScreen(onPerfumeClick = { })
                }
            }
        }
    }
}
