package com.example.passcard.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.passcard.data.PasswordSearchField
import com.example.passcard.data.PasswordSearchSyntax

/** A discoverable shortcut for the existing /t field search syntax. */
@Composable
fun PasswordSearchBar(value: String, onValueChange: (String) -> Unit, placeholder: String, isChinese: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    val selected = selectedSearchField(value)
    Column {
        SearchBar(value, onValueChange, placeholder = placeholder,
            clearContentDescription = if (isChinese) "清空搜索" else "Clear search")
        Box {
            TextButton(onClick = { expanded = true }) {
                Text((if (isChinese) "搜索字段：" else "Search field: ") + searchFieldLabel(selected, isChinese))
                Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                (listOf<PasswordSearchField?>(null) + PasswordSearchField.entries).forEach { field ->
                    DropdownMenuItem(
                        text = { Text(searchFieldLabel(field, isChinese)) },
                        onClick = {
                            onValueChange(queryWithSearchField(value, field))
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

internal fun selectedSearchField(query: String): PasswordSearchField? {
    val parsed = PasswordSearchSyntax.parse(query)
    if (parsed.field != null) return parsed.field
    // The parser deliberately treats an incomplete command as empty. Recognize a
    // selected field even before the user has entered its search term.
    val trimmed = query.trim()
    if (!trimmed.matches(Regex("(?i)/t\\s+\\S+"))) return null
    return PasswordSearchSyntax.parse("$trimmed placeholder").field
}

internal fun queryWithSearchField(query: String, field: PasswordSearchField?): String {
    val keyword = if (selectedSearchField(query) != null) PasswordSearchSyntax.parse(query).keyword else query.trim()
    return if (field == null) keyword else "/t ${field.column} $keyword"
}

private fun searchFieldLabel(field: PasswordSearchField?, isChinese: Boolean): String = when (field) {
    null -> if (isChinese) "全部" else "All"
    PasswordSearchField.NAME -> if (isChinese) "名称" else "Name"
    PasswordSearchField.USERNAME -> if (isChinese) "账号" else "Username"
    PasswordSearchField.PHONE -> if (isChinese) "手机" else "Phone"
    PasswordSearchField.EMAIL -> if (isChinese) "邮箱" else "Email"
    PasswordSearchField.PASSWORD -> if (isChinese) "密码" else "Password"
    PasswordSearchField.CATEGORY -> if (isChinese) "分类" else "Category"
    PasswordSearchField.NOTE -> if (isChinese) "备注" else "Note"
}
