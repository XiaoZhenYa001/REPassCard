package com.example.passcard.util

import kotlin.math.ceil

object MasterPasswordLockoutPolicy {
    const val FREE_ATTEMPTS = 4
    const val MAX_COOLDOWN_SECONDS = 300

    private val COOLDOWN_STEPS_SECONDS = intArrayOf(15, 30, 60, 120, MAX_COOLDOWN_SECONDS)

    fun cooldownSecondsForAttempts(failedAttempts: Int): Int {
        if (failedAttempts <= FREE_ATTEMPTS) return 0
        val stepIndex = (failedAttempts - FREE_ATTEMPTS - 1).coerceIn(0, COOLDOWN_STEPS_SECONDS.lastIndex)
        return COOLDOWN_STEPS_SECONDS[stepIndex]
    }

    fun nextLockoutUntilMillis(failedAttempts: Int, nowMillis: Long): Long {
        val cooldown = cooldownSecondsForAttempts(failedAttempts)
        return if (cooldown <= 0) 0L else nowMillis + cooldown * 1_000L
    }

    fun remainingSeconds(lockoutUntilMillis: Long, nowMillis: Long): Int {
        if (lockoutUntilMillis <= 0L) return 0
        val deltaMillis = lockoutUntilMillis - nowMillis
        if (deltaMillis <= 0L) return 0
        val maxMillis = MAX_COOLDOWN_SECONDS * 1_000L
        // Guard against clock rollbacks without permanently locking the user out.
        val clampedMillis = deltaMillis.coerceAtMost(maxMillis)
        return ceil(clampedMillis / 1_000.0).toInt().coerceIn(0, MAX_COOLDOWN_SECONDS)
    }
}
