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
import com.example.passcard.ui.components.LocalBottomBarInset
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSyncContent(
    currentLanguage: AppLanguage,
    themeColors: ThemeColors,
    preferencesManager: PreferencesManager?,
    localItemCount: Int,
    replaceVaultPasswords: suspend (List<PasswordItem>) -> Unit,
    loadAllPasswords: suspend () -> List<PasswordItem>,
    modifier: Modifier = Modifier,
    scrollState: LazyListState = rememberLazyListState(),
    operationState: CloudOperationState? = null
) {
    val zh = currentLanguage == AppLanguage.CHINESE
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session = operationState ?: remember(scope) { CloudOperationState(scope) }
    var connectionLoaded by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(CloudConnection()) }
    var activeConnection by remember { mutableStateOf<CloudConnection?>(null) }
    var connectionError by remember { mutableStateOf<String?>(null) }

    var connectionExpanded by rememberSaveable { mutableStateOf(false) }
    var securityExpanded by rememberSaveable { mutableStateOf(false) }
    var detailsExpanded by rememberSaveable { mutableStateOf(false) }

    var pageStage by remember { mutableStateOf<CloudOperationStage?>(null) }
    fun isBusy() = session.stage != null || pageStage != null
    val busy = isBusy()
    val stage = session.stage ?: pageStage

    var statusText by session.statusText
    var statusIsError by session.statusIsError
    var statusWarnings by session.statusWarnings
    var showHistory by remember { mutableStateOf(false) }
    var selectedHistoryBackup by remember { mutableStateOf<VaultBackupSummary?>(null) }
    val passwordDialogState = remember { BackupPasswordDialogState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val supportsBiometric = remember(context) {
        BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }
    var activePrompt by remember { mutableStateOf<BiometricPrompt?>(null) }
    val authentication = remember { BackupAuthenticationSession() }
    var hasSavedPassword by remember { mutableStateOf(BiometricKeyStore.hasWrappedSyncKey(context)) }
    var autoUploadFrequency by remember {
        mutableStateOf(preferencesManager?.autoUploadFrequency ?: AutoUploadFrequency.OFF)
    }
    var autoUploadDialogVisible by remember { mutableStateOf(false) }
    var pendingAutoUploadFrequency by remember { mutableStateOf(AutoUploadFrequency.OFF) }
    var autoUploadPassword by remember { mutableStateOf("") }
    var autoUploadConsent by remember { mutableStateOf(false) }
    var autoUploadUsesBiometric by remember { mutableStateOf(false) }
    var autoUploadError by remember { mutableStateOf<String?>(null) }

    val useRealCloud = activeConnection != null
    val repo = remember(preferencesManager, context.applicationContext, activeConnection) {
        preferencesManager?.let { CloudSyncRepository(context.applicationContext, it, activeConnection) }
    }
    val lastCheck = session.lastCheck
    val snapshot = CloudSyncSnapshot(
        localItemCount = localItemCount,
        localVaultRevision = preferencesManager?.vaultRevision ?: 0L,
        localHasData = localItemCount > 0,
        cloudItemCount = lastCheck?.cloudItemCount,
        cloudVaultRevision = lastCheck?.cloudVaultRevision,
        cloudHasData = lastCheck?.cloudHasData ?: false
    )

    fun applySnapshot(value: CloudSyncSnapshot) {
        session.lastCheck = value
    }

    suspend fun fetchSnapshot(): Result<CloudSyncSnapshot> {
        val activeRepo = repo ?: return Result.failure(IllegalStateException(
            if (zh) "请先完成云端连接" else "Complete cloud connection first."
        ))
        return try {
            Result.success(activeRepo.fetchCloudSnapshot(localItemCount))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    fun refreshSnapshot() {
        if (isBusy()) return
        pageStage = CloudOperationStage.CHECKING
        statusIsError = false
        statusText = ""
        statusWarnings = emptyList()
        scope.launch {
            try {
                fetchSnapshot().onSuccess(::applySnapshot).onFailure {
                    statusIsError = true
                    statusText = cloudOperationFailureMessage(it, zh)
                }
            } finally {
                pageStage = null
            }
        }
    }

    fun resetAuthentication() {
        authentication.invalidate()
        val prompt = activePrompt
        activePrompt = null
        prompt?.cancelAuthentication()
        if (pageStage == CloudOperationStage.AUTHENTICATING) {
            pageStage = null
        }
    }

    fun authenticationFailed(message: String) {
        pageStage = null
        if (passwordDialogState.visible) passwordDialogState.errorMessage = message
        if (autoUploadDialogVisible) autoUploadError = message
    }

    fun unlockBackupPassword(onReady: (String) -> Unit) {
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        pageStage = CloudOperationStage.AUTHENTICATING
        val token = authentication.begin()
        scope.launch {
            val activity = context as? FragmentActivity
            val cipher = withContext(Dispatchers.IO) { BiometricKeyStore.getDecryptionCipher(context) }
            if (!authentication.isCurrent(token)) return@launch
            if (activity == null || cipher == null || !supportsBiometric) {
                authentication.claim(token)
                BiometricKeyStore.clear(context)
                hasSavedPassword = false
                passwordDialogState.usePassword()
                autoUploadUsesBiometric = false
                authenticationFailed(if (zh) "指纹凭据暂不可用，请输入备份密码。" else "Biometric credentials are unavailable. Enter the backup password.")
                return@launch
            }
            runCatching {
                activePrompt = AuthHelper.authenticateWithCipher(
                    activity = activity, cipher = cipher,
                    title = if (zh) "验证指纹" else "Verify biometrics",
                    subtitle = if (zh) "授权使用本机保护的备份密码" else "Authorize the protected backup password on this device",
                    negativeButtonText = if (zh) "取消" else "Cancel",
                    onSuccess = authenticated@ { authenticated ->
                        if (!authentication.claim(token)) return@authenticated
                        activePrompt = null
                        val password = BiometricKeyStore.unwrapStringWithCipher(context, authenticated)
                        if (password.isNullOrEmpty()) {
                            BiometricKeyStore.clear(context)
                            hasSavedPassword = false
                            passwordDialogState.usePassword()
                            autoUploadUsesBiometric = false
                            authenticationFailed(if (zh) "无法解锁备份密码，请手动输入。" else "Unable to unlock the backup password. Enter it manually.")
                        } else {
                            pageStage = null
                            onReady(password)
                        }
                    },
                    onError = failed@ { message ->
                        if (!authentication.claim(token)) return@failed
                        activePrompt = null
                        authenticationFailed(message)
                    }
                )
            }.onFailure {
                if (authentication.claim(token)) authenticationFailed(if (zh) "暂时无法启动指纹验证，请改用备份密码。" else "Unable to start biometrics. Use the backup password.")
            }
        }
    }

    fun savePasswordForBiometric(password: String, operationToken: Long) {
        if (!supportsBiometric || !authentication.isCurrent(operationToken) ||
            !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        val activity = context as? FragmentActivity ?: return
        pageStage = CloudOperationStage.AUTHENTICATING
        val token = authentication.begin()
        fun notSaved() {
            statusWarnings = statusWarnings + if (zh) "本次未启用指纹，下次仍可输入备份密码。" else "Biometrics were not enabled. You can enter the backup password next time."
            pageStage = null
        }
        scope.launch {
            val cipher = withContext(Dispatchers.IO) { BiometricKeyStore.getEncryptionCipher() }
            if (!authentication.isCurrent(token)) return@launch
            if (cipher == null) {
                authentication.claim(token)
                notSaved()
                return@launch
            }
            runCatching {
                activePrompt = AuthHelper.authenticateWithCipher(
                    activity = activity, cipher = cipher,
                    title = if (zh) "启用备份指纹确认" else "Enable biometric confirmation",
                    subtitle = if (zh) "以后上传和恢复时可用指纹确认" else "Use biometrics for future uploads and restores",
                    negativeButtonText = if (zh) "暂不启用" else "Not now",
                    onSuccess = authenticated@ { authenticated ->
                        if (!authentication.claim(token)) return@authenticated
                        activePrompt = null
                        runCatching { BiometricKeyStore.wrapStringWithCipher(context, authenticated, password) }
                            .onSuccess { hasSavedPassword = true; pageStage = null }
                            .onFailure { notSaved() }
                    },
                    onError = failed@ {
                        if (!authentication.claim(token)) return@failed
                        activePrompt = null
                        notSaved()
                    }
                )
            }.onFailure { if (authentication.claim(token)) notSaved() }
        }
    }

    fun runSync(backupPassword: String) {
        if (isBusy()) return
        val manager = preferencesManager ?: return
        val activeRepo = repo ?: return
        val operationToken = authentication.version
        val targetBackup = selectedHistoryBackup
        val isUpload = passwordDialogState.isUpload
        val confirmEmptyOverwrite = passwordDialogState.confirmEmptyOverwrite
        val saveForBiometric = passwordDialogState.manualEntry && passwordDialogState.saveForBiometric && supportsBiometric
        statusWarnings = emptyList()
        statusText = ""
        statusIsError = false
        var completed = false
        val job = session.start(restore = !isUpload) { updateStage ->
            try {
                val currentItems = if (isUpload) emptyList() else withContext(Dispatchers.IO) { loadAllPasswords() }
                val deviceId = manager.getOrCreateInstallationId()
                val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
                val entities = withContext(Dispatchers.Default) { currentItems.map { it.toPasswordEntity() } }
                updateStage(if (isUpload) CloudOperationStage.UPLOADING else CloudOperationStage.DOWNLOADING)
                if (isUpload) {
                    activeRepo.uploadEncryptedVault(
                        backupPassword = backupPassword, passwords = entities,
                        deviceId = deviceId, deviceName = deviceName,
                        userConfirmedEmptyOverwrite = confirmEmptyOverwrite,
                        loadPasswords = {
                            val latest = loadAllPasswords()
                            withContext(Dispatchers.Default) { latest.map { it.toPasswordEntity() } }
                        }
                    ).getOrThrow()
                } else {
                    val replace: suspend (List<PasswordEntity>) -> Unit = { restored ->
                        replaceVaultPasswords(restored.map { it.toPasswordItem() })
                    }
                    if (targetBackup != null) activeRepo.restoreBackup(
                        summary = targetBackup, backupPassword = backupPassword,
                        currentLocalPasswords = entities, deviceId = deviceId, deviceName = deviceName,
                        replaceLocalVault = replace
                    ).getOrThrow() else activeRepo.downloadAndRestoreVault(
                        backupPassword = backupPassword, currentLocalPasswords = entities,
                        deviceId = deviceId, deviceName = deviceName, replaceLocalVault = replace
                    ).getOrThrow()
                    statusWarnings = activeRepo.lastRestoreWarnings
                }
                updateStage(CloudOperationStage.FINALIZING)
                if (useRealCloud && targetBackup == null) {
                    // The completed write or restore has its own persisted checkpoint.
                    fetchSnapshot().onSuccess(::applySnapshot)
                }
                statusText = when {
                    isUpload -> if (zh) "加密备份已上传" else "Encrypted backup uploaded"
                    targetBackup != null -> if (zh) "历史备份已恢复到本机" else "History restored on this device"
                    else -> if (zh) "云端备份已恢复" else "Cloud backup restored"
                }
                completed = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                statusIsError = true
                statusText = cloudOperationFailureMessage(error, zh)
            }
        } ?: return
        passwordDialogState.finish()
        selectedHistoryBackup = null
        // A follow-up biometric prompt belongs to the current screen.
        if (saveForBiometric) scope.launch {
            job.join()
            if (completed) savePasswordForBiometric(backupPassword, operationToken)
        }
    }

    fun confirmSync() {
        if (isBusy()) return
        if (!passwordDialogState.manualEntry && hasSavedPassword) {
            unlockBackupPassword(::runSync)
        } else {
            passwordDialogState.passwordError()?.let {
                passwordDialogState.errorMessage = backupPasswordErrorMessage(it, zh)
                return
            }
            if (passwordDialogState.password.isEmpty()) {
                passwordDialogState.errorMessage = if (zh) "请输入备份密码。" else "Enter the backup password."
                return
            }
            runSync(passwordDialogState.password)
        }
    }

    fun prepareSync(upload: Boolean) {
        if (isBusy()) return
        selectedHistoryBackup = null
        statusWarnings = emptyList()
        if (!useRealCloud) {
            connectionExpanded = true
            statusIsError = true
            statusText = if (zh) "请先完成云端连接" else "Complete cloud connection first."
            return
        }
        pageStage = CloudOperationStage.CHECKING
        statusIsError = false
        statusText = ""
        scope.launch {
            try {
                fetchSnapshot().onSuccess { latest ->
                    applySnapshot(latest)
                    if (!upload && !latest.cloudHasData) {
                        statusIsError = true
                        statusText = if (zh) "云端还没有可恢复的备份" else "No cloud backup is available."
                    } else passwordDialogState.open(upload, hasSavedPassword && supportsBiometric)
                }.onFailure {
                    statusIsError = true
                    statusText = cloudOperationFailureMessage(it, zh)
                }
            } finally { pageStage = null }
        }
    }

    fun testConnection() {
        val manager = preferencesManager ?: return
        val candidate = draft.normalized()
        if (isBusy() || !candidate.isComplete) return
        val candidateRepo = CloudSyncRepository(context.applicationContext, manager, candidate)
        pageStage = CloudOperationStage.CHECKING
        statusIsError = false
        statusText = ""
        statusWarnings = emptyList()
        connectionError = null
        // A recreated screen can load a connection saved just before the previous screen left.
        session.lastCheck = null
        scope.launch {
            try {
                candidateRepo.verifyAndSaveConnection().getOrThrow()
                activeConnection = candidate
                draft = candidate
                autoUploadFrequency = manager.autoUploadFrequency
                connectionExpanded = false
                scrollState.scrollToItem(0)
                statusText = if (zh) "云端连接已验证并保存" else "Cloud connection verified and saved"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                connectionError = cloudOperationFailureMessage(error, zh)
            } finally {
                pageStage = null
            }
        }
    }

    fun disableAutomaticUpload() {
        AutomaticBackupKeyStore.clear(context)
        autoUploadFrequency = AutoUploadFrequency.OFF
        preferencesManager?.autoUploadFrequency = AutoUploadFrequency.OFF
        AutomaticBackupScheduler.reconcile(context, AutoUploadFrequency.OFF)
    }

    fun authorizeAutomaticUpload(backupPassword: String) {
        if (isBusy() || !autoUploadConsent) return
        val manager = preferencesManager ?: return
        val activeRepo = repo ?: return
        autoUploadError = null
        pageStage = CloudOperationStage.CHECKING
        autoUploadPassword = ""
        scope.launch {
            try {
                activeRepo.verifyBackupPassword(backupPassword).getOrThrow()
                withContext(Dispatchers.IO) {
                    VaultMutationGate.run {
                        if (!manager.hasVerifiedCloudConnection || manager.readCloudConnection() != activeConnection) {
                            throw CloudConnectionChangedException()
                        }
                        manager.syncSecurityMode = SyncSecurityMode.CONVENIENCE
                        AutomaticBackupKeyStore.save(context, backupPassword)
                        val previousFrequency = manager.autoUploadFrequency
                        manager.autoUploadFrequency = pendingAutoUploadFrequency
                        try {
                            AutomaticBackupScheduler.reconcile(context, pendingAutoUploadFrequency, replace = true)
                        } catch (error: Exception) {
                            manager.autoUploadFrequency = previousFrequency
                            if (previousFrequency == AutoUploadFrequency.OFF) AutomaticBackupKeyStore.clear(context)
                            throw error
                        }
                    }
                }
                autoUploadFrequency = pendingAutoUploadFrequency
                statusIsError = false
                statusText = if (zh) "自动上传已设为${autoUploadFrequencyLabel(pendingAutoUploadFrequency, true)}"
                    else "Automatic upload set to ${autoUploadFrequencyLabel(pendingAutoUploadFrequency, false)}"
                autoUploadDialogVisible = false
                autoUploadConsent = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                autoUploadError = cloudOperationFailureMessage(error, zh)
            } finally { pageStage = null }
        }
    }

    fun selectAutomaticUploadFrequency(frequency: AutoUploadFrequency) {
        if (frequency == AutoUploadFrequency.OFF) {
            disableAutomaticUpload()
            statusIsError = false
            statusText = if (zh) "自动上传已关闭，后台密钥已移除" else
                "Automatic upload is off and its background key was removed."
            return
        }
        if (!useRealCloud) {
            connectionExpanded = true
            statusIsError = true
            statusText = if (zh) "请先完成并测试云端连接" else "Complete and test the cloud connection first."
            return
        }
        if ((preferencesManager?.lastSyncedCloudVaultRevision ?: 0L) <= 0L) {
            statusIsError = true
            statusText = if (zh) "请先手动上传或恢复一次，确认本机与云端版本后再开启自动上传。" else
                "Upload or restore once to establish the current cloud version before enabling automatic uploads."
            return
        }
        pendingAutoUploadFrequency = frequency
        autoUploadPassword = ""
        autoUploadConsent = false
        autoUploadError = null
        autoUploadUsesBiometric = hasSavedPassword && supportsBiometric
        autoUploadDialogVisible = true
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                resetAuthentication()
                passwordDialogState.clearCredentials()
                autoUploadPassword = ""
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            resetAuthentication()
            passwordDialogState.finish()
            autoUploadPassword = ""
        }
    }

    LaunchedEffect(preferencesManager) {
        val manager = preferencesManager ?: return@LaunchedEffect
        val value = withContext(Dispatchers.IO) { manager.readCloudConnection() }
        draft = value
        activeConnection = value.takeIf { it.isComplete && manager.hasVerifiedCloudConnection }
        autoUploadFrequency = manager.autoUploadFrequency.takeIf { activeConnection != null } ?: AutoUploadFrequency.OFF
        connectionLoaded = true
    }

    if (preferencesManager == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (zh) "偏好设置尚未就绪" else "Preferences are not ready.")
        }
        return
    }

    val overviewAction = cloudOverviewAction(useRealCloud, snapshot.takeIf { lastCheck != null },
        preferencesManager.lastSyncedCloudVaultRevision)

    fun openConnection() {
        connectionExpanded = true
        val connectionIndex = if (isBusy() || statusText.isNotBlank()) 3 else 2
        scope.launch { scrollState.animateScrollToItem(connectionIndex) }
    }

    val bottomBarInset = LocalBottomBarInset.current
    LazyColumn(
        state = scrollState,
        modifier = modifier.fillMaxSize().background(themeColors.background),
        contentPadding = PaddingValues(
            start = Spacing20,
            end = Spacing20,
            top = Spacing20,
            bottom = Spacing20 + bottomBarInset
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing16)
    ) {
        item(key = "header", contentType = "header") {
            CloudHeader(zh = zh, themeColors = themeColors)
        }
        item(key = "overview", contentType = "hero") {
            CloudOverviewCard(
                zh = zh,
                themeColors = themeColors,
                action = overviewAction,
                localItemCount = localItemCount,
                cloudItemCount = snapshot.cloudItemCount,
                hasChecked = lastCheck != null,
                lastLocalSyncAt = preferencesManager.lastLocalSyncAt,
                busy = busy || !connectionLoaded,
                onRefresh = ::refreshSnapshot,
                onHistory = { showHistory = true },
                onPrimaryAction = {
                    when (overviewAction) {
                        CloudOverviewAction.CONFIGURE -> openConnection()
                        CloudOverviewAction.CHECK -> refreshSnapshot()
                        CloudOverviewAction.REVIEW_CLOUD, CloudOverviewAction.HISTORY -> showHistory = true
                    }
                }
            )
        }
        if (busy || statusText.isNotBlank()) {
            item(key = "progress", contentType = "status") {
                CloudProgressCard(
                    zh = zh,
                    themeColors = themeColors,
                    busy = busy,
                    stage = stage,
                    message = statusText,
                    isError = statusIsError,
                    warnings = statusWarnings
                )
            }
        }
        item(key = "connection", contentType = "disclosure") {
            CloudDisclosureCard(
                zh = zh,
                title = if (zh) "云端连接" else "Cloud Connection",
                summary = when {
                    !connectionLoaded -> if (zh) "正在读取配置" else "Loading settings"
                    activeConnection != null -> if (zh) "已验证 · ${activeConnection?.bucket.orEmpty()}" else "Verified · ${activeConnection?.bucket.orEmpty()}"
                    else -> if (zh) "需要完成设置" else "Setup required"
                },
                icon = Icons.Outlined.CloudDone,
                accent = themeColors.blue,
                expanded = connectionExpanded,
                onToggle = { connectionExpanded = !connectionExpanded },
                themeColors = themeColors
            ) { contentEnabled ->
                CloudConnectionEditor(
                    zh = zh,
                    themeColors = themeColors,
                    busy = busy || !contentEnabled,
                    endpoint = draft.endpoint,
                    onEndpointChange = { draft = draft.copy(endpoint = it); connectionError = null },
                    region = draft.region,
                    onRegionChange = { draft = draft.copy(region = it); connectionError = null },
                    bucket = draft.bucket,
                    onBucketChange = { draft = draft.copy(bucket = it); connectionError = null },
                    accessKey = draft.accessKey,
                    onAccessKeyChange = { draft = draft.copy(accessKey = it); connectionError = null },
                    secretKey = draft.secretKey,
                    onSecretKeyChange = { draft = draft.copy(secretKey = it); connectionError = null },
                    sessionToken = draft.sessionToken,
                    onSessionTokenChange = { draft = draft.copy(sessionToken = it); connectionError = null },
                    objectPrefix = draft.objectPrefix,
                    onObjectPrefixChange = { draft = draft.copy(objectPrefix = it); connectionError = null },
                    onUseTencentDefaults = {
                        val nextRegion = draft.region.ifBlank { "ap-guangzhou" }
                        draft = draft.copy(region = nextRegion, endpoint = "cos.$nextRegion.myqcloud.com")
                        connectionError = null
                    },
                    onTestConnection = ::testConnection,
                    canTest = connectionLoaded && draft.isComplete,
                    connectionError = connectionError
                )
            }
        }
        item(key = "security", contentType = "disclosure") {
            CloudDisclosureCard(
                zh = zh,
                title = if (zh) "安全与恢复" else "Security & Recovery",
                summary = if (hasSavedPassword) {
                    if (zh) "指纹确认 · 备份密码可用于换机恢复" else "Biometric confirmation · password recovery on a new device"
                } else {
                    if (zh) "独立备份密码 · 可启用指纹确认" else "Separate backup password · optional biometrics"
                },
                icon = Icons.Outlined.Security,
                accent = themeColors.success,
                expanded = securityExpanded,
                onToggle = { securityExpanded = !securityExpanded },
                themeColors = themeColors
            ) { contentEnabled ->
                CloudSecurityEditor(
                    zh = zh,
                    themeColors = themeColors,
                    hasSavedPassword = hasSavedPassword,
                    busy = busy || !contentEnabled,
                    onRemoveSavedPassword = {
                        if (!busy) {
                            BiometricKeyStore.clear(context)
                            hasSavedPassword = false
                        }
                    }
                )
                HorizontalDivider(color = themeColors.onSurfaceVariant.copy(alpha = 0.22f))
                AutomaticUploadEditor(
                    zh = zh,
                    themeColors = themeColors,
                    frequency = autoUploadFrequency,
                    onFrequencyChange = ::selectAutomaticUploadFrequency,
                    enabled = !busy && contentEnabled,
                    lastRunAt = preferencesManager.lastAutoUploadAt,
                    lastStatus = preferencesManager.lastAutoUploadStatus,
                    lastMessage = preferencesManager.lastAutoUploadMessage
                )
            }
        }
        if (useRealCloud) {
            item(key = "details", contentType = "disclosure") {
                CloudDisclosureCard(
                    zh = zh,
                    title = if (zh) "手动备份操作" else "Manual backup actions",
                    summary = if (zh) "上传或恢复最新版本" else "Upload or restore the latest version",
                    icon = Icons.Outlined.Info,
                    accent = themeColors.primary,
                    expanded = detailsExpanded,
                    onToggle = { detailsExpanded = !detailsExpanded },
                    themeColors = themeColors
                ) { contentEnabled ->
                    OutlinedButton(
                        onClick = { prepareSync(upload = true) },
                        enabled = contentEnabled && !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.CloudUpload, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (zh) "上传备份" else "Upload backup")
                    }
                    OutlinedButton(
                        onClick = { prepareSync(upload = false) },
                        enabled = contentEnabled && !busy && (lastCheck == null || snapshot.cloudHasData),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.CloudDownload, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (zh) "恢复当前云端版本" else "Restore current cloud version")
                    }
                }
            }
        }
        item(key = "footer", contentType = "footer") {
            Text(
                text = if (zh) {
                    if (autoUploadFrequency == AutoUploadFrequency.OFF) "本机完整记录只会在你确认上传或恢复后读取。" else
                        "启用自动上传后，系统仅在网络、电量和存储条件允许时于所选周期附近读取并加密上传。"
                } else {
                    if (autoUploadFrequency == AutoUploadFrequency.OFF) "The full vault is read only after you confirm an upload or restore." else
                        "When enabled, Android reads and encrypts the vault near the selected interval when system constraints allow."
                },
                style = MaterialTheme.typography.bodySmall,
                color = themeColors.muted,
                modifier = Modifier.padding(horizontal = Spacing12, vertical = Spacing12)
            )
        }
    }

    if (showHistory && repo != null) {
        BackupHistorySheet(repository = repo, cloudAvailable = useRealCloud, zh = zh,
            onDismiss = { showHistory = false },
            onSelect = { summary ->
                selectedHistoryBackup = summary
                statusWarnings = emptyList()
                statusIsError = false
                showHistory = false
                passwordDialogState.open(upload = false, hasSavedPassword = hasSavedPassword && supportsBiometric)
            })
    }
    BackupPasswordDialog(
        state = passwordDialogState, selectedBackup = selectedHistoryBackup, zh = zh,
        themeColors = themeColors, busy = busy, stage = stage,
        localHasData = snapshot.localHasData, cloudHasData = snapshot.cloudHasData,
        hasSavedPassword = hasSavedPassword, supportsBiometric = supportsBiometric,
        onConfirm = ::confirmSync
    )

    if (autoUploadDialogVisible) {
        AlertDialog(
            onDismissRequest = { if (!busy) {
                autoUploadDialogVisible = false
                autoUploadPassword = ""
                autoUploadConsent = false
                autoUploadError = null
            } },
            icon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
            title = { Text(if (zh) "授权自动加密上传" else "Authorize automatic encrypted uploads") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing12)) {
                    Text(
                        if (zh) "后台无法弹出指纹窗口。启用后，备份密码会由本设备密钥加密保存，供后台加密上传；关闭后会移除这份授权。" else
                            "Background tasks cannot show a biometric prompt. Enabling this stores a separate device-encrypted copy of your backup password for unattended uploads. Turning it off removes that authorization.",
                        style = MaterialTheme.typography.bodySmall, color = themeColors.onSurfaceVariant
                    )
                    if (autoUploadUsesBiometric) {
                        Text(if (zh) "确认后使用指纹授权，不需要再次输入备份密码。" else
                            "Confirm with biometrics; your backup password does not need to be entered again.", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { autoUploadUsesBiometric = false; autoUploadError = null }, enabled = !busy) {
                            Text(if (zh) "改用备份密码" else "Use backup password")
                        }
                    } else {
                        OutlinedTextField(
                            value = autoUploadPassword, onValueChange = { autoUploadPassword = it; autoUploadError = null },
                            modifier = Modifier.fillMaxWidth(), label = { Text(if (zh) "备份密码" else "Backup password") },
                            singleLine = true, enabled = !busy,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Checkbox(checked = autoUploadConsent, onCheckedChange = { autoUploadConsent = it }, enabled = !busy)
                        Text(if (zh) "允许后台无需再次指纹确认执行加密上传。" else
                            "Allow encrypted uploads in the background without another biometric prompt.",
                            style = MaterialTheme.typography.bodySmall, color = themeColors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp))
                    }
                    autoUploadError?.let { Text(it, color = themeColors.error, style = MaterialTheme.typography.bodySmall) }
                    if (busy) LoadingIndicator(stageLabel(stage, zh), compact = true)
                }
            },
            confirmButton = {
                Button(enabled = !busy && autoUploadConsent && (autoUploadUsesBiometric || autoUploadPassword.isNotEmpty()),
                    onClick = {
                        if (autoUploadUsesBiometric) unlockBackupPassword(::authorizeAutomaticUpload)
                        else authorizeAutomaticUpload(autoUploadPassword)
                    }) { Text(if (zh) "授权并启用" else "Authorize & enable") }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = {
                    autoUploadDialogVisible = false
                    autoUploadPassword = ""
                    autoUploadConsent = false
                    autoUploadError = null
                }) { Text(if (zh) "取消" else "Cancel") }
            }
        )
    }
}

