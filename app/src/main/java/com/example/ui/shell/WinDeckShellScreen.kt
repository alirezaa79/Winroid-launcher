package com.example.ui.shell

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BuiltInAppId
import com.example.data.DesktopItemEntity
import com.example.data.ShellStyle
import com.example.ui.apps.CalculatorApp
import com.example.ui.apps.DesktopFolderWindowContent
import com.example.ui.apps.FileExplorerApp
import com.example.ui.apps.NotepadApp
import com.example.ui.apps.SettingsApp
import com.example.ui.apps.TaskManagerApp
import com.example.ui.apps.WebBrowserApp
import com.example.ui.components.FluentWindowFrame
import com.example.ui.theme.LocalWinDeckTokens
import com.example.ui.theme.WinDeckTheme
import com.example.ui.viewmodel.DesktopViewModel
import com.example.ui.viewmodel.ShellOverlay

private enum class PromptDialogMode {
    NONE,
    NEW_FOLDER,
    NEW_TEXT_FILE,
    NEW_WEB_LINK,
    RENAME_ITEM
}

@Composable
fun WinDeckShellScreen(
    viewModel: DesktopViewModel,
    isDefaultHome: Boolean,
    hasShortcutHostPermission: Boolean
) {
    val prefs by viewModel.shellPrefs.collectAsStateWithLifecycle()
    val desktopItems by viewModel.rootDesktopItems.collectAsStateWithLifecycle()
    val taskbarPins by viewModel.taskbarPins.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val safMounts by viewModel.safMounts.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val shortcutCreators by viewModel.shortcutCreators.collectAsStateWithLifecycle()
    val publishedShortcuts by viewModel.publishedShortcuts.collectAsStateWithLifecycle()
    val openWindows by viewModel.openWindows.collectAsStateWithLifecycle()
    val activeWindowId by viewModel.activeWindowId.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val recycleBinCount by viewModel.recycleBinCount.collectAsStateWithLifecycle()
    val fsVersion by viewModel.fsVersion.collectAsStateWithLifecycle()

    var dialogMode by remember { mutableStateOf(PromptDialogMode.NONE) }
    var dialogPrimaryInput by remember { mutableStateOf("") }
    var dialogSecondaryInput by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<DesktopItemEntity?>(null) }

    // Zero-permission Android Photo Picker for custom desktop wallpaper
    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.setCustomWallpaper(uri)
    }

    // Play-compliant SAF OpenDocumentTree for mounting real tablet folders in File Explorer
    val folderMountPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) viewModel.addSafMount(uri)
    }

    // Launches ACTION_CREATE_SHORTCUT from emulators (Winlator, Bannerlator, RetroArch, etc.)
    val createShortcutLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.handleCreateShortcutResult(result.data)
        }
    }

    // Handle Android Back button cleanly inside launcher
    BackHandler(enabled = activeOverlay != ShellOverlay.NONE || openWindows.any { !it.isMinimized } || isDefaultHome) {
        when {
            activeOverlay != ShellOverlay.NONE -> viewModel.dismissOverlays()
            activeWindowId != null -> viewModel.minimizeWindow(activeWindowId!!)
            else -> Unit // stay cleanly on desktop when acting as Home Launcher
        }
    }

    WinDeckTheme(
        accentIndex = prefs.accentIndex,
        micaOpacity = prefs.micaOpacity,
        shellStyle = prefs.shellStyle
    ) {
        val tokens = LocalWinDeckTokens.current

        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Full-bleed Wallpaper Canvas
            DesktopWallpaperBackground(prefs = prefs)

            // 2. Main Desktop Workspace + Docked Taskbar
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    // Desktop Icons & Wallpaper Context Menus
                    DesktopCanvasLayer(
                        items = desktopItems,
                        prefs = prefs,
                        telemetry = telemetry,
                        recycleBinCount = recycleBinCount,
                        onViewportChanged = viewModel::updateDesktopViewport,
                        onEmptyTap = viewModel::dismissOverlays,
                        onOpenItem = { item, freeform -> viewModel.openDesktopItem(item, freeform) },
                        onMoveItem = viewModel::moveDesktopItem,
                        onPinToTaskbar = viewModel::pinDesktopItemToTaskbar,
                        onRequestRename = { item ->
                            renameTarget = item
                            dialogPrimaryInput = item.title
                            dialogMode = PromptDialogMode.RENAME_ITEM
                        },
                        onDeleteItem = viewModel::deleteDesktopItem,
                        onAppInfo = { pkg -> viewModel.appDiscovery.openAppInfo(pkg) },
                        onRequestNewFolder = {
                            dialogPrimaryInput = "New Folder"
                            dialogMode = PromptDialogMode.NEW_FOLDER
                        },
                        onRequestNewTextFile = {
                            dialogPrimaryInput = "Note.txt"
                            dialogMode = PromptDialogMode.NEW_TEXT_FILE
                        },
                        onRequestNewShortcut = {
                            viewModel.refreshInstalledApps()
                            viewModel.toggleOverlay(ShellOverlay.SHORTCUT_PICKER)
                        },
                        onRequestNewWebLink = {
                            dialogPrimaryInput = ""
                            dialogSecondaryInput = "https://"
                            dialogMode = PromptDialogMode.NEW_WEB_LINK
                        },
                        onToggleShellStyle = {
                            val next = if (prefs.shellStyle == ShellStyle.WINDOWS_11) ShellStyle.WINDOWS_10 else ShellStyle.WINDOWS_11
                            viewModel.setShellStyle(next)
                        },
                        onOpenSettings = { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS) },
                        onOpenTaskManager = { viewModel.openBuiltInApp(BuiltInAppId.TASK_MANAGER) },
                        onRefreshApps = {
                            viewModel.refreshInstalledApps()
                            viewModel.showToast("Refreshed installed apps & shortcuts")
                        }
                    )

                    // Floating Multi-Window Layer
                    val visibleWindows = remember(openWindows) {
                        openWindows.filter { !it.isMinimized }.sortedBy { it.zIndex }
                    }
                    visibleWindows.forEach { win ->
                        FluentWindowFrame(
                            window = win,
                            isFocused = win.id == activeWindowId,
                            onFocus = { viewModel.bringToFront(win.id) },
                            onMove = { dx, dy -> viewModel.moveWindow(win.id, dx, dy) },
                            onResize = { dw, dh -> viewModel.resizeWindow(win.id, dw, dh) },
                            onMinimize = { viewModel.minimizeWindow(win.id) },
                            onToggleMaximize = { viewModel.toggleMaximizeWindow(win.id) },
                            onSnap = { layout -> viewModel.snapWindow(win.id, layout) },
                            onClose = { viewModel.closeWindow(win.id) }
                        ) {
                            when (win.appId) {
                                BuiltInAppId.FILE_EXPLORER, BuiltInAppId.RECYCLE_BIN -> {
                                    FileExplorerApp(
                                        fileSystem = viewModel.fileSystem,
                                        safMounts = safMounts,
                                        fsVersion = fsVersion,
                                        startInRecycleBin = win.appId == BuiltInAppId.RECYCLE_BIN,
                                        onMountFolderRequest = { folderMountPicker.launch(null) },
                                        onRemoveSafMount = viewModel::removeSafMount,
                                        onOpenTextFile = viewModel::openTextFileInNotepad,
                                        onFsChanged = viewModel::refreshRecycleBinCount,
                                        onToast = viewModel::showToast
                                    )
                                }
                                BuiltInAppId.NOTEPAD -> {
                                    NotepadApp(
                                        initialFilePath = win.payloadPath,
                                        fileSystem = viewModel.fileSystem,
                                        onSaved = viewModel::refreshRecycleBinCount,
                                        onToast = viewModel::showToast
                                    )
                                }
                                BuiltInAppId.CALCULATOR -> {
                                    CalculatorApp()
                                }
                                BuiltInAppId.TASK_MANAGER -> {
                                    TaskManagerApp(
                                        telemetry = telemetry,
                                        openWindows = openWindows,
                                        installedApps = installedApps,
                                        onFocusWindow = viewModel::focusAndRestoreWindow,
                                        onCloseWindow = viewModel::closeWindow,
                                        onLaunchApp = { app, freeform -> viewModel.launchInstalledApp(app, freeform) },
                                        onAppInfo = { pkg -> viewModel.appDiscovery.openAppInfo(pkg) }
                                    )
                                }
                                BuiltInAppId.WEB_BROWSER -> {
                                    WebBrowserApp(
                                        initialUrl = win.payloadUrl,
                                        bookmarks = bookmarks,
                                        onAddBookmark = viewModel::addBookmark,
                                        onRemoveBookmark = viewModel::removeBookmark
                                    )
                                }
                                BuiltInAppId.SETTINGS -> {
                                    SettingsApp(
                                        prefs = prefs,
                                        telemetry = telemetry,
                                        isDefaultHome = isDefaultHome,
                                        hasShortcutHostPermission = hasShortcutHostPermission,
                                        onSetShellStyle = viewModel::setShellStyle,
                                        onSetAccentIndex = viewModel::setAccentIndex,
                                        onSetWallpaperPreset = viewModel::setWallpaperPreset,
                                        onPickCustomWallpaper = {
                                            wallpaperPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onSetMicaOpacity = viewModel::setMicaOpacity,
                                        onSetIconScale = viewModel::setIconScale,
                                        onSetFreeformDefault = viewModel::setFreeformDefault,
                                        onSetClockWidget = viewModel::setShowClockWidget,
                                        onOpenHomeSettings = { viewModel.appDiscovery.openDefaultHomeSettings() },
                                        onOpenDeveloperOptions = { viewModel.appDiscovery.openDeveloperOptions() },
                                        onOpenShortcutPicker = {
                                            viewModel.refreshInstalledApps()
                                            viewModel.toggleOverlay(ShellOverlay.SHORTCUT_PICKER)
                                        },
                                        onRefreshApps = {
                                            viewModel.refreshInstalledApps()
                                            viewModel.showToast("Refreshed apps & shortcuts")
                                        }
                                    )
                                }
                                BuiltInAppId.FOLDER_VIEW -> {
                                    val fid = win.payloadFolderId ?: -1L
                                    DesktopFolderWindowContent(
                                        itemsFlow = viewModel.desktopRepo.folderItems(fid),
                                        onOpenItem = { item -> viewModel.openDesktopItem(item) }
                                    )
                                }
                            }
                        }
                    }

                    // Shell Overlays Layer (Start Menu, Search, Quick Settings, Calendar, Task View, Shortcut Picker)
                    val startAlignment = if (prefs.shellStyle == ShellStyle.WINDOWS_11) Alignment.BottomCenter else Alignment.BottomStart
                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeOverlay == ShellOverlay.START_MENU || activeOverlay == ShellOverlay.SEARCH,
                        enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut(),
                        modifier = Modifier
                            .align(startAlignment)
                            .padding(
                                start = if (prefs.shellStyle == ShellStyle.WINDOWS_10) 4.dp else 12.dp,
                                end = 12.dp,
                                bottom = if (prefs.shellStyle == ShellStyle.WINDOWS_11) 12.dp else 0.dp
                            )
                            .zIndex(5000f)
                    ) {
                        StartMenuOverlay(
                            prefs = prefs,
                            initialFocusSearch = activeOverlay == ShellOverlay.SEARCH,
                            installedApps = installedApps,
                            desktopItems = desktopItems,
                            telemetry = telemetry,
                            onOpenBuiltIn = { id -> viewModel.openBuiltInApp(id) },
                            onLaunchAndroidApp = { app, freeform -> viewModel.launchInstalledApp(app, freeform) },
                            onPinAppToDesktop = { app -> viewModel.pinAndroidAppToDesktop(app) },
                            onPinAppToTaskbar = { app -> viewModel.pinInstalledAppToTaskbar(app) },
                            onAppInfo = { pkg -> viewModel.appDiscovery.openAppInfo(pkg) },
                            onOpenShortcutPicker = {
                                viewModel.refreshInstalledApps()
                                viewModel.toggleOverlay(ShellOverlay.SHORTCUT_PICKER)
                            },
                            onToggleShellStyle = {
                                val next = if (prefs.shellStyle == ShellStyle.WINDOWS_11) ShellStyle.WINDOWS_10 else ShellStyle.WINDOWS_11
                                viewModel.setShellStyle(next)
                            },
                            onDismiss = viewModel::dismissOverlays
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeOverlay == ShellOverlay.QUICK_SETTINGS,
                        enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp)
                            .zIndex(5000f)
                    ) {
                        QuickSettingsFlyout(
                            prefs = prefs,
                            telemetry = telemetry,
                            isDefaultHome = isDefaultHome,
                            onToggleFreeform = { viewModel.setFreeformDefault(!prefs.launchExternalInFreeform) },
                            onToggleShellStyle = {
                                val next = if (prefs.shellStyle == ShellStyle.WINDOWS_11) ShellStyle.WINDOWS_10 else ShellStyle.WINDOWS_11
                                viewModel.setShellStyle(next)
                            },
                            onToggleClockWidget = { viewModel.setShowClockWidget(!prefs.showDesktopClockWidget) },
                            onMicaOpacityChange = viewModel::setMicaOpacity,
                            onOpenHomeSettings = { viewModel.appDiscovery.openDefaultHomeSettings() },
                            onRefreshApps = {
                                viewModel.refreshInstalledApps()
                                viewModel.showToast("Refreshed installed apps")
                            },
                            onOpenSettings = { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS) }
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeOverlay == ShellOverlay.CALENDAR,
                        enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp)
                            .zIndex(5000f)
                    ) {
                        CalendarFlyout(telemetry = telemetry)
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeOverlay == ShellOverlay.TASK_VIEW,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize().zIndex(5100f)
                    ) {
                        TaskViewOverlay(
                            windows = openWindows,
                            onFocusWindow = viewModel::focusAndRestoreWindow,
                            onSnapWindow = viewModel::snapWindow,
                            onCloseWindow = viewModel::closeWindow,
                            onCloseAll = {
                                openWindows.forEach { viewModel.closeWindow(it.id) }
                                viewModel.dismissOverlays()
                            },
                            onDismiss = viewModel::dismissOverlays
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeOverlay == ShellOverlay.SHORTCUT_PICKER,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize().zIndex(5200f)
                    ) {
                        ShortcutPickerOverlay(
                            shortcutCreators = shortcutCreators,
                            publishedShortcuts = publishedShortcuts,
                            installedApps = installedApps,
                            hasShortcutHostPermission = hasShortcutHostPermission,
                            onLaunchCreator = { creator ->
                                viewModel.dismissOverlays()
                                val intent = Intent(Intent.ACTION_CREATE_SHORTCUT).apply {
                                    component = ComponentName(creator.packageName, creator.activityName)
                                }
                                runCatching { createShortcutLauncher.launch(intent) }.onFailure {
                                    viewModel.showToast("Unable to open ${creator.label} shortcut creator")
                                }
                            },
                            onPinDynamicShortcut = viewModel::pinDynamicShortcutToDesktop,
                            onPinAndroidApp = { app -> viewModel.pinAndroidAppToDesktop(app) },
                            onCreateWebLink = viewModel::createDesktopWebShortcut,
                            onOpenHomeSettings = { viewModel.appDiscovery.openDefaultHomeSettings() },
                            onDismiss = viewModel::dismissOverlays
                        )
                    }

                    // Fluent Notification Toast Pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = toastMessage != null,
                        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .zIndex(6000f)
                    ) {
                        val msg = toastMessage ?: ""
                        Box(
                            modifier = Modifier
                                .shadow(16.dp, RoundedCornerShape(24.dp))
                                .clip(RoundedCornerShape(24.dp))
                                .background(tokens.micaElevated)
                                .border(1.dp, tokens.borderFocused, RoundedCornerShape(24.dp))
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text(msg, color = tokens.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                // 3. Docked Adaptive Taskbar (Windows 11 Centered <-> Windows 10 Classic Left)
                WinDeckTaskbar(
                    prefs = prefs,
                    taskbarPins = taskbarPins,
                    openWindows = openWindows,
                    activeWindowId = activeWindowId,
                    activeOverlay = activeOverlay,
                    telemetry = telemetry,
                    onStartClick = { viewModel.toggleOverlay(ShellOverlay.START_MENU) },
                    onSearchClick = { viewModel.toggleOverlay(ShellOverlay.SEARCH) },
                    onTaskViewClick = { viewModel.toggleOverlay(ShellOverlay.TASK_VIEW) },
                    onPinClick = viewModel::handleTaskbarPinClick,
                    onUnpin = viewModel::unpinFromTaskbar,
                    onWindowClick = { win -> viewModel.focusAndRestoreWindow(win.id) },
                    onToggleFreeform = { viewModel.setFreeformDefault(!prefs.launchExternalInFreeform) },
                    onQuickSettingsClick = { viewModel.toggleOverlay(ShellOverlay.QUICK_SETTINGS) },
                    onClockClick = { viewModel.toggleOverlay(ShellOverlay.CALENDAR) },
                    onShowDesktopClick = viewModel::minimizeAllWindows
                )
            }
        }

        // Desktop Creation / Rename Modals
        if (dialogMode != PromptDialogMode.NONE) {
            val title = when (dialogMode) {
                PromptDialogMode.NEW_FOLDER -> "Create Desktop Folder"
                PromptDialogMode.NEW_TEXT_FILE -> "Create Text Document"
                PromptDialogMode.NEW_WEB_LINK -> "Create Web Shortcut"
                PromptDialogMode.RENAME_ITEM -> "Rename Desktop Item"
                PromptDialogMode.NONE -> ""
            }
            AlertDialog(
                onDismissRequest = { dialogMode = PromptDialogMode.NONE },
                containerColor = tokens.micaElevated,
                title = { Text(title, color = tokens.textPrimary) },
                text = {
                    Column {
                        OutlinedTextField(
                            value = dialogPrimaryInput,
                            onValueChange = { dialogPrimaryInput = it },
                            label = {
                                Text(if (dialogMode == PromptDialogMode.NEW_WEB_LINK) "Shortcut Title" else "Name")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (dialogMode == PromptDialogMode.NEW_WEB_LINK) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = dialogSecondaryInput,
                                onValueChange = { dialogSecondaryInput = it },
                                label = { Text("URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            when (dialogMode) {
                                PromptDialogMode.NEW_FOLDER -> viewModel.createDesktopFolder(dialogPrimaryInput)
                                PromptDialogMode.NEW_TEXT_FILE -> viewModel.createDesktopTextFile(dialogPrimaryInput)
                                PromptDialogMode.NEW_WEB_LINK -> viewModel.createDesktopWebShortcut(dialogPrimaryInput, dialogSecondaryInput)
                                PromptDialogMode.RENAME_ITEM -> renameTarget?.let { viewModel.renameDesktopItem(it.id, dialogPrimaryInput) }
                                PromptDialogMode.NONE -> Unit
                            }
                            dialogMode = PromptDialogMode.NONE
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent)
                    ) {
                        Text("Confirm")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { dialogMode = PromptDialogMode.NONE }) {
                        Text("Cancel", color = tokens.textSecondary)
                    }
                }
            )
        }
    }
}
