package com.example.passcard.util

import com.example.passcard.data.CustomField
import java.io.Writer

object CsvExporter {
    internal fun writeCsv(writer: Writer, passwords: List<ExportPasswordEntry>) {
        writer.write("\uFEFF")
        writer.write("服务,用户名,手机号,邮箱,密码,备注,分类,icon_type,icon_value,网址\n")
        passwords.forEach { entry ->
            writer.write(listOf(entry.service, entry.username, entry.phone, entry.email,
                entry.password, entry.note, entry.category, entry.iconType, entry.iconValue, entry.website)
                .joinToString(",") { escapeCsvField(it) })
            writer.write("\n")
        }
    }

    private fun escapeCsvField(field: String): String {
        return when {
            field.isEmpty() -> ""
            field.contains(",") || field.contains("\"") || field.contains("\n") || field.contains("\r") -> {
                "\"${field.replace("\"", "\"\"")}\""
            }
            else -> field
        }
    }
}

data class ExportPasswordEntry(
    val service: String,
    val username: String,
    val phone: String = "",
    val email: String = "",
    val password: String,
    val note: String = "",
    val category: String = "",
    val iconType: String = "generated",
    val iconValue: String = "",
    val website: String = "",
    val id: String = "",
    val linkedAccountId: String = "",
    val customFields: List<CustomField> = emptyList()
)
