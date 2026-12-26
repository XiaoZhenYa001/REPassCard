package com.example.passcard.ui.components

import android.animation.ValueAnimator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp

// Both lists open the same sheet. Store the tapped bounds and a token, never the row or its data.
internal val LocalPasswordCardOrigin = staticCompositionLocalOf<PasswordCardOrigin?> { null }

internal class PasswordCardOrigin {
    private var sourceToken: Any? = null
    var bounds: Rect? = null
        private set
    var opacityProvider by mutableStateOf<(() -> Float)?>(null)

    fun rowAlpha(token: Any): Float {
        val provider = opacityProvider ?: return 1f
        return if (sourceToken === token) (1f - provider()).coerceIn(0f, 1f) else 1f
    }

    fun clearActiveMotion() {
        opacityProvider = null
    }

    fun capture(token: Any, coordinates: LayoutCoordinates?) {
        sourceToken = token
        opacityProvider = null
        bounds = coordinates?.takeIf { it.isAttached && ValueAnimator.areAnimatorsEnabled() }?.let {
            val visible = it.boundsInWindow()
            // Avoid morphing from a sliver at the edge of a scrolling list.
            visible.takeIf { rect -> !rect.isEmpty && rect.height >= it.size.height * 0.8f }
        }
    }
}

internal data class CardSheetGeometry(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val upperRadiusPx: Float,
    val lowerRadiusPx: Float
)

internal fun computeCardSheetGeometry(
    fraction: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    sheetHeight: Float,
    rootOriginInWindow: Offset,
    cardBoundsInWindow: Rect?,
    listRadiusPx: Float,
    detailRadiusPx: Float
): CardSheetGeometry {
    val f = fraction.coerceIn(0f, 1f)
    if (cardBoundsInWindow == null) {
        val restingTop = (viewportHeight - sheetHeight).coerceAtLeast(0f)
        return CardSheetGeometry(
            left = 0f,
            top = restingTop + (1f - f) * sheetHeight,
            width = viewportWidth,
            height = sheetHeight,
            upperRadiusPx = detailRadiusPx,
            lowerRadiusPx = 0f
        )
    }
    val cardLeft = cardBoundsInWindow.left - rootOriginInWindow.x
    val cardBottom = cardBoundsInWindow.bottom - rootOriginInWindow.y
    val left = lerp(cardLeft, 0f, f)
    val width = lerp(cardBoundsInWindow.width, viewportWidth, f)
    val height = lerp(cardBoundsInWindow.height, sheetHeight, f)
    // Let the top follow a downward drag before returning to higher list rows.
    val remaining = 1f - f
    val bottom = lerp(viewportHeight, cardBottom, remaining * remaining)
    val top = bottom - height
    return CardSheetGeometry(
        left = left,
        top = top,
        width = width,
        height = height,
        upperRadiusPx = lerp(listRadiusPx, detailRadiusPx, f),
        lowerRadiusPx = lerp(listRadiusPx, 0f, f)
    )
}

internal class ExpandingCardRectShape(
    private val left: Float,
    private val top: Float,
    private val right: Float,
    private val bottom: Float,
    private val upperRadiusPx: Float,
    private val lowerRadiusPx: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val clampedLeft = left.coerceIn(0f, size.width)
        val clampedTop = top.coerceIn(0f, size.height)
        val clampedRight = right.coerceIn(clampedLeft, size.width)
        val clampedBottom = bottom.coerceIn(clampedTop, size.height)
        val upper = CornerRadius(upperRadiusPx.coerceAtLeast(0f))
        val lower = CornerRadius(lowerRadiusPx.coerceAtLeast(0f))
        return Outline.Rounded(
            RoundRect(
                left = clampedLeft,
                top = clampedTop,
                right = clampedRight,
                bottom = clampedBottom,
                topLeftCornerRadius = upper,
                topRightCornerRadius = upper,
                bottomLeftCornerRadius = lower,
                bottomRightCornerRadius = lower
            )
        )
    }
}
