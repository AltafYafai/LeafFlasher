package com.sid_imp.leaf.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.sid_imp.leaf.ui.components.liquid.InnerShadow
import com.sid_imp.leaf.ui.components.liquid.innerShadow
import com.sid_imp.leaf.ui.components.liquid.lens
import com.sid_imp.leaf.ui.theme.IosRoundedFontFamily
import com.sid_imp.leaf.ui.theme.LocalLeafPalette
import com.sid_imp.leaf.ui.theme.LocalLeafUiMetrics
import com.sid_imp.leaf.ui.theme.OneUiCardSurface
import com.sid_imp.leaf.ui.theme.OneUiCyan
import com.sid_imp.leaf.ui.theme.OneUiEmerald
import com.sid_imp.leaf.ui.theme.OneUiGlassRimBrush
import com.sid_imp.leaf.ui.theme.OneUiTextPrimary
import com.sid_imp.leaf.ui.theme.OneUiTextSecondary
import com.sid_imp.leaf.ui.theme.onAccentColor
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.EdgeLightSource
import top.yukonga.miuix.kmp.material.EdgePeak
import top.yukonga.miuix.kmp.material.EdgeStroke
import top.yukonga.miuix.kmp.material.drawEdgeStroke
import kotlin.math.abs
import kotlin.math.roundToInt

data class LiquidNavItem(
    val title: String,
    val icon: ImageVector,
    val useCyanAccent: Boolean = false
)

@Stable
private class CombinedNavBackdrop(
    private val first: Backdrop,
    private val second: Backdrop
) : Backdrop {
    override val isCoordinatesDependent: Boolean =
        first.isCoordinatesDependent || second.isCoordinatesDependent
    override val offsetResidualX: Float get() = first.offsetResidualX
    override val offsetResidualY: Float get() = first.offsetResidualY

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Float
    ) {
        with(first) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
        with(second) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
    }
}

private val LiquidDockSpecular = EdgeStroke(
    width = 1.dp,
    bevel = 2.dp,
    color = Color.White.copy(alpha = 0.22f),
    primary = EdgeLightSource(0.5f, -0.35f, -0.08f, intensity = 1.0f),
    secondary = EdgeLightSource(0.5f, 0.85f, -0.5f, intensity = 0.45f),
    peak = EdgePeak.Dual
)

/**
 * Floating capsule navigation bar powered by SukiSU-Nova / AndroidLiquidGlass
 * `drawBackdrop` + 7-band chromatic-aberration SDF `lens(...)` refraction shader:
 * - Razor-sharp icons in the lens center; optical refraction + rainbow dispersion at the rim.
 * - Independent leading/trailing spring edges stretch the pill fluidly across tabs.
 * - Smooth press & drag with zero mid-drag screen rebuilds; commits tab on release.
 */
@Composable
fun LiquidGlassNavBar(
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pagerFraction: Float? = null,
    height: Dp = LocalLeafUiMetrics.current.dockHeightDp.dp,
    maxWidth: Dp = LocalLeafUiMetrics.current.dockMaxWidthDp.dp
) {
    if (items.isEmpty()) return
    val clampedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val palette = LocalLeafPalette.current
    val metrics = LocalLeafUiMetrics.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val supportsLiquidLens = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val isGlass = palette.isGlass

    val insetPx = with(density) { 4.dp.toPx() }
    val lensOverhangPx = with(density) { 10.dp.toPx() }

    val activeItem = items[clampedIndex]
    val activeAccent by animateColorAsState(
        targetValue = if (activeItem.useCyanAccent) OneUiCyan else OneUiEmerald,
        animationSpec = tween(220),
        label = "liquidDockAccent"
    )

    var barWidthPx by remember { mutableIntStateOf(0) }
    var isPressed by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragHoverIndex by remember { mutableIntStateOf(clampedIndex) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }

    val slotWidth = if (barWidthPx > 0) {
        ((barWidthPx - insetPx * 2f) / items.size).coerceAtLeast(1f)
    } else {
        0f
    }

    // Two independent spring-driven edges so the pill stretches like liquid as it travels
    val pillLeft = remember { Animatable(0f) }
    val pillRight = remember { Animatable(0f) }

    fun springToSlot(targetIdx: Int, immediate: Boolean = false) {
        if (slotWidth <= 0f) return
        val targetLeft = insetPx + targetIdx * slotWidth
        val targetRight = targetLeft + slotWidth
        if (immediate || pillRight.value <= pillLeft.value) {
            scope.launch {
                pillLeft.snapTo(targetLeft)
                pillRight.snapTo(targetRight)
            }
            return
        }
        val movingRight = targetLeft >= pillLeft.value
        val leadSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 560f)
        val trailSpring = spring<Float>(dampingRatio = 0.80f, stiffness = 340f)
        scope.launch { pillLeft.animateTo(targetLeft, if (movingRight) trailSpring else leadSpring) }
        scope.launch { pillRight.animateTo(targetRight, if (movingRight) leadSpring else trailSpring) }
    }

    LaunchedEffect(clampedIndex, items.size, slotWidth) {
        if (!isDragging && pagerFraction == null && slotWidth > 0f) {
            springToSlot(clampedIndex, immediate = pillRight.value <= pillLeft.value)
        }
    }
    LaunchedEffect(pagerFraction, slotWidth, isDragging) {
        if (!isDragging && pagerFraction != null && slotWidth > 0f) {
            val targetLeft = insetPx + pagerFraction * slotWidth
            val targetRight = targetLeft + slotWidth
            pillLeft.snapTo(targetLeft)
            pillRight.snapTo(targetRight)
        }
    }

    // Lens lift progress: 0f = resting flush inside bar, 1f = expanded refracting glass droplet
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed || isDragging) 1f else 0f,
        animationSpec = spring(
            dampingRatio = if (isPressed || isDragging) 0.60f else 0.78f,
            stiffness = if (isPressed || isDragging) 460f else 340f
        ),
        label = "liquidLensProgress"
    )
    val smoothVelocity by animateFloatAsState(
        targetValue = if (isDragging) dragVelocity else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f),
        label = "liquidDragVel"
    )

    val onSelectLatest by rememberUpdatedState(onSelect)
    val clampedIndexLatest by rememberUpdatedState(clampedIndex)
    val dockIconSize = (19f * metrics.spacingScale.coerceIn(0.88f, 1.08f)).dp

    // Capture the live sibling screen backdrop (ambient orbs + page content — NEVER bottomBar!)
    val ambientBackdrop = LocalLeafAmbientBackdrop.current
    val contentBackdrop = LocalLeafContentBackdrop.current
    val baseBackdrop = remember(ambientBackdrop, contentBackdrop) {
        when {
            ambientBackdrop != null && contentBackdrop != null ->
                CombinedNavBackdrop(ambientBackdrop, contentBackdrop)
            else -> ambientBackdrop ?: contentBackdrop
        }
    }
    // Hidden accent-colored duplicate of the tabs row, captured into tabsBackdrop so the
    // lifted lens refracts sharp accent-tinted icons with chromatic edge dispersion!
    val tabsBackdrop = if (supportsLiquidLens && isGlass) rememberLayerBackdrop() else null
    val combinedLensBackdrop = remember(baseBackdrop, tabsBackdrop) {
        when {
            baseBackdrop != null && tabsBackdrop != null -> CombinedNavBackdrop(baseBackdrop, tabsBackdrop)
            else -> tabsBackdrop ?: baseBackdrop
        }
    }

    val containerColor = if (isGlass) Color(0x6B0F1A18) else OneUiCardSurface

    Box(
        modifier = modifier
            .widthIn(max = maxWidth)
            .fillMaxWidth()
            .height(height)
            .onSizeChanged { barWidthPx = it.width }
            .pointerInput(items.size, slotWidth) {
                if (slotWidth <= 0f) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    isDragging = false
                    dragVelocity = 0f
                    var lastX = down.position.x
                    val startSlot = ((lastX - insetPx) / slotWidth)
                        .toInt()
                        .coerceIn(0, items.lastIndex)
                    dragHoverIndex = startSlot

                    val touchSlop = viewConfiguration.touchSlop
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.changedToUp()) {
                            val finalIdx = ((change.position.x - insetPx) / slotWidth)
                                .toInt()
                                .coerceIn(0, items.lastIndex)
                            isPressed = false
                            isDragging = false
                            dragVelocity = 0f
                            if (finalIdx != clampedIndexLatest) {
                                onSelectLatest(finalIdx)
                            }
                            springToSlot(finalIdx)
                            change.consume()
                            break
                        }

                        val dx = change.position.x - down.position.x
                        if (!isDragging && abs(dx) > touchSlop) {
                            isDragging = true
                        }
                        if (isDragging) {
                            val vx = change.position.x - lastX
                            lastX = change.position.x
                            dragVelocity = (vx / 28f).coerceIn(-1f, 1f)
                            val minCenter = insetPx + slotWidth * 0.5f
                            val maxCenter = barWidthPx - insetPx - slotWidth * 0.5f
                            val clampedCenter = change.position.x.coerceIn(minCenter, maxCenter)

                            val targetLeft = (clampedCenter - slotWidth * 0.5f)
                                .coerceIn(insetPx - lensOverhangPx, barWidthPx - insetPx - slotWidth + lensOverhangPx)
                            val targetRight = (clampedCenter + slotWidth * 0.5f)
                                .coerceIn(insetPx + slotWidth - lensOverhangPx, barWidthPx - insetPx + lensOverhangPx)

                            scope.launch {
                                pillLeft.snapTo(targetLeft)
                                pillRight.snapTo(targetRight)
                            }

                            val hoverIdx = ((clampedCenter - insetPx) / slotWidth)
                                .toInt()
                                .coerceIn(0, items.lastIndex)
                            if (hoverIdx != dragHoverIndex) {
                                dragHoverIndex = hoverIdx
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            change.consume()
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // 1. Background capsule shell with subtle blur + optical edge refraction (zero milky fog!)
        Box(
            modifier = Modifier
                .zIndex(0f)
                .fillMaxSize()
                .shadow(
                    elevation = if (isGlass) 14.dp else 10.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .then(
                    if (isGlass && supportsLiquidLens && baseBackdrop != null) {
                        Modifier.drawBackdrop(
                            backdrop = baseBackdrop,
                            shape = { CircleShape },
                            effects = {
                                padding = maxOf(padding, 36.dp.toPx())
                                blur(4.dp.toPx(), 4.dp.toPx())
                                lens(
                                    refractionHeight = 20.dp.toPx(),
                                    refractionAmount = 20.dp.toPx()
                                )
                            },
                            onDrawFront = { drawEdgeStroke(CircleShape, LiquidDockSpecular, 0.85f) },
                            layerBlock = {
                                val w = size.width.coerceAtLeast(1f)
                                val s = 1f + (10.dp.toPx() / w) * pressProgress
                                scaleX = s
                                scaleY = s
                            },
                            onDrawSurface = { drawRect(containerColor) }
                        )
                    } else {
                        Modifier
                            .clip(CircleShape)
                            .background(containerColor)
                            .border(
                                1.dp,
                                if (isGlass) OneUiGlassRimBrush else Brush.linearGradient(listOf(palette.border, palette.border)),
                                CircleShape
                            )
                    }
                )
        )

        // 2a. Hidden accent-colored duplicate row recorded into tabsBackdrop for crisp lens refraction
        if (isGlass && supportsLiquidLens && tabsBackdrop != null && baseBackdrop != null) {
            Row(
                modifier = Modifier
                    .zIndex(0.5f)
                    .fillMaxSize()
                    .padding(horizontal = 4.dp)
                    .clearAndSetSemantics { }
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .drawBackdrop(
                        backdrop = baseBackdrop,
                        shape = { CircleShape },
                        effects = {
                            blur(4.dp.toPx(), 4.dp.toPx())
                            lens(
                                refractionHeight = 20.dp.toPx(),
                                refractionAmount = 20.dp.toPx()
                            )
                        },
                        onDrawSurface = { drawRect(containerColor) }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, item ->
                    val isLensTarget = idx == (if (isDragging) dragHoverIndex else clampedIndex)
                    val lensItemScale by animateFloatAsState(
                        targetValue = if (isLensTarget) 1.24f else 1.12f,
                        animationSpec = spring(
                            dampingRatio = 0.65f,
                            stiffness = 460f
                        ),
                        label = "liquidLensItemZoom"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp)
                            .graphicsLayer {
                                scaleX = lensItemScale
                                scaleY = lensItemScale
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = activeAccent,
                            modifier = Modifier.size(dockIconSize)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.title,
                            fontFamily = IosRoundedFontFamily,
                            fontSize = metrics.dockLabelSp.sp,
                            letterSpacing = if (metrics.isNarrowOrZoomed) (-0.2).sp else 0.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = activeAccent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2b. Resting pill underneath visible icons
        val restBgColor = if (isGlass) Color.White.copy(alpha = 0.14f) else activeAccent
        Box(
            modifier = Modifier
                .zIndex(1f)
                .layout { measurable, constraints ->
                    val start = pillLeft.value.roundToInt()
                    val width = (pillRight.value - pillLeft.value)
                        .roundToInt()
                        .coerceAtLeast(1)
                    val baseHeight = (constraints.maxHeight - (insetPx * 2f).roundToInt()).coerceAtLeast(1)
                    val placeable = measurable.measure(
                        constraints.copy(
                            minWidth = width,
                            maxWidth = width,
                            minHeight = baseHeight,
                            maxHeight = baseHeight
                        )
                    )
                    val topOffset = ((constraints.maxHeight - baseHeight) / 2f).roundToInt()
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place(IntOffset(start, topOffset))
                    }
                }
                .graphicsLayer {
                    if (isGlass && supportsLiquidLens) {
                        alpha = (1f - pressProgress).coerceIn(0f, 1f)
                    } else {
                        alpha = 1f
                        val s = 1f + 0.04f * pressProgress
                        scaleX = s
                        scaleY = s
                    }
                }
                .clip(CircleShape)
                .background(restBgColor)
                .then(
                    if (isGlass) {
                        Modifier.border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    } else {
                        Modifier
                    }
                )
        )

        // 2c. Visible crisp icons & labels row
        Row(
            modifier = Modifier
                .zIndex(2f)
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val activeFg = onAccentColor(activeAccent)
            items.forEachIndexed { idx, item ->
                val isSelected = idx == (if (isDragging) dragHoverIndex else clampedIndex)
                val targetFg = when {
                    isSelected && isGlass -> activeAccent
                    isSelected -> activeFg
                    isGlass -> OneUiTextPrimary
                    else -> OneUiTextSecondary
                }
                val fgColor by animateColorAsState(
                    targetValue = targetFg,
                    animationSpec = tween(160),
                    label = "liquidDockFg"
                )
                val iconScale by animateFloatAsState(
                    targetValue = when {
                        isSelected && (isPressed || isDragging) -> 1.22f
                        isSelected -> 1.08f
                        else -> 0.96f
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "liquidDockIconScale"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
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
                        text = item.title,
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

        // 3. Expanding Liquid Glass Lens ABOVE icons with real SDF refraction + 7-band chromatic dispersion!
        if (isGlass && supportsLiquidLens && combinedLensBackdrop != null) {
            Box(
                modifier = Modifier
                    .zIndex(3f)
                    .layout { measurable, constraints ->
                        val rawStart = pillLeft.value
                        val rawEnd = pillRight.value
                        val expandX = lensOverhangPx * pressProgress
                        val start = (rawStart - expandX).roundToInt()
                        val width = ((rawEnd + expandX) - (rawStart - expandX))
                            .roundToInt()
                            .coerceAtLeast(1)
                        val baseHeight = (constraints.maxHeight - (insetPx * 2f).roundToInt()).coerceAtLeast(1)
                        val expandedHeight = (baseHeight + (lensOverhangPx * 2.1f * pressProgress).roundToInt())
                        val placeable = measurable.measure(
                            constraints.copy(
                                minWidth = width,
                                maxWidth = width,
                                minHeight = expandedHeight,
                                maxHeight = expandedHeight
                            )
                        )
                        val topOffset = ((constraints.maxHeight - expandedHeight) / 2f).roundToInt()
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(IntOffset(start, topOffset))
                        }
                    }
                    .graphicsLayer {
                        alpha = pressProgress.coerceIn(0f, 1f)
                    }
                    .drawBackdrop(
                        backdrop = combinedLensBackdrop,
                        shape = { CircleShape },
                        effects = {
                            lens(
                                refractionHeight = 12.dp.toPx() * pressProgress,
                                refractionAmount = 16.dp.toPx() * pressProgress,
                                depthEffect = true,
                                chromaticAberration = 0.65f
                            )
                        },
                        onDrawFront = {
                            drawEdgeStroke(CircleShape, LiquidDockSpecular, pressProgress)
                        },
                        layerBlock = {
                            val vx = smoothVelocity
                            scaleX = (1f + 0.05f * pressProgress) / (1f - (vx * 0.14f).coerceIn(-0.18f, 0.18f))
                            scaleY = (1f + 0.06f * pressProgress) * (1f - (vx * 0.08f).coerceIn(-0.10f, 0.10f))
                        },
                        onDrawSurface = {
                            drawRect(Color.Black.copy(alpha = 0.04f * pressProgress))
                        }
                    )
                    .innerShadow(shape = CircleShape) {
                        InnerShadow(
                            radius = 8.dp * pressProgress,
                            color = Color.Black.copy(alpha = 0.22f),
                            alpha = pressProgress
                        )
                    }
            )
        }
    }
}
