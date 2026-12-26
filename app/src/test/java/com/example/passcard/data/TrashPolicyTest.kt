package com.example.passcard.data

import com.example.passcard.ui.screens.formatDuplicatePasswordWarning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrashPolicyTest {
    @Test
    fun `trash expiration respects exact 30 day retention boundary`() {
        val deletedAt = 1_000_000L
        val justBeforeExpiry = deletedAt + TrashPolicy.RETENTION_MILLIS - 1L
        val atExpiry = deletedAt + TrashPolicy.RETENTION_MILLIS
        val afterExpiry = deletedAt + TrashPolicy.RETENTION_MILLIS + TrashPolicy.DAY_MILLIS

        assertFalse(TrashPolicy.isExpired(null, atExpiry))
        assertFalse(TrashPolicy.isExpired(deletedAt, justBeforeExpiry))
        assertTrue(TrashPolicy.isExpired(deletedAt, atExpiry))
        assertTrue(TrashPolicy.isExpired(deletedAt, afterExpiry))
    }

    @Test
    fun `remaining days counts down cleanly from 30 to 0`() {
        val deletedAt = 10_000_000L
        assertEquals(30, TrashPolicy.remainingDays(deletedAt, deletedAt))
        assertEquals(29, TrashPolicy.remainingDays(deletedAt, deletedAt + TrashPolicy.DAY_MILLIS))
        assertEquals(1, TrashPolicy.remainingDays(deletedAt, deletedAt + TrashPolicy.RETENTION_MILLIS - 60_000L))
        assertEquals(0, TrashPolicy.remainingDays(deletedAt, deletedAt + TrashPolicy.RETENTION_MILLIS))
        assertEquals(0, TrashPolicy.remainingDays(deletedAt, deletedAt + TrashPolicy.RETENTION_MILLIS + 10_000L))
    }

    @Test
    fun `duplicate password warning formats single, multiple, and unnamed items`() {
        assertEquals("", formatDuplicatePasswordWarning(emptyList(), isZh = true))
        assertEquals("与「GitHub」密码重复", formatDuplicatePasswordWarning(listOf("GitHub"), isZh = true))
        assertEquals("Reused with \"GitHub\"", formatDuplicatePasswordWarning(listOf("GitHub"), isZh = false))
        assertEquals("与「未命名记录」密码重复", formatDuplicatePasswordWarning(listOf("  "), isZh = true))
        assertEquals(
            "与「GitHub」等 3 项密码重复",
            formatDuplicatePasswordWarning(listOf("GitHub", "GitLab", "Work"), isZh = true)
        )
        assertEquals(
            "Reused with \"GitHub\" and 2 more",
            formatDuplicatePasswordWarning(listOf("GitHub", "GitLab", "Work"), isZh = false)
        )
    }
}
