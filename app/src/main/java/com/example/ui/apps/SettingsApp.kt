package com.example.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ShellPreferences
import com.example.data.ShellStyle
import com.example.data.WallpaperPreset
import com.example.system.SystemTelemetry
import com.example.ui.theme.FluentAccentOptions
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalWinDeckTokens
import com.example.ui.theme.SemanticSuccess
import kotlin.math.roundToInt

@Composable
fun SettingsApp(
    prefs: ShellPreferences,
    telemetry: SystemTelemetry,
    isDefaultHome: Boolean,
    hasShortcutHostPermission: Boolean,
    onSetShellStyle: (ShellStyle) -> Unit,
    onSetAccentIndex: (Int) -> Unit,
    onSetWallpaperPreset: (WallpaperPreset) -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onSetMicaOpacity: (Float) -> Unit,
    onSetIconScale: (Float) -> Unit,
    onSetFreeformDefault: (Boolean) -> Unit,
    onSetClockWidget: (Boolean) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenShortcutPicker: () -> Unit,
    onRefreshApps: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    var category by remember { mutableIntStateOf(0) }

    Row(modifier = Modifier.fillMaxSize().testTag("settings_app")) {
        // Left Windows 11 Settings Sidebar
        Column(
            modifier = Modifier
                .width(176.dp)
                .fillMaxHeight()
                .background(Color(0x30000000))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Settings",
                color = tokens.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            SettingsCatItem("Personalization", Icons.Default.Palette, category == 0) { category = 0 }
            SettingsCatItem("System & Windows", Icons.Default.Computer, category == 1) { category = 1 }
            SettingsCatItem("Emulator Shortcuts", Icons.Default.SportsEsports, category == 2) { category = 2 }
            SettingsCatItem("About WinDeck", Icons.Default.Info, category == 3) { category = 3 }
        }

        // Right Content Pane
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (category) {
                0 -> {
                    Text("Personalization", color = tokens.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)

                    // Shell Style Switcher (Windows 11 vs Windows 10)
                    SettingsCard(title = "Windows Desktop Mode", subtitle = "Switch instantly between Windows 11 Mica Dock and Windows 10 Classic Live Tiles") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ShellModeCard(
                                title = "Windows 11",
                                desc = "Centered taskbar, rounded floating Start Menu, soft Mica glass",
                                selected = prefs.shellStyle == ShellStyle.WINDOWS_11,
                                onClick = { onSetShellStyle(ShellStyle.WINDOWS_11) },
                                modifier = Modifier.weight(1f).testTag("settings_win11_mode_card")
                            )
                            ShellModeCard(
                                title = "Windows 10",
                                desc = "Left taskbar with search bar, split Start Menu & Live Tiles",
                                selected = prefs.shellStyle == ShellStyle.WINDOWS_10,
                                onClick = { onSetShellStyle(ShellStyle.WINDOWS_10) },
                                modifier = Modifier.weight(1f).testTag("settings_win10_mode_card")
                            )
                        }
                    }

                    // Accent Colors
                    SettingsCard(title = "Fluent Accent Color", subtitle = "Applies across active windows, taskbar indicators, and highlights") {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FluentAccentOptions.forEachIndexed { idx, opt ->
                                val selected = idx == prefs.accentIndex
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(opt.primary)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable { onSetAccentIndex(idx) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Default.Check, contentDescription = opt.name, tint = opt.onPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Wallpapers
                    SettingsCard(title = "Desktop Wallpaper", subtitle = "Choose a dark Fluent wallpaper or pick any photo from your tablet") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WallpaperThumb("Dark Bloom", R.drawable.img_wallpaper_bloom_dark, prefs.wallpaperPreset == WallpaperPreset.BLOOM_DARK, Modifier.weight(1f)) {
                                onSetWallpaperPreset(WallpaperPreset.BLOOM_DARK)
                            }
                            WallpaperThumb("Fluent Aurora", R.drawable.img_wallpaper_aurora_dark, prefs.wallpaperPreset == WallpaperPreset.AURORA_DARK, Modifier.weight(1f)) {
                                onSetWallpaperPreset(WallpaperPreset.AURORA_DARK)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0B1220))
                                    .border(
                                        if (prefs.wallpaperPreset == WallpaperPreset.OBSIDIAN_MESH) 2.dp else 1.dp,
                                        if (prefs.wallpaperPreset == WallpaperPreset.OBSIDIAN_MESH) tokens.accent else tokens.borderSubtle,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSetWallpaperPreset(WallpaperPreset.OBSIDIAN_MESH) }
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(Modifier.height(48.dp).fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(Color(0xFF141D2E)))
                                Spacer(Modifier.height(4.dp))
                                Text("Carbon Grid", color = tokens.textPrimary, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onPickCustomWallpaper,
                            modifier = Modifier.testTag("settings_pick_wallpaper_button")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Choose Custom Photo (Photo Picker)", color = tokens.textPrimary)
                        }
                    }

                    // Sliders & Clock Widget
                    SettingsCard(title = "Desktop Layout & Glass", subtitle = "Tune translucency and icon sizing for your tablet display") {
                        Text("Mica Glass Opacity: ${(prefs.micaOpacity * 100).roundToInt()}%", color = tokens.textSecondary, fontSize = 12.sp)
                        Slider(
                            value = prefs.micaOpacity,
                            onValueChange = onSetMicaOpacity,
                            valueRange = 0.65f..0.98f,
                            colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent)
                        )
                        Text("Desktop Icon Size: ${(prefs.iconScale * 100).roundToInt()}%", color = tokens.textSecondary, fontSize = 12.sp)
                        Slider(
                            value = prefs.iconScale,
                            onValueChange = onSetIconScale,
                            valueRange = 0.85f..1.20f,
                            colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent)
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Desktop Clock & Telemetry Widget", color = tokens.textPrimary, fontSize = 13.sp)
                            Switch(
                                checked = prefs.showDesktopClockWidget,
                                onCheckedChange = onSetClockWidget,
                                colors = SwitchDefaults.colors(checkedTrackColor = tokens.accent)
                            )
                        }
                    }
                }

                1 -> {
                    Text("System & Floating Windows", color = tokens.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)

                    SettingsCard(
                        title = "Default Home Launcher",
                        subtitle = if (isDefaultHome) "WinDeck is currently set as your tablet's default Home Launcher."
                        else "Set WinDeck as your default Home app to stay in Windows mode when pressing Home and unlock direct game shortcut pinning."
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenHomeSettings,
                                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent),
                                modifier = Modifier.testTag("settings_default_home_button")
                            ) {
                                Icon(Icons.Default.Home, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isDefaultHome) "Manage Home App" else "Set as Default Launcher")
                            }
                            OutlinedButton(onClick = onRefreshApps) {
                                Icon(Icons.Default.Refresh, null, tint = tokens.textPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Refresh Apps", color = tokens.textPrimary)
                            }
                        }
                    }

                    SettingsCard(
                        title = "Floating Freeform App Launching",
                        subtitle = "Launch external Android apps with calculated desktop window bounds (Android Freeform mode)."
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.PictureInPictureAlt, null, tint = SemanticSuccess, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Launch Apps in Floating Window by Default", color = tokens.textPrimary, fontSize = 13.sp)
                                    Text("Override anytime by long-pressing any app icon", color = tokens.textMuted, fontSize = 11.sp)
                                }
                            }
                            Switch(
                                checked = prefs.launchExternalInFreeform,
                                onCheckedChange = onSetFreeformDefault,
                                colors = SwitchDefaults.colors(checkedTrackColor = tokens.accent)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Note: On stock Android tablets, enable \"Enable freeform windows\" and \"Force activities to be resizeable\" in Android Developer Options so third-party apps respect floating window bounds.",
                            color = tokens.textSecondary,
                            fontSize = 11.5.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onOpenDeveloperOptions) {
                            Text("Open Android Developer Options", color = tokens.accent)
                        }
                    }
                }

                2 -> {
                    Text("Emulator & External Shortcuts", color = tokens.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)

                    SettingsCard(
                        title = "Winlator, Bannerlator & RetroArch Integration",
                        subtitle = "WinDeck listens to both modern Android 8+ PinItemRequest and legacy INSTALL_SHORTCUT broadcasts."
                    ) {
                        Text(
                            text = "Shortcut Host Permission: " + if (hasShortcutHostPermission) "GRANTED (Active)" else "Requires Default Home Launcher",
                            color = if (hasShortcutHostPermission) SemanticSuccess else tokens.accent,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "1. Set WinDeck as your tablet's Default Home Launcher.\n" +
                                "2. Inside Winlator, Bannerlator, Mobox, or Chrome, choose \"Add Shortcut to Home Screen\" for any PC game or web app.\n" +
                                "3. Confirm the WinDeck dialog to place the game icon directly on your Windows desktop.\n" +
                                "4. Or browse Shortcut Creators manually using the button below.",
                            color = tokens.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenShortcutPicker,
                                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent)
                            ) {
                                Text("Open Shortcut Picker")
                            }
                            if (!hasShortcutHostPermission) {
                                OutlinedButton(onClick = onOpenHomeSettings) {
                                    Text("Set Default Launcher", color = tokens.textPrimary)
                                }
                            }
                        }
                    }
                }

                else -> {
                    Text("About WinDeck", color = tokens.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    SettingsCard(title = "WinDeck Desktop Shell", subtitle = "Windows 11 & 10 Hybrid Launcher for Android Tablets") {
                        Text("Version: 1.0 (Fluent Mica Edition)", color = tokens.textPrimary, fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("Device: ${telemetry.deviceName}", color = tokens.textSecondary, fontSize = 12.sp)
                        Text("OS: ${telemetry.androidVersion}", color = tokens.textSecondary, fontSize = 12.sp)
                        Text("Memory: ${telemetry.totalRamMb} MB RAM  •  ${telemetry.cpuCores} CPU Cores", color = tokens.textSecondary, fontSize = 12.sp, fontFamily = JetBrainsMonoFontFamily)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCatItem(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) tokens.accent.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = if (selected) tokens.accent else tokens.textSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(title, color = if (selected) tokens.textPrimary else tokens.textSecondary, fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.micaCard)
            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(10.dp))
            .padding(14.dp)
    ) {
        Text(title, color = tokens.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, color = tokens.textSecondary, fontSize = 11.5.sp)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun ShellModeCard(
    title: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalWinDeckTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) tokens.accent.copy(alpha = 0.16f) else tokens.micaElevated)
            .border(if (selected) 2.dp else 1.dp, if (selected) tokens.accent else tokens.borderSubtle, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Text(title, color = tokens.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(desc, color = tokens.textSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun WallpaperThumb(
    title: String,
    drawableRes: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalWinDeckTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tokens.micaElevated)
            .border(if (selected) 2.dp else 1.dp, if (selected) tokens.accent else tokens.borderSubtle, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .height(48.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.height(4.dp))
        Text(title, color = tokens.textPrimary, fontSize = 11.sp)
    }
}
