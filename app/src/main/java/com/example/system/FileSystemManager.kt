package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExplorerEntry(
    val id: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val localPath: String? = null,
    val safUri: String? = null,
    val mimeType: String? = null
)

class FileSystemManager(private val context: Context) {

    val rootDir: File = File(context.filesDir, "WinDeckFS")
    val desktopDir: File = File(rootDir, "Desktop")
    val documentsDir: File = File(rootDir, "Documents")
    val downloadsDir: File = File(rootDir, "Downloads")
    val picturesDir: File = File(rootDir, "Pictures")
    val recycleBinDir: File = File(rootDir, "RecycleBin")

    suspend fun ensureWorkspaceInitialized() = withContext(Dispatchers.IO) {
        listOf(rootDir, desktopDir, documentsDir, downloadsDir, picturesDir, recycleBinDir).forEach {
            if (!it.exists()) it.mkdirs()
        }

        val welcomeFile = File(documentsDir, "Welcome to WinDeck.txt")
        if (!welcomeFile.exists()) {
            welcomeFile.writeText(
                """
                Welcome to WinDeck — Windows 11 & 10 Hybrid Tablet Launcher!
                
                Quick Tips:
                1. Switch between Windows 11 and Windows 10 styles anytime in Settings -> Personalization.
                2. Drag any floating window by its title bar, resize from its bottom-right grip, or tap the Snap Layout button to tile windows side-by-side.
                3. Pin PC game shortcuts from Winlator, Bannerlator, or RetroArch directly onto the desktop via "Add to Home Screen", or long-press the desktop -> New -> App / Game Shortcut.
                4. Enable "Launch external apps in floating window" in Settings or Quick Settings to launch Android apps with Freeform desktop bounds.
                5. Use "Mount Tablet Folder" in File Explorer to browse real folders on your tablet via Android Storage Access Framework.
                """.trimIndent()
            )
        }

        val guideFile = File(desktopDir, "Emulator Shortcuts Guide.txt")
        if (!guideFile.exists()) {
            guideFile.writeText(
                """
                How to Add Winlator / Bannerlator Game Icons to Desktop:
                
                Method A (Automatic):
                - Set WinDeck as your Default Home Launcher in Settings -> System.
                - Inside Winlator / Bannerlator, open a game's menu and tap "Add Shortcut to Home Screen".
                - WinDeck intercepts the shortcut request and pins the game directly onto your desktop grid!
                
                Method B (Manual Shortcut Picker):
                - Long-press empty desktop space -> "New Shortcut".
                - Pick Winlator, Bannerlator, or any installed app from the Shortcut Creators or App Shortcuts tabs.
                """.trimIndent()
            )
        }
    }

    suspend fun listLocalDirectory(dir: File): List<ExplorerEntry> = withContext(Dispatchers.IO) {
        if (!dir.exists()) dir.mkdirs()
        dir.listFiles()
            ?.filter { !it.name.endsWith(".origin") }
            ?.sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            ?.map { file ->
                ExplorerEntry(
                    id = file.absolutePath,
                    name = file.name,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) (file.listFiles()?.size?.toLong() ?: 0L) else file.length(),
                    lastModified = file.lastModified(),
                    localPath = file.absolutePath
                )
            } ?: emptyList()
    }

    suspend fun searchLocalFiles(query: String): List<ExplorerEntry> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return@withContext emptyList()
        rootDir.walkTopDown()
            .filter { it != rootDir && !it.name.endsWith(".origin") && it.name.lowercase().contains(q) }
            .take(50)
            .map { file ->
                ExplorerEntry(
                    id = file.absolutePath,
                    name = file.name,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length(),
                    lastModified = file.lastModified(),
                    localPath = file.absolutePath
                )
            }
            .toList()
    }

    suspend fun createFolder(parentDir: File, name: String): File? = withContext(Dispatchers.IO) {
        val sanitized = name.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        if (sanitized.isEmpty()) return@withContext null
        val target = File(parentDir, sanitized)
        if (target.exists() || target.mkdirs()) target else null
    }

    suspend fun createTextFile(parentDir: File, name: String, content: String = ""): File? = withContext(Dispatchers.IO) {
        val base = name.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        if (base.isEmpty()) return@withContext null
        val fileName = if (base.endsWith(".txt", ignoreCase = true)) base else "$base.txt"
        val target = File(parentDir, fileName)
        runCatching {
            target.writeText(content)
            target
        }.getOrNull()
    }

    suspend fun readTextFile(path: String): String = withContext(Dispatchers.IO) {
        runCatching { File(path).readText() }.getOrDefault("")
    }

    suspend fun writeTextFile(path: String, content: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            file.parentFile?.mkdirs()
            file.writeText(content)
            true
        }.getOrDefault(false)
    }

    suspend fun renameLocalFile(path: String, newName: String): Boolean = withContext(Dispatchers.IO) {
        val sanitized = newName.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        if (sanitized.isEmpty()) return@withContext false
        val src = File(path)
        val dst = File(src.parentFile, sanitized)
        src.renameTo(dst)
    }

    suspend fun moveToRecycleBin(path: String): Boolean = withContext(Dispatchers.IO) {
        val src = File(path)
        if (!src.exists()) return@withContext false
        if (src.parentFile?.absolutePath == recycleBinDir.absolutePath) {
            return@withContext src.deleteRecursively()
        }
        val dest = File(recycleBinDir, "${System.currentTimeMillis()}_${src.name}")
        val moved = src.renameTo(dest)
        if (moved) {
            runCatching { File(recycleBinDir, "${dest.name}.origin").writeText(src.absolutePath) }
        }
        moved
    }

    suspend fun restoreFromRecycleBin(path: String): Boolean = withContext(Dispatchers.IO) {
        val item = File(path)
        if (!item.exists()) return@withContext false
        val originFile = File(recycleBinDir, "${item.name}.origin")
        val targetPath = runCatching { originFile.readText().trim() }.getOrNull()
        val dest = if (!targetPath.isNullOrBlank()) {
            File(targetPath)
        } else {
            val cleanName = item.name.substringAfter("_", item.name)
            File(documentsDir, cleanName)
        }
        dest.parentFile?.mkdirs()
        val ok = item.renameTo(dest)
        if (ok) originFile.delete()
        ok
    }

    suspend fun emptyRecycleBin() = withContext(Dispatchers.IO) {
        recycleBinDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    suspend fun countRecycleBinItems(): Int = withContext(Dispatchers.IO) {
        recycleBinDir.listFiles()?.count { !it.name.endsWith(".origin") } ?: 0
    }

    /**
     * Lists children of a user-mounted Android Storage Access Framework (SAF) directory tree
     * without requiring prohibited broad storage permissions.
     */
    suspend fun listSafDirectory(treeUriString: String, documentId: String? = null): List<ExplorerEntry> =
        withContext(Dispatchers.IO) {
            val treeUri = Uri.parse(treeUriString)
            val parentDocId = documentId ?: runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: return@withContext emptyList()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)

            val entries = mutableListOf<ExplorerEntry>()
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )

            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext()) {
                        val docId = if (idCol >= 0) cursor.getString(idCol) else continue
                        val name = if (nameCol >= 0) cursor.getString(nameCol) ?: docId else docId
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                        val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
                        val mod = if (modCol >= 0 && !cursor.isNull(modCol)) cursor.getLong(modCol) else 0L
                        val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        entries.add(
                            ExplorerEntry(
                                id = docId,
                                name = name,
                                isDirectory = isDir,
                                sizeBytes = size,
                                lastModified = mod,
                                safUri = docUri.toString(),
                                mimeType = mime
                            )
                        )
                    }
                }
            }
            entries.sortedWith(compareByDescending<ExplorerEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
        }

    fun openSafDocumentExternally(safUriString: String, mimeType: String?) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(safUriString), mimeType ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    suspend fun readSafTextDocument(safUriString: String): String = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(Uri.parse(safUriString))?.bufferedReader()?.use { it.readText() } ?: ""
        }.getOrDefault("")
    }

    fun formatFileSize(bytes: Long, isDir: Boolean): String {
        if (isDir) return if (bytes == 1L) "1 item" else "$bytes items"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
            bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
            else -> String.format(Locale.US, "%.2f GB", bytes / (1024f * 1024f * 1024f))
        }
    }

    fun formatTimestamp(ms: Long): String {
        if (ms <= 0L) return "—"
        return SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date(ms))
    }
}
