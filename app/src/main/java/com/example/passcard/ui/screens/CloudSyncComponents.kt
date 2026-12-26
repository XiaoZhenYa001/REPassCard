package com.example.passcard.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.passcard.crypto.BackupPasswordPolicy
import com.example.passcard.data.AutomaticBackupKeyStore
import com.example.passcard.data.BiometricKeyStore
import com.example.passcard.data.CloudSyncSnapshot
import com.example.passcard.data.PasswordEntity
import com.example.passcard.data.toPasswordEntity
import com.example.passcard.data.toPasswordItem
import com.example.passcard.sync.AutomaticBackupScheduler
import com.example.passcard.sync.CloudConditionalWriteCheckException
import com.example.passcard.sync.CloudConnectionChangedException
import com.example.passcard.sync.CloudSyncRepository
import com.example.passcard.sync.CloudWriteConflictException
import com.example.passcard.sync.VaultBackupSource
import com.example.passcard.sync.VaultBackupSummary
import com.example.passcard.sync.VaultMutationGate
import com.example.passcard.ui.components.InlineDisclosure
import com.example.passcard.ui.components.LoadingIndicator
import com.example.passcard.ui.components.rememberDisclosureProgress
import com.example.passcard.ui.theme.ElevationLevel
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Radius24
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing16
import com.example.passcard.ui.theme.Spacing20
import com.example.passcard.ui.theme.Spacing24
import com.example.passcard.ui.theme.ThemeColors
import com.example.passcard.ui.theme.softShadow
import com.example.passcard.util.AuthHelper
import com.example.passcard.util.AutoUploadFrequency
import com.example.passcard.util.AutoUploadStatus
import com.example.passcard.util.CloudConnection
import com.example.passcard.util.PreferencesManager
import com.example.passcard.util.SyncSecurityMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
internal fun BackupPasswordDialog(
    state: BackupPasswordDialogState,
    selectedBackup: VaultBackupSummary?,
    zh: Boolean,
    themeColors: ThemeColors,
    busy: Boolean,
    stage: CloudOperationStage?,
    localHasData: Boolean,
    cloudHasData: Boolean,
    hasSavedPassword: Boolean,
    supportsBiometric: Boolean,
    onConfirm: () -> Unit
) {
    if (!state.visible) return
    val manual = state.manualEntry || !hasSavedPassword
    val creating = state.isUpload && !cloudHasData
    AlertDialog(
        onDismissRequest = { if (!busy) state.finish() },
        icon = { Icon(if (manual) Icons.Outlined.Lock else Icons.Outlined.Fingerprint, contentDescription = null) },
        title = { Text(if (state.isUpload) {
            if (creating && manual) { if (zh) "设置备份密码并上传" else "Set backup password & upload" }
            else { if (zh) "上传加密备份" else "Upload encrypted backup" }
        } else if (selectedBackup != null) { if (zh) "恢复历史备份" else "Restore history backup" }
            else { if (zh) "恢复云端备份" else "Restore cloud backup" }) },
        text = {
            Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing12)) {
                Text(if (manual) {
                    if (state.isUpload) {
                        if (zh) "备份密码独立于应用主密码。请妥善记住，换机或重装后恢复需要它；密码不会发送到云端。"
                        else "This password is separate from your app password. Keep it for recovery on a new device or after reinstalling. It is never sent to the cloud."
                    } else {
                        if (zh) "请输入创建此备份时使用的备份密码。密码错误时不会替换本机记录。"
                        else "Enter the password used to create this backup. A wrong password will not replace your records."
                    }
                } else {
                    if (zh) "确认后使用指纹授权，本机保护的备份密码不会显示在输入框中。"
                    else "Confirm with biometrics. The password protected on this device will not appear in a text field."
                }, style = MaterialTheme.typography.bodySmall, color = themeColors.onSurfaceVariant)
                selectedBackup?.let { Text(backupDate(it.updatedAt, zh) + " · " + backupSize(it.sizeBytes), style = MaterialTheme.typography.bodyMedium) }
                if (manual) {
                    OutlinedTextField(value = state.password, onValueChange = { state.password = it; state.errorMessage = null },
                        modifier = Modifier.fillMaxWidth(), label = { Text(if (zh) "备份密码" else "Backup password") },
                        singleLine = true, enabled = !busy, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        supportingText = if (state.isUpload) { { Text(if (zh) "至少 15 个字符，空格和大小写会原样保留。" else "At least 15 characters. Spaces and letter case are preserved exactly.") } } else null)
                    if (state.isUpload) {
                        OutlinedTextField(value = state.confirmation, onValueChange = { state.confirmation = it; state.errorMessage = null },
                            modifier = Modifier.fillMaxWidth(), label = { Text(if (zh) "再次输入备份密码" else "Confirm backup password") },
                            singleLine = true, enabled = !busy, visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                    }
                    if (supportsBiometric) Row(verticalAlignment = Alignment.Top) {
                        Checkbox(checked = state.saveForBiometric, onCheckedChange = { state.saveForBiometric = it }, enabled = !busy)
                        Text(if (zh) "成功后启用指纹，下次无需重复输入。" else "Enable biometrics after success so you do not need to type this again.",
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
                    }
                } else if (!busy) {
                    TextButton(onClick = state::usePassword) { Text(if (zh) "改用备份密码" else "Use backup password") }
                }
                if (!state.isUpload) Row(verticalAlignment = Alignment.Top) {
                    Checkbox(checked = state.confirmRestore, onCheckedChange = { state.confirmRestore = it }, enabled = !busy)
                    Text(if (zh) "确认替换本机记录。恢复前保存当前记录的加密副本，云端不会被改写。"
                        else "Replace this device's records. An encrypted copy is saved first; cloud data is not changed.",
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
                }
                if (state.isUpload && !localHasData && cloudHasData) Row(verticalAlignment = Alignment.Top) {
                    Checkbox(checked = state.confirmEmptyOverwrite, onCheckedChange = { state.confirmEmptyOverwrite = it }, enabled = !busy)
                    Text(if (zh) "确认使用空的本机保险库覆盖云端。" else "Confirm replacing cloud data with an empty local vault.",
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
                }
                state.errorMessage?.let { Text(it, color = themeColors.error, style = MaterialTheme.typography.bodySmall) }
                if (busy) LoadingIndicator(stageLabel(stage, zh), compact = true)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm,
                enabled = !busy && (!manual || state.password.isNotEmpty()) && (state.isUpload || state.confirmRestore) &&
                    (!state.isUpload || localHasData || !cloudHasData || state.confirmEmptyOverwrite)) {
                Text(if (!manual) { if (zh) "指纹确认" else "Confirm with biometrics" } else { if (zh) "继续" else "Continue" })
            }
        },
        dismissButton = { TextButton(onClick = state::finish, enabled = !busy) { Text(if (zh) "取消" else "Cancel") } }
    )
}

@Composable
internal fun CloudHeader(zh: Boolean, themeColors: ThemeColors) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = if (zh) "加密备份" else "Encrypted Backup",
            style = MaterialTheme.typography.headlineLarge,
            color = themeColors.onBackground
        )
        Text(
            text = if (zh) "先在设备上加密，再存入你的云端。" else "Encrypted on your device, then stored in your cloud.",
            style = MaterialTheme.typography.bodyMedium,
            color = themeColors.onSurfaceVariant
        )
    }
}

@Composable
internal fun CloudOverviewCard(
    zh: Boolean,
    themeColors: ThemeColors,
    action: CloudOverviewAction,
    localItemCount: Int,
    cloudItemCount: Int?,
    hasChecked: Boolean,
    lastLocalSyncAt: Long,
    busy: Boolean,
    onRefresh: () -> Unit,
    onHistory: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().softShadow(themeColors, RoundedCornerShape(Radius24), ElevationLevel.Card),
        shape = RoundedCornerShape(Radius24),
        colors = CardDefaults.cardColors(containerColor = themeColors.surface)
    ) {
        Column(Modifier.fillMaxWidth().padding(Spacing20), verticalArrangement = Arrangement.spacedBy(Spacing20)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(themeColors.primaryLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Lock, null, Modifier.size(24.dp), tint = themeColors.primary)
                }
                Spacer(Modifier.width(Spacing12))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (action != CloudOverviewAction.CONFIGURE) {
                            if (zh) "保险库已准备好" else "Vault ready"
                        } else {
                            if (zh) "完成云端连接" else "Connect your cloud"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = themeColors.onBackground
                    )
                    Text(
                        if (action != CloudOverviewAction.CONFIGURE) {
                            if (zh) "备份密码不会发送到云端" else "Your backup password is never sent to the cloud"
                        } else {
                            if (zh) "凭据由 Android Keystore 保护" else "Credentials are protected by Android Keystore"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = themeColors.onSurfaceVariant
                    )
                }
                if (hasChecked && action != CloudOverviewAction.CONFIGURE) {
                    IconButton(onClick = onRefresh, enabled = !busy) {
                        Icon(Icons.Outlined.Refresh, if (zh) "重新检查备份" else "Check backup again")
                    }
                }
            }
            HorizontalDivider(color = themeColors.border)
            Row(Modifier.fillMaxWidth()) {
                CloudMetric(
                    value = localItemCount.toString(),
                    label = if (zh) "本地项目" else "Local items",
                    themeColors = themeColors,
                    modifier = Modifier.weight(1f)
                )
                CloudMetric(
                    value = cloudItemCount?.toString() ?: "—",
                    label = if (hasChecked) {
                        if (zh) "云端项目" else "Cloud items"
                    } else {
                        if (zh) "尚未检查" else "Not checked"
                    },
                    themeColors = themeColors,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                if (lastLocalSyncAt > 0) {
                    if (zh) "上次成功同步 ${formatTime(lastLocalSyncAt)}" else "Last successful sync ${formatTime(lastLocalSyncAt)}"
                } else {
                    if (zh) "尚未成功同步" else "No successful sync yet"
                },
                style = MaterialTheme.typography.bodySmall,
                color = themeColors.onSurfaceVariant
            )
            Button(onClick = onPrimaryAction, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(when (action) {
                    CloudOverviewAction.CONFIGURE -> if (zh) "配置云端" else "Configure cloud"
                    CloudOverviewAction.CHECK -> if (zh) "检查备份" else "Check backup"
                    CloudOverviewAction.REVIEW_CLOUD -> if (zh) "查看云端版本" else "View cloud versions"
                    CloudOverviewAction.HISTORY -> if (zh) "查看历史备份" else "View backup history"
                })
            }
            if (action == CloudOverviewAction.CONFIGURE || action == CloudOverviewAction.CHECK) {
                TextButton(onClick = onHistory, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(if (zh) "查看历史备份" else "View backup history")
                }
            }
        }
    }
}

@Composable
internal fun CloudMetric(value: String, label: String, themeColors: ThemeColors, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = themeColors.onBackground)
        Text(label, style = MaterialTheme.typography.bodySmall, color = themeColors.onSurfaceVariant)
    }
}

@Composable
internal fun CloudProgressCard(
    zh: Boolean,
    themeColors: ThemeColors,
    busy: Boolean,
    stage: CloudOperationStage?,
    message: String,
    isError: Boolean,
    warnings: List<String> = emptyList()
) {
    Card(
        shape = RoundedCornerShape(Radius18),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) themeColors.errorContainer else themeColors.surfaceVariant
        )
    ) {
        if (busy) {
            LoadingIndicator(stageLabel(stage, zh), Modifier.fillMaxWidth().padding(Spacing16), compact = true)
        } else {
            Row(
                Modifier.fillMaxWidth().padding(Spacing16).semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                    null, Modifier.size(18.dp), tint = if (isError) themeColors.error else themeColors.success)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(message, style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) themeColors.error else themeColors.onBackground)
                    if (warnings.isNotEmpty()) Text(warnings.take(3).joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall, color = themeColors.warning)
                }
            }
        }
    }
}

@Composable
internal fun CloudDisclosureCard(
    zh: Boolean,
    title: String,
    summary: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    themeColors: ThemeColors,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(enabled: Boolean) -> Unit
) {
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val progress = rememberDisclosureProgress(expanded)
    val focusManager = LocalFocusManager.current
    val headerFocusRequester = remember { FocusRequester() }
    var contentHasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (!expanded && contentHasFocus) {
            focusManager.clearFocus(force = true)
            if (!touchInput) headerFocusRequester.requestFocus()
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius18),
        colors = CardDefaults.cardColors(containerColor = themeColors.surface)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth()
                    .focusRequester(headerFocusRequester)
                    .semantics(mergeDescendants = true) {
                        stateDescription = if (expanded) {
                            if (zh) "已展开" else "Expanded"
                        } else {
                            if (zh) "已折叠" else "Collapsed"
                        }
                    }
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (expanded) {
                            if (zh) "收起" else "Collapse"
                        } else {
                            if (zh) "展开" else "Expand"
                        },
                        onClick = {
                            // Release a text field before its exit, including the IME connection.
                            if (expanded && contentHasFocus) focusManager.clearFocus(force = true)
                            onToggle()
                        }
                    )
                    .padding(Spacing16),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, Modifier.size(20.dp), tint = accent)
                }
                Spacer(Modifier.width(Spacing12))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge, color = themeColors.onBackground)
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = themeColors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.Outlined.KeyboardArrowDown,
                    null,
                    Modifier.size(22.dp).graphicsLayer { rotationZ = progress.value * 180f },
                    tint = themeColors.muted
                )
            }
            InlineDisclosure(expanded, progress) {
                Column(
                    Modifier.fillMaxWidth()
                        .onFocusChanged { contentHasFocus = it.hasFocus }
                        .focusGroup()
                ) {
                    HorizontalDivider(Modifier.padding(horizontal = Spacing16), color = themeColors.border)
                    Column(
                        Modifier.fillMaxWidth().padding(Spacing16),
                        verticalArrangement = Arrangement.spacedBy(Spacing12)
                    ) {
                        // Exiting content remains drawn but its controls must stop accepting input.
                        content(expanded)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CloudConnectionEditor(
    zh: Boolean,
    themeColors: ThemeColors,
    busy: Boolean,
    endpoint: String,
    onEndpointChange: (String) -> Unit,
    region: String,
    onRegionChange: (String) -> Unit,
    bucket: String,
    onBucketChange: (String) -> Unit,
    accessKey: String,
    onAccessKeyChange: (String) -> Unit,
    secretKey: String,
    onSecretKeyChange: (String) -> Unit,
    sessionToken: String,
    onSessionTokenChange: (String) -> Unit,
    objectPrefix: String,
    onObjectPrefixChange: (String) -> Unit,
    onUseTencentDefaults: () -> Unit,
    onTestConnection: () -> Unit,
    canTest: Boolean,
    connectionError: String?
) {
    Text(
        if (zh) "仅在需要上传或恢复时使用这些凭据。敏感字段会加密保存在本机。" else
            "Credentials are used only for upload or restore and are encrypted on this device.",
        style = MaterialTheme.typography.bodySmall,
        color = themeColors.onSurfaceVariant
    )
    Text(
        if (zh) "自动识别腾讯 COS、阿里云 OSS 和 S3 兼容服务。测试连接会验证读写与防覆盖。" else
            "Tencent COS, Alibaba OSS and S3-compatible services are detected automatically. The test verifies reads, writes and overwrite protection.",
        style = MaterialTheme.typography.bodySmall,
        color = themeColors.onSurfaceVariant
    )
    TextButton(onClick = onUseTencentDefaults, enabled = !busy) {
        Text(if (zh) "腾讯 COS 默认值" else "Tencent COS defaults")
    }
    OutlinedTextField(endpoint, onEndpointChange, Modifier.fillMaxWidth(), label = { Text("Endpoint") }, singleLine = true, enabled = !busy)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(region, onRegionChange, Modifier.weight(1f), label = { Text(if (zh) "区域" else "Region") }, singleLine = true, enabled = !busy)
        OutlinedTextField(bucket, onBucketChange, Modifier.weight(1f), label = { Text("Bucket") }, singleLine = true, enabled = !busy)
    }
    OutlinedTextField(
        accessKey,
        onAccessKeyChange,
        Modifier.fillMaxWidth(),
        label = { Text("Access Key") },
        singleLine = true,
        enabled = !busy,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
    )
    OutlinedTextField(
        secretKey,
        onSecretKeyChange,
        Modifier.fillMaxWidth(),
        label = { Text("Secret Key") },
        singleLine = true,
        enabled = !busy,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
    )
    OutlinedTextField(
        sessionToken,
        onSessionTokenChange,
        Modifier.fillMaxWidth(),
        label = { Text(if (zh) "Session Token（可选）" else "Session Token (optional)") },
        minLines = 2,
        enabled = !busy,
        visualTransformation = PasswordVisualTransformation()
    )
    OutlinedTextField(
        objectPrefix,
        onObjectPrefixChange,
        Modifier.fillMaxWidth(),
        label = { Text(if (zh) "对象前缀" else "Object prefix") },
        singleLine = true,
        enabled = !busy
    )
    if (connectionError != null) {
        Text(connectionError, color = themeColors.error, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
    Button(onClick = onTestConnection, enabled = !busy && canTest, modifier = Modifier.fillMaxWidth()) {
        Text(if (zh) "测试并保存" else "Test and save")
    }
}

@Composable
internal fun CloudSecurityEditor(
    zh: Boolean,
    themeColors: ThemeColors,
    hasSavedPassword: Boolean,
    busy: Boolean,
    onRemoveSavedPassword: () -> Unit
) {
    Text(if (zh) "备份密码只用于加密和恢复备份，不影响打开软件的主密码。换机或重装后，需要输入原备份密码。忘记密码将无法解密备份。"
        else "Your backup password encrypts and restores backups and is separate from app unlock. Keep it for recovery on a new device or after reinstalling. Forgotten backup passwords cannot be recovered.",
        style = MaterialTheme.typography.bodySmall, color = themeColors.onSurfaceVariant)
    Text(if (hasSavedPassword) {
        if (zh) "已启用指纹确认。系统指纹变化或本机凭据失效时，可以改用备份密码并重新绑定。"
        else "Biometric confirmation is enabled. If biometrics change or the device key is invalidated, enter the backup password to rebind it."
    } else {
        if (zh) "上传或恢复成功后，可启用指纹确认。备份密码由系统密钥加密保存在本机，不会上传。"
        else "After a successful upload or restore, enable biometric confirmation. A system key protects the password on this device; it is not uploaded."
    }, style = MaterialTheme.typography.bodySmall, color = themeColors.onSurfaceVariant)
    if (hasSavedPassword) TextButton(onClick = onRemoveSavedPassword, enabled = !busy) {
        Text(if (zh) "关闭本机指纹确认" else "Disable biometric confirmation on this device")
    }
}

@Composable
internal fun AutomaticUploadEditor(
    zh: Boolean,
    themeColors: ThemeColors,
    frequency: AutoUploadFrequency,
    onFrequencyChange: (AutoUploadFrequency) -> Unit,
    enabled: Boolean,
    lastRunAt: Long,
    lastStatus: AutoUploadStatus,
    lastMessage: String
) {
    Text(
        if (zh) "密码自动上传" else "Automatic password upload",
        style = MaterialTheme.typography.titleSmall,
        color = themeColors.onBackground
    )
    Text(
        if (zh) "选择周期后，Android 会在周期附近运行；具体时间由系统统一调度。" else
            "Android runs near the selected interval; the exact time is system-managed.",
        style = MaterialTheme.typography.bodySmall,
        color = themeColors.onSurfaceVariant
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(AutoUploadFrequency.OFF, AutoUploadFrequency.DAILY).forEach { option ->
            FilterChip(
                selected = frequency == option,
                onClick = { onFrequencyChange(option) },
                enabled = enabled,
                label = { Text(autoUploadFrequencyLabel(option, zh)) }
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(AutoUploadFrequency.WEEKLY, AutoUploadFrequency.MONTHLY).forEach { option ->
            FilterChip(
                selected = frequency == option,
                onClick = { onFrequencyChange(option) },
                enabled = enabled,
                label = { Text(autoUploadFrequencyLabel(option, zh)) }
            )
        }
    }
    if (lastStatus != AutoUploadStatus.NEVER || lastRunAt > 0L) {
        val statusColor = when (lastStatus) {
            AutoUploadStatus.ERROR, AutoUploadStatus.CONFLICT -> themeColors.error
            AutoUploadStatus.SUCCESS -> themeColors.success
            else -> themeColors.onSurfaceVariant
        }
        Text(
            buildString {
                append(if (zh) "上次后台任务：" else "Last background run: ")
                append(formatTime(lastRunAt))
                if (lastMessage.isNotBlank()) append(" · ").append(lastMessage)
            },
            style = MaterialTheme.typography.bodySmall,
            color = statusColor
        )
    }
}

internal fun autoUploadFrequencyLabel(frequency: AutoUploadFrequency, zh: Boolean): String = when (frequency) {
    AutoUploadFrequency.OFF -> if (zh) "关闭" else "Off"
    AutoUploadFrequency.DAILY -> if (zh) "每天" else "Daily"
    AutoUploadFrequency.WEEKLY -> if (zh) "每周" else "Weekly"
    AutoUploadFrequency.MONTHLY -> if (zh) "每月" else "Monthly"
}

internal fun stageLabel(stage: CloudOperationStage?, zh: Boolean): String = when (stage) {
    CloudOperationStage.AUTHENTICATING -> if (zh) "等待指纹确认…" else "Waiting for biometric confirmation…"
    CloudOperationStage.CHECKING -> if (zh) "正在安全检查云端状态…" else "Checking cloud status…"
    CloudOperationStage.READING_LOCAL -> if (zh) "正在读取本地保险库…" else "Reading local vault…"
    CloudOperationStage.UPLOADING -> if (zh) "正在加密并上传…" else "Encrypting and uploading…"
    CloudOperationStage.DOWNLOADING -> if (zh) "正在下载、验证并解密…" else "Downloading, verifying, and decrypting…"
    CloudOperationStage.FINALIZING -> if (zh) "正在完成并校验结果…" else "Finalizing and verifying…"
    null -> if (zh) "正在处理…" else "Working…"
}

internal fun cloudOperationFailureMessage(error: Throwable, zh: Boolean): String = when (error) {
    is CloudWriteConflictException -> if (zh) {
        "云端备份已更新，已停止上传。请先保留本地记录，再比较或恢复云端备份。"
    } else {
        "The cloud backup changed, so upload was stopped. Keep your local records safe before comparing or restoring the cloud backup."
    }
    is CloudConnectionChangedException -> if (zh) "云端连接已更改，请重新检查后重试。"
        else "The cloud connection changed. Check it and try again."
    is CloudConditionalWriteCheckException -> if (zh) error.detail else error.detailEnglish
    is javax.crypto.BadPaddingException -> if (zh) {
        "备份密码不正确，或备份内容已损坏。请检查密码后重试。"
    } else {
        "The backup password is incorrect or the backup is damaged. Check the password and try again."
    }
    else -> error.message?.takeIf { it.isNotBlank() }
        ?: if (zh) "云端操作失败，请检查连接后重试。" else "Cloud operation failed. Check the connection and try again."
}

internal fun formatTime(value: Long): String {
    if (value <= 0L) return "—"
    return SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(value))
}
