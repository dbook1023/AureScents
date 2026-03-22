package com.example.aurescents

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class PerfumeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_perfume)

        val name = intent.getStringExtra("PERFUME_NAME") ?: "Y EDP"
        val brand = intent.getStringExtra("PERFUME_BRAND") ?: "YSL"
        val desc = intent.getStringExtra("PERFUME_DESC") ?: "fresh, woody, green apple"
        val imageResId = intent.getIntExtra("PERFUME_IMAGE", R.drawable.ic_logo)

        findViewById<TextView>(R.id.tvToolbarTitle).text = name
        findViewById<TextView>(R.id.tvDetailBrand).text = brand
        findViewById<TextView>(R.id.tvDetailDesc).text = desc
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        
        val perfumeImage = findViewById<ImageView>(R.id.ivPerfumeDetail)
        perfumeImage?.setImageResource(imageResId)
    }
}
