package com.example.passcard.data

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class PasswordHistoryEntry(
    val password: String,
    val changedAt: Long
)

object PasswordHistoryCodec {
    const val MAX_ENTRIES = 10

    fun encode(entries: List<PasswordHistoryEntry>): String {
        val cleaned = sanitize(entries)
        if (cleaned.isEmpty()) return "[]"
        return toJsonArray(cleaned).toString()
    }

    fun decode(raw: String?): List<PasswordHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            decodeJsonArray(JSONArray(raw))
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun decodeJsonArray(array: JSONArray?): List<PasswordHistoryEntry> {
        if (array == null || array.length() == 0) return emptyList()
        return sanitize(
            buildList(array.length()) {
                for (index in 0 until array.length()) {
                    val obj = array.optJSONObject(index) ?: continue
                    val password = obj.optString("password", "")
                    val changedAt = obj.optLong("changedAt", 0L)
                    if (password.isNotEmpty() && changedAt >= 0L) {
                        add(PasswordHistoryEntry(password = password, changedAt = changedAt))
                    }
                }
            }
        )
    }

    fun toJsonArray(entries: List<PasswordHistoryEntry>): JSONArray {
        val array = JSONArray()
        sanitize(entries).forEach { entry ->
            array.put(
                JSONObject()
                    .put("password", entry.password)
                    .put("changedAt", entry.changedAt)
            )
        }
        return array
    }

    fun recordChange(
        existing: List<PasswordHistoryEntry>,
        previousPassword: String,
        nextPassword: String,
        changedAt: Long = System.currentTimeMillis()
    ): List<PasswordHistoryEntry> {
        val base = sanitize(existing)
        if (previousPassword.isEmpty() || previousPassword == nextPassword) {
            return base
        }
        val withoutConsecutiveDuplicate = base.filterIndexed { index, entry ->
            !(index == 0 && entry.password == previousPassword)
        }
        return (listOf(PasswordHistoryEntry(password = previousPassword, changedAt = changedAt)) +
            withoutConsecutiveDuplicate).take(MAX_ENTRIES)
    }

    fun sanitize(entries: List<PasswordHistoryEntry>): List<PasswordHistoryEntry> {
        return entries
            .filter { it.password.isNotEmpty() && it.changedAt >= 0L }
            .sortedByDescending { it.changedAt }
            .take(MAX_ENTRIES)
    }
}
