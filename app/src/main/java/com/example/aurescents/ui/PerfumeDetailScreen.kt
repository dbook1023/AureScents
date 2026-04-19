package com.example.aurescents.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.aurescents.Perfume
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerfumeDetailScreen(
    perfumeName: String,
    onBackClick: () -> Unit,
    onEditClick: (String) -> Unit = {},
    onPerfumerClick: (String) -> Unit = {},
    onNoteClick: (String) -> Unit = {}
) {
    var perfume by remember { mutableStateOf<Perfume?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isFavorite by remember { mutableStateOf(false) }
    var descExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(perfumeName) {
        perfume = Repository.getPerfumeByName(perfumeName)
        val user = supabase.auth.currentUserOrNull()
        if (user != null && perfume != null) {
            isFavorite = Repository.isFavorite(user.id, perfume!!.id)
            // Restore global tracking so "Recently Viewed" works correctly
            Repository.addToRecentlyViewed(user.id, perfume!!.id)
        }
        isLoading = false
    }

    GlassBackground {
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldAccent)
            }
        } else if (perfume == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Perfume not found", color = TextWhite)
            }
        } else {
            val p = perfume!!
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBackClick) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextWhite)
                            }
                            Text(
                                text = p.name,
                                color = TextWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 8.dp),
                                maxLines = 1
                            )
                        }
                        
                        IconButton(onClick = { onEditClick(p.name) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = GoldAccent)
                        }
                    }
                },
                bottomBar = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val user = supabase.auth.currentUserOrNull()
                                    if (user != null) {
                                        Repository.toggleFavorite(user.id, p.id)
                                        isFavorite = !isFavorite
                                        snackbarHostState.showSnackbar(
                                            if (isFavorite) "Added to Collection" else "Removed from Vault"
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .widthIn(max = 400.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFavorite) GoldMuted else GoldAccent,
                                contentColor = LuxuryBlue
                            ),
                            shape = RoundedCornerShape(16.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                        ) {
                            Text(
                                text = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                containerColor = Color.Transparent
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                ) {
                    // Image Card - Square
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .padding(vertical = 16.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White, RoundedCornerShape(12.dp))
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(p.imageUrl),
                                contentDescription = p.name,
                                modifier = Modifier
                                    .padding(20.dp)
                                    .fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }

                    // Title and Brand
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = p.brand,
                            color = GoldAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = p.name,
                            color = TextWhite,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 38.sp
                        )
                        
                        // Clickable Perfumer (Nose)
                        Row(modifier = Modifier.padding(top = 8.dp)) {
                            Text(text = "Perfumer Name: ", color = TextGray, fontSize = 14.sp)
                            Text(
                                text = p.perfumerName ?: "Unknown Perfumer",
                                color = GoldAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier.clickable { 
                                    p.perfumerId?.let { onPerfumerClick(it) } ?: p.perfumerName?.let { onPerfumerClick(it) }
                                }
                            )
                        }

                        if (!p.shortDescription.isNullOrEmpty()) {
                            Text(
                                text = p.shortDescription,
                                color = TextGray,
                                fontSize = 16.sp,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }

                    // Detailed Description
                    if (!p.fullDescription.isNullOrEmpty()) {
                        Column(modifier = Modifier.padding(vertical = 20.dp)) {
                            Text(
                                text = p.fullDescription,
                                color = TextWhite.copy(alpha = 0.8f),
                                fontSize = 15.sp,
                                lineHeight = 24.sp,
                                maxLines = if (descExpanded) Int.MAX_VALUE else 4,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            if (p.fullDescription.length > 200) {
                                Text(
                                    text = if (descExpanded) "See less" else "See more",
                                    color = GoldAccent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { descExpanded = !descExpanded }.padding(top = 4.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    // Main Accords
                    if (!p.mainAccords.isNullOrEmpty()) {
                        SectionTitle("Main Accords")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            p.mainAccords.forEach { accord ->
                                PremiumChip(text = accord, isSelected = false, onClick = { onNoteClick(accord) })
                            }
                        }
                    }

                    // Performance & Best Time Section
                    SectionTitle(
                        "Scent Characteristics",
                        modifier = Modifier.padding(top = 32.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PerformanceItem(Modifier.weight(1f), "Longevity", p.longevity ?: "Moderate")
                        PerformanceItem(Modifier.weight(1f), "Sillage", p.sillage ?: "Moderate")
                        PerformanceItem(Modifier.weight(1f), "Gender", p.gender ?: "Unisex")
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PerformanceItem(Modifier.weight(1f), "Best Time", p.bestTimeToWear ?: "Daily")
                        PerformanceItem(Modifier.weight(1f), "Category", p.category ?: "General")
                    }

                    // Notes Pyramid - Fixed with containers for notes
                    SectionTitle(
                        "Notes Pyramid",
                        modifier = Modifier.padding(top = 32.dp)
                    )
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 32.dp)
                    ) {
                        Column {
                            NoteSectionHeader("Top Notes")
                            NoteChipContainer(p.topNotes, onNoteClick)
                        }
                        
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 16.dp),
                            color = Color.White.copy(alpha = 0.1f)
                        )
                        
                        Column {
                            NoteSectionHeader("Middle Notes")
                            NoteChipContainer(p.middleNotes, onNoteClick)
                        }
                        
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 16.dp),
                            color = Color.White.copy(alpha = 0.1f)
                        )
                        
                        Column {
                            NoteSectionHeader("Base Notes")
                            NoteChipContainer(p.baseNotes, onNoteClick)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }
    }
}

@Composable
fun NoteSectionHeader(title: String) {
    Text(
        text = title, 
        color = GoldAccent, 
        fontSize = 13.sp, 
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
fun NoteChipContainer(notes: List<String>?, onNoteClick: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        notes?.forEach { note ->
            Surface(
                onClick = { onNoteClick(note) },
                color = Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Text(
                    text = note,
                    color = TextWhite,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
