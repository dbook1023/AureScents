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
        val brand = intent.getStringExtra("PERFUME_BRAND") ?: "YSL"
        val desc = intent.getStringExtra("PERFUME_DESC") ?: "fresh, woody, green apple"
        val imageResId = intent.getIntExtra("PERFUME_IMAGE", R.drawable.img_yedp)
        
        val perfume = Perfume(
            id = 0,
            name = name,
            brand = brand,
            description = desc,
            imageResId = imageResId,
            price = intent.getStringExtra("PERFUME_PRICE") ?: "$0",
            category = intent.getStringExtra("PERFUME_CATEGORY") ?: "General",
            fullDescription = intent.getStringExtra("PERFUME_FULL_DESC") ?: "Y Eau de Parfum by Yves Saint Laurent is a Aromatic Fougere fragrance for men. Y Eau de Parfum was launched in 2018. Y Eau de Parfum was created by Dominique Ropion and Claire Liégeant. Top notes are Apple, Ginger and Bergamot; middle notes are Sage, Juniper Berries and Geranium; base notes are Amberwood, Tonka Bean, Cedar, Vetiver and Olibanum.",
            mainAccords = intent.getStringArrayListExtra("PERFUME_ACCORDS") ?: listOf("Fresh", "Woody", "Aromatic"),
            longevity = intent.getStringExtra("PERFUME_LONGEVITY") ?: "Long",
            sillage = intent.getStringExtra("PERFUME_SILLAGE") ?: "Strong",
            gender = intent.getStringExtra("PERFUME_GENDER") ?: "Male",
            topNotes = intent.getStringExtra("PERFUME_TOP_NOTES") ?: "Apple, Ginger, Bergamot",
            middleNotes = intent.getStringExtra("PERFUME_MIDDLE_NOTES") ?: "Sage, Juniper Berries, Geranium",
            baseNotes = intent.getStringExtra("PERFUME_BASE_NOTES") ?: "Amberwood, Tonka Bean, Cedar, Vetiver, Olibanum"
        )

        setContent {
            AureScentsTheme {
                PerfumeDetailScreen(
                    perfume = perfume,
                    onBackClick = { finish() }
                )
            }
        }
    }
}
