package com.example.passcard.ui.components

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.res.Configuration
import android.graphics.Rect
import android.os.SystemClock
import android.view.ContextThemeWrapper
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.passcard.ui.screens.AppLanguage
import com.example.passcard.ui.theme.PassCardTheme
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.hamcrest.Matcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Run at the device's current window size/navigation mode; also exercises 150% text. */
@RunWith(AndroidJUnit4::class)
class FormatPickerSheetGeometryTest {
    @Test
    fun bothFormatsRemainReachableWithBottomClearanceAtDefaultAndLargeText() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val automation = instrumentation.uiAutomation
        val originalFlags = automation.serviceInfo.flags
        automation.serviceInfo = automation.serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        }
        try {
            for (fontScale in listOf(1f, 1.5f)) {
                val visible = mutableStateOf(true)
                val csvSelections = AtomicInteger()
                val jsonSelections = AtomicInteger()
                val dismissals = AtomicInteger()
                val decorReference = AtomicReference<View>()
                ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
                    scenario.onActivity { activity ->
                        // A separate Dialog creates its own Compose density. Override the view's
                        // resource context so large text is exercised inside that window too.
                        val context = ContextThemeWrapper(activity, 0).apply {
                            applyOverrideConfiguration(Configuration(activity.resources.configuration).apply {
                                this.fontScale = fontScale
                            })
                        }
                        val content = ComposeView(context)
                        activity.setContentView(content)
                        content.setContent {
                            PassCardTheme {
                                // The caller may already have handled navigation. The separate
                                // Dialog still needs its own physical bottom clearance.
                                Box(Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.navigationBars)) {
                                    FormatPickerSheet(
                                        visible = visible.value,
                                        currentLanguage = AppLanguage.CHINESE,
                                        onFormatSelected = {
                                            if (it == ExportFormat.CSV) csvSelections.incrementAndGet()
                                            else jsonSelections.incrementAndGet()
                                        },
                                        onDismiss = { dismissals.incrementAndGet() }
                                    )
                                }
                            }
                        }
                    }
                    onView(isRoot()).inRoot(isDialog()).perform(object : ViewAction {
                        override fun getConstraints(): Matcher<View> = isRoot()
                        override fun getDescription() = "Read the actual format dialog window"
                        override fun perform(uiController: UiController, view: View) {
                            assertEquals("Dialog must use the requested text scale",
                                fontScale, view.resources.configuration.fontScale, 0.01f)
                            decorReference.set(view.rootView)
                            uiController.loopMainThreadUntilIdle()
                        }
                    })

                    waitFor("CSV must be reachable at fontScale=$fontScale") {
                        withFormatCard("CSV") { node -> node.isVisibleToUser }
                    }
                    withFormatCard("CSV") { node ->
                        assertTrue(node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                        true
                    }
                    waitFor("CSV callback must run once") { csvSelections.get() == 1 }

                    // Reach the end through the real accessibility scroll action. No Compose
                    // test APIs, fixed card heights, or application preferences are involved.
                    repeat(12) {
                        val root = automation.rootInActiveWindow
                        val scroll = root?.let { findNode(it) { node -> node.className == "android.widget.ScrollView" } }
                        root?.recycle()
                        val moved = scroll?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) == true
                        scroll?.recycle()
                        if (moved) {
                            instrumentation.waitForIdleSync()
                            SystemClock.sleep(100)
                        }
                    }

                    waitFor("JSON must remain above the physical safe area at fontScale=$fontScale") {
                        var physicalBottom = 0
                        var safeBottom = 0
                        var breathingRoom = 0
                        instrumentation.runOnMainSync {
                            val decor = requireNotNull(decorReference.get())
                            val location = IntArray(2)
                            decor.getLocationOnScreen(location)
                            physicalBottom = location[1] + decor.height
                            val types = WindowInsetsCompat.Type.systemBars() or
                                WindowInsetsCompat.Type.displayCutout() or
                                WindowInsetsCompat.Type.ime() or
                                WindowInsetsCompat.Type.mandatorySystemGestures()
                            safeBottom = ViewCompat.getRootWindowInsets(decor)?.getInsets(types)?.bottom ?: 0
                            breathingRoom = (32f * decor.resources.displayMetrics.density).toInt()
                        }
                        val safeContentBottom = physicalBottom - safeBottom - breathingRoom + 2
                        val root = automation.rootInActiveWindow
                        val scroll = root?.let { findNode(it) { node -> node.className == "android.widget.ScrollView" } }
                        root?.recycle()
                        val viewportHasClearance = scroll?.let { node ->
                            val bounds = Rect()
                            node.getBoundsInScreen(bounds)
                            node.recycle()
                            // The safety footer must be outside the viewport, so it cannot scroll
                            // away on a short screen even before the last item reaches the end.
                            bounds.height() > 0 && bounds.bottom <= safeContentBottom
                        } ?: false
                        viewportHasClearance && withFormatCard("JSON") { node ->
                            val bounds = Rect()
                            node.getBoundsInScreen(bounds)
                            node.isVisibleToUser && bounds.height() > 0 &&
                                bounds.bottom <= safeContentBottom
                        }
                    }
                    withFormatCard("JSON") { node ->
                        assertTrue("JSON remains actionable after scrolling", node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                        true
                    }
                    waitFor("JSON callback must run once") { jsonSelections.get() == 1 }
                    assertEquals("Scrolling and selecting must not dismiss the sheet", 0, dismissals.get())
                    assertEquals(1, csvSelections.get())
                    assertEquals(1, jsonSelections.get())
                    scenario.onActivity { visible.value = false }
                }
            }
        } finally {
            automation.serviceInfo = automation.serviceInfo.apply { flags = originalFlags }
        }
    }

    private fun withFormatCard(format: String, block: (AccessibilityNodeInfo) -> Boolean): Boolean {
        val root = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow ?: return false
        val label = findNode(root) { node ->
            node.text?.toString()?.trim() == format ||
                node.contentDescription?.toString()?.trim() == format ||
                (node.isClickable && (node.text?.contains(format) == true || node.contentDescription?.contains(format) == true))
        }
        root.recycle()
        // Compose may expose the label and its click action as separate virtual nodes.
        // Use the card's action and bounds, rather than requiring text on the click target.
        var card = label
        while (card != null && !card.isClickable) {
            val parent = card.parent
            card.recycle()
            card = parent
        }
        return card?.let {
            try { block(it) } finally { it.recycle() }
        } ?: false
    }

    private fun findNode(node: AccessibilityNodeInfo, predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (predicate(node)) return AccessibilityNodeInfo.obtain(node)
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            val match = findNode(child, predicate)
            child.recycle()
            if (match != null) return match
        }
        return null
    }

    private fun waitFor(message: String, condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (SystemClock.uptimeMillis() < deadline) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            if (condition()) return
            SystemClock.sleep(50)
        }
        assertTrue(message, condition())
    }
}
