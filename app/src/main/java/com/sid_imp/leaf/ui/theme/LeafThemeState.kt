package com.sid_imp.leaf.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class LeafAccentPreset(val label: String, val swatchHex: Long) {
    EMERALD("Emerald", 0xFF1ED484),
    CYAN("Cyan", 0xFF38BDF8),
    AMBER("Amber", 0xFFF59E0B),
    CRIMSON("Crimson", 0xFFEF4444),
    DYNAMIC("Material You", 0xFF8AB4F8)
}

enum class LeafStyleMode(val label: String, val description: String) {
    CLASSIC_ONEUI("OneUI Dark", "Soft emerald glow, 28dp bubbly cards"),
    PRO_AMOLED("AMOLED Pro", "Pure black, crisp 16dp cards & hairlines")
}

@Stable
data class LeafDynamicPalette(
    val accentPreset: LeafAccentPreset,
    val styleMode: LeafStyleMode,
    val primary: Color,
    val secondary: Color,
    val mint: Color,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val activeSurface: Color,
    val terminalBg: Color,
    val border: Color,
    val cardCornerDp: Dp,
    val backgroundBrush: Brush
)

@Stable
data class LeafThemeController(
    val accentPreset: LeafAccentPreset,
    val styleMode: LeafStyleMode,
    val setAccent: (LeafAccentPreset) -> Unit,
    val setStyle: (LeafStyleMode) -> Unit
)

object LeafThemePrefs {
    private const val PREFS = "leaf_personal_theme"
    private const val KEY_ACCENT = "accent_preset"
    private const val KEY_STYLE = "style_mode"

    fun loadAccent(context: Context): LeafAccentPreset {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ACCENT, LeafAccentPreset.EMERALD.name)
        return LeafAccentPreset.entries.firstOrNull { it.name == raw } ?: LeafAccentPreset.EMERALD
    }

    fun saveAccent(context: Context, preset: LeafAccentPreset) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ACCENT, preset.name).apply()
    }

    fun loadStyle(context: Context): LeafStyleMode {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_STYLE, LeafStyleMode.CLASSIC_ONEUI.name)
        return LeafStyleMode.entries.firstOrNull { it.name == raw } ?: LeafStyleMode.CLASSIC_ONEUI
    }

    fun saveStyle(context: Context, mode: LeafStyleMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_STYLE, mode.name).apply()
    }
}

@Composable
fun buildLeafPalette(
    accent: LeafAccentPreset,
    style: LeafStyleMode
): LeafDynamicPalette {
    val context = LocalContext.current
    val (primary, secondary, mint) = when (accent) {
        LeafAccentPreset.EMERALD -> Triple(BaseOneUiEmerald, BaseOneUiCyan, BaseOneUiMint)
        LeafAccentPreset.CYAN -> Triple(BaseOneUiCyan, Color(0xFF60A5FA), Color(0xFF7DD3FC))
        LeafAccentPreset.AMBER -> Triple(OneUiAmber, Color(0xFFFBBF24), Color(0xFFFDE68A))
        LeafAccentPreset.CRIMSON -> Triple(Color(0xFFEF4444), Color(0xFFFB7185), Color(0xFFFCA5A5))
        LeafAccentPreset.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dyn = dynamicDarkColorScheme(context)
                Triple(dyn.primary, dyn.tertiary, dyn.secondary)
            } else {
                Triple(BaseOneUiEmerald, BaseOneUiCyan, BaseOneUiMint)
            }
        }
    }

    val isPro = style == LeafStyleMode.PRO_AMOLED
    val bg = if (isPro) Color(0xFF000000) else BaseOneUiAmoledBlack
    val surface = if (isPro) Color(0xFF0C0F0E) else BaseOneUiCardSurface
    val surfaceAlt = if (isPro) Color(0xFF141917) else BaseOneUiInnerTile
    val terminalBg = if (isPro) Color(0xFF000000) else BaseOneUiTerminalBg
    val activeSurface = primary.copy(alpha = if (isPro) 0.16f else 0.19f)
    val border = if (isPro) Color(0x28FFFFFF) else BaseOneUiCardSubtleRim
    val corner = if (isPro) 18.dp else 26.dp
    val innerCorner = if (isPro) 12.dp else 18.dp
    val chipCorner = if (isPro) 10.dp else 14.dp
    val brush = if (isPro) {
        Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF000000)))
    } else {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to primary.copy(alpha = 0.13f),
                0.28f to Color(0xFF040B08),
                0.65f to OneUiBgMid,
                1.0f to OneUiBgBottom
            )
        )
    }

    // Sync snapshot-backed global live tokens so every screen, card, dialog & dock pill updates immediately
    LeafLiveTheme.primary = primary
    LeafLiveTheme.secondary = secondary
    LeafLiveTheme.mint = mint
    LeafLiveTheme.background = bg
    LeafLiveTheme.surface = surface
    LeafLiveTheme.surfaceAlt = surfaceAlt
    LeafLiveTheme.activeSurface = activeSurface
    LeafLiveTheme.terminalBg = terminalBg
    LeafLiveTheme.border = border
    LeafLiveTheme.cardCornerDp = corner
    LeafLiveTheme.innerCornerDp = innerCorner
    LeafLiveTheme.chipCornerDp = chipCorner
    LeafLiveTheme.isProAmoled = isPro

    return LeafDynamicPalette(
        accentPreset = accent,
        styleMode = style,
        primary = primary,
        secondary = secondary,
        mint = mint,
        background = bg,
        surface = surface,
        surfaceAlt = surfaceAlt,
        activeSurface = activeSurface,
        terminalBg = terminalBg,
        border = border,
        cardCornerDp = corner,
        backgroundBrush = brush
    )
}

val LocalLeafPalette = compositionLocalOf {
    LeafDynamicPalette(
        accentPreset = LeafAccentPreset.EMERALD,
        styleMode = LeafStyleMode.CLASSIC_ONEUI,
        primary = BaseOneUiEmerald,
        secondary = BaseOneUiCyan,
        mint = BaseOneUiMint,
        background = BaseOneUiAmoledBlack,
        surface = BaseOneUiCardSurface,
        surfaceAlt = BaseOneUiInnerTile,
        activeSurface = BaseOneUiActiveSurface,
        terminalBg = BaseOneUiTerminalBg,
        border = BaseOneUiCardSubtleRim,
        cardCornerDp = 28.dp,
        backgroundBrush = Brush.verticalGradient(listOf(BaseOneUiAmoledBlack, BaseOneUiAmoledBlack))
    )
}

val LocalLeafThemeController = compositionLocalOf {
    LeafThemeController(
        accentPreset = LeafAccentPreset.EMERALD,
        styleMode = LeafStyleMode.CLASSIC_ONEUI,
        setAccent = {},
        setStyle = {}
    )
}
