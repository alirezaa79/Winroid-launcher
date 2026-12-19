package com.example.ui.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.InstalledAppInfo
import com.example.system.SystemTelemetry
import com.example.ui.components.BuiltInAppBadge
import com.example.ui.components.DrawableIconImage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinDeckTokens
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning
import com.example.ui.viewmodel.FloatingWindowState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TaskManagerApp(
    telemetry: SystemTelemetry,
    openWindows: List<FloatingWindowState>,
    installedApps: List<InstalledAppInfo>,
    onFocusWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onLaunchApp: (InstalledAppInfo, Boolean) -> Unit,
    onAppInfo: (String) -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var pkgSearch by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().testTag("task_manager_app")) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color(0x28000000),
            contentColor = tokens.accent
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Performance", fontSize = 12.sp) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Processes (${openWindows.size})", fontSize = 12.sp) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Apps (${installedApps.size})", fontSize = 12.sp) })
        }

        when (selectedTab) {
            0 -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TelemetryGraphCard(
                            title = "Memory (RAM)",
                            primaryValue = "${(telemetry.ramUsagePercent * 100).roundToInt()}%",
                            detail = "${telemetry.usedRamMb} / ${telemetry.totalRamMb} MB",
                            history = telemetry.ramHistory,
                            lineColor = tokens.accent,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryGraphCard(
                            title = "CPU Activity",
                            primaryValue = "${(telemetry.cpuLoadEstimate * 100).roundToInt()}%",
                            detail = "${telemetry.cpuCores} Cores" + if (telemetry.cpuFreqMhz > 0) " • ${telemetry.cpuFreqMhz} MHz" else "",
                            history = telemetry.cpuHistory,
                            lineColor = Color(0xFFA78BFA),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Storage Card
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.micaCard)
                                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text("Internal Storage", color = tokens.textSecondary, fontSize = 12.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f GB / %.1f GB", telemetry.usedStorageGb, telemetry.totalStorageGb),
                                color = tokens.textPrimary,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { telemetry.storageUsagePercent },
                                color = if (telemetry.storageUsagePercent > 0.85f) SemanticDanger else SemanticSuccess,
                                trackColor = Color(0x33FFFFFF),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f GB available", telemetry.freeStorageGb),
                                color = tokens.textMuted,
                                fontSize = 11.sp
                            )
                        }

                        // Battery & Device Card
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.micaCard)
                                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                                    contentDescription = null,
                                    tint = if (telemetry.isCharging) SemanticSuccess else if (telemetry.batteryPercent < 20) SemanticWarning else tokens.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Power & Network", color = tokens.textSecondary, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${telemetry.batteryPercent}%  •  ${String.format(Locale.US, "%.1f°C", telemetry.batteryTempC)}",
                                color = tokens.textPrimary,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${if (telemetry.isCharging) "Charging" else "On Battery"} • ${telemetry.networkLabel}",
                                color = tokens.textMuted,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${telemetry.deviceName} • ${telemetry.androidVersion}",
                                color = tokens.textMuted,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(openWindows, key = { it.id }) { win ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.micaCard)
                                .clickable { onFocusWindow(win.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BuiltInAppBadge(appId = win.appId, size = 26.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(win.title, color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (win.isMinimized) "Suspended (Minimized)" else "Running • ${win.widthDp.roundToInt()}×${win.heightDp.roundToInt()}dp",
                                    color = if (win.isMinimized) tokens.textMuted else SemanticSuccess,
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                            }
                            TextButton(onClick = { onFocusWindow(win.id) }) {
                                Text("Focus", color = tokens.accent, fontSize = 12.sp)
                            }
                            IconButton(onClick = { onCloseWindow(win.id) }) {
                                Icon(Icons.Default.Close, contentDescription = "End Task", tint = SemanticDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            else -> {
                Column(Modifier.weight(1f).padding(12.dp)) {
                    OutlinedTextField(
                        value = pkgSearch,
                        onValueChange = { pkgSearch = it },
                        placeholder = { Text("Search installed packages...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val filtered = remember(installedApps, pkgSearch) {
                        if (pkgSearch.isBlank()) installedApps
                        else installedApps.filter {
                            it.label.contains(pkgSearch, ignoreCase = true) || it.packageName.contains(pkgSearch, ignoreCase = true)
                        }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(filtered, key = { "${it.packageName}/${it.activityName}" }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.micaCard)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DrawableIconImage(drawable = app.icon, contentDescription = app.label, size = 28.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(app.label, color = tokens.textPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, color = tokens.textMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onLaunchApp(app, true) }) {
                                    Icon(Icons.Default.PictureInPictureAlt, contentDescription = "Launch floating", tint = SemanticSuccess, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onAppInfo(app.packageName) }) {
                                    Icon(Icons.Default.Info, contentDescription = "App info", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryGraphCard(
    title: String,
    primaryValue: String,
    detail: String,
    history: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.micaCard)
            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(title, color = tokens.textSecondary, fontSize = 12.sp)
            Text(primaryValue, color = lineColor, fontFamily = JetBrainsMonoFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Text(detail, color = tokens.textMuted, fontSize = 10.sp, fontFamily = JetBrainsMonoFontFamily)
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0x44000000))
        ) {
            val w = size.width
            val h = size.height
            // Horizontal gridlines
            for (i in 1..3) {
                val y = h * (i / 4f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }
            if (history.size >= 2) {
                val strokePath = Path()
                val fillPath = Path()
                val stepX = w / (history.size - 1).coerceAtLeast(1)
                history.forEachIndexed { idx, v ->
                    val px = idx * stepX
                    val py = h - (v.coerceIn(0.02f, 1f) * (h - 6f)) - 3f
                    if (idx == 0) {
                        strokePath.moveTo(px, py)
                        fillPath.moveTo(px, h)
                        fillPath.lineTo(px, py)
                    } else {
                        strokePath.lineTo(px, py)
                        fillPath.lineTo(px, py)
                    }
                }
                fillPath.lineTo(w, h)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.35f), Color.Transparent))
                )
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }
    }
}
