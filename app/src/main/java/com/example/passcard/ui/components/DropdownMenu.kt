package com.example.passcard.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.passcard.ui.theme.ElevationLevel
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.Radius12
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Radius8
import com.example.passcard.ui.theme.Spacing10
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.ui.theme.Spacing6
import com.example.passcard.ui.theme.Spacing8
import com.example.passcard.ui.theme.ThemeColors
import com.example.passcard.ui.theme.rememberThemeColors
import com.example.passcard.ui.theme.softShadow
import kotlin.math.max

@Immutable
data class DropdownOption(
    val label: String,
    val value: String,
    val subtitle: String? = null,
    val icon: ImageVector? = null,
    val badgeText: String? = null
)

@Composable
fun DropdownSelectMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<DropdownOption>,
    selectedValue: String,
    onOptionSelected: (DropdownOption) -> Unit,
    modifier: Modifier = Modifier,
    offset: IntOffset = IntOffset.Zero,
    itemWidth: Int = 0,
    itemHeight: Int = 0,
    paneLabel: String? = null,
    onOptionSelectedAt: ((DropdownOption, Offset) -> Unit)? = null
) {
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = expanded
    val transition = rememberTransition(visibility, label = "dropdown_visibility")
    if (!visibility.currentState && !visibility.targetState && visibility.isIdle) return

    val density = LocalDensity.current
    val themeColors = rememberThemeColors()
    val haptic = LocalHapticFeedback.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch

    val enterDuration = if (touchInput) MotionDuration.Emphasized else 0
    val exitDuration = if (touchInput) MotionDuration.Fast else 0

    val menuAlpha = transition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = if (targetState) (if (touchInput) MotionDuration.Standard + 20 else 0) else exitDuration,
                easing = MotionEasing.EnterExit
            )
        },
        label = "dropdown_alpha"
    ) { if (it) 1f else 0f }

    val menuScale = transition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = if (targetState) enterDuration else exitDuration,
                easing = if (targetState) MotionEasing.Drawer else MotionEasing.EnterExit
            )
        },
        label = "dropdown_scale"
    ) { if (it) 1f else 0.90f }

    val menuLiftProgress = transition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = if (targetState) enterDuration else exitDuration,
                easing = if (targetState) MotionEasing.Drawer else MotionEasing.EnterExit
            )
        },
        label = "dropdown_lift"
    ) { if (it) 0f else 1f }

    var menuTransformOrigin by remember { mutableStateOf(TransformOrigin(1f, 0f)) }
    var popupWindowPosition by remember { mutableStateOf(IntOffset.Zero) }

    val shadowPadding = 12.dp
    val shadowPaddingPx = with(density) { shadowPadding.roundToPx() }
    val screenMarginPx = with(density) { Spacing8.roundToPx() }
    val positionProvider = remember(offset, itemWidth, itemHeight, screenMarginPx, shadowPaddingPx) {
        DropdownPopupPositionProvider(
            anchorOffset = offset,
            anchorSize = IntSize(itemWidth, itemHeight),
            screenMarginPx = screenMarginPx,
            shadowPaddingPx = shadowPaddingPx,
            onPositionCalculated = { popupPos, cardPos, cardSize ->
                popupWindowPosition = popupPos
                menuTransformOrigin = calculateDropdownMenuTransformOrigin(
                    anchorOffset = offset,
                    anchorSize = IntSize(itemWidth, itemHeight),
                    popupOffset = cardPos,
                    popupSize = cardSize
                )
            }
        )
    }

    val shape = RoundedCornerShape(Radius18)
    val surfaceColor = if (themeColors.isDark) {
        lerp(themeColors.surface, themeColors.surfaceVariant, 0.55f)
    } else {
        themeColors.surface
    }
    val borderColor = if (themeColors.isDark) {
        themeColors.border.copy(alpha = 0.72f)
    } else {
        themeColors.border.copy(alpha = 0.85f)
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = { if (expanded) onDismissRequest() },
        properties = PopupProperties(focusable = expanded)
    ) {
        // Reserve room around the card so the floating ambient shadow is never clipped by PopupWindow.
        Box(modifier = Modifier.padding(shadowPadding)) {
            Column(
                modifier = modifier
                    .widthIn(min = 204.dp, max = 256.dp)
                    .width(IntrinsicSize.Max)
                    .graphicsLayer {
                        val liftDirection = if (menuTransformOrigin.pivotFractionY > 0.5f) 1f else -1f
                        alpha = menuAlpha.value
                        scaleX = menuScale.value
                        scaleY = menuScale.value
                        translationY = liftDirection * 6.dp.toPx() * menuLiftProgress.value
                        transformOrigin = menuTransformOrigin
                    }
                    .softShadow(colors = themeColors, shape = shape, level = ElevationLevel.Floating)
                    .clip(shape)
                    .background(surfaceColor)
                    .border(width = if (themeColors.isDark) 1.dp else 0.5.dp, color = borderColor, shape = shape)
                    .padding(Spacing6)
                    .selectableGroup()
                    .then(
                        if (!paneLabel.isNullOrBlank()) {
                            Modifier.semantics { paneTitle = paneLabel }
                        } else {
                            Modifier
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(Spacing4)
            ) {
                options.forEach { option ->
                    val isSelected = option.value == selectedValue
                    DropdownMenuItemRow(
                        option = option,
                        isSelected = isSelected,
                        enabled = expanded,
                        touchInput = touchInput,
                        onClick = { centerInPopup ->
                            if (!isSelected && touchInput) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (onOptionSelectedAt != null) {
                                onOptionSelectedAt(
                                    option,
                                    Offset(popupWindowPosition.x.toFloat(), popupWindowPosition.y.toFloat()) + centerInPopup
                                )
                            } else {
                                onOptionSelected(option)
                            }
                            onDismissRequest()
                        },
                        colors = themeColors
                    )
                }
            }
        }
    }
}

private class DropdownPopupPositionProvider(
    private val anchorOffset: IntOffset,
    private val anchorSize: IntSize,
    private val screenMarginPx: Int,
    private val shadowPaddingPx: Int,
    private val onPositionCalculated: (popupPosition: IntOffset, cardPosition: IntOffset, cardSize: IntSize) -> Unit
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val cardSize = IntSize(
            width = (popupContentSize.width - shadowPaddingPx * 2).coerceAtLeast(1),
            height = (popupContentSize.height - shadowPaddingPx * 2).coerceAtLeast(1)
        )
        val cardPosition = calculateDropdownMenuPosition(
            anchorOffset = anchorOffset,
            anchorSize = anchorSize,
            popupSize = cardSize,
            windowSize = windowSize,
            screenMarginPx = screenMarginPx
        )
        val popupPosition = IntOffset(
            x = cardPosition.x - shadowPaddingPx,
            y = cardPosition.y - shadowPaddingPx
        )
        onPositionCalculated(popupPosition, cardPosition, cardSize)
        return popupPosition
    }
}

internal fun calculateDropdownMenuTransformOrigin(
    anchorOffset: IntOffset,
    anchorSize: IntSize,
    popupOffset: IntOffset,
    popupSize: IntSize
): TransformOrigin = TransformOrigin(
    pivotFractionX = ((anchorOffset.x + anchorSize.width - popupOffset.x).toFloat() / popupSize.width.coerceAtLeast(1)).coerceIn(0f, 1f),
    pivotFractionY = ((anchorOffset.y + anchorSize.height / 2f - popupOffset.y) / popupSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
)

internal fun calculateDropdownMenuPosition(
    anchorOffset: IntOffset,
    anchorSize: IntSize,
    popupSize: IntSize,
    windowSize: IntSize,
    screenMarginPx: Int
): IntOffset {
    val maxX = max(screenMarginPx, windowSize.width - popupSize.width - screenMarginPx)
    val maxY = max(screenMarginPx, windowSize.height - popupSize.height - screenMarginPx)

    return IntOffset(
        x = (anchorOffset.x + anchorSize.width - popupSize.width)
            .coerceIn(screenMarginPx, maxX),
        // Context menus feel attached to their setting when their top edges align.
        // This also removes the old extra full-row vertical offset.
        y = anchorOffset.y.coerceIn(screenMarginPx, maxY)
    )
}

@Immutable
internal data class DropdownItemPalette(
    val container: Color,
    val border: Color,
    val badgeContainer: Color,
    val leadingTint: Color,
    val label: Color,
    val subtitle: Color
)

internal fun dropdownItemPalette(
    isSelected: Boolean,
    colors: ThemeColors
): DropdownItemPalette {
    if (!isSelected) {
        return DropdownItemPalette(
            container = Color.Transparent,
            border = Color.Transparent,
            badgeContainer = colors.surfaceVariant.copy(alpha = if (colors.isDark) 0.65f else 0.78f),
            leadingTint = colors.onSurfaceVariant,
            label = colors.onBackground,
            subtitle = colors.onSurfaceVariant
        )
    }
    return DropdownItemPalette(
        container = colors.primary.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
        border = colors.primary.copy(alpha = if (colors.isDark) 0.30f else 0.22f),
        badgeContainer = if (colors.isDark) {
            colors.surface.copy(alpha = 0.72f)
        } else {
            colors.surface
        },
        leadingTint = colors.primary,
        label = colors.primary,
        subtitle = colors.onSurfaceVariant
    )
}

@Composable
internal fun DropdownMenuItemRow(
    option: DropdownOption,
    isSelected: Boolean,
    enabled: Boolean,
    touchInput: Boolean,
    onClick: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    colors: ThemeColors = rememberThemeColors(),
    labelModifier: Modifier = Modifier,
    reportWindowCenter: Boolean = false
) {
    var itemCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val animDuration = if (touchInput) MotionDuration.Fast else 0
    val palette = dropdownItemPalette(isSelected = isSelected, colors = colors)
    val itemBg by animateColorAsState(
        targetValue = palette.container,
        animationSpec = tween(animDuration, easing = MotionEasing.EnterExit),
        label = "dropdown_item_bg"
    )
    val itemBorder by animateColorAsState(
        targetValue = palette.border,
        animationSpec = tween(animDuration, easing = MotionEasing.EnterExit),
        label = "dropdown_item_border"
    )
    val badgeBg by animateColorAsState(
        targetValue = palette.badgeContainer,
        animationSpec = tween(animDuration, easing = MotionEasing.EnterExit),
        label = "dropdown_badge_bg"
    )
    val leadingTint by animateColorAsState(
        targetValue = palette.leadingTint,
        animationSpec = tween(animDuration, easing = MotionEasing.EnterExit),
        label = "dropdown_leading_tint"
    )
    val labelColor by animateColorAsState(
        targetValue = palette.label,
        animationSpec = tween(animDuration, easing = MotionEasing.EnterExit),
        label = "dropdown_label_color"
    )
    val rowShape = RoundedCornerShape(Radius12)

    PressableScale(
        onClick = {
            val coordinates = itemCoordinates
            val center = if (coordinates?.isAttached == true) {
                val localCenter = Offset(coordinates.size.width / 2f, coordinates.size.height / 2f)
                if (reportWindowCenter) coordinates.localToWindow(localCenter) else coordinates.localToRoot(localCenter)
            } else {
                Offset.Zero
            }
            onClick(center)
        },
        enabled = enabled,
        pressScale = 0.98f,
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordinates ->
                itemCoordinates = coordinates
            }
            .semantics(mergeDescendants = true) {
                role = Role.RadioButton
                selected = isSelected
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(rowShape)
                .drawBehind { drawRect(itemBg) }
                .border(width = 0.75.dp, color = itemBorder, shape = rowShape)
                .padding(horizontal = Spacing12, vertical = Spacing10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing10)
        ) {
            when {
                option.icon != null -> {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(Radius8))
                            .drawBehind { drawRect(badgeBg) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            tint = leadingTint,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                !option.badgeText.isNullOrBlank() -> {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(Radius8))
                            .drawBehind { drawRect(badgeBg) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.W700
                            ),
                            color = leadingTint,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = option.label,
                    modifier = labelModifier,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        fontWeight = if (isSelected) FontWeight.W600 else FontWeight.W500
                    ),
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!option.subtitle.isNullOrBlank()) {
                    Text(
                        text = option.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.W400
                        ),
                        color = palette.subtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier.size(20.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = isSelected,
                    enter = fadeIn(tween(animDuration, easing = MotionEasing.EnterExit)) +
                        scaleIn(initialScale = 0.7f, animationSpec = tween(animDuration, easing = MotionEasing.EnterExit)),
                    exit = fadeOut(tween(animDuration, easing = MotionEasing.EnterExit)) +
                        scaleOut(targetScale = 0.7f, animationSpec = tween(animDuration, easing = MotionEasing.EnterExit))
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
