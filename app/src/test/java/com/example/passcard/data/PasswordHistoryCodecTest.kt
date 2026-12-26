package com.example.passcard.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHistoryCodecTest {
    @Test
    fun recordChangePrependsPreviousAndCapsAtMax() {
        var history = emptyList<PasswordHistoryEntry>()
        for (i in 1..15) {
            history = PasswordHistoryCodec.recordChange(
                existing = history,
                previousPassword = "old-$i",
                nextPassword = "next-$i",
                changedAt = i.toLong()
            )
        }
        assertEquals(PasswordHistoryCodec.MAX_ENTRIES, history.size)
        assertEquals("old-15", history.first().password)
        assertEquals("old-6", history.last().password)
    }

    @Test
    fun recordChangeIgnoresEmptyOrUnchangedPassword() {
        val initial = listOf(PasswordHistoryEntry("prev", 100L))
        assertEquals(initial, PasswordHistoryCodec.recordChange(initial, "", "new", 200L))
        assertEquals(initial, PasswordHistoryCodec.recordChange(initial, "same", "same", 200L))
    }

    @Test
    fun encodeDecodeRoundTripAndInvalidFallback() {
        val original = listOf(
            PasswordHistoryEntry("sec ret 1", 200L),
            PasswordHistoryEntry("secret-2", 100L)
        )
        val encoded = PasswordHistoryCodec.encode(original)
        assertEquals(original, PasswordHistoryCodec.decode(encoded))
        assertTrue(PasswordHistoryCodec.decode("{invalid").isEmpty())
    }
}
