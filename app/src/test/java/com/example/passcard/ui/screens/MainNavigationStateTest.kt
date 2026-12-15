package com.example.passcard.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class MainNavigationStateTest {
    @Test
    fun openingTopLevelPageMovesForward() {
        assertEquals(
            MainNavigationDirection.FORWARD,
            mainNavigationDirection(MainRoute.Tabs, MainRoute.AllPasswords)
        )
    }

    @Test
    fun returningToTabsMovesBackward() {
        assertEquals(
            MainNavigationDirection.BACKWARD,
            mainNavigationDirection(MainRoute.Help, MainRoute.Tabs)
        )
    }

    @Test
    fun openingEditorFromListMovesForward() {
        val editor = MainRoute.EditPassword(
            passwordId = "id",
            returnRoute = MainRoute.AllPasswords
        )

        assertEquals(
            MainNavigationDirection.FORWARD,
            mainNavigationDirection(MainRoute.AllPasswords, editor)
        )
    }

    @Test
    fun returningFromEditorToItsListMovesBackward() {
        val editor = MainRoute.EditPassword(
            passwordId = "id",
            returnRoute = MainRoute.WeakPasswords
        )

        assertEquals(
            MainNavigationDirection.BACKWARD,
            mainNavigationDirection(editor, MainRoute.WeakPasswords)
        )
    }

    @Test
    fun replacingPagesAtTheSameDepthUsesNeutralTransition() {
        assertEquals(
            MainNavigationDirection.REPLACE,
            mainNavigationDirection(MainRoute.Privacy, MainRoute.About)
        )
    }

    @Test
    fun navigatingToLinkedRecordPushesAndUnwindsCycles() {
        val notion = PasswordItem(id = "notion", name = "Notion", username = "", password = "", linkedAccountId = "google")
        val google = PasswordItem(id = "google", name = "Google", username = "a@b.com", password = "pw")
        val start = MainRoute.EditPassword(passwordId = "notion", initialPassword = notion, returnRoute = MainRoute.Tabs)

        val toGoogle = navigateToLinkedEditRoute(start, google)
        assertEquals("google", toGoogle.passwordId)
        assertEquals(MainNavigationDirection.FORWARD, mainNavigationDirection(start, toGoogle))

        val backToNotion = navigateToLinkedEditRoute(toGoogle, notion)
        assertEquals("notion", backToNotion.passwordId)
        assertEquals(MainRoute.Tabs, backToNotion.returnRoute)
        assertEquals(MainNavigationDirection.BACKWARD, mainNavigationDirection(toGoogle, backToNotion))
    }

    @Test
    fun expandingFromSheetPreservesReturnFlagAcrossLinkedNavigation() {
        val notion = PasswordItem(id = "notion", name = "Notion", username = "", password = "", linkedAccountId = "google")
        val google = PasswordItem(id = "google", name = "Google", username = "a@b.com", password = "pw")
        val start = MainRoute.EditPassword(
            passwordId = "notion",
            initialPassword = notion,
            returnRoute = MainRoute.Tabs,
            expandFromSheet = true
        )

        val toGoogle = navigateToLinkedEditRoute(start, google)
        assertEquals(false, toGoogle.expandFromSheet)
        assertEquals(true, (toGoogle.returnRoute as MainRoute.EditPassword).expandFromSheet)

        val backToNotion = navigateToLinkedEditRoute(toGoogle, notion)
        assertEquals(true, backToNotion.expandFromSheet)
    }
}
