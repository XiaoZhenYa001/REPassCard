package com.example.passcard.util

import org.junit.Assert.assertEquals
import org.junit.Test

class WebsiteImportTest {
    @Test fun nativeJsonRoundTripsWebsite() {
        val original = ExportPasswordEntry("Mail", "user", password = "secret", website = "https://example.com/login")
        val restored = JsonImporter.parseJsonContent(JsonExporter.createJsonContent(listOf(original))).entries.single()
        assertEquals(original.service, restored.service)
        assertEquals(original.website, restored.website)
    }

    @Test fun externalNameDoesNotBecomeWebsite() {
        val entry = JsonImporter.parseJsonContent("""[{"name":"Mail","login":{"username":"user","uris":[{"uri":"https://example.com"}]}}]""").entries.single()
        assertEquals("Mail", entry.service)
        assertEquals("https://example.com", entry.website)
        val noUrl = JsonImporter.parseJsonContent("""[{"name":"Mail","username":"user"}]""").entries.single()
        assertEquals("", noUrl.website)
    }
}
