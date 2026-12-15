package com.example.passcard.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.passcard.ui.theme.Radius14
import com.example.passcard.ui.theme.SearchBarHeight
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.Spacing14
import com.example.passcard.ui.theme.Spacing8
import com.example.passcard.ui.theme.appleSurface
import com.example.passcard.ui.theme.rememberThemeColors

@Composable
fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索密码...",
    clearContentDescription: String = "清空搜索",
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocusChanged: (Boolean) -> Unit = {},
    containerColor: Color = Color.Unspecified
) {
    val themeColors = rememberThemeColors()
    val focusManager = LocalFocusManager.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(Radius14)
    val resolvedContainerColor = if (containerColor == Color.Unspecified) {
        themeColors.surface
    } else {
        containerColor
    }
    val useFlatContainer = containerColor != Color.Unspecified
    val borderColor by animateColorAsState(
        targetValue = if (focused) themeColors.primary else themeColors.border.copy(alpha = 0f),
        animationSpec = tween(durationMillis = MotionDuration.Fast, easing = MotionEasing.EnterExit),
        label = "search_border"
    )
    val iconColor by animateColorAsState(
        targetValue = if (focused) themeColors.primary else themeColors.muted,
        animationSpec = tween(durationMillis = MotionDuration.Fast, easing = MotionEasing.EnterExit),
        label = "search_icon"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SearchBarHeight)
            .then(
                if (useFlatContainer) {
                    Modifier.clip(shape).background(resolvedContainerColor)
                } else {
                    Modifier.appleSurface(colors = themeColors, radius = Radius14)
                }
            )
            .border(width = if (focused) 1.dp else 0.dp, color = borderColor, shape = shape),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SearchBarHeight)
                .clip(shape)
                .background(resolvedContainerColor)
                .padding(start = Spacing14, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(Spacing8))

            val textStyle = MaterialTheme.typography.bodyMedium.copy(color = themeColors.onBackground)

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp)
                    .semantics { contentDescription = placeholder }
                    .focusRequester(focusRequester)
                    .onFocusChanged {
                        focused = it.isFocused
                        onFocusChanged(it.isFocused)
                    },
                textStyle = textStyle,
                cursorBrush = SolidColor(themeColors.primary),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = textStyle.copy(color = themeColors.muted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
            // Keep the input width stable when the first character reveals the clear action.
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                val enterDuration = if (touchInput) MotionDuration.Fast else 0
                val exitDuration = if (touchInput) MotionDuration.Fast else 0
                androidx.compose.animation.AnimatedVisibility(
                    visible = value.isNotEmpty(),
                    enter = fadeIn(tween(enterDuration, easing = MotionEasing.EnterExit)) +
                        scaleIn(initialScale = 0.8f, animationSpec = tween(enterDuration, easing = MotionEasing.EnterExit)),
                    exit = fadeOut(tween(exitDuration, easing = MotionEasing.EnterExit)) +
                        scaleOut(targetScale = 0.8f, animationSpec = tween(exitDuration, easing = MotionEasing.EnterExit))
                ) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            Icons.Outlined.Close,
                            clearContentDescription,
                            tint = themeColors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
