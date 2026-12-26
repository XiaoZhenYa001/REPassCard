package com.example.passcard.util

import org.junit.Assert.assertEquals
import org.junit.Test

class MasterPasswordLockoutPolicyTest {
    @Test
    fun firstFourFailuresDoNotLockOut() {
        for (attempt in 0..4) {
            assertEquals(0, MasterPasswordLockoutPolicy.cooldownSecondsForAttempts(attempt))
            assertEquals(0L, MasterPasswordLockoutPolicy.nextLockoutUntilMillis(attempt, 1_000L))
        }
    }

    @Test
    fun failuresEscalateAndCapAtMaxCooldown() {
        assertEquals(15, MasterPasswordLockoutPolicy.cooldownSecondsForAttempts(5))
        assertEquals(30, MasterPasswordLockoutPolicy.cooldownSecondsForAttempts(6))
        assertEquals(60, MasterPasswordLockoutPolicy.cooldownSecondsForAttempts(7))
        assertEquals(120, MasterPasswordLockoutPolicy.cooldownSecondsForAttempts(8))
        assertEquals(300, MasterPasswordLockoutPolicy.cooldownSecondsForAttempts(9))
        assertEquals(300, MasterPasswordLockoutPolicy.cooldownSecondsForAttempts(20))
    }

    @Test
    fun remainingSecondsHandlesExpiryAndClockRollback() {
        assertEquals(0, MasterPasswordLockoutPolicy.remainingSeconds(10_000L, 10_000L))
        assertEquals(0, MasterPasswordLockoutPolicy.remainingSeconds(10_000L, 12_000L))
        assertEquals(15, MasterPasswordLockoutPolicy.remainingSeconds(25_000L, 10_100L))
        assertEquals(
            MasterPasswordLockoutPolicy.MAX_COOLDOWN_SECONDS,
            MasterPasswordLockoutPolicy.remainingSeconds(1_000_000L, 1_000L)
        )
    }
}
