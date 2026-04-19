package com.example.aurescents.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aurescents.Perfume
import com.example.aurescents.Perfumer
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun PerfumerDetailScreen(
    perfumerId: String,
    onBackClick: () -> Unit,
    onPerfumeClick: (Perfume) -> Unit
) {
    var perfumer by remember { mutableStateOf<Perfumer?>(null) }
    var perfumes by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    var favoriteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoading by remember { mutableStateOf(true) }
    var isBioExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()

    LaunchedEffect(perfumerId) {
        val user = supabase.auth.currentUserOrNull()
        if (user != null) {
            favoriteIds = Repository.getFavorites(user.id).map { it.id }.toSet()
        }
        perfumer = Repository.getPerfumerById(perfumerId)
        perfumes = Repository.getPerfumesByPerfumerId(perfumerId)
        isLoading = false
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
                val message = if (favoriteIds.contains(perfume.id)) "Added to Collection" else "Removed from Vault"
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    GlassBackground {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = Color.Transparent
        ) { innerPadding ->
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            } else if (perfumer == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Perfumer not found", color = TextWhite)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(scrollState)
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextWhite
                            )
                        }
                        Text(
                            text = "MASTER PERFUMER",
                            color = GoldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    // Content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    ) {
                        Text(
                            text = perfumer!!.name,
                            color = TextWhite,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 36.sp,
                            modifier = Modifier.padding(bottom = 24.dp)
                        )

                        if (!perfumer!!.bio.isNullOrEmpty()) {
                            GlassCard(
                                modifier = Modifier.animateContentSize()
                            ) {
                                val bio = perfumer!!.bio!!
                                Column {
                                    Text(
                                        text = bio,
                                        color = TextWhite.copy(alpha = 0.8f),
                                        fontSize = 15.sp,
                                        lineHeight = 24.sp,
                                        maxLines = if (isBioExpanded) Int.MAX_VALUE else 5,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (bio.length > 200) {
                                        Text(
                                            text = if (isBioExpanded) "Show Less" else "Read Full Story",
                                            color = GoldAccent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clickable { isBioExpanded = !isBioExpanded }
                                                .padding(top = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    SectionTitle(
                        title = "CREATIONS IN VAULT",
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                    )

                    if (perfumes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No perfumes found for this creator.", color = TextGray)
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 32.dp)
                        ) {
                            items(perfumes) { perfume ->
                                PerfumeCard(
                                    perfume = perfume,
                                    isFavorite = favoriteIds.contains(perfume.id),
                                    onToggleFavorite = { onToggleFavorite(perfume) },
                                    onClick = { onPerfumeClick(perfume) }
                                )
                            }
                        }
                    }
                    
                    // Extra padding at the bottom for better scroll experience
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}
