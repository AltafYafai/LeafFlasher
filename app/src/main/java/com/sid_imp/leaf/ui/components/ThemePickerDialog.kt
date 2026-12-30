package com.sid_imp.leaf.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.sid_imp.leaf.ui.theme.*
import com.sid_imp.leaf.util.AppUpdater
import com.sid_imp.leaf.util.ReleaseUpdateInfo
import kotlinx.coroutines.launch

@Composable
fun LeafThemePickerDialog(
    currentVersion: String = "",
    onUpdateFound: (ReleaseUpdateInfo) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checkingUpdate by remember { mutableStateOf(false) }
    val palette = LocalLeafPalette.current
    val controller = LocalLeafThemeController.current
    val cardShape = RoundedCornerShape(palette.cardCornerDp)

    AnchoredDialog(
        onDismissRequest = onDismiss,
        scrimColor = Color(0xC8000000),
        horizontalPadding = 20.dp,
        verticalPadding = 24.dp
    ) { dismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .leafGlassSurface(
                    shape = cardShape,
                    containerColor = palette.surface,
                    borderColor = if (palette.isGlass) Color.Transparent else palette.border,
                    borderWidth = if (palette.isGlass) 0.dp else 1.dp,
                    blurRadius = 28.dp,
                    noiseFactor = 0.09f,
                    useContentHaze = true
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Appearance",
                        fontFamily = IosRoundedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = OneUiTextPrimary
                    )
                    Text(
                        text = "Personal theme & surface style",
                        fontSize = 12.sp,
                        color = OneUiTextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceAlt)
                        .clickable { dismiss {} },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = OneUiTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Style mode selector
            Text(
                text = "Surface Style",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = OneUiTextSecondary
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LeafStyleMode.entries.forEach { mode ->
                    val selected = controller.styleMode == mode
                    val itemShape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .background(if (selected) palette.activeSurface else palette.surfaceAlt)
                            .border(
                                width = if (selected) 1.dp else 0.75.dp,
                                color = if (selected) palette.primary else palette.border,
                                shape = itemShape
                            )
                            .clickable { controller.setStyle(mode) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.label,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (selected) palette.primary else OneUiTextPrimary
                            )
                            Text(
                                text = mode.description,
                                fontSize = 11.sp,
                                color = OneUiTextSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Accent color presets
            Text(
                text = "Accent Color",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = OneUiTextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LeafAccentPreset.entries.forEach { preset ->
                    val selected = controller.accentPreset == preset
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { controller.setAccent(preset) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(preset.swatchHex))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color.White else palette.border,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = preset.label,
                                    tint = Color(0xFF06130B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (preset == LeafAccentPreset.DYNAMIC) "Dyn" else preset.label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) OneUiTextPrimary else OneUiTextSecondary
                        )
                    }
                }
            }

            if (currentVersion.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceAlt)
                        .border(0.75.dp, palette.border, RoundedCornerShape(12.dp))
                        .clickable(enabled = !checkingUpdate) {
                            checkingUpdate = true
                            scope.launch {
                                val info = AppUpdater.checkForUpdate(currentVersion)
                                checkingUpdate = false
                                if (info != null) {
                                    onDismiss()
                                    onUpdateFound(info)
                                } else {
                                    Toast.makeText(
                                        context,
                                        "You're on the latest version (v$currentVersion)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (checkingUpdate) "Checking GitHub Releases…" else "Check for Updates (v$currentVersion)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OneUiTextPrimary
                    )
                }
            }
        }
    }
}
