package com.example.passcard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.passcard.ui.components.CopyPasswordButton
import com.example.passcard.ui.components.OnCredentialSurfacePaused
import com.example.passcard.ui.components.PasswordIcon
import com.example.passcard.ui.components.PasswordWebsiteButton
import com.example.passcard.ui.components.passwordWebsiteUri
import com.example.passcard.ui.theme.LocalThemeColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PasswordDetailsSheet(
    password: PasswordItem,
    currentLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onEdit: () -> Unit
) {
    val zh = currentLanguage == AppLanguage.CHINESE
    val colors = LocalThemeColors.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val website = remember(password.website) { passwordWebsiteUri(password.website) }
    val account = password.username.ifBlank { password.accountLabel() }
    val copyFailure = if (zh) "无法复制" else "Could not copy"
    var showingPassword by remember(password.id) { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    OnCredentialSurfacePaused { showingPassword = false }

    ModalBottomSheet(
        onDismissRequest = { if (!closing) onDismiss() },
        sheetState = state,
        containerColor = colors.surface,
        contentColor = colors.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PasswordIcon(password.name, password.iconType, password.iconValue, size = 42.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = password.name.ifBlank { if (zh) "未命名记录" else "Untitled item" },
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (password.website.isNotBlank()) {
                        Text(
                            text = website?.host ?: password.website,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
            if (account.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (zh) "账号" else "Account", style = MaterialTheme.typography.labelLarge)
                        Text(account, style = MaterialTheme.typography.bodyLarge)
                    }
                    CopyPasswordButton(
                        text = account,
                        themeColors = colors,
                        contentDescription = if (zh) "复制账号" else "Copy account",
                        copiedContentDescription = if (zh) "已复制账号" else "Account copied",
                        failureMessage = copyFailure,
                        enabled = !closing
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(AppStrings.passwordLabel(currentLanguage), style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = when {
                            password.password.isEmpty() -> if (zh) "未保存密码" else "No password saved"
                            showingPassword -> password.password
                            else -> "••••••••"
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                if (password.password.isNotEmpty()) {
                    IconButton(enabled = !closing, onClick = { showingPassword = !showingPassword }) {
                        Icon(
                            imageVector = if (showingPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (showingPassword) {
                                if (zh) "隐藏密码" else "Hide password"
                            } else {
                                if (zh) "显示密码" else "Show password"
                            }
                        )
                    }
                    CopyPasswordButton(
                        text = password.password,
                        themeColors = colors,
                        contentDescription = if (zh) "复制密码" else "Copy password",
                        copiedContentDescription = if (zh) "已复制密码" else "Password copied",
                        failureMessage = copyFailure,
                        enabled = !closing
                    )
                }
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    enabled = !closing,
                    onClick = {
                        showingPassword = false
                        closing = true
                        scope.launch {
                            try {
                                state.hide()
                                if (!state.isVisible) onEdit()
                            } finally {
                                closing = false
                            }
                        }
                    }
                ) {
                    Text(if (zh) "编辑" else "Edit")
                }
                if (website != null) PasswordWebsiteButton(website, zh, enabled = !closing)
            }
        }
    }
}
