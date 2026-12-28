package com.sid_imp.leaf.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Base static palette anchors (used by LeafThemeState so live getters never recurse)
internal val BaseOneUiAmoledBlack = Color(0xFF020403)
internal val BaseOneUiCardSurface = Color(0xFF131B17)
internal val BaseOneUiInnerTile = Color(0xFF1B2520)
internal val BaseOneUiActiveSurface = Color(0xFF123022)
internal val BaseOneUiTerminalBg = Color(0xFF090F0C)
internal val BaseOneUiEmerald = Color(0xFF1ED484)
internal val BaseOneUiMint = Color(0xFF7CE8B7)
internal val BaseOneUiCyan = Color(0xFF38BDF8)
internal val BaseOneUiCardSubtleRim = Color(0x14FFFFFF)

/**
 * Snapshot-backed live theme tokens so all existing `OneUi*` references across
 * every screen, card, dialog, and dock pill recompose instantaneously when the
 * user switches Accent Color or Surface Style (OneUI Dark vs AMOLED Pro).
 */
object LeafLiveTheme {
    var primary by mutableStateOf(BaseOneUiEmerald)
    var secondary by mutableStateOf(BaseOneUiCyan)
    var mint by mutableStateOf(BaseOneUiMint)
    var background by mutableStateOf(BaseOneUiAmoledBlack)
    var surface by mutableStateOf(BaseOneUiCardSurface)
    var surfaceAlt by mutableStateOf(BaseOneUiInnerTile)
    var activeSurface by mutableStateOf(BaseOneUiActiveSurface)
    var terminalBg by mutableStateOf(BaseOneUiTerminalBg)
    var border by mutableStateOf(BaseOneUiCardSubtleRim)
    var cardCornerDp by mutableStateOf<Dp>(28.dp)
    var innerCornerDp by mutableStateOf<Dp>(20.dp)
    var chipCornerDp by mutableStateOf<Dp>(16.dp)
    var isProAmoled by mutableStateOf(false)
}

// Dynamic geometry reacting to OneUI Dark (28dp) vs AMOLED Pro (16dp)
val OneUiCardCornerRadius: Dp get() = LeafLiveTheme.cardCornerDp
val OneUiInnerCornerRadius: Dp get() = LeafLiveTheme.innerCornerDp
val OneUiChipCornerRadius: Dp get() = LeafLiveTheme.chipCornerDp

val OneUiCardShape: RoundedCornerShape get() = RoundedCornerShape(LeafLiveTheme.cardCornerDp)
val OneUiInnerShape: RoundedCornerShape get() = RoundedCornerShape(LeafLiveTheme.innerCornerDp)
val OneUiChipShape: RoundedCornerShape get() = RoundedCornerShape(LeafLiveTheme.chipCornerDp)
val OneUiPillShape = CircleShape

// Subtle AMOLED Multi-Stop Ambient Gradient Backdrop
val OneUiBgTop: Color get() = if (LeafLiveTheme.isProAmoled) Color.Black else LeafLiveTheme.primary.copy(alpha = 0.13f)
val OneUiBgUpperMid: Color get() = if (LeafLiveTheme.isProAmoled) Color.Black else Color(0xFF040B08)
val OneUiBgMid = Color(0xFF020504)
val OneUiBgBottom = Color(0xFF051114)
val OneUiAmoledBlack: Color get() = LeafLiveTheme.background

val OneUiBackgroundBrush: Brush
    get() = if (LeafLiveTheme.isProAmoled) {
        Brush.verticalGradient(listOf(Color.Black, Color.Black))
    } else {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to OneUiBgTop,
                0.26f to OneUiBgUpperMid,
                0.62f to OneUiBgMid,
                1.0f to OneUiBgBottom
            )
        )
    }

// Subtle Ambient Radial Glow Colors
val OneUiTopGlow: Color get() = if (LeafLiveTheme.isProAmoled) Color.Transparent else LeafLiveTheme.primary.copy(alpha = 0.13f)
val OneUiBottomGlow: Color get() = if (LeafLiveTheme.isProAmoled) Color.Transparent else LeafLiveTheme.secondary.copy(alpha = 0.08f)

// Crisp OneUI / AMOLED Pro Tonal Card Surfaces
val OneUiCardSurface: Color get() = LeafLiveTheme.surface
val OneUiCardSurfaceAlt: Color get() = if (LeafLiveTheme.isProAmoled) Color(0xFF101412) else Color(0xFF16201B)
val OneUiInnerTile: Color get() = LeafLiveTheme.surfaceAlt
val OneUiInnerTileElevated: Color get() = if (LeafLiveTheme.isProAmoled) Color(0xFF1B211E) else Color(0xFF222F28)
val OneUiActiveSurface: Color get() = LeafLiveTheme.activeSurface
val OneUiActiveBorder: Color get() = LeafLiveTheme.primary.copy(alpha = 0.32f)
val OneUiCardSubtleRim: Color get() = LeafLiveTheme.border

// Dynamic Brand Title & Creator Pill Gradient Brushes
val LeafBrandTitleBrush: Brush
    get() = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFFF3F8F5),
            LeafLiveTheme.mint,
            LeafLiveTheme.primary,
            LeafLiveTheme.secondary
        )
    )

val LeafCreatorAccentBrush: Brush
    get() = Brush.horizontalGradient(
        colors = listOf(
            LeafLiveTheme.mint,
            LeafLiveTheme.primary,
            LeafLiveTheme.secondary
        )
    )

// Live Accent Palette
val OneUiEmerald: Color get() = LeafLiveTheme.primary
val OneUiEmeraldDeep = Color(0xFF052416)
val OneUiMint: Color get() = LeafLiveTheme.mint
val OneUiSage = Color(0xFFB3DFC9)

// Sideload / FastbootD Cyan Accents (keep semantic cyan distinct unless overridden)
val OneUiCyan: Color get() = LeafLiveTheme.secondary
val OneUiCyanSurface: Color get() = LeafLiveTheme.secondary.copy(alpha = 0.14f)
val OneUiCyanBorder: Color get() = LeafLiveTheme.secondary.copy(alpha = 0.30f)
val OneUiCyanDeep = Color(0xFF041E2B)

// Unified Danger Red Palette
val OneUiDangerRed = Color(0xFFEF4444)
val OneUiDangerBright = OneUiDangerRed
val OneUiDangerSurface = Color(0xFF211313)
val OneUiDangerActiveSurface = Color(0xFF301616)
val OneUiDangerBorder = Color(0x66EF4444)
val OneUiDangerBadge = Color(0xFF351919)

// Amber Notice Accents
val OneUiAmber = Color(0xFFF59E0B)
val OneUiAmberSurface = Color(0xFF281D0D)

// High-Contrast Readable Text Tokens
val OneUiTextPrimary = Color(0xFFF3F8F5)
val OneUiTextSecondary = Color(0xFFA5C2B3)
val OneUiTextMuted = Color(0xFF6F8F7E)

// Leaves Console & Track Tokens
val OneUiTerminalBg: Color get() = LeafLiveTheme.terminalBg
val OneUiTrack: Color get() = if (LeafLiveTheme.isProAmoled) Color(0xFF1A201D) else Color(0xFF223129)
