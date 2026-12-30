package com.sid_imp.leaf.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Composable
fun LeafFlasherTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val metrics = rememberLeafUiMetrics()
    var accentPreset by remember { mutableStateOf(LeafThemePrefs.loadAccent(context)) }
    var styleMode by remember { mutableStateOf(LeafThemePrefs.loadStyle(context)) }
    val palette = buildLeafPalette(accentPreset, styleMode)
    val controller = remember(accentPreset, styleMode) {
        LeafThemeController(
            accentPreset = accentPreset,
            styleMode = styleMode,
            setAccent = { next ->
                accentPreset = next
                LeafThemePrefs.saveAccent(context, next)
            },
            setStyle = { next ->
                styleMode = next
                LeafThemePrefs.saveStyle(context, next)
            }
        )
    }

    val colorScheme = remember(palette) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = onAccentColor(palette.primary),
            primaryContainer = palette.activeSurface,
            onPrimaryContainer = readableAccentOnDark(palette.mint),
            secondary = palette.secondary,
            onSecondary = onAccentColor(palette.secondary),
            background = palette.background,
            onBackground = OneUiTextPrimary,
            surface = palette.surface,
            onSurface = OneUiTextPrimary,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = OneUiTextSecondary,
            outline = palette.border
        )
    }

    CompositionLocalProvider(
        LocalLeafUiMetrics provides metrics,
        LocalLeafPalette provides palette,
        LocalLeafThemeController provides controller
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
