package com.sid_imp.leaf.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sid_imp.leaf.fastboot.AdbSyncEntry
import com.sid_imp.leaf.fastboot.AdbTransferDirection
import com.sid_imp.leaf.fastboot.AdbTransferState
import com.sid_imp.leaf.fastboot.FastbootMode
import com.sid_imp.leaf.ui.ExplorerClipboardOp
import com.sid_imp.leaf.ui.ExplorerPane
import com.sid_imp.leaf.ui.MainViewModel
import com.sid_imp.leaf.ui.components.LeavesConsoleCard
import com.sid_imp.leaf.ui.components.OneUiCard
import com.sid_imp.leaf.ui.components.StorageRootOption
import com.sid_imp.leaf.ui.components.StorageVolumeHelper
import com.sid_imp.leaf.ui.components.oneUiBounceClick
import com.sid_imp.leaf.ui.theme.*
import java.io.File
import java.util.Locale

private fun hasHostBrowsePermission(context: android.content.Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }
}

@Composable
fun FileTransferScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val fastbootMode by viewModel.fastbootMode.collectAsState()
    val explorerPane by viewModel.explorerPane.collectAsState()
    val remoteDir by viewModel.transferRemoteDir.collectAsState()
    val remoteEntries by viewModel.transferEntries.collectAsState()
    val isListingRemote by viewModel.isListingRemoteDir.collectAsState()
    val remoteError by viewModel.remoteDirError.collectAsState()
    val remoteSelection by viewModel.explorerSelection.collectAsState()

    val hostDir by viewModel.hostBrowserDir.collectAsState()
    val hostEntries by viewModel.hostEntries.collectAsState()
    val isListingHost by viewModel.isListingHostDir.collectAsState()
    val hostError by viewModel.hostDirError.collectAsState()
    val hostSelection by viewModel.hostSelection.collectAsState()

    val isHostPane = explorerPane == ExplorerPane.HOST
    val activeDir = if (isHostPane) hostDir else remoteDir
    val entries = if (isHostPane) hostEntries else remoteEntries
    val isListing = if (isHostPane) isListingHost else isListingRemote
    val activeError = if (isHostPane) hostError else remoteError
    val selection = if (isHostPane) hostSelection else remoteSelection

    val pushFiles by viewModel.transferPushFiles.collectAsState()
    val progress by viewModel.transferProgress.collectAsState()
    val isTransferring by viewModel.isTransferring.collectAsState()
    val isBusy by viewModel.isExplorerBusy.collectAsState()
    val clipboard by viewModel.explorerClipboard.collectAsState()
    val isLogExpanded by viewModel.isLogExpanded.collectAsState()

    var hasHostStoragePerm by remember { mutableStateOf(hasHostBrowsePermission(context)) }
    var hostVolumes by remember { mutableStateOf<List<StorageRootOption>>(emptyList()) }
    var pathInput by remember(activeDir, explorerPane) { mutableStateOf(activeDir) }
    var pendingPullEntry by remember { mutableStateOf<AdbSyncEntry?>(null) }
    var actionEntry by remember { mutableStateOf<AdbSyncEntry?>(null) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    var showWriteFileDialog by remember { mutableStateOf(false) }
    var writeFileName by remember { mutableStateOf("") }
    var writeFileContent by remember { mutableStateOf("") }
    var showPathEditBar by remember { mutableStateOf(false) }

    var renameTarget by remember { mutableStateOf<AdbSyncEntry?>(null) }
    var renameText by remember { mutableStateOf("") }

    var confirmDeletePaths by remember { mutableStateOf<List<String>?>(null) }

    val legacyPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasHostStoragePerm = granted
        if (granted) viewModel.refreshHostDir(hostDir)
    }

    val isSyncReady = fastbootMode == FastbootMode.ADB_RECOVERY ||
        fastbootMode == FastbootMode.ADB ||
        fastbootMode == FastbootMode.OS_MTP
    val isPaneReady = if (isHostPane) hasHostStoragePerm else isSyncReady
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

    LaunchedEffect(isSyncReady, fastbootMode) {
        hasHostStoragePerm = hasHostBrowsePermission(context)
        hostVolumes = StorageVolumeHelper.discoverRemovableStorageRoots(context)
        if (isSyncReady && remoteEntries.isEmpty() && remoteError == null) {
            viewModel.refreshRemoteDir(remoteDir)
        }
    }

    LaunchedEffect(isHostPane, hasHostStoragePerm) {
        if (isHostPane && hasHostStoragePerm) {
            viewModel.refreshHostDir(hostDir)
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
                val isMove = clipboard!!.op == ExplorerClipboardOp.CUT || clipboard!!.op == ExplorerClipboardOp.HOST_CUT
                val isHostCopy = clipboard!!.op == ExplorerClipboardOp.HOST_COPY || clipboard!!.op == ExplorerClipboardOp.HOST_CUT
                val clipCount = if (clipboard!!.sourcePaths.isNotEmpty()) clipboard!!.sourcePaths.size else clipboard!!.hostUris.size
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
                                    clipboard!!.op == ExplorerClipboardOp.HOST_CUT -> "Move $clipCount item(s) from Host"
                                    clipboard!!.op == ExplorerClipboardOp.HOST_COPY -> "Copy $clipCount item(s) from Host"
                                    isMove -> "Move $clipCount item(s) from Target"
                                    else -> "Copy $clipCount item(s) from Target"
                                },
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = OneUiTextPrimary
                            )
                            Text(
                                text = "Open any Host or Target folder and tap Paste Here",
                                fontFamily = IosRoundedFontFamily,
                                fontSize = 11.sp,
                                color = OneUiTextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(clipColor)
                                .oneUiBounceClick(enabled = isPaneReady && !isBusy) {
                                    viewModel.pasteClipboardHere()
                                }
                                .padding(horizontal = 13.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Paste Here",
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = onAccentColor(clipColor)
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
                    if (progress.totalBytes > 0L || !isTransferring) {
                        LinearProgressIndicator(
                            progress = { (progress.percent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = accent,
                            trackColor = OneUiInnerTileElevated
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = accent,
                            trackColor = OneUiInnerTileElevated
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val transferredText = viewModel.formatBytes(progress.bytesTransferred)
                        val totalText = if (progress.totalBytes > 0L) {
                            " / ${viewModel.formatBytes(progress.totalBytes)} (${progress.percent}%)"
                        } else {
                            ""
                        }
                        Text(
                            text = "$transferredText$totalText",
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

            // 4. Native Dual-Device File Explorer Card (Exact Choose-ROM Browser UI + Host/Target Switch)
            OneUiCard(
                containerColor = OneUiCardSurfaceAlt,
                contentPadding = PaddingValues(metrics.cardPaddingDp.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(metrics.badgeMediumSizeDp.dp)
                                .clip(CircleShape)
                                .background(OneUiActiveSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = OneUiEmerald,
                                modifier = Modifier.size((metrics.badgeMediumSizeDp * 0.50f).dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Leaf File Browser",
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = OneUiTextPrimary,
                                fontSize = metrics.cardTitleSp.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isHostPane) "Host Phone Storage (Tap folder, long-press to select)"
                                else "Target Device Storage (Tap folder, long-press to select)",
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.Medium,
                                color = OneUiTextSecondary,
                                fontSize = metrics.captionSp.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(metrics.badgeSmallSizeDp.dp)
                            .clip(CircleShape)
                            .background(OneUiInnerTile)
                            .oneUiBounceClick(enabled = isPaneReady && !isListing && !isBusy, pressedScale = 0.88f) {
                                hasHostStoragePerm = hasHostBrowsePermission(context)
                                if (isHostPane) viewModel.refreshHostDir(pathInput) else viewModel.refreshRemoteDir(pathInput)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = OneUiMint,
                            modifier = Modifier.size((metrics.badgeSmallSizeDp * 0.48f).dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2-Option Segmented Pill Switcher: Host Device | Target Device
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(OneUiInnerTile)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        Triple(ExplorerPane.HOST, "Host Device", Icons.Default.Smartphone),
                        Triple(ExplorerPane.TARGET, "Target Device", Icons.Default.Usb)
                    ).forEach { (pane, label, ico) ->
                        val active = explorerPane == pane
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) OneUiEmerald else androidx.compose.ui.graphics.Color.Transparent)
                                .oneUiBounceClick { viewModel.setExplorerPane(pane) }
                                .padding(vertical = 8.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = ico,
                                contentDescription = null,
                                tint = if (active) OneUiEmeraldDeep else OneUiTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = if (active) OneUiEmeraldDeep else OneUiTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!(isHostPane && !hasHostStoragePerm)) {
                    // Breadcrumb Bar matching Choose ROM Dialog
                    val phoneRootPath = remember { Environment.getExternalStorageDirectory()?.path }
                    val breadcrumbLabel = remember(activeDir, isHostPane, hostVolumes, fastbootMode) {
                        if (isHostPane) {
                            val pairs = hostVolumes.flatMap { opt -> listOf(opt.dir.path to opt.label, opt.id to opt.label).distinct() }
                            StorageVolumeHelper.formatStorageBreadcrumb(activeDir, phoneRootPath, pairs)
                        } else if (fastbootMode == FastbootMode.OS_MTP && activeDir == "/") {
                            "MTP Storages"
                        } else {
                            activeDir
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(metrics.innerCornerRadiusDp.dp))
                            .background(OneUiInnerTile)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeDir != "/") {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(OneUiActiveSurface)
                                    .oneUiBounceClick(enabled = isPaneReady && !isListing && !isBusy, pressedScale = 0.88f) {
                                        if (isHostPane) viewModel.navigateHostUp() else viewModel.navigateRemoteUp()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Up",
                                    tint = OneUiEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = breadcrumbLabel,
                            fontFamily = FontFamily.Monospace,
                            color = OneUiMint,
                            fontSize = metrics.captionSp.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showPathEditBar = !showPathEditBar },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Path",
                                tint = OneUiTextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    if (showPathEditBar) {
                        Spacer(modifier = Modifier.height(6.dp))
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
                                    .background(if (isPaneReady) OneUiEmerald else OneUiInnerTileElevated)
                                    .oneUiBounceClick(enabled = isPaneReady && !isListing) {
                                        if (isHostPane) viewModel.refreshHostDir(pathInput) else viewModel.refreshRemoteDir(pathInput)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = "Go",
                                    fontFamily = IosRoundedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isPaneReady) OneUiEmeraldDeep else OneUiTextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Shortcut Chips matching Choose ROM native browser
                    val quickPaths: List<Triple<String, String, androidx.compose.ui.graphics.vector.ImageVector>> = remember(isHostPane, hostVolumes, fastbootMode) {
                        if (isHostPane) {
                            val base = mutableListOf<Triple<String, String, androidx.compose.ui.graphics.vector.ImageVector>>()
                            val ext = Environment.getExternalStorageDirectory()?.absolutePath
                            val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)?.absolutePath
                            if (!dl.isNullOrBlank()) base.add(Triple("Downloads", dl, Icons.Default.Download))
                            if (!ext.isNullOrBlank()) {
                                base.add(Triple("Phone Storage", ext, Icons.Default.Smartphone))
                                base.add(Triple("LeafFlasher", File(ext, "Download/LeafFlasher").absolutePath, Icons.Default.FolderSpecial))
                            }
                            hostVolumes.forEach { v ->
                                base.add(Triple(v.label, v.dir.absolutePath, if (v.isSdCard) Icons.Default.SdCard else Icons.Default.Usb))
                            }
                            base
                        } else if (fastbootMode == FastbootMode.OS_MTP) {
                            listOf(Triple("MTP Storages", "/", Icons.Default.Usb))
                        } else {
                            listOf(
                                Triple("/sdcard", "/sdcard", Icons.Default.Smartphone),
                                Triple("Downloads", "/sdcard/Download", Icons.Default.Download),
                                Triple("/storage/emulated/0", "/storage/emulated/0", Icons.Default.Folder),
                                Triple("/", "/", Icons.Default.FolderOpen),
                                Triple("/tmp", "/tmp", Icons.Default.Terminal),
                                Triple("/data/local/tmp", "/data/local/tmp", Icons.Default.Code)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPaths.forEach { (label, quickPath, ico) ->
                            val active = activeDir == quickPath
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) OneUiActiveSurface else OneUiInnerTile)
                                    .oneUiBounceClick(enabled = isPaneReady) {
                                        pathInput = quickPath
                                        if (isHostPane) viewModel.refreshHostDir(quickPath) else viewModel.refreshRemoteDir(quickPath)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = ico,
                                    contentDescription = null,
                                    tint = if (active) OneUiMint else OneUiTextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = label,
                                    fontFamily = IosRoundedFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (active) OneUiMint else OneUiTextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                // ZArchiver-style action bar (Selection mode OR Default Create/Upload mode)
                if (selection.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(OneUiInnerTileElevated)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${selection.size} sel",
                            fontFamily = IosRoundedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = OneUiMint
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.SelectAll,
                            label = "All",
                            enabled = !isBusy,
                            onClick = { if (isHostPane) viewModel.selectAllHostItems() else viewModel.selectAllExplorerItems() }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.ContentCopy,
                            label = "Copy",
                            enabled = !isBusy,
                            onClick = {
                                if (isHostPane) viewModel.copyHostPathsToClipboard(selection.toList())
                                else viewModel.copyToClipboard(selection.toList())
                            }
                        )
                        ExplorerMiniChip(
                            icon = Icons.Default.ContentCut,
                            label = "Cut",
                            enabled = !isBusy,
                            onClick = {
                                if (isHostPane) viewModel.cutHostPathsToClipboard(selection.toList())
                                else viewModel.cutToClipboard(selection.toList())
                            }
                        )
                        if (!isHostPane) {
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
                        }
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
                            onClick = { if (isHostPane) viewModel.clearHostSelection() else viewModel.clearExplorerSelection() }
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
                            enabled = isPaneReady && !isBusy,
                            onClick = {
                                newFolderName = ""
                                showNewFolderDialog = true
                            }
                        )
                        ExplorerMiniChip(
                            icon = Icons.AutoMirrored.Filled.NoteAdd,
                            label = "+ Write File",
                            enabled = isPaneReady && !isBusy,
                            onClick = {
                                writeFileName = ""
                                writeFileContent = ""
                                showWriteFileDialog = true
                            }
                        )
                        if (!isHostPane) {
                            ExplorerMiniChip(
                                icon = Icons.Default.UploadFile,
                                label = "System Upload",
                                enabled = isSyncReady && !isTransferring,
                                tint = OneUiEmerald,
                                onClick = { pushPickerLauncher.launch(arrayOf("*/*")) }
                            )
                            ExplorerMiniChip(
                                icon = Icons.Default.ContentPasteGo,
                                label = "Pick from Phone",
                                enabled = isSyncReady && !isTransferring,
                                tint = OneUiCyan,
                                onClick = { hostCopyPickerLauncher.launch(arrayOf("*/*")) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when {
                    isHostPane && !hasHostStoragePerm -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(metrics.innerCornerRadiusDp.dp))
                                .background(OneUiInnerTile)
                                .padding(metrics.cardPaddingDp.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(metrics.badgeLargeSizeDp.dp)
                                    .clip(CircleShape)
                                    .background(OneUiActiveSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderSpecial,
                                    contentDescription = null,
                                    tint = OneUiEmerald,
                                    modifier = Modifier.size((metrics.badgeLargeSizeDp * 0.50f).dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Browse Storage Inside the App",
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = OneUiTextPrimary,
                                fontSize = metrics.cardTitleSp.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Allow storage access to browse Downloads, Phone Storage, and SD Card directly inside Leaf File Browser.",
                                fontFamily = IosRoundedFontFamily,
                                fontSize = metrics.subtitleSp.sp,
                                color = OneUiTextSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = metrics.actionPillMinHeightDp.dp)
                                    .clip(CircleShape)
                                    .background(OneUiEmerald)
                                    .oneUiBounceClick(pressedScale = 0.97f) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            val uri = Uri.parse("package:${context.packageName}")
                                            context.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, uri))
                                        } else {
                                            legacyPermLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Allow Storage Access",
                                    fontFamily = IosRoundedFontFamily,
                                    color = OneUiEmeraldDeep,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = metrics.bodySp.sp
                                )
                            }
                        }
                    }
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
                    activeError != null -> {
                        Text(
                            text = activeError,
                            fontFamily = IosRoundedFontFamily,
                            fontSize = 12.sp,
                            color = OneUiDangerRed,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    entries.isEmpty() -> {
                        Text(
                            text = if (isPaneReady) "Folder is empty" else "Waiting for connection...",
                            fontFamily = IosRoundedFontFamily,
                            fontSize = 12.sp,
                            color = OneUiTextMuted,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            entries.forEach { entry ->
                                val isSelected = entry.fullPath in selection
                                val isFolderLike = entry.isDirectory || entry.isSymlink
                                ExplorerEntryRow(
                                    entry = entry,
                                    isFolderLike = isFolderLike,
                                    showCheckbox = selection.isNotEmpty(),
                                    sizeText = if (isFolderLike) (if (entry.isSymlink) "Link" else "") else viewModel.formatBytes(entry.size),
                                    isSelected = isSelected,
                                    onToggleSelect = {
                                        if (isHostPane) viewModel.toggleHostSelection(entry.fullPath)
                                        else viewModel.toggleExplorerSelection(entry.fullPath)
                                    },
                                    onOpen = {
                                        if (selection.isNotEmpty()) {
                                            if (isHostPane) viewModel.toggleHostSelection(entry.fullPath)
                                            else viewModel.toggleExplorerSelection(entry.fullPath)
                                        } else if (isFolderLike) {
                                            pathInput = entry.fullPath
                                            if (isHostPane) viewModel.refreshHostDir(entry.fullPath)
                                            else viewModel.refreshRemoteDir(entry.fullPath)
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

            Spacer(modifier = Modifier.height(if (clipboard != null) 84.dp else 20.dp))
        }

        // Floating Paste Pill FAB (visible while scrolling any folder with items in clipboard)
        val activeClip = clipboard
        if (activeClip != null) {
            val isMove = activeClip.op == ExplorerClipboardOp.CUT || activeClip.op == ExplorerClipboardOp.HOST_CUT
            val isHostCopy = activeClip.op == ExplorerClipboardOp.HOST_COPY || activeClip.op == ExplorerClipboardOp.HOST_CUT
            val clipCount = if (activeClip.sourcePaths.isNotEmpty()) activeClip.sourcePaths.size else activeClip.hostUris.size
            val clipColor = if (isMove) OneUiAmber else if (isHostCopy) OneUiCyan else OneUiEmerald
            val canPaste = isPaneReady && !isBusy && !isTransferring
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .clip(CircleShape)
                    .background(if (canPaste) clipColor else OneUiInnerTileElevated)
                    .border(
                        width = 1.dp,
                        color = if (canPaste) Color.White.copy(alpha = 0.2f) else OneUiCardSubtleRim,
                        shape = CircleShape
                    )
                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .oneUiBounceClick(enabled = canPaste, pressedScale = 0.94f) {
                            viewModel.pasteClipboardHere()
                        }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = null,
                        tint = if (canPaste) OneUiEmeraldDeep else OneUiTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBusy || isTransferring) "Pasting..." else if (isMove) "Move Here ($clipCount)" else "Paste Here ($clipCount)",
                        fontFamily = IosRoundedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = if (canPaste) OneUiEmeraldDeep else OneUiTextMuted,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.16f))
                        .oneUiBounceClick(enabled = !isBusy && !isTransferring, pressedScale = 0.88f) {
                            viewModel.clearClipboard()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear clipboard",
                        tint = if (canPaste) OneUiEmeraldDeep else OneUiTextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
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
                        if (isHostPane) viewModel.copyHostPathsToClipboard(listOf(entry.fullPath))
                        else viewModel.copyToClipboard(listOf(entry.fullPath))
                        actionEntry = null
                    }
                    ExplorerActionRow(Icons.Default.ContentCut, "Cut (Move)", OneUiAmber) {
                        if (isHostPane) viewModel.cutHostPathsToClipboard(listOf(entry.fullPath))
                        else viewModel.cutToClipboard(listOf(entry.fullPath))
                        actionEntry = null
                    }
                    if (!entry.isDirectory && !entry.isSymlink) {
                        ExplorerActionRow(Icons.Default.EditNote, "View / Edit Text", OneUiMint) {
                            val target = entry
                            actionEntry = null
                            val reader = if (isHostPane) viewModel::readHostTextFile else viewModel::readRemoteTextFile
                            reader(target) { ok, text ->
                                if (ok) {
                                    writeFileName = target.name
                                    writeFileContent = text
                                    showWriteFileDialog = true
                                } else {
                                    viewModel.showWorkspaceBanner(false, text)
                                }
                            }
                        }
                        if (!isHostPane) {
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
                        if (isHostPane) viewModel.createHostFolder(newFolderName)
                        else viewModel.createRemoteFolder(newFolderName)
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
                        if (isHostPane) viewModel.writeHostTextFile(writeFileName, writeFileContent)
                        else viewModel.writeRemoteTextFile(writeFileName, writeFileContent)
                        showWriteFileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OneUiEmerald, contentColor = OneUiEmeraldDeep)
                ) {
                    Text(if (isHostPane) "Save to Host" else "Save to Target", fontWeight = FontWeight.Bold)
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
                        if (isHostPane) viewModel.renameHostItem(target, renameText)
                        else viewModel.renameRemoteItem(target, renameText)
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
                        if (isHostPane) viewModel.deleteHostItems(paths)
                        else viewModel.deleteRemoteItems(paths)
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
    isFolderLike: Boolean,
    showCheckbox: Boolean,
    sizeText: String,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onOpen: () -> Unit,
    onMore: () -> Unit
) {
    val low = entry.name.lowercase(Locale.US)
    val isArchive = !isFolderLike && (low.endsWith(".zip") || low.endsWith(".7z") || low.endsWith(".tar") ||
        low.endsWith(".tgz") || low.endsWith(".txz") || low.endsWith(".tar.gz") || low.endsWith(".tar.xz") || low.endsWith(".tar.zst"))
    val isImg = !isFolderLike && (low.endsWith(".img") || low.endsWith(".bin") || low.endsWith(".raw"))
    val isScript = !isFolderLike && (low.endsWith(".sh") || low.endsWith(".bat"))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(OneUiChipShape)
            .background(
                when {
                    isSelected -> OneUiActiveSurface
                    isArchive -> OneUiCyanSurface.copy(alpha = 0.14f)
                    else -> androidx.compose.ui.graphics.Color.Transparent
                }
            )
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onToggleSelect
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showCheckbox) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() },
                colors = CheckboxDefaults.colors(
                    checkedColor = OneUiEmerald,
                    uncheckedColor = OneUiTextMuted
                ),
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = when {
                isFolderLike -> Icons.Default.Folder
                isArchive -> Icons.Default.FolderZip
                isImg -> Icons.Default.Memory
                isScript -> Icons.Default.Terminal
                else -> Icons.Default.Description
            },
            contentDescription = null,
            tint = when {
                isFolderLike -> OneUiMint
                isArchive -> OneUiCyan
                isImg -> OneUiEmerald
                isScript -> OneUiMint
                else -> OneUiTextMuted
            },
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = entry.name,
            fontFamily = IosRoundedFontFamily,
            color = if (isFolderLike || isArchive || isImg || isScript) OneUiTextPrimary else OneUiTextSecondary,
            fontWeight = if (isFolderLike || isArchive || isImg) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (isArchive) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(OneUiCyan)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = entry.name.substringAfterLast('.').uppercase(Locale.US),
                    fontFamily = IosRoundedFontFamily,
                    color = OneUiCyanDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp
                )
            }
        } else if (sizeText.isNotEmpty()) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = sizeText,
                fontFamily = FontFamily.Monospace,
                color = OneUiTextMuted,
                fontSize = 10.sp
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        IconButton(
            onClick = onMore,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More actions",
                tint = OneUiTextSecondary,
                modifier = Modifier.size(16.dp)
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
