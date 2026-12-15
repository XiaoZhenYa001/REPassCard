package com.example.passcard.data

import com.example.passcard.ui.screens.PasswordItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomFieldsAndLinksTest {
    @Test
    fun customFieldsCodecRoundTripsUnicodeAndSpecialCharacters() {
        val fields = listOf(
            CustomField("国家/地区", "日本"),
            CustomField("Recovery Hint", "line1\n\"quoted\", [ok]"),
            CustomField("Empty Value", "")
        )
        val encoded = CustomFieldsCodec.encode(fields)
        assertEquals(fields, CustomFieldsCodec.decode(encoded))
    }

    @Test
    fun customFieldsCodecDropsBlankLabelsAndHandlesMalformedJson() {
        val cleaned = CustomFieldsCodec.encode(
            listOf(
                CustomField("   ", "ignored"),
                CustomField(" Region ", "JP")
            )
        )
        assertEquals(listOf(CustomField("Region", "JP")), CustomFieldsCodec.decode(cleaned))
        assertEquals(emptyList<CustomField>(), CustomFieldsCodec.decode(null))
        assertEquals(emptyList<CustomField>(), CustomFieldsCodec.decode(""))
        assertEquals(emptyList<CustomField>(), CustomFieldsCodec.decode("{not-an-array"))
        assertEquals(emptyList<CustomField>(), CustomFieldsCodec.decode("[123, null, {}]"))
    }

    @Test
    fun canLinkToPreventsSelfAndTransitiveCycles() {
        val google = PasswordItem(id = "google", name = "Google", username = "a@example.com", password = "pw")
        val notion = PasswordItem(id = "notion", name = "Notion", username = "", password = "", linkedAccountId = "google")
        val canva = PasswordItem(id = "canva", name = "Canva", username = "", password = "", linkedAccountId = "notion")
        val github = PasswordItem(id = "github", name = "GitHub", username = "dev", password = "pw")
        val vault = listOf(google, notion, canva, github)

        // Self-link forbidden
        assertFalse(LinkedAccountGraph.canLinkTo("google", "google", vault))
        // Direct cycle forbidden (google -> notion while notion -> google)
        assertFalse(LinkedAccountGraph.canLinkTo("google", "notion", vault))
        // Transitive cycle forbidden (google -> canva while canva -> notion -> google)
        assertFalse(LinkedAccountGraph.canLinkTo("google", "canva", vault))
        // Unknown ID forbidden
        assertFalse(LinkedAccountGraph.canLinkTo("github", "missing", vault))

        // Valid links allowed
        assertTrue(LinkedAccountGraph.canLinkTo("github", "google", vault))
        assertTrue(LinkedAccountGraph.canLinkTo("github", "canva", vault))
        assertTrue(LinkedAccountGraph.canLinkTo("", "google", vault))
    }

    @Test
    fun linkedPlatformsForReturnsDependentItemsOnly() {
        val google = PasswordItem(id = "google", name = "Google", username = "a@example.com", password = "pw")
        val notion = PasswordItem(id = "notion", name = "Notion", username = "", password = "", linkedAccountId = "google")
        val canva = PasswordItem(id = "canva", name = "Canva", username = "", password = "", linkedAccountId = "google")
        val github = PasswordItem(id = "github", name = "GitHub", username = "dev", password = "pw")
        val vault = listOf(google, notion, canva, github)

        assertEquals(listOf(notion, canva), LinkedAccountGraph.linkedPlatformsFor("google", vault))
        assertEquals(emptyList<PasswordItem>(), LinkedAccountGraph.linkedPlatformsFor("github", vault))
        assertEquals(emptyList<PasswordItem>(), LinkedAccountGraph.linkedPlatformsFor("", vault))
    }
}
