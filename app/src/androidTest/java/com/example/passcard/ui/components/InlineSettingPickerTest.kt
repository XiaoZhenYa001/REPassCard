package com.example.passcard.ui.components

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.passcard.ui.theme.IconBgPurple
import com.example.passcard.ui.theme.PassCardTheme
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises the picker in isolation, without loading a vault or changing preferences. */
@RunWith(AndroidJUnit4::class)
class InlineSettingPickerTest {
    @Test
    fun selectionAndReversalAtLargeFontKeepOneHeaderAndOneCallbackPerChange() {
        val options = listOf(DropdownOption("中文", "zh"), DropdownOption("English", "en"))
        val selected = mutableStateOf(options.first())
        val expanded = mutableStateOf(false)
        val changes = AtomicInteger()
        val bounds = AtomicReference(Rect.Zero)
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    val density = LocalDensity.current.density
                    CompositionLocalProvider(LocalDensity provides Density(density, 1.5f)) {
                        PassCardTheme(darkTheme = true) {
                            Box(Modifier.width(280.dp).onGloballyPositioned { bounds.set(it.boundsInWindow()) }) {
                                InlineSettingPicker(
                                    icon = Icons.Outlined.Language,
                                    iconColor = IconBgPurple,
                                    label = "Language",
                                    valueLabel = selected.value.label,
                                    selectedValue = selected.value.value,
                                    options = options,
                                    expanded = expanded.value,
                                    isZh = false,
                                    onToggle = { expanded.value = !expanded.value },
                                    onSelected = {
                                        changes.incrementAndGet()
                                        selected.value = it
                                        expanded.value = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
            await("Header was not laid out") { bounds.get().height > 0 }
            val header = bounds.get()
            fun tap(y: Float) {
                scenario.onActivity { activity ->
                    val now = SystemClock.uptimeMillis()
                    for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                        val event = MotionEvent.obtain(now, now, action, header.center.x, y, 0)
                        event.source = InputDevice.SOURCE_TOUCHSCREEN
                        try {
                            activity.dispatchTouchEvent(event)
                        } finally {
                            event.recycle()
                        }
                    }
                }
            }
            tap(header.center.y)
            await("Picker did not open") { bounds.get().height > header.height }
            scenario.onActivity { activity ->
                expanded.value = false
                activity.window.decorView.postOnAnimation { expanded.value = true }
            }
            await("Picker did not reopen") { expanded.value && bounds.get().height > header.height }
            fun settledBounds(): Rect {
                var last = bounds.get()
                var stableSince = SystemClock.uptimeMillis()
                await("Picker height did not settle") {
                    val current = bounds.get()
                    if (current != last) {
                        stableSince = SystemClock.uptimeMillis()
                        last = current
                    }
                    SystemClock.uptimeMillis() - stableSince > 300
                }
                return last
            }
            assertEquals(0, changes.get())
            val firstList = settledBounds()
            tap(header.bottom + (firstList.bottom - header.bottom) * 0.75f)
            await("English was not selected") { selected.value == options.last() && !expanded.value }
            val englishHeader = settledBounds()
            assertTrue("Options remained visible after selection", englishHeader.height < firstList.height)
            assertEquals(1, changes.get())
            // Large-font labels can wrap differently. Locate each option from its own layout.
            tap(englishHeader.center.y)
            await("Reopening did not reveal the options") { expanded.value && bounds.get().height > englishHeader.height }
            val secondList = settledBounds()
            tap(englishHeader.bottom + (secondList.bottom - englishHeader.bottom) * 0.25f)
            await("Chinese was not selected") { selected.value == options.first() && !expanded.value }
            assertEquals("Original header did not recover its size", header, settledBounds())
            assertEquals(2, changes.get())
        }
    }

    private fun await(message: String, condition: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + 6000
        while (!condition() && SystemClock.uptimeMillis() < end) SystemClock.sleep(16)
        assertTrue(message, condition())
    }
}
