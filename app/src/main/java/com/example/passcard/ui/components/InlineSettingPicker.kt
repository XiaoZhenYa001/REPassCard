package com.example.passcard.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.passcard.ui.theme.LocalThemeColors
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.ui.theme.Spacing8
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun InlineSettingPicker(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    valueLabel: String,
    selectedValue: String,
    options: List<DropdownOption>,
    expanded: Boolean,
    isZh: Boolean,
    onToggle: () -> Unit,
    onSelected: (DropdownOption) -> Unit = {},
    onSelectedAt: ((DropdownOption, Offset) -> Unit)? = null
) {
    val themeColors = LocalThemeColors.current
    val progress = rememberDisclosureProgress(expanded)
    val touch = LocalInputModeManager.current.inputMode == InputMode.Touch
    val haptic = LocalHapticFeedback.current
    val headerFocus = remember { FocusRequester() }
    val pickerBounds = remember { BringIntoViewRequester() }
    var source by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val targets = remember { mutableStateMapOf<String, LayoutCoordinates>() }
    val matchingLabel = options.any { it.value == selectedValue && it.label == valueLabel }
    LaunchedEffect(expanded) {
        if (expanded) {
            // Wait for the real font-dependent height. Closing cancels a pending scroll.
            snapshotFlow { progress.value }.first { it >= 1f }
            pickerBounds.bringIntoView()
        }
    }

    // Move only the painted label. Hit targets and the list layout stay in their own rows.
    val valueMotion = Modifier
        .onGloballyPositioned { source = it }
        .then(if (expanded) Modifier.clearAndSetSemantics { } else Modifier)
        .then(if (matchingLabel) Modifier else Modifier.graphicsLayer { alpha = 1f - progress.value })
        .drawWithContent {
            val fraction = progress.value
            if (fraction == 1f) return@drawWithContent
            val from = source
            val to = targets[selectedValue]
            if (!matchingLabel || fraction == 0f || from?.isAttached != true || to?.isAttached != true) {
                drawContent()
            } else {
                val offset = from.localPositionOf(to, Offset.Zero) * fraction
                translate(offset.x, offset.y) { this@drawWithContent.drawContent() }
            }
        }

    Column(Modifier.bringIntoViewRequester(pickerBounds)) {
        SettingItem(
            icon = icon,
            label = label,
            iconColor = iconColor,
            trailingText = valueLabel,
            trailingTextModifier = valueMotion,
            trailingIcon = Icons.Outlined.KeyboardArrowDown,
            trailingExpanded = expanded,
            disclosureProgress = progress,
            grouped = true,
            onClick = onToggle,
            modifier = Modifier.zIndex(1f).focusRequester(headerFocus).semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = if (expanded) {
                    if (isZh) "已展开" else "Expanded"
                } else {
                    if (isZh) "已收起" else "Collapsed"
                }
            }
        )
        InlineDisclosure(expanded, progress) {
            DisposableEffect(Unit) { onDispose { targets.clear() } }
            Column(
                modifier = Modifier.selectableGroup().padding(start = Spacing12, end = Spacing12, bottom = Spacing8),
                verticalArrangement = Arrangement.spacedBy(Spacing4)
            ) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = Spacing4, vertical = Spacing4),
                    thickness = 0.5.dp,
                    color = themeColors.border
                )
                options.forEach { option ->
                    val selected = option.value == selectedValue
                    DropdownMenuItemRow(
                        option = option,
                        isSelected = selected,
                        enabled = expanded,
                        touchInput = touch,
                        reportWindowCenter = onSelectedAt != null,
                        labelModifier = Modifier
                            .onGloballyPositioned { targets[option.value] = it }
                            .drawWithContent {
                                if (!selected || !matchingLabel || progress.value == 1f) drawContent()
                            },
                        onClick = { origin ->
                            if (!touch) headerFocus.requestFocus()
                            if (!selected) {
                                if (touch) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (onSelectedAt != null) {
                                    onSelectedAt(option, origin)
                                } else {
                                    onSelected(option)
                                }
                            } else {
                                onToggle()
                            }
                        }
                    )
                }
            }
        }
    }
}
