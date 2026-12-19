package com.example.passcard.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.constrainHeight
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.Spacing8
import kotlin.math.roundToInt

/** The header, moving value and space reserved below it follow the same reversible timeline. */
@Composable
internal fun rememberDisclosureProgress(
    expanded: Boolean,
    duration: Int = MotionDuration.Emphasized
): State<Float> {
    val touch = LocalInputModeManager.current.inputMode == InputMode.Touch
    return animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(if (touch) duration else 0, easing = MotionEasing.Drawer),
        label = "inline_disclosure"
    )
}

/** For short, inline sections. The body stays at its natural size while siblings make room. */
@Composable
internal fun InlineDisclosure(
    expanded: Boolean,
    progress: State<Float> = rememberDisclosureProgress(expanded),
    content: @Composable () -> Unit
) {
    val visible = remember(progress) { derivedStateOf { progress.value > 0f } }
    if (!expanded && !visible.value) return

    val exitGuard = if (expanded) Modifier else Modifier
        .clearAndSetSemantics { }
        .pointerInput(Unit) {
            awaitEachGesture {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    Box(
        Modifier
            .graphicsLayer { clip = progress.value < 1f }
            .layout { measurable, constraints ->
                val body = measurable.measure(constraints.copy(minHeight = 0))
                val height = constraints.constrainHeight((body.height * progress.value).roundToInt())
                layout(body.width, height) { body.place(0, 0) }
            }
            .then(exitGuard)
            .graphicsLayer {
                val fraction = progress.value
                translationY = -Spacing8.toPx() * (1f - fraction)
                alpha = fraction
            }
    ) { content() }
}
