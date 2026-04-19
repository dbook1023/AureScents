package com.example.aurescents

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.Fragment
import com.example.aurescents.ui.NotesScreen
import com.example.aurescents.ui.theme.AureScentsTheme

class NotesFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setContent {
                AureScentsTheme {
                    NotesScreen(
                        onPerfumeClick = { perfume ->
                            val intent = Intent(requireContext(), PerfumeActivity::class.java).apply {
                                putExtra("PERFUME_NAME", perfume.name)
                            }
                            startActivity(intent)
                        },
                        onEditNoteClick = { noteId ->
                            // NotesFragment is part of the legacy Fragment-based UI
                            // Since EditNote is implemented in the Compose NavGraph (MainContainer),
                            // and Fragments typically don't share that NavController easily,
                            // we show a message or you could start a new Activity if needed.
                            Toast.makeText(requireContext(), "Editing is available in the Main App view", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}
