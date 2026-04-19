package com.example.aurescents.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aurescents.*
import com.example.aurescents.ui.theme.*
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun ArchiveScreen(
    onBackClick: () -> Unit,
    onPerfumeClick: (Perfume) -> Unit,
    onNoteClick: (String) -> Unit,
    onEditNoteClick: (String) -> Unit = {},
    onPerfumerClick: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Perfumes", "Accords", "Perfumers", "Journal")
    
    var archivedPerfumes by remember { mutableStateOf<List<Perfume>>(emptyList()) }
    var archivedNotes by remember { mutableStateOf<List<PerfumeNote>>(emptyList()) }
    var archivedPerfumers by remember { mutableStateOf<List<Perfumer>>(emptyList()) }
    var archivedJournal by remember { mutableStateOf<List<JournalEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    
    var activeDialog by remember { mutableStateOf<DialogType?>(null) }
    var pendingRestoreAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var restoreItemName by remember { mutableStateOf("") }
    
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun loadData() {
        scope.launch {
            isLoading = true
            val user = supabase.auth.currentUserOrNull()
            archivedPerfumes = Repository.getArchivedPerfumes()
            archivedNotes = Repository.getArchivedNotes()
            archivedPerfumers = Repository.getArchivedPerfumers()
            if (user != null) {
                archivedJournal = Repository.getArchivedJournalEntries(user.id)
            }
            isLoading = false
        }
    }

    LaunchedEffect(selectedTab) {
        loadData()
    }

    GlassBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextWhite)
                }
                Text(
                    text = "Vault Archive",
                    color = TextWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = GoldAccent,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = GoldAccent,
                            height = 2.dp
                        )
                    }
                },
                divider = {}
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.5.sp,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            } else {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                    when (selectedTab) {
                        0 -> ArchivedPerfumesList(
                            perfumes = archivedPerfumes, 
                            onClick = onPerfumeClick, 
                            onRestore = { perfume ->
                                if (isNetworkAvailable(context)) {
                                    restoreItemName = perfume.name
                                    pendingRestoreAction = {
                                        scope.launch {
                                            Repository.setPerfumeArchived(perfume.id, false)
                                            loadData()
                                            activeDialog = DialogType.JOURNAL_SUCCESS
                                        }
                                    }
                                    activeDialog = DialogType.ARCHIVE
                                } else {
                                    activeDialog = DialogType.OFFLINE
                                }
                            }
                        )
                        1 -> ArchivedNotesList(
                            notes = archivedNotes, 
                            onEditClick = onEditNoteClick, 
                            onRestore = { note ->
                                if (isNetworkAvailable(context)) {
                                    restoreItemName = note.name
                                    pendingRestoreAction = {
                                        scope.launch {
                                            Repository.setNoteArchived(note.id, false)
                                            loadData()
                                            activeDialog = DialogType.JOURNAL_SUCCESS
                                        }
                                    }
                                    activeDialog = DialogType.ARCHIVE
                                } else {
                                    activeDialog = DialogType.OFFLINE
                                }
                            }
                        )
                        2 -> ArchivedPerfumersList(
                            perfumers = archivedPerfumers, 
                            onClick = onPerfumerClick, 
                            onRestore = { perfumer ->
                                if (isNetworkAvailable(context)) {
                                    restoreItemName = perfumer.name
                                    pendingRestoreAction = {
                                        scope.launch {
                                            Repository.setPerfumerArchived(perfumer.id, false)
                                            loadData()
                                            activeDialog = DialogType.JOURNAL_SUCCESS
                                        }
                                    }
                                    activeDialog = DialogType.ARCHIVE
                                } else {
                                    activeDialog = DialogType.OFFLINE
                                }
                            }
                        )
                        3 -> ArchivedJournalList(
                            entries = archivedJournal, 
                            onRestore = { entry ->
                                if (isNetworkAvailable(context)) {
                                    restoreItemName = entry.title
                                    pendingRestoreAction = {
                                        scope.launch {
                                            Repository.setJournalEntryArchived(entry.id!!, false)
                                            loadData()
                                            activeDialog = DialogType.JOURNAL_SUCCESS
                                        }
                                    }
                                    activeDialog = DialogType.ARCHIVE
                                } else {
                                    activeDialog = DialogType.OFFLINE
                                }
                            }
                        )
                    }
                }
            }
        }

        activeDialog?.let { type ->
            when (type) {
                DialogType.ARCHIVE -> AureDialog(
                    title = "Restore Item",
                    body = "Are you sure you want to restore \"$restoreItemName\" to your main collection?",
                    confirmText = "Restore",
                    onConfirm = {
                        activeDialog = null
                        pendingRestoreAction?.invoke()
                    },
                    onDismiss = { activeDialog = null }
                )
                DialogType.JOURNAL_SUCCESS -> AureDialog(
                    title = "Item Restored",
                    body = "The item has been successfully moved back to your vault.",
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
fun ArchivedPerfumesList(perfumes: List<Perfume>, onClick: (Perfume) -> Unit, onRestore: (Perfume) -> Unit) {
    if (perfumes.isEmpty()) {
        EmptyArchiveMessage("No archived perfumes in the vault.")
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(top = 20.dp, bottom = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(perfumes) { perfume ->
                Box {
                    PerfumeCard(perfume = perfume, onClick = { onClick(perfume) })
                    IconButton(
                        onClick = { onRestore(perfume) },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .size(32.dp)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = "Restore", tint = GoldAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ArchivedNotesList(notes: List<PerfumeNote>, onEditClick: (String) -> Unit, onRestore: (PerfumeNote) -> Unit) {
    if (notes.isEmpty()) {
        EmptyArchiveMessage("No archived accords found.")
    } else {
        LazyColumn(
            contentPadding = PaddingValues(top = 20.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(notes) { note ->
                GlassCard(modifier = Modifier.fillMaxWidth().clickable { onEditClick(note.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Archived Accord", color = TextGray, fontSize = 12.sp)
                        }
                        IconButton(onClick = { onRestore(note) }) {
                            Icon(Icons.Default.Restore, contentDescription = "Restore", tint = GoldAccent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArchivedPerfumersList(perfumers: List<Perfumer>, onClick: (String) -> Unit, onRestore: (Perfumer) -> Unit) {
    if (perfumers.isEmpty()) {
        EmptyArchiveMessage("No archived perfumers.")
    } else {
        LazyColumn(
            contentPadding = PaddingValues(top = 20.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(perfumers) { perfumer ->
                GlassCard(modifier = Modifier.fillMaxWidth().clickable { onClick(perfumer.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(perfumer.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Archived Nose", color = TextGray, fontSize = 12.sp)
                        }
                        IconButton(onClick = { onRestore(perfumer) }) {
                            Icon(Icons.Default.Restore, contentDescription = "Restore", tint = GoldAccent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArchivedJournalList(entries: List<JournalEntry>, onRestore: (JournalEntry) -> Unit) {
    if (entries.isEmpty()) {
        EmptyArchiveMessage("Your archived memories will appear here.")
    } else {
        LazyColumn(
            contentPadding = PaddingValues(top = 20.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            items(entries) { entry ->
                Box {
                    JournalEntryCard(entry = entry, onEditClick = { })
                    IconButton(
                        onClick = { onRestore(entry) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = "Restore", tint = GoldAccent)
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyArchiveMessage(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = message, 
            color = TextGray, 
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
