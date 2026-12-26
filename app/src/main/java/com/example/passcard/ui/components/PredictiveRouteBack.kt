package com.example.passcard.ui.components

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.dp
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/** Height reserved for the floating bottom TabBar so scrolling lists can pass underneath it. */
val LocalBottomBarInset = staticCompositionLocalOf { 0.dp }

/**
 * Adds a subtle, gesture-tracked predictive back transition to secondary routes.
 * Respects keyboard mode (immediate back) and never steals focus from nested BackHandlers.
 */
@Composable
fun PredictiveBackRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var dragDeltaPx by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = enabled) { backEvents: Flow<BackEventCompat> ->
        try {
            backEvents.collect { event ->
                swipeEdge = event.swipeEdge
                val eased = event.progress.coerceIn(0f, 1f)
                progress.snapTo(eased)
                dragDeltaPx = with(density) { (28.dp.toPx()) * eased } *
                    if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
            }
            onBack()
        } catch (_: CancellationException) {
            if (touchInput) {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(MotionDuration.Fast, easing = MotionEasing.EnterExit)
                )
            } else {
                progress.snapTo(0f)
            }
            dragDeltaPx = 0f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = if (touchInput) progress.value else 0f
                val scale = 1f - 0.055f * p
                scaleX = scale
                scaleY = scale
                translationX = if (touchInput) dragDeltaPx * p else 0f
                if (p > 0.001f) {
                    clip = true
                    shape = RoundedCornerShape((24f * p).dp)
                }
            }
    ) {
        content()
    }
}
