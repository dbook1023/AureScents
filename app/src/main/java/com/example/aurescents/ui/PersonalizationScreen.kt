package com.example.aurescents.ui

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalizationScreen(
    onComplete: () -> Unit,
    onSkip: () -> Unit
) {
    var userName by remember { mutableStateOf("") }
    var selectedScentTypes by remember { mutableStateOf(setOf<String>()) }
    var preferredIntensity by remember { mutableStateOf("") }
    var preferredOccasion by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val scentTypes = listOf("Floral", "Woody", "Fresh", "Aromatic", "Citrus", "Spicy", "Leathery", "Sweet")
    val intensities = listOf("Intimate", "Moderate", "Strong", "Eternal", "Enormous")
    val occasions = listOf("Daily", "Formal", "Night Out", "Office", "Sport")

    LaunchedEffect(Unit) {
        val user = supabase.auth.currentUserOrNull()
        if (user != null) {
            val profile = Repository.getUserProfile(user.id)
            userName = profile?.displayName ?: profile?.name ?: (user.userMetadata?.get("full_name")?.toString() ?: "Scent Curator")
            
            // Pre-populate if data exists
            profile?.let {
                selectedScentTypes = it.preferredAccords?.toSet() ?: emptySet()
                preferredIntensity = it.preferredIntensity ?: ""
                preferredOccasion = it.preferredOccasion ?: ""
            }
        }
    }

    fun savePersonalization(isSkipping: Boolean = false) {
        val user = supabase.auth.currentUserOrNull()
        if (user == null) {
            Toast.makeText(context, "User session not found", Toast.LENGTH_SHORT).show()
            return
        }
        
        isLoading = true
        scope.launch {
            try {
                val updates = buildJsonObject {
                    put("personalization_done", true)
                    
                    if (!isSkipping) {
                        if (selectedScentTypes.isNotEmpty()) {
                            putJsonArray("preferred_accords") {
                                selectedScentTypes.forEach { add(it) }
                            }
                        }
                        if (preferredIntensity.isNotEmpty()) {
                            put("preferred_intensity", preferredIntensity)
                        }
                        if (preferredOccasion.isNotEmpty()) {
                            put("preferred_occasion", preferredOccasion)
                        }
                    }
                }

                supabase.from("profiles").update(updates) {
                    filter {
                        eq("id", user.id)
                    }
                }
                
                if (isSkipping) onSkip() else onComplete()
            } catch (e: Exception) {
                Log.e("Personalization", "Error saving: ${e.message}", e)
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                isLoading = false
            }
        }
    }

    GlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSkip,
                    modifier = Modifier.background(Color.White.copy(alpha = 0.05f), CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextWhite)
                }

                TextButton(onClick = { savePersonalization(isSkipping = true) }) {
                    Text(
                        text = "Skip",
                        color = GoldAccent.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (userName.isNotEmpty()) "Hi $userName," else "Your Scent Profile",
                    color = TextWhite,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )

                Text(
                    text = "Curate your olfactory journey.",
                    color = TextGray,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Glass Card 1: Scent Families
                GlassCard(title = "Scent Families") {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        scentTypes.forEach { type ->
                            val isSelected = selectedScentTypes.contains(type)
                            PremiumChip(
                                text = type,
                                isSelected = isSelected,
                                onClick = {
                                    selectedScentTypes = if (isSelected) {
                                        selectedScentTypes - type
                                    } else {
                                        selectedScentTypes + type
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Glass Card 2: Intensity
                GlassCard(title = "Projection Preference") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        intensities.forEach { intensity ->
                            val isSelected = preferredIntensity == intensity
                            GlassSelectionRow(
                                text = intensity,
                                isSelected = isSelected,
                                onClick = { preferredIntensity = intensity }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Glass Card 3: Occasion
                GlassCard(title = "Occasion") {
                    EncyclopediaDropdown(
                        label = "Wear it for...",
                        options = occasions,
                        selectedOption = if (preferredOccasion.isEmpty()) "Select Occasion" else preferredOccasion,
                        onOptionSelected = { preferredOccasion = it }
                    )
                }

                Spacer(modifier = Modifier.height(48.dp))

                Button(
                    onClick = { savePersonalization() },
                    enabled = !isLoading && (selectedScentTypes.isNotEmpty() || preferredIntensity.isNotEmpty() || preferredOccasion.isNotEmpty()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = LuxuryBlue
                    ),
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = LuxuryBlue, modifier = Modifier.size(24.dp))
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "Discover Your Scent",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ChevronRight, contentDescription = null)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}
