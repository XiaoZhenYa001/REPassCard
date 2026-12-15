package com.example.passcard.util

import com.example.passcard.data.CustomFieldsCodec
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object JsonExporter {
    internal fun createJsonContent(passwords: List<ExportPasswordEntry>): String {
        val root = JSONObject().apply {
            put("app", "REPassCard")
            put("version", 2)
            put("exportDate", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.getDefault()).format(Date()))
            put("count", passwords.size)
            val passwordsArray = JSONArray()
            passwords.forEach { entry ->
                passwordsArray.put(JSONObject().apply {
                    put("service", entry.service)
                    put("username", entry.username)
                    put("phone", entry.phone)
                    put("email", entry.email)
                    put("website", entry.website)
                    put("password", entry.password)
                    put("note", entry.note)
                    put("category", entry.category)
                    put("iconType", entry.iconType)
                    put("iconValue", entry.iconValue)
                    if (entry.id.isNotBlank()) put("id", entry.id)
                    if (entry.linkedAccountId.isNotBlank()) put("linkedAccountId", entry.linkedAccountId)
                    if (entry.customFields.isNotEmpty()) {
                        put("customFields", CustomFieldsCodec.toJsonArray(entry.customFields))
                    }
                })
            }
            put("passwords", passwordsArray)
        }
        return root.toString(2)
    }

}
