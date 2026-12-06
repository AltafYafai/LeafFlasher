package com.sid_imp.leaf.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sid_imp.leaf.fastboot.AdbSyncEntry
import com.sid_imp.leaf.fastboot.AdbTransferDirection
import com.sid_imp.leaf.fastboot.AdbTransferState
import com.sid_imp.leaf.fastboot.FastbootMode
import com.sid_imp.leaf.ui.MainViewModel
import com.sid_imp.leaf.ui.components.LeavesConsoleCard
import com.sid_imp.leaf.ui.components.OneUiCard
import com.sid_imp.leaf.ui.components.oneUiBounceClick
import com.sid_imp.leaf.ui.theme.*
import java.util.Locale

@Composable
fun FileTransferScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val fastbootMode by viewModel.fastbootMode.collectAsState()
    val remoteDir by viewModel.transferRemoteDir.collectAsState()
    val entries by viewModel.transferEntries.collectAsState()
    val isListing by viewModel.isListingRemoteDir.collectAsState()
    val remoteError by viewModel.remoteDirError.collectAsState()
    val pushFiles by viewModel.transferPushFiles.collectAsState()
    val progress by viewModel.transferProgress.collectAsState()
    val isTransferring by viewModel.isTransferring.collectAsState()
    val isLogExpanded by viewModel.isLogExpanded.collectAsState()

    var pathInput by remember(remoteDir) { mutableStateOf(remoteDir) }
    var pendingPullEntry by remember { mutableStateOf<AdbSyncEntry?>(null) }

    val isSyncReady = fastbootMode == FastbootMode.ADB_RECOVERY || fastbootMode == FastbootMode.ADB
    val metrics = LocalLeafUiMetrics.current
    val sectionGap = metrics.sectionGapDp.dp

    val pushPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addTransferPushFiles(uris)
        }
    }

    val pullSaverLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri: Uri? ->
        val entry = pendingPullEntry
        pendingPullEntry = null
        if (destUri != null && entry != null) {
            viewModel.pullRemoteFile(entry, destUri)
        }
    }

    LaunchedEffect(isSyncReady) {
        if (isSyncReady && entries.isEmpty() && remoteError == null) {
            viewModel.refreshRemoteDir(remoteDir)
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val maxColWidth = if (isTransferring) metrics.maxFocusContentWidthDp.dp else metrics.maxContentWidthDp.dp

        Column(
            modifier = Modifier
                .widthIn(max = maxColWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = metrics.screenHorizontalPaddingDp.dp,
                    vertical = if (metrics.isShortHeight) 4.dp else 6.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(if (metrics.isShortHeight) 4.dp else 6.dp))

            // 1. Recovery / ADB Mode Status Banner
            OneUiCard(contentPadding = PaddingValues(metrics.cardPaddingDp.dp)) {
                val (badgeColor, badgeBg, title, subtitle) = when (fastbootMode) {
                    FastbootMode.ADB_RECOVERY -> Quad(
                        OneUiEmerald,
                        OneUiActiveSurface,
                        "Recovery ADB Ready",
                        "Push or pull files over USB via ADB sync"
                    )
                    FastbootMode.ADB -> Quad(
                        OneUiEmerald,
                        OneUiActiveSurface,
                        "ADB Device Ready",
                        "Push or pull files over USB via ADB sync"
                    )
                    FastbootMode.ADB_SIDELOAD -> Quad(
                        OneUiCyan,
                        OneUiCyanSurface,
                        "ADB Sideload Mode",
                        "Sideload only accepts ZIP packages — switch to Recovery ADB (TWRP/OrangeFox) for file transfer"
                    )
                    else -> Quad(
                        OneUiAmber,
                        OneUiAmber.copy(alpha = 0.14f),
                        "Waiting for Recovery ADB",
                        "Connect phone in Recovery (TWRP/OrangeFox/ADB) to browse, push, and pull files"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSyncReady) Icons.Default.SwapHoriz else Icons.Default.Usb,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontFamily = IosRoundedFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = OneUiTextPrimary
                        )
                        Text(
                            text = subtitle,
                            fontFamily = IosRoundedFontFamily,
                            fontSize = 12.sp,
                            color = OneUiTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(sectionGap))

            // 2. Active Transfer Progress Card
            if (isTransferring || progress.state == AdbTransferState.COMPLETED || progress.state == AdbTransferState.FAILED) {
                OneUiCard(contentPadding = PaddingValues(metrics.cardPaddingDp.dp)) {
                    val accent = when (progress.state) {
                        AdbTransferState.FAILED -> OneUiDangerRed
                        AdbTransferState.COMPLETED -> OneUiEmerald
                        else -> OneUiCyan
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (progress.direction == AdbTransferDirection.PUSH) {
                                    Icons.Default.Upload
                                } else {
                                    Icons.Default.Download
                                },
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = progress.statusMessage,
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = OneUiTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isTransferring) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OneUiDangerRed.copy(alpha = 0.16f))
                                    .oneUiBounceClick { viewModel.cancelFileTransfer() }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Cancel",
                                    fontFamily = IosRoundedFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = OneUiDangerRed
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (progress.percent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = accent,
                        trackColor = OneUiInnerTileElevated
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val transferredText = viewModel.formatBytes(progress.bytesTransferred)
                        val totalText = if (progress.totalBytes > 0L) {
                            " / ${viewModel.formatBytes(progress.totalBytes)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "$transferredText$totalText (${progress.percent}%)",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = OneUiTextSecondary
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f MB/s", progress.speedMbPerSec),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = accent
                        )
                    }
                }
                Spacer(modifier = Modifier.height(sectionGap))
            }

            // 3. Push Files Card
            OneUiCard(contentPadding = PaddingValues(metrics.cardPaddingDp.dp)) {
                val innerShape = RoundedCornerShape(metrics.innerCornerRadiusDp.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Push to Device",
                            fontFamily = IosRoundedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = OneUiTextPrimary
                        )
                        Text(
                            text = "Target: $remoteDir",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = OneUiEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pushFiles.isNotEmpty() && !isTransferring) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OneUiInnerTileElevated)
                                    .oneUiBounceClick { viewModel.clearTransferPushFiles() }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "Clear",
                                    fontFamily = IosRoundedFontFamily,
                                    fontSize = 12.sp,
                                    color = OneUiTextSecondary
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(OneUiInnerTileElevated)
                                .oneUiBounceClick(enabled = !isTransferring) {
                                    pushPickerLauncher.launch(arrayOf("*/*"))
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Select Files",
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = OneUiTextPrimary
                            )
                        }
                    }
                }

                if (pushFiles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(innerShape)
                            .background(OneUiInnerTileElevated)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pushFiles.forEach { file ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.InsertDriveFile,
                                    contentDescription = null,
                                    tint = OneUiEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.name,
                                        fontFamily = IosRoundedFontFamily,
                                        fontSize = 13.sp,
                                        color = OneUiTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (file.size > 0L) {
                                        Text(
                                            text = viewModel.formatBytes(file.size),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            color = OneUiTextSecondary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.removeTransferPushFile(file.uri) },
                                    enabled = !isTransferring,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove",
                                        tint = OneUiTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val canPush = isSyncReady && !isTransferring
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(innerShape)
                            .background(if (canPush) OneUiEmerald else OneUiInnerTileElevated)
                            .oneUiBounceClick(enabled = canPush) { viewModel.startPushFiles() }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (pushFiles.size == 1) {
                                "Push ${pushFiles.first().name}"
                            } else {
                                "Push ${pushFiles.size} Files"
                            },
                            fontFamily = IosRoundedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (canPush) OneUiEmeraldDeep else OneUiTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(sectionGap))

            // 4. Remote Recovery Browser (Navigate & Pull)
            OneUiCard(contentPadding = PaddingValues(metrics.cardPaddingDp.dp)) {
                val innerShape = RoundedCornerShape(metrics.innerCornerRadiusDp.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Device Storage (Pull)",
                        fontFamily = IosRoundedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = OneUiTextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(OneUiInnerTileElevated)
                                .oneUiBounceClick(enabled = isSyncReady && remoteDir != "/" && !isListing) {
                                    viewModel.navigateRemoteUp()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Up",
                                fontFamily = IosRoundedFontFamily,
                                fontSize = 12.sp,
                                color = OneUiTextPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(OneUiInnerTileElevated)
                                .oneUiBounceClick(enabled = !isListing) {
                                    viewModel.refreshRemoteDir(pathInput)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isListing) "Loading..." else "Refresh",
                                fontFamily = IosRoundedFontFamily,
                                fontSize = 12.sp,
                                color = OneUiEmerald
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick recovery directory presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("/sdcard", "/sdcard/Download", "/tmp", "/data/media/0").forEach { preset ->
                        val active = remoteDir == preset
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) OneUiActiveSurface else OneUiInnerTileElevated)
                                .oneUiBounceClick {
                                    pathInput = preset
                                    viewModel.refreshRemoteDir(preset)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = preset,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = if (active) OneUiEmerald else OneUiTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = pathInput,
                        onValueChange = { pathInput = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = OneUiTextPrimary
                        ),
                        shape = innerShape
                    )
                    Box(
                        modifier = Modifier
                            .clip(innerShape)
                            .background(OneUiActiveSurface)
                            .oneUiBounceClick { viewModel.refreshRemoteDir(pathInput) }
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "Go",
                            fontFamily = IosRoundedFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = OneUiEmerald
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (remoteError != null) {
                    Text(
                        text = remoteError.orEmpty(),
                        fontFamily = IosRoundedFontFamily,
                        fontSize = 12.sp,
                        color = OneUiTextSecondary
                    )
                } else if (entries.isEmpty()) {
                    Text(
                        text = if (isListing) "Listing $remoteDir..." else "Directory is empty",
                        fontFamily = IosRoundedFontFamily,
                        fontSize = 12.sp,
                        color = OneUiTextSecondary
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        entries.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(innerShape)
                                    .background(OneUiInnerTileElevated)
                                    .then(
                                        if (entry.isDirectory) {
                                            Modifier.oneUiBounceClick {
                                                pathInput = entry.fullPath
                                                viewModel.refreshRemoteDir(entry.fullPath)
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                    contentDescription = null,
                                    tint = if (entry.isDirectory) OneUiCyan else OneUiTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.name,
                                        fontFamily = IosRoundedFontFamily,
                                        fontSize = 13.sp,
                                        color = OneUiTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!entry.isDirectory) {
                                        Text(
                                            text = viewModel.formatBytes(entry.size),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            color = OneUiTextSecondary
                                        )
                                    }
                                }
                                if (!entry.isDirectory) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(OneUiCyanSurface)
                                            .oneUiBounceClick(enabled = isSyncReady && !isTransferring) {
                                                pendingPullEntry = entry
                                                pullSaverLauncher.launch(entry.name)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "Pull",
                                            fontFamily = IosRoundedFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            color = OneUiCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(sectionGap))

            LeavesConsoleCard(
                logsFlow = viewModel.logs,
                isExpanded = isLogExpanded,
                onToggleExpanded = { viewModel.toggleLogExpanded() },
                onClearLogs = { viewModel.clearLogs() },
                onShareLog = { viewModel.shareLogFile() }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
