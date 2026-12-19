package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shellDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "windeck_shell_prefs"
)

enum class ShellStyle {
    WINDOWS_11,
    WINDOWS_10
}

enum class WallpaperPreset(val id: String, val label: String) {
    BLOOM_DARK("bloom_dark", "Windows 11 Dark Bloom"),
    AURORA_DARK("aurora_dark", "Fluent Aurora Waves"),
    OBSIDIAN_MESH("obsidian_mesh", "Midnight Carbon Grid"),
    CUSTOM("custom", "Custom Photo")
}

data class ShellPreferences(
    val shellStyle: ShellStyle = ShellStyle.WINDOWS_11,
    val accentIndex: Int = 0, // 0 = Win11 Electric Sky Blue
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.BLOOM_DARK,
    val customWallpaperUri: String? = null,
    val micaOpacity: Float = 0.88f,
    val iconScale: Float = 1.0f,
    val launchExternalInFreeform: Boolean = true,
    val showDesktopClockWidget: Boolean = true
)

class ShellPreferencesRepository(private val context: Context) {

    private object Keys {
        val SHELL_STYLE = stringPreferencesKey("shell_style")
        val ACCENT_INDEX = intPreferencesKey("accent_index")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val MICA_OPACITY = floatPreferencesKey("mica_opacity")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val FREEFORM_DEFAULT = booleanPreferencesKey("freeform_default")
        val SHOW_CLOCK_WIDGET = booleanPreferencesKey("show_clock_widget")
    }

    val preferences: Flow<ShellPreferences> = context.shellDataStore.data.map { prefs ->
        val styleName = prefs[Keys.SHELL_STYLE] ?: ShellStyle.WINDOWS_11.name
        val presetId = prefs[Keys.WALLPAPER_PRESET] ?: WallpaperPreset.BLOOM_DARK.id
        ShellPreferences(
            shellStyle = runCatching { ShellStyle.valueOf(styleName) }.getOrDefault(ShellStyle.WINDOWS_11),
            accentIndex = (prefs[Keys.ACCENT_INDEX] ?: 0).coerceIn(0, 5),
            wallpaperPreset = WallpaperPreset.entries.find { it.id == presetId } ?: WallpaperPreset.BLOOM_DARK,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
            micaOpacity = (prefs[Keys.MICA_OPACITY] ?: 0.88f).coerceIn(0.60f, 0.98f),
            iconScale = (prefs[Keys.ICON_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            launchExternalInFreeform = prefs[Keys.FREEFORM_DEFAULT] ?: true,
            showDesktopClockWidget = prefs[Keys.SHOW_CLOCK_WIDGET] ?: true
        )
    }

    suspend fun setShellStyle(style: ShellStyle) {
        context.shellDataStore.edit { it[Keys.SHELL_STYLE] = style.name }
    }

    suspend fun setAccentIndex(index: Int) {
        context.shellDataStore.edit { it[Keys.ACCENT_INDEX] = index.coerceIn(0, 5) }
    }

    suspend fun setWallpaperPreset(preset: WallpaperPreset) {
        context.shellDataStore.edit { it[Keys.WALLPAPER_PRESET] = preset.id }
    }

    suspend fun setCustomWallpaperUri(uri: String) {
        context.shellDataStore.edit {
            it[Keys.CUSTOM_WALLPAPER_URI] = uri
            it[Keys.WALLPAPER_PRESET] = WallpaperPreset.CUSTOM.id
        }
    }

    suspend fun setMicaOpacity(opacity: Float) {
        context.shellDataStore.edit { it[Keys.MICA_OPACITY] = opacity.coerceIn(0.60f, 0.98f) }
    }

    suspend fun setIconScale(scale: Float) {
        context.shellDataStore.edit { it[Keys.ICON_SCALE] = scale.coerceIn(0.85f, 1.25f) }
    }

    suspend fun setLaunchExternalInFreeform(enabled: Boolean) {
        context.shellDataStore.edit { it[Keys.FREEFORM_DEFAULT] = enabled }
    }

    suspend fun setShowDesktopClockWidget(show: Boolean) {
        context.shellDataStore.edit { it[Keys.SHOW_CLOCK_WIDGET] = show }
    }
}
