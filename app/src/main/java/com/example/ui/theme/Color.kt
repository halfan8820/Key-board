package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Studio Obsidian Dark Palette (default hardware desk aesthetic)
val StudioCanvas = Color(0xFF0D0F12)
val StudioSurface = Color(0xFF15191F)
val StudioSurfaceHigh = Color(0xFF1D222B)
val StudioBorder = Color(0xFF2B323E)
val StudioTextPrimary = Color(0xFFF4F6FA)
val StudioTextSecondary = Color(0xFF98A2B3)
val StudioTextMuted = Color(0xFF667085)

// Status LED Colors
val StatusConnected = Color(0xFF00E59B)
val StatusWaiting = Color(0xFFFFB800)
val StatusConnecting = Color(0xFF00D2FF)
val StatusAlert = Color(0xFFFF4D67)

// Physical Keycap Accent Themes
data class KeycapAccent(
    val key: String,
    val label: String,
    val primary: Color,
    val glow: Color,
    val surfaceTop: Color,
    val surfaceBottom: Color,
    val skirt: Color,
    val onAccent: Color
)

val KeycapAccents: List<KeycapAccent> = listOf(
    KeycapAccent(
        key = "orange",
        label = "Signal",
        primary = Color(0xFFFF5E1A),
        glow = Color(0xFFFF8247),
        surfaceTop = Color(0xFF281A14),
        surfaceBottom = Color(0xFF18110E),
        skirt = Color(0xFF0F0A08),
        onAccent = Color(0xFF140804)
    ),
    KeycapAccent(
        key = "cyan",
        label = "Electric",
        primary = Color(0xFF00D2FF),
        glow = Color(0xFF66E4FF),
        surfaceTop = Color(0xFF11222A),
        surfaceBottom = Color(0xFF0C151B),
        skirt = Color(0xFF080E12),
        onAccent = Color(0xFF041318)
    ),
    KeycapAccent(
        key = "amber",
        label = "Solar",
        primary = Color(0xFFFFB800),
        glow = Color(0xFFFFD35C),
        surfaceTop = Color(0xFF261F10),
        surfaceBottom = Color(0xFF17130B),
        skirt = Color(0xFF0F0C07),
        onAccent = Color(0xFF171102)
    ),
    KeycapAccent(
        key = "mint",
        label = "Mint",
        primary = Color(0xFF00E59B),
        glow = Color(0xFF5CF2C2),
        surfaceTop = Color(0xFF10241E),
        surfaceBottom = Color(0xFF0B1613),
        skirt = Color(0xFF070F0D),
        onAccent = Color(0xFF031710)
    ),
    KeycapAccent(
        key = "indigo",
        label = "Indigo",
        primary = Color(0xFF8B72FF),
        glow = Color(0xFFB3A3FF),
        surfaceTop = Color(0xFF1D1930),
        surfaceBottom = Color(0xFF13111E),
        skirt = Color(0xFF0C0B14),
        onAccent = Color(0xFF0D0821)
    ),
    KeycapAccent(
        key = "crimson",
        label = "Crimson",
        primary = Color(0xFFFF3B61),
        glow = Color(0xFFFF7A94),
        surfaceTop = Color(0xFF29141A),
        surfaceBottom = Color(0xFF180D11),
        skirt = Color(0xFF10080B),
        onAccent = Color(0xFF1D0409)
    )
)

fun accentForKey(colorKey: String): KeycapAccent =
    KeycapAccents.firstOrNull { it.key == colorKey } ?: KeycapAccents.first()
