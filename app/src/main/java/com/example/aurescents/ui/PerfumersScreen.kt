package com.example.aurescents.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aurescents.Perfumer
import com.example.aurescents.Repository
import com.example.aurescents.ui.theme.*
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun PerfumersScreen(onBackClick: () -> Unit) {
    var perfumers by remember { mutableStateOf<List<Perfumer>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedPerfumer by remember { mutableStateOf<Perfumer?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun loadPerfumers() {
        scope.launch {
            isLoading = true
            perfumers = Repository.getAllPerfumers()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadPerfumers()
    }

    if (showAddDialog || selectedPerfumer != null) {
        PerfumerEditDialog(
            perfumer = selectedPerfumer,
            onDismiss = {
                showAddDialog = false
                selectedPerfumer = null
            },
            onSave = { name, bio ->
                scope.launch {
                    if (selectedPerfumer != null) {
                        Repository.updatePerfumer(selectedPerfumer!!.copy(name = name, bio = bio))
                        Toast.makeText(context, "Perfumer updated!", Toast.LENGTH_SHORT).show()
                    } else {
                        Repository.addPerfumer(Perfumer(id = UUID.randomUUID().toString(), name = name, bio = bio))
                        Toast.makeText(context, "Perfumer added!", Toast.LENGTH_SHORT).show()
                    }
                    showAddDialog = false
                    selectedPerfumer = null
                    loadPerfumers()
                }
            },
            onArchive = if (selectedPerfumer != null) {
                {
                    scope.launch {
                        Repository.setPerfumerArchived(selectedPerfumer!!.id, true)
                        Toast.makeText(context, "Perfumer archived!", Toast.LENGTH_SHORT).show()
                        selectedPerfumer = null
                        loadPerfumers()
                    }
                }
            } else null
        )
    }

    GlassBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextWhite)
                    }
                    Text("Perfumers", color = TextWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.background(GoldAccent, RoundedCornerShape(12.dp)).size(40.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add", tint = LuxuryBlue)
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    items(perfumers) { perfumer ->
                        PerfumerCard(
                            perfumer = perfumer,
                            onEditClick = { selectedPerfumer = perfumer }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PerfumerCard(perfumer: Perfumer, onEditClick: () -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 16.dp
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier.size(50.dp).background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(perfumer.name, color = TextWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (!perfumer.bio.isNullOrEmpty()) {
                    Text(
                        text = perfumer.bio,
                        color = TextGray,
                        fontSize = 14.sp,
                        maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (perfumer.bio.length > 80) { // Simple heuristic for "too long"
                        Text(
                            text = if (isExpanded) "See less" else "See more",
                            color = GoldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { isExpanded = !isExpanded }
                                .padding(top = 4.dp)
                        )
                    }
                }
            }
            IconButton(onClick = onEditClick) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = GoldAccent)
            }
        }
    }
}

@Composable
fun PerfumerEditDialog(
    perfumer: Perfumer?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onArchive: (() -> Unit)? = null
) {
    var name by remember { mutableStateOf(perfumer?.name ?: "") }
    var bio by remember { mutableStateOf(perfumer?.bio ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LuxuryBlueLight,
        title = { 
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (perfumer == null) "Add Perfumer" else "Edit Perfumer", color = GoldAccent)
                if (onArchive != null) {
                    IconButton(onClick = onArchive) {
                        Icon(Icons.Default.Archive, contentDescription = "Archive", tint = GoldAccent)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Perfumer Name", color = TextGray) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedIndicatorColor = GoldAccent
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )
                TextField(
                    value = bio,
                    onValueChange = { bio = it },
                    placeholder = { Text("Biography", color = TextGray) },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedIndicatorColor = GoldAccent
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, bio) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
            ) {
                Text("Save", color = LuxuryBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = { onDismiss() }) {
                Text("Cancel", color = TextGray)
            }
        }
    )
}
