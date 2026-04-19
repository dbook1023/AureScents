package com.example.aurescents.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.aurescents.R
import com.example.aurescents.ui.theme.*

sealed class Screen(val route: String, val title: String, val icon: Int) {
    object Home : Screen("home", "Home", R.drawable.ic_home)
    object Search : Screen("search?query={query}", "Search", R.drawable.ic_search) {
        fun createRoute(query: String = "") = "search?query=$query"
    }
    object Favorites : Screen("favorites", "Favorites", R.drawable.ic_like)
    object Notes : Screen("notes?selected={noteName}", "Notes", R.drawable.ic_note) {
        fun createRoute(noteName: String = "") = "notes?selected=$noteName"
    }
    object Profile : Screen("profile", "Profile", R.drawable.ic_user)
    object EditProfile : Screen("edit_profile", "Edit Profile", 0)
    object RecentlyViewed : Screen("recently_viewed", "Recently Viewed", 0)
    object Journal : Screen("journal", "Journal", 0)
    object PerfumeDetail : Screen("perfume_detail/{name}", "Detail", 0)
    object EditPerfume : Screen("edit_perfume/{name}", "Edit Perfume", 0) {
        fun createRoute(name: String) = "edit_perfume/$name"
    }
    object AddPerfume : Screen("add_perfume", "Add Perfume", 0)
    object AddNote : Screen("add_note", "Add Note", 0)
    object EditNote : Screen("edit_note/{id}", "Edit Note", 0) {
        fun createRoute(id: String) = "edit_note/$id"
    }
    object Personalization : Screen("personalization", "Personalization", 0)
    object Perfumers : Screen("perfumers", "Perfumers", 0)
    object PerfumerDetail : Screen("perfumer_detail/{id}", "Perfumer Detail", 0)
    object Archive : Screen("archive", "Archive", 0)
}

@Composable
fun MainContainer(
    onLogout: () -> Unit,
    windowWidthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val navController = rememberNavController()
    val items = listOf(
        Screen.Home,
        Screen.Search,
        Screen.Favorites,
        Screen.Notes,
        Screen.Profile
    )

    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            
            // Show bottom bar for top-level screens AND their sub-screens that we want to keep it for
            // In this app, we show it on major tabs.
            val showBottomBar = items.any { screen -> 
                val routeBase = screen.route.substringBefore("?")
                currentDestination?.route?.startsWith(routeBase) == true 
            }

            if (showBottomBar) {
                NavigationBar(
                    containerColor = LuxuryBlue,
                    tonalElevation = 8.dp,
                ) {
                    items.forEach { screen ->
                        val routeBase = screen.route.substringBefore("?")
                        val selected = currentDestination?.hierarchy?.any { it.route?.startsWith(routeBase) == true } == true
                        NavigationBarItem(
                            icon = { 
                                Icon(
                                    painterResource(id = screen.icon), 
                                    contentDescription = null, 
                                    modifier = Modifier.size(24.dp)
                                ) 
                            },
                            label = { 
                                Text(
                                    text = screen.title, 
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ) 
                            },
                            selected = selected,
                            onClick = {
                                val destinationRoute = when (screen) {
                                    Screen.Search -> Screen.Search.createRoute()
                                    Screen.Notes -> Screen.Notes.createRoute()
                                    else -> screen.route
                                }
                                
                                // Fix: If already selected, pop to root of this tab
                                if (selected) {
                                    navController.popBackStack(routeBase, inclusive = false)
                                } else {
                                    navController.navigate(destinationRoute) {
                                        // Pop up to the start destination of the graph to
                                        // avoid building up a large stack of destinations
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        // We avoid restoreState for Home to ensure it always goes to the dashboard
                                        // unless it's a specific behavior the user wants. 
                                        // But for now, let's keep it consistent.
                                        restoreState = true
                                    }
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = GoldAccent,
                                selectedTextColor = GoldAccent,
                                unselectedIconColor = NavInactive,
                                unselectedTextColor = NavInactive,
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(navController, startDestination = Screen.Home.route, modifier = Modifier.padding(innerPadding)) {
            composable(Screen.Home.route) { 
                HomeScreen(
                    onPerfumeClick = { perfume ->
                        navController.navigate("perfume_detail/${perfume.name}")
                    },
                    onSearchClick = { navController.navigate(Screen.Search.createRoute()) }
                ) 
            }
            composable(
                Screen.Search.route,
                arguments = listOf(navArgument("query") { defaultValue = ""; type = NavType.StringType })
            ) { backStackEntry ->
                val query = backStackEntry.arguments?.getString("query") ?: ""
                SearchScreen(
                    initialQuery = query,
                    onPerfumeClick = { perfume ->
                        navController.navigate("perfume_detail/${perfume.name}")
                    }
                ) 
            }
            composable(Screen.Favorites.route) { 
                FavoritesScreen(onPerfumeClick = { perfume ->
                    navController.navigate("perfume_detail/${perfume.name}")
                }) 
            }
            composable(
                Screen.Notes.route,
                arguments = listOf(navArgument("noteName") { defaultValue = ""; type = NavType.StringType })
            ) { backStackEntry ->
                val noteName = backStackEntry.arguments?.getString("noteName") ?: ""
                NotesScreen(
                    initialNoteName = noteName,
                    onPerfumeClick = { perfume ->
                        navController.navigate("perfume_detail/${perfume.name}")
                    },
                    onEditNoteClick = { noteId ->
                        navController.navigate(Screen.EditNote.createRoute(noteId))
                    }
                ) 
            }
            composable(Screen.Profile.route) { 
                ProfileScreen(
                    onLogout = onLogout,
                    onEditProfileClick = { navController.navigate(Screen.EditProfile.route) },
                    onFavoritesClick = { navController.navigate(Screen.Favorites.route) },
                    onRecentlyViewedClick = { navController.navigate(Screen.RecentlyViewed.route) },
                    onJournalClick = { navController.navigate(Screen.Journal.route) },
                    onAddPerfumeClick = { navController.navigate(Screen.AddPerfume.route) },
                    onAddNoteClick = { navController.navigate(Screen.AddNote.route) },
                    onManagePerfumersClick = { navController.navigate(Screen.Perfumers.route) },
                    onPersonalizationClick = { 
                        navController.navigate(Screen.Personalization.route)
                    },
                    onPerfumeClick = { perfume ->
                        navController.navigate("perfume_detail/${perfume.name}")
                    },
                    onArchiveClick = { navController.navigate(Screen.Archive.route) }
                ) 
            }
            composable(Screen.EditProfile.route) {
                EditProfileScreen(navController = navController)
            }
            recentlyViewedGraph(navController)
            composable(Screen.Journal.route) {
                JournalScreen(onBackClick = { navController.popBackStack() })
            }
            composable(Screen.AddPerfume.route) {
                AddPerfumeScreen(navController = navController)
            }
            composable(Screen.AddNote.route) {
                AddNoteScreen(navController = navController)
            }
            composable(
                Screen.EditNote.route,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id") ?: ""
                EditNoteScreen(noteId = id, navController = navController)
            }
            composable(Screen.Personalization.route) {
                PersonalizationScreen(
                    onComplete = { navController.popBackStack() },
                    onSkip = { navController.popBackStack() }
                )
            }
            composable(Screen.PerfumeDetail.route) { backStackEntry ->
                val name = backStackEntry.arguments?.getString("name") ?: ""
                PerfumeDetailScreen(
                    perfumeName = name, 
                    onBackClick = { navController.popBackStack() },
                    onEditClick = { perfumeName ->
                        navController.navigate(Screen.EditPerfume.createRoute(perfumeName))
                    },
                    onPerfumerClick = { perfumerId ->
                        navController.navigate("perfumer_detail/$perfumerId")
                    },
                    onNoteClick = { noteName ->
                        navController.navigate(Screen.Notes.createRoute(noteName))
                    }
                )
            }
            composable(
                Screen.EditPerfume.route,
                arguments = listOf(navArgument("name") { type = NavType.StringType })
            ) { backStackEntry ->
                val name = backStackEntry.arguments?.getString("name") ?: ""
                EditPerfumeScreen(perfumeName = name, navController = navController)
            }
            composable(Screen.Perfumers.route) {
                PerfumersScreen(onBackClick = { navController.popBackStack() })
            }
            composable(Screen.PerfumerDetail.route) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id") ?: ""
                PerfumerDetailScreen(
                    perfumerId = id,
                    onBackClick = { navController.popBackStack() },
                    onPerfumeClick = { perfume ->
                        navController.navigate("perfume_detail/${perfume.name}")
                    }
                )
            }
            composable(Screen.Archive.route) {
                ArchiveScreen(
                    onBackClick = { navController.popBackStack() },
                    onPerfumeClick = { perfume ->
                        navController.navigate("perfume_detail/${perfume.name}")
                    },
                    onNoteClick = { noteName ->
                        navController.navigate(Screen.Notes.createRoute(noteName))
                    }
                )
            }
        }
    }
}

fun NavGraphBuilder.recentlyViewedGraph(navController: NavController) {
    composable(Screen.RecentlyViewed.route) {
        RecentlyViewedScreen(
            navController = navController,
            onPerfumeClick = { perfume ->
                navController.navigate("perfume_detail/${perfume.name}")
            }
        )
    }
}
