package com.sid_imp.leaf.ui.components
import androidx.compose.ui.res.stringResource

import com.sid_imp.leaf.R

import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.sid_imp.leaf.ui.FeatureGuideCatalog
import com.sid_imp.leaf.ui.FeatureInfoKey
import com.sid_imp.leaf.ui.FeatureInfoSpec
import com.sid_imp.leaf.ui.theme.*
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassStyles
import kotlinx.coroutines.launch

/**
 * Miuix LayerBackdrop attached to the ambient gradient glow layer so cards,
 * pills, and bars refract real-time liquid glass over the luminous backdrop.
 */
val LocalLeafAmbientBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/**
 * Miuix LayerBackdrop attached to the scrollable screen content layer so
 * overlays, dialogs, and floating FAB pills refract live app content.
 */
val LocalLeafContentBackdrop = compositionLocalOf<LayerBackdrop?> { null }

private fun Shape.toGlassShape(): GlassShape = when (this) {
    CircleShape -> GlassShape(
        topStart = CircleShape.topStart,
        topEnd = CircleShape.topEnd,
        bottomEnd = CircleShape.bottomEnd,
        bottomStart = CircleShape.bottomStart,
        smoothing = 0f
    )
    is CornerBasedShape -> GlassShape(
        topStart = this.topStart,
        topEnd = this.topEnd,
        bottomEnd = this.bottomEnd,
        bottomStart = this.bottomStart
    )
    else -> GlassShape(24.dp)
}

/**
 * Applies Miuix Liquid Glass (`miuix-glass` + `miuix-blur`) when `LeafStyleMode.GLASS` is active.
 * In `OneUI Dark` and `AMOLED Pro`, falls back to crisp flat background + hairline border
 * with zero GPU shader/blur overhead.
 */
@Composable
fun Modifier.leafGlassSurface(
    shape: Shape,
    containerColor: Color,
    borderColor: Color = Color.Transparent,
    borderWidth: Dp = 0.dp,
    blurRadius: Dp = 24.dp,
    noiseFactor: Float = 0.08f,
    useContentHaze: Boolean = false
): Modifier {
    val palette = LocalLeafPalette.current
    val isGlass = palette.isGlass
    val supportsMiuixGlass = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val backdrop = if (isGlass && supportsMiuixGlass) {
        if (useContentHaze) {
            LocalLeafContentBackdrop.current ?: LocalLeafAmbientBackdrop.current
        } else {
            LocalLeafAmbientBackdrop.current
        }
    } else {
        null
    }
    val hasExplicitBorder = borderWidth > 0.dp && borderColor != Color.Transparent
    val effectiveBorderWidth = if (borderWidth > 0.dp) borderWidth else if (isGlass) 0.9.dp else 0.75.dp

    return if (isGlass && backdrop != null) {
        val glassShape = remember(shape) { shape.toGlassShape() }
        val glassStyle = if (useContentHaze) GlassStyles.CommonSmallNormal else GlassStyles.CommonSmallThin
        this
            .glass(
                backdrop = backdrop,
                shape = glassShape,
                style = glassStyle,
                tint = containerColor,
                shading = true
            )
            .then(
                if (hasExplicitBorder) {
                    Modifier.border(effectiveBorderWidth, borderColor, shape)
                } else {
                    Modifier
                }
            )
    } else {
        this
            .clip(shape)
            .background(containerColor)
            .then(
                if (isGlass && !hasExplicitBorder) {
                    Modifier.border(effectiveBorderWidth, OneUiGlassRimBrush, shape)
                } else {
                    Modifier.border(
                        effectiveBorderWidth,
                        if (hasExplicitBorder) borderColor else OneUiCardSubtleRim.copy(alpha = 0.72f),
                        shape
                    )
                }
            )
    }
}

@Composable
fun OneUiGradientBackground(
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalLeafPalette.current
    val isPro = palette.styleMode == LeafStyleMode.PRO_AMOLED
    val isGlass = palette.isGlass
    val supportsMiuixGlass = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val ambientBackdrop = if (supportsMiuixGlass) rememberLayerBackdrop() else null
    val contentBackdrop = if (supportsMiuixGlass) rememberLayerBackdrop() else null

    CompositionLocalProvider(
        LocalLeafAmbientBackdrop provides ambientBackdrop,
        LocalLeafContentBackdrop provides contentBackdrop
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Dedicated ambient backdrop sibling so foreground liquid glass cards & chrome refract it
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isGlass && ambientBackdrop != null) Modifier.layerBackdrop(ambientBackdrop) else Modifier)
                    .background(palette.background)
                    .background(palette.backgroundBrush)
                    .drawWithCache {
                        if (isPro) {
                            onDrawBehind { }
                        } else if (isGlass) {
                            val topCenter = Offset(size.width * 0.82f, size.height * 0.08f)
                            val topRadius = size.width * 0.86f
                            val topBrush = Brush.radialGradient(
                                colors = listOf(palette.primary.copy(alpha = 0.36f), Color.Transparent),
                                center = topCenter,
                                radius = topRadius
                            )
                            val midCenter = Offset(size.width * 0.10f, size.height * 0.44f)
                            val midRadius = size.width * 0.72f
                            val midBrush = Brush.radialGradient(
                                colors = listOf(palette.mint.copy(alpha = 0.22f), Color.Transparent),
                                center = midCenter,
                                radius = midRadius
                            )
                            val bottomCenter = Offset(size.width * 0.78f, size.height * 0.88f)
                            val bottomRadius = size.width * 0.80f
                            val bottomBrush = Brush.radialGradient(
                                colors = listOf(palette.secondary.copy(alpha = 0.30f), Color.Transparent),
                                center = bottomCenter,
                                radius = bottomRadius
                            )
                            onDrawBehind {
                                drawCircle(brush = topBrush, center = topCenter, radius = topRadius)
                                drawCircle(brush = midBrush, center = midCenter, radius = midRadius)
                                drawCircle(brush = bottomBrush, center = bottomCenter, radius = bottomRadius)
                            }
                        } else {
                            val topCenter = Offset(size.width * 0.85f, size.height * 0.08f)
                            val topRadius = size.width * 0.78f
                            val topBrush = Brush.radialGradient(
                                colors = listOf(palette.primary.copy(alpha = 0.13f), Color.Transparent),
                                center = topCenter,
                                radius = topRadius
                            )
                            val bottomCenter = Offset(size.width * 0.14f, size.height * 0.90f)
                            val bottomRadius = size.width * 0.72f
                            val bottomBrush = Brush.radialGradient(
                                colors = listOf(palette.secondary.copy(alpha = 0.08f), Color.Transparent),
                                center = bottomCenter,
                                radius = bottomRadius
                            )
                            onDrawBehind {
                                drawCircle(brush = topBrush, center = topCenter, radius = topRadius)
                                drawCircle(brush = bottomBrush, center = bottomCenter, radius = bottomRadius)
                            }
                        }
                    }
            )
            content()
        }
    }
}

/**
 * Tactile OneUI spring press animation for every card, button, badge, and chip.
 */
fun Modifier.oneUiBounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.968f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "oneUiBounceScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun OneUiCard(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    containerColor: Color = OneUiCardSurface,
    borderColor: Color = Color.Transparent,
    borderWidth: Dp = 0.dp,
    animateSize: Boolean = true,
    contentPadding: PaddingValues? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val metrics = LocalLeafUiMetrics.current
    val resolvedShape = shape ?: RoundedCornerShape(metrics.cardCornerRadiusDp.dp)
    val resolvedPadding = contentPadding ?: PaddingValues(metrics.cardPaddingDp.dp)
    val animatedContainer by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(190),
        label = "oneUiCardBg"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (animateSize) {
                    Modifier.animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.90f,
                            stiffness = 440f
                        )
                    )
                } else {
                    Modifier
                }
            )
            .leafGlassSurface(
                shape = resolvedShape,
                containerColor = animatedContainer,
                borderColor = if (borderWidth > 0.dp && borderColor != Color.Transparent) borderColor else Color.Transparent,
                borderWidth = if (borderWidth > 0.dp) borderWidth else 0.dp,
                blurRadius = 24.dp,
                noiseFactor = 0.07f
            )
            .padding(resolvedPadding),
        content = content
    )
}

@Composable
fun OneUiAnimatedSection(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(tween(150)),
        exit = shrinkVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) + fadeOut(tween(110))
    ) {
        content()
    }
}

@Composable
fun OneUiSwitch(
    checked: Boolean,
    activeTrackColor: Color = OneUiEmerald,
    inactiveTrackColor: Color = OneUiTrack,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) activeTrackColor else inactiveTrackColor,
        animationSpec = tween(180),
        label = "oneUiSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "oneUiSwitchThumb"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) onAccentColor(activeTrackColor) else OneUiTextSecondary,
        animationSpec = tween(160),
        label = "oneUiSwitchThumbColor"
    )

    Box(
        modifier = modifier
            .width(50.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

class AnchorBoundsHolder {
    var bounds by mutableStateOf<Rect?>(null)
}

@Composable
fun rememberAnchorBounds(): AnchorBoundsHolder = remember { AnchorBoundsHolder() }

fun Modifier.trackAnchorBounds(holder: AnchorBoundsHolder): Modifier =
    this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            val rect = coords.boundsInRoot()
            if (holder.bounds != rect) {
                holder.bounds = rect
            }
        }
    }

class OneUiOverlayEntry(
    val key: Any,
    val onDismissRequestState: State<() -> Unit>,
    val originBoundsState: State<Rect?>,
    val scrimColorState: State<Color>,
    val horizontalPaddingState: State<Dp>,
    val verticalPaddingState: State<Dp>,
    val contentState: State<@Composable BoxScope.(triggerDismiss: (() -> Unit) -> Unit) -> Unit>
) {
    var requestDismiss: (() -> Unit)? = null
}

class OneUiOverlayHostState {
    val entries = mutableStateListOf<OneUiOverlayEntry>()
}

val LocalOneUiOverlayHost = staticCompositionLocalOf<OneUiOverlayHostState?> { null }

/**
 * In-window overlay portal host.
 * Renders origin-anchored menus and dialogs directly inside the main window hierarchy
 * so origin bounds and resting target bounds share the exact same root coordinate space,
 * stacked overlays compose cleanly, and system Back triggers smooth collapse-to-origin.
 */
@Composable
fun OneUiOverlayHost(
    content: @Composable BoxScope.() -> Unit
) {
    val hostState = remember { OneUiOverlayHostState() }
    val palette = LocalLeafPalette.current
    val hasOverlay = hostState.entries.isNotEmpty()
    val overlayBlur by animateDpAsState(
        targetValue = if (hasOverlay && palette.isGlass) 22.dp else 0.dp,
        animationSpec = tween(220),
        label = "overlayHostBgBlur"
    )

    CompositionLocalProvider(LocalOneUiOverlayHost provides hostState) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (overlayBlur > 0.5.dp) {
                            Modifier.blur(overlayBlur)
                        } else {
                            Modifier
                        }
                    )
            ) {
                content()
            }

            hostState.entries.forEach { entry ->
                key(entry.key) {
                    OneUiOverlayLayer(entry = entry)
                }
            }
        }
    }

    if (hostState.entries.isNotEmpty()) {
        BackHandler(enabled = true) {
            hostState.entries.lastOrNull()?.requestDismiss?.invoke()
        }
    }
}

@Composable
private fun OneUiOverlayLayer(entry: OneUiOverlayEntry) {
    val metrics = LocalLeafUiMetrics.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var restingBounds by remember { mutableStateOf<Rect?>(null) }
    var isDismissing by remember { mutableStateOf(false) }

    val effectiveHPadding = if (metrics.isCompactWidth) {
        minOf(entry.horizontalPaddingState.value, 12.dp)
    } else {
        entry.horizontalPaddingState.value
    }
    val effectiveVPadding = if (metrics.isShortHeight) {
        minOf(entry.verticalPaddingState.value, 14.dp)
    } else {
        entry.verticalPaddingState.value
    }

    val triggerDismiss: (() -> Unit) -> Unit = { afterDismiss ->
        if (!isDismissing) {
            isDismissing = true
            scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 175,
                        easing = CubicBezierEasing(0.32f, 0f, 0.2f, 1f)
                    )
                )
                entry.onDismissRequestState.value()
                afterDismiss()
            }
        }
    }

    SideEffect {
        entry.requestDismiss = { triggerDismiss {} }
    }
    DisposableEffect(entry) {
        onDispose { entry.requestDismiss = null }
    }

    LaunchedEffect(entry.key) {
        var frameWait = 0
        while (restingBounds == null && frameWait < 2) {
            withFrameNanos { }
            frameWait++
        }
        if (!isDismissing && progress.targetValue < 1f) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = 460f
                )
            )
        }
    }

    val scrimInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val palette = LocalLeafPalette.current

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .background(
                    if (palette.isGlass) Color(0x8A030807) else entry.scrimColorState.value
                )
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = { triggerDismiss {} }
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .displayCutoutPadding()
                .imePadding()
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = { triggerDismiss {} }
                )
                .padding(
                    horizontal = effectiveHPadding,
                    vertical = effectiveVPadding
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = metrics.maxDialogWidthDp.dp)
                    .wrapContentSize()
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached && !isDismissing) {
                            val next = coords.boundsInRoot()
                            if (restingBounds != next) {
                                restingBounds = next
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val p = progress.value.coerceIn(0f, 1f)
                            val target = restingBounds
                            val origin = entry.originBoundsState.value
                            if (target != null && origin != null &&
                                target.width > 1f && target.height > 1f &&
                                origin.width > 1f && origin.height > 1f
                            ) {
                                val minScaleX = (origin.width / target.width).coerceIn(0.18f, 0.96f)
                                val minScaleY = (origin.height / target.height).coerceIn(0.14f, 0.96f)
                                val dx = origin.center.x - target.center.x
                                val dy = origin.center.y - target.center.y
                                scaleX = minScaleX + (1f - minScaleX) * p
                                scaleY = minScaleY + (1f - minScaleY) * p
                                translationX = dx * (1f - p)
                                translationY = dy * (1f - p)
                                alpha = (p / 0.22f).coerceIn(0f, 1f)
                            } else {
                                val s = 0.88f + 0.12f * p
                                scaleX = s
                                scaleY = s
                                translationY = 24f * (1f - p)
                                alpha = (p / 0.24f).coerceIn(0f, 1f)
                            }
                        }
                        .clickable(
                            interactionSource = cardInteraction,
                            indication = null,
                            onClick = {}
                        )
                ) {
                    val render = entry.contentState.value
                    render(this, triggerDismiss)
                }
            }
        }
    }
}

/**
 * Origin-anchored dialog/menu container:
 * - Expands cleanly out from the tapped button, tile, row, or icon bounds.
 * - Collapses smoothly right back into that exact origin position before unmounting.
 */
@Composable
fun AnchoredDialog(
    onDismissRequest: () -> Unit,
    originBounds: Rect? = null,
    scrimColor: Color = Color(0xC8000000),
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 26.dp,
    content: @Composable BoxScope.(triggerDismiss: (() -> Unit) -> Unit) -> Unit
) {
    val overlayHost = LocalOneUiOverlayHost.current
    val currentOnDismiss = rememberUpdatedState(onDismissRequest)
    val currentOrigin = rememberUpdatedState(originBounds)
    val currentScrim = rememberUpdatedState(scrimColor)
    val currentHPadding = rememberUpdatedState(horizontalPadding)
    val currentVPadding = rememberUpdatedState(verticalPadding)
    val currentContent = rememberUpdatedState(content)

    if (overlayHost != null) {
        val overlayKey = remember { Any() }
        val entry = remember(overlayKey) {
            OneUiOverlayEntry(
                key = overlayKey,
                onDismissRequestState = currentOnDismiss,
                originBoundsState = currentOrigin,
                scrimColorState = currentScrim,
                horizontalPaddingState = currentHPadding,
                verticalPaddingState = currentVPadding,
                contentState = currentContent
            )
        }
        DisposableEffect(overlayHost, entry) {
            overlayHost.entries.add(entry)
            onDispose {
                overlayHost.entries.remove(entry)
            }
        }
        return
    }

    val metrics = LocalLeafUiMetrics.current
    val effectiveHPadding = if (metrics.isCompactWidth) minOf(horizontalPadding, 12.dp) else horizontalPadding
    val effectiveVPadding = if (metrics.isShortHeight) minOf(verticalPadding, 14.dp) else verticalPadding

    // Fallback path when rendered outside OneUiOverlayHost (e.g., Compose previews)
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var restingBounds by remember { mutableStateOf<Rect?>(null) }
    var isDismissing by remember { mutableStateOf(false) }

    val triggerDismiss: (() -> Unit) -> Unit = { afterDismiss ->
        if (!isDismissing) {
            isDismissing = true
            scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing)
                )
                currentOnDismiss.value()
                afterDismiss()
            }
        }
    }

    LaunchedEffect(Unit) {
        var frameWait = 0
        while (restingBounds == null && frameWait < 2) {
            withFrameNanos { }
            frameWait++
        }
        if (!isDismissing && progress.targetValue < 1f) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = 510f
                )
            )
        }
    }

    Dialog(
        onDismissRequest = { triggerDismiss {} },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val win = (dialogView.parent as? DialogWindowProvider)?.window
            win?.setDimAmount(0f)
            win?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }

        val dialogLoc = remember { IntArray(2) }
        val scrimInteraction = remember { MutableInteractionSource() }
        val cardInteraction = remember { MutableInteractionSource() }

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                    .background(scrimColor)
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = { triggerDismiss {} }
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = { triggerDismiss {} }
                    )
                    .padding(horizontal = effectiveHPadding, vertical = effectiveVPadding),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = metrics.maxDialogWidthDp.dp)
                        .wrapContentSize()
                        .onGloballyPositioned { coords ->
                            if (coords.isAttached && !isDismissing) {
                                dialogView.getLocationOnScreen(dialogLoc)
                                val next = coords.boundsInRoot().translate(
                                    dialogLoc[0].toFloat(),
                                    dialogLoc[1].toFloat()
                                )
                                if (restingBounds != next) {
                                    restingBounds = next
                                }
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                val p = progress.value.coerceIn(0f, 1f)
                                val target = restingBounds
                                val origin = originBounds
                                if (target != null && origin != null &&
                                    target.width > 1f && target.height > 1f &&
                                    origin.width > 1f && origin.height > 1f
                                ) {
                                    val minScaleX = (origin.width / target.width).coerceIn(0.18f, 0.96f)
                                    val minScaleY = (origin.height / target.height).coerceIn(0.14f, 0.96f)
                                    val dx = origin.center.x - target.center.x
                                    val dy = origin.center.y - target.center.y
                                    scaleX = minScaleX + (1f - minScaleX) * p
                                    scaleY = minScaleY + (1f - minScaleY) * p
                                    translationX = dx * (1f - p)
                                    translationY = dy * (1f - p)
                                    alpha = (p / 0.22f).coerceIn(0f, 1f)
                                } else {
                                    val s = 0.88f + 0.12f * p
                                    scaleX = s
                                    scaleY = s
                                    translationY = 24f * (1f - p)
                                    alpha = (p / 0.24f).coerceIn(0f, 1f)
                                }
                            }
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        content(triggerDismiss)
                    }
                }
            }
        }
    }
}

@Composable
fun OneUiInfoButton(
    onClick: (Rect?) -> Unit,
    tint: Color = OneUiMint,
    badgeBg: Color = OneUiInnerTileElevated,
    modifier: Modifier = Modifier
) {
    val metrics = LocalLeafUiMetrics.current
    val btnScale = metrics.spacingScale.coerceIn(0.88f, 1.10f)
    val anchor = rememberAnchorBounds()
    Box(
        modifier = modifier
            .size((26f * btnScale).dp)
            .trackAnchorBounds(anchor)
            .clip(CircleShape)
            .background(badgeBg)
            .border(1.dp, OneUiCardSubtleRim, CircleShape)
            .oneUiBounceClick(pressedScale = 0.84f) { onClick(anchor.bounds) },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = stringResource(R.string.common_info),
            tint = tint,
            modifier = Modifier.size((15f * btnScale).dp)
        )
    }
}

@Composable
fun OneUiFeatureInfoDialog(
    featureKey: FeatureInfoKey,
    originBounds: Rect? = null,
    onDismiss: () -> Unit
) {
    val metrics = LocalLeafUiMetrics.current
    val spec: FeatureInfoSpec = remember(featureKey) {
        FeatureGuideCatalog.getFeatureInfo(featureKey)
    }
    val accent = if (spec.isCaution) OneUiDangerRed else OneUiEmerald
    val badgeBg = if (spec.isCaution) OneUiDangerBadge else OneUiActiveSurface

    AnchoredDialog(
        onDismissRequest = onDismiss,
        originBounds = originBounds,
        scrimColor = Color(0xC8000000),
        horizontalPadding = metrics.screenHorizontalPaddingDp.dp,
        verticalPadding = 24.dp
    ) { dismiss ->
        OneUiCard(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = metrics.maxMenuHeightDp.dp)
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(metrics.cardCornerRadiusDp.dp),
            containerColor = OneUiCardSurfaceAlt,
            animateSize = false,
            contentPadding = PaddingValues(metrics.cardPaddingDp.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(metrics.badgeMediumSizeDp.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size((metrics.badgeMediumSizeDp * 0.52f).dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(spec.titleRes),
                        fontFamily = IosRoundedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = OneUiTextPrimary,
                        fontSize = metrics.cardTitleSp.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(metrics.badgeSmallSizeDp.dp)
                        .clip(CircleShape)
                        .background(OneUiInnerTile)
                        .oneUiBounceClick(pressedScale = 0.88f) { dismiss {} },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.common_close),
                        tint = OneUiTextSecondary,
                        modifier = Modifier.size((metrics.badgeSmallSizeDp * 0.48f).dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "${stringResource(spec.whatItDoesRes)} ${stringResource(spec.whenToUseRes)}",
                fontFamily = IosRoundedFontFamily,
                fontSize = metrics.bodySp.sp,
                fontWeight = FontWeight.SemiBold,
                color = OneUiTextPrimary,
                lineHeight = (metrics.bodySp + 6f).sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(metrics.innerCornerRadiusDp.dp))
                    .background(OneUiInnerTile)
                    .padding(horizontal = metrics.innerCardPaddingDp.dp, vertical = 11.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = OneUiAmber,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(spec.tipRes),
                    fontFamily = IosRoundedFontFamily,
                    fontSize = metrics.subtitleSp.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OneUiSage,
                    lineHeight = (metrics.subtitleSp + 5f).sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = metrics.actionPillMinHeightDp.dp)
                    .clip(CircleShape)
                    .background(OneUiEmerald)
                    .oneUiBounceClick(pressedScale = 0.97f) { dismiss {} },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.ui_got_it),
                    fontFamily = IosRoundedFontFamily,
                    fontSize = metrics.bodySp.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = OneUiEmeraldDeep
                )
            }
        }
    }
}

@Composable
fun OneUiOnboardingTutorDialog(
    originBounds: Rect? = null,
    onFinish: () -> Unit
) {
    val metrics = LocalLeafUiMetrics.current
    val steps = remember { FeatureGuideCatalog.tutorSteps }
    var currentIndex by remember { mutableIntStateOf(0) }
    val step = steps[currentIndex]
    val isLast = currentIndex == steps.lastIndex
    val accent = if (step.isBlueAccent) OneUiCyan else OneUiEmerald
    val ctaTextColor = if (step.isBlueAccent) OneUiCyanDeep else OneUiEmeraldDeep

    AnchoredDialog(
        onDismissRequest = onFinish,
        originBounds = originBounds,
        scrimColor = Color(0xD4000000),
        horizontalPadding = metrics.screenHorizontalPaddingDp.dp,
        verticalPadding = 24.dp
    ) { dismiss ->
        OneUiCard(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = metrics.maxMenuHeightDp.dp)
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(metrics.cardCornerRadiusDp.dp),
            containerColor = OneUiCardSurfaceAlt,
            animateSize = false,
            contentPadding = PaddingValues(metrics.cardPaddingDp.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(step.badgeRes),
                    fontFamily = IosRoundedFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = stringResource(R.string.ui_skip),
                    fontFamily = IosRoundedFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = OneUiTextSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(OneUiInnerTile)
                        .oneUiBounceClick(pressedScale = 0.92f) { dismiss {} }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = currentIndex,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (fadeIn(tween(180)) + slideInHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) { w -> if (forward) w / 4 else -w / 4 }).togetherWith(
                        fadeOut(tween(110)) + slideOutHorizontally(tween(140)) { w -> if (forward) -w / 4 else w / 4 }
                    )
                },
                label = "tutorStepContent"
            ) { idx ->
                val s = steps[idx]
                val sAccent = if (s.isBlueAccent) OneUiCyan else OneUiEmerald
                val sBadgeBg = if (s.isBlueAccent) OneUiCyanSurface else OneUiActiveSurface

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(metrics.badgeLargeSizeDp.dp)
                                .clip(CircleShape)
                                .background(sBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = s.icon,
                                contentDescription = null,
                                tint = sAccent,
                                modifier = Modifier.size((metrics.badgeLargeSizeDp * 0.50f).dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(s.titleRes),
                                fontFamily = IosRoundedFontFamily,
                                fontSize = metrics.headlineSp.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = OneUiTextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(s.tileFocusRes),
                                fontFamily = IosRoundedFontFamily,
                                fontSize = metrics.subtitleSp.sp,
                                fontWeight = FontWeight.Bold,
                                color = OneUiMint
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(s.explanationRes),
                        fontFamily = IosRoundedFontFamily,
                        fontSize = metrics.bodySp.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OneUiTextPrimary,
                        lineHeight = (metrics.bodySp + 6f).sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(metrics.innerCornerRadiusDp.dp))
                            .background(OneUiInnerTile)
                            .padding(horizontal = metrics.innerCardPaddingDp.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = OneUiAmber,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(s.proTipRes),
                            fontFamily = IosRoundedFontFamily,
                            fontSize = metrics.subtitleSp.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OneUiSage,
                            lineHeight = (metrics.subtitleSp + 5f).sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.forEachIndexed { idx, _ ->
                    val selected = idx == currentIndex
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 24.dp else 7.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "tutorDotWidth"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) accent else OneUiTrack,
                        animationSpec = tween(180),
                        label = "tutorDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(dotWidth)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Update App & Support Links inside Help Guide
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(metrics.innerCornerRadiusDp.dp))
                    .background(OneUiInnerTile)
                    .padding(horizontal = metrics.innerCardPaddingDp.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Update App & Support Links",
                    fontFamily = IosRoundedFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = OneUiMint
                )
                Text(
                    text = "Leaf Flasher is 100% offline. Check GitHub Releases or tap the Leaf Flasher logo anytime to stay up to date.",
                    fontFamily = IosRoundedFontFamily,
                    fontSize = 11.sp,
                    color = OneUiTextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(OneUiActiveSurface)
                            .oneUiBounceClick { uriHandler.openUri("https://github.com/devvsid/LeafFlasher/releases") }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Android Releases", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OneUiEmerald)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(OneUiActiveSurface)
                            .oneUiBounceClick { uriHandler.openUri("https://github.com/devvsid/LeafFlasher-PC/releases") }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("PC Releases", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OneUiCyan)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(OneUiInnerTileElevated)
                        .oneUiBounceClick { uriHandler.openUri("https://t.me/leafflashersupport") }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Telegram Support (@leafflashersupport)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OneUiTextPrimary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentIndex > 0) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(OneUiInnerTile)
                            .oneUiBounceClick(pressedScale = 0.96f) { currentIndex-- },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.action_back),
                            fontFamily = IosRoundedFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = OneUiTextSecondary
                        )
                    }
                }

                val ctaBg by animateColorAsState(
                    targetValue = accent,
                    animationSpec = tween(180),
                    label = "tutorCtaBg"
                )

                Box(
                    modifier = Modifier
                        .weight(if (currentIndex > 0) 1.35f else 1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(ctaBg)
                        .oneUiBounceClick(pressedScale = 0.96f) {
                            if (isLast) dismiss {} else currentIndex++
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isLast) "Start Using App" else "Next Step",
                        fontFamily = IosRoundedFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ctaTextColor
                    )
                }
            }
        }
    }
}

@Composable
fun OneUiUpdateReminderDialog(
    onDismiss: (dontShowAgain: Boolean) -> Unit
) {
    val metrics = LocalLeafUiMetrics.current
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

    AnchoredDialog(
        onDismissRequest = { onDismiss(false) },
        scrimColor = Color(0xD4000000),
        horizontalPadding = metrics.screenHorizontalPaddingDp.dp,
        verticalPadding = 24.dp
    ) { dismiss ->
        OneUiCard(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = metrics.maxMenuHeightDp.dp)
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(metrics.cardCornerRadiusDp.dp),
            containerColor = OneUiCardSurfaceAlt,
            animateSize = false,
            contentPadding = PaddingValues(metrics.cardPaddingDp.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(metrics.badgeMediumSizeDp.dp)
                        .clip(CircleShape)
                        .background(OneUiActiveSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = OneUiEmerald,
                        modifier = Modifier.size((metrics.badgeMediumSizeDp * 0.52f).dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Check for Leaf Flasher Updates",
                        fontFamily = IosRoundedFontFamily,
                        fontSize = metrics.cardTitleSp.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OneUiTextPrimary
                    )
                    Text(
                        text = "100% Offline • Recommended for Device Safety",
                        fontFamily = IosRoundedFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = OneUiMint
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Checking for updates keeps your device safe and improves flashing reliability. Leaf Flasher never connects online by itself — tap below or click the Leaf Flasher logo anytime to check GitHub Releases. You can disable this popup if you prefer, though checking releases regularly is recommended.",
                fontFamily = IosRoundedFontFamily,
                fontSize = metrics.bodySp.sp,
                color = OneUiTextSecondary,
                lineHeight = (metrics.bodySp + 5f).sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OneUiEmerald)
                        .oneUiBounceClick { uriHandler.openUri("https://github.com/devvsid/LeafFlasher/releases") }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Open Android Releases (GitHub)",
                        fontFamily = IosRoundedFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OneUiEmeraldDeep
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OneUiInnerTile)
                        .oneUiBounceClick { uriHandler.openUri("https://github.com/devvsid/LeafFlasher-PC/releases") }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Open PC Releases (Windows & Linux)",
                        fontFamily = IosRoundedFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OneUiCyan
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OneUiInnerTile)
                        .oneUiBounceClick { uriHandler.openUri("https://t.me/leafflashersupport") }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Join Telegram Support (@leafflashersupport)",
                        fontFamily = IosRoundedFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OneUiMint
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(CircleShape)
                        .background(OneUiInnerTile)
                        .oneUiBounceClick { dismiss { onDismiss(true) } },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Do Not Show Again",
                        fontFamily = IosRoundedFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OneUiTextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(CircleShape)
                        .background(OneUiActiveSurface)
                        .oneUiBounceClick { dismiss { onDismiss(false) } },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Dismiss",
                        fontFamily = IosRoundedFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OneUiEmerald
                    )
                }
            }
        }
    }
}
