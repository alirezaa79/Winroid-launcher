package com.example.ui.shell

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BuiltInAppId
import com.example.data.ShellPreferences
import com.example.data.ShellStyle
import com.example.data.TaskbarPinEntity
import com.example.system.SystemTelemetry
import com.example.ui.components.BuiltInAppBadge
import com.example.ui.components.DrawableIconImage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinDeckTokens
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.ui.viewmodel.FloatingWindowState
import com.example.ui.viewmodel.ShellOverlay
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WinDeckTaskbar(
    prefs: ShellPreferences,
    taskbarPins: List<TaskbarPinEntity>,
    openWindows: List<FloatingWindowState>,
    activeWindowId: String?,
    activeOverlay: ShellOverlay,
    telemetry: SystemTelemetry,
    onStartClick: () -> Unit,
    onSearchClick: () -> Unit,
    onTaskViewClick: () -> Unit,
    onPinClick: (TaskbarPinEntity) -> Unit,
    onUnpin: (Long) -> Unit,
    onWindowClick: (FloatingWindowState) -> Unit,
    onToggleFreeform: () -> Unit,
    onQuickSettingsClick: () -> Unit,
    onClockClick: () -> Unit,
    onShowDesktopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    val isWin11 = prefs.shellStyle == ShellStyle.WINDOWS_11

    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val clockStr = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.US).format(Date(nowMs)) }
    val dateStr = remember(nowMs) { SimpleDateFormat("M/d/yyyy", Locale.US).format(Date(nowMs)) }

    // Running windows whose builtInAppId is not pinned on taskbar (e.g. Folder View or Recycle Bin)
    val pinnedBuiltInIds = remember(taskbarPins) { taskbarPins.mapNotNull { it.builtInAppId }.toSet() }
    val unpinnedRunningWindows = remember(openWindows, pinnedBuiltInIds) {
        openWindows.filter { it.appId.name !in pinnedBuiltInIds }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.micaSurface.copy(alpha = (prefs.micaOpacity + 0.04f).coerceAtMost(0.96f)))
            .navigationBarsPadding()
            .testTag("windeck_taskbar")
    ) {
        // Specular top border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(tokens.borderSubtle)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isWin11) {
                // Windows 11 Left Balancing Pill (Freeform Mode Quick Indicator)
                FreeformStatusChip(
                    enabled = prefs.launchExternalInFreeform,
                    onClick = onToggleFreeform
                )
            }

            // Center (Win 11) or Left (Win 10) Taskbar Dock
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = if (isWin11) Arrangement.Center else Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Start Button
                TaskbarStartButton(
                    isActive = activeOverlay == ShellOverlay.START_MENU,
                    isWin11 = isWin11,
                    onClick = onStartClick
                )

                Spacer(modifier = Modifier.width(4.dp))

                // Search Button (Win 10 gets an inline Search bar; Win 11 gets a clean icon)
                if (!isWin11) {
                    Row(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF283040))
                            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(4.dp))
                            .clickable(onClick = onSearchClick)
                            .padding(horizontal = 12.dp)
                            .testTag("taskbar_search_bar"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Type here to search",
                            color = tokens.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                } else {
                    IconButton(
                        onClick = onSearchClick,
                        modifier = Modifier.testTag("taskbar_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = if (activeOverlay == ShellOverlay.SEARCH) tokens.accent else tokens.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Task View (Multitasking Overview)
                IconButton(
                    onClick = onTaskViewClick,
                    modifier = Modifier.testTag("taskbar_task_view_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewCarousel,
                        contentDescription = "Task View",
                        tint = if (activeOverlay == ShellOverlay.TASK_VIEW) tokens.accent else tokens.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Pinned Taskbar Apps
                taskbarPins.forEach { pin ->
                    val matchingWindow = pin.builtInAppId?.let { id ->
                        openWindows.filter { it.appId.name == id }.maxByOrNull { it.zIndex }
                    }
                    val isRunning = matchingWindow != null
                    val isFocused = matchingWindow != null && matchingWindow.id == activeWindowId && !matchingWindow.isMinimized

                    TaskbarPinButton(
                        pin = pin,
                        isRunning = isRunning,
                        isFocused = isFocused,
                        isWin11 = isWin11,
                        onClick = { onPinClick(pin) },
                        onUnpin = { onUnpin(pin.id) }
                    )
                }

                // Running unpinned windows (e.g. Recycle Bin or Desktop Folders)
                unpinnedRunningWindows.forEach { win ->
                    val isFocused = win.id == activeWindowId && !win.isMinimized
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(tokens.controlCornerRadius))
                            .background(if (isFocused) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { onWindowClick(win) },
                        contentAlignment = Alignment.Center
                    ) {
                        BuiltInAppBadge(appId = win.appId, size = 28.dp)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 3.dp)
                                .size(width = if (isFocused) 18.dp else 8.dp, height = 3.dp)
                                .clip(CircleShape)
                                .background(if (isFocused) tokens.accent else tokens.textSecondary)
                        )
                    }
                }
            }

            // Right System Tray
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!isWin11) {
                    FreeformStatusChip(
                        enabled = prefs.launchExternalInFreeform,
                        onClick = onToggleFreeform
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }

                // Quick Settings Pill (Wi-Fi + Battery)
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(tokens.controlCornerRadius))
                        .background(
                            if (activeOverlay == ShellOverlay.QUICK_SETTINGS) Color.White.copy(alpha = 0.14f)
                            else Color.Transparent
                        )
                        .clickable(onClick = onQuickSettingsClick)
                        .padding(horizontal = 10.dp)
                        .testTag("taskbar_quick_settings_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (telemetry.isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = "Network status",
                        tint = if (telemetry.isOnline) tokens.textPrimary else tokens.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                            contentDescription = "Battery status",
                            tint = if (telemetry.isCharging) SemanticSuccess else tokens.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            color = tokens.textPrimary,
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }

                // Clock & Date Pill
                Column(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(tokens.controlCornerRadius))
                        .background(
                            if (activeOverlay == ShellOverlay.CALENDAR) Color.White.copy(alpha = 0.14f)
                            else Color.Transparent
                        )
                        .clickable(onClick = onClockClick)
                        .padding(horizontal = 10.dp)
                        .testTag("taskbar_clock_button"),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = clockStr,
                        color = tokens.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                    Text(
                        text = dateStr,
                        color = tokens.textSecondary,
                        fontSize = 10.sp
                    )
                }

                // Classic Windows "Show Desktop" edge button
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(48.dp)
                        .clickable(onClick = onShowDesktopClick)
                        .padding(vertical = 10.dp)
                        .testTag("taskbar_show_desktop_button"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(tokens.borderSubtle)
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskbarStartButton(
    isActive: Boolean,
    isWin11: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(tokens.controlCornerRadius))
            .background(if (isActive) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag("taskbar_start_button"),
        contentAlignment = Alignment.Center
    ) {
        // 4-pane luminous Windows grid emblem
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(if (isWin11) 2.dp else 0.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF7AD7FF), tokens.accent)))
                )
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(if (isWin11) 2.dp else 0.dp))
                        .background(Brush.linearGradient(listOf(tokens.accent, tokens.accentDeep)))
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(if (isWin11) 2.dp else 0.dp))
                        .background(Brush.linearGradient(listOf(tokens.accent, tokens.accentDeep)))
                )
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(if (isWin11) 2.dp else 0.dp))
                        .background(Brush.linearGradient(listOf(tokens.accentDeep, Color(0xFF005A9E))))
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskbarPinButton(
    pin: TaskbarPinEntity,
    isRunning: Boolean,
    isFocused: Boolean,
    isWin11: Boolean,
    onClick: () -> Unit,
    onUnpin: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(tokens.controlCornerRadius))
            .background(
                when {
                    isFocused -> Color.White.copy(alpha = 0.15f)
                    isRunning -> Color.White.copy(alpha = 0.06f)
                    else -> Color.Transparent
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showMenu = true }
            )
            .testTag("taskbar_pin_${pin.id}"),
        contentAlignment = Alignment.Center
    ) {
        if (pin.builtInAppId != null) {
            val appId = runCatching { BuiltInAppId.valueOf(pin.builtInAppId) }.getOrNull() ?: BuiltInAppId.FILE_EXPLORER
            BuiltInAppBadge(appId = appId, size = 28.dp)
        } else {
            val diskBmp = remember(pin.iconPath) {
                pin.iconPath?.takeIf { File(it).exists() }?.let {
                    runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull()
                }
            }
            if (diskBmp != null) {
                Image(
                    bitmap = diskBmp,
                    contentDescription = pin.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                val drawable = remember(pin.packageName) {
                    pin.packageName?.let { runCatching { context.packageManager.getApplicationIcon(it) }.getOrNull() }
                }
                DrawableIconImage(drawable = drawable, contentDescription = pin.title, size = 28.dp)
            }
        }

        if (isRunning) {
            val indicatorWidth = when {
                !isWin11 -> if (isFocused) 34.dp else 22.dp
                isFocused -> 16.dp
                else -> 6.dp
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (isWin11) 3.dp else 0.dp)
                    .size(width = indicatorWidth, height = 3.dp)
                    .clip(if (isWin11) CircleShape else RoundedCornerShape(0.dp))
                    .background(if (isFocused) tokens.accent else tokens.textSecondary)
            )
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier.background(tokens.micaElevated)
        ) {
            DropdownMenuItem(
                text = { Text("Unpin ${pin.title}", color = SemanticDanger, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Delete, null, tint = SemanticDanger, modifier = Modifier.size(16.dp)) },
                onClick = { showMenu = false; onUnpin() }
            )
        }
    }
}

@Composable
private fun FreeformStatusChip(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(tokens.controlCornerRadius))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag("taskbar_freeform_toggle"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (enabled) tokens.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
                .border(
                    1.dp,
                    if (enabled) tokens.accent.copy(alpha = 0.5f) else tokens.borderSubtle,
                    RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.PictureInPictureAlt,
                contentDescription = "Floating window mode",
                tint = if (enabled) tokens.accent else tokens.textMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (enabled) "Float" else "Full",
                color = if (enabled) tokens.accent else tokens.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
