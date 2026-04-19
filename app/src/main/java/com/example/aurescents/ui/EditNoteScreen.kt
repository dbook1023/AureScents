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
import androidx.compose.material.icons.filled.Archive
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
import com.example.aurescents.PerfumeNote
import com.example.aurescents.R
import com.example.aurescents.Repository
import com.example.aurescents.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun EditNoteScreen(noteId: String, navController: NavController) {
    var note by remember { mutableStateOf<PerfumeNote?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var olfactoryCharacter by remember { mutableStateOf("Fresh") }
    var intensity by remember { mutableStateOf("Medium") }
    var season by remember { mutableStateOf("Daily") }
    var isArchived by remember { mutableStateOf(false) }
    
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var activeDialog by remember { mutableStateOf<DialogType?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val olfactoryOptions = listOf("Fresh", "Sweet", "Woody", "Floral", "Spicy", "Oriental", "Leathery", "Gourmand", "Synthetic", "Aquatic", "Green", "Citrus", "Animalic")

    LaunchedEffect(noteId) {
        note = Repository.getPerfumeNoteById(noteId)
        note?.let { n ->
            name = n.name
            description = n.description ?: ""
            olfactoryCharacter = n.olfactoryCharacter ?: "Fresh"
            intensity = n.intensity ?: "Medium"
            season = n.season ?: "Daily"
            isArchived = n.isArchived
        }
        isLoading = false
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) imageUri = uri
    }

    val onSaveConfirm = {
        isSaving = true
        activeDialog = null
        scope.launch {
            try {
                var finalImageUrl = note?.imageUrl
                if (imageUri != null) {
                    val file = uriToFile(context, imageUri!!)
                    finalImageUrl = Repository.uploadNoteImage(file)
                }

                val updatedNote = note!!.copy(
                    name = name,
                    description = description,
                    imageUrl = finalImageUrl,
                    olfactoryCharacter = olfactoryCharacter,
                    intensity = intensity,
                    season = season
                )

                Repository.updatePerfumeNote(updatedNote)
                activeDialog = DialogType.JOURNAL_SUCCESS
            } catch (e: Exception) {
            } finally {
                isSaving = false
            }
        }
        Unit
    }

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
                Text("Edit Note", color = TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = {
                        if (isNetworkAvailable(context)) {
                            activeDialog = DialogType.ARCHIVE
                        } else {
                            activeDialog = DialogType.OFFLINE
                        }
                    }) {
                        Icon(
                            imageVector = if (isArchived) Icons.Default.Restore else Icons.Default.Archive,
                            contentDescription = "Archive/Restore",
                            tint = GoldAccent
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Permanent", tint = Color.Red.copy(alpha = 0.7f))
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
                Text("Note Image", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .padding(vertical = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LuxuryBlueLight)
                        .clickable { galleryLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    val displayImage = imageUri ?: note?.imageUrl
                    if (displayImage != null) {
                        Image(
                            painter = rememberAsyncImagePainter(displayImage),
                            contentDescription = "Note Image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(painterResource(id = R.drawable.ic_camera), contentDescription = null, tint = GoldAccent, modifier = Modifier.size(48.dp))
                            Text("Change Photo", color = TextGray, fontSize = 14.sp)
                        }
                    }
                }

                EncyclopediaField(label = "Note Name", value = name, onValueChange = { name = it })
                
                Spacer(modifier = Modifier.height(16.dp))
                Text("Description", color = GoldAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                TextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth().height(120.dp).padding(top = 8.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = LuxuryBlueLight,
                        unfocusedContainerColor = LuxuryBlueLight,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedIndicatorColor = GoldAccent
                    ),
                    shape = RoundedCornerShape(8.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))
                EncyclopediaDropdown(
                    label = "Olfactory Character",
                    options = olfactoryOptions,
                    selectedOption = olfactoryCharacter,
                    onOptionSelected = { olfactoryCharacter = it }
                )
                EncyclopediaDropdown(
                    label = "Intensity",
                    options = listOf("Soft", "Subtle", "Medium", "Strong", "Overpowering"),
                    selectedOption = intensity,
                    onOptionSelected = { intensity = it }
                )
                EncyclopediaDropdown(
                    label = "Recommended Season",
                    options = listOf("Daily", "Spring", "Summer", "Autumn", "Winter"),
                    selectedOption = season,
                    onOptionSelected = { season = it }
                )

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        if (!isNetworkAvailable(context)) {
                            activeDialog = DialogType.OFFLINE
                            return@Button
                        }
                        if (name.isEmpty()) return@Button
                        activeDialog = DialogType.SAVE_CONFIRM
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    enabled = !isSaving
                ) {
                    if (isSaving) CircularProgressIndicator(color = LuxuryBlue, modifier = Modifier.size(24.dp))
                    else Text("Save Changes", color = LuxuryBlue, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }

    if (showDeleteDialog) {
        AureDialog(
            title = "Delete Note",
            body = "Are you sure you want to permanently delete this note? This action cannot be undone.",
            confirmText = "Delete Permanently",
            onConfirm = {
                showDeleteDialog = false
                scope.launch {
                    Repository.deletePerfumeNote(noteId)
                    navController.popBackStack()
                }
                Unit
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    activeDialog?.let { type ->
        when (type) {
            DialogType.SAVE_CONFIRM -> AureDialog(
                title = "Save Note Updates?",
                body = "Are you sure you want to save the updates to this note in the encyclopedia?",
                confirmText = "Save Changes",
                onConfirm = onSaveConfirm,
                onDismiss = { activeDialog = null }
            )
            DialogType.ARCHIVE -> AureDialog(
                title = "Archive Note",
                body = if (isArchived) "Restoring this note to the library? Continue?" else "Moving items to the archive will hide them from the encyclopedia. Continue?",
                confirmText = "Continue",
                onConfirm = {
                    activeDialog = null
                    scope.launch {
                        val newArchiveState = !isArchived
                        Repository.setNoteArchived(noteId, newArchiveState)
                        navController.popBackStack()
                    }
                    Unit
                },
                onDismiss = { activeDialog = null }
            )
            DialogType.JOURNAL_SUCCESS -> AureDialog(
                title = "Note Updated",
                body = "The scent profile for this note has been preserved.",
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
