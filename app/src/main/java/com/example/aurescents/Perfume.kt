package com.example.aurescents

data class Perfume(
    val name: String,
    val description: String,
    val brand: String,
    val imageResId: Int = R.drawable.ic_logo // Default image
)