package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BrowserBookmarkEntity
import com.example.data.BuiltInAppId
import com.example.data.DesktopItemEntity
import com.example.data.DesktopItemType
import com.example.data.DesktopRepository
import com.example.data.SafMountEntity
import com.example.data.ShellPreferences
import com.example.data.ShellPreferencesRepository
import com.example.data.ShellStyle
import com.example.data.TaskbarPinEntity
import com.example.data.WallpaperPreset
import com.example.data.WinDeckDatabase
import com.example.launcher.AppDiscoveryManager
import com.example.launcher.AppDynamicShortcut
import com.example.launcher.IconStorageHelper
import com.example.launcher.InstalledAppInfo
import com.example.launcher.ShortcutCreatorInfo
import com.example.system.FileSystemManager
import com.example.system.SystemTelemetry
import com.example.system.SystemTelemetryProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class SnapLayout {
    LEFT_HALF,
    RIGHT_HALF,
    TOP_LEFT,
    BOTTOM_LEFT,
    TOP_RIGHT,
    BOTTOM_RIGHT,
    MAXIMIZE,
    RESTORE
}

data class FloatingWindowState(
    val id: String = UUID.randomUUID().toString(),
    val appId: BuiltInAppId,
    val title: String,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val savedX: Float = xDp,
    val savedY: Float = yDp,
    val savedW: Float = widthDp,
    val savedH: Float = heightDp,
    val zIndex: Int,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val payloadPath: String? = null,
    val payloadUrl: String? = null,
    val payloadFolderId: Long? = null
)

enum class ShellOverlay {
    NONE,
    START_MENU,
    SEARCH,
    QUICK_SETTINGS,
    CALENDAR,
    TASK_VIEW,
    SHORTCUT_PICKER
}

class DesktopViewModel(application: Application) : AndroidViewModel(application) {

    private val db = WinDeckDatabase.getInstance(application)
    val desktopRepo = DesktopRepository(db.desktopDao())
    val prefsRepo = ShellPreferencesRepository(application)
    val appDiscovery = AppDiscoveryManager(application)
    val fileSystem = FileSystemManager(application)
    private val telemetryProvider = SystemTelemetryProvider(application)

    val rootDesktopItems: StateFlow<List<DesktopItemEntity>> = desktopRepo.rootDesktopItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val taskbarPins: StateFlow<List<TaskbarPinEntity>> = desktopRepo.taskbarPins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BrowserBookmarkEntity>> = desktopRepo.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val safMounts: StateFlow<List<SafMountEntity>> = desktopRepo.safMounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shellPrefs: StateFlow<ShellPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShellPreferences())

    val telemetry: StateFlow<SystemTelemetry> = telemetryProvider.observeTelemetry(2000L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SystemTelemetry())

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _shortcutCreators = MutableStateFlow<List<ShortcutCreatorInfo>>(emptyList())
    val shortcutCreators: StateFlow<List<ShortcutCreatorInfo>> = _shortcutCreators.asStateFlow()

    private val _publishedShortcuts = MutableStateFlow<List<AppDynamicShortcut>>(emptyList())
    val publishedShortcuts: StateFlow<List<AppDynamicShortcut>> = _publishedShortcuts.asStateFlow()

    private val _openWindows = MutableStateFlow<List<FloatingWindowState>>(emptyList())
    val openWindows: StateFlow<List<FloatingWindowState>> = _openWindows.asStateFlow()

    private val _activeWindowId = MutableStateFlow<String?>(null)
    val activeWindowId: StateFlow<String?> = _activeWindowId.asStateFlow()

    private val _activeOverlay = MutableStateFlow(ShellOverlay.NONE)
    val activeOverlay: StateFlow<ShellOverlay> = _activeOverlay.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _recycleBinCount = MutableStateFlow(0)
    val recycleBinCount: StateFlow<Int> = _recycleBinCount.asStateFlow()

    private val _fsVersion = MutableStateFlow(0)
    val fsVersion: StateFlow<Int> = _fsVersion.asStateFlow()

    private var zCounter = 10
    private var cascadeStep = 0
    private var lastDesktopWidthDp = 960f
    private var lastDesktopHeightDp = 560f

    init {
        viewModelScope.launch {
            desktopRepo.ensureSeeded()
            fileSystem.ensureWorkspaceInitialized()
            refreshRecycleBinCount()
        }
        refreshInstalledApps()
    }

    fun updateDesktopViewport(widthDp: Float, heightDp: Float) {
        if (widthDp > 100f && heightDp > 100f) {
            lastDesktopWidthDp = widthDp
            lastDesktopHeightDp = heightDp
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = appDiscovery.loadInstalledApps()
            _shortcutCreators.value = appDiscovery.loadShortcutCreators()
            _publishedShortcuts.value = appDiscovery.loadPublishedAppShortcuts()
        }
    }

    fun refreshRecycleBinCount() {
        viewModelScope.launch {
            _recycleBinCount.value = fileSystem.countRecycleBinItems()
            _fsVersion.update { it + 1 }
        }
    }

    fun showToast(msg: String) {
        viewModelScope.launch {
            _toastMessage.value = msg
            delay(2800L)
            if (_toastMessage.value == msg) {
                _toastMessage.value = null
            }
        }
    }

    fun toggleOverlay(overlay: ShellOverlay) {
        _activeOverlay.update { current -> if (current == overlay) ShellOverlay.NONE else overlay }
    }

    fun dismissOverlays() {
        _activeOverlay.value = ShellOverlay.NONE
    }

    // --- Window Management ---

    fun openBuiltInApp(
        appId: BuiltInAppId,
        customTitle: String? = null,
        payloadPath: String? = null,
        payloadUrl: String? = null,
        payloadFolderId: Long? = null,
        allowMultiple: Boolean = false
    ) {
        dismissOverlays()

        // If already open and not requesting a fresh instance (or matching payload), focus & restore it
        if (!allowMultiple && payloadPath == null && payloadFolderId == null) {
            val existing = _openWindows.value.find { it.appId == appId }
            if (existing != null) {
                focusAndRestoreWindow(existing.id)
                return
            }
        }

        val (defW, defH, defaultTitle) = when (appId) {
            BuiltInAppId.FILE_EXPLORER -> Triple(740f, 480f, "File Explorer")
            BuiltInAppId.RECYCLE_BIN -> Triple(680f, 440f, "Recycle Bin")
            BuiltInAppId.NOTEPAD -> Triple(580f, 430f, "Notepad")
            BuiltInAppId.CALCULATOR -> Triple(340f, 490f, "Calculator")
            BuiltInAppId.TASK_MANAGER -> Triple(680f, 470f, "Task Manager")
            BuiltInAppId.WEB_BROWSER -> Triple(780f, 510f, "Edge Browser")
            BuiltInAppId.SETTINGS -> Triple(720f, 490f, "Settings")
            BuiltInAppId.FOLDER_VIEW -> Triple(540f, 390f, customTitle ?: "Folder")
        }

        val availW = (lastDesktopWidthDp - 24f).coerceAtLeast(300f)
        val availH = (lastDesktopHeightDp - 20f).coerceAtLeast(260f)
        val w = defW.coerceAtMost(availW)
        val h = defH.coerceAtMost(availH)

        val offset = (cascadeStep++ % 5) * 26f
        val startX = (((lastDesktopWidthDp - w) / 2f) + offset - 40f).coerceIn(8f, (lastDesktopWidthDp - w).coerceAtLeast(8f))
        val startY = (((lastDesktopHeightDp - h) / 2f) + offset - 30f).coerceIn(8f, (lastDesktopHeightDp - h).coerceAtLeast(8f))
        val isCompactPhone = lastDesktopWidthDp < 540f

        val win = FloatingWindowState(
            appId = appId,
            title = customTitle ?: defaultTitle,
            xDp = if (isCompactPhone) 0f else startX,
            yDp = if (isCompactPhone) 0f else startY,
            widthDp = if (isCompactPhone) lastDesktopWidthDp else w,
            heightDp = if (isCompactPhone) lastDesktopHeightDp else h,
            savedX = startX,
            savedY = startY,
            savedW = w,
            savedH = h,
            zIndex = ++zCounter,
            isMaximized = isCompactPhone,
            payloadPath = payloadPath,
            payloadUrl = payloadUrl,
            payloadFolderId = payloadFolderId
        )

        _openWindows.update { it + win }
        _activeWindowId.value = win.id
    }

    fun openTextFileInNotepad(filePath: String, fileName: String) {
        openBuiltInApp(
            appId = BuiltInAppId.NOTEPAD,
            customTitle = "$fileName — Notepad",
            payloadPath = filePath,
            allowMultiple = true
        )
    }

    fun openUrlInBrowser(url: String) {
        val existing = _openWindows.value.find { it.appId == BuiltInAppId.WEB_BROWSER }
        if (existing != null) {
            _openWindows.update { list ->
                list.map {
                    if (it.id == existing.id) it.copy(
                        payloadUrl = url,
                        isMinimized = false,
                        zIndex = ++zCounter
                    ) else it
                }
            }
            _activeWindowId.value = existing.id
            dismissOverlays()
        } else {
            openBuiltInApp(BuiltInAppId.WEB_BROWSER, payloadUrl = url)
        }
    }

    fun focusAndRestoreWindow(windowId: String) {
        _openWindows.update { list ->
            list.map {
                if (it.id == windowId) it.copy(isMinimized = false, zIndex = ++zCounter) else it
            }
        }
        _activeWindowId.value = windowId
    }

    fun toggleTaskbarWindow(appId: BuiltInAppId) {
        val existing = _openWindows.value.filter { it.appId == appId }.maxByOrNull { it.zIndex }
        if (existing == null) {
            openBuiltInApp(appId)
        } else if (existing.isMinimized || _activeWindowId.value != existing.id) {
            focusAndRestoreWindow(existing.id)
        } else {
            minimizeWindow(existing.id)
        }
    }

    fun bringToFront(windowId: String) {
        if (_activeWindowId.value == windowId) return
        _openWindows.update { list ->
            list.map { if (it.id == windowId) it.copy(zIndex = ++zCounter) else it }
        }
        _activeWindowId.value = windowId
    }

    fun minimizeWindow(windowId: String) {
        _openWindows.update { list ->
            list.map { if (it.id == windowId) it.copy(isMinimized = true) else it }
        }
        if (_activeWindowId.value == windowId) {
            _activeWindowId.value = _openWindows.value
                .filter { !it.isMinimized && it.id != windowId }
                .maxByOrNull { it.zIndex }?.id
        }
    }

    fun minimizeAllWindows() {
        dismissOverlays()
        val anyVisible = _openWindows.value.any { !it.isMinimized }
        _openWindows.update { list -> list.map { it.copy(isMinimized = anyVisible) } }
        _activeWindowId.value = if (anyVisible) null else _openWindows.value.maxByOrNull { it.zIndex }?.id
    }

    fun toggleMaximizeWindow(windowId: String) {
        _openWindows.update { list ->
            list.map { win ->
                if (win.id != windowId) win
                else if (win.isMaximized) {
                    win.copy(
                        isMaximized = false,
                        xDp = win.savedX,
                        yDp = win.savedY,
                        widthDp = win.savedW,
                        heightDp = win.savedH,
                        zIndex = ++zCounter
                    )
                } else {
                    win.copy(
                        isMaximized = true,
                        savedX = win.xDp,
                        savedY = win.yDp,
                        savedW = win.widthDp,
                        savedH = win.heightDp,
                        xDp = 0f,
                        yDp = 0f,
                        widthDp = lastDesktopWidthDp,
                        heightDp = lastDesktopHeightDp,
                        zIndex = ++zCounter
                    )
                }
            }
        }
        _activeWindowId.value = windowId
    }

    fun snapWindow(windowId: String, layout: SnapLayout) {
        val w = lastDesktopWidthDp
        val h = lastDesktopHeightDp
        val gap = 4f
        _openWindows.update { list ->
            list.map { win ->
                if (win.id != windowId) return@map win
                val preserveSaved = !win.isMaximized
                val sx = if (preserveSaved) win.xDp else win.savedX
                val sy = if (preserveSaved) win.yDp else win.savedY
                val sw = if (preserveSaved) win.widthDp else win.savedW
                val sh = if (preserveSaved) win.heightDp else win.savedH
                when (layout) {
                    SnapLayout.LEFT_HALF -> win.copy(
                        isMaximized = false, savedX = sx, savedY = sy, savedW = sw, savedH = sh,
                        xDp = gap, yDp = gap, widthDp = (w / 2f) - gap * 1.5f, heightDp = h - gap * 2f,
                        zIndex = ++zCounter
                    )
                    SnapLayout.RIGHT_HALF -> win.copy(
                        isMaximized = false, savedX = sx, savedY = sy, savedW = sw, savedH = sh,
                        xDp = (w / 2f) + gap * 0.5f, yDp = gap, widthDp = (w / 2f) - gap * 1.5f, heightDp = h - gap * 2f,
                        zIndex = ++zCounter
                    )
                    SnapLayout.TOP_LEFT -> win.copy(
                        isMaximized = false, savedX = sx, savedY = sy, savedW = sw, savedH = sh,
                        xDp = gap, yDp = gap, widthDp = (w / 2f) - gap * 1.5f, heightDp = (h / 2f) - gap * 1.5f,
                        zIndex = ++zCounter
                    )
                    SnapLayout.BOTTOM_LEFT -> win.copy(
                        isMaximized = false, savedX = sx, savedY = sy, savedW = sw, savedH = sh,
                        xDp = gap, yDp = (h / 2f) + gap * 0.5f, widthDp = (w / 2f) - gap * 1.5f, heightDp = (h / 2f) - gap * 1.5f,
                        zIndex = ++zCounter
                    )
                    SnapLayout.TOP_RIGHT -> win.copy(
                        isMaximized = false, savedX = sx, savedY = sy, savedW = sw, savedH = sh,
                        xDp = (w / 2f) + gap * 0.5f, yDp = gap, widthDp = (w / 2f) - gap * 1.5f, heightDp = (h / 2f) - gap * 1.5f,
                        zIndex = ++zCounter
                    )
                    SnapLayout.BOTTOM_RIGHT -> win.copy(
                        isMaximized = false, savedX = sx, savedY = sy, savedW = sw, savedH = sh,
                        xDp = (w / 2f) + gap * 0.5f, yDp = (h / 2f) + gap * 0.5f, widthDp = (w / 2f) - gap * 1.5f, heightDp = (h / 2f) - gap * 1.5f,
                        zIndex = ++zCounter
                    )
                    SnapLayout.MAXIMIZE -> win.copy(
                        isMaximized = true, savedX = sx, savedY = sy, savedW = sw, savedH = sh,
                        xDp = 0f, yDp = 0f, widthDp = w, heightDp = h, zIndex = ++zCounter
                    )
                    SnapLayout.RESTORE -> win.copy(
                        isMaximized = false, xDp = win.savedX, yDp = win.savedY, widthDp = win.savedW, heightDp = win.savedH,
                        zIndex = ++zCounter
                    )
                }
            }
        }
        _activeWindowId.value = windowId
    }

    fun moveWindow(windowId: String, dxDp: Float, dyDp: Float) {
        _openWindows.update { list ->
            list.map { win ->
                if (win.id != windowId) win
                else {
                    val base = if (win.isMaximized) {
                        win.copy(isMaximized = false, widthDp = win.savedW, heightDp = win.savedH)
                    } else win
                    val newX = (base.xDp + dxDp).coerceIn(-base.widthDp + 120f, lastDesktopWidthDp - 120f)
                    val newY = (base.yDp + dyDp).coerceIn(0f, (lastDesktopHeightDp - 52f).coerceAtLeast(0f))
                    base.copy(xDp = newX, yDp = newY)
                }
            }
        }
    }

    fun resizeWindow(windowId: String, dWidthDp: Float, dHeightDp: Float) {
        _openWindows.update { list ->
            list.map { win ->
                if (win.id != windowId || win.isMaximized) win
                else {
                    val newW = (win.widthDp + dWidthDp).coerceIn(300f, lastDesktopWidthDp)
                    val newH = (win.heightDp + dHeightDp).coerceIn(240f, lastDesktopHeightDp)
                    win.copy(widthDp = newW, heightDp = newH)
                }
            }
        }
    }

    fun closeWindow(windowId: String) {
        _openWindows.update { list -> list.filterNot { it.id == windowId } }
        if (_activeWindowId.value == windowId) {
            _activeWindowId.value = _openWindows.value.filter { !it.isMinimized }.maxByOrNull { it.zIndex }?.id
        }
    }

    // --- Desktop Item Launch & Management ---

    fun openDesktopItem(item: DesktopItemEntity, forceFreeform: Boolean? = null) {
        val useFreeform = forceFreeform ?: shellPrefs.value.launchExternalInFreeform
        when (runCatching { DesktopItemType.valueOf(item.type) }.getOrNull()) {
            DesktopItemType.BUILT_IN_APP -> {
                val appId = item.builtInAppId?.let { runCatching { BuiltInAppId.valueOf(it) }.getOrNull() }
                if (appId != null) openBuiltInApp(appId)
            }
            DesktopItemType.ANDROID_APP -> {
                val pkg = item.packageName ?: return
                dismissOverlays()
                val launched = appDiscovery.launchAndroidApp(pkg, item.activityName, useFreeform)
                if (!launched) showToast("Unable to launch ${item.title}")
            }
            DesktopItemType.PINNED_SHORTCUT -> {
                val pkg = item.packageName ?: return
                val scId = item.shortcutId ?: return
                dismissOverlays()
                val launched = appDiscovery.launchPinnedShortcut(pkg, scId, useFreeform)
                if (!launched) showToast("Shortcut target unavailable")
            }
            DesktopItemType.LEGACY_SHORTCUT -> {
                val uri = item.intentUri ?: return
                dismissOverlays()
                val launched = appDiscovery.launchLegacyShortcut(uri, useFreeform)
                if (!launched) showToast("Unable to launch shortcut ${item.title}")
            }
            DesktopItemType.DESKTOP_FOLDER -> {
                openBuiltInApp(
                    appId = BuiltInAppId.FOLDER_VIEW,
                    customTitle = item.title,
                    payloadFolderId = item.id,
                    allowMultiple = true
                )
            }
            DesktopItemType.TEXT_FILE -> {
                val path = item.targetPath ?: return
                openTextFileInNotepad(path, item.title)
            }
            DesktopItemType.WEB_LINK -> {
                val url = item.targetPath ?: "https://www.google.com"
                openUrlInBrowser(url)
            }
            null -> Unit
        }
    }

    fun launchInstalledApp(app: InstalledAppInfo, forceFreeform: Boolean? = null) {
        val useFreeform = forceFreeform ?: shellPrefs.value.launchExternalInFreeform
        dismissOverlays()
        val ok = appDiscovery.launchAndroidApp(app.packageName, app.activityName, useFreeform)
        if (!ok) showToast("Could not launch ${app.label}")
    }

    fun pinAndroidAppToDesktop(app: InstalledAppInfo, parentFolderId: Long? = null) {
        viewModelScope.launch {
            val iconPath = withContext(Dispatchers.IO) {
                IconStorageHelper.saveDrawableToInternal(getApplication(), app.icon, "app")
            }
            desktopRepo.addDesktopItem(
                DesktopItemEntity(
                    title = app.label,
                    type = DesktopItemType.ANDROID_APP.name,
                    gridCol = -1,
                    gridRow = -1,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    iconPath = iconPath,
                    parentFolderId = parentFolderId
                )
            )
            showToast("Pinned ${app.label} to Desktop")
        }
    }

    fun pinDynamicShortcutToDesktop(sc: AppDynamicShortcut) {
        viewModelScope.launch {
            val iconPath = withContext(Dispatchers.IO) {
                IconStorageHelper.saveDrawableToInternal(getApplication(), sc.icon, "dyn")
            }
            desktopRepo.addDesktopItem(
                DesktopItemEntity(
                    title = sc.label,
                    type = DesktopItemType.PINNED_SHORTCUT.name,
                    gridCol = -1,
                    gridRow = -1,
                    packageName = sc.packageName,
                    shortcutId = sc.shortcutId,
                    iconPath = iconPath
                )
            )
            showToast("Pinned \"${sc.label}\" to Desktop")
        }
    }

    @Suppress("DEPRECATION")
    fun handleCreateShortcutResult(resultData: Intent?) {
        if (resultData == null) return
        val name = resultData.getStringExtra(Intent.EXTRA_SHORTCUT_NAME)?.takeIf { it.isNotBlank() } ?: "App Shortcut"
        val shortcutIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            resultData.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT, Intent::class.java)
        } else {
            resultData.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT)
        }
        if (shortcutIntent == null) {
            showToast("App did not return a launchable shortcut")
            return
        }
        val iconBmp: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            resultData.getParcelableExtra(Intent.EXTRA_SHORTCUT_ICON, Bitmap::class.java)
        } else {
            resultData.getParcelableExtra(Intent.EXTRA_SHORTCUT_ICON)
        }
        viewModelScope.launch {
            val savedIcon = withContext(Dispatchers.IO) {
                iconBmp?.let { IconStorageHelper.saveBitmapToInternal(getApplication(), it, "created") }
            }
            val uriString = shortcutIntent.toUri(Intent.URI_INTENT_SCHEME)
            val pkg = shortcutIntent.`package` ?: shortcutIntent.component?.packageName
            desktopRepo.addDesktopItem(
                DesktopItemEntity(
                    title = name,
                    type = DesktopItemType.LEGACY_SHORTCUT.name,
                    gridCol = -1,
                    gridRow = -1,
                    packageName = pkg,
                    intentUri = uriString,
                    iconPath = savedIcon
                )
            )
            showToast("Added \"$name\" shortcut to Desktop")
        }
    }

    fun createDesktopFolder(name: String) {
        val clean = name.trim().ifEmpty { "New Folder" }
        viewModelScope.launch {
            desktopRepo.addDesktopItem(
                DesktopItemEntity(
                    title = clean,
                    type = DesktopItemType.DESKTOP_FOLDER.name,
                    gridCol = -1,
                    gridRow = -1
                )
            )
            showToast("Created folder \"$clean\"")
        }
    }

    fun createDesktopTextFile(name: String) {
        viewModelScope.launch {
            val file = fileSystem.createTextFile(fileSystem.desktopDir, name.ifBlank { "New Document" })
            if (file != null) {
                desktopRepo.addDesktopItem(
                    DesktopItemEntity(
                        title = file.name,
                        type = DesktopItemType.TEXT_FILE.name,
                        gridCol = -1,
                        gridRow = -1,
                        targetPath = file.absolutePath
                    )
                )
                refreshRecycleBinCount()
                showToast("Created ${file.name}")
            }
        }
    }

    fun createDesktopWebShortcut(title: String, url: String) {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        viewModelScope.launch {
            desktopRepo.addDesktopItem(
                DesktopItemEntity(
                    title = title.ifBlank { normalized },
                    type = DesktopItemType.WEB_LINK.name,
                    gridCol = -1,
                    gridRow = -1,
                    targetPath = normalized
                )
            )
            showToast("Added web shortcut")
        }
    }

    fun moveDesktopItem(id: Long, col: Int, row: Int) {
        viewModelScope.launch { desktopRepo.moveDesktopItem(id, col, row) }
    }

    fun renameDesktopItem(id: Long, newTitle: String) {
        viewModelScope.launch { desktopRepo.renameDesktopItem(id, newTitle) }
    }

    fun deleteDesktopItem(item: DesktopItemEntity) {
        viewModelScope.launch {
            if (item.type == DesktopItemType.TEXT_FILE.name && item.targetPath != null) {
                fileSystem.moveToRecycleBin(item.targetPath)
                refreshRecycleBinCount()
            }
            desktopRepo.removeDesktopItem(item.id)
            showToast("Removed ${item.title}")
        }
    }

    fun pinDesktopItemToTaskbar(item: DesktopItemEntity) {
        viewModelScope.launch {
            desktopRepo.addTaskbarPin(
                TaskbarPinEntity(
                    title = item.title,
                    builtInAppId = item.builtInAppId,
                    packageName = item.packageName,
                    activityName = item.activityName,
                    shortcutId = item.shortcutId,
                    intentUri = item.intentUri,
                    iconPath = item.iconPath,
                    sortOrder = taskbarPins.value.size
                )
            )
            showToast("Pinned ${item.title} to Taskbar")
        }
    }

    fun pinInstalledAppToTaskbar(app: InstalledAppInfo) {
        viewModelScope.launch {
            val iconPath = withContext(Dispatchers.IO) {
                IconStorageHelper.saveDrawableToInternal(getApplication(), app.icon, "tb")
            }
            desktopRepo.addTaskbarPin(
                TaskbarPinEntity(
                    title = app.label,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    iconPath = iconPath,
                    sortOrder = taskbarPins.value.size
                )
            )
            showToast("Pinned ${app.label} to Taskbar")
        }
    }

    fun unpinFromTaskbar(pinId: Long) {
        viewModelScope.launch { desktopRepo.removeTaskbarPin(pinId) }
    }

    fun handleTaskbarPinClick(pin: TaskbarPinEntity) {
        if (pin.builtInAppId != null) {
            val id = runCatching { BuiltInAppId.valueOf(pin.builtInAppId) }.getOrNull()
            if (id != null) toggleTaskbarWindow(id)
            return
        }
        val freeform = shellPrefs.value.launchExternalInFreeform
        dismissOverlays()
        when {
            pin.shortcutId != null && pin.packageName != null ->
                appDiscovery.launchPinnedShortcut(pin.packageName, pin.shortcutId, freeform)
            pin.intentUri != null ->
                appDiscovery.launchLegacyShortcut(pin.intentUri, freeform)
            pin.packageName != null ->
                appDiscovery.launchAndroidApp(pin.packageName, pin.activityName, freeform)
        }
    }

    // --- SAF Mounts & Bookmarks ---

    fun addSafMount(treeUri: Uri) {
        val resolver = getApplication<Application>().contentResolver
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            resolver.takePersistableUriPermission(treeUri, flags)
        }
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: treeUri.lastPathSegment ?: "Mounted Folder"
        val cleanName = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Mounted Drive" }
        viewModelScope.launch {
            desktopRepo.addSafMount(cleanName, treeUri.toString())
            showToast("Mounted \"$cleanName\" in File Explorer")
        }
    }

    fun removeSafMount(id: Long) {
        viewModelScope.launch { desktopRepo.removeSafMount(id) }
    }

    fun addBookmark(title: String, url: String) {
        viewModelScope.launch {
            desktopRepo.addBookmark(title.ifBlank { url }, url)
            showToast("Bookmarked $title")
        }
    }

    fun removeBookmark(id: Long) {
        viewModelScope.launch { desktopRepo.removeBookmark(id) }
    }

    // --- Preferences Updates ---

    fun setShellStyle(style: ShellStyle) {
        viewModelScope.launch {
            prefsRepo.setShellStyle(style)
            showToast(if (style == ShellStyle.WINDOWS_11) "Switched to Windows 11 mode" else "Switched to Windows 10 mode")
        }
    }

    fun setAccentIndex(index: Int) {
        viewModelScope.launch { prefsRepo.setAccentIndex(index) }
    }

    fun setWallpaperPreset(preset: WallpaperPreset) {
        viewModelScope.launch { prefsRepo.setWallpaperPreset(preset) }
    }

    fun setCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            // Copy selected image from Photo Picker into internal storage so it persists cleanly
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val out = File(getApplication<Application>().filesDir, "custom_wallpaper.jpg")
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output) }
                    }
                    out.absolutePath
                }.getOrNull()
            }
            if (savedPath != null) {
                prefsRepo.setCustomWallpaperUri(savedPath)
                showToast("Custom wallpaper applied")
            }
        }
    }

    fun setMicaOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepo.setMicaOpacity(opacity) }
    }

    fun setIconScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setIconScale(scale) }
    }

    fun setFreeformDefault(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setLaunchExternalInFreeform(enabled)
            showToast(if (enabled) "Floating window launch enabled" else "Fullscreen app launch enabled")
        }
    }

    fun setShowClockWidget(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowDesktopClockWidget(show) }
    }
}
