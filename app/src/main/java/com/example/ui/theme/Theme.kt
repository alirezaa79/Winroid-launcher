package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ShellStyle

@Immutable
data class WinDeckDesignTokens(
    val accent: Color = FluentAccentOptions[0].primary,
    val accentDeep: Color = FluentAccentOptions[0].deep,
    val onAccent: Color = FluentAccentOptions[0].onPrimary,
    val micaSurface: Color = MicaDarkBase.copy(alpha = 0.88f),
    val micaElevated: Color = MicaDarkElevated.copy(alpha = 0.92f),
    val micaCard: Color = MicaDarkCard,
    val borderSubtle: Color = MicaBorderSubtle,
    val borderFocused: Color = MicaBorderFocused,
    val textPrimary: Color = TextPrimaryLight,
    val textSecondary: Color = TextSecondaryLight,
    val textMuted: Color = TextMutedLight,
    val windowCornerRadius: Dp = 12.dp,
    val panelCornerRadius: Dp = 14.dp,
    val controlCornerRadius: Dp = 8.dp,
    val shellStyle: ShellStyle = ShellStyle.WINDOWS_11
)

val LocalWinDeckTokens = staticCompositionLocalOf { WinDeckDesignTokens() }

@Composable
fun WinDeckTheme(
    accentIndex: Int = 0,
    micaOpacity: Float = 0.88f,
    shellStyle: ShellStyle = ShellStyle.WINDOWS_11,
    content: @Composable () -> Unit
) {
    val accentOpt = FluentAccentOptions.getOrElse(accentIndex) { FluentAccentOptions[0] }
    val isWin11 = shellStyle == ShellStyle.WINDOWS_11

    val tokens = WinDeckDesignTokens(
        accent = accentOpt.primary,
        accentDeep = accentOpt.deep,
        onAccent = accentOpt.onPrimary,
        micaSurface = MicaDarkBase.copy(alpha = micaOpacity),
        micaElevated = MicaDarkElevated.copy(alpha = (micaOpacity + 0.05f).coerceAtMost(0.98f)),
        micaCard = MicaDarkCard,
        borderSubtle = MicaBorderSubtle,
        borderFocused = accentOpt.primary.copy(alpha = 0.45f),
        textPrimary = TextPrimaryLight,
        textSecondary = TextSecondaryLight,
        textMuted = TextMutedLight,
        windowCornerRadius = if (isWin11) 12.dp else 4.dp,
        panelCornerRadius = if (isWin11) 14.dp else 2.dp,
        controlCornerRadius = if (isWin11) 8.dp else 3.dp,
        shellStyle = shellStyle
    )

    val colorScheme = darkColorScheme(
        primary = accentOpt.primary,
        onPrimary = accentOpt.onPrimary,
        primaryContainer = accentOpt.deep,
        onPrimaryContainer = Color.White,
        secondary = Color(0xFF8AB4F8),
        onSecondary = Color(0xFF0A1628),
        background = ObsidianCanvas,
        onBackground = TextPrimaryLight,
        surface = MicaDarkBase,
        onSurface = TextPrimaryLight,
        surfaceVariant = MicaDarkElevated,
        onSurfaceVariant = TextSecondaryLight,
        outline = Color(0xFF3E475B),
        error = SemanticDanger
    )

    CompositionLocalProvider(LocalWinDeckTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WinDeckTypography,
            content = content
        )
    }
}
