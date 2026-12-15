package com.example.passcard.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.passcard.data.PasswordSearch
import com.example.passcard.data.PasswordSearchField
import com.example.passcard.data.PasswordSearchSyntax
import com.example.passcard.ui.theme.LocalThemeColors
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing2
import com.example.passcard.ui.theme.Spacing6
import com.example.passcard.ui.theme.Spacing8

private val quickFields = listOf(
    PasswordSearchField.NAME,
    PasswordSearchField.USERNAME,
    PasswordSearchField.EMAIL,
    PasswordSearchField.WEBSITE,
    PasswordSearchField.NOTE
)

@Composable
fun PasswordSearchBar(
    value: PasswordSearch,
    onValueChange: (PasswordSearch) -> Unit,
    placeholder: String,
    isChinese: Boolean,
    onFocusChanged: (Boolean) -> Unit = {}
) {
    val themeColors = LocalThemeColors.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }
    val showScopes = isFocused || value.field != null || value.keyword.isNotEmpty()
    val extraField = value.field?.takeUnless { it in quickFields }
    val fields = remember(extraField) {
        if (extraField == null) quickFields else quickFields + extraField
    }
    val enterDuration = if (touchInput) MotionDuration.Standard else 0
    val exitDuration = if (touchInput) MotionDuration.Exit else 0

    Column {
        SearchBar(
            value = value.keyword,
            onValueChange = { onValueChange(updateSearchKeyword(value, it)) },
            placeholder = placeholder,
            clearContentDescription = if (isChinese) "清空搜索" else "Clear search",
            focusRequester = focusRequester,
            onFocusChanged = {
                isFocused = it
                onFocusChanged(it)
            }
        )
        AnimatedVisibility(
            visible = showScopes,
            enter = expandVertically(tween(enterDuration, easing = MotionEasing.EnterExit)) +
                fadeIn(tween(enterDuration, easing = MotionEasing.EnterExit)),
            exit = shrinkVertically(tween(exitDuration, easing = MotionEasing.EnterExit)) +
                fadeOut(tween(exitDuration, easing = MotionEasing.EnterExit))
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing8),
                contentPadding = PaddingValues(top = Spacing6, bottom = Spacing2)
            ) {
                items(fields, key = { it.name }) { field ->
                    val selected = value.field == field
                    val label = searchFieldLabel(field, isChinese)
                    val actionLabel = when {
                        selected && isChinese -> "移除搜索字段：$label"
                        selected -> "Remove search field: $label"
                        isChinese -> "按${label}搜索"
                        else -> "Search by $label"
                    }
                    PressableScale(
                        onClick = {
                            onValueChange(value.copy(field = if (selected) null else field))
                            focusRequester.requestFocus()
                            keyboard?.show()
                        },
                        modifier = Modifier.semantics {
                            this.selected = selected
                            onClick(label = actionLabel, action = null)
                        }
                    ) {
                        Box(
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 32.dp)
                                    .clip(RoundedCornerShape(Radius18))
                                    .background(if (selected) themeColors.primaryLight else themeColors.surfaceVariant)
                                    .then(
                                        if (selected) Modifier.border(
                                            1.dp,
                                            themeColors.primary.copy(alpha = 0.35f),
                                            RoundedCornerShape(Radius18)
                                        ) else Modifier
                                    )
                                    .padding(horizontal = Spacing12, vertical = Spacing6),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) themeColors.primary else themeColors.onSurfaceVariant
                                )
                                if (selected) {
                                    Spacer(Modifier.width(Spacing6))
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = null,
                                        tint = themeColors.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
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
