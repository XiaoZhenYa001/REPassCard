package com.example.passcard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.passcard.data.PasswordSearch
import com.example.passcard.data.PasswordSearchField
import com.example.passcard.data.PasswordSearchSyntax

private val quickFields = listOf(PasswordSearchField.NAME, PasswordSearchField.USERNAME, PasswordSearchField.WEBSITE)

@Composable
@OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
fun PasswordSearchBar(
    value: PasswordSearch,
    onValueChange: (PasswordSearch) -> Unit,
    placeholder: String,
    isChinese: Boolean,
    onFocusChanged: (Boolean) -> Unit = {}
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val extraField = value.field?.takeUnless { it in quickFields }
    val fields = if (extraField == null) quickFields else quickFields + extraField

    Column {
        SearchBar(
            value = value.keyword,
            onValueChange = { onValueChange(updateSearchKeyword(value, it)) },
            placeholder = placeholder,
            clearContentDescription = if (isChinese) "清空搜索" else "Clear search",
            focusRequester = focusRequester,
            onFocusChanged = onFocusChanged
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (field in fields) {
                val selected = value.field == field
                val label = searchFieldLabel(field, isChinese)
                val actionLabel = when {
                    selected && isChinese -> "移除搜索字段：$label"
                    selected -> "Remove search field: $label"
                    isChinese -> "按${label}搜索"
                    else -> "Search by $label"
                }
                FilterChip(
                    selected = selected,
                    onClick = {
                        onValueChange(value.copy(field = if (selected) null else field))
                        focusRequester.requestFocus()
                        keyboard?.show()
                    },
                    label = { Text(label) },
                    trailingIcon = if (selected) ({
                        Icon(Icons.Outlined.Close, contentDescription = null)
                    }) else null,
                    modifier = Modifier.semantics { onClick(label = actionLabel, action = null) }
                )
            }
        }
    }
}

internal fun updateSearchKeyword(current: PasswordSearch, keyword: String): PasswordSearch {
    val command = PasswordSearchSyntax.parse(keyword)
    return if (command.field != null) command else current.copy(keyword = keyword)
}

private fun searchFieldLabel(field: PasswordSearchField, isChinese: Boolean): String = when (field) {
    PasswordSearchField.NAME -> if (isChinese) "名称" else "Name"
    PasswordSearchField.USERNAME -> if (isChinese) "账号" else "Account"
    PasswordSearchField.PHONE -> if (isChinese) "手机" else "Phone"
    PasswordSearchField.EMAIL -> if (isChinese) "邮箱" else "Email"
    PasswordSearchField.WEBSITE -> if (isChinese) "网址" else "Website"
    PasswordSearchField.PASSWORD -> if (isChinese) "密码" else "Password"
    PasswordSearchField.CATEGORY -> if (isChinese) "分类" else "Category"
    PasswordSearchField.NOTE -> if (isChinese) "备注" else "Note"
}
