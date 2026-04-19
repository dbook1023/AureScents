package com.example.aurescents.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.aurescents.JournalEntry
import com.example.aurescents.Repository
import com.example.aurescents.supabase
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun JournalScreen(
    onBackClick: () -> Unit
) {
    var entries by remember { mutableStateOf<List<JournalEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    
    var activeDialog by remember { mutableStateOf<DialogType?>(null) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(refreshTrigger) {
        val user = supabase.auth.currentUserOrNull()
        if (user != null) {
            entries = Repository.getJournalEntries(user.id)
        }
        isLoading = false
    }

    if (editingEntry != null) {
        EditJournalDialog(
            entry = editingEntry!!,
            onDismiss = { editingEntry = null },
            onSave = { title, content, uri ->
                if (!isNetworkAvailable(context)) {
                    activeDialog = DialogType.OFFLINE
                    return@EditJournalDialog
                }
                pendingAction = {
                    scope.launch {
                        try {
                            val user = supabase.auth.currentUserOrNull() ?: return@launch
                            var publicUrl = editingEntry?.imageUrl
                            if (uri != null) {
                                val file = uriToFile(context, uri)
                                publicUrl = Repository.uploadJournalImage(file, user.id)
                            }
                            
                            val updated = editingEntry!!.copy(title = title, content = content, imageUrl = publicUrl)
                            Repository.updateJournalEntry(updated)
                            editingEntry = null
                            activeDialog = DialogType.JOURNAL_SUCCESS
                            refreshTrigger++
                        } catch (e: Exception) {
                        }
                    }
                }
                activeDialog = DialogType.SAVE_CONFIRM
            },
            onDelete = {
                pendingAction = {
                    scope.launch {
                        try {
                            Repository.deleteJournalEntry(editingEntry!!.id!!)
                            editingEntry = null
                            refreshTrigger++
                        } catch (e: Exception) {}
                    }
                }
                activeDialog = DialogType.DELETE_CONFIRM
            },
            onArchive = {
                pendingAction = {
                    scope.launch {
                        try {
                            Repository.setJournalEntryArchived(editingEntry!!.id!!, true)
                            editingEntry = null
                            refreshTrigger++
                        } catch (e: Exception) {}
                    }
                }
                activeDialog = DialogType.ARCHIVE
            }
        )
    }

    GlassBackground {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            PerfumeDetailHeader(
                title = "My Scent Journal",
                onBackClick = onBackClick
            )

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            } else if (entries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Your journal is empty.\nStart recording your scent memories!", 
                        color = TextGray, 
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(entries) { entry ->
                        JournalEntryCard(
                            entry = entry,
                            onEditClick = { editingEntry = entry }
                        )
                    }
                }
            }
        }

        activeDialog?.let { type ->
            when (type) {
                DialogType.SAVE_CONFIRM -> AureDialog(
                    title = "Update Entry?",
                    body = "Are you sure you want to save the changes to this scent memory?",
                    confirmText = "Update",
                    onConfirm = {
                        activeDialog = null
                        pendingAction?.invoke()
                    },
                    onDismiss = { activeDialog = null }
                )
                DialogType.DELETE_CONFIRM -> AureDialog(
                    title = "Delete Entry?",
                    body = "Are you sure you want to permanently delete this memory? This cannot be undone.",
                    confirmText = "Delete",
                    onConfirm = {
                        activeDialog = null
                        pendingAction?.invoke()
                    },
                    onDismiss = { activeDialog = null }
                )
                DialogType.ARCHIVE -> AureDialog(
                    title = "Archive Entry?",
                    body = "Moving this memory to the archive will hide it from your journal. Continue?",
                    confirmText = "Archive",
                    onConfirm = {
                        activeDialog = null
                        pendingAction?.invoke()
                    },
                    onDismiss = { activeDialog = null }
                )
                DialogType.JOURNAL_SUCCESS -> AureDialog(
                    title = "Memory Preserved",
                    body = "Your scent journal has been successfully updated in the Aure vault.",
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
fun JournalEntryCard(entry: JournalEntry, onEditClick: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        color = GoldAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    
                    if (entry.createdAt != null) {
                        Text(
                            text = entry.createdAt.substringBefore("T"),
                            color = TextGray,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
                IconButton(onClick = onEditClick) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = GoldAccent.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                }
            }
            
            if (entry.imageUrl != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Image(
                    painter = rememberAsyncImagePainter(entry.imageUrl),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            
            if (!entry.content.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = entry.content,
                    color = TextWhite,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
fun EditJournalDialog(
    entry: JournalEntry,
    onDismiss: () -> Unit,
    onSave: (String, String, Uri?) -> Unit,
    onDelete: () -> Unit,
    onArchive: () -> Unit
) {
    var title by remember { mutableStateOf(entry.title) }
    var content by remember { mutableStateOf(entry.content ?: "") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { imageUri = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LuxuryBlueLight,
        title = { 
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Edit Entry", color = GoldAccent, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = onArchive) {
                        Icon(Icons.Default.Archive, contentDescription = "Archive", tint = GoldAccent.copy(alpha = 0.7f))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f))
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Entry Title") },
                    colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedTextColor = TextWhite, unfocusedTextColor = TextWhite),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("Your impressions...") },
                    modifier = Modifier.height(120.dp).fillMaxWidth(),
                    colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedTextColor = TextWhite, unfocusedTextColor = TextWhite)
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable { launcher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    val displayImage = imageUri ?: entry.imageUrl
                    if (displayImage != null) {
                        Image(painter = rememberAsyncImagePainter(displayImage), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = GoldAccent)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, content, imageUri) }, colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)) {
                Text("Update Entry", color = LuxuryBlue, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextGray)
            }
        }
    )
}
