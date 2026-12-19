package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DesktopItemEntity
import com.example.data.SafMountEntity
import com.example.system.ExplorerEntry
import com.example.system.FileSystemManager
import com.example.ui.components.DesktopItemVisualIcon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinDeckTokens
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.File

private sealed interface ExplorerLocation {
    data class Local(val dir: File, val title: String) : ExplorerLocation
    data class Saf(val mount: SafMountEntity, val docId: String? = null, val label: String = mount.displayName) : ExplorerLocation
}

@Composable
fun FileExplorerApp(
    fileSystem: FileSystemManager,
    safMounts: List<SafMountEntity>,
    fsVersion: Int,
    startInRecycleBin: Boolean,
    onMountFolderRequest: () -> Unit,
    onRemoveSafMount: (Long) -> Unit,
    onOpenTextFile: (String, String) -> Unit,
    onFsChanged: () -> Unit,
    onToast: (String) -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    val scope = rememberCoroutineScope()

    var currentLoc by remember(startInRecycleBin) {
        mutableStateOf<ExplorerLocation>(
            if (startInRecycleBin) ExplorerLocation.Local(fileSystem.recycleBinDir, "Recycle Bin")
            else ExplorerLocation.Local(fileSystem.documentsDir, "Documents")
        )
    }
    val navStack = remember { mutableStateListOf<ExplorerLocation>() }
    var entries by remember { mutableStateOf<List<ExplorerEntry>>(emptyList()) }
    var isGridView by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var refreshTrigger by remember { mutableStateOf(0) }
    var showCreateDialog by remember { mutableStateOf<String?>(null) } // "folder" or "file"
    var dialogInput by remember { mutableStateOf("") }

    fun navigateTo(dest: ExplorerLocation, pushHistory: Boolean = true) {
        if (pushHistory) navStack.add(currentLoc)
        currentLoc = dest
        searchQuery = ""
    }

    LaunchedEffect(currentLoc, searchQuery, refreshTrigger, fsVersion) {
        entries = if (searchQuery.isNotBlank()) {
            fileSystem.searchLocalFiles(searchQuery)
        } else {
            when (val loc = currentLoc) {
                is ExplorerLocation.Local -> fileSystem.listLocalDirectory(loc.dir)
                is ExplorerLocation.Saf -> fileSystem.listSafDirectory(loc.mount.treeUri, loc.docId)
            }
        }
    }

    val isRecycleBin = (currentLoc as? ExplorerLocation.Local)?.dir?.absolutePath == fileSystem.recycleBinDir.absolutePath

    Row(modifier = Modifier.fillMaxSize().testTag("file_explorer_app")) {
        // Left Navigation Sidebar
        Column(
            modifier = Modifier
                .width(168.dp)
                .fillMaxHeight()
                .background(Color(0x33000000))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                "Quick Access",
                color = tokens.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            SidebarNavItem("Desktop", Icons.Default.Computer, (currentLoc as? ExplorerLocation.Local)?.dir == fileSystem.desktopDir) {
                navigateTo(ExplorerLocation.Local(fileSystem.desktopDir, "Desktop"), false)
            }
            SidebarNavItem("Documents", Icons.Default.Description, (currentLoc as? ExplorerLocation.Local)?.dir == fileSystem.documentsDir) {
                navigateTo(ExplorerLocation.Local(fileSystem.documentsDir, "Documents"), false)
            }
            SidebarNavItem("Downloads", Icons.Default.Download, (currentLoc as? ExplorerLocation.Local)?.dir == fileSystem.downloadsDir) {
                navigateTo(ExplorerLocation.Local(fileSystem.downloadsDir, "Downloads"), false)
            }
            SidebarNavItem("Pictures", Icons.Default.Image, (currentLoc as? ExplorerLocation.Local)?.dir == fileSystem.picturesDir) {
                navigateTo(ExplorerLocation.Local(fileSystem.picturesDir, "Pictures"), false)
            }
            SidebarNavItem("Recycle Bin", Icons.Default.Delete, isRecycleBin) {
                navigateTo(ExplorerLocation.Local(fileSystem.recycleBinDir, "Recycle Bin"), false)
            }

            HorizontalDivider(color = tokens.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tablet Drives", color = tokens.textMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            safMounts.forEach { mount ->
                val selected = (currentLoc as? ExplorerLocation.Saf)?.mount?.id == mount.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) tokens.accent.copy(alpha = 0.2f) else Color.Transparent)
                        .clickable { navigateTo(ExplorerLocation.Saf(mount), false) }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Storage, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        mount.displayName,
                        color = tokens.textPrimary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = onMountFolderRequest,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.micaCard, contentColor = tokens.accent),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().testTag("explorer_mount_folder_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Mount Folder", fontSize = 11.sp, maxLines = 1)
            }
        }

        // Right Main Pane
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Command & Path Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x22000000))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (navStack.isNotEmpty()) {
                            currentLoc = navStack.removeAt(navStack.lastIndex)
                        } else {
                            val loc = currentLoc
                            if (loc is ExplorerLocation.Local && loc.dir != fileSystem.rootDir) {
                                loc.dir.parentFile?.let {
                                    currentLoc = ExplorerLocation.Local(it, it.name)
                                }
                            }
                        }
                    },
                    enabled = navStack.isNotEmpty() || (currentLoc is ExplorerLocation.Local && (currentLoc as ExplorerLocation.Local).dir != fileSystem.rootDir)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
                }

                // Breadcrumb badge
                val pathTitle = when (val loc = currentLoc) {
                    is ExplorerLocation.Local -> "This PC > ${loc.title}"
                    is ExplorerLocation.Saf -> "Mounted > ${loc.label}"
                }
                Text(
                    text = pathTitle,
                    color = tokens.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(tokens.micaCard)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )

                Spacer(Modifier.width(6.dp))

                if (currentLoc is ExplorerLocation.Local && !isRecycleBin) {
                    IconButton(onClick = { dialogInput = ""; showCreateDialog = "folder" }, modifier = Modifier.testTag("explorer_new_folder_btn")) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = "New Folder", tint = Color(0xFFFBBF24), modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { dialogInput = ""; showCreateDialog = "file" }, modifier = Modifier.testTag("explorer_new_file_btn")) {
                        Icon(Icons.Default.NoteAdd, contentDescription = "New Text File", tint = tokens.accent, modifier = Modifier.size(19.dp))
                    }
                } else if (isRecycleBin && entries.isNotEmpty()) {
                    TextButton(onClick = {
                        scope.launch {
                            fileSystem.emptyRecycleBin()
                            refreshTrigger++
                            onFsChanged()
                            onToast("Recycle Bin emptied")
                        }
                    }) {
                        Icon(Icons.Default.DeleteForever, null, tint = SemanticDanger, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Empty", color = SemanticDanger, fontSize = 12.sp)
                    }
                }

                IconButton(onClick = { isGridView = !isGridView }) {
                    Icon(
                        imageVector = if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = "Toggle view",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search files in This PC...", fontSize = 12.sp, color = tokens.textMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = tokens.textSecondary, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Content list or grid
            if (entries.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (isRecycleBin) Icons.Default.Delete else Icons.Default.Folder,
                            contentDescription = null,
                            tint = tokens.textMuted.copy(alpha = 0.5f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (isRecycleBin) "Recycle Bin is empty" else "This folder is empty",
                            color = tokens.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            } else if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(entries, key = { it.id }) { entry ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.micaCard.copy(alpha = 0.45f))
                                .clickable {
                                    handleEntryOpen(entry, currentLoc, fileSystem, ::navigateTo, onOpenTextFile)
                                }
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                contentDescription = entry.name,
                                tint = if (entry.isDirectory) Color(0xFFFBBF24) else tokens.accent,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = entry.name,
                                color = tokens.textPrimary,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(entries, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.micaCard.copy(alpha = 0.4f))
                                .clickable {
                                    handleEntryOpen(entry, currentLoc, fileSystem, ::navigateTo, onOpenTextFile)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                contentDescription = entry.name,
                                tint = if (entry.isDirectory) Color(0xFFFBBF24) else tokens.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = entry.name,
                                    color = tokens.textPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${fileSystem.formatFileSize(entry.sizeBytes, entry.isDirectory)}  •  ${fileSystem.formatTimestamp(entry.lastModified)}",
                                    color = tokens.textMuted,
                                    fontSize = 10.sp,
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                            }
                            if (entry.localPath != null) {
                                if (isRecycleBin) {
                                    IconButton(onClick = {
                                        scope.launch {
                                            fileSystem.restoreFromRecycleBin(entry.localPath)
                                            refreshTrigger++
                                            onFsChanged()
                                            onToast("Restored ${entry.name}")
                                        }
                                    }) {
                                        Icon(Icons.Default.RestoreFromTrash, contentDescription = "Restore", tint = SemanticSuccess, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        fileSystem.moveToRecycleBin(entry.localPath)
                                        refreshTrigger++
                                        onFsChanged()
                                        onToast(if (isRecycleBin) "Deleted permanently" else "Moved to Recycle Bin")
                                    }
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = SemanticDanger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Status Bar
            HorizontalDivider(color = tokens.borderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x28000000))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${entries.size} items", color = tokens.textMuted, fontSize = 11.sp)
                if (currentLoc is ExplorerLocation.Saf) {
                    val mount = (currentLoc as ExplorerLocation.Saf).mount
                    Text(
                        "Unmount",
                        color = SemanticDanger,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable {
                            onRemoveSafMount(mount.id)
                            currentLoc = ExplorerLocation.Local(fileSystem.documentsDir, "Documents")
                        }
                    )
                }
            }
        }
    }

    if (showCreateDialog != null) {
        val isFolder = showCreateDialog == "folder"
        AlertDialog(
            onDismissRequest = { showCreateDialog = null },
            containerColor = tokens.micaElevated,
            title = { Text(if (isFolder) "New Folder" else "New Text File", color = tokens.textPrimary) },
            text = {
                OutlinedTextField(
                    value = dialogInput,
                    onValueChange = { dialogInput = it },
                    placeholder = { Text(if (isFolder) "Folder name" else "Notes.txt") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val loc = currentLoc as? ExplorerLocation.Local
                        if (loc != null && dialogInput.isNotBlank()) {
                            scope.launch {
                                if (isFolder) {
                                    fileSystem.createFolder(loc.dir, dialogInput)
                                } else {
                                    fileSystem.createTextFile(loc.dir, dialogInput)
                                }
                                refreshTrigger++
                                onFsChanged()
                            }
                        }
                        showCreateDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent)
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = null }) {
                    Text("Cancel", color = tokens.textSecondary)
                }
            }
        )
    }
}

private fun handleEntryOpen(
    entry: ExplorerEntry,
    currentLoc: ExplorerLocation,
    fileSystem: FileSystemManager,
    navigateTo: (ExplorerLocation, Boolean) -> Unit,
    onOpenTextFile: (String, String) -> Unit
) {
    if (entry.localPath != null) {
        val file = File(entry.localPath)
        if (entry.isDirectory) {
            navigateTo(ExplorerLocation.Local(file, file.name), true)
        } else {
            onOpenTextFile(entry.localPath, entry.name)
        }
    } else if (entry.safUri != null && currentLoc is ExplorerLocation.Saf) {
        if (entry.isDirectory) {
            navigateTo(ExplorerLocation.Saf(currentLoc.mount, entry.id, entry.name), true)
        } else {
            fileSystem.openSafDocumentExternally(entry.safUri, entry.mimeType)
        }
    }
}

@Composable
private fun SidebarNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) tokens.accent.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) tokens.accent else tokens.textSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = if (selected) tokens.textPrimary else tokens.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DesktopFolderWindowContent(
    itemsFlow: Flow<List<DesktopItemEntity>>,
    onOpenItem: (DesktopItemEntity) -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    val items by itemsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("This desktop folder is empty.", color = tokens.textSecondary, fontSize = 13.sp)
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 90.dp),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items, key = { it.id }) { item ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenItem(item) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DesktopItemVisualIcon(item = item, size = 42.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(item.title, color = tokens.textPrimary, fontSize = 11.sp, maxLines = 2, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
