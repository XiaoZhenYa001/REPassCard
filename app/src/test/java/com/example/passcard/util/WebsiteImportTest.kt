package com.example.passcard.util

import com.example.passcard.data.CustomField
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

    @Test fun nativeJsonRoundTripsLinkedAccountAndCustomFields() {
        val originals = listOf(
            ExportPasswordEntry(
                service = "Google",
                username = "work@example.com",
                password = "secret",
                id = "google-1",
                customFields = listOf(CustomField("国家/地区", "日本"))
            ),
            ExportPasswordEntry(
                service = "Notion",
                username = "work@example.com",
                password = "",
                id = "notion-1",
                linkedAccountId = "google-1",
                customFields = listOf(CustomField("Workspace", "Design"))
            )
        )
        val restored = JsonImporter.parseJsonContent(JsonExporter.createJsonContent(originals)).entries
        assertEquals(2, restored.size)
        assertEquals("google-1", restored[0].sourceId)
        assertEquals("", restored[0].linkedAccountId)
        assertEquals(listOf(CustomField("国家/地区", "日本")), restored[0].customFields)
        assertEquals("notion-1", restored[1].sourceId)
        assertEquals("google-1", restored[1].linkedAccountId)
        assertEquals(listOf(CustomField("Workspace", "Design")), restored[1].customFields)
    }

    @Test fun thirdPartyBitwardenFieldsImportAsCustomFieldsWithoutPollutingServiceName() {
        val raw = """{"items":[{"name":"Cloudflare","login":{"username":"ops@example.com","password":"pw"},"fields":[{"name":"Account ID","value":"acc-99"}]}]}"""
        val entry = JsonImporter.parseJsonContent(raw).entries.single()
        assertEquals("Cloudflare", entry.service)
        assertEquals(listOf(CustomField("Account ID", "acc-99")), entry.customFields)
    }
}
