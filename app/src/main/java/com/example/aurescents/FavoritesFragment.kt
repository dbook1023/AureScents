package com.example.aurescents

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class FavoritesFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.activity_favorites, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Hide bottom nav in the layout since it's provided by the activity
        view.findViewById<View>(R.id.bottomNav)?.visibility = View.GONE

        setupFavoritesRecyclerView(view)
    }

    private fun setupFavoritesRecyclerView(view: View) {
        val favoritePerfumes = listOf(
            Perfume("Y EDP", "fresh, woody, green apple", "YSL", R.drawable.img_yedp),
            Perfume("Bleu", "citrus, woody, amber", "Chanel", R.drawable.ic_logo),
            Perfume("Black Orchid", "dark, floral, chocolate", "Tom Ford", R.drawable.ic_logo)
        )

        val recyclerView = view.findViewById<RecyclerView>(R.id.rvFavorites)
        recyclerView.layoutManager = GridLayoutManager(requireContext(), 2)
        recyclerView.adapter = PerfumeAdapter(favoritePerfumes) { perfume ->
            val intent = Intent(requireContext(), PerfumeActivity::class.java)
            intent.putExtra("PERFUME_NAME", perfume.name)
            intent.putExtra("PERFUME_BRAND", perfume.brand)
            intent.putExtra("PERFUME_DESC", perfume.description)
            intent.putExtra("PERFUME_IMAGE", perfume.imageResId)
            startActivity(intent)
        }
    }
}