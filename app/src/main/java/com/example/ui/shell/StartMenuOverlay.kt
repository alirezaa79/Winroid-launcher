package com.example.ui.shell

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BuiltInAppId
import com.example.data.DesktopItemEntity
import com.example.data.ShellPreferences
import com.example.data.ShellStyle
import com.example.launcher.InstalledAppInfo
import com.example.system.SystemTelemetry
import com.example.ui.components.BuiltInAppBadge
import com.example.ui.components.DrawableIconImage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinDeckTokens
import com.example.ui.theme.SemanticSuccess
import kotlin.math.roundToInt

private data class BuiltInShortcut(val id: BuiltInAppId, val label: String)

private val CORE_BUILT_IN_APPS = listOf(
    BuiltInShortcut(BuiltInAppId.FILE_EXPLORER, "File Explorer"),
    BuiltInShortcut(BuiltInAppId.WEB_BROWSER, "Edge Browser"),
    BuiltInShortcut(BuiltInAppId.NOTEPAD, "Notepad"),
    BuiltInShortcut(BuiltInAppId.CALCULATOR, "Calculator"),
    BuiltInShortcut(BuiltInAppId.TASK_MANAGER, "Task Manager"),
    BuiltInShortcut(BuiltInAppId.SETTINGS, "Settings"),
    BuiltInShortcut(BuiltInAppId.RECYCLE_BIN, "Recycle Bin")
)

@Composable
fun StartMenuOverlay(
    prefs: ShellPreferences,
    initialFocusSearch: Boolean,
    installedApps: List<InstalledAppInfo>,
    desktopItems: List<DesktopItemEntity>,
    telemetry: SystemTelemetry,
    onOpenBuiltIn: (BuiltInAppId) -> Unit,
    onLaunchAndroidApp: (InstalledAppInfo, Boolean?) -> Unit,
    onPinAppToDesktop: (InstalledAppInfo) -> Unit,
    onPinAppToTaskbar: (InstalledAppInfo) -> Unit,
    onAppInfo: (String) -> Unit,
    onOpenShortcutPicker: () -> Unit,
    onToggleShellStyle: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (prefs.shellStyle == ShellStyle.WINDOWS_11) {
        Windows11StartMenu(
            initialFocusSearch = initialFocusSearch,
            installedApps = installedApps,
            desktopItems = desktopItems,
            onOpenBuiltIn = onOpenBuiltIn,
            onLaunchAndroidApp = onLaunchAndroidApp,
            onPinAppToDesktop = onPinAppToDesktop,
            onPinAppToTaskbar = onPinAppToTaskbar,
            onAppInfo = onAppInfo,
            onOpenShortcutPicker = onOpenShortcutPicker,
            onToggleShellStyle = onToggleShellStyle,
            onDismiss = onDismiss,
            modifier = modifier
        )
    } else {
        Windows10StartMenu(
            installedApps = installedApps,
            telemetry = telemetry,
            onOpenBuiltIn = onOpenBuiltIn,
            onLaunchAndroidApp = onLaunchAndroidApp,
            onPinAppToDesktop = onPinAppToDesktop,
            onPinAppToTaskbar = onPinAppToTaskbar,
            onAppInfo = onAppInfo,
            onOpenShortcutPicker = onOpenShortcutPicker,
            onToggleShellStyle = onToggleShellStyle,
            onDismiss = onDismiss,
            modifier = modifier
        )
    }
}

@Composable
private fun Windows11StartMenu(
    initialFocusSearch: Boolean,
    installedApps: List<InstalledAppInfo>,
    desktopItems: List<DesktopItemEntity>,
    onOpenBuiltIn: (BuiltInAppId) -> Unit,
    onLaunchAndroidApp: (InstalledAppInfo, Boolean?) -> Unit,
    onPinAppToDesktop: (InstalledAppInfo) -> Unit,
    onPinAppToTaskbar: (InstalledAppInfo) -> Unit,
    onAppInfo: (String) -> Unit,
    onOpenShortcutPicker: () -> Unit,
    onToggleShellStyle: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    var query by remember { mutableStateOf("") }
    var showAllApps by remember { mutableStateOf(initialFocusSearch) }

    val filteredApps = remember(installedApps, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter {
            it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }
    val filteredBuiltIns = remember(query) {
        if (query.isBlank()) CORE_BUILT_IN_APPS
        else CORE_BUILT_IN_APPS.filter { it.label.contains(query, ignoreCase = true) }
    }

    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .widthIn(max = 580.dp)
            .fillMaxWidth(0.92f)
            .heightIn(max = 520.dp)
            .shadow(28.dp, shape)
            .clip(shape)
            .background(tokens.micaElevated)
            .border(1.dp, tokens.borderSubtle, shape)
            .testTag("win11_start_menu")
    ) {
        // Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                if (it.isNotBlank()) showAllApps = true
            },
            placeholder = { Text("Search for apps, settings, and games", color = tokens.textMuted, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = tokens.micaCard,
                unfocusedContainerColor = tokens.micaCard,
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.borderSubtle,
                focusedTextColor = tokens.textPrimary,
                unfocusedTextColor = tokens.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag("start_menu_search_input")
        )

        // Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (showAllApps) "All Installed Apps (${filteredApps.size})" else "Pinned",
                color = tokens.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(
                onClick = { showAllApps = !showAllApps },
                modifier = Modifier.testTag("start_toggle_all_apps")
            ) {
                if (showAllApps) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Back to Pinned", color = tokens.accent, fontSize = 12.sp)
                } else {
                    Text("All apps", color = tokens.accent, fontSize = 12.sp)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Body
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            if (!showAllApps && query.isBlank()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 86.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CORE_BUILT_IN_APPS, key = { it.id.name }) { app ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenBuiltIn(app.id) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BuiltInAppBadge(appId = app.id, size = 38.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = app.label,
                                color = tokens.textPrimary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Show top installed Android apps right in Pinned grid too
                    items(installedApps.take(12), key = { "${it.packageName}/${it.activityName}" }) { app ->
                        StartAppGridItem(
                            app = app,
                            onLaunch = { freeform -> onLaunchAndroidApp(app, freeform) },
                            onPinDesktop = { onPinAppToDesktop(app) },
                            onPinTaskbar = { onPinAppToTaskbar(app) },
                            onAppInfo = { onAppInfo(app.packageName) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (filteredBuiltIns.isNotEmpty()) {
                        items(filteredBuiltIns, key = { "bi_${it.id.name}" }) { bi ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenBuiltIn(bi.id) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BuiltInAppBadge(appId = bi.id, size = 30.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(bi.label, color = tokens.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text("System App", color = tokens.textMuted, fontSize = 11.sp)
                            }
                        }
                    }

                    items(filteredApps, key = { "app_${it.packageName}/${it.activityName}" }) { app ->
                        StartAppListRow(
                            app = app,
                            onLaunch = { freeform -> onLaunchAndroidApp(app, freeform) },
                            onPinDesktop = { onPinAppToDesktop(app) },
                            onPinTaskbar = { onPinAppToTaskbar(app) },
                            onAppInfo = { onAppInfo(app.packageName) }
                        )
                    }
                }
            }
        }

        // Bottom Footer Bar
        HorizontalDivider(color = tokens.borderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x33000000))
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(tokens.accent, tokens.accentDeep))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("WinDeck Tablet", color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("${desktopItems.size} desktop items", color = tokens.textMuted, fontSize = 10.sp)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenShortcutPicker,
                    modifier = Modifier.testTag("start_add_shortcut_button")
                ) {
                    Icon(Icons.Default.AddToHomeScreen, contentDescription = "Add Game or App Shortcut", tint = SemanticSuccess, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = onToggleShellStyle,
                    modifier = Modifier.testTag("start_switch_win10_button")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Switch to Windows 10 Style", tint = tokens.accent, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { onOpenBuiltIn(BuiltInAppId.SETTINGS) },
                    modifier = Modifier.testTag("start_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun Windows10StartMenu(
    installedApps: List<InstalledAppInfo>,
    telemetry: SystemTelemetry,
    onOpenBuiltIn: (BuiltInAppId) -> Unit,
    onLaunchAndroidApp: (InstalledAppInfo, Boolean?) -> Unit,
    onPinAppToDesktop: (InstalledAppInfo) -> Unit,
    onPinAppToTaskbar: (InstalledAppInfo) -> Unit,
    onAppInfo: (String) -> Unit,
    onOpenShortcutPicker: () -> Unit,
    onToggleShellStyle: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    var query by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Row(
        modifier = modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth(0.94f)
            .height(470.dp)
            .shadow(24.dp, RoundedCornerShape(2.dp))
            .background(tokens.micaElevated)
            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(2.dp))
            .testTag("win10_start_menu")
    ) {
        // Left Slim Power/Action Rail
        Column(
            modifier = Modifier
                .width(52.dp)
                .fillMaxHeight()
                .background(Color(0x44000000))
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Apps, contentDescription = "Start Menu", tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = { onOpenBuiltIn(BuiltInAppId.FILE_EXPLORER) }) {
                    Icon(Icons.Default.Computer, contentDescription = "File Explorer", tint = Color(0xFFFFCA28), modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onOpenShortcutPicker) {
                    Icon(Icons.Default.AddToHomeScreen, contentDescription = "Add Shortcut", tint = SemanticSuccess, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onToggleShellStyle) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Switch to Windows 11", tint = tokens.accent, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { onOpenBuiltIn(BuiltInAppId.SETTINGS) }) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Middle Alphabetical App List
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .padding(10.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter apps...", color = tokens.textMuted, fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = tokens.micaCard,
                    unfocusedContainerColor = tokens.micaCard,
                    focusedBorderColor = tokens.accent,
                    unfocusedBorderColor = tokens.borderSubtle,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(CORE_BUILT_IN_APPS, key = { "w10_bi_${it.id.name}" }) { bi ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBuiltIn(bi.id) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BuiltInAppBadge(appId = bi.id, size = 24.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(bi.label, color = tokens.textPrimary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                item {
                    HorizontalDivider(color = tokens.borderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                }
                items(filteredApps, key = { "w10_${it.packageName}/${it.activityName}" }) { app ->
                    StartAppListRow(
                        app = app,
                        onLaunch = { freeform -> onLaunchAndroidApp(app, freeform) },
                        onPinDesktop = { onPinAppToDesktop(app) },
                        onPinTaskbar = { onPinAppToTaskbar(app) },
                        onAppInfo = { onAppInfo(app.packageName) }
                    )
                }
            }
        }

        // Right Classic Windows 10 Live Tiles Pane
        Column(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight()
                .background(Color(0x22000000))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Productivity & Gaming",
                color = tokens.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            // Wide Live System Health Tile
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFF0078D4), Color(0xFF004E8C))))
                    .border(1.dp, Color.White.copy(alpha = 0.2f))
                    .clickable { onOpenBuiltIn(BuiltInAppId.TASK_MANAGER) }
                    .padding(12.dp)
            ) {
                Column(Modifier.align(Alignment.TopStart)) {
                    Text("System Live Tile", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "RAM ${(telemetry.ramUsagePercent * 100).roundToInt()}%  •  BAT ${telemetry.batteryPercent}%",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${telemetry.cpuCores} Cores • ${telemetry.networkLabel}",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Icon(
                    Icons.Default.Memory,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.align(Alignment.BottomEnd).size(34.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Win10LiveTile(
                    title = "Edge Browser",
                    icon = Icons.Default.Language,
                    bg = Color(0xFF0284C7),
                    onClick = { onOpenBuiltIn(BuiltInAppId.WEB_BROWSER) },
                    modifier = Modifier.weight(1f)
                )
                Win10LiveTile(
                    title = "File Explorer",
                    icon = Icons.Default.Computer,
                    bg = Color(0xFFD97706),
                    onClick = { onOpenBuiltIn(BuiltInAppId.FILE_EXPLORER) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Win10LiveTile(
                    title = "Notepad",
                    icon = Icons.Default.StickyNote2,
                    bg = Color(0xFF0369A1),
                    onClick = { onOpenBuiltIn(BuiltInAppId.NOTEPAD) },
                    modifier = Modifier.weight(1f)
                )
                Win10LiveTile(
                    title = "Calculator",
                    icon = Icons.Default.Calculate,
                    bg = Color(0xFF059669),
                    onClick = { onOpenBuiltIn(BuiltInAppId.CALCULATOR) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Wide Game Shortcuts Tile (Winlator / Bannerlator)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFF6D28D9), Color(0xFF4C1D95))))
                    .border(1.dp, Color.White.copy(alpha = 0.2f))
                    .clickable(onClick = onOpenShortcutPicker)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Game & App Shortcuts", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Pin Winlator / Bannerlator games to desktop", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Win10LiveTile(
    title: String,
    icon: ImageVector,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(82.dp)
            .background(bg)
            .border(1.dp, Color.White.copy(alpha = 0.18f))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(28.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StartAppGridItem(
    app: InstalledAppInfo,
    onLaunch: (Boolean?) -> Unit,
    onPinDesktop: () -> Unit,
    onPinTaskbar: () -> Unit,
    onAppInfo: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    var showMenu by remember { mutableStateOf(false) }

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(
                    onClick = { onLaunch(null) },
                    onLongClick = { showMenu = true }
                )
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DrawableIconImage(drawable = app.icon, contentDescription = app.label, size = 38.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = app.label,
                color = tokens.textPrimary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        AppContextDropdown(
            expanded = showMenu,
            onDismiss = { showMenu = false },
            onLaunch = onLaunch,
            onPinDesktop = onPinDesktop,
            onPinTaskbar = onPinTaskbar,
            onAppInfo = onAppInfo
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StartAppListRow(
    app: InstalledAppInfo,
    onLaunch: (Boolean?) -> Unit,
    onPinDesktop: () -> Unit,
    onPinTaskbar: () -> Unit,
    onAppInfo: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    var showMenu by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .combinedClickable(
                    onClick = { onLaunch(null) },
                    onLongClick = { showMenu = true }
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DrawableIconImage(drawable = app.icon, contentDescription = app.label, size = 28.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = app.label,
                color = tokens.textPrimary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.PushPin, contentDescription = "Pin options", tint = tokens.textMuted, modifier = Modifier.size(16.dp))
            }
        }
        AppContextDropdown(
            expanded = showMenu,
            onDismiss = { showMenu = false },
            onLaunch = onLaunch,
            onPinDesktop = onPinDesktop,
            onPinTaskbar = onPinTaskbar,
            onAppInfo = onAppInfo
        )
    }
}

@Composable
private fun AppContextDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onLaunch: (Boolean?) -> Unit,
    onPinDesktop: () -> Unit,
    onPinTaskbar: () -> Unit,
    onAppInfo: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .background(tokens.micaElevated)
            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(8.dp))
    ) {
        DropdownMenuItem(
            text = { Text("Open in Floating Window", color = tokens.textPrimary, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.PictureInPictureAlt, null, tint = SemanticSuccess, modifier = Modifier.size(18.dp)) },
            onClick = { onDismiss(); onLaunch(true) }
        )
        DropdownMenuItem(
            text = { Text("Open Fullscreen", color = tokens.textPrimary, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.OpenInFull, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) },
            onClick = { onDismiss(); onLaunch(false) }
        )
        DropdownMenuItem(
            text = { Text("Pin to Desktop", color = tokens.textPrimary, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.AddToHomeScreen, null, tint = tokens.accent, modifier = Modifier.size(18.dp)) },
            onClick = { onDismiss(); onPinDesktop() }
        )
        DropdownMenuItem(
            text = { Text("Pin to Taskbar", color = tokens.textPrimary, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.PushPin, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) },
            onClick = { onDismiss(); onPinTaskbar() }
        )
        DropdownMenuItem(
            text = { Text("App Info", color = tokens.textPrimary, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Info, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) },
            onClick = { onDismiss(); onAppInfo() }
        )
    }
}
