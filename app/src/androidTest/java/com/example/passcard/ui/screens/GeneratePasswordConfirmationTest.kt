package com.example.passcard.ui.screens

import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.passcard.ui.theme.PassCardTheme
import com.example.passcard.util.RandomPasswordSpec
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Real form interactions with synthetic data and no repository or vault. */
@RunWith(AndroidJUnit4::class)
class GeneratePasswordConfirmationTest {
    private val generated = "AAAA"
    private val spec = RandomPasswordSpec(length = 4, uppercaseCharacters = "A",
        includeLowercase = false, includeNumbers = false, includeSymbols = false)
    private val original = "synthetic-original"
    private val existing = PasswordItem(id = "test", name = "Example", username = "", password = original)

    @Test fun emptyNewPasswordIsFilledOnlyWhenCandidateIsUsed() {
        withScreen(null) { saved, _ ->
            click("Generate Password")
            waitFor { hasText("Password preview") && hasText(generated) }
            click("Generate another")
            waitFor { hasText("Password preview") && hasText(generated) }
            assertEquals(null, saved.get())
            click("Use this password")
            waitFor { !hasText("Password preview") }
            saveAndAssert(saved, generated)
        }
    }

    @Test fun editingCancelAndBackPreserveOriginalPassword() {
        withScreen(existing) { saved, _ ->
            click("Generate Password")
            waitFor { hasText("Password preview") }
            click("Cancel")
            waitFor { !hasText("Password preview") }
            click("Generate Password")
            waitFor { hasText("Password preview") }
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            waitFor { !hasText("Password preview") }
            saveAndAssert(saved, original)
        }
    }

    @Test fun editingUsesTheCandidateOnlyAfterConfirming() {
        withScreen(existing) { saved, _ ->
            click("Generate Password")
            waitFor { hasText("Password preview") }
            assertEquals(null, saved.get())
            click("Use this password")
            waitFor { !hasText("Password preview") }
            saveAndAssert(saved, generated)
        }
    }

    @Test fun newManuallyEnteredPasswordIsProtected() {
        withScreen(null) { saved, _ ->
            waitFor { withNode({ it.isPassword && it.isEditable }) { node ->
                val args = Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, original)
                }
                node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            } }
            click("Generate Password")
            waitFor { hasText("Password preview") }
            click("Cancel")
            waitFor { !hasText("Password preview") }
            saveAndAssert(saved, original)
        }
    }

    @Test fun leavingTheForegroundMasksPasswordWithoutDiscardingTheDraft() {
        withScreen(existing) { saved, scenario ->
            click("Show password")
            waitFor { withNode({ it.contentDescription?.toString() == "Hide password" }) { true } }
            scenario.moveToState(Lifecycle.State.CREATED)
            scenario.moveToState(Lifecycle.State.RESUMED)
            waitFor { withNode({ it.contentDescription?.toString() == "Show password" }) { true } }
            saveAndAssert(saved, original)
        }
    }

    private fun withScreen(
        item: PasswordItem?,
        block: (AtomicReference<PasswordItem?>, ActivityScenario<ComponentActivity>) -> Unit
    ) {
        val saved = AtomicReference<PasswordItem?>()
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    PassCardTheme(darkTheme = false) {
                        EditScreen(onBack = {}, onSave = { saved.set(it) }, onDelete = {},
                            password = item, currentLanguage = AppLanguage.ENGLISH, randomPasswordSpec = spec)
                    }
                }
            }
            waitFor { hasText("Save") }
            block(saved, scenario)
        }
    }

    private fun saveAndAssert(saved: AtomicReference<PasswordItem?>, expected: String) {
        click("Save")
        waitFor { saved.get() != null }
        assertEquals(expected, saved.get()?.password)
    }

    private fun click(text: String) {
        waitFor {
            var clicked = false
            val found = withNode({ it.text?.toString() == text || it.contentDescription?.toString() == text }) { node ->
                if (!node.isVisibleToUser) {
                    node.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.id)
                    false
                } else {
                    var current: AccessibilityNodeInfo? = AccessibilityNodeInfo.obtain(node)
                    while (current != null) {
                        val n = current
                        if (n.isClickable && n.isEnabled) {
                            clicked = n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                            n.recycle()
                            break
                        }
                        current = n.parent
                        n.recycle()
                    }
                    clicked
                }
            }
            if (!found) withNode({ it.isScrollable }) { it.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) }
            clicked
        }
    }

    private fun hasText(text: String): Boolean = withNode({ it.text?.toString() == text }) { true }

    private fun withNode(predicate: (AccessibilityNodeInfo) -> Boolean, block: (AccessibilityNodeInfo) -> Boolean): Boolean {
        val root = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow ?: return false
        fun find(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
            if (predicate(node)) return AccessibilityNodeInfo.obtain(node)
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                val found = try { find(child) } finally { child.recycle() }
                if (found != null) return found
            }
            return null
        }
        val match = try { find(root) } finally { root.recycle() }
        return match?.let { try { block(it) } finally { it.recycle() } } ?: false
    }

    private fun waitFor(condition: () -> Boolean) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val deadline = SystemClock.uptimeMillis() + 5000
        while (SystemClock.uptimeMillis() < deadline) {
            instrumentation.waitForIdleSync()
            if (condition()) return
            SystemClock.sleep(50)
        }
        assertTrue("Timed out waiting for form interaction", condition())
    }
}
