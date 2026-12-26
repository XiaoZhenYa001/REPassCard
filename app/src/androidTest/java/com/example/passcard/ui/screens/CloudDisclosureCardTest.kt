package com.example.passcard.ui.screens

import android.animation.ValueAnimator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.passcard.ui.theme.PassCardTheme
import com.example.passcard.ui.theme.rememberThemeColors
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Isolates disclosure UI without loading preferences, cloud credentials, or a repository. */
@RunWith(AndroidJUnit4::class)
class CloudDisclosureCardTest {
    @Test
    fun interruptedCloseKeepsOneContentInstanceAndReleasesItsInputFocus() {
        assumeTrue("Animations must be enabled to exercise an interrupted exit",
            ValueAnimator.areAnimatorsEnabled())
        val state = DisclosureState(initiallyExpanded = true)

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            showDisclosure(scenario, state, InputMode.Touch)
            awaitCondition("Expanded content was not composed") {
                state.liveContents.get() == 1 && state.height.get() > 0
            }
            awaitFrames(scenario)
            val expandedHeight = state.height.get()
            scenario.onActivity { requireNotNull(state.contentFocus.get()).requestFocus() }
            awaitCondition("Test input did not receive focus") { state.contentFocused.get() }

            // Reverse on the next frame after the exit has actually reached the content.
            scenario.onActivity {
                state.reverseOnExit.set(true)
                state.expanded.value = false
            }
            awaitCondition("Closing content was never disabled") { state.disabledDuringExit.get() }
            awaitCondition("Interrupted disclosure did not return to its live content") {
                state.renderedExpanded.get() && state.contentEnabled.get() && !state.contentFocused.get()
            }
            assertEquals("Reversal must retain the existing content tree", 1, state.entries.get())
            assertEquals(1, state.liveContents.get())
            assertEquals("Two copies of the content must never coexist", 1, state.maxLiveContents.get())

            scenario.onActivity { state.expanded.value = false }
            awaitCondition("Content remained after the exit completed") { state.liveContents.get() == 0 }
            awaitFrames(scenario)
            assertFalse("A collapsed input must not keep focus", state.contentFocused.get())
            assertTrue("The collapsed card must release its content height", state.height.get() < expandedHeight)
        }
    }

    @Test
    fun keyboardDisclosureChangesHaveNoIntermediateLayoutHeights() {
        val state = DisclosureState(initiallyExpanded = false)

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            showDisclosure(scenario, state, InputMode.Keyboard)
            awaitCondition("Collapsed card was not measured") { state.height.get() > 0 }
            awaitFrames(scenario)
            val collapsedHeight = state.height.get()
            state.heights.clear()

            scenario.onActivity { state.expanded.value = true }
            awaitCondition("Keyboard expansion did not complete") {
                state.liveContents.get() == 1 && state.height.get() > collapsedHeight
            }
            awaitFrames(scenario)
            val expandedHeight = state.height.get()
            scenario.onActivity { state.expanded.value = false }
            awaitCondition("Keyboard collapse did not complete") { state.liveContents.get() == 0 }
            awaitFrames(scenario)

            assertEquals(collapsedHeight, state.height.get())
            val observed = synchronized(state.heights) { state.heights.toList() }
            assertTrue("Keyboard actions animated through intermediate heights: $observed",
                observed.all { it == collapsedHeight || it == expandedHeight })
            assertEquals(1, state.maxLiveContents.get())
        }
    }

    private fun showDisclosure(
        scenario: ActivityScenario<ComponentActivity>,
        state: DisclosureState,
        inputMode: InputMode
    ) {
        scenario.onActivity { activity ->
            activity.setContent {
                CompositionLocalProvider(LocalInputModeManager provides FixedInputModeManager(inputMode)) {
                    PassCardTheme(darkTheme = false) {
                        val colors = rememberThemeColors()
                        val view = LocalView.current
                        val expanded = state.expanded.value
                        SideEffect { state.renderedExpanded.set(expanded) }
                        Column(Modifier.fillMaxSize().padding(16.dp)) {
                            CloudDisclosureCard(
                                zh = false,
                                title = "Cloud connection",
                                summary = "Test settings",
                                icon = Icons.Outlined.CloudDone,
                                accent = colors.primary,
                                expanded = expanded,
                                onToggle = { state.expanded.value = !state.expanded.value },
                                themeColors = colors,
                                modifier = Modifier.onSizeChanged {
                                    state.height.set(it.height)
                                    state.heights.add(it.height)
                                }
                            ) { enabled ->
                                val focus = remember { FocusRequester() }
                                DisposableEffect(Unit) {
                                    state.entries.incrementAndGet()
                                    val live = state.liveContents.incrementAndGet()
                                    state.maxLiveContents.updateAndGet { maxOf(it, live) }
                                    onDispose { state.liveContents.decrementAndGet() }
                                }
                                SideEffect {
                                    state.contentFocus.set(focus)
                                    state.contentEnabled.set(enabled)
                                    if (!enabled) {
                                        state.disabledDuringExit.set(true)
                                        if (state.reverseOnExit.getAndSet(false)) {
                                            view.postOnAnimation { state.expanded.value = true }
                                        }
                                    }
                                }
                                Box(Modifier.fillMaxWidth().height(160.dp)) {
                                    OutlinedTextField(
                                        value = "Example",
                                        onValueChange = {},
                                        enabled = enabled,
                                        modifier = Modifier.fillMaxWidth().focusRequester(focus)
                                            .onFocusChanged { state.contentFocused.set(it.isFocused) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun awaitFrames(scenario: ActivityScenario<ComponentActivity>) {
        val frames = CountDownLatch(1)
        scenario.onActivity { activity ->
            activity.window.decorView.postOnAnimation {
                activity.window.decorView.postOnAnimation { frames.countDown() }
            }
        }
        assertTrue("Timed out waiting for Compose frames", frames.await(5, TimeUnit.SECONDS))
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    }

    private fun awaitCondition(message: String, condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (!condition() && System.nanoTime() < deadline) Thread.sleep(10)
        assertTrue(message, condition())
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private class FixedInputModeManager(override val inputMode: InputMode) : InputModeManager {
        override fun requestInputMode(inputMode: InputMode) = inputMode == this.inputMode
    }

    private class DisclosureState(initiallyExpanded: Boolean) {
        val expanded = mutableStateOf(initiallyExpanded)
        val renderedExpanded = AtomicBoolean(initiallyExpanded)
        val contentEnabled = AtomicBoolean(false)
        val contentFocused = AtomicBoolean(false)
        val disabledDuringExit = AtomicBoolean(false)
        val reverseOnExit = AtomicBoolean(false)
        val entries = AtomicInteger(0)
        val liveContents = AtomicInteger(0)
        val maxLiveContents = AtomicInteger(0)
        val height = AtomicInteger(0)
        val heights: MutableList<Int> = Collections.synchronizedList(mutableListOf())
        val contentFocus = AtomicReference<FocusRequester>()
    }
}
