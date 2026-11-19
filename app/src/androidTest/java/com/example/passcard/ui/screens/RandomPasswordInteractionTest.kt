package com.example.passcard.ui.screens

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.passcard.ui.theme.PassCardTheme
import com.example.passcard.util.PasswordCharacterGroup
import com.example.passcard.util.PreferencesManager
import com.example.passcard.util.RandomPasswordSpec
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises the real screen through Android accessibility, without Compose test dependencies. */
@RunWith(AndroidJUnit4::class)
class RandomPasswordInteractionTest {
    @Test
    fun unselectingAndSelectingAEmitOneTouchHapticForEachAcceptedChange() {
        val feedback = RecordingHapticFeedback()
        withScreen(preferencesManager = null, feedback = feedback) { scenario ->
            expandUppercase()
            awaitFrames(scenario)
            bringCharacterAIntoView()
            waitFor("A starts selected") { withCharacterA { it.isCheckable && it.isChecked } }

            clickCharacterA()
            waitFor("Removing A updates its checkbox") { withCharacterA { !it.isChecked } }
            assertEquals(listOf(HapticFeedbackType.TextHandleMove), feedback.events.toList())

            clickCharacterA()
            waitFor("Adding A updates its checkbox") { withCharacterA { it.isChecked } }
            awaitFrames(scenario)
            assertEquals(
                listOf(HapticFeedbackType.TextHandleMove, HapticFeedbackType.TextHandleMove),
                feedback.events.toList()
            )
        }
    }

    @Test
    fun removingTheOnlyAvailableCharacterKeepsSelectionAndDoesNotEmitHaptic() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val testFile = "random_password_interaction_${UUID.randomUUID()}"
        val isolatedContext = object : ContextWrapper(context) {
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
                context.getSharedPreferences(testFile, mode)
        }
        try {
            val preferences = PreferencesManager(isolatedContext)
            val onlyA = RandomPasswordSpec()
                .withSelectedCharacters(PasswordCharacterGroup.Uppercase, "A")
                .withSelectedCharacters(PasswordCharacterGroup.Lowercase, "")
                .withSelectedCharacters(PasswordCharacterGroup.Numbers, "")
                .withSelectedCharacters(PasswordCharacterGroup.Symbols, "")
                .normalized()
            preferences.randomPasswordSpec = onlyA
            val feedback = RecordingHapticFeedback()

            withScreen(preferences, feedback) { scenario ->
                expandUppercase()
                awaitFrames(scenario)
                bringCharacterAIntoView()
                waitFor("The only available A starts selected") {
                    withCharacterA { it.isCheckable && it.isChecked }
                }

                clickCharacterA()
                // ACTION_CLICK is dispatched on the main thread; let both it and the next
                // layout/draw complete before asserting that rejection produced no feedback.
                InstrumentationRegistry.getInstrumentation().waitForIdleSync()
                awaitFrames(scenario)
                assertTrue("A must remain checked after its removal is rejected",
                    withCharacterA { it.isCheckable && it.isChecked })
                assertEquals(onlyA, preferences.randomPasswordSpec)
                assertTrue("Rejected changes must not vibrate", feedback.events.isEmpty())
            }
        } finally {
            // This file belongs only to this test; production vault preferences are untouched.
            context.deleteSharedPreferences(testFile)
        }
    }

    private fun withScreen(
        preferencesManager: PreferencesManager?,
        feedback: RecordingHapticFeedback,
        block: (ActivityScenario<ComponentActivity>) -> Unit
    ) {
        val touchMode = FixedTouchInputModeManager()
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    CompositionLocalProvider(
                        LocalHapticFeedback provides feedback,
                        LocalInputModeManager provides touchMode
                    ) {
                        PassCardTheme(darkTheme = false) {
                            RandomPasswordSettingsScreen(
                                preferencesManager = preferencesManager,
                                currentLanguage = AppLanguage.ENGLISH,
                                onBack = {}
                            )
                        }
                    }
                }
            }
            awaitFrames(scenario)
            block(scenario)
        }
    }

    private fun expandUppercase() {
        clickVisibleNode("Uppercase group") { node ->
            node.text?.toString() == "Uppercase"
        }
    }

    private fun clickCharacterA() {
        clickVisibleNode("Uppercase A", ::isCharacterALabel)
    }

    private fun bringCharacterAIntoView() = bringVisibleNode("Uppercase A", ::isCharacterALabel)

    private fun isCharacterALabel(node: AccessibilityNodeInfo): Boolean =
        node.contentDescription?.contains("Uppercase A") == true || node.text?.toString() == "A"

    private fun withCharacterA(block: (AccessibilityNodeInfo) -> Boolean): Boolean =
        withNode(::isCharacterALabel) { label ->
            withClickableAncestor(label) { owner ->
                // The checkbox role/state can be a sibling of the text inside the same key.
                val checkbox = findNode(owner) { it.isCheckable }
                checkbox?.let {
                    try { block(it) } finally { it.recycle() }
                } ?: false
            }
        }

    private fun clickVisibleNode(
        description: String,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ) {
        bringVisibleNode(description, predicate)
        assertTrue("$description must accept its accessibility click",
            withNode(predicate) { node ->
                withClickableAncestor(node) { it.performAction(AccessibilityNodeInfo.ACTION_CLICK) }
            })
    }

    private fun bringVisibleNode(
        description: String,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ) {
        var scrollForward = true
        waitFor("$description must be reachable") {
            var showRequested = false
            val visible = withNode(predicate) { node ->
                val bounds = Rect()
                node.getBoundsInScreen(bounds)
                if (node.isVisibleToUser && !bounds.isEmpty) {
                    true
                } else {
                    showRequested = withClickableAncestor(node) {
                        it.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.id)
                    }
                    false
                }
            }
            if (!visible && !showRequested) {
                val moved = withNode({ it.isScrollable }) {
                    it.performAction(if (scrollForward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                        else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
                }
                if (moved) SystemClock.sleep(120) else scrollForward = !scrollForward
            }
            visible
        }
    }

    private fun withClickableAncestor(
        node: AccessibilityNodeInfo,
        block: (AccessibilityNodeInfo) -> Boolean
    ): Boolean {
        // Compose 1.6 can expose PressableScale's label/checkbox as a semantic child of
        // its clickable container. Match that child for state, then act on its owner.
        var candidate: AccessibilityNodeInfo? = AccessibilityNodeInfo.obtain(node)
        while (true) {
            val current = candidate ?: return false
            if (current.isClickable && current.isEnabled) {
                return try { block(current) } finally { current.recycle() }
            }
            candidate = try { current.parent } finally { current.recycle() }
        }
    }

    private fun withNode(
        predicate: (AccessibilityNodeInfo) -> Boolean,
        block: (AccessibilityNodeInfo) -> Boolean
    ): Boolean {
        val root = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow
            ?: return false
        val match = try { findNode(root, predicate) } finally { root.recycle() }
        return match?.let { node ->
            try { block(node) } finally { node.recycle() }
        } ?: false
    }

    private fun findNode(
        node: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        if (predicate(node)) return AccessibilityNodeInfo.obtain(node)
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            val match = try { findNode(child, predicate) } finally { child.recycle() }
            if (match != null) return match
        }
        return null
    }

    private fun waitFor(message: String, condition: () -> Boolean) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (SystemClock.uptimeMillis() < deadline) {
            instrumentation.waitForIdleSync()
            if (condition()) return
            SystemClock.sleep(50)
        }
        assertTrue("$message\n${accessibilitySummary()}", condition())
    }

    private fun accessibilitySummary(): String {
        val root = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow
            ?: return "No active accessibility window"
        return try {
            buildString {
                fun visit(node: AccessibilityNodeInfo) {
                    if (node.isScrollable || node.isCheckable || isCharacterALabel(node) ||
                        node.text?.toString() == "Uppercase"
                    ) {
                        val bounds = Rect()
                        node.getBoundsInScreen(bounds)
                        appendLine("class=${node.className}, text=${node.text}, description=${node.contentDescription}, " +
                            "clickable=${node.isClickable}, checkable=${node.isCheckable}, checked=${node.isChecked}, " +
                            "visible=${node.isVisibleToUser}, bounds=$bounds")
                    }
                    for (index in 0 until node.childCount) {
                        val child = node.getChild(index) ?: continue
                        try { visit(child) } finally { child.recycle() }
                    }
                }
                visit(root)
            }
        } finally { root.recycle() }
    }

    private fun awaitFrames(scenario: ActivityScenario<ComponentActivity>) {
        val frames = CountDownLatch(1)
        scenario.onActivity { activity ->
            activity.window.decorView.postOnAnimation {
                activity.window.decorView.postOnAnimation { frames.countDown() }
            }
        }
        assertTrue("Timed out waiting for Compose layout/draw", frames.await(5, TimeUnit.SECONDS))
    }

    private class RecordingHapticFeedback : HapticFeedback {
        val events = CopyOnWriteArrayList<HapticFeedbackType>()

        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            events.add(hapticFeedbackType)
        }
    }

    private class FixedTouchInputModeManager : InputModeManager {
        override val inputMode: InputMode = InputMode.Touch

        @OptIn(ExperimentalComposeUiApi::class)
        override fun requestInputMode(inputMode: InputMode): Boolean = inputMode == InputMode.Touch
    }
}
