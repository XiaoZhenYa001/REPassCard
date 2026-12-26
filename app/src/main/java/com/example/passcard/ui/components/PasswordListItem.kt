package com.example.passcard.ui.components

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.MotionScale
import com.example.passcard.ui.theme.Radius10
import com.example.passcard.ui.theme.Radius13
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing14
import com.example.passcard.ui.theme.ThemeColors
import com.example.passcard.ui.theme.appleListRowSurface
import com.example.passcard.ui.theme.appleSurface
import com.example.passcard.ui.theme.cachedRoundedShape
import com.example.passcard.ui.theme.rememberThemeColors
import com.example.passcard.util.ClipboardHelper
import com.example.passcard.util.PasswordIconType
import com.example.passcard.util.playPassCardClick
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PasswordListItem(
    name: String,
    email: String,
    password: String,
    iconText: String,
    modifier: Modifier = Modifier,
    iconType: String = PasswordIconType.GENERATED,
    iconValue: String = "",
    copyContentDescription: String = "Copy password",
    copiedToastMessage: String = "Password copied",
    copyFailedMessage: String = "Could not copy",
    isPinned: Boolean = false,
    matchHint: String? = null,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit = {}
) {
    val view = LocalView.current
    val themeColors = rememberThemeColors()
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val interactionSource = remember { MutableInteractionSource() }
    val cardOrigin = LocalPasswordCardOrigin.current
    val cardToken = remember { Any() }
    var cardCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && touchInput) 0.982f else 1f,
        animationSpec = tween(
            durationMillis = if (!touchInput) 0 else if (pressed) MotionDuration.Press else MotionDuration.Release,
            easing = MotionEasing.EnterExit
        ),
        label = "list_item_scale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .onPlaced { cardCoordinates = it }
            .graphicsLayer {
                alpha = cardOrigin?.rowAlpha(cardToken) ?: 1f
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 72.dp)
            .appleListRowSurface(colors = themeColors, radius = Radius18)
            .then(
                if (selectionMode && selected) {
                    Modifier.border(1.5.dp, themeColors.primary, cachedRoundedShape(Radius18))
                } else {
                    Modifier
                }
            )
            .drawWithContent {
                drawContent()
                if (pressed && touchInput) {
                    drawRect(themeColors.onSurface.copy(alpha = 0.04f))
                }
            }
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            view.playPassCardClick()
                            if (!selectionMode) {
                                cardOrigin?.capture(cardToken, if (touchInput) cardCoordinates else null)
                            }
                            onClick()
                        },
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            view.playPassCardClick()
                            cardOrigin?.capture(cardToken, if (touchInput) cardCoordinates else null)
                            onClick()
                        }
                    )
                }
            )
            .padding(horizontal = Spacing14, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PasswordIcon(
            label = name.ifBlank { iconText },
            iconType = iconType,
            iconValue = iconValue,
            size = 42.dp,
            cornerRadius = Radius13
        )

        Spacer(modifier = Modifier.width(Spacing12))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                    color = themeColors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isPinned) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = null,
                        tint = themeColors.primary.copy(alpha = 0.72f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            if (email.isNotBlank()) Text(
                text = email,
                style = MaterialTheme.typography.bodySmall,
                color = themeColors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!matchHint.isNullOrBlank()) Text(
                text = matchHint,
                style = MaterialTheme.typography.labelSmall,
                color = themeColors.primary.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(Spacing12))

        if (selectionMode) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) themeColors.primary else themeColors.muted,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else {
            CopyPasswordButton(
                text = password,
                themeColors = themeColors,
                contentDescription = copyContentDescription,
                copiedContentDescription = copiedToastMessage,
                failureMessage = copyFailedMessage
            )
        }
    }
}

@Composable
internal fun CopyPasswordButton(
    text: String,
    themeColors: ThemeColors,
    contentDescription: String,
    copiedContentDescription: String,
    failureMessage: String,
    enabled: Boolean = true,
    buttonSize: Dp = 44.dp,
    touchSize: Dp = 48.dp,
    filled: Boolean = true
) {
    val context = LocalContext.current
    val canCopy = enabled && text.isNotEmpty()
    var copyCount by remember(text) { mutableIntStateOf(0) }
    val copied = copyCount != 0
    val haptic = LocalHapticFeedback.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val iconScale = remember(text) { Animatable(1f) }
    val containerColor by animateColorAsState(
        targetValue = when {
            copied -> themeColors.successContainer
            filled -> themeColors.surfaceVariant
            else -> Color.Transparent
        },
        animationSpec = tween(
            durationMillis = if (touchInput) MotionDuration.Fast else 0,
            easing = MotionEasing.EnterExit
        ),
        label = "copy_button_bg"
    )

    LaunchedEffect(text, copyCount) {
        if (copied) {
            if (touchInput) {
                iconScale.snapTo(0.85f)
                iconScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)
                )
            } else {
                iconScale.snapTo(1f)
            }
            delay(COPY_FEEDBACK_DURATION_MS)
            copyCount = 0
        }
    }

    PressableScale(
        onClick = {
            val success = try {
                ClipboardHelper.copyToClipboard(context, text, showToast = false)
                true
            } catch (_: Exception) {
                Toast.makeText(context, failureMessage, Toast.LENGTH_SHORT).show()
                false
            }
            if (success) {
                copyCount++
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        },
        enabled = canCopy,
        modifier = Modifier
            .sizeIn(minWidth = touchSize, minHeight = touchSize)
            .semantics { if (copied) stateDescription = copiedContentDescription },
        pressScale = MotionScale.Pressed
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = touchSize, minHeight = touchSize),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .clip(RoundedCornerShape(if (filled) Radius13 else Radius10))
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                    contentDescription = contentDescription,
                    tint = if (!canCopy) themeColors.muted else if (copied) themeColors.success else themeColors.onSurfaceVariant,
                    modifier = Modifier
                        .size(19.dp)
                        .graphicsLayer {
                            scaleX = iconScale.value
                            scaleY = iconScale.value
                        }
                )
            }
        }
    }
}

private const val COPY_FEEDBACK_DURATION_MS = 1_200L

@Composable
fun SimplePasswordListItem(
    name: String,
    email: String,
    iconText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconType: String = PasswordIconType.GENERATED,
    iconValue: String = ""
) {
    val themeColors = rememberThemeColors()
    val view = LocalView.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && touchInput) 0.982f else 1f,
        animationSpec = tween(
            durationMillis = if (!touchInput) 0 else if (pressed) MotionDuration.Press else MotionDuration.Release,
            easing = MotionEasing.EnterExit
        ),
        label = "simple_list_item_scale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 72.dp)
            .appleListRowSurface(colors = themeColors, radius = Radius18)
            .drawWithContent {
                drawContent()
                if (pressed && touchInput) {
                    drawRect(themeColors.onSurface.copy(alpha = 0.04f))
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { view.playPassCardClick(); onClick() }
            )
            .padding(horizontal = Spacing14, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PasswordIcon(
            label = name.ifBlank { iconText },
            iconType = iconType,
            iconValue = iconValue,
            size = 42.dp,
            cornerRadius = Radius13
        )

        Spacer(modifier = Modifier.width(Spacing12))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                color = themeColors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = email,
                style = MaterialTheme.typography.bodySmall,
                color = themeColors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = themeColors.muted,
            modifier = Modifier.size(18.dp)
        )
    }
}
