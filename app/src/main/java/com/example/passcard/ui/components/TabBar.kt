package com.example.passcard.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.passcard.ui.theme.*
import com.example.passcard.util.playPassCardClick

enum class TabItem { HOME, SECURITY, CLOUD, SETTINGS }

private data class TabDisplay(val label: String, val selected: ImageVector, val unselected: ImageVector)

internal fun interpolateTabCapsuleBounds(
    pagePosition: Float,
    tabBounds: Map<TabItem, Rect>,
    fallbackTab: TabItem
): Rect? {
    val entries = TabItem.entries
    if (entries.isEmpty()) return null
    val clamped = pagePosition.coerceIn(0f, entries.lastIndex.toFloat())
    val lowerIndex = floor(clamped).toInt().coerceIn(0, entries.lastIndex)
    val upperIndex = ceil(clamped).toInt().coerceIn(0, entries.lastIndex)
    val from = tabBounds[entries[lowerIndex]]
    val to = tabBounds[entries[upperIndex]]
    if (from != null && to != null) {
        val fraction = (clamped - lowerIndex).coerceIn(0f, 1f)
        return Rect(
            left = lerp(from.left, to.left, fraction),
            top = lerp(from.top, to.top, fraction),
            right = lerp(from.right, to.right, fraction),
            bottom = lerp(from.bottom, to.bottom, fraction)
        )
    }
    return from ?: to ?: tabBounds[fallbackTab]
}

internal fun tabSelectionFraction(tab: TabItem, pagePosition: Float): Float {
    val clamped = pagePosition.coerceIn(0f, TabItem.entries.lastIndex.toFloat())
    return (1f - abs(clamped - tab.ordinal)).coerceIn(0f, 1f)
}

@Composable
fun TabBar(
    selectedTab: TabItem,
    isChinese: Boolean,
    onTabSelected: (TabItem) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    pagePosition: (() -> Float)? = null
) {
    val themeColors = LocalThemeColors.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val density = LocalDensity.current
    val tabs = remember(isChinese) {
        mapOf(
            TabItem.HOME to TabDisplay(if (isChinese) "首页" else "Home", Icons.Filled.Home, Icons.Outlined.Home),
            TabItem.SECURITY to TabDisplay(if (isChinese) "安全" else "Security", Icons.Filled.Shield, Icons.Outlined.Shield),
            TabItem.CLOUD to TabDisplay(if (isChinese) "备份" else "Backup", Icons.Filled.Cloud, Icons.Outlined.Cloud),
            TabItem.SETTINGS to TabDisplay(if (isChinese) "设置" else "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
        )
    }
    val labelStyle = LocalTextStyle.current.copy(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.W600)
    val textMeasurer = rememberTextMeasurer()
    val widestTab = remember(tabs, density, labelStyle, textMeasurer) {
        tabs.values.maxOf { tab ->
            val textWidth = textMeasurer.measure(AnnotatedString(tab.label), labelStyle, softWrap = false).size.width
            maxOf(48.dp, with(density) { textWidth.toDp() } + 6.dp)
        }
    }
    val addLabel = if (isChinese) "添加密码" else "Add password"
    val addPassword = {
        view.playPassCardClick()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onAddClick()
    }
    val animateSelection = LocalInputModeManager.current.inputMode == InputMode.Touch
    val navigationDuration = if (animateSelection) MotionDuration.Navigation else 0
    val tabCoordinates = remember { mutableMapOf<TabItem, LayoutCoordinates>() }
    val tabBounds = remember { mutableStateMapOf<TabItem, Rect>() }
    var barCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var addCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var addBounds by remember { mutableStateOf<Rect?>(null) }

    fun updateBounds() {
        val bar = barCoordinates?.takeIf { it.isAttached } ?: return
        tabCoordinates.forEach { (tab, coordinates) ->
            if (coordinates.isAttached) {
                val next = bar.localBoundingBoxOf(coordinates, clipBounds = false)
                if (tabBounds[tab] != next) tabBounds[tab] = next
            }
        }
        addCoordinates?.takeIf { it.isAttached }?.let { coordinates ->
            val next = bar.localBoundingBoxOf(coordinates, clipBounds = false)
            if (addBounds != next) addBounds = next
        }
    }

    fun recordTabBounds(tab: TabItem, coordinates: LayoutCoordinates) {
        tabCoordinates[tab] = coordinates
        updateBounds()
    }

    val labelHeight = with(density) { 16.sp.toDp() }
    val barElevation = if (themeColors.isDark) 12.dp else 8.dp
    val ambientShadowColor = Color.Black.copy(alpha = if (themeColors.isDark) 0.35f else 0.06f)
    val spotShadowColor = Color.Black.copy(alpha = if (themeColors.isDark) 0.45f else 0.1f)
    val topHighlightColor = if (themeColors.isDark) Color.White.copy(alpha = 0.08f) else Color.Transparent

    BoxWithConstraints(modifier.widthIn(max = 350.dp).fillMaxWidth()) {
        val twoRows = maxWidth < widestTab * 4 + 66.dp
        val labelsBesideIcons = twoRows && (maxWidth - 66.dp) / 2 >= widestTab + 30.dp
        val barHeight = when {
            !twoRows -> maxOf(70.dp, 50.dp + labelHeight)
            labelsBesideIcons -> maxOf(56.dp, 16.dp + labelHeight) * 2
            else -> (38.dp + labelHeight) * 2
        }
        val addButton: @Composable () -> Unit = {
            Box(Modifier.onGloballyPositioned { coordinates ->
                addCoordinates = coordinates
                updateBounds()
            }) {
                IOSAddButton(addPassword, themeColors, addLabel)
            }
        }
        val tabButton: @Composable (TabItem, Modifier) -> Unit = { tab, tabModifier ->
            val display = tabs.getValue(tab)
            key(tab) {
                IOSTabButton(
                    tab = tab,
                    selected = selectedTab == tab,
                    onClick = {
                        val settledOnThisTab = pagePosition?.let {
                            abs(it() - tab.ordinal) < 0.01f
                        } ?: (selectedTab == tab)
                        if (!settledOnThisTab) {
                            view.playPassCardClick()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTabSelected(tab)
                        }
                    },
                    selectedIcon = display.selected,
                    unselectedIcon = display.unselected,
                    label = display.label,
                    labelStyle = labelStyle,
                    activeColor = themeColors.tabActive,
                    inactiveColor = themeColors.tabInactive,
                    animateSelection = animateSelection,
                    onPositioned = { recordTabBounds(tab, it) },
                    modifier = tabModifier,
                    compact = twoRows,
                    labelBesideIcon = labelsBesideIcons,
                    pagePosition = pagePosition
                )
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth()
                .height(barHeight)
                .shadow(
                    elevation = barElevation,
                    shape = RoundedCornerShape(35.dp),
                    ambientColor = ambientShadowColor,
                    spotColor = spotShadowColor
                )
                .clip(RoundedCornerShape(35.dp))
                .background(themeColors.tabBarBackground)
                .border(0.75.dp, themeColors.tabBarBorder, RoundedCornerShape(35.dp))
                .onGloballyPositioned { coordinates ->
                    barCoordinates = coordinates
                    updateBounds()
                }
                .drawBehind {
                    if (topHighlightColor.alpha > 0f) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    topHighlightColor,
                                    topHighlightColor,
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.15f, 0.5f),
                            end = Offset(size.width * 0.85f, 0.5f),
                            strokeWidth = 0.5f
                        )
                    }
                }
        ) {
            val selectedBounds = tabBounds[selectedTab]
            val centerBounds = addBounds
            // Clip only the indicator layer, keeping the add button outside selection motion.
            val indicatorClipModifier = Modifier
                .matchParentSize()
                .then(
                    if (centerBounds == null) Modifier else Modifier.drawWithCache {
                        val indicatorClip = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(Offset.Zero, size))
                            addRect(Rect(centerBounds.left, 0f, centerBounds.right, size.height))
                        }
                        onDrawWithContent { clipPath(indicatorClip) { this@onDrawWithContent.drawContent() } }
                    }
                )
            if (pagePosition != null) {
                if (tabBounds.isNotEmpty()) {
                    Box(
                        indicatorClipModifier.drawBehind {
                            val rect = interpolateTabCapsuleBounds(
                                pagePosition = pagePosition(),
                                tabBounds = tabBounds,
                                fallbackTab = selectedTab
                            ) ?: return@drawBehind
                            val radius = Radius20.toPx()
                            drawRoundRect(
                                color = themeColors.primaryLight,
                                topLeft = rect.topLeft,
                                size = rect.size,
                                cornerRadius = CornerRadius(radius, radius)
                            )
                        }
                    )
                }
            } else if (selectedBounds != null) {
                val capsuleOffset = animateOffsetAsState(
                    targetValue = selectedBounds.topLeft,
                    animationSpec = tween(navigationDuration, easing = MotionEasing.Drawer),
                    label = "navigation_capsule"
                )
                val capsuleWidth = animateDpAsState(
                    targetValue = with(density) { selectedBounds.width.toDp() },
                    animationSpec = tween(navigationDuration, easing = MotionEasing.Drawer),
                    label = "navigation_capsule_width"
                )
                val capsuleHeight = animateDpAsState(
                    targetValue = with(density) { selectedBounds.height.toDp() },
                    animationSpec = tween(navigationDuration, easing = MotionEasing.Drawer),
                    label = "navigation_capsule_height"
                )
                Box(
                    indicatorClipModifier,
                    contentAlignment = AbsoluteAlignment.TopLeft
                ) {
                    Box(
                        Modifier
                            .size(width = capsuleWidth.value, height = capsuleHeight.value)
                            .graphicsLayer {
                                translationX = capsuleOffset.value.x
                                translationY = capsuleOffset.value.y
                            }
                            .background(themeColors.primaryLight, cachedRoundedShape(Radius20))
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (twoRows) {
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        tabButton(TabItem.HOME, Modifier.weight(1f).fillMaxWidth())
                        tabButton(TabItem.SECURITY, Modifier.weight(1f).fillMaxWidth())
                    }
                    addButton()
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        tabButton(TabItem.CLOUD, Modifier.weight(1f).fillMaxWidth())
                        tabButton(TabItem.SETTINGS, Modifier.weight(1f).fillMaxWidth())
                    }
                } else {
                    tabButton(TabItem.HOME, Modifier.weight(1f))
                    tabButton(TabItem.SECURITY, Modifier.weight(1f))
                    addButton()
                    tabButton(TabItem.CLOUD, Modifier.weight(1f))
                    tabButton(TabItem.SETTINGS, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun IOSTabButton(
    tab: TabItem,
    selected: Boolean,
    onClick: () -> Unit,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    label: String,
    labelStyle: TextStyle,
    activeColor: Color,
    inactiveColor: Color,
    animateSelection: Boolean,
    onPositioned: (LayoutCoordinates) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    labelBesideIcon: Boolean = false,
    pagePosition: (() -> Float)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tint: Color
    val showFilledIcon: Boolean
    if (pagePosition != null) {
        val fraction by remember(tab, pagePosition) {
            derivedStateOf { tabSelectionFraction(tab, pagePosition()) }
        }
        tint = lerp(inactiveColor, activeColor, fraction)
        showFilledIcon = fraction >= 0.5f
    } else {
        val tintColor = animateColorAsState(
            targetValue = if (selected) activeColor else inactiveColor,
            animationSpec = tween(
                if (animateSelection) MotionDuration.Navigation else 0,
                easing = MotionEasing.Drawer
            ),
            label = "navigation_tint"
        )
        tint = tintColor.value
        showFilledIcon = selected
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = if (compact) 4.dp else 8.dp, horizontal = 2.dp)
            .onGloballyPositioned(onPositioned)
            .clip(cachedRoundedShape(Radius20))
            .semantics { this.selected = selected }
            .clickable(
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null
            ) { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val icon: @Composable () -> Unit = {
            Icon(
                imageVector = if (showFilledIcon) selectedIcon else unselectedIcon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        val title: @Composable () -> Unit = {
            Text(
                text = label,
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = tint
            )
        }
        if (labelBesideIcon) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                icon()
                title()
            }
        } else {
            icon()
            Spacer(Modifier.height(4.dp))
            title()
        }
    }
}

@Composable
private fun IOSAddButton(
    onClick: () -> Unit,
    themeColors: ThemeColors,
    contentDescription: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch

    // 按压弹性缩放
    val scale by animateFloatAsState(
        targetValue = if (isPressed && touchInput) MotionScale.Pressed else 1f,
        animationSpec = tween(
            durationMillis = if (!touchInput) 0 else if (isPressed) MotionDuration.Press else MotionDuration.Release,
            easing = MotionEasing.EnterExit
        ),
        label = "addScale"
    )

    val elevation = if (themeColors.isDark) 6.dp else 4.dp

    // 渐变色
    val gradientColors = if (themeColors.isDark) {
        listOf(
            themeColors.primary,
            themeColors.primary.copy(alpha = 0.8f)
        )
    } else {
        listOf(themeColors.primary, AddButtonGradientEnd)
    }

    Box(
        modifier = Modifier
            .size(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = CircleShape,
                ambientColor = themeColors.primary.copy(alpha = if (themeColors.isDark) 0.25f else 0.15f),
                spotColor = themeColors.primary.copy(alpha = if (themeColors.isDark) 0.35f else 0.25f)
            )
            .clip(CircleShape)
            .background(Brush.linearGradient(gradientColors))
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = contentDescription,
            tint = themeColors.onPrimary,
            modifier = Modifier.size(26.dp)
        )
    }
}
