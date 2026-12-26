package com.example.passcard.data

import androidx.compose.runtime.Immutable
import com.example.passcard.ui.screens.PasswordItem
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class CustomField(
    val label: String,
    val value: String
)

object CustomFieldsCodec {
    fun encode(fields: List<CustomField>): String {
        val cleaned = sanitize(fields)
        if (cleaned.isEmpty()) return "[]"
        return toJsonArray(cleaned).toString()
    }

    fun decode(raw: String?): List<CustomField> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            decodeJsonArray(JSONArray(raw))
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun decodeJsonArray(array: JSONArray?): List<CustomField> {
        if (array == null || array.length() == 0) return emptyList()
        return buildList(array.length()) {
            for (index in 0 until array.length()) {
                val obj = array.optJSONObject(index) ?: continue
                val label = obj.optString("label", "")
                    .ifBlank { obj.optString("name", "") }
                    .trim()
                val value = obj.optString("value", "")
                if (label.isNotEmpty()) {
                    add(CustomField(label = label, value = value))
                }
            }
        }
    }

    fun toJsonArray(fields: List<CustomField>): JSONArray {
        val array = JSONArray()
        sanitize(fields).forEach { field ->
            array.put(
                JSONObject()
                    .put("label", field.label)
                    .put("value", field.value)
            )
        }
        return array
    }

    fun sanitize(fields: List<CustomField>): List<CustomField> {
        return fields.mapNotNull { field ->
            val trimmedLabel = field.label.trim()
            if (trimmedLabel.isEmpty()) null else CustomField(label = trimmedLabel, value = field.value)
        }
    }
}

object LinkedAccountGraph {
    /**
     * Returns true if [sourceId] can safely link to [targetId] without creating a self-link or cycle.
     */
    fun canLinkTo(sourceId: String, targetId: String, allItems: List<PasswordItem>): Boolean {
        if (targetId.isBlank()) return false
        if (sourceId.isNotBlank() && sourceId == targetId) return false
        val byId = allItems.associateBy { it.id }
        if (targetId !in byId) return false

        val visited = HashSet<String>()
        var cursorId = targetId
        while (cursorId.isNotBlank()) {
            if (sourceId.isNotBlank() && cursorId == sourceId) return false
            if (!visited.add(cursorId)) return false
            cursorId = byId[cursorId]?.linkedAccountId.orEmpty()
        }
        return true
    }

    fun linkedPlatformsFor(accountId: String, allItems: List<PasswordItem>): List<PasswordItem> {
        if (accountId.isBlank()) return emptyList()
        return allItems.filter { it.linkedAccountId == accountId }
    }
}
