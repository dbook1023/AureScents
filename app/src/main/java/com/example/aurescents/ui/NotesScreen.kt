package com.example.aurescents.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aurescents.Perfume
import com.example.aurescents.R
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import io.github.jan.supabase.auth.auth
import com.example.aurescents.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotesScreen(
    initialNoteName: String = "",
    onPerfumeClick: (Perfume) -> Unit,
    onEditNoteClick: (String) -> Unit
) {
    var selectedNote by remember { mutableStateOf<com.example.aurescents.PerfumeNote?>(null) }
    var notes by remember { mutableStateOf<List<com.example.aurescents.PerfumeNote>>(emptyList()) }
    var relatedPerfumes by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    var favoriteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoading by remember { mutableStateOf(true) }
    var isDescExpanded by remember { mutableStateOf(false) }
    var isAccordsExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // First effect: Load all notes and set the initial selection
    LaunchedEffect(initialNoteName) {
        isLoading = true
        notes = Repository.getAllNotes()
        
        val user = supabase.auth.currentUserOrNull()
        if (user != null) {
            favoriteIds = Repository.getFavorites(user.id).map { it.id }.toSet()
        }

        if (notes.isNotEmpty()) {
            val targetNote = if (initialNoteName.isNotEmpty()) {
                notes.find { it.name.equals(initialNoteName, ignoreCase = true) }
            } else {
                null
            }
            selectedNote = targetNote ?: notes[0]
        }
        isLoading = false
    }

    // Second effect: Load related perfumes based on selectedNote or initialNoteName fallback
    LaunchedEffect(selectedNote, initialNoteName) {
        val queryName = selectedNote?.name ?: initialNoteName
        if (queryName.isNotEmpty()) {
            // Check both by note name and by accord name for broader results
            val byNote = Repository.getPerfumesByNote(queryName)
            val byAccord = Repository.getPerfumesByAccord(queryName)
            relatedPerfumes = (byNote + byAccord).distinctBy { it.id }
        }
    }

    val onToggleFavorite: (Perfume) -> Unit = { perfume ->
        val user = supabase.auth.currentUserOrNull()
        if (user != null) {
            scope.launch {
                Repository.toggleFavorite(user.id, perfume.id)
                favoriteIds = if (favoriteIds.contains(perfume.id)) {
                    favoriteIds - perfume.id
                } else {
                    favoriteIds + perfume.id
                }
            }
        }
    }

    GlassBackground {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Perfume Accords",
                    color = TextWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                
                selectedNote?.let { note ->
                    IconButton(
                        onClick = { onEditNoteClick(note.id) },
                        modifier = Modifier
                            .size(42.dp)
                            .background(GoldAccent, CircleShape)
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)), CircleShape)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Note", tint = LuxuryBlue, modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                ) {
                    if (notes.isEmpty() && initialNoteName.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No accords found in the library.",
                                color = TextGray,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        // Accords Selection with Expandable UI
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (isAccordsExpanded) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    notes.forEach { note ->
                                        PremiumChip(
                                            text = note.name,
                                            isSelected = selectedNote?.id == note.id,
                                            onClick = { selectedNote = note; isDescExpanded = false }
                                        )
                                    }
                                    // See Less Button as a chip
                                    Surface(
                                        onClick = { isAccordsExpanded = false },
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.05f),
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.3f)),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                            Text("See less", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Display only the first 5 notes
                                    notes.take(5).forEach { note ->
                                        PremiumChip(
                                            text = note.name,
                                            isSelected = selectedNote?.id == note.id,
                                            onClick = { selectedNote = note; isDescExpanded = false }
                                        )
                                    }
                                    
                                    if (notes.size > 5) {
                                        Text(
                                            text = "See more",
                                            color = GoldAccent,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clickable { isAccordsExpanded = true }
                                                .padding(horizontal = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        val displayNoteName = selectedNote?.name ?: initialNoteName
                        
                        if (displayNoteName.isNotEmpty()) {
                            // Note Image
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16 / 10f),
                                padding = 0.dp
                            ) {
                                if (selectedNote?.imageUrl != null) {
                                    androidx.compose.foundation.Image(
                                        painter = coil.compose.rememberAsyncImagePainter(selectedNote?.imageUrl),
                                        contentDescription = displayNoteName,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(24.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize().background(LuxuryBlueLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(painterResource(R.drawable.ic_note), contentDescription = null, tint = GoldAccent, modifier = Modifier.size(64.dp))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Text(
                                text = displayNoteName,
                                color = GoldAccent,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            selectedNote?.description?.let { desc ->
                                Column {
                                    Text(
                                        text = desc,
                                        color = TextWhite.copy(alpha = 0.8f),
                                        fontSize = 15.sp,
                                        lineHeight = 24.sp,
                                        maxLines = if (isDescExpanded) Int.MAX_VALUE else 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (desc.length > 150) {
                                        Text(
                                            text = if (isDescExpanded) "See less" else "See more",
                                            color = GoldAccent,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clickable { isDescExpanded = !isDescExpanded }
                                                .padding(top = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(40.dp))
                            }

                            NotesSectionTitle("Scent Profile")

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ScentProfileGlassCard("Character", selectedNote?.olfactoryCharacter ?: "Fresh", Modifier.weight(1f))
                                ScentProfileGlassCard("Intensity", selectedNote?.intensity ?: "Medium", Modifier.weight(1f))
                                ScentProfileGlassCard("Season", selectedNote?.season ?: "Daily", Modifier.weight(1f))
                            }

                            Spacer(modifier = Modifier.height(40.dp))

                            NotesSectionTitle("Perfumes with same notes")
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            if (relatedPerfumes.isEmpty()) {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("No perfumes found for this note in the vault.", color = TextGray, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    relatedPerfumes.chunked(2).forEach { rowItems ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            rowItems.forEach { perfume ->
                                                Box(modifier = Modifier.weight(1f)) {
                                                    PerfumeCard(
                                                        perfume = perfume,
                                                        isFavorite = favoriteIds.contains(perfume.id),
                                                        onToggleFavorite = { onToggleFavorite(perfume) },
                                                        onClick = { onPerfumeClick(perfume) }
                                                    )
                                                }
                                            }
                                            if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(120.dp))
                }
            }
        }
    }
}

@Composable
fun NotesSectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        color = GoldAccent,
        fontSize = 16.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        modifier = modifier
    )
}

@Composable
fun ScentProfileGlassCard(label: String, value: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(90.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(
                BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                RoundedCornerShape(16.dp)
            )
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label.uppercase(), 
                color = TextGray, 
                fontSize = 9.sp, 
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (value.isNullOrBlank()) "None" else value,
                color = GoldAccent, 
                fontWeight = FontWeight.ExtraBold, 
                fontSize = 13.sp, // Reduced font size to fix overflow
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
