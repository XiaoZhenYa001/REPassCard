package com.example.passcard.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.passcard.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun EditSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalThemeColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.W700,
            letterSpacing = 0.15.sp
        ),
        color = themeColors.onBackground,
        modifier = modifier.padding(start = Spacing4, bottom = Spacing10)
    )
}

@Composable
fun EditFieldGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val themeColors = LocalThemeColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .appleSurface(colors = themeColors, radius = Radius20),
        content = content
    )
}

@Composable
fun EditGroupDivider(
    modifier: Modifier = Modifier,
    startInset: Dp = 58.dp
) {
    val themeColors = LocalThemeColors.current
    HorizontalDivider(
        modifier = modifier.padding(start = startInset, end = Spacing14),
        thickness = 0.5.dp,
        color = themeColors.border
    )
}

// The fine curves stay at the trailing edge so the service name remains legible.
private fun Modifier.identityBackground(dark: Boolean) = drawWithCache {
    val gradient = Brush.linearGradient(
        colors = if (dark) {
            listOf(Color(0xFF222D49), Color(0xFF323E64), Color(0xFF484C7C))
        } else {
            listOf(Color(0xFF28345F), Color(0xFF3D4D88), Color(0xFF57569B))
        }
    )
    val line = Stroke(width = 0.8.dp.toPx())
    val edge = Offset(size.width + 24.dp.toPx(), -18.dp.toPx())
    val lineSpacing = 7.dp.toPx()
    val outerRadius = 138.dp.toPx()
    val ink = Color(0xFFD7DEFF).copy(alpha = if (dark) 0.11f else 0.16f)
    onDrawBehind {
        drawRect(gradient)
        repeat(12) { index ->
            drawCircle(
                color = ink,
                radius = outerRadius - index * lineSpacing,
                center = edge + Offset(0f, index * lineSpacing * 0.45f),
                style = line
            )
        }
    }
}

@Composable
fun EditIdentityCard(
    name: String,
    onNameChange: (String) -> Unit,
    iconType: String,
    iconValue: String,
    enabled: Boolean,
    labelText: String,
    placeholderText: String,
    changeIconDescription: String,
    nameFocusRequester: FocusRequester,
    onAvatarClick: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    shakeTrigger: Int = 0,
    iconPopTrigger: Int = 0
) {
    val themeColors = LocalThemeColors.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    var focused by remember { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0 && touchInput) {
            val offsets = listOf(-6f, 6f, -5f, 5f, -3f, 2f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(target, tween(45))
            }
        }
    }

    val avatarScale = remember { Animatable(1f) }
    LaunchedEffect(iconPopTrigger, touchInput) {
        if (iconPopTrigger > 0 && touchInput) {
            avatarScale.snapTo(MotionScale.StrongPressed)
            avatarScale.animateTo(1f, tween(MotionDuration.Standard, easing = MotionEasing.EnterExit))
        } else {
            avatarScale.snapTo(1f)
        }
    }

    val borderColor by animateColorAsState(
        targetValue = Color.White.copy(alpha = if (focused && enabled) 0.68f else 0.14f),
        animationSpec = tween(if (touchInput) MotionDuration.Standard else 0),
        label = "identity_border"
    )
    val shape = RoundedCornerShape(Radius22)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeOffset.value }
            .softShadow(colors = themeColors, shape = shape)
            .clip(shape)
            .identityBackground(themeColors.isDark)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .pointerInput(enabled) {
                detectTapGestures {
                    if (enabled) runCatching { nameFocusRequester.requestFocus() }
                }
            }
            .padding(horizontal = Spacing20, vertical = Spacing24),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing16)
    ) {
        PressableScale(
            onClick = onAvatarClick,
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = changeIconDescription }
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = avatarScale.value
                    scaleY = avatarScale.value
                },
                contentAlignment = Alignment.BottomEnd
            ) {
                PasswordIcon(
                    label = name,
                    iconType = iconType,
                    iconValue = iconValue,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(Radius16)),
                    size = 56.dp,
                    cornerRadius = Radius16
                )
                Box(
                    modifier = Modifier
                        .offset(x = 4.dp, y = 4.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(themeColors.surface)
                        .border(1.dp, themeColors.primaryLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = themeColors.primary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing2)
        ) {
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = if (focused) 1f else 0.8f)
            )
            val titleStyle = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 23.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.W700,
                letterSpacing = (-0.5).sp,
                color = Color.White
            )
            BasicTextField(
                value = name,
                onValueChange = onNameChange,
                enabled = enabled,
                singleLine = true,
                textStyle = titleStyle,
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { onNext() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(nameFocusRequester)
                    .onFocusChanged { focused = it.isFocused }
                    .semantics { contentDescription = labelText },
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        if (name.isEmpty()) {
                            Text(
                                text = placeholderText,
                                style = titleStyle.copy(color = Color.White.copy(alpha = 0.76f)),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                }
            )
        }
    }
}

/**
 * Grouped field row with animated left-edge focus bar, icon/label accent transition,
 * optional password visibility/copy controls, remove button, and brief entry flash.
 */
@Composable
fun EditGroupedFieldRow(
    icon: ImageVector,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isPassword: Boolean = false,
    isMultiline: Boolean = false,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    inputModifier: Modifier = Modifier,
    flashTrigger: Int = 0,
    showDescription: String = "Show password",
    hideDescription: String = "Hide password",
    copyDescription: String = "Copy password",
    copiedDescription: String = "Password copied",
    copyFailureMessage: String = "Could not copy",
    removeDescription: String? = null,
    onRemove: (() -> Unit)? = null,
    labelAction: (@Composable () -> Unit)? = null,
    supportingContent: (@Composable () -> Unit)? = null
) {
    val themeColors = LocalThemeColors.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val fallbackFocusRequester = remember { FocusRequester() }
    val resolvedFocusRequester = focusRequester ?: fallbackFocusRequester
    var focused by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    if (isPassword) OnCredentialSurfacePaused { passwordVisible = false }

    var isFlashing by remember { mutableStateOf(false) }
    LaunchedEffect(flashTrigger) {
        if (flashTrigger > 0 && touchInput) {
            isFlashing = true
            delay(520)
            isFlashing = false
        }
    }

    val focusProgress by animateFloatAsState(
        targetValue = if (focused && enabled) 1f else 0f,
        animationSpec = tween(if (touchInput) MotionDuration.Standard else 0, easing = MotionEasing.EnterExit),
        label = "row_focus_bar"
    )
    val rowBackground by animateColorAsState(
        targetValue = when {
            isFlashing -> themeColors.primaryLight
            focused && enabled -> themeColors.primary.copy(alpha = if (themeColors.isDark) 0.065f else 0.035f)
            else -> Color.Transparent
        },
        animationSpec = tween(if (touchInput) MotionDuration.Standard else 0),
        label = "row_bg"
    )
    val accentColor by animateColorAsState(
        targetValue = if (focused && enabled) themeColors.primary else themeColors.onSurfaceVariant,
        animationSpec = tween(if (touchInput) MotionDuration.Fast else 0),
        label = "row_accent"
    )

    val resolvedKeyboardOptions = remember(isPassword, isMultiline, keyboardType, keyboardOptions) {
        when {
            isPassword -> keyboardOptions.copy(keyboardType = KeyboardType.Password)
            isMultiline -> keyboardOptions.copy(imeAction = ImeAction.Default)
            else -> keyboardOptions.copy(keyboardType = keyboardType)
        }
    }

    val barColor = themeColors.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (isMultiline) 88.dp else 72.dp)
            .drawBehind {
                drawRect(rowBackground)
                if (focusProgress > 0.01f) {
                    val insetY = 14.dp.toPx()
                    val fullHeight = (size.height - insetY * 2f).coerceAtLeast(12.dp.toPx())
                    val scaleY = 0.3f + 0.7f * focusProgress
                    val barHeight = fullHeight * scaleY
                    val top = (size.height - barHeight) / 2f
                    val barWidth = 3.dp.toPx()
                    drawRoundRect(
                        color = barColor.copy(alpha = focusProgress),
                        topLeft = Offset(0f, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth, barWidth)
                    )
                }
            }
            .pointerInput(enabled, resolvedFocusRequester) {
                detectTapGestures {
                    if (enabled) runCatching { resolvedFocusRequester.requestFocus() }
                }
            }
            .padding(
                start = Spacing14,
                end = if (onRemove != null || isPassword) Spacing6 else Spacing14,
                top = Spacing10,
                bottom = Spacing10
            ),
        verticalAlignment = if (isMultiline) Alignment.Top else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing12)
    ) {
        Box(
            modifier = Modifier
                .padding(top = if (isMultiline) Spacing4 else 0.dp)
                .size(32.dp)
                .clip(RoundedCornerShape(Radius10))
                .background(if (focused) themeColors.primaryLight else themeColors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing4)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                labelAction?.invoke()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = if (isMultiline) Alignment.Top else Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing2)
            ) {
                val showMonospace = isPassword && passwordVisible && value.isNotEmpty()
                val inputStyle = InputTextStyle.copy(
                    fontFamily = if (showMonospace) FontFamily.Monospace else InputTextStyle.fontFamily,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    color = themeColors.onBackground,
                    letterSpacing = when {
                        isPassword && !passwordVisible && value.isNotEmpty() -> 1.5.sp
                        showMonospace -> 0.4.sp
                        else -> 0.sp
                    }
                )

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = !isMultiline,
                    maxLines = if (isMultiline) 5 else 1,
                    textStyle = inputStyle,
                    cursorBrush = SolidColor(themeColors.primary),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = resolvedKeyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(resolvedFocusRequester)
                        .then(inputModifier)
                        .onFocusChanged { focused = it.isFocused }
                        .heightIn(min = if (isMultiline) 52.dp else 32.dp)
                        .semantics { contentDescription = label },
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Spacing2),
                            contentAlignment = if (isMultiline) Alignment.TopStart else Alignment.CenterStart
                        ) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = InputTextStyle.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 21.sp,
                                        color = themeColors.muted,
                                        letterSpacing = 0.sp
                                    ),
                                    maxLines = if (isMultiline) 3 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            inner()
                        }
                    }
                )

                if (isPassword) {
                    PressableScale(
                        onClick = { passwordVisible = !passwordVisible },
                        enabled = enabled,
                        modifier = Modifier.semantics { role = Role.Button }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(Radius10)),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = passwordVisible,
                                transitionSpec = {
                                    if (touchInput) {
                                        (fadeIn(tween(MotionDuration.Fast)) + scaleIn(initialScale = MotionScale.StrongPressed, animationSpec = tween(MotionDuration.Standard))) togetherWith
                                            fadeOut(tween(MotionDuration.Fast))
                                    } else {
                                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                    }
                                },
                                label = "pw_visibility_icon"
                            ) { visible ->
                                Icon(
                                    imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (visible) hideDescription else showDescription,
                                    tint = themeColors.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    if (value.isNotEmpty()) {
                        CopyPasswordButton(
                            text = value,
                            themeColors = themeColors,
                            contentDescription = copyDescription,
                            copiedContentDescription = copiedDescription,
                            failureMessage = copyFailureMessage,
                            enabled = enabled,
                            buttonSize = 36.dp,
                            touchSize = 40.dp,
                            filled = false
                        )
                    }
                }
            }

            supportingContent?.invoke()
        }

        if (onRemove != null) {
            PressableScale(
                onClick = onRemove,
                enabled = enabled,
                modifier = Modifier.semantics { role = Role.Button }
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(Radius10)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = removeDescription,
                        tint = themeColors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Linked login account / linked platform row inside a grouped card.
 */
@Composable
fun EditLinkedAccountRow(
    title: String,
    subtitle: String,
    iconLabel: String,
    iconType: String,
    iconValue: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    canOpen: Boolean = true,
    flashTrigger: Int = 0,
    unlinkDescription: String? = null,
    onUnlink: (() -> Unit)? = null
) {
    val themeColors = LocalThemeColors.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    var isFlashing by remember { mutableStateOf(false) }
    LaunchedEffect(flashTrigger) {
        if (flashTrigger > 0 && touchInput) {
            isFlashing = true
            delay(520)
            isFlashing = false
        }
    }
    val rowBackground by animateColorAsState(
        targetValue = if (isFlashing) {
            themeColors.primaryLight
        } else {
            Color.Transparent
        },
        animationSpec = tween(if (touchInput) MotionDuration.Standard else 0),
        label = "link_row_bg"
    )

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = Spacing14, vertical = Spacing10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing12)
        ) {
            if (iconLabel.isNotBlank() || iconValue.isNotBlank()) {
                PasswordIcon(
                    label = iconLabel,
                    iconType = iconType,
                    iconValue = iconValue,
                    size = 36.dp,
                    cornerRadius = Radius10
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(Radius10))
                        .background(themeColors.primaryLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Link,
                        contentDescription = null,
                        tint = themeColors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.W600
                    ),
                    color = themeColors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = themeColors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (canOpen) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = themeColors.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBackground)
            .padding(end = if (onUnlink != null) Spacing6 else 0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (canOpen) {
            PressableScale(
                onClick = onClick,
                enabled = enabled,
                pressScale = 0.985f,
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.Button }
            ) {
                rowContent()
            }
        } else {
            Box(modifier = Modifier.weight(1f)) {
                rowContent()
            }
        }

        if (onUnlink != null) {
            PressableScale(
                onClick = onUnlink,
                enabled = enabled,
                modifier = Modifier.semantics { role = Role.Button }
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(Radius10)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = unlinkDescription,
                        tint = themeColors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EditAddButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalThemeColors.current
    val shape = RoundedCornerShape(Radius16)
    PressableScale(
        onClick = onClick,
        enabled = enabled,
        pressScale = 0.985f,
        modifier = modifier.fillMaxWidth().semantics { role = Role.Button }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .clip(shape)
                .background(colors.primaryLight)
                .padding(horizontal = Spacing16, vertical = Spacing12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing8, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary
            )
        }
    }
}

/**
 * Clean option row for bottom sheets (Add Info, Select Login Account).
 */
@Composable
fun EditSheetOptionRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    icon: ImageVector? = null,
    selected: Boolean = false,
    trailingIcon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val themeColors = LocalThemeColors.current
    val shape = RoundedCornerShape(Radius12)
    PressableScale(
        onClick = onClick,
        pressScale = 0.985f,
        modifier = modifier
            .fillMaxWidth()
            .semantics { role = Role.Button }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .clip(shape)
                .background(if (selected) themeColors.primaryLight else Color.Transparent)
                .padding(horizontal = Spacing12, vertical = Spacing10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing12)
        ) {
            when {
                leadingContent != null -> leadingContent()
                icon != null -> {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(Radius10))
                            .background(themeColors.primaryLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = themeColors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.W600
                    ),
                    color = themeColors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = themeColors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val resolvedTrailing = when {
                selected -> Icons.Outlined.Check
                trailingIcon != null -> trailingIcon
                else -> Icons.Outlined.ChevronRight
            }
            Icon(
                imageVector = resolvedTrailing,
                contentDescription = null,
                tint = if (selected) themeColors.primary else themeColors.muted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Unified PassCard dialog card surface matching GeneratedPasswordDialog geometry and theming.
 */
@Composable
fun EditDialogCard(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalThemeColors.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Radius22),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing20),
                verticalArrangement = Arrangement.spacedBy(Spacing12)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.W700
                    ),
                    color = colors.onBackground
                )
                content()
            }
        }
    }
}

/**
 * Delete action button for existing records.
 */
@Composable
fun DeleteButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalThemeColors.current

    PressableScale(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(Radius16))
                .padding(horizontal = Spacing16, vertical = Spacing12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = null,
                tint = themeColors.error,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(Spacing8))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = themeColors.error
            )
        }
    }
}
