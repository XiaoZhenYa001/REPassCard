package com.example.passcard.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val ShapeRadius10 = RoundedCornerShape(10.dp)
private val ShapeRadius12 = RoundedCornerShape(12.dp)
private val ShapeRadius13 = RoundedCornerShape(13.dp)
private val ShapeRadius14 = RoundedCornerShape(14.dp)
private val ShapeRadius16 = RoundedCornerShape(16.dp)
private val ShapeRadius18 = RoundedCornerShape(18.dp)
private val ShapeRadius20 = RoundedCornerShape(20.dp)
private val ShapeRadius24 = RoundedCornerShape(24.dp)

private fun cachedRoundedShape(radius: Dp): RoundedCornerShape = when (radius) {
    Radius10 -> ShapeRadius10
    Radius12 -> ShapeRadius12
    Radius13 -> ShapeRadius13
    Radius14 -> ShapeRadius14
    Radius16 -> ShapeRadius16
    Radius18 -> ShapeRadius18
    Radius20 -> ShapeRadius20
    Radius24 -> ShapeRadius24
    else -> RoundedCornerShape(radius)
}

enum class ElevationLevel {
    Flat,
    Card,
    Elevated,
    Floating
}

fun Modifier.softShadow(
    colors: ThemeColors,
    shape: Shape,
    level: ElevationLevel = ElevationLevel.Card
): Modifier {
    val elevation = when (level) {
        ElevationLevel.Flat -> 0.dp
        ElevationLevel.Card -> if (colors.isDark) 2.dp else 4.dp
        ElevationLevel.Elevated -> if (colors.isDark) 6.dp else 8.dp
        ElevationLevel.Floating -> if (colors.isDark) 10.dp else 12.dp
    }
    val spot = if (colors.isDark) Color.Black.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.08f)
    val ambient = if (colors.isDark) Color.Black.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.04f)

    return shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = ambient,
        spotColor = spot
    )
}

fun Modifier.appleSurface(
    colors: ThemeColors,
    radius: Dp = Radius18,
    level: ElevationLevel = ElevationLevel.Card
): Modifier {
    val shape = cachedRoundedShape(radius)
    val base = softShadow(colors = colors, shape = shape, level = level)
        .clip(shape)
        .background(colors.surface)
    return if (colors.isDark) {
        base.border(0.5.dp, colors.border.copy(alpha = 0.45f), shape)
    } else {
        base
    }
}
