package com.sid_imp.leaf

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.sid_imp.leaf.ui.MainViewModel
import com.sid_imp.leaf.ui.components.DeviceStatusCard
import com.sid_imp.leaf.ui.components.LeafLogo
import com.sid_imp.leaf.ui.components.LeafThemePickerDialog
import com.sid_imp.leaf.ui.components.OneUiGradientBackground
import com.sid_imp.leaf.ui.components.OneUiOnboardingTutorDialog
import com.sid_imp.leaf.ui.components.OneUiOverlayHost
import com.sid_imp.leaf.ui.components.OneUiUpdateReminderDialog
import com.sid_imp.leaf.ui.components.LocalLeafContentHazeState
import com.sid_imp.leaf.ui.components.RebootControlFab
import com.sid_imp.leaf.ui.components.leafGlassSurface
import com.sid_imp.leaf.ui.components.oneUiBounceClick
import dev.chrisbanes.haze.haze
import com.sid_imp.leaf.ui.components.rememberAnchorBounds
import com.sid_imp.leaf.ui.components.trackAnchorBounds
import com.sid_imp.leaf.ui.screens.AdbSideloadScreen
import com.sid_imp.leaf.ui.screens.DeviceControlScreen
import com.sid_imp.leaf.ui.screens.FileTransferScreen
import com.sid_imp.leaf.ui.screens.PartitionFlasherScreen
import com.sid_imp.leaf.ui.screens.ScriptFlasherScreen
import com.sid_imp.leaf.ui.screens.TerminalScreen
import com.sid_imp.leaf.ui.theme.*
import com.sid_imp.leaf.util.AppUpdater
import com.sid_imp.leaf.util.LeafUpdateDialog
import com.sid_imp.leaf.util.ReleaseUpdateInfo

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, android.R.anim.fade_in, android.R.anim.fade_out)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, android.R.anim.fade_in, android.R.anim.fade_out)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        viewModel.attachHostActivity(this)

        handleIntent(intent)

        setContent {
            LeafFlasherTheme {
                OneUiGradientBackground {
                    OneUiOverlayHost {
                        MainAppScreen(viewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.attachHostActivity(this)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.attachHostActivity(this)
        viewModel.scanDevices(force = false)
    }

    override fun finish() {
        super.finish()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val device: android.hardware.usb.UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(android.hardware.usb.UsbManager.EXTRA_DEVICE, android.hardware.usb.UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(android.hardware.usb.UsbManager.EXTRA_DEVICE)
        }
        if (device != null) {
            viewModel.handleUsbDeviceAttached(device)
        } else {
            viewModel.scanDevices(force = false)
        }
    }
}

enum class NavigationTab(@StringRes val titleRes: Int, val icon: ImageVector) {
    ROM_SCRIPT(R.string.tab_flasher, Icons.Default.Home),
    PARTITION(R.string.tab_partition, Icons.Default.Layers),
    SIDELOAD(R.string.tab_sideload, Icons.Default.SystemUpdate),
    FILES(R.string.tab_files, Icons.Default.Folder),
    CONTROLS(R.string.tab_tools, Icons.Default.Tune)
}

@Composable
fun MainAppScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    val metrics = LocalLeafUiMetrics.current
    var selectedTab by remember { mutableStateOf(NavigationTab.ROM_SCRIPT) }
    val showTutor by viewModel.showOnboardingTutor.collectAsState()
    val showUpdateReminder by viewModel.showUpdateReminder.collectAsState()
    val showInteractiveTerminal by viewModel.showInteractiveTerminal.collectAsState()
    val terminalMode by viewModel.terminalMode.collectAsState()
    val terminalConnected by viewModel.terminalConnected.collectAsState()
    val terminalConnecting by viewModel.terminalConnecting.collectAsState()
    val terminalStatusText by viewModel.terminalStatusText.collectAsState()
    val isRecordingTerminal by viewModel.isRecordingTerminal.collectAsState()
    val recordingFileLabel by viewModel.recordingFileLabel.collectAsState()
    val isFlashingActive by viewModel.isFlashingActive.collectAsState()
    val isZipExtracting by viewModel.isZipExtracting.collectAsState()
    val isSingleFlashing by viewModel.isSinglePartitionFlashing.collectAsState()
    val isSelectiveExtracting by viewModel.isSelectiveExtracting.collectAsState()
    val isSideloading by viewModel.isSideloading.collectAsState()
    val isTransferring by viewModel.isTransferring.collectAsState()
    val isExplorerBusy by viewModel.isExplorerBusy.collectAsState()
    val fastbootMode by viewModel.fastbootMode.collectAsState()
    val isAdbExplorerEnabled = fastbootMode.isFileExplorerSupported
    LaunchedEffect(isAdbExplorerEnabled, isTransferring, isExplorerBusy) {
        if (!isAdbExplorerEnabled && !isTransferring && !isExplorerBusy && selectedTab == NavigationTab.FILES) {
            selectedTab = NavigationTab.ROM_SCRIPT
        }
    }
    val focusMode = isFlashingActive || isZipExtracting || isSingleFlashing || isSelectiveExtracting || isSideloading || isTransferring
    val helpTutorAnchor = rememberAnchorBounds()
    var tutorOriginBounds by remember { mutableStateOf<Rect?>(null) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showRebootFabMenu by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
    var refreshSpinStep by remember { mutableIntStateOf(0) }
    val palette = LocalLeafPalette.current

    LaunchedEffect(appVersion) {
        if (appVersion.isNotBlank()) {
            availableUpdate = AppUpdater.checkForUpdate(appVersion)
        }
    }
    val refreshRotation by animateFloatAsState(
        targetValue = refreshSpinStep * 360f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "headerRefreshSpin"
    )

    LaunchedEffect(focusMode, showInteractiveTerminal) {
        if (focusMode || showInteractiveTerminal) {
            showRebootFabMenu = false
        }
    }

    val topContentMaxWidth = (if (focusMode) metrics.maxFocusContentWidthDp else metrics.maxContentWidthDp).dp
    val contentHazeState = LocalLeafContentHazeState.current

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.then(
            if (palette.isGlass && contentHazeState != null) {
                Modifier.haze(state = contentHazeState)
            } else {
                Modifier
            }
        ),
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.statusBars.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
                    )
                    .padding(
                        horizontal = metrics.screenHorizontalPaddingDp.dp,
                        vertical = if (metrics.isShortHeight) 4.dp else 7.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = topContentMaxWidth)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .oneUiBounceClick(pressedScale = 0.96f) { viewModel.openUpdateReminder() }
                    ) {
                        LeafLogo(size = (metrics.headerLogoSizeDp * 0.86f).dp, animated = false)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Leaf",
                            style = TextStyle(
                                brush = LeafBrandTitleBrush,
                                fontFamily = IosRoundedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (metrics.brandTitleSp - 1f).sp,
                                letterSpacing = 0.2.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (appVersion.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .leafGlassSurface(
                                        shape = CircleShape,
                                        containerColor = palette.surface,
                                        blurRadius = 18.dp
                                    )
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "v$appVersion",
                                    fontFamily = IosRoundedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = metrics.captionSp.sp,
                                    color = palette.primary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = focusMode,
                        transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(130))) },
                        label = "headerRightMode"
                    ) { inFocus ->
                        if (!inFocus) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (metrics.isCompactWidth) 5.dp else 7.dp)
                            ) {
                                val btnSize = (metrics.headerButtonSizeDp * 0.90f).dp
                                val iconSize = (metrics.headerButtonSizeDp * 0.44f).dp
                                Box(
                                    modifier = Modifier
                                        .size(btnSize)
                                        .leafGlassSurface(
                                            shape = CircleShape,
                                            containerColor = palette.surface,
                                            blurRadius = 18.dp
                                        )
                                        .oneUiBounceClick(pressedScale = 0.88f) {
                                            viewModel.openInteractiveTerminal()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Terminal,
                                        contentDescription = "Open Terminal",
                                        tint = palette.secondary,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(btnSize)
                                        .leafGlassSurface(
                                            shape = CircleShape,
                                            containerColor = palette.surface,
                                            blurRadius = 18.dp
                                        )
                                        .oneUiBounceClick(pressedScale = 0.88f) {
                                            showThemePicker = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Palette,
                                        contentDescription = "Theme & Appearance",
                                        tint = palette.primary,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(btnSize)
                                        .trackAnchorBounds(helpTutorAnchor)
                                        .leafGlassSurface(
                                            shape = CircleShape,
                                            containerColor = palette.surface,
                                            blurRadius = 18.dp
                                        )
                                        .oneUiBounceClick(pressedScale = 0.88f) {
                                            tutorOriginBounds = helpTutorAnchor.bounds
                                            viewModel.openOnboardingTutor()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = stringResource(R.string.cd_open_guide),
                                        tint = palette.mint,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(btnSize)
                                        .leafGlassSurface(
                                            shape = CircleShape,
                                            containerColor = palette.surface,
                                            blurRadius = 18.dp
                                        )
                                        .oneUiBounceClick(pressedScale = 0.88f) {
                                            refreshSpinStep++
                                            viewModel.scanDevices(force = true)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = stringResource(R.string.cd_refresh_usb),
                                        tint = palette.primary,
                                        modifier = Modifier
                                            .size(iconSize)
                                            .graphicsLayer { rotationZ = refreshRotation }
                                    )
                                }
                            }
                        } else {
                            OneUiHeaderFocusBadge(
                                label = when {
                                    isZipExtracting -> stringResource(R.string.badge_unpacking)
                                    isSelectiveExtracting -> stringResource(R.string.badge_extracting)
                                    isSideloading -> stringResource(R.string.badge_sideloading)
                                    isSingleFlashing -> stringResource(R.string.badge_installing)
                                    isTransferring -> "Transferring"
                                    else -> stringResource(R.string.badge_flashing)
                                },
                                isBlueAccent = isSideloading || isTransferring
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = !focusMode,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                ) + fadeIn(tween(180)),
                exit = shrinkVertically(
                    animationSpec = tween(160, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(120))
            ) {
                // Fluid Spring-Animated OneUI Floating Pill Dock (default 4 tabs intact; Files tab shown when ADB/Recovery is connected)
                val tabs = remember(isAdbExplorerEnabled) {
                    if (isAdbExplorerEnabled) {
                        listOf(
                            NavigationTab.ROM_SCRIPT,
                            NavigationTab.PARTITION,
                            NavigationTab.SIDELOAD,
                            NavigationTab.FILES,
                            NavigationTab.CONTROLS
                        )
                    } else {
                        listOf(
                            NavigationTab.ROM_SCRIPT,
                            NavigationTab.PARTITION,
                            NavigationTab.SIDELOAD,
                            NavigationTab.CONTROLS
                        )
                    }
                }
                val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
                val activePillColor by animateColorAsState(
                    targetValue = if (selectedTab == NavigationTab.SIDELOAD) OneUiCyan else OneUiEmerald,
                    animationSpec = tween(220),
                    label = "dockActivePillColor"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.navigationBars.union(
                                WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                            )
                        )
                        .padding(
                            horizontal = metrics.screenHorizontalPaddingDp.dp,
                            vertical = if (metrics.isShortHeight) 6.dp else 10.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .widthIn(max = metrics.dockMaxWidthDp.dp)
                            .fillMaxWidth()
                            .height(metrics.dockHeightDp.dp)
                            .leafGlassSurface(
                                shape = CircleShape,
                                containerColor = OneUiCardSurface,
                                borderColor = if (palette.isGlass) Color.Transparent else palette.border,
                                borderWidth = if (palette.isGlass) 0.dp else 1.dp,
                                blurRadius = 28.dp,
                                noiseFactor = 0.09f
                            )
                            .padding(5.dp)
                    ) {
                        val tabWidth = maxWidth / tabs.size
                        val indicatorOffset by animateDpAsState(
                            targetValue = tabWidth * selectedIndex,
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = 460f
                            ),
                            label = "dockSliderOffset"
                        )

                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(tabWidth)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(activePillColor)
                        )

                        val dockIconSize = (19f * metrics.spacingScale.coerceIn(0.88f, 1.08f)).dp
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tabs.forEach { tab ->
                                val isSelected = selectedTab == tab
                                val activeFg = onAccentColor(activePillColor)
                                val fgColor by animateColorAsState(
                                    targetValue = if (isSelected) activeFg else OneUiTextSecondary,
                                    animationSpec = tween(180),
                                    label = "oneUiDockFg"
                                )
                                val iconScale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.08f else 0.96f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "dockIconScale"
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .oneUiBounceClick(pressedScale = 0.94f) { selectedTab = tab }
                                        .padding(horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    val tabTitle = stringResource(tab.titleRes)
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tabTitle,
                                        tint = fgColor,
                                        modifier = Modifier
                                            .size(dockIconSize)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tabTitle,
                                        fontFamily = IosRoundedFontFamily,
                                        fontSize = metrics.dockLabelSp.sp,
                                        letterSpacing = if (metrics.isNarrowOrZoomed) (-0.2).sp else 0.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = fgColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Always keep rich device telemetry bar visible (including during flashing & file transfers)
            val activeOpLabel = when {
                isZipExtracting -> stringResource(R.string.badge_unpacking)
                isSelectiveExtracting -> stringResource(R.string.badge_extracting)
                isSideloading -> stringResource(R.string.badge_sideloading)
                isSingleFlashing -> stringResource(R.string.badge_installing)
                isTransferring -> "Transferring"
                isFlashingActive -> stringResource(R.string.badge_flashing)
                else -> null
            }
            OneUiDeviceStatusBar(
                viewModel = viewModel,
                activeOperationLabel = activeOpLabel,
                isCompact = focusMode
            )

            OneUiWorkspaceBannerHost(viewModel = viewModel)

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enterEasing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                    (fadeIn(tween(240, easing = enterEasing)) + slideInHorizontally(tween(250, easing = enterEasing)) { w ->
                        if (forward) w / 16 else -w / 16
                    }).togetherWith(
                        fadeOut(tween(130, easing = FastOutSlowInEasing)) + slideOutHorizontally(tween(140, easing = FastOutSlowInEasing)) { w ->
                            if (forward) -w / 16 else w / 16
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "oneUiTabTransition"
            ) { tab ->
                when (tab) {
                    NavigationTab.ROM_SCRIPT -> ScriptFlasherScreen(viewModel)
                    NavigationTab.PARTITION -> PartitionFlasherScreen(viewModel)
                    NavigationTab.SIDELOAD -> AdbSideloadScreen(viewModel)
                    NavigationTab.FILES -> FileTransferScreen(viewModel)
                    NavigationTab.CONTROLS -> DeviceControlScreen(viewModel)
                }
            }
        }
    }

    if (!focusMode && !showInteractiveTerminal && !showThemePicker) {
        val dockVerticalPadding = if (metrics.isShortHeight) 6.dp else 10.dp
        val fabBottomClearance = metrics.dockHeightDp.dp + (dockVerticalPadding * 2) + 10.dp
        RebootControlFab(
            expanded = showRebootFabMenu,
            mode = fastbootMode,
            bottomClearance = fabBottomClearance,
            onToggle = { showRebootFabMenu = !showRebootFabMenu },
            onDismiss = { showRebootFabMenu = false },
            onReboot = { target -> viewModel.rebootDevice(target) }
        )
    }
    }

    if (showThemePicker && !showInteractiveTerminal) {
        LeafThemePickerDialog(
            currentVersion = appVersion,
            onUpdateFound = { info -> availableUpdate = info },
            onDismiss = { showThemePicker = false }
        )
    }

    availableUpdate?.let { info ->
        LeafUpdateDialog(
            info = info,
            currentVersion = appVersion,
            onDismiss = { availableUpdate = null }
        )
    }

    if (showInteractiveTerminal) {
        TerminalScreen(
            terminal = viewModel.interactiveTerminal,
            mode = terminalMode,
            isConnected = terminalConnected,
            isConnecting = terminalConnecting,
            statusText = terminalStatusText,
            isRecording = isRecordingTerminal,
            recordingLabel = recordingFileLabel,
            onBack = { viewModel.closeInteractiveTerminal() },
            onReconnect = { viewModel.connectInteractiveTerminal() },
            onDisconnect = { viewModel.disconnectInteractiveTerminal() },
            onSendRaw = { viewModel.sendTerminalRaw(it) },
            onSendLine = { viewModel.sendTerminalLine(it) },
            onResize = { cols, rows -> viewModel.resizeTerminal(cols, rows) },
            onClear = { viewModel.clearTerminal() },
            onStartRecording = { uri, name -> viewModel.startTerminalRecording(uri, name) },
            onStopRecording = { viewModel.stopTerminalRecording() }
        )
    } else if (showTutor && !focusMode) {
        OneUiOnboardingTutorDialog(
            originBounds = tutorOriginBounds,
            onFinish = { viewModel.completeOnboardingTutor() }
        )
    } else if (showUpdateReminder && !focusMode) {
        OneUiUpdateReminderDialog(
            onDismiss = { dontShowAgain -> viewModel.dismissUpdateReminder(dontShowAgain) }
        )
    }
}

@Composable
private fun OneUiHeaderFocusBadge(
    label: String,
    isBlueAccent: Boolean
) {
    val metrics = LocalLeafUiMetrics.current
    val accent = if (isBlueAccent) OneUiCyan else OneUiEmerald
    val bg = if (isBlueAccent) OneUiCyanSurface else OneUiActiveSurface
    val pulseTransition = rememberInfiniteTransition(label = "headerFocusPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "headerFocusDotAlpha"
    )
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .graphicsLayer { alpha = pulseAlpha }
                .clip(CircleShape)
                .background(accent)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = IosRoundedFontFamily,
            fontSize = metrics.captionSp.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
private fun OneUiDeviceStatusBar(
    viewModel: MainViewModel,
    activeOperationLabel: String? = null,
    isCompact: Boolean = false
) {
    val metrics = LocalLeafUiMetrics.current
    val palette = LocalLeafPalette.current
    val mode by viewModel.fastbootMode.collectAsState()
    val deviceInfo by viewModel.deviceInfo.collectAsState()
    val isAdbAwaitingAuth by viewModel.adbAwaitingAuth.collectAsState()
    var expanded by remember { mutableStateOf(false) }

    val isConnected = mode.isBootloaderOrFastbootd ||
        mode.isAdbConnected ||
        mode == com.sid_imp.leaf.fastboot.FastbootMode.OS_MTP
    val isTransitioning = mode == com.sid_imp.leaf.fastboot.FastbootMode.RECONNECTING || isAdbAwaitingAuth

    val accentColor by animateColorAsState(
        targetValue = when (mode) {
            com.sid_imp.leaf.fastboot.FastbootMode.BOOTLOADER,
            com.sid_imp.leaf.fastboot.FastbootMode.FASTBOOTD -> palette.primary
            com.sid_imp.leaf.fastboot.FastbootMode.ADB_SIDELOAD,
            com.sid_imp.leaf.fastboot.FastbootMode.RECONNECTING -> palette.secondary
            com.sid_imp.leaf.fastboot.FastbootMode.ADB_RECOVERY,
            com.sid_imp.leaf.fastboot.FastbootMode.ADB,
            com.sid_imp.leaf.fastboot.FastbootMode.OS_MTP -> palette.mint
            com.sid_imp.leaf.fastboot.FastbootMode.DISCONNECTED -> if (isAdbAwaitingAuth) OneUiAmber else OneUiDangerRed
        },
        animationSpec = tween(220),
        label = "statusBarAccent"
    )
    val barBg by animateColorAsState(
        targetValue = when {
            isConnected -> accentColor.copy(alpha = 0.14f)
            isTransitioning -> accentColor.copy(alpha = 0.12f)
            else -> palette.surface
        },
        animationSpec = tween(220),
        label = "statusBarBg"
    )
    val barBorder by animateColorAsState(
        targetValue = when {
            isConnected || isTransitioning -> accentColor.copy(alpha = 0.50f)
            else -> palette.border
        },
        animationSpec = tween(220),
        label = "statusBarBorder"
    )

    val pulseAlpha = if (isConnected || isTransitioning) {
        val pulse = rememberInfiniteTransition(label = "statusBarPulse")
        val a by pulse.animateFloat(
            initialValue = if (isTransitioning) 0.30f else 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isTransitioning) 650 else 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "statusBarPulseAlpha"
        )
        a
    } else {
        1f
    }

    val statusIcon = when {
        mode == com.sid_imp.leaf.fastboot.FastbootMode.ADB_SIDELOAD -> Icons.Default.SystemUpdate
        mode.isBootloaderOrFastbootd -> Icons.Default.Bolt
        mode.isAdbConnected || mode == com.sid_imp.leaf.fastboot.FastbootMode.OS_MTP -> Icons.Default.Usb
        else -> Icons.Default.UsbOff
    }

    val modeLabel = when (mode) {
        com.sid_imp.leaf.fastboot.FastbootMode.BOOTLOADER -> "BOOTLOADER"
        com.sid_imp.leaf.fastboot.FastbootMode.FASTBOOTD -> "FASTBOOTD"
        com.sid_imp.leaf.fastboot.FastbootMode.ADB_SIDELOAD -> "SIDELOAD"
        com.sid_imp.leaf.fastboot.FastbootMode.ADB_RECOVERY -> "RECOVERY"
        com.sid_imp.leaf.fastboot.FastbootMode.ADB -> "ADB"
        com.sid_imp.leaf.fastboot.FastbootMode.OS_MTP -> "MTP"
        com.sid_imp.leaf.fastboot.FastbootMode.RECONNECTING -> "RECONNECT"
        com.sid_imp.leaf.fastboot.FastbootMode.DISCONNECTED -> if (isAdbAwaitingAuth) "AUTH" else "OFFLINE"
    }

    val primaryText = when {
        mode == com.sid_imp.leaf.fastboot.FastbootMode.DISCONNECTED && isAdbAwaitingAuth -> "Allow USB debugging…"
        mode == com.sid_imp.leaf.fastboot.FastbootMode.DISCONNECTED -> "No device connected"
        mode == com.sid_imp.leaf.fastboot.FastbootMode.RECONNECTING -> "Reconnecting device…"
        else -> deviceInfo?.productName?.takeIf { it.isNotBlank() && it != "Unknown" } ?: "Android Device"
    }

    val slotBadge = deviceInfo?.currentSlot?.takeIf {
        mode.isBootloaderOrFastbootd && (it.equals("a", true) || it.equals("b", true))
    }?.uppercase()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = metrics.screenHorizontalPaddingDp.dp,
                vertical = 3.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = if (isCompact) metrics.maxFocusContentWidthDp.dp else metrics.maxContentWidthDp.dp)
                .fillMaxWidth()
                .leafGlassSurface(
                    shape = RoundedCornerShape(if (isCompact) 16.dp else 20.dp),
                    containerColor = barBg,
                    borderColor = if (isConnected || isTransitioning || !palette.isGlass) barBorder else Color.Transparent,
                    borderWidth = if (isConnected || isTransitioning || !palette.isGlass) 1.dp else 0.dp,
                    blurRadius = 22.dp
                )
                .oneUiBounceClick(pressedScale = 0.985f) { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = if (isCompact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val readableAccent = readableAccentOnDark(accentColor)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(if (isCompact) 26.dp else 32.dp)
                        .clip(RoundedCornerShape(if (isCompact) 9.dp else 11.dp))
                        .background(accentColor.copy(alpha = if (isConnected || isTransitioning) 0.24f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = readableAccent,
                        modifier = Modifier.size(if (isCompact) 15.dp else 17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = primaryText,
                        fontFamily = IosRoundedFontFamily,
                        fontSize = if (isCompact) 12.5.sp else 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isConnected || isTransitioning) OneUiTextPrimary else OneUiTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when {
                        activeOperationLabel != null -> if (slotBadge != null) "$activeOperationLabel • Slot $slotBadge" else activeOperationLabel
                        isConnected && slotBadge != null -> "Connected • Slot $slotBadge"
                        isConnected -> "Connected via USB"
                        isAdbAwaitingAuth -> "Tap Allow on the target phone"
                        else -> "Tap to expand diagnostics"
                    }
                    Text(
                        text = subtitle,
                        fontFamily = IosRoundedFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activeOperationLabel != null) readableAccentOnDark(palette.secondary) else if (isConnected) readableAccent else OneUiTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = if (isConnected || isTransitioning) 0.22f else 0.14f))
                        .border(0.75.dp, accentColor.copy(alpha = 0.42f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 3.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .graphicsLayer { alpha = pulseAlpha }
                                .clip(CircleShape)
                                .background(readableAccent)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = modeLabel,
                            fontFamily = IosRoundedFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = readableAccent,
                            maxLines = 1
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Hide details" else "Show details",
                    tint = readableAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            DeviceStatusCard(
                mode = mode,
                deviceInfo = deviceInfo,
                onRefreshScan = { viewModel.scanDevices(force = true) },
                isAdbAwaitingAuth = isAdbAwaitingAuth,
                modifier = Modifier
                    .widthIn(max = metrics.maxContentWidthDp.dp)
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun OneUiWorkspaceBannerHost(viewModel: MainViewModel) {
    val metrics = LocalLeafUiMetrics.current
    val banner by viewModel.workspaceBanner.collectAsState()
    LaunchedEffect(banner.visible, banner.isSuccess, banner.text) {
        if (banner.visible) {
            kotlinx.coroutines.delay(5000L)
            viewModel.dismissWorkspaceBanner()
        }
    }
    AnimatedVisibility(
        visible = banner.visible,
        enter = expandVertically(
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
        ) + fadeIn(tween(180)),
        exit = shrinkVertically(
            animationSpec = tween(280, easing = FastOutSlowInEasing)
        ) + fadeOut(tween(260))
    ) {
        val accent = if (banner.isSuccess) OneUiEmerald else OneUiDangerRed
        val bg = if (banner.isSuccess) OneUiActiveSurface else OneUiDangerSurface
        val prefix = if (banner.isSuccess) {
            stringResource(R.string.ui_banner_success)
        } else {
            stringResource(R.string.ui_banner_failed)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = metrics.screenHorizontalPaddingDp.dp,
                    vertical = 5.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = metrics.maxContentWidthDp.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bg)
                    .padding(horizontal = 15.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (banner.isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "$prefix • ${banner.text}",
                    fontFamily = IosRoundedFontFamily,
                    color = accent,
                    fontSize = metrics.bodySp.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(OneUiCardSurface)
                        .oneUiBounceClick(pressedScale = 0.88f) { viewModel.dismissWorkspaceBanner() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = OneUiTextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
