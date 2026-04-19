package com.example.aurescents

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String,
    val email: String? = null,
    val name: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("signature_scent")
    val signatureScent: String? = null,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("personalization_done")
    val personalizationDone: Boolean? = false,
    @SerialName("preferred_accords")
    val preferredAccords: List<String>? = emptyList(),
    @SerialName("preferred_notes")
    val preferredNotes: List<String>? = emptyList(),
    @SerialName("preferred_intensity")
    val preferredIntensity: String? = null,
    @SerialName("preferred_occasion")
    val preferredOccasion: String? = null,
    @SerialName("updated_at")
    val updatedAt: String? = null
)

@Serializable
data class Perfume(
    val id: String,
    val name: String,
    val brand: String,
    @SerialName("perfumer_id")
    val perfumerId: String? = null,
    val description: String? = null,
    @SerialName("short_description")
    val shortDescription: String? = null,
    @SerialName("full_description")
    val fullDescription: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    val category: String? = "General",
    @SerialName("perfumer_name")
    val perfumerName: String? = "Unknown Nose",
    @SerialName("perfumer_bio")
    val perfumerBio: String? = null,
    @SerialName("main_accords")
    val mainAccords: List<String>? = emptyList(),
    @SerialName("top_notes")
    val topNotes: List<String>? = emptyList(),
    @SerialName("middle_notes")
    val middleNotes: List<String>? = emptyList(),
    @SerialName("base_notes")
    val baseNotes: List<String>? = emptyList(),
    val longevity: String? = "Moderate",
    val sillage: String? = "Moderate",
    val gender: String? = "Unisex",
    @SerialName("best_time_to_wear")
    val bestTimeToWear: String? = "Daily",
    @SerialName("is_archived")
    val isArchived: Boolean = false,
    @SerialName("created_at")
    val createdAt: String? = null
)

@Serializable
data class Perfumer(
    val id: String,
    val name: String,
    val bio: String? = null,
    @SerialName("is_archived")
    val isArchived: Boolean = false
)

@Serializable
data class UserFavorite(
    @SerialName("user_id")
    val userId: String,
    @SerialName("perfume_id")
    val perfumeId: String
)

@Serializable
data class RecentlyViewed(
    val id: Long? = null,
    @SerialName("user_id")
    val userId: String,
    @SerialName("perfume_id")
    val perfumeId: String,
    @SerialName("viewed_at")
    val viewedAt: String? = null
)

@Serializable
data class PerfumeNote(
    val id: String,
    val name: String,
    val description: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    @SerialName("olfactory_character")
    val olfactoryCharacter: String? = "Fresh",
    val intensity: String? = "Medium",
    val season: String? = "Daily",
    @SerialName("is_archived")
    val isArchived: Boolean = false
)

@Serializable
data class JournalEntry(
    val id: String? = null,
    @SerialName("user_id")
    val userId: String,
    val title: String,
    val content: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("is_archived")
    val isArchived: Boolean = false
)
