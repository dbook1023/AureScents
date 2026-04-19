package com.example.aurescents

import android.util.Log
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.io.File
import java.util.UUID

object Repository {
    private const val TAG = "SupabaseRepository"

    suspend fun getUserProfile(userId: String): UserProfile? = withContext(Dispatchers.IO) {
        try {
            val result = supabase.from("profiles").select {
                filter { eq("id", userId) }
            }.decodeSingleOrNull<UserProfile>()
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching profile", e)
            null
        }
    }

    suspend fun getRecommendedPerfumes(profile: UserProfile): List<Perfume> = withContext(Dispatchers.IO) {
        try {
            val perfumes = getAllPerfumes()
            val accords = profile.preferredAccords ?: emptyList()
            if (accords.isEmpty()) {
                perfumes.take(10)
            } else {
                perfumes.filter { perfume ->
                    perfume.mainAccords?.any { it in accords } == true
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting recommendations", e)
            emptyList()
        }
    }

    suspend fun getAllPerfumes(): List<Perfume> = withContext(Dispatchers.IO) {
        try {
            val response = supabase.from("perfumes").select()
            val perfumes = response.decodeList<Perfume>()
            
            val sortedPerfumes = perfumes.sortedWith(
                compareByDescending<Perfume> { it.createdAt ?: "" }
                .thenByDescending { it.id }
            )
            
            sortedPerfumes.filter { !it.isArchived }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching all perfumes", e)
            emptyList()
        }
    }

    suspend fun getArchivedPerfumes(): List<Perfume> = withContext(Dispatchers.IO) {
        try {
            val response = supabase.from("perfumes").select()
            val perfumes = response.decodeList<Perfume>()
            perfumes.filter { it.isArchived }
                .sortedWith(compareByDescending<Perfume> { it.createdAt ?: "" }.thenByDescending { it.id })
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getPerfumesByAccord(accord: String): List<Perfume> = withContext(Dispatchers.IO) {
        try {
            val all = getAllPerfumes()
            val target = accord.trim()
            all.filter { it.mainAccords?.any { a -> a.trim().equals(target, ignoreCase = true) } == true }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getPerfumesByIntensity(intensity: String): List<Perfume> = withContext(Dispatchers.IO) {
        try {
            val all = getAllPerfumes()
            val target = intensity.trim()
            all.filter { 
                val sillageMatch = it.sillage?.trim()?.equals(target, ignoreCase = true) == true
                val longevityMatch = it.longevity?.trim()?.equals(target, ignoreCase = true) == true
                sillageMatch || longevityMatch
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getPerfumesByOccasion(occasion: String): List<Perfume> = withContext(Dispatchers.IO) {
        try {
            val all = getAllPerfumes()
            val target = occasion.trim()
            all.filter { it.bestTimeToWear?.trim()?.equals(target, ignoreCase = true) == true }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getPerfumeByName(name: String): Perfume? = withContext(Dispatchers.IO) {
        try {
            supabase.from("perfumes").select {
                filter { eq("name", name) }
            }.decodeSingleOrNull<Perfume>()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun toggleFavorite(userId: String, perfumeId: String) = withContext(Dispatchers.IO) {
        try {
            val isFav = isFavorite(userId, perfumeId)
            if (isFav) {
                supabase.from("favorites").delete {
                    filter { eq("user_id", userId); eq("perfume_id", perfumeId) }
                }
            } else {
                supabase.from("favorites").insert(UserFavorite(userId, perfumeId))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling favorite", e)
        }
    }

    suspend fun isFavorite(userId: String, perfumeId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val response = supabase.from("favorites").select(Columns.list("perfume_id")) {
                filter { eq("user_id", userId); eq("perfume_id", perfumeId) }
            }
            response.data != "[]"
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getFavorites(userId: String): List<Perfume> = withContext(Dispatchers.IO) {
        try {
            val favorites = supabase.from("favorites").select {
                filter { eq("user_id", userId) }
            }.decodeList<UserFavorite>()
            if (favorites.isEmpty()) return@withContext emptyList()
            val ids = favorites.map { it.perfumeId }
            getAllPerfumes().filter { it.id in ids }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getAllNotes(): List<PerfumeNote> = withContext(Dispatchers.IO) {
        try {
            val notes = supabase.from("perfume_notes").select().decodeList<PerfumeNote>()
            notes.filter { !it.isArchived }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getArchivedNotes(): List<PerfumeNote> = withContext(Dispatchers.IO) {
        try {
            val notes = supabase.from("perfume_notes").select().decodeList<PerfumeNote>()
            notes.filter { it.isArchived }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getPerfumeNoteById(id: String): PerfumeNote? = withContext(Dispatchers.IO) {
        try {
            supabase.from("perfume_notes").select {
                filter { eq("id", id) }
            }.decodeSingleOrNull<PerfumeNote>()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getPerfumesByNote(noteName: String): List<Perfume> = withContext(Dispatchers.IO) {
        try {
            val target = noteName.trim()
            getAllPerfumes().filter { p ->
                p.topNotes?.any { it.trim().equals(target, ignoreCase = true) } == true || 
                p.middleNotes?.any { it.trim().equals(target, ignoreCase = true) } == true || 
                p.baseNotes?.any { it.trim().equals(target, ignoreCase = true) } == true ||
                p.mainAccords?.any { it.trim().equals(target, ignoreCase = true) } == true
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun addPerfumeNote(note: PerfumeNote) = withContext(Dispatchers.IO) {
        supabase.from("perfume_notes").insert(note)
    }

    suspend fun updatePerfumeNote(note: PerfumeNote) = withContext(Dispatchers.IO) {
        supabase.from("perfume_notes").update(note) {
            filter { eq("id", note.id) }
        }
    }

    suspend fun setNoteArchived(id: String, archived: Boolean) = withContext(Dispatchers.IO) {
        try {
            supabase.from("perfume_notes").update(mapOf("is_archived" to archived)) {
                filter { eq("id", id) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error archiving note", e)
        }
    }

    suspend fun deletePerfumeNote(id: String) = withContext(Dispatchers.IO) {
        supabase.from("perfume_notes").delete {
            filter { eq("id", id) }
        }
    }

    suspend fun uploadJournalImage(file: File, userId: String): String? = withContext(Dispatchers.IO) {
        try {
            val fileName = "${userId}_${System.currentTimeMillis()}.jpg"
            val bucket = supabase.storage.from("journal_images")
            bucket.upload(fileName, file.readBytes())
            bucket.publicUrl(fileName)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun uploadPerfumeImage(file: File): String? = withContext(Dispatchers.IO) {
        try {
            val fileName = "perfume_${System.currentTimeMillis()}.jpg"
            val bucket = supabase.storage.from("perfume_images")
            bucket.upload(fileName, file.readBytes())
            bucket.publicUrl(fileName)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun uploadNoteImage(file: File): String? = withContext(Dispatchers.IO) {
        try {
            val fileName = "note_${UUID.randomUUID()}.jpg"
            val bucket = supabase.storage.from("perfume_images")
            bucket.upload(fileName, file.readBytes())
            bucket.publicUrl(fileName)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun addJournalEntry(userId: String, title: String, content: String, imageUrl: String?) = withContext(Dispatchers.IO) {
        try {
            supabase.from("user_journal_entries").insert(
                JournalEntry(userId = userId, title = title, content = content, imageUrl = imageUrl)
            )
        } catch (e: Exception) {}
    }

    suspend fun updateJournalEntry(entry: JournalEntry) = withContext(Dispatchers.IO) {
        try {
            supabase.from("user_journal_entries").update(entry) {
                filter { eq("id", entry.id!!) }
            }
        } catch (e: Exception) {}
    }

    suspend fun deleteJournalEntry(id: String) = withContext(Dispatchers.IO) {
        try {
            supabase.from("user_journal_entries").delete {
                filter { eq("id", id) }
            }
        } catch (e: Exception) {}
    }

    suspend fun setJournalEntryArchived(id: String, archived: Boolean) = withContext(Dispatchers.IO) {
        try {
            supabase.from("user_journal_entries").update(mapOf("is_archived" to archived)) {
                filter { eq("id", id) }
            }
        } catch (e: Exception) {}
    }

    suspend fun getJournalEntries(userId: String): List<JournalEntry> = withContext(Dispatchers.IO) {
        try {
            val entries = supabase.from("user_journal_entries").select {
                filter { eq("user_id", userId) }
            }.decodeList<JournalEntry>()
            entries.filter { !it.isArchived }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getArchivedJournalEntries(userId: String): List<JournalEntry> = withContext(Dispatchers.IO) {
        try {
            val entries = supabase.from("user_journal_entries").select {
                filter { eq("user_id", userId) }
            }.decodeList<JournalEntry>()
            entries.filter { it.isArchived }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getRecentlyViewed(userId: String): List<Perfume> = withContext(Dispatchers.IO) {
        try {
            val recent = supabase.from("recently_viewed").select {
                filter { eq("user_id", userId) }
                limit(20)
            }.decodeList<RecentlyViewed>()
            
            if (recent.isEmpty()) return@withContext emptyList()
            
            val sortedRecent = recent.sortedByDescending { it.id }
            val perfumeIds = sortedRecent.map { it.perfumeId }.distinct()
            val allPerfumes = getAllPerfumes()
            
            perfumeIds.mapNotNull { id -> allPerfumes.find { it.id == id } }.take(10)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting recently viewed", e)
            emptyList()
        }
    }

    suspend fun addToRecentlyViewed(userId: String, perfumeId: String) = withContext(Dispatchers.IO) {
        try {
            supabase.from("recently_viewed").delete {
                filter { 
                    eq("user_id", userId)
                    eq("perfume_id", perfumeId)
                }
            }
            val data = mapOf(
                "user_id" to userId,
                "perfume_id" to perfumeId
            )
            supabase.from("recently_viewed").insert(data)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating recently viewed", e)
        }
    }

    suspend fun clearRecentlyViewed(userId: String) = withContext(Dispatchers.IO) {
        try {
            supabase.from("recently_viewed").delete {
                filter { eq("user_id", userId) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing recently viewed", e)
        }
    }

    suspend fun removeRecentlyViewed(userId: String, perfumeId: String) = withContext(Dispatchers.IO) {
        try {
            supabase.from("recently_viewed").delete {
                filter { eq("user_id", userId); eq("perfume_id", perfumeId) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error removing recently viewed item", e)
        }
    }

    suspend fun addPerfume(perfume: Perfume) = withContext(Dispatchers.IO) {
        try {
            val data = buildJsonObject {
                put("id", perfume.id)
                put("name", perfume.name)
                put("brand", perfume.brand)
                put("perfumer_id", perfume.perfumerId)
                put("perfumer_name", perfume.perfumerName)
                put("perfumer_bio", perfume.perfumerBio)
                put("short_description", perfume.shortDescription)
                put("full_description", perfume.fullDescription)
                put("image_url", perfume.imageUrl)
                put("category", perfume.category)
                putJsonArray("main_accords") { perfume.mainAccords?.forEach { add(it) } }
                putJsonArray("top_notes") { perfume.topNotes?.forEach { add(it) } }
                putJsonArray("middle_notes") { perfume.middleNotes?.forEach { add(it) } }
                putJsonArray("base_notes") { perfume.baseNotes?.forEach { add(it) } }
                put("longevity", perfume.longevity)
                put("sillage", perfume.sillage)
                put("gender", perfume.gender)
                put("best_time_to_wear", perfume.bestTimeToWear)
                put("is_archived", perfume.isArchived)
                if (perfume.createdAt != null) put("created_at", perfume.createdAt)
            }
            
            supabase.from("perfumes").insert(data)
        } catch (e: Exception) {
            Log.e(TAG, "Error adding perfume", e)
            throw e
        }
    }

    suspend fun updatePerfume(perfume: Perfume) = withContext(Dispatchers.IO) {
        try {
            // FIXED: Using buildJsonObject ensures Lists are correctly serialized as JSON arrays
            val data = buildJsonObject {
                put("name", perfume.name)
                put("brand", perfume.brand)
                put("perfumer_id", perfume.perfumerId)
                put("perfumer_name", perfume.perfumerName)
                put("perfumer_bio", perfume.perfumerBio)
                put("short_description", perfume.shortDescription)
                put("full_description", perfume.fullDescription)
                put("image_url", perfume.imageUrl)
                put("category", perfume.category)
                putJsonArray("main_accords") { perfume.mainAccords?.forEach { add(it) } }
                putJsonArray("top_notes") { perfume.topNotes?.forEach { add(it) } }
                putJsonArray("middle_notes") { perfume.middleNotes?.forEach { add(it) } }
                putJsonArray("base_notes") { perfume.baseNotes?.forEach { add(it) } }
                put("longevity", perfume.longevity)
                put("sillage", perfume.sillage)
                put("gender", perfume.gender)
                put("best_time_to_wear", perfume.bestTimeToWear)
                put("is_archived", perfume.isArchived)
                // Skip created_at if it's null to avoid issues with missing columns
                if (perfume.createdAt != null) put("created_at", perfume.createdAt)
            }

            supabase.from("perfumes").update(data) {
                filter { eq("id", perfume.id) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating perfume", e)
            throw e
        }
    }

    suspend fun setPerfumeArchived(id: String, archived: Boolean) = withContext(Dispatchers.IO) {
        try {
            supabase.from("perfumes").update(mapOf("is_archived" to archived)) {
                filter { eq("id", id) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error archiving perfume", e)
        }
    }

    suspend fun deletePerfume(id: String) = withContext(Dispatchers.IO) {
        try {
            supabase.from("perfumes").delete {
                filter { eq("id", id) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting perfume", e)
        }
    }

    // Perfumer related methods
    suspend fun getAllPerfumers(includeArchived: Boolean = false): List<Perfumer> = withContext(Dispatchers.IO) {
        try {
            val perfumers = supabase.from("perfumers").select().decodeList<Perfumer>()
            if (includeArchived) perfumers else perfumers.filter { !it.isArchived }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching perfumers", e)
            emptyList()
        }
    }

    suspend fun getArchivedPerfumers(): List<Perfumer> = withContext(Dispatchers.IO) {
        try {
            val perfumers = supabase.from("perfumers").select().decodeList<Perfumer>()
            perfumers.filter { it.isArchived }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching archived perfumers", e)
            emptyList()
        }
    }

    suspend fun getPerfumerById(id: String): Perfumer? = withContext(Dispatchers.IO) {
        try {
            supabase.from("perfumers").select {
                filter { eq("id", id) }
            }.decodeSingleOrNull<Perfumer>()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getPerfumesByPerfumerId(perfumerId: String): List<Perfume> = withContext(Dispatchers.IO) {
        try {
            val all = getAllPerfumes()
            all.filter { it.perfumerId == perfumerId || it.perfumerName?.contains(perfumerId, ignoreCase = true) == true }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun addPerfumer(perfumer: Perfumer) = withContext(Dispatchers.IO) {
        supabase.from("perfumers").insert(perfumer)
    }

    suspend fun updatePerfumer(perfumer: Perfumer) = withContext(Dispatchers.IO) {
        try {
            supabase.from("perfumers").update(perfumer) {
                filter { eq("id", perfumer.id) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating perfumer", e)
        }
    }

    suspend fun setPerfumerArchived(id: String, archived: Boolean) = withContext(Dispatchers.IO) {
        try {
            supabase.from("perfumers").update(mapOf("is_archived" to archived)) {
                filter { eq("id", id) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error archiving perfumer", e)
        }
    }
}
