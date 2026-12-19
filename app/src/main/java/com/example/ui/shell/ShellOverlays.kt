package com.example.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ShellPreferences
import com.example.data.ShellStyle
import com.example.launcher.AppDynamicShortcut
import com.example.launcher.InstalledAppInfo
import com.example.launcher.ShortcutCreatorInfo
import com.example.system.SystemTelemetry
import com.example.ui.components.BuiltInAppBadge
import com.example.ui.components.DrawableIconImage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinDeckTokens
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.ui.viewmodel.FloatingWindowState
import com.example.ui.viewmodel.SnapLayout
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun QuickSettingsFlyout(
    prefs: ShellPreferences,
    telemetry: SystemTelemetry,
    isDefaultHome: Boolean,
    onToggleFreeform: () -> Unit,
    onToggleShellStyle: () -> Unit,
    onToggleClockWidget: () -> Unit,
    onMicaOpacityChange: (Float) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onRefreshApps: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    val shape = RoundedCornerShape(tokens.panelCornerRadius)

    Column(
        modifier = modifier
            .width(340.dp)
            .shadow(24.dp, shape)
            .clip(shape)
            .background(tokens.micaElevated)
            .border(1.dp, tokens.borderSubtle, shape)
            .padding(16.dp)
            .testTag("quick_settings_flyout")
    ) {
        Text("Quick Settings", color = tokens.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickTile(
                title = "Floating Apps",
                subtitle = if (prefs.launchExternalInFreeform) "Freeform On" else "Fullscreen",
                icon = Icons.Default.PictureInPictureAlt,
                active = prefs.launchExternalInFreeform,
                onClick = onToggleFreeform,
                modifier = Modifier.weight(1f)
            )
            QuickTile(
                title = if (prefs.shellStyle == ShellStyle.WINDOWS_11) "Windows 11" else "Windows 10",
                subtitle = "Switch Shell",
                icon = Icons.Default.SwapHoriz,
                active = true,
                onClick = onToggleShellStyle,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickTile(
                title = "Clock Widget",
                subtitle = if (prefs.showDesktopClockWidget) "Visible" else "Hidden",
                icon = Icons.Default.AccessTime,
                active = prefs.showDesktopClockWidget,
                onClick = onToggleClockWidget,
                modifier = Modifier.weight(1f)
            )
            QuickTile(
                title = "Home Launcher",
                subtitle = if (isDefaultHome) "Active Default" else "Set Default",
                icon = Icons.Default.Home,
                active = isDefaultHome,
                onClick = onOpenHomeSettings,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mica Glass Opacity", color = tokens.textSecondary, fontSize = 12.sp)
            Text(
                "${(prefs.micaOpacity * 100).roundToInt()}%",
                color = tokens.accent,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp
            )
        }
        Slider(
            value = prefs.micaOpacity,
            onValueChange = onMicaOpacityChange,
            valueRange = 0.65f..0.98f,
            colors = SliderDefaults.colors(
                thumbColor = tokens.accent,
                activeTrackColor = tokens.accent
            )
        )

        HorizontalDivider(color = tokens.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                    contentDescription = null,
                    tint = if (telemetry.isCharging) SemanticSuccess else tokens.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "${telemetry.batteryPercent}% • ${telemetry.networkLabel}",
                    color = tokens.textSecondary,
                    fontSize = 12.sp
                )
            }
            Row {
                IconButton(onClick = onRefreshApps) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh apps", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "All settings", tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    val shape = RoundedCornerShape(tokens.controlCornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (active) tokens.accent.copy(alpha = 0.22f) else tokens.micaCard)
            .border(1.dp, if (active) tokens.accent.copy(alpha = 0.65f) else tokens.borderSubtle, shape)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (active) tokens.accent else tokens.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(title, color = tokens.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        Text(subtitle, color = tokens.textSecondary, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
fun CalendarFlyout(
    telemetry: SystemTelemetry,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    val shape = RoundedCornerShape(tokens.panelCornerRadius)
    val cal = remember { Calendar.getInstance() }
    val todayDay = remember { cal.get(Calendar.DAY_OF_MONTH) }
    val monthHeader = remember { SimpleDateFormat("MMMM yyyy", Locale.US).format(Date()) }
    val fullDate = remember { SimpleDateFormat("EEEE, MMMM d", Locale.US).format(Date()) }

    val daysInMonth = remember { cal.getActualMaximum(Calendar.DAY_OF_MONTH) }
    val firstDayOffset = remember {
        val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
        c.get(Calendar.DAY_OF_WEEK) - 1
    }

    Column(
        modifier = modifier
            .width(320.dp)
            .shadow(24.dp, shape)
            .clip(shape)
            .background(tokens.micaElevated)
            .border(1.dp, tokens.borderSubtle, shape)
            .padding(16.dp)
            .testTag("calendar_flyout")
    ) {
        Text(fullDate, color = tokens.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(monthHeader, color = tokens.accent, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa").forEach { wd ->
                Text(
                    text = wd,
                    color = tokens.textMuted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        val totalCells = firstDayOffset + daysInMonth
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (c in 0 until 7) {
                    val dayNum = r * 7 + c - firstDayOffset + 1
                    val isToday = dayNum == todayDay
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(if (isToday) tokens.accent else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        if (dayNum in 1..daysInMonth) {
                            Text(
                                text = dayNum.toString(),
                                color = if (isToday) tokens.onAccent else tokens.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = tokens.borderSubtle, modifier = Modifier.padding(vertical = 10.dp))
        Text(
            text = "System: RAM ${telemetry.usedRamMb}/${telemetry.totalRamMb} MB • Storage ${String.format(Locale.US, "%.1f", telemetry.freeStorageGb)} GB free",
            color = tokens.textSecondary,
            fontSize = 11.sp,
            fontFamily = JetBrainsMonoFontFamily
        )
    }
}

@Composable
fun TaskViewOverlay(
    windows: List<FloatingWindowState>,
    onFocusWindow: (String) -> Unit,
    onSnapWindow: (String, SnapLayout) -> Unit,
    onCloseWindow: (String) -> Unit,
    onCloseAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC060912))
            .clickable(onClick = onDismiss)
            .padding(24.dp)
            .testTag("task_view_overlay")
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Task View", color = tokens.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text("${windows.size} active desktop windows", color = tokens.textSecondary, fontSize = 12.sp)
            }
            Row {
                if (windows.isNotEmpty()) {
                    TextButton(onClick = onCloseAll) {
                        Text("Close All", color = SemanticDanger)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Task View", tint = tokens.textPrimary)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (windows.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No open floating windows. Launch any app from Desktop or Start Menu.", color = tokens.textSecondary, fontSize = 14.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 230.dp),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(windows, key = { it.id }) { win ->
                    val shape = RoundedCornerShape(12.dp)
                    Column(
                        modifier = Modifier
                            .clip(shape)
                            .background(tokens.micaElevated)
                            .border(1.dp, tokens.borderFocused, shape)
                            .clickable {
                                onFocusWindow(win.id)
                                onDismiss()
                            }
                            .padding(14.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                BuiltInAppBadge(appId = win.appId, size = 24.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    win.title,
                                    color = tokens.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onCloseWindow(win.id) }) {
                                Icon(Icons.Default.Close, contentDescription = "Close window", tint = SemanticDanger, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (win.isMinimized) "Minimized" else if (win.isMaximized) "Maximized" else "${win.widthDp.roundToInt()} × ${win.heightDp.roundToInt()} dp",
                            color = tokens.textMuted,
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { onSnapWindow(win.id, SnapLayout.LEFT_HALF); onDismiss() }) {
                                Icon(Icons.Default.ViewSidebar, null, tint = tokens.accent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Snap Left", color = tokens.accent, fontSize = 11.sp)
                            }
                            TextButton(onClick = { onSnapWindow(win.id, SnapLayout.RIGHT_HALF); onDismiss() }) {
                                Text("Snap Right", color = tokens.accent, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShortcutPickerOverlay(
    shortcutCreators: List<ShortcutCreatorInfo>,
    publishedShortcuts: List<AppDynamicShortcut>,
    installedApps: List<InstalledAppInfo>,
    hasShortcutHostPermission: Boolean,
    onLaunchCreator: (ShortcutCreatorInfo) -> Unit,
    onPinDynamicShortcut: (AppDynamicShortcut) -> Unit,
    onPinAndroidApp: (InstalledAppInfo) -> Unit,
    onCreateWebLink: (String, String) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var webTitle by remember { mutableStateOf("") }
    var webUrl by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x9904070E))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(14.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .shadow(28.dp, shape)
                .clip(shape)
                .background(tokens.micaElevated)
                .border(1.dp, tokens.borderFocused, shape)
                .clickable(enabled = false) {}
                .padding(18.dp)
                .testTag("shortcut_picker_overlay")
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Add App & Emulator Shortcuts", color = tokens.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Pin Winlator, Bannerlator, RetroArch games or Android apps", color = tokens.textSecondary, fontSize = 11.sp)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = tokens.textSecondary)
                }
            }

            Spacer(Modifier.height(10.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = tokens.accent
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Creators (${shortcutCreators.size})", fontSize = 12.sp) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("App Shortcuts (${publishedShortcuts.size})", fontSize = 12.sp) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("All Apps", fontSize = 12.sp) })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Web Link", fontSize = 12.sp) })
            }

            Spacer(Modifier.height(10.dp))

            when (selectedTab) {
                0 -> {
                    Text(
                        text = "Tip: Winlator / Bannerlator also automatically send game icons to WinDeck when you tap \"Add to Home screen\" inside the emulator while WinDeck is your Default Home Launcher.",
                        color = tokens.textSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.micaCard)
                            .padding(10.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    if (shortcutCreators.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("No apps exposing legacy CREATE_SHORTCUT activities were found on this device.", color = tokens.textMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    } else {
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(shortcutCreators, key = { "${it.packageName}/${it.activityName}" }) { creator ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(tokens.micaCard.copy(alpha = 0.6f))
                                        .clickable { onLaunchCreator(creator) }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DrawableIconImage(drawable = creator.icon, contentDescription = creator.label, size = 34.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(creator.label, color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text(creator.packageName, color = tokens.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("Pick", color = tokens.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (!hasShortcutHostPermission) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.micaCard)
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Set WinDeck as Default Home Launcher", color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Android only reveals dynamic game & app shortcuts (like Winlator containers) to the active default Home Launcher.",
                                color = tokens.textSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onOpenHomeSettings,
                                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent)
                            ) {
                                Text("Open Default Home Settings")
                            }
                        }
                    } else if (publishedShortcuts.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("No published dynamic shortcuts found yet.", color = tokens.textMuted, fontSize = 12.sp)
                        }
                    } else {
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(publishedShortcuts, key = { "${it.packageName}_${it.shortcutId}" }) { sc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(tokens.micaCard.copy(alpha = 0.6f))
                                        .clickable { onPinDynamicShortcut(sc); onDismiss() }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DrawableIconImage(drawable = sc.icon, contentDescription = sc.label, size = 34.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(sc.label, color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text(sc.packageName, color = tokens.textMuted, fontSize = 11.sp)
                                    }
                                    Icon(Icons.Default.AddToHomeScreen, contentDescription = "Pin", tint = SemanticSuccess, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
                2 -> {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Filter installed apps...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val filtered = remember(installedApps, search) {
                        if (search.isBlank()) installedApps
                        else installedApps.filter { it.label.contains(search, ignoreCase = true) }
                    }
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(filtered, key = { "${it.packageName}/${it.activityName}" }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.micaCard.copy(alpha = 0.6f))
                                    .clickable { onPinAndroidApp(app); onDismiss() }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DrawableIconImage(drawable = app.icon, contentDescription = app.label, size = 32.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(app.label, color = tokens.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text("Pin", color = tokens.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                else -> {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = webTitle,
                            onValueChange = { webTitle = it },
                            label = { Text("Shortcut Title") },
                            placeholder = { Text("e.g. GitHub") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = webUrl,
                            onValueChange = { webUrl = it },
                            label = { Text("Website URL") },
                            placeholder = { Text("https://github.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (webUrl.isNotBlank()) {
                                    onCreateWebLink(webTitle, webUrl)
                                    onDismiss()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Add Web Shortcut to Desktop")
                        }
                    }
                }
            }
        }
    }
}
