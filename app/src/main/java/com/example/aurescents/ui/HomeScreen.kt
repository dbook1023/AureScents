package com.example.aurescents.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.aurescents.Perfume
import com.example.aurescents.R
import com.example.aurescents.Repository
import com.example.aurescents.UserProfile
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onPerfumeClick: (Perfume) -> Unit,
    onSearchClick: () -> Unit
) {
    var userProfile by remember { mutableStateOf<UserProfile?>(null) }
    var recommendedPerfumes by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    var allPerfumes by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    var favoriteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    
    // Personalized sections
    var accordPerfumes by remember { mutableStateOf<Map<String, List<Perfume>>>(emptyMap()) }
    var intensityPerfumes by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    var occasionPerfumes by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Expanded View State
    var expandedSectionTitle by remember { mutableStateOf<String?>(null) }
    var expandedPerfumes by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    
    var showExitDialog by remember { mutableStateOf(false) }

    fun loadData() {
        scope.launch {
            val user = supabase.auth.currentUserOrNull()
            if (user != null) {
                userProfile = Repository.getUserProfile(user.id)
                userProfile?.let { profile ->
                    recommendedPerfumes = Repository.getRecommendedPerfumes(profile)
                    
                    val firstAccord = profile.preferredAccords?.firstOrNull()
                    if (firstAccord != null) {
                        accordPerfumes = mapOf(firstAccord to Repository.getPerfumesByAccord(firstAccord))
                    }
                    
                    profile.preferredIntensity?.let {
                        intensityPerfumes = Repository.getPerfumesByIntensity(it)
                    }
                    
                    profile.preferredOccasion?.let {
                        occasionPerfumes = Repository.getPerfumesByOccasion(it)
                    }
                }
                favoriteIds = Repository.getFavorites(user.id).map { it.id }.toSet()
            }
            allPerfumes = Repository.getAllPerfumes()
            isLoading = false
        }
    }

    // Refresh data when screen becomes visible again
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                loadData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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

    // Handle back button
    BackHandler(enabled = true) {
        if (expandedSectionTitle != null) {
            expandedSectionTitle = null
            expandedPerfumes = emptyList()
        } else {
            showExitDialog = true
        }
    }

    // New Arrivals Section: Sorted strictly by createdAt descending (Latest first)
    val newArrivals = remember(allPerfumes) {
        allPerfumes
            .sortedWith(compareByDescending<Perfume> { it.createdAt ?: "" }.thenByDescending { it.id })
            .take(10)
    }

    GlassBackground {
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldAccent)
            }
        } else {
            if (expandedSectionTitle != null) {
                // Expanded Vertical View
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { 
                            expandedSectionTitle = null
                            expandedPerfumes = emptyList()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextWhite)
                        }
                        Text(
                            text = expandedSectionTitle!!,
                            color = TextWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(expandedPerfumes) { perfume ->
                            PerfumeCard(
                                perfume = perfume,
                                isFavorite = favoriteIds.contains(perfume.id),
                                onToggleFavorite = { onToggleFavorite(perfume) },
                                onClick = { onPerfumeClick(perfume) }
                            )
                        }
                    }
                }
            } else {
                // Dashboard View
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    HomeHeader(onSearchClick = onSearchClick)

                    HeroBanner()

                    Spacer(modifier = Modifier.height(24.dp))

                    // New Arrivals Section (Latest in the Vault)
                    if (newArrivals.isNotEmpty()) {
                        HomeSection(
                            title = "Latest in the Vault",
                            perfumes = newArrivals,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = onToggleFavorite,
                            onPerfumeClick = onPerfumeClick,
                            onSeeAllClick = { 
                                expandedSectionTitle = "Latest Arrivals"
                                expandedPerfumes = newArrivals
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Personalized Section: Preferred Accord
                    accordPerfumes.forEach { (accord, perfumes) ->
                        if (perfumes.isNotEmpty()) {
                            HomeSection(
                                title = "Because you like $accord",
                                perfumes = perfumes,
                                favoriteIds = favoriteIds,
                                onToggleFavorite = onToggleFavorite,
                                onPerfumeClick = { perfume -> onPerfumeClick(perfume) },
                                onSeeAllClick = { 
                                    expandedSectionTitle = "Because you like $accord"
                                    expandedPerfumes = perfumes
                                }
                            )
                        }
                    }

                    // Personalized Section: Intensity
                    if (intensityPerfumes.isNotEmpty() && userProfile?.preferredIntensity != null) {
                        HomeSection(
                            title = "Projection: ${userProfile?.preferredIntensity}",
                            perfumes = intensityPerfumes,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = { perfume -> onToggleFavorite(perfume) },
                            onPerfumeClick = onPerfumeClick,
                            onSeeAllClick = { 
                                expandedSectionTitle = "Projection: ${userProfile?.preferredIntensity}"
                                expandedPerfumes = intensityPerfumes
                            }
                        )
                    }

                    // Personalized Section: Occasion
                    if (occasionPerfumes.isNotEmpty() && userProfile?.preferredOccasion != null) {
                        HomeSection(
                            title = "Perfect for ${userProfile?.preferredOccasion}",
                            perfumes = occasionPerfumes,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = { perfume -> onToggleFavorite(perfume) },
                            onPerfumeClick = onPerfumeClick,
                            onSeeAllClick = { 
                                expandedSectionTitle = "Perfect for ${userProfile?.preferredOccasion}"
                                expandedPerfumes = occasionPerfumes
                            }
                        )
                    }

                    // Default Sections
                    if (recommendedPerfumes.isNotEmpty()) {
                        HomeSection(
                            title = "For Your Scent Profile",
                            perfumes = recommendedPerfumes,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = onToggleFavorite,
                            onPerfumeClick = onPerfumeClick,
                            onSeeAllClick = { 
                                expandedSectionTitle = "Recommended For You"
                                expandedPerfumes = recommendedPerfumes
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }

        if (showExitDialog) {
            AureDialog(
                title = "Exit Aure Scents?",
                body = "Are you sure you want to exit the vault?",
                confirmText = "Exit",
                onConfirm = {
                    // FIX: Use moveTaskToBack(true) to hide the app WITHOUT closing the activity.
                    // This preserves the session reliably.
                    (context as? Activity)?.moveTaskToBack(true)
                    showExitDialog = false
                },
                onDismiss = { showExitDialog = false }
            )
        }
    }
}

data class BannerItem(val title: String, val subtitle: String, val imageRes: Int)

@Composable
fun HeroBanner() {
    val banners = listOf(
        BannerItem("Master the Art of Scent", "Explore the world's most rare and exquisite fragrances.", R.drawable.banner1),
        BannerItem("Your Signature Identity", "Find the fragrance that speaks your soul's language.", R.drawable.banner2),
        BannerItem("Curated by Masters", "Discover creations from the world's leading perfumers.", R.drawable.banner3)
    )

    val pagerState = rememberPagerState(pageCount = { banners.size })
    val scope = rememberCoroutineScope()

    // Auto-scroll logic
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            val nextPage = (pagerState.currentPage + 1) % banners.size
            pagerState.animateScrollToPage(nextPage)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val banner = banners[page]
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = banner.imageRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                            )
                        )
                )
                
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    Surface(
                        color = GoldAccent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "FEATURED",
                            color = LuxuryBlue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = banner.title,
                        color = TextWhite,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = banner.subtitle,
                        color = TextWhite.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Pager Indicators
        Row(
            Modifier
                .height(50.dp)
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom
        ) {
            repeat(banners.size) { iteration ->
                val color = if (pagerState.currentPage == iteration) GoldAccent else Color.White.copy(alpha = 0.5f)
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(color)
                        .size(6.dp)
                )
            }
        }
    }
}

@Composable
fun HomeSection(
    title: String,
    perfumes: List<Perfume>,
    favoriteIds: Set<String>,
    onToggleFavorite: (Perfume) -> Unit,
    onPerfumeClick: (Perfume) -> Unit,
    onSeeAllClick: () -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = TextWhite,
                fontSize = 16.sp, // Adjusted font size
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onSeeAllClick, contentPadding = PaddingValues(0.dp)) {
                Text("See All", color = GoldAccent, fontSize = 13.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(14.dp))
            }
        }
        
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            items(perfumes.take(10)) { perfume ->
                PerfumeCard(
                    perfume = perfume,
                    isFavorite = favoriteIds.contains(perfume.id),
                    onToggleFavorite = { onToggleFavorite(perfume) },
                    onClick = { onPerfumeClick(perfume) }
                )
            }
        }
    }
}

@Composable
fun HomeHeader(onSearchClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Discover your signature scents",
                color = GoldAccent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Text(
                text = "Aure Scents",
                fontFamily = SerifFontFamily,
                color = TextWhite,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        
        IconButton(
            onClick = onSearchClick,
            modifier = Modifier
                .background(LuxuryBlueLight, MaterialTheme.shapes.medium)
                .size(48.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_search),
                contentDescription = "Search",
                tint = GoldAccent
            )
        }
    }
}
