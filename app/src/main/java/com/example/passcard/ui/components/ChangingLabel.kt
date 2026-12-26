package com.example.passcard.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing

/** Only for public labels and counts. Never retain a previous password or editable value. */
@Composable
internal fun ChangingLabel(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    if (LocalInputModeManager.current.inputMode != InputMode.Touch) {
        Text(text, modifier, color = color, style = style, maxLines = maxLines, overflow = overflow)
        return
    }
    AnimatedContent(
        targetState = text,
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
        transitionSpec = {
            val enter = slideInVertically(tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)) { it / 4 } +
                fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EnterExit))
            val exit = slideOutVertically(tween(MotionDuration.Fast, easing = MotionEasing.EnterExit)) { -it / 4 } +
                fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.EnterExit))
            (enter togetherWith exit).using(SizeTransform { _, _ ->
                tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)
            })
        },
        label = "label_change"
    ) { value ->
        Text(
            text = value,
            modifier = if (value == text) Modifier else Modifier.clearAndSetSemantics { },
            color = color,
            style = style,
            maxLines = maxLines,
            overflow = overflow
        )
    }
}
