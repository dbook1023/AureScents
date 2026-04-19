package com.example.aurescents.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.example.aurescents.Perfume
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun RecentlyViewedScreen(
    navController: NavController,
    onPerfumeClick: (Perfume) -> Unit
) {
    var recentlyViewedPerfumes by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    var favoriteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    fun loadData() {
        val user = supabase.auth.currentUserOrNull()
        if (user != null) {
            scope.launch {
                recentlyViewedPerfumes = Repository.getRecentlyViewed(user.id)
                favoriteIds = Repository.getFavorites(user.id).map { it.id }.toSet()
                isLoading = false
            }
        } else {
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LuxuryBlue)
            .statusBarsPadding()
    ) {
        com.example.aurescents.ui.PerfumeDetailHeader(
            title = "Recently Viewed",
            onBackClick = { navController.popBackStack() }
        )

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldAccent)
            }
        } else if (recentlyViewedPerfumes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No recently viewed perfumes yet.",
                    color = TextGray,
                    fontSize = 16.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(recentlyViewedPerfumes) { perfume ->
                    val isFavorite = favoriteIds.contains(perfume.id)
                    PerfumeCard(
                        perfume = perfume,
                        isFavorite = isFavorite,
                        onToggleFavorite = {
                            scope.launch {
                                val user = supabase.auth.currentUserOrNull() ?: return@launch
                                Repository.toggleFavorite(user.id, perfume.id)
                                favoriteIds = Repository.getFavorites(user.id).map { it.id }.toSet()
                            }
                        },
                        onClick = { onPerfumeClick(perfume) }
                    )
                }
            }
        }
    }
}
