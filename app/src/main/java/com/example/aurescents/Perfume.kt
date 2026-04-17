package com.example.aurescents

data class Perfume(
    val id: Int = 0,
    val name: String,
    val brand: String,
    val description: String,
    val imageResId: Int = R.drawable.ic_logo,
    val price: String = "$0",
    val category: String = "General",
    val perfumerName: String = "Unknown Nose",
    val perfumerBio: String = "Biography of the perfumer...",
    val fullDescription: String = "Encyclopedic history and character of the scent...",
    val mainAccords: List<String> = emptyList(),
    val longevity: String = "Moderate",
    val sillage: String = "Moderate",
    val gender: String = "Unisex",
    val bestTimeToWear: String = "Daily", // ex. Summer, Winter, Daily
    val topNotes: String = "",
    val middleNotes: String = "",
    val baseNotes: String = "",
    val sharedNotesList: List<Int> = emptyList() // IDs of other perfumes
)
