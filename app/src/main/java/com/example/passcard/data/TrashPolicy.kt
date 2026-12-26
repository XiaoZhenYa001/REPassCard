package com.example.passcard.data

import kotlin.math.ceil

object TrashPolicy {
    const val RETENTION_DAYS = 30
    const val DAY_MILLIS = 24L * 60L * 60L * 1_000L
    const val RETENTION_MILLIS = RETENTION_DAYS * DAY_MILLIS

    fun expirationCutoffMillis(nowMillis: Long): Long = nowMillis - RETENTION_MILLIS

    fun isExpired(deletedAt: Long?, nowMillis: Long): Boolean =
        deletedAt != null && deletedAt <= expirationCutoffMillis(nowMillis)

    fun remainingDays(deletedAt: Long, nowMillis: Long): Int {
        val remainingMillis = (deletedAt + RETENTION_MILLIS) - nowMillis
        if (remainingMillis <= 0L) return 0
        return ceil(remainingMillis.toDouble() / DAY_MILLIS.toDouble())
            .toInt()
            .coerceIn(1, RETENTION_DAYS)
    }
}
