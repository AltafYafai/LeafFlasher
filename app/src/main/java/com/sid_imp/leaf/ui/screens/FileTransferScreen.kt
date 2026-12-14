package com.sid_imp.leaf.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import com.sid_imp.leaf.ui.ExplorerClipboardOp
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
    val isBusy by viewModel.isExplorerBusy.collectAsState()
    val selection by viewModel.explorerSelection.collectAsState()
    val clipboard by viewModel.explorerClipboard.collectAsState()
    val isLogExpanded by viewModel.isLogExpanded.collectAsState()

    var pathInput by remember(remoteDir) { mutableStateOf(remoteDir) }
    var pendingPullEntry by remember { mutableStateOf<AdbSyncEntry?>(null) }
    var actionEntry by remember { mutableStateOf<AdbSyncEntry?>(null) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    var showWriteFileDialog by remember { mutableStateOf(false) }
    var writeFileName by remember { mutableStateOf("") }
    var writeFileContent by remember { mutableStateOf("") }

    var renameTarget by remember { mutableStateOf<AdbSyncEntry?>(null) }
    var renameText by remember { mutableStateOf("") }

    var confirmDeletePaths by remember { mutableStateOf<List<String>?>(null) }

    val isSyncReady = fastbootMode == FastbootMode.ADB_RECOVERY ||
        fastbootMode == FastbootMode.ADB ||
        fastbootMode == FastbootMode.OS_MTP
    val metrics = LocalLeafUiMetrics.current
    val sectionGap = metrics.sectionGapDp.dp

    val pushPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addTransferPushFiles(uris)
        }
    }

    val hostCopyPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.copyHostFilesToClipboard(uris)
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

            // 1. Recovery / ADB Status Header
            OneUiCard(contentPadding = PaddingValues(metrics.cardPaddingDp.dp)) {
                val (badgeColor, badgeBg, title, subtitle) = when (fastbootMode) {
                    FastbootMode.ADB_RECOVERY -> Quad(
                        OneUiEmerald,
                        OneUiActiveSurface,
                        "Recovery File Manager",
                        "Browse, copy, move, rename, delete, push & pull files"
                    )
                    FastbootMode.ADB -> Quad(
                        OneUiEmerald,
                        OneUiActiveSurface,
                        "ADB File Manager",
                        "USB Debugging connected — full native file explorer"
                    )
                    FastbootMode.OS_MTP -> Quad(
                        OneUiCyan,
                        OneUiCyanSurface,
                        "OS File Transfer (MTP)",
                        "Connected without USB Debugging — browse, copy to/from Phone & delete"
                    )
                    else -> Quad(
                        OneUiAmber,
                        OneUiAmber.copy(alpha = 0.14f),
                        "Waiting for ADB Connection",
                        "Connect in Recovery ADB or OS USB Debugging to manage device files"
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
                            imageVector = if (isSyncReady) Icons.Default.FolderOpen else Icons.Default.Usb,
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

            // 2. ZArchiver-Style Sticky Clipboard Banner (Copy / Move / Host Copy -> Paste Here)
            if (clipboard != null) {
                val isMove = clipboard!!.op == ExplorerClipboardOp.CUT
                val isHostCopy = clipboard!!.op == ExplorerClipboardOp.HOST_COPY
                val clipCount = if (isHostCopy) clipboard!!.hostUris.size else clipboard!!.sourcePaths.size
                val clipColor = if (isMove) OneUiAmber else if (isHostCopy) OneUiCyan else OneUiEmerald
                OneUiCard(
                    containerColor = if (isMove) OneUiAmber.copy(alpha = 0.12f) else OneUiActiveSurface,
                    contentPadding = PaddingValues(horizontal = metrics.cardPaddingDp.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isMove) Icons.Default.ContentCut else Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = clipColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isHostCopy -> "Copy $clipCount file(s) from Phone"
                                    isMove -> "Move $clipCount item(s)"
                                    else -> "Copy $clipCount item(s)"
                                },
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = OneUiTextPrimary
                            )
                            Text(
                                text = "Navigate to destination and tap Paste Here",
                                fontFamily = IosRoundedFontFamily,
                                fontSize = 11.sp,
                                color = OneUiTextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(clipColor)
                                .oneUiBounceClick(enabled = isSyncReady && !isBusy) {
                                    viewModel.pasteClipboardHere()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Paste Here",
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = OneUiEmeraldDeep
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { viewModel.clearClipboard() },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear clipboard",
                                tint = OneUiTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(sectionGap))
            }

            // 3. Active Transfer Progress Card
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
                        if (progress.speedMbPerSec > 0.0) {
                            Text(
                                text = String.format(Locale.US, "%.1f MB/s", progress.speedMbPerSec),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = OneUiMint
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(sectionGap))
            }

            // 4. Device File Explorer Card
            OneUiCard(contentPadding = PaddingValues(metrics.cardPaddingDp.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Device Explorer",
                        fontFamily = IosRoundedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = OneUiTextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExplorerMiniChip(
                            icon = Icons.Default.ArrowUpward,
                            label = "Up",
                            enabled = isSyncReady && remoteDir != "/" && !isListing && !isBusy,
                            onClick = { viewModel.navigateRemoteUp() }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.Refresh,
                            label = "Refresh",
                            enabled = isSyncReady && !isListing && !isBusy,
                            onClick = { viewModel.refreshRemoteDir(pathInput) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick storage path chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("/sdcard", "/sdcard/Download", "/", "/tmp", "/data/local/tmp").forEach { quickPath ->
                        val active = remoteDir == quickPath
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) OneUiActiveSurface else OneUiInnerTile)
                                .oneUiBounceClick(enabled = isSyncReady) {
                                    pathInput = quickPath
                                    viewModel.refreshRemoteDir(quickPath)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = quickPath,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) OneUiMint else OneUiTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Path input + Go
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = pathInput,
                        onValueChange = { pathInput = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        textStyle = LocalTextStyle.current.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = OneUiTextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OneUiEmerald,
                            unfocusedBorderColor = OneUiInnerTileElevated,
                            focusedContainerColor = OneUiInnerTile,
                            unfocusedContainerColor = OneUiInnerTile
                        )
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSyncReady) OneUiEmerald else OneUiInnerTileElevated)
                            .oneUiBounceClick(enabled = isSyncReady && !isListing) {
                                viewModel.refreshRemoteDir(pathInput)
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "Go",
                            fontFamily = IosRoundedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isSyncReady) OneUiEmeraldDeep else OneUiTextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // ZArchiver-style action bar (Selection mode OR Default Create/Upload mode)
                if (selection.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(OneUiInnerTileElevated)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${selection.size} sel",
                            fontFamily = IosRoundedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = OneUiMint,
                            modifier = Modifier.weight(1f)
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.SelectAll,
                            label = "All",
                            enabled = !isBusy,
                            onClick = { viewModel.selectAllExplorerItems() }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.ContentCopy,
                            label = "Copy",
                            enabled = !isBusy,
                            onClick = { viewModel.copyToClipboard(selection.toList()) }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.ContentCut,
                            label = "Cut",
                            enabled = !isBusy,
                            onClick = { viewModel.cutToClipboard(selection.toList()) }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.Download,
                            label = "To Phone",
                            enabled = !isBusy && !isTransferring,
                            tint = OneUiCyan,
                            onClick = {
                                val selEntries = entries.filter { it.fullPath in selection }
                                viewModel.copyRemoteItemsToHostDownloads(selEntries)
                            }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.Delete,
                            label = "Del",
                            enabled = !isBusy,
                            tint = OneUiDangerRed,
                            onClick = { confirmDeletePaths = selection.toList() }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.Close,
                            label = "Clear",
                            enabled = true,
                            onClick = { viewModel.clearExplorerSelection() }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExplorerMiniChip(
                            icon = Icons.Default.CreateNewFolder,
                            label = "+ Folder",
                            enabled = isSyncReady && !isBusy,
                            onClick = {
                                newFolderName = ""
                                showNewFolderDialog = true
                            }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.NoteAdd,
                            label = "+ Write File",
                            enabled = isSyncReady && !isBusy,
                            onClick = {
                                writeFileName = ""
                                writeFileContent = ""
                                showWriteFileDialog = true
                            }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.UploadFile,
                            label = "Upload Files",
                            enabled = isSyncReady && !isTransferring,
                            tint = OneUiEmerald,
                            onClick = { pushPickerLauncher.launch(arrayOf("*/*")) }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.ContentPasteGo,
                            label = "Copy from Phone",
                            enabled = isSyncReady && !isTransferring,
                            tint = OneUiCyan,
                            onClick = { hostCopyPickerLauncher.launch(arrayOf("*/*")) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when {
                    isListing || isBusy -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                color = OneUiEmerald,
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                    remoteError != null -> {
                        Text(
                            text = remoteError!!,
                            fontFamily = IosRoundedFontFamily,
                            fontSize = 12.sp,
                            color = OneUiDangerRed,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    entries.isEmpty() -> {
                        Text(
                            text = if (isSyncReady) "Folder is empty" else "Waiting for ADB connection...",
                            fontFamily = IosRoundedFontFamily,
                            fontSize = 12.sp,
                            color = OneUiTextMuted,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            entries.forEach { entry ->
                                val isSelected = entry.fullPath in selection
                                ExplorerEntryRow(
                                    entry = entry,
                                    sizeText = if (entry.isDirectory) "Folder" else viewModel.formatBytes(entry.size),
                                    isSelected = isSelected,
                                    onToggleSelect = { viewModel.toggleExplorerSelection(entry.fullPath) },
                                    onOpen = {
                                        if (selection.isNotEmpty()) {
                                            viewModel.toggleExplorerSelection(entry.fullPath)
                                        } else if (entry.isDirectory) {
                                            pathInput = entry.fullPath
                                            viewModel.refreshRemoteDir(entry.fullPath)
                                        } else {
                                            actionEntry = entry
                                        }
                                    },
                                    onMore = { actionEntry = entry }
                                )
                            }
                        }
                    }
                }
            }

            // 5. Pending Upload Queue (if user picked local files to push)
            if (pushFiles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(sectionGap))
                OneUiCard(contentPadding = PaddingValues(metrics.cardPaddingDp.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Upload Queue (${pushFiles.size})",
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = OneUiTextPrimary
                            )
                            Text(
                                text = "Destination: $remoteDir",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = OneUiMint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ExplorerMiniChip(
                            icon = Icons.Default.ClearAll,
                            label = "Clear",
                            enabled = !isTransferring,
                            onClick = { viewModel.clearTransferPushFiles() }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        pushFiles.forEach { file ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(OneUiInnerTile)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.InsertDriveFile,
                                    contentDescription = null,
                                    tint = OneUiMint,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.name,
                                        fontFamily = IosRoundedFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = OneUiTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = viewModel.formatBytes(file.size),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = OneUiTextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.removeTransferPushFile(file.uri) },
                                    enabled = !isTransferring,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove",
                                        tint = OneUiTextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSyncReady && !isTransferring) OneUiEmerald else OneUiInnerTileElevated)
                            .oneUiBounceClick(enabled = isSyncReady && !isTransferring) {
                                viewModel.startPushFiles()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Upload ${pushFiles.size} file(s) to $remoteDir",
                            fontFamily = IosRoundedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isSyncReady && !isTransferring) OneUiEmeraldDeep else OneUiTextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(sectionGap))

            // 6. Leaves Console
            LeavesConsoleCard(
                logsFlow = viewModel.logs,
                isExpanded = isLogExpanded,
                onToggleExpanded = { viewModel.toggleLogExpanded() },
                onClearLogs = { viewModel.clearLogs() },
                onShareLog = { viewModel.shareLogFile() }
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // ZArchiver-style Item Action Sheet Dialog
    actionEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { actionEntry = null },
            containerColor = OneUiCardSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                        contentDescription = null,
                        tint = if (entry.isDirectory) OneUiMint else OneUiCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = entry.name,
                        fontFamily = IosRoundedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = OneUiTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = entry.fullPath,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = OneUiTextSecondary
                    )
                    ExplorerActionRow(Icons.Default.ContentCopy, "Copy", OneUiEmerald) {
                        viewModel.copyToClipboard(listOf(entry.fullPath))
                        actionEntry = null
                    }
                    ExplorerActionRow(Icons.Default.ContentCut, "Cut (Move)", OneUiAmber) {
                        viewModel.cutToClipboard(listOf(entry.fullPath))
                        actionEntry = null
                    }
                    if (!entry.isDirectory) {
                        ExplorerActionRow(Icons.Default.EditNote, "View / Edit Text", OneUiMint) {
                            val target = entry
                            actionEntry = null
                            viewModel.readRemoteTextFile(target) { ok, text ->
                                if (ok) {
                                    writeFileName = target.name
                                    writeFileContent = text
                                    showWriteFileDialog = true
                                } else {
                                    viewModel.showWorkspaceBanner(false, text)
                                }
                            }
                        }
                        ExplorerActionRow(Icons.Default.Download, "Copy to Phone Downloads", OneUiCyan) {
                            viewModel.copyRemoteItemsToHostDownloads(listOf(entry))
                            actionEntry = null
                        }
                        ExplorerActionRow(Icons.Default.Download, "Save As (Choose Location)", OneUiMint) {
                            pendingPullEntry = entry
                            actionEntry = null
                            pullSaverLauncher.launch(entry.name)
                        }
                    }
                    ExplorerActionRow(Icons.Default.DriveFileRenameOutline, "Rename", OneUiTextPrimary) {
                        renameTarget = entry
                        renameText = entry.name
                        actionEntry = null
                    }
                    ExplorerActionRow(Icons.Default.Delete, "Delete", OneUiDangerRed) {
                        confirmDeletePaths = listOf(entry.fullPath)
                        actionEntry = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionEntry = null }) {
                    Text("Close", color = OneUiTextSecondary)
                }
            }
        )
    }

    // New Folder Dialog
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = OneUiCardSurface,
            title = { Text("New Folder", color = OneUiTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createRemoteFolder(newFolderName)
                        showNewFolderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OneUiEmerald, contentColor = OneUiEmeraldDeep)
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text("Cancel", color = OneUiTextSecondary)
                }
            }
        )
    }

    // Write / Edit Text File Dialog
    if (showWriteFileDialog) {
        AlertDialog(
            onDismissRequest = { showWriteFileDialog = false },
            containerColor = OneUiCardSurface,
            title = { Text("Write / Edit File", color = OneUiTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = writeFileName,
                        onValueChange = { writeFileName = it },
                        label = { Text("Filename (e.g. notes.txt)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = writeFileContent,
                        onValueChange = { writeFileContent = it },
                        label = { Text("File Contents") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.writeRemoteTextFile(writeFileName, writeFileContent)
                        showWriteFileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OneUiEmerald, contentColor = OneUiEmeraldDeep)
                ) {
                    Text("Save to Device", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWriteFileDialog = false }) {
                    Text("Cancel", color = OneUiTextSecondary)
                }
            }
        )
    }

    // Rename Dialog
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = OneUiCardSurface,
            title = { Text("Rename Item", color = OneUiTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameRemoteItem(target, renameText)
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OneUiEmerald, contentColor = OneUiEmeraldDeep)
                ) {
                    Text("Rename", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = OneUiTextSecondary)
                }
            }
        )
    }

    // Confirm Delete Dialog
    confirmDeletePaths?.let { paths ->
        AlertDialog(
            onDismissRequest = { confirmDeletePaths = null },
            containerColor = OneUiCardSurface,
            title = { Text("Delete ${paths.size} item(s)?", color = OneUiDangerRed, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = paths.joinToString("\n").take(300),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = OneUiTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteRemoteItems(paths)
                        confirmDeletePaths = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OneUiDangerRed, contentColor = OneUiTextPrimary)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeletePaths = null }) {
                    Text("Cancel", color = OneUiTextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExplorerEntryRow(
    entry: AdbSyncEntry,
    sizeText: String,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onOpen: () -> Unit,
    onMore: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) OneUiActiveSurface else OneUiInnerTile)
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onToggleSelect
            )
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggleSelect() },
            colors = CheckboxDefaults.colors(
                checkedColor = OneUiEmerald,
                uncheckedColor = OneUiTextMuted
            ),
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
            contentDescription = null,
            tint = if (entry.isDirectory) OneUiMint else OneUiCyan,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                fontFamily = IosRoundedFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = OneUiTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sizeText,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = OneUiTextSecondary
            )
        }
        IconButton(
            onClick = onMore,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More actions",
                tint = OneUiTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ExplorerActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OneUiInnerTile)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            fontFamily = IosRoundedFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = OneUiTextPrimary
        )
    }
}

@Composable
private fun ExplorerMiniChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    tint: androidx.compose.ui.graphics.Color = OneUiMint,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(OneUiInnerTile)
            .oneUiBounceClick(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) tint else OneUiTextMuted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontFamily = IosRoundedFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = if (enabled) OneUiTextPrimary else OneUiTextMuted
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
