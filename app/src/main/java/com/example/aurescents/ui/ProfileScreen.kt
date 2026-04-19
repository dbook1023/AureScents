package com.example.aurescents.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.rememberAsyncImagePainter
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.aurescents.Perfume
import com.example.aurescents.R
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    onEditProfileClick: () -> Unit = {},
    onAddPerfumeClick: () -> Unit = {},
    onAddNoteClick: () -> Unit = {},
    onManagePerfumersClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onRecentlyViewedClick: () -> Unit = {},
    onJournalClick: () -> Unit = {},
    onPersonalizationClick: () -> Unit = {},
    onPerfumeClick: (Perfume) -> Unit = {},
    onArchiveClick: () -> Unit = {}
) {
    var userProfile by remember { mutableStateOf<com.example.aurescents.UserProfile?>(null) }
    var userMetadataName by remember { mutableStateOf("") }
    var favoritesCount by remember { mutableIntStateOf(0) }
    var journalCount by remember { mutableIntStateOf(0) }
    var viewedCount by remember { mutableIntStateOf(0) }
    var showAddJournalDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    
    var activeDialog by remember { mutableStateOf<DialogType?>(null) }
    
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Observe lifecycle to refresh data when screen becomes visible
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(refreshTrigger) {
        val user = supabase.auth.currentUserOrNull() ?: return@LaunchedEffect
        val freshProfile = Repository.getUserProfile(user.id)
        if (freshProfile != null) {
            userProfile = freshProfile
        }
        userMetadataName = user.userMetadata?.get("full_name")?.toString() ?: ""
        favoritesCount = Repository.getFavorites(user.id).size
        journalCount = Repository.getJournalEntries(user.id).size
        viewedCount = Repository.getRecentlyViewed(user.id).size
    }

    if (showAddJournalDialog) {
        AddJournalDialog(
            onDismiss = { showAddJournalDialog = false },
            onSave = { title: String, content: String, uri: Uri? ->
                if (!isNetworkAvailable(context)) {
                    activeDialog = DialogType.OFFLINE
                    return@AddJournalDialog
                }
                scope.launch {
                    val user = supabase.auth.currentUserOrNull() ?: return@launch
                    var publicUrl: String? = null
                    if (uri != null) {
                        val file = uriToFile(context, uri)
                        publicUrl = Repository.uploadJournalImage(file, user.id)
                    }
                    Repository.addJournalEntry(user.id, title, content, publicUrl)
                    showAddJournalDialog = false
                    activeDialog = DialogType.JOURNAL_SUCCESS
                    refreshTrigger++
                }
            }
        )
    }

    GlassBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                ProfileHeader(
                    userProfile = userProfile,
                    metadataName = userMetadataName,
                    refreshTrigger = refreshTrigger,
                    onSettingsClick = { showMenu = true } 
                )
                
                // Gear Menu Options
                Box(modifier = Modifier.fillMaxWidth().wrapContentSize(Alignment.TopEnd).padding(end = 20.dp)) {
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(LuxuryBlueLight)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add Perfume to Vault", color = TextWhite) },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = GoldAccent) },
                            onClick = {
                                showMenu = false
                                if (isNetworkAvailable(context)) onAddPerfumeClick() else activeDialog = DialogType.OFFLINE
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add Note to Library", color = TextWhite) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null, tint = GoldAccent) },
                            onClick = {
                                showMenu = false
                                if (isNetworkAvailable(context)) onAddNoteClick() else activeDialog = DialogType.OFFLINE
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Manage Perfumers", color = TextWhite) },
                            leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null, tint = GoldAccent) },
                            onClick = {
                                showMenu = false
                                onManagePerfumersClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add Journal Entry", color = TextWhite) },
                            leadingIcon = { Icon(painterResource(id = R.drawable.ic_camera), contentDescription = null, tint = GoldAccent) },
                            onClick = {
                                showMenu = false
                                if (isNetworkAvailable(context)) showAddJournalDialog = true else activeDialog = DialogType.OFFLINE
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Archive", color = TextWhite) },
                            leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null, tint = GoldAccent) },
                            onClick = {
                                showMenu = false
                                activeDialog = DialogType.ARCHIVE
                            }
                        )
                    }
                }
            }
            
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatItem(value = favoritesCount.toString(), label = "Saved", modifier = Modifier.weight(1f).clickable { onFavoritesClick() })
                    StatItem(value = journalCount.toString(), label = "Journal", modifier = Modifier.weight(1f).clickable { onJournalClick() })
                    StatItem(value = viewedCount.toString(), label = "Viewed", modifier = Modifier.weight(1f).clickable { onRecentlyViewedClick() })
                }
            }
            
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = "Preferences",
                        color = GoldAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 24.dp, bottom = 16.dp)
                    )

                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPersonalizationClick() }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "Scent Personalization", color = TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(text = "Update your fragrance profile", color = TextGray, fontSize = 12.sp)
                            }
                            Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = GoldAccent)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                if (isNetworkAvailable(context)) onEditProfileClick() else activeDialog = DialogType.OFFLINE
                            }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "Account Information", color = TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(text = "Update your display name and security", color = TextGray, fontSize = 12.sp)
                            }
                            Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = GoldAccent)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onManagePerfumersClick() }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "Encyclopedia Perfumers", color = TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(text = "Manage the masters of the craft", color = TextGray, fontSize = 12.sp)
                            }
                            Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = GoldAccent)
                        }
                    }
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(48.dp))
                LogoutButton { activeDialog = DialogType.LOGOUT }
                Spacer(modifier = Modifier.height(120.dp))
            }
        }

        // Dialog handling
        activeDialog?.let { type ->
            when (type) {
                DialogType.LOGOUT -> AureDialog(
                    title = "Sign Out",
                    body = "Are you sure you want to sign out of your scent profile?",
                    confirmText = "Sign Out",
                    onConfirm = {
                        activeDialog = null
                        onLogout()
                    },
                    onDismiss = { activeDialog = null }
                )
                DialogType.ARCHIVE -> AureDialog(
                    title = "Archive Collection",
                    body = "Moving items to the archive will hide them from your main collection. Continue?",
                    confirmText = "Continue",
                    onConfirm = {
                        activeDialog = null
                        onArchiveClick()
                    },
                    onDismiss = { activeDialog = null }
                )
                DialogType.JOURNAL_SUCCESS -> AureDialog(
                    title = "Memory Captured",
                    body = "Entry Captured. Your scent memory has been preserved.",
                    confirmText = "Close",
                    cancelText = null,
                    onConfirm = { activeDialog = null },
                    onDismiss = { activeDialog = null }
                )
                DialogType.OFFLINE -> AureDialog(
                    title = "Offline Mode",
                    body = "This feature requires an active connection to sync with the Aure Vault.",
                    confirmText = "Understood",
                    cancelText = null,
                    onConfirm = { activeDialog = null },
                    onDismiss = { activeDialog = null }
                )
                else -> {}
            }
        }
    }
}

@Composable
fun AddJournalDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Uri?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { imageUri = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LuxuryBlueLight,
        title = { Text("Add Journal Entry", color = GoldAccent, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Entry Title", color = TextGray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = GoldAccent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("How does it smell? (Memories, impressions...)", color = TextGray) },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedBorderColor = GoldAccent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                    )
                )
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable { launcher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (imageUri != null) {
                        Image(painter = rememberAsyncImagePainter(imageUri), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .background(GoldAccent, CircleShape)
                                .size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = LuxuryBlue, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Add Photo", color = TextGray, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content, imageUri) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
            ) {
                Text("Save to Journal", color = LuxuryBlue, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextGray)
            }
        }
    )
}

@Composable
fun ProfileHeader(
    userProfile: com.example.aurescents.UserProfile?, 
    metadataName: String,
    refreshTrigger: Int,
    onSettingsClick: () -> Unit
) {
    val context = LocalContext.current
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp) // Reduced height
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(GoldAccent.copy(alpha = 0.1f), Color.Transparent)
                )
            )
    ) {
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp) // Reduced padding
                .size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Menu",
                tint = TextWhite,
                modifier = Modifier.size(24.dp)
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(100.dp), // Reduced size
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.1f),
                border = androidx.compose.foundation.BorderStroke(2.dp, GoldAccent)
            ) {
                if (userProfile?.avatarUrl != null) {
                    Image(
                        painter = rememberAsyncImagePainter(
                            model = ImageRequest.Builder(context)
                                .data("${userProfile.avatarUrl}?t=${refreshTrigger}")
                                .diskCachePolicy(CachePolicy.DISABLED)
                                .memoryCachePolicy(CachePolicy.DISABLED)
                                .build()
                        ),
                        contentDescription = "Profile Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.ic_user),
                        contentDescription = "Profile Image",
                        modifier = Modifier.padding(20.dp).fillMaxSize(),
                        colorFilter = ColorFilter.tint(GoldAccent)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = userProfile?.displayName ?: userProfile?.name ?: if (metadataName.isNotEmpty()) metadataName else "Scent Curator",
                color = TextWhite,
                fontSize = 22.sp, // Reduced font size
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = userProfile?.email ?: "",
                color = TextGray,
                fontSize = 13.sp
            )
            
            val signatureScent = userProfile?.signatureScent
            if (!signatureScent.isNullOrEmpty()) {
                Text(
                    text = "Signature Scent: $signatureScent",
                    color = GoldAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
