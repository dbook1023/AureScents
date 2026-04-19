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
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.rememberAsyncImagePainter
import com.example.aurescents.Perfume
import com.example.aurescents.Perfumer
import com.example.aurescents.R
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AddPerfumeScreen(navController: NavController) {
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var shortDesc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Designer") }
    
    // Perfumer Relation States
    var perfumers by remember { mutableStateOf<List<Perfumer>>(emptyList()) }
    var selectedPerfumer by remember { mutableStateOf<Perfumer?>(null) }
    
    var fullDesc by remember { mutableStateOf("") }
    
    // Scent Profile States
    var topNotes by remember { mutableStateOf(listOf("")) }
    var middleNotes by remember { mutableStateOf(listOf("")) }
    var baseNotes by remember { mutableStateOf(listOf("")) }
    var mainAccords by remember { mutableStateOf("") }
    
    // Performance States
    var longevity by remember { mutableStateOf("Moderate") }
    var sillage by remember { mutableStateOf("Moderate") }
    var gender by remember { mutableStateOf("Unisex") }
    var bestTimeToWear by remember { mutableStateOf("Daily") }
    
    // Custom Fields
    var customFields by remember { mutableStateOf(listOf<Pair<String, String>>()) }

    var showImageSourceDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        perfumers = Repository.getAllPerfumers()
    }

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
            title = { Text("Choose Bottle Photo", color = GoldAccent) },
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
            PerfumeDetailHeader(title = "Add to Encyclopedia", onBackClick = { navController.popBackStack() })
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
            Text("Perfume Image", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            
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
                        Text("Upload Bottle Photo", color = TextGray, fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Perfume Details", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            
            EncyclopediaField(label = "Perfume Name", value = name) { name = it }
            EncyclopediaField(label = "Brand", value = brand) { brand = it }
            EncyclopediaField(label = "Short Description", value = shortDesc) { shortDesc = it }
            
            EncyclopediaDropdown(
                label = "Category",
                options = listOf("Designer", "Niche"),
                selectedOption = category,
                onOptionSelected = { category = it }
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            Text("The Nose (Perfumer)", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            
            EncyclopediaDropdown(
                label = "Select Perfumer",
                options = perfumers.map { it.name } + "Unknown Nose",
                selectedOption = selectedPerfumer?.name ?: "Unknown Nose",
                onOptionSelected = { name ->
                    selectedPerfumer = perfumers.find { it.name == name }
                }
            )
            
            if (selectedPerfumer != null) {
                Text(
                    text = selectedPerfumer?.bio ?: "No bio available.",
                    color = TextGray,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Scent Profile", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            
            NoteSection("Top Notes", topNotes) { topNotes = it }
            NoteSection("Middle Notes", middleNotes) { middleNotes = it }
            NoteSection("Base Notes", baseNotes) { baseNotes = it }
            
            EncyclopediaField(label = "Main Accords (comma separated)", value = mainAccords) { mainAccords = it }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Performance & Characteristics", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            
            EncyclopediaDropdown(
                label = "Longevity",
                options = listOf("Very Weak", "Weak", "Moderate", "Long Lasting", "Eternal"),
                selectedOption = longevity,
                onOptionSelected = { longevity = it }
            )
            EncyclopediaDropdown(
                label = "Sillage",
                options = listOf("Intimate", "Moderate", "Strong", "Enormous"),
                selectedOption = sillage,
                onOptionSelected = { sillage = it }
            )
            EncyclopediaDropdown(
                label = "Gender",
                options = listOf("Male", "Female", "Unisex"),
                selectedOption = gender,
                onOptionSelected = { gender = it }
            )
            EncyclopediaDropdown(
                label = "Best to wear when",
                options = listOf("Daily", "Summer", "Winter", "Spring", "Autumn", "Night Out", "Formal"),
                selectedOption = bestTimeToWear,
                onOptionSelected = { bestTimeToWear = it }
            )

            // Add dynamic custom fields
            customFields.forEachIndexed { index, pair ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Box(modifier = Modifier.weight(1f)) {
                        EncyclopediaField(label = "Attribute Name", value = pair.first) { newValue ->
                            val newList = customFields.toMutableList()
                            newList[index] = newValue to pair.second
                            customFields = newList
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        EncyclopediaField(label = "Value", value = pair.second) { newValue ->
                            val newList = customFields.toMutableList()
                            newList[index] = pair.first to newValue
                            customFields = newList
                        }
                    }
                }
            }
            
            TextButton(
                onClick = { customFields = customFields + ("" to "") },
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = GoldAccent)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Custom Field", color = GoldAccent)
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Encyclopedia Entry", color = GoldAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            
            TextField(
                value = fullDesc,
                onValueChange = { fullDesc = it },
                modifier = Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp),
                placeholder = { Text("Write the full history and character of the scent...", color = TextGray) },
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

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    if (name.isEmpty() || brand.isEmpty()) {
                        Toast.makeText(context, "Please enter name and brand", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    
                    isLoading = true
                    scope.launch {
                        try {
                            var uploadedImageUrl: String? = null
                            if (imageUri != null) {
                                val file = uriToFile(context, imageUri!!)
                                val fileName = "perfume_${UUID.randomUUID()}.jpg"
                                val bucket = supabase.storage.from("perfume_images")
                                bucket.upload(fileName, file.readBytes())
                                uploadedImageUrl = bucket.publicUrl(fileName)
                            }

                            val perfume = Perfume(
                                id = UUID.randomUUID().toString(),
                                name = name,
                                brand = brand,
                                perfumerId = selectedPerfumer?.id,
                                perfumerName = selectedPerfumer?.name ?: "Unknown Nose",
                                perfumerBio = selectedPerfumer?.bio,
                                shortDescription = shortDesc,
                                imageUrl = uploadedImageUrl,
                                category = category,
                                fullDescription = fullDesc,
                                mainAccords = mainAccords.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                longevity = longevity,
                                sillage = sillage,
                                gender = gender,
                                bestTimeToWear = bestTimeToWear,
                                topNotes = topNotes.filter { it.isNotEmpty() },
                                middleNotes = middleNotes.filter { it.isNotEmpty() },
                                baseNotes = baseNotes.filter { it.isNotEmpty() }
                                // createdAt removed because the column is missing in Supabase
                            )

                            supabase.from("perfumes").insert(perfume)
                            Toast.makeText(context, "Perfume archived to vault!", Toast.LENGTH_SHORT).show()
                            navController.popBackStack()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Archive failed: ${e.message}", Toast.LENGTH_LONG).show()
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
                else Text("Archive to Vault", color = LuxuryBlue, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AddPerfumeScreenPreview() {
    AureScentsTheme {
        Surface {
            AddPerfumeScreen(navController = rememberNavController())
        }
    }
}
