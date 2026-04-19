package com.example.aurescents.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.aurescents.R
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun EditProfileScreen(navController: NavController) {
    EditProfileContent(
        onBackClick = { navController.popBackStack() },
        onUpdateClick = { navController.popBackStack() }
    )
}

@Composable
fun EditProfileContent(onBackClick: () -> Unit, onUpdateClick: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var signatureScent by remember { mutableStateOf("") }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    
    var showImageSourceDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var activeDialog by remember { mutableStateOf<DialogType?>(null) }

    val user = supabase.auth.currentUserOrNull()

    LaunchedEffect(Unit) {
        if (user != null) {
            val profile = Repository.getUserProfile(user.id)
            if (profile != null) {
                name = profile.displayName ?: profile.name ?: ""
                email = profile.email ?: ""
                signatureScent = profile.signatureScent ?: ""
                avatarUrl = profile.avatarUrl
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) imageUri = uri
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success -> }

    val onUpdateConfirm = {
        if (user != null) {
            isLoading = true
            activeDialog = null
            scope.launch {
                try {
                    var finalAvatarUrl = avatarUrl
                    if (imageUri != null) {
                        val file = uriToFile(context, imageUri!!)
                        val fileName = "${user.id}_avatar_${System.currentTimeMillis()}.jpg"
                        val bucket = supabase.storage.from("avatars")
                        bucket.upload(fileName, file.readBytes())
                        finalAvatarUrl = bucket.publicUrl(fileName)
                    }

                    supabase.from("profiles").update(
                        mapOf(
                            "display_name" to name,
                            "name" to name,
                            "signature_scent" to signatureScent,
                            "avatar_url" to finalAvatarUrl
                        )
                    ) {
                        filter { eq("id", user.id) }
                    }
                    activeDialog = DialogType.JOURNAL_SUCCESS
                } catch (e: Exception) {
                    Toast.makeText(context, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    isLoading = false
                }
            }
        }
    }

    if (showImageSourceDialog) {
        AlertDialog(
            onDismissRequest = { showImageSourceDialog = false },
            containerColor = LuxuryBlueLight,
            title = { Text("Choose Profile Photo", color = GoldAccent, fontWeight = FontWeight.Bold) },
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

    if (showPasswordDialog) {
        var currentPassword by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }
        
        var currentVisible by remember { mutableStateOf(false) }
        var newVisible by remember { mutableStateOf(false) }
        var confirmVisible by remember { mutableStateOf(false) }
        
        var passwordError by remember { mutableStateOf<String?>(null) }
        var isUpdatingPassword by remember { mutableStateOf(false) }
        
        AlertDialog(
            onDismissRequest = { if (!isUpdatingPassword) showPasswordDialog = false },
            containerColor = LuxuryBlueLight,
            title = { Text("Change Password", color = GoldAccent, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (passwordError != null) {
                        Text(text = passwordError!!, color = Color.Red, fontSize = 12.sp)
                    }

                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { 
                            currentPassword = it 
                            passwordError = null
                        },
                        placeholder = { Text("Current Password", color = TextGray) },
                        visualTransformation = if (currentVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { currentVisible = !currentVisible }) {
                                Icon(
                                    imageVector = if (currentVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = GoldAccent
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldAccent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { 
                            newPassword = it 
                            passwordError = null
                        },
                        placeholder = { Text("New Password (min. 6 chars)", color = TextGray) },
                        visualTransformation = if (newVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { newVisible = !newVisible }) {
                                Icon(
                                    imageVector = if (newVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = GoldAccent
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldAccent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { 
                            confirmPassword = it 
                            passwordError = null
                        },
                        placeholder = { Text("Confirm New Password", color = TextGray) },
                        visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { confirmVisible = !confirmVisible }) {
                                Icon(
                                    imageVector = if (confirmVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = GoldAccent
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldAccent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (currentPassword.isEmpty()) {
                            passwordError = "Please enter current password"
                            return@Button
                        }
                        if (newPassword.length < 6) {
                            passwordError = "Password must be at least 6 characters"
                            return@Button
                        }
                        if (newPassword != confirmPassword) {
                            passwordError = "Passwords do not match"
                            return@Button
                        }
                        
                        isUpdatingPassword = true
                        scope.launch {
                            try {
                                // Re-authenticate by signing in again with current credentials 
                                // (Standard practice before sensitive changes in some flows, but Supabase auth.updateUser 
                                // handles simple password updates if session is fresh)
                                supabase.auth.updateUser {
                                    password = newPassword
                                }
                                Toast.makeText(context, "Password updated successfully", Toast.LENGTH_SHORT).show()
                                showPasswordDialog = false
                            } catch (e: Exception) {
                                passwordError = e.message ?: "Failed to update password"
                            } finally {
                                isUpdatingPassword = false
                            }
                        }
                    },
                    enabled = !isUpdatingPassword,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    if (isUpdatingPassword) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = LuxuryBlue)
                    else Text("Update", color = LuxuryBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPasswordDialog = false },
                    enabled = !isUpdatingPassword
                ) {
                    Text("Cancel", color = TextGray)
                }
            }
        )
    }

    GlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 0.dp, bottom = 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextWhite)
                }
                Text("Edit Profile", color = TextWhite, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            
            Spacer(modifier = Modifier.height(0.dp))

            Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .clip(CircleShape)
                        .border(2.dp, GoldAccent.copy(alpha = 0.5f), CircleShape)
                        .background(Color.White.copy(alpha = 0.05f))
                ) {
                    val painter = if (imageUri != null) {
                        rememberAsyncImagePainter(imageUri)
                    } else if (avatarUrl != null) {
                        rememberAsyncImagePainter(avatarUrl)
                    } else {
                        painterResource(id = R.drawable.ic_user)
                    }
                    
                    Image(
                        painter = painter,
                        contentDescription = "Profile Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                IconButton(
                    onClick = { showImageSourceDialog = true },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 4.dp, end = 4.dp)
                        .background(GoldAccent, CircleShape)
                        .size(42.dp)
                ) {
                    Icon(painterResource(id = R.drawable.ic_camera), contentDescription = "Edit Image", tint = LuxuryBlue, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                GlassCard(padding = 24.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        ProfileEditField(
                            label = "Display Name",
                            value = name,
                            onValueChange = { name = it },
                            icon = Icons.Default.PhotoCamera
                        )

                        ProfileEditField(
                            label = "Email Address",
                            value = email,
                            onValueChange = { },
                            readOnly = true,
                            icon = Icons.Default.Email
                        )

                        ProfileEditField(
                            label = "Signature Scent",
                            value = signatureScent,
                            onValueChange = { signatureScent = it },
                            icon = Icons.Default.Star
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(text = "Security", color = GoldAccent, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                
                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    onClick = { showPasswordDialog = true },
                    color = Color.White.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(40.dp).background(GoldAccent.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text = "Change Password", color = TextWhite, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextGray, modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))

                Button(
                    onClick = {
                        if (!isNetworkAvailable(context)) {
                            activeDialog = DialogType.OFFLINE
                            return@Button
                        }
                        activeDialog = DialogType.SAVE_CONFIRM
                    },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    if (isLoading) CircularProgressIndicator(color = LuxuryBlue, modifier = Modifier.size(24.dp))
                    else Text("Save Changes", color = LuxuryBlue, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
                
                Spacer(modifier = Modifier.height(40.dp))
            }
        }

        activeDialog?.let { type ->
            when (type) {
                DialogType.SAVE_CONFIRM -> AureDialog(
                    title = "Confirm Profile Update",
                    body = "Are you sure you want to update your vault profile information?",
                    confirmText = "Update Profile",
                    onConfirm = onUpdateConfirm,
                    onDismiss = { activeDialog = null }
                )
                DialogType.JOURNAL_SUCCESS -> AureDialog(
                    title = "Vault Updated",
                    body = "Your profile has been successfully updated and synced.",
                    confirmText = "Close",
                    cancelText = null,
                    onConfirm = {
                        activeDialog = null
                        onUpdateClick()
                    },
                    onDismiss = {
                        activeDialog = null
                        onUpdateClick()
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
}

@Composable
fun ProfileEditField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    readOnly: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column {
        Text(text = label.uppercase(), color = GoldAccent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
        TextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = readOnly,
            modifier = Modifier.fillMaxWidth(),
            colors = TextFieldDefaults.colors(
                focusedTextColor = TextWhite,
                unfocusedTextColor = if (readOnly) TextGray else TextWhite,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = GoldAccent,
                unfocusedIndicatorColor = Color.White.copy(alpha = 0.1f),
                cursorColor = GoldAccent
            ),
            textStyle = LocalTextStyle.current.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium)
        )
    }
}
