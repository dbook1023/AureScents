package com.example.aurescents

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class NotesFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.activity_notes, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<View>(R.id.bottomNav)?.visibility = View.GONE

        val tvSeeAll = view.findViewById<TextView>(R.id.tvSeeAllAccords)
        val cgAccords = view.findViewById<ChipGroup>(R.id.cgAccords)

        tvSeeAll.setOnClickListener {
            // Add more notes when "See all" is clicked
            val moreNotes = listOf("Citrus", "Floral", "Spicy", "Musk", "Amber", "Leather")
            for (note in moreNotes) {
                val chip = Chip(requireContext())
                chip.text = note
                chip.setTextColor(resources.getColor(R.color.text_white, null))
                chip.setChipBackgroundColorResource(R.color.luxury_blue_light)
                chip.chipCornerRadius = 20f * resources.displayMetrics.density
                chip.isCheckable = false

                chip.chipStrokeWidth = 0f
                cgAccords.addView(chip)
            }
            tvSeeAll.visibility = View.GONE // Hide "See all" after clicking
        }
    }
}
