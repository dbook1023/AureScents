package com.example.aurescents

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class HomeFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.   fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Dummy data for prototyping
        val perfumeList = listOf(
            Perfume("Y EDP", "fresh, woody, green apple", "YSL"),
            Perfume("La Nuit", "spicy, floral, musk", "YSL"),
            Perfume("Bleu", "citrus, woody, amber", "Chanel"),
            Perfume("Dior Sauvage", "fresh, spicy, woody", "Dior"),
            Perfume("Acqua Di Gio", "fresh, marine, citrus", "Giorgio Armani"),
            Perfume("Black Orchid", "dark, floral, chocolate", "Tom Ford")
        )

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = GridLayoutManager(requireContext(), 2)
        recyclerView.adapter = PerfumeAdapter(perfumeList)
    }
}