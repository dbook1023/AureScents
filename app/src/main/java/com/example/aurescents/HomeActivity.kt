package com.example.aurescents

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        val homeContent = findViewById<View>(R.id.homeContentLayout)
        val fragmentContainer = findViewById<View>(R.id.fragment_container)

        // Setup Home RecyclerView
        setupHomeRecyclerView()

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    homeContent.visibility = View.VISIBLE
                    fragmentContainer.visibility = View.GONE
                }
                else -> {
                    homeContent.visibility = View.GONE
                    fragmentContainer.visibility = View.VISIBLE
                    val fragment: Fragment = when (item.itemId) {
                        R.id.nav_search -> SearchFragment()
                        R.id.nav_favorite -> FavoritesFragment()
                        R.id.nav_notes -> NotesFragment()
                        R.id.nav_profile -> ProfileFragment()
                        else -> SearchFragment()
                    }
                    loadFragment(fragment)
                }
            }
            true
        }
    }

    private fun setupHomeRecyclerView() {
        val perfumeList = listOf(
            Perfume("Y EDP", "fresh, woody, green apple", "YSL", R.drawable.img_yedp),
            Perfume("La Nuit", "spicy, floral, musk", "YSL", R.drawable.ic_logo),
            Perfume("Bleu", "citrus, woody, amber", "Chanel", R.drawable.ic_logo),
            Perfume("Dior Sauvage", "fresh, spicy, woody", "Dior", R.drawable.ic_logo),
            Perfume("Acqua Di Gio", "fresh, marine, citrus", "Giorgio Armani", R.drawable.ic_logo),
            Perfume("Black Orchid", "dark, floral, chocolate", "Tom Ford", R.drawable.ic_logo)
        )

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = GridLayoutManager(this, 2)
        recyclerView.adapter = PerfumeAdapter(perfumeList) { perfume ->
            val intent = Intent(this, PerfumeActivity::class.java)
            intent.putExtra("PERFUME_NAME", perfume.name)
            intent.putExtra("PERFUME_BRAND", perfume.brand)
            intent.putExtra("PERFUME_DESC", perfume.description)
            intent.putExtra("PERFUME_IMAGE", perfume.imageResId)
            startActivity(intent)
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}