package com.example.ui.shell

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BuiltInAppId
import com.example.data.DesktopItemEntity
import com.example.data.DesktopItemType
import com.example.data.ShellPreferences
import com.example.data.ShellStyle
import com.example.data.WallpaperPreset
import com.example.system.SystemTelemetry
import com.example.ui.components.DesktopItemVisualIcon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinDeckTokens
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DesktopWallpaperBackground(
    prefs: ShellPreferences,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    Box(modifier = modifier.fillMaxSize().background(ObsidianCanvas)) {
        when (prefs.wallpaperPreset) {
            WallpaperPreset.BLOOM_DARK -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_bloom_dark),
                    contentDescription = "Dark Bloom Wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            WallpaperPreset.AURORA_DARK -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_aurora_dark),
                    contentDescription = "Fluent Aurora Wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            WallpaperPreset.CUSTOM -> {
                val customBmp = remember(prefs.customWallpaperUri) {
                    prefs.customWallpaperUri?.takeIf { File(it).exists() }?.let { path ->
                        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                    }
                }
                if (customBmp != null) {
                    Image(
                        bitmap = customBmp,
                        contentDescription = "Custom Wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_bloom_dark),
                        contentDescription = "Default Dark Bloom Wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            WallpaperPreset.OBSIDIAN_MESH -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.accentDeep.copy(alpha = 0.42f),
                                Color(0xFF0C1220),
                                Color(0xFF06090F)
                            ),
                            center = Offset(size.width * 0.65f, size.height * 0.35f),
                            radius = size.maxDimension * 0.85f
                        )
                    )
                    val step = 48.dp.toPx()
                    val gridColor = Color.White.copy(alpha = 0.045f)
                    var x = 0f
                    while (x < size.width) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                }
            }
        }
        // Subtle edge vignette for crisp desktop icon legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x22000000),
                            Color.Transparent,
                            Color(0x44000000)
                        )
                    )
                )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopCanvasLayer(
    items: List<DesktopItemEntity>,
    prefs: ShellPreferences,
    telemetry: SystemTelemetry,
    recycleBinCount: Int,
    onViewportChanged: (Float, Float) -> Unit,
    onEmptyTap: () -> Unit,
    onOpenItem: (DesktopItemEntity, Boolean?) -> Unit,
    onMoveItem: (Long, Int, Int) -> Unit,
    onPinToTaskbar: (DesktopItemEntity) -> Unit,
    onRequestRename: (DesktopItemEntity) -> Unit,
    onDeleteItem: (DesktopItemEntity) -> Unit,
    onAppInfo: (String) -> Unit,
    onRequestNewFolder: () -> Unit,
    onRequestNewTextFile: () -> Unit,
    onRequestNewShortcut: () -> Unit,
    onRequestNewWebLink: () -> Unit,
    onToggleShellStyle: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTaskManager: () -> Unit,
    onRefreshApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    val density = LocalDensity.current
    var showDesktopMenu by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onEmptyTap() },
                    onLongPress = {
                        onEmptyTap()
                        showDesktopMenu = true
                    }
                )
            }
            .testTag("desktop_canvas")
    ) {
        val widthDp = maxWidth.value
        val heightDp = maxHeight.value

        LaunchedEffect(widthDp, heightDp) {
            onViewportChanged(widthDp, heightDp)
        }

        val cellW = (88f * prefs.iconScale).coerceIn(76f, 112f)
        val cellH = (98f * prefs.iconScale).coerceIn(86f, 122f)
        val maxCols = (widthDp / cellW).toInt().coerceAtLeast(3)
        val maxRows = (heightDp / cellH).toInt().coerceAtLeast(3)

        // Desktop icons grid
        items.forEach { item ->
            val clampedCol = item.gridCol.coerceIn(0, maxCols - 1)
            val clampedRow = item.gridRow.coerceIn(0, maxRows - 1)
            DesktopIconNode(
                item = item,
                col = clampedCol,
                row = clampedRow,
                cellWDp = cellW,
                cellHDp = cellH,
                maxCols = maxCols,
                maxRows = maxRows,
                iconScale = prefs.iconScale,
                recycleBinCount = recycleBinCount,
                onOpen = { forceFreeform -> onOpenItem(item, forceFreeform) },
                onMoved = { newCol, newRow -> onMoveItem(item.id, newCol, newRow) },
                onPinToTaskbar = { onPinToTaskbar(item) },
                onRename = { onRequestRename(item) },
                onDelete = { onDeleteItem(item) },
                onAppInfo = { item.packageName?.let(onAppInfo) }
            )
        }

        // Top-right Ambient Desktop Telemetry & Clock Widget (shown when wide enough)
        if (prefs.showDesktopClockWidget && widthDp >= 480f) {
            DesktopTelemetryWidget(
                telemetry = telemetry,
                shellStyle = prefs.shellStyle,
                onClick = onOpenTaskManager,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp, end = 20.dp)
            )
        }

        // Desktop Empty-Space Context Menu (Windows Right-Click Menu)
        Box(modifier = Modifier.align(Alignment.Center)) {
            DropdownMenu(
                expanded = showDesktopMenu,
                onDismissRequest = { showDesktopMenu = false },
                modifier = Modifier
                    .background(tokens.micaElevated)
                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(tokens.controlCornerRadius))
            ) {
                DropdownMenuItem(
                    text = { Text("New Folder", color = tokens.textPrimary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.CreateNewFolder, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp)) },
                    onClick = { showDesktopMenu = false; onRequestNewFolder() }
                )
                DropdownMenuItem(
                    text = { Text("New Text Document", color = tokens.textPrimary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Description, null, tint = tokens.accent, modifier = Modifier.size(18.dp)) },
                    onClick = { showDesktopMenu = false; onRequestNewTextFile() }
                )
                DropdownMenuItem(
                    text = { Text("Add App / Game Shortcut...", color = tokens.textPrimary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.AddToHomeScreen, null, tint = SemanticSuccess, modifier = Modifier.size(18.dp)) },
                    onClick = { showDesktopMenu = false; onRequestNewShortcut() }
                )
                DropdownMenuItem(
                    text = { Text("New Web Shortcut...", color = tokens.textPrimary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Language, null, tint = Color(0xFF22D3EE), modifier = Modifier.size(18.dp)) },
                    onClick = { showDesktopMenu = false; onRequestNewWebLink() }
                )
                HorizontalDivider(color = tokens.borderSubtle)
                DropdownMenuItem(
                    text = {
                        Text(
                            if (prefs.shellStyle == ShellStyle.WINDOWS_11) "Switch to Windows 10 Style" else "Switch to Windows 11 Style",
                            color = tokens.textPrimary,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.SwapHoriz, null, tint = tokens.accent, modifier = Modifier.size(18.dp)) },
                    onClick = { showDesktopMenu = false; onToggleShellStyle() }
                )
                DropdownMenuItem(
                    text = { Text("Refresh Apps & Shortcuts", color = tokens.textPrimary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Refresh, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) },
                    onClick = { showDesktopMenu = false; onRefreshApps() }
                )
                DropdownMenuItem(
                    text = { Text("Personalize", color = tokens.textPrimary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Settings, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) },
                    onClick = { showDesktopMenu = false; onOpenSettings() }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DesktopIconNode(
    item: DesktopItemEntity,
    col: Int,
    row: Int,
    cellWDp: Float,
    cellHDp: Float,
    maxCols: Int,
    maxRows: Int,
    iconScale: Float,
    recycleBinCount: Int,
    onOpen: (Boolean?) -> Unit,
    onMoved: (Int, Int) -> Unit,
    onPinToTaskbar: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onAppInfo: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    val density = LocalDensity.current
    var dragX by remember(item.id, col) { mutableFloatStateOf(0f) }
    var dragY by remember(item.id, row) { mutableFloatStateOf(0f) }
    var isDragging by remember(item.id) { mutableStateOf(false) }
    var showMenu by remember(item.id) { mutableStateOf(false) }

    val baseXPx = with(density) { (12f + col * cellWDp).dp.toPx() }
    val baseYPx = with(density) { (12f + row * cellHDp).dp.toPx() }
    val cellWPx = with(density) { cellWDp.dp.toPx() }
    val cellHPx = with(density) { cellHDp.dp.toPx() }

    val isExternal = item.type == DesktopItemType.ANDROID_APP.name ||
        item.type == DesktopItemType.PINNED_SHORTCUT.name ||
        item.type == DesktopItemType.LEGACY_SHORTCUT.name
    val isBuiltIn = item.type == DesktopItemType.BUILT_IN_APP.name

    val displayTitle = if (item.builtInAppId == BuiltInAppId.RECYCLE_BIN.name && recycleBinCount > 0) {
        "${item.title} ($recycleBinCount)"
    } else {
        item.title
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (baseXPx + dragX).roundToInt(),
                    y = (baseYPx + dragY).roundToInt()
                )
            }
            .width(cellWDp.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isDragging) tokens.accent.copy(alpha = 0.28f) else Color.Transparent
            )
            .border(
                width = if (isDragging) 1.dp else 0.dp,
                color = if (isDragging) tokens.accent else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .pointerInput(item.id, col, row, maxCols, maxRows) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { isDragging = true },
                    onDragEnd = {
                        val targetCol = ((baseXPx + dragX) / cellWPx).roundToInt().coerceIn(0, maxCols - 1)
                        val targetRow = ((baseYPx + dragY) / cellHPx).roundToInt().coerceIn(0, maxRows - 1)
                        isDragging = false
                        dragX = 0f
                        dragY = 0f
                        if (targetCol != col || targetRow != row) {
                            onMoved(targetCol, targetRow)
                        } else {
                            showMenu = true
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragX = 0f
                        dragY = 0f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragX += amount.x
                        dragY += amount.y
                    }
                )
            }
            .combinedClickable(
                onClick = { onOpen(null) },
                onLongClick = { showMenu = true }
            )
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag("desktop_icon_${item.id}"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DesktopItemVisualIcon(
                item = item,
                size = (46f * iconScale).dp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = displayTitle,
                color = Color.White,
                fontSize = (11.5f * iconScale.coerceAtMost(1.1f)).sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color(0xEE000000),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                )
            )
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier
                .background(tokens.micaElevated)
                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(tokens.controlCornerRadius))
        ) {
            DropdownMenuItem(
                text = { Text("Open", color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                leadingIcon = { Icon(Icons.Default.OpenInNew, null, tint = tokens.accent, modifier = Modifier.size(18.dp)) },
                onClick = { showMenu = false; onOpen(null) }
            )
            if (isExternal) {
                DropdownMenuItem(
                    text = { Text("Open in Floating Window", color = tokens.textPrimary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.PictureInPictureAlt, null, tint = SemanticSuccess, modifier = Modifier.size(18.dp)) },
                    onClick = { showMenu = false; onOpen(true) }
                )
                DropdownMenuItem(
                    text = { Text("Open Fullscreen", color = tokens.textPrimary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.OpenInFull, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) },
                    onClick = { showMenu = false; onOpen(false) }
                )
            }
            DropdownMenuItem(
                text = { Text("Pin to Taskbar", color = tokens.textPrimary, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.PushPin, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) },
                onClick = { showMenu = false; onPinToTaskbar() }
            )
            DropdownMenuItem(
                text = { Text("Rename", color = tokens.textPrimary, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) },
                onClick = { showMenu = false; onRename() }
            )
            if (item.packageName != null) {
                DropdownMenuItem(
                    text = { Text("App Info", color = tokens.textPrimary, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Info, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) },
                    onClick = { showMenu = false; onAppInfo() }
                )
            }
            if (!isBuiltIn) {
                HorizontalDivider(color = tokens.borderSubtle)
                DropdownMenuItem(
                    text = { Text("Remove from Desktop", color = SemanticDanger, fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = SemanticDanger, modifier = Modifier.size(18.dp)) },
                    onClick = { showMenu = false; onDelete() }
                )
            }
        }
    }
}

@Composable
private fun DesktopTelemetryWidget(
    telemetry: SystemTelemetry,
    shellStyle: ShellStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeText = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.US).format(Date(nowMs)) }
    val dateText = remember(nowMs) { SimpleDateFormat("EEEE, MMM d", Locale.US).format(Date(nowMs)) }
    val shape = RoundedCornerShape(tokens.panelCornerRadius)

    Column(
        modifier = modifier
            .clip(shape)
            .background(tokens.micaSurface.copy(alpha = 0.65f))
            .border(1.dp, tokens.borderSubtle, shape)
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = timeText,
            color = tokens.textPrimary,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = dateText,
            color = tokens.textSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RAM ${(telemetry.ramUsagePercent * 100).roundToInt()}%",
                color = tokens.accent,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp
            )
            Text(
                text = "BAT ${telemetry.batteryPercent}%",
                color = if (telemetry.isCharging) SemanticSuccess else tokens.textSecondary,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp
            )
            Text(
                text = if (shellStyle == ShellStyle.WINDOWS_11) "WIN 11" else "WIN 10",
                color = tokens.textMuted,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp
            )
        }
    }
}
