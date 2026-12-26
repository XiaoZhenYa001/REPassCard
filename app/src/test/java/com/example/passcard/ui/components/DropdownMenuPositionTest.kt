package com.example.passcard.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.passcard.ui.theme.buildThemeColors
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DropdownMenuPositionTest {
    @Test
    fun `selected dropdown row keeps accessible contrast in light and dark themes`() {
        for (isDark in listOf(false, true)) {
            val colors = buildThemeColors(isDark = isDark)
            val palette = dropdownItemPalette(isSelected = true, colors = colors)
            val rowBackground = palette.container.compositeOver(colors.surface)
            val badgeBackground = palette.badgeContainer.compositeOver(rowBackground)

            val labelContrast = contrastRatio(palette.label, rowBackground)
            val subtitleContrast = contrastRatio(palette.subtitle, rowBackground)
            val leadingContrast = contrastRatio(palette.leadingTint, badgeBackground)

            assertTrue(
                "Selected label contrast too low (dark=$isDark): $labelContrast",
                labelContrast >= 4.5f
            )
            assertTrue(
                "Selected subtitle contrast too low (dark=$isDark): $subtitleContrast",
                subtitleContrast >= 4.5f
            )
            assertTrue(
                "Selected badge contrast too low (dark=$isDark): $leadingContrast",
                leadingContrast >= 4.5f
            )
        }
    }

    private fun contrastRatio(foreground: Color, background: Color): Float {
        val fg = foreground.compositeOver(background).luminance()
        val bg = background.luminance()
        val lighter = max(fg, bg)
        val darker = min(fg, bg)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun `menu scales from setting trailing edge and vertical center`() {
        val origin = calculateDropdownMenuTransformOrigin(
            anchorOffset = IntOffset(20, 320),
            anchorSize = IntSize(1040, 168),
            popupOffset = IntOffset(516, 320),
            popupSize = IntSize(540, 504)
        )

        assertEquals(1f, origin.pivotFractionX, 0.0001f)
        assertEquals(1f / 6f, origin.pivotFractionY, 0.0001f)
    }

    @Test
    fun `menu moved above a low setting scales from nearest bottom edge`() {
        val origin = calculateDropdownMenuTransformOrigin(
            anchorOffset = IntOffset(900, 2300),
            anchorSize = IntSize(160, 168),
            popupOffset = IntOffset(516, 1872),
            popupSize = IntSize(540, 504)
        )

        assertEquals(1f, origin.pivotFractionX, 0.0001f)
        assertEquals(1f, origin.pivotFractionY, 0.0001f)
    }

    @Test
    fun `unmeasured menu has a finite origin`() {
        val origin = calculateDropdownMenuTransformOrigin(
            anchorOffset = IntOffset.Zero,
            anchorSize = IntSize.Zero,
            popupOffset = IntOffset.Zero,
            popupSize = IntSize.Zero
        )

        assertEquals(0f, origin.pivotFractionX, 0f)
        assertEquals(0f, origin.pivotFractionY, 0f)
    }

    @Test
    fun `menu top aligns with setting top instead of setting bottom`() {
        val position = calculateDropdownMenuPosition(
            anchorOffset = IntOffset(20, 320),
            anchorSize = IntSize(1040, 168),
            popupSize = IntSize(540, 504),
            windowSize = IntSize(1080, 2400),
            screenMarginPx = 24
        )

        assertEquals(IntOffset(516, 320), position)
    }

    @Test
    fun `menu stays inside right and bottom screen margins`() {
        val position = calculateDropdownMenuPosition(
            anchorOffset = IntOffset(900, 2200),
            anchorSize = IntSize(160, 168),
            popupSize = IntSize(540, 504),
            windowSize = IntSize(1080, 2400),
            screenMarginPx = 24
        )

        assertEquals(IntOffset(516, 1872), position)
    }

    @Test
    fun `oversized menu uses leading screen margin`() {
        val position = calculateDropdownMenuPosition(
            anchorOffset = IntOffset.Zero,
            anchorSize = IntSize(100, 100),
            popupSize = IntSize(1200, 2600),
            windowSize = IntSize(1080, 2400),
            screenMarginPx = 24
        )

        assertEquals(IntOffset(24, 24), position)
    }
}
