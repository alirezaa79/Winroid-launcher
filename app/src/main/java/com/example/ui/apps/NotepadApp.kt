package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.FileSystemManager
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinDeckTokens
import com.example.ui.theme.SemanticSuccess
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun NotepadApp(
    initialFilePath: String?,
    fileSystem: FileSystemManager,
    onSaved: () -> Unit,
    onToast: (String) -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    val scope = rememberCoroutineScope()

    var currentPath by remember(initialFilePath) { mutableStateOf(initialFilePath) }
    var text by remember(initialFilePath) { mutableStateOf("") }
    var isDirty by remember { mutableStateOf(false) }
    var fontSizeSp by remember { mutableFloatStateOf(14f) }
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var saveAsName by remember { mutableStateOf("Note.txt") }

    LaunchedEffect(initialFilePath) {
        if (!initialFilePath.isNullOrBlank()) {
            text = fileSystem.readTextFile(initialFilePath)
            isDirty = false
        }
    }

    val wordCount = remember(text) {
        if (text.isBlank()) 0 else text.trim().split(Regex("\\s+")).size
    }
    val lineCount = remember(text) { text.count { it == '\n' } + 1 }

    Column(modifier = Modifier.fillMaxSize().testTag("notepad_app")) {
        // Command bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x28000000))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    currentPath = null
                    text = ""
                    isDirty = false
                }) {
                    Icon(Icons.Default.NoteAdd, null, tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", color = tokens.textPrimary, fontSize = 12.sp)
                }
                TextButton(
                    onClick = {
                        val path = currentPath
                        if (path != null) {
                            scope.launch {
                                if (fileSystem.writeTextFile(path, text)) {
                                    isDirty = false
                                    onSaved()
                                    onToast("Saved ${File(path).name}")
                                }
                            }
                        } else {
                            saveAsName = "Untitled.txt"
                            showSaveAsDialog = true
                        }
                    },
                    modifier = Modifier.testTag("notepad_save_button")
                ) {
                    Icon(Icons.Default.Save, null, tint = if (isDirty) tokens.accent else SemanticSuccess, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isDirty) "Save*" else "Save", color = tokens.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(10f) }) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease font", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                }
                Text("${fontSizeSp.toInt()}pt", color = tokens.textSecondary, fontSize = 11.sp, fontFamily = JetBrainsMonoFontFamily)
                IconButton(onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(26f) }) {
                    Icon(Icons.Default.Add, contentDescription = "Increase font", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        HorizontalDivider(color = tokens.borderSubtle)

        // Text Editor Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF141821))
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            if (text.isEmpty()) {
                Text(
                    text = "Start typing... Use Save to write directly to Documents in File Explorer.",
                    color = tokens.textMuted,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = fontSizeSp.sp
                )
            }
            BasicTextField(
                value = text,
                onValueChange = {
                    text = it
                    isDirty = true
                },
                textStyle = TextStyle(
                    color = tokens.textPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.45f).sp
                ),
                cursorBrush = SolidColor(tokens.accent),
                modifier = Modifier.fillMaxSize().testTag("notepad_text_editor")
            )
        }

        HorizontalDivider(color = tokens.borderSubtle)

        // Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x28000000))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = currentPath?.let { File(it).name } ?: "Unsaved Draft",
                color = tokens.textSecondary,
                fontSize = 11.sp
            )
            Text(
                text = "Lines $lineCount  •  Words $wordCount  •  Chars ${text.length}  •  UTF-8",
                color = tokens.textMuted,
                fontSize = 11.sp,
                fontFamily = JetBrainsMonoFontFamily
            )
        }
    }

    if (showSaveAsDialog) {
        AlertDialog(
            onDismissRequest = { showSaveAsDialog = false },
            containerColor = tokens.micaElevated,
            title = { Text("Save to Documents", color = tokens.textPrimary) },
            text = {
                OutlinedTextField(
                    value = saveAsName,
                    onValueChange = { saveAsName = it },
                    label = { Text("File name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val file = fileSystem.createTextFile(fileSystem.documentsDir, saveAsName, text)
                            if (file != null) {
                                currentPath = file.absolutePath
                                isDirty = false
                                onSaved()
                                onToast("Saved ${file.name} to Documents")
                            }
                        }
                        showSaveAsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveAsDialog = false }) {
                    Text("Cancel", color = tokens.textSecondary)
                }
            }
        )
    }
}
