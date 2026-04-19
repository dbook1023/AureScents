package com.example.aurescents.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aurescents.Perfume
import com.example.aurescents.R
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    initialQuery: String = "",
    onPerfumeClick: (Perfume) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf(initialQuery) }
    var allPerfumes by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    var favoriteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var recentlyViewed by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    
    // Use rememberSaveable so the choice persists during navigation/rotation
    var isGridView by rememberSaveable { mutableStateOf(true) }

    val scope = rememberCoroutineScope()
    
    // Filter states
    var showFilterSheet by remember { mutableStateOf(false) }
    val selectedAccords = remember { mutableStateListOf<String>() }
    val selectedIntensities = remember { mutableStateListOf<String>() }
    val selectedOccasions = remember { mutableStateListOf<String>() }

    val filterOptions = mapOf(
        "Families" to listOf("Floral", "Woody", "Fresh", "Oriental", "Citrus", "Spicy", "Leathery", "Sweet"),
        "Projection" to listOf("Intimate", "Moderate", "Strong", "Enormous", "Eternal"),
        "Occasion" to listOf("Daily", "Summer", "Winter", "Spring", "Autumn", "Night Out", "Formal")
    )

    fun loadRecentlyViewed() {
        val user = supabase.auth.currentUserOrNull()
        if (user != null) {
            scope.launch {
                recentlyViewed = Repository.getRecentlyViewed(user.id)
            }
        }
    }

    LaunchedEffect(Unit) {
        val user = supabase.auth.currentUserOrNull()
        if (user != null) {
            favoriteIds = Repository.getFavorites(user.id).map { it.id }.toSet()
            recentlyViewed = Repository.getRecentlyViewed(user.id)
        }
        allPerfumes = Repository.getAllPerfumes()
        isLoading = false
    }

    val filteredPerfumes = remember(searchQuery, allPerfumes, selectedAccords.size, selectedIntensities.size, selectedOccasions.size) {
        allPerfumes.filter { perfume ->
            val matchesQuery = if (searchQuery.isEmpty()) true else {
                perfume.name.contains(searchQuery, ignoreCase = true) ||
                perfume.brand.contains(searchQuery, ignoreCase = true) ||
                (perfume.perfumerName?.contains(searchQuery, ignoreCase = true) == true) ||
                (perfume.mainAccords?.any { it.contains(searchQuery, ignoreCase = true) } == true)
            }

            val matchesAccords = if (selectedAccords.isEmpty()) true else {
                perfume.mainAccords?.any { it in selectedAccords } == true
            }

            val matchesIntensity = if (selectedIntensities.isEmpty()) true else {
                selectedIntensities.any { it.equals(perfume.longevity, ignoreCase = true) || it.equals(perfume.sillage, ignoreCase = true) }
            }

            val matchesOccasion = if (selectedOccasions.isEmpty()) true else {
                selectedOccasions.any { it.equals(perfume.bestTimeToWear, ignoreCase = true) }
            }

            matchesQuery && matchesAccords && matchesIntensity && matchesOccasion
        }
    }

    val isFiltering = searchQuery.isNotEmpty() || selectedAccords.isNotEmpty() || selectedIntensities.isNotEmpty() || selectedOccasions.isNotEmpty()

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

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = LuxuryBlueLight,
            dragHandle = { BottomSheetDefaults.DragHandle(color = GoldAccent.copy(alpha = 0.5f)) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 48.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Filter Results", color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        selectedAccords.clear()
                        selectedIntensities.clear()
                        selectedOccasions.clear()
                    }) {
                        Text("Reset", color = GoldAccent)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                FilterSection("Scent Families", filterOptions["Families"]!!, selectedAccords)
                Spacer(modifier = Modifier.height(16.dp))
                FilterSection("Projection", filterOptions["Projection"]!!, selectedIntensities)
                Spacer(modifier = Modifier.height(16.dp))
                FilterSection("Occasion", filterOptions["Occasion"]!!, selectedOccasions)

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = { showFilterSheet = false },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    val count = filteredPerfumes.size
                    Text("Apply Filters ($count ${if (count == 1) "Result" else "Results"})", color = LuxuryBlue, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    GlassBackground {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Search Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 12.dp, start = 20.dp, end = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        placeholder = { Text("Search perfume, notes, or moods", color = TextGray) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_search),
                                contentDescription = null,
                                tint = TextGray,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (isFiltering) {
                                IconButton(onClick = { 
                                    searchQuery = "" 
                                    selectedAccords.clear()
                                    selectedIntensities.clear()
                                    selectedOccasions.clear()
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear All", tint = GoldAccent)
                                }
                            }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.White.copy(alpha = 0.05f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                            focusedIndicatorColor = GoldAccent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = GoldAccent,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    IconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier
                            .size(56.dp)
                            .background(
                                if (selectedAccords.isNotEmpty() || selectedIntensities.isNotEmpty() || selectedOccasions.isNotEmpty()) GoldAccent else Color.White.copy(alpha = 0.1f),
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filter",
                            tint = if (selectedAccords.isNotEmpty() || selectedIntensities.isNotEmpty() || selectedOccasions.isNotEmpty()) LuxuryBlue else GoldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            } else {
                // Header with Results Count and View Toggle
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isFiltering) {
                            Icon(Icons.Default.History, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Recently Viewed", color = TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Text(
                                text = "Results (${filteredPerfumes.size})",
                                color = TextWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isFiltering && recentlyViewed.isNotEmpty()) {
                            TextButton(onClick = {
                                val user = supabase.auth.currentUserOrNull()
                                if (user != null) {
                                    scope.launch {
                                        Repository.clearRecentlyViewed(user.id)
                                        loadRecentlyViewed()
                                    }
                                }
                            }) {
                                Text("Clear All", color = GoldAccent, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        
                        IconButton(onClick = { isGridView = !isGridView }) {
                            Icon(
                                imageVector = if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                contentDescription = "Toggle View",
                                tint = GoldAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                if (!isFiltering) {
                    // Recently Viewed Section
                    if (recentlyViewed.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No recently viewed perfumes", color = TextGray)
                        }
                    } else {
                        if (isGridView) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(recentlyViewed) { perfume ->
                                    Box {
                                        PerfumeCard(
                                            perfume = perfume,
                                            isFavorite = favoriteIds.contains(perfume.id),
                                            onToggleFavorite = { onToggleFavorite(perfume) },
                                            onClick = { onPerfumeClick(perfume) }
                                        )
                                        IconButton(
                                            onClick = {
                                                val user = supabase.auth.currentUserOrNull()
                                                if (user != null) {
                                                    scope.launch {
                                                        Repository.removeRecentlyViewed(user.id, perfume.id)
                                                        loadRecentlyViewed()
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                                .size(28.dp)
                                                .background(Color.Black.copy(alpha = 0.3f), CircleShape)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = GoldAccent, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp)
                            ) {
                                items(recentlyViewed) { perfume ->
                                    Box {
                                        SearchItem(
                                            perfume = perfume,
                                            favoriteIds = favoriteIds,
                                            onToggleFavorite = { onToggleFavorite(perfume) },
                                            onClick = { onPerfumeClick(perfume) }
                                        )
                                        IconButton(
                                            onClick = {
                                                val user = supabase.auth.currentUserOrNull()
                                                if (user != null) {
                                                    scope.launch {
                                                        Repository.removeRecentlyViewed(user.id, perfume.id)
                                                        loadRecentlyViewed()
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(24.dp)
                                                .background(Color.Black.copy(alpha = 0.3f), CircleShape)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = GoldAccent, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Filtered Results Section
                    if (isGridView) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(filteredPerfumes) { perfume ->
                                PerfumeCard(
                                    perfume = perfume,
                                    isFavorite = favoriteIds.contains(perfume.id),
                                    onToggleFavorite = { onToggleFavorite(perfume) },
                                    onClick = { onPerfumeClick(perfume) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp)
                        ) {
                            if (filteredPerfumes.isEmpty()) {
                                item {
                                    Box(modifier = Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                                        Text(text = "No matches found in the vault.", color = TextGray)
                                    }
                                }
                            } else {
                                items(filteredPerfumes) { perfume ->
                                    SearchItem(
                                        perfume = perfume,
                                        favoriteIds = favoriteIds,
                                        onToggleFavorite = { onToggleFavorite(perfume) },
                                        onClick = { onPerfumeClick(perfume) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSection(title: String, options: List<String>, selectedList: MutableList<String>) {
    Column {
        SectionTitle(title, modifier = Modifier.padding(bottom = 12.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = option in selectedList
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        if (isSelected) selectedList.remove(option) else selectedList.add(option)
                    },
                    label = { Text(option) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldAccent,
                        selectedLabelColor = LuxuryBlue,
                        selectedLeadingIconColor = LuxuryBlue,
                        containerColor = Color.White.copy(alpha = 0.05f),
                        labelColor = TextWhite
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = Color.White.copy(alpha = 0.1f),
                        selectedBorderColor = Color.Transparent
                    )
                )
            }
        }
    }
}

@Composable
fun SearchItem(
    perfume: Perfume,
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: () -> Unit = {},
    onClick: () -> Unit
) {
    val isFavorite = favoriteIds.contains(perfume.id)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            val painter = if (perfume.imageUrl != null) {
                coil.compose.rememberAsyncImagePainter(perfume.imageUrl)
            } else {
                painterResource(id = R.drawable.ic_logo)
            }
            androidx.compose.foundation.Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = perfume.name, color = TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(text = "${perfume.brand} • Perfumer: ${perfume.perfumerName ?: "Unknown"}", color = TextGray, fontSize = 12.sp)
            if (perfume.mainAccords?.isNotEmpty() == true) {
                Text(
                    text = perfume.mainAccords.joinToString(", "),
                    color = GoldAccent.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
        
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (isFavorite) Color.Red else GoldAccent.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
        
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = GoldAccent.copy(alpha = 0.3f),
            modifier = Modifier.size(20.dp)
        )
    }
}
