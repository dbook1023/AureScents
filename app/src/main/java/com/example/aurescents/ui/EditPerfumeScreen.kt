package com.example.aurescents.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.aurescents.Perfume
import com.example.aurescents.Perfumer
import com.example.aurescents.R
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun EditPerfumeScreen(perfumeName: String, navController: NavController) {
    var perfume by remember { mutableStateOf<Perfume?>(null) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    
    // UI state for fields
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var shortDesc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Designer") }
    var fullDesc by remember { mutableStateOf("") }
    var mainAccords by remember { mutableStateOf("") }
    var longevity by remember { mutableStateOf("Moderate") }
    var sillage by remember { mutableStateOf("Moderate") }
    var gender by remember { mutableStateOf("Unisex") }
    var bestTimeToWear by remember { mutableStateOf("Daily") }
    
    // Notes list state
    var topNotes by remember { mutableStateOf(listOf("")) }
    var middleNotes by remember { mutableStateOf(listOf("")) }
    var baseNotes by remember { mutableStateOf(listOf("")) }
    
    var perfumers by remember { mutableStateOf<List<Perfumer>>(emptyList()) }
    var selectedPerfumer by remember { mutableStateOf<Perfumer?>(null) }
    
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isArchived by remember { mutableStateOf(false) }

    var activeDialog by remember { mutableStateOf<DialogType?>(null) }
    
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(perfumeName) {
        perfumers = Repository.getAllPerfumers(includeArchived = true)
        perfume = Repository.getPerfumeByName(perfumeName)
        perfume?.let { p ->
            name = p.name
            brand = p.brand
            shortDesc = p.shortDescription ?: ""
            category = p.category ?: "Designer"
            selectedPerfumer = perfumers.find { it.id == p.perfumerId || it.name == p.perfumerName }
            fullDesc = p.fullDescription ?: ""
            topNotes = if (p.topNotes.isNullOrEmpty()) listOf("") else p.topNotes
            middleNotes = if (p.middleNotes.isNullOrEmpty()) listOf("") else p.middleNotes
            baseNotes = if (p.baseNotes.isNullOrEmpty()) listOf("") else p.baseNotes
            mainAccords = p.mainAccords?.joinToString(", ") ?: ""
            longevity = p.longevity ?: "Moderate"
            sillage = p.sillage ?: "Moderate"
            gender = p.gender ?: "Unisex"
            bestTimeToWear = p.bestTimeToWear ?: "Daily"
            isArchived = p.isArchived
        }
        isLoading = false
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) imageUri = uri
    }

    EditPerfumeContent(
        navController = navController,
        name = name,
        onNameChange = { name = it },
        brand = brand,
        onBrandChange = { brand = it },
        shortDesc = shortDesc,
        onShortDescChange = { shortDesc = it },
        category = category,
        onCategoryChange = { category = it },
        perfumers = perfumers,
        selectedPerfumer = selectedPerfumer,
        onPerfumerSelected = { selectedPerfumer = it },
        topNotes = topNotes,
        onTopNotesChange = { topNotes = it },
        middleNotes = middleNotes,
        onMiddleNotesChange = { middleNotes = it },
        baseNotes = baseNotes,
        onBaseNotesChange = { baseNotes = it },
        mainAccords = mainAccords,
        onMainAccordsChange = { mainAccords = it },
        longevity = longevity,
        onLongevityChange = { longevity = it },
        sillage = sillage,
        onSillageChange = { sillage = it },
        gender = gender,
        onGenderChange = { gender = it },
        bestTimeToWear = bestTimeToWear,
        onBestTimeToWearChange = { bestTimeToWear = it },
        fullDesc = fullDesc,
        onFullDescChange = { fullDesc = it },
        imageUri = imageUri,
        perfumeImageUrl = perfume?.imageUrl,
        onImageClick = { galleryLauncher.launch("image/*") },
        isLoading = isLoading,
        isSaving = isSaving,
        isArchived = isArchived,
        onArchiveClick = {
            if (isNetworkAvailable(context)) {
                activeDialog = DialogType.ARCHIVE
            } else {
                activeDialog = DialogType.OFFLINE
            }
        },
        onDeleteClick = { showDeleteDialog = true },
        onUpdateClick = {
            if (!isNetworkAvailable(context)) {
                activeDialog = DialogType.OFFLINE
                return@EditPerfumeContent
            }
            isSaving = true
            scope.launch {
                try {
                    var finalImageUrl = perfume?.imageUrl
                    if (imageUri != null) {
                        val file = uriToFile(context, imageUri!!)
                        val fileName = "perfume_${UUID.randomUUID()}.jpg"
                        val bucket = supabase.storage.from("perfume_images")
                        bucket.upload(fileName, file.readBytes()) {
                            upsert = true
                        }
                        finalImageUrl = bucket.publicUrl(fileName)
                    }

                    val updatedPerfume = perfume!!.copy(
                        name = name,
                        brand = brand,
                        shortDescription = shortDesc,
                        fullDescription = fullDesc,
                        category = category,
                        perfumerId = selectedPerfumer?.id,
                        perfumerName = selectedPerfumer?.name ?: "Unknown Nose",
                        topNotes = topNotes.filter { it.isNotBlank() },
                        middleNotes = middleNotes.filter { it.isNotBlank() },
                        baseNotes = baseNotes.filter { it.isNotBlank() },
                        mainAccords = mainAccords.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        longevity = longevity,
                        sillage = sillage,
                        gender = gender,
                        bestTimeToWear = bestTimeToWear,
                        imageUrl = finalImageUrl
                    )

                    Repository.updatePerfume(updatedPerfume)
                    activeDialog = DialogType.JOURNAL_SUCCESS // Reusing success dialog
                } catch (e: Exception) {
                    // Handle error
                } finally {
                    isSaving = false
                }
            }
        }
    )

    if (showDeleteDialog) {
        AureDialog(
            title = "Delete Perfume",
            body = "Are you sure you want to permanently delete this perfume? This action cannot be undone.",
            confirmText = "Delete Permanently",
            onConfirm = {
                scope.launch {
                    perfume?.let { 
                        Repository.deletePerfume(it.id)
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    activeDialog?.let { type ->
        when (type) {
            DialogType.ARCHIVE -> AureDialog(
                title = "Archive Perfume",
                body = if (isArchived) "Moving this item back to your collection? Continue?" else "Moving items to the archive will hide them from your main collection. Continue?",
                confirmText = "Continue",
                onConfirm = {
                    activeDialog = null
                    scope.launch {
                        perfume?.let {
                            Repository.setPerfumeArchived(it.id, !isArchived)
                            isArchived = !isArchived
                            navController.popBackStack()
                        }
                    }
                },
                onDismiss = { activeDialog = null }
            )
            DialogType.JOURNAL_SUCCESS -> AureDialog(
                title = "Vault Updated",
                body = "Your scent details have been updated and preserved in the vault.",
                confirmText = "Close",
                cancelText = null,
                onConfirm = { 
                    activeDialog = null
                    navController.popBackStack()
                },
                onDismiss = { 
                    activeDialog = null
                    navController.popBackStack()
                }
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

@Composable
fun EditPerfumeContent(
    navController: NavController,
    name: String,
    onNameChange: (String) -> Unit,
    brand: String,
    onBrandChange: (String) -> Unit,
    shortDesc: String,
    onShortDescChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    perfumers: List<Perfumer>,
    selectedPerfumer: Perfumer?,
    onPerfumerSelected: (Perfumer?) -> Unit,
    topNotes: List<String>,
    onTopNotesChange: (List<String>) -> Unit,
    middleNotes: List<String>,
    onMiddleNotesChange: (List<String>) -> Unit,
    baseNotes: List<String>,
    onBaseNotesChange: (List<String>) -> Unit,
    mainAccords: String,
    onMainAccordsChange: (String) -> Unit,
    longevity: String,
    onLongevityChange: (String) -> Unit,
    sillage: String,
    onSillageChange: (String) -> Unit,
    gender: String,
    onGenderChange: (String) -> Unit,
    bestTimeToWear: String,
    onBestTimeToWearChange: (String) -> Unit,
    fullDesc: String,
    onFullDescChange: (String) -> Unit,
    imageUri: Uri?,
    perfumeImageUrl: String?,
    onImageClick: () -> Unit,
    isLoading: Boolean,
    isSaving: Boolean,
    isArchived: Boolean,
    onArchiveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onUpdateClick: () -> Unit
) {
    Scaffold(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextWhite)
                }
                Text("Edit Scent Details", color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = onArchiveClick) {
                        Icon(
                            imageVector = if (isArchived) Icons.Default.Restore else Icons.Default.Delete,
                            contentDescription = "Archive/Restore",
                            tint = if (isArchived) GoldAccent else Color.Gray
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Permanent", tint = Color.Red)
                    }
                }
            }
        },
        containerColor = LuxuryBlue
    ) { innerPadding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldAccent)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text("Perfume Image", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f) // Square image as requested
                        .padding(vertical = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LuxuryBlueLight)
                        .clickable { onImageClick() },
                    contentAlignment = Alignment.Center
                ) {
                    val displayImage = imageUri ?: perfumeImageUrl
                    if (displayImage != null) {
                        Image(
                            painter = rememberAsyncImagePainter(displayImage),
                            contentDescription = "Perfume Image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit // Fit requested
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(painterResource(id = R.drawable.ic_camera), contentDescription = null, tint = GoldAccent, modifier = Modifier.size(48.dp))
                            Text("Change Photo", color = TextGray, fontSize = 14.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                EncyclopediaField(label = "Perfume Name", value = name, onValueChange = onNameChange)
                EncyclopediaField(label = "Brand", value = brand, onValueChange = onBrandChange)
                EncyclopediaField(label = "Short Description", value = shortDesc, onValueChange = onShortDescChange)
                
                EncyclopediaDropdown(
                    label = "Category",
                    options = listOf("Designer", "Niche"),
                    selectedOption = category,
                    onOptionSelected = onCategoryChange
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                Text("The Nose (Perfumer)", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                EncyclopediaDropdown(
                    label = "Select Perfumer",
                    options = perfumers.map { it.name } + "Unknown Nose",
                    selectedOption = selectedPerfumer?.name ?: "Unknown Nose",
                    onOptionSelected = { name ->
                        onPerfumerSelected(perfumers.find { it.name == name })
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))
                Text("Scent Profile", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                NoteSection("Top Notes", topNotes, onNotesChanged = onTopNotesChange)
                NoteSection("Middle Notes", middleNotes, onNotesChanged = onMiddleNotesChange)
                NoteSection("Base Notes", baseNotes, onNotesChanged = onBaseNotesChange)
                EncyclopediaField(label = "Main Accords (comma separated)", value = mainAccords, onValueChange = onMainAccordsChange)

                Spacer(modifier = Modifier.height(24.dp))
                Text("Performance & Characteristics", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                
                EncyclopediaDropdown(
                    label = "Longevity",
                    options = listOf("Very Weak", "Weak", "Moderate", "Long Lasting", "Eternal"),
                    selectedOption = longevity,
                    onOptionSelected = onLongevityChange
                )
                EncyclopediaDropdown(
                    label = "Sillage",
                    options = listOf("Intimate", "Moderate", "Strong", "Enormous"),
                    selectedOption = sillage,
                    onOptionSelected = onSillageChange
                )
                EncyclopediaDropdown(
                    label = "Gender",
                    options = listOf("Male", "Female", "Unisex"),
                    selectedOption = gender,
                    onOptionSelected = onGenderChange
                )
                EncyclopediaDropdown(
                    label = "Best to wear when",
                    options = listOf("Daily", "Summer", "Winter", "Spring", "Autumn", "Night Out", "Formal"),
                    selectedOption = bestTimeToWear,
                    onOptionSelected = onBestTimeToWearChange
                )

                Spacer(modifier = Modifier.height(24.dp))
                Text("Full Description", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                TextField(
                    value = fullDesc,
                    onValueChange = onFullDescChange,
                    modifier = Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = LuxuryBlueLight,
                        unfocusedContainerColor = LuxuryBlueLight,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedIndicatorColor = GoldAccent
                    ),
                    shape = RoundedCornerShape(8.dp)
                )

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = onUpdateClick,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    enabled = !isSaving
                ) {
                    if (isSaving) CircularProgressIndicator(color = LuxuryBlue)
                    else Text("Update Vault Entry", color = LuxuryBlue, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}
