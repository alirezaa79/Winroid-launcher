package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class FluentAccentOption(
    val name: String,
    val primary: Color,
    val deep: Color,
    val onPrimary: Color
)

val FluentAccentOptions = listOf(
    FluentAccentOption("Windows Blue", Color(0xFF60CDFF), Color(0xFF0078D4), Color(0xFF061622)),
    FluentAccentOption("Cobalt Cyan", Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF061622)),
    FluentAccentOption("Emerald Pulse", Color(0xFF54D182), Color(0xFF107C10), Color(0xFF041A0C)),
    FluentAccentOption("Amethyst Glow", Color(0xFFC084FC), Color(0xFF7E22CE), Color(0xFF180828)),
    FluentAccentOption("Amber Flame", Color(0xFFFFB900), Color(0xFFD97706), Color(0xFF221400)),
    FluentAccentOption("Coral Rose", Color(0xFFFF6B8B), Color(0xFFE11D48), Color(0xFF27040D))
)

// Core Dark Fluent / Mica Palette
val ObsidianCanvas = Color(0xFF090D16)
val MicaDarkBase = Color(0xFF181D27)
val MicaDarkElevated = Color(0xFF222836)
val MicaDarkCard = Color(0xFF2A3142)
val MicaBorderSubtle = Color(0x28FFFFFF)
val MicaBorderFocused = Color(0x6660CDFF)
val TextPrimaryLight = Color(0xFFF3F6FC)
val TextSecondaryLight = Color(0xFFA7B3C7)
val TextMutedLight = Color(0xFF7A879E)
val SemanticSuccess = Color(0xFF6CCB5F)
val SemanticWarning = Color(0xFFFCE100)
val SemanticDanger = Color(0xFFE84C5C)
