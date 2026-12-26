package com.example.passcard.ui.components

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class TabBarSelectionTest {
    private val singleRowBounds = mapOf(
        TabItem.HOME to Rect(10f, 8f, 90f, 62f),
        TabItem.SECURITY to Rect(90f, 8f, 170f, 62f),
        TabItem.CLOUD to Rect(230f, 8f, 310f, 62f),
        TabItem.SETTINGS to Rect(310f, 8f, 390f, 62f)
    )

    @Test
    fun `capsule interpolates smoothly between adjacent tabs and across center add button`() {
        val midHomeSecurity = interpolateTabCapsuleBounds(0.5f, singleRowBounds, TabItem.HOME)
        assertNotNull(midHomeSecurity)
        assertEquals(50f, midHomeSecurity!!.left, 0.001f)
        assertEquals(130f, midHomeSecurity.right, 0.001f)

        val midSecurityCloud = interpolateTabCapsuleBounds(1.5f, singleRowBounds, TabItem.SECURITY)
        assertNotNull(midSecurityCloud)
        assertEquals(160f, midSecurityCloud!!.left, 0.001f)
        assertEquals(240f, midSecurityCloud.right, 0.001f)

        val settledSettings = interpolateTabCapsuleBounds(3f, singleRowBounds, TabItem.HOME)
        assertEquals(singleRowBounds[TabItem.SETTINGS], settledSettings)
    }

    @Test
    fun `capsule clamps overscroll positions to valid tab endpoints`() {
        assertEquals(
            singleRowBounds[TabItem.HOME],
            interpolateTabCapsuleBounds(-0.4f, singleRowBounds, TabItem.SECURITY)
        )
        assertEquals(
            singleRowBounds[TabItem.SETTINGS],
            interpolateTabCapsuleBounds(3.8f, singleRowBounds, TabItem.HOME)
        )
    }

    @Test
    fun `tab selection fraction highlights only adjacent pages during swipe`() {
        assertEquals(0.75f, tabSelectionFraction(TabItem.HOME, 0.25f), 0.001f)
        assertEquals(0.25f, tabSelectionFraction(TabItem.SECURITY, 0.25f), 0.001f)
        assertEquals(0f, tabSelectionFraction(TabItem.CLOUD, 0.25f), 0.001f)
        assertEquals(0f, tabSelectionFraction(TabItem.SETTINGS, 0.25f), 0.001f)

        assertEquals(1f, tabSelectionFraction(TabItem.HOME, -0.3f), 0.001f)
        assertEquals(1f, tabSelectionFraction(TabItem.SETTINGS, 3.5f), 0.001f)
    }
}
