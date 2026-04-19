package com.example.aurescents.ui

import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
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
import java.util.UUID

@Composable
fun AddNoteScreen(navController: NavController) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var olfactoryCharacter by remember { mutableStateOf("Fresh") }
    var intensity by remember { mutableStateOf("Medium") }
    var season by remember { mutableStateOf("Daily") }

    var showImageSourceDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val olfactoryOptions = listOf("Fresh", "Sweet", "Woody", "Floral", "Spicy", "Oriental", "Leathery", "Gourmand", "Synthetic", "Aquatic", "Green", "Citrus", "Animalic")

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) imageUri = uri
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success -> }

    if (showImageSourceDialog) {
        AlertDialog(
            onDismissRequest = { showImageSourceDialog = false },
            containerColor = LuxuryBlueLight,
            title = { Text("Choose Note Photo", color = GoldAccent) },
            text = {
                Column {
                    ListItem(
                        headlineContent = { Text("Take Photo", color = TextWhite) },
                        leadingContent = { Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = GoldAccent) },
                        modifier = Modifier.clickable {
                            showImageSourceDialog = false
                            val uri = createTempPictureUri(context)
                            imageUri = uri
                            cameraLauncher.launch(uri)
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    ListItem(
                        headlineContent = { Text("Choose from Gallery", color = TextWhite) },
                        leadingContent = { Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = GoldAccent) },
                        modifier = Modifier.clickable {
                            showImageSourceDialog = false
                            galleryLauncher.launch("image/*")
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showImageSourceDialog = false }) {
                    Text("Cancel", color = GoldAccent)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            PerfumeDetailHeader(title = "Add Encyclopedia Note", onBackClick = { navController.popBackStack() })
        },
        containerColor = LuxuryBlue
    ) { innerPadding ->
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
                    .clickable { showImageSourceDialog = true },
                contentAlignment = Alignment.Center
            ) {
                if (imageUri != null) {
                    Image(
                        painter = rememberAsyncImagePainter(imageUri),
                        contentDescription = "Selected Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_camera),
                            contentDescription = "Add Image",
                            tint = GoldAccent,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Upload Ingredient Photo", color = TextGray, fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Note Details", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            
            EncyclopediaField(label = "Note Name (e.g., Bergamot)", value = name) { name = it }
            
            TextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier.fillMaxWidth().height(120.dp).padding(top = 12.dp),
                placeholder = { Text("Describe the scent characteristics...", color = TextGray) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = LuxuryBlueLight,
                    unfocusedContainerColor = LuxuryBlueLight,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    focusedIndicatorColor = GoldAccent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))
            Text("Scent Profile", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            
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
                label = "Best Season",
                options = listOf("Daily", "Spring", "Summer", "Autumn", "Winter"),
                selectedOption = season,
                onOptionSelected = { season = it }
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    if (name.isEmpty()) {
                        Toast.makeText(context, "Please enter a name", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    
                    isLoading = true
                    scope.launch {
                        try {
                            var uploadedImageUrl: String? = null
                            if (imageUri != null) {
                                val file = uriToFile(context, imageUri!!)
                                uploadedImageUrl = Repository.uploadNoteImage(file)
                            }

                            val note = PerfumeNote(
                                id = UUID.randomUUID().toString(),
                                name = name,
                                description = description,
                                imageUrl = uploadedImageUrl,
                                olfactoryCharacter = olfactoryCharacter,
                                intensity = intensity,
                                season = season
                            )

                            Repository.addPerfumeNote(note)
                            Toast.makeText(context, "$name added to Encyclopedia!", Toast.LENGTH_SHORT).show()
                            navController.popBackStack()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Failed to add note: ${e.message}", Toast.LENGTH_LONG).show()
                        } finally {
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) CircularProgressIndicator(color = LuxuryBlue, modifier = Modifier.size(24.dp))
                else Text("Save to Encyclopedia", color = LuxuryBlue, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
