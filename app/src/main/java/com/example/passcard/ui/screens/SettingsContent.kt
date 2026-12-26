package com.example.passcard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import com.example.passcard.BuildConfig
import com.example.passcard.ui.components.ChangingLabel
import com.example.passcard.ui.components.DropdownOption
import com.example.passcard.ui.components.InlineDisclosure
import com.example.passcard.ui.components.InlineSettingPicker
import com.example.passcard.ui.components.LocalBottomBarInset
import com.example.passcard.ui.components.SectionTitle
import com.example.passcard.ui.components.SettingItem
import com.example.passcard.ui.components.SettingToggleItem
import com.example.passcard.ui.components.SettingsGroupCard
import com.example.passcard.ui.components.SettingsGroupDivider
import com.example.passcard.ui.components.VaultProtectionCard
import com.example.passcard.ui.theme.LocalThemeColors
import com.example.passcard.ui.theme.Spacing10
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing20
import com.example.passcard.ui.theme.Spacing24
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.util.PreferencesManager

private enum class SettingsPicker { THEME, LANGUAGE, AUTO_LOCK, CLIPBOARD }

@Composable
fun SettingsContent(
    currentLanguage: AppLanguage,
    preferencesManager: PreferencesManager?,
    biometricEnabled: Boolean,
    onBiometricEnabledChange: (Boolean) -> Unit,
    onNavigateToImport: () -> Unit,
    onNavigateToExport: () -> Unit,
    currentTheme: String,
    currentThemeLabel: String,
    themeOptions: List<DropdownOption>,
    onThemeSelected: (DropdownOption, Offset) -> Unit,
    languageOptions: List<DropdownOption>,
    onLanguageSelected: (DropdownOption) -> Unit,
    onNavigateToHelp: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToMasterPassword: () -> Unit = {},
    onNavigateToRandomPassword: () -> Unit = {},
    trashedCount: Int = 0,
    onNavigateToTrash: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    isPageActive: Boolean = true
) {
    val themeColors = LocalThemeColors.current
    val isZh = currentLanguage == AppLanguage.CHINESE
    val hasMasterPassword = preferencesManager?.hasMasterPassword == true
    var openPicker by remember { mutableStateOf<SettingsPicker?>(null) }
    fun togglePicker(picker: SettingsPicker) {
        openPicker = if (openPicker == picker) null else picker
    }
    LaunchedEffect(hasMasterPassword) {
        if (!hasMasterPassword && openPicker == SettingsPicker.AUTO_LOCK) {
            openPicker = null
        }
    }
    LaunchedEffect(isPageActive) {
        if (!isPageActive) {
            openPicker = null
        }
    }
    BackHandler(enabled = isPageActive && openPicker != null) { openPicker = null }

    var soundEnabled by remember { mutableStateOf(preferencesManager?.soundEnabled ?: true) }
    var clipboardClearEnabled by remember { mutableStateOf(preferencesManager?.clipboardClearEnabled ?: false) }
    var clipboardClearDelay by remember { mutableIntStateOf(preferencesManager?.clipboardClearDelay ?: 30) }
    var autoLockDelaySeconds by remember { mutableIntStateOf(preferencesManager?.autoLockDelaySeconds ?: 30) }

    val autoLockDelayOptions = listOf(
        0 to (if (isZh) "立即" else "Immediately"),
        15 to (if (isZh) "15 秒" else "15 sec"),
        30 to (if (isZh) "30 秒" else "30 sec"),
        60 to (if (isZh) "1 分钟" else "1 min"),
        300 to (if (isZh) "5 分钟" else "5 min")
    )
    val currentAutoLockLabel = autoLockDelayOptions
        .firstOrNull { it.first == autoLockDelaySeconds }
        ?.second
        ?: (if (isZh) "30 秒" else "30 sec")

    val clipboardDelayOptions = listOf(
        15 to (if (isZh) "15 秒" else "15 sec"),
        30 to (if (isZh) "30 秒" else "30 sec"),
        60 to (if (isZh) "1 分钟" else "1 min"),
        300 to (if (isZh) "5 分钟" else "5 min")
    )
    val currentDelayLabel = clipboardDelayOptions.firstOrNull { it.first == clipboardClearDelay }?.second
        ?: (if (isZh) "${clipboardClearDelay} 秒" else "${clipboardClearDelay} sec")

    val bottomBarInset = LocalBottomBarInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(
                start = Spacing20,
                end = Spacing20,
                top = Spacing20,
                bottom = Spacing20 + bottomBarInset
            ),
        verticalArrangement = Arrangement.spacedBy(Spacing24)
    ) {
        ChangingLabel(
            text = if (isZh) "设置" else "Settings",
            style = MaterialTheme.typography.headlineLarge,
            color = themeColors.onBackground
        )

        // Group 1: Vault — blue / green security tones
        Column(verticalArrangement = Arrangement.spacedBy(Spacing10)) {
            SectionTitle(title = if (isZh) "保险库" else "Vault", colors = themeColors)
            VaultProtectionCard(
                hasMasterPassword = hasMasterPassword,
                biometricEnabled = biometricEnabled,
                autoLockLabel = currentAutoLockLabel,
                isZh = isZh,
                onClick = onNavigateToMasterPassword,
                colors = themeColors
            )
            SettingsGroupCard(colors = themeColors) {
                SettingItem(
                    icon = Icons.Outlined.Shield,
                    label = if (isZh) "主密码" else "Master Password",
                    trailingText = if (hasMasterPassword) {
                        if (isZh) "已设置" else "Set"
                    } else {
                        if (isZh) "未设置" else "Not set"
                    },
                    trailingTextColor = if (hasMasterPassword) themeColors.success else themeColors.warning,
                    onClick = onNavigateToMasterPassword,
                    iconColor = themeColors.blue,
                    colors = themeColors,
                    grouped = true
                )
                if (hasMasterPassword) {
                    SettingsGroupDivider(colors = themeColors)
                    SettingToggleItem(
                        icon = Icons.Outlined.Fingerprint,
                        label = if (isZh) "生物识别解锁" else "Biometric unlock",
                        checked = biometricEnabled,
                        onCheckedChange = onBiometricEnabledChange,
                        iconColor = themeColors.success,
                        activeTrackColor = themeColors.success,
                        colors = themeColors,
                        grouped = true
                    )
                }
            }
        }

        // Group 2: App Settings — brand primary & calm cyan tones
        Column(verticalArrangement = Arrangement.spacedBy(Spacing10)) {
            SectionTitle(title = if (isZh) "应用设置" else "App Settings", colors = themeColors)
            SettingsGroupCard(colors = themeColors) {
                InlineSettingPicker(
                    icon = Icons.Outlined.DarkMode,
                    iconColor = themeColors.primary,
                    label = if (isZh) "主题外观" else "Theme",
                    valueLabel = currentThemeLabel,
                    selectedValue = currentTheme,
                    options = themeOptions,
                    expanded = openPicker == SettingsPicker.THEME,
                    isZh = isZh,
                    onToggle = { togglePicker(SettingsPicker.THEME) },
                    onSelectedAt = { option, origin ->
                        openPicker = null
                        onThemeSelected(option, origin)
                    }
                )
                SettingsGroupDivider(colors = themeColors)
                InlineSettingPicker(
                    icon = Icons.Outlined.Language,
                    iconColor = themeColors.primary,
                    label = AppStrings.languageLabel(currentLanguage),
                    valueLabel = currentLanguage.displayName,
                    selectedValue = currentLanguage.name,
                    options = languageOptions,
                    expanded = openPicker == SettingsPicker.LANGUAGE,
                    isZh = isZh,
                    onToggle = { togglePicker(SettingsPicker.LANGUAGE) },
                    onSelected = {
                        openPicker = null
                        onLanguageSelected(it)
                    }
                )
                SettingsGroupDivider(colors = themeColors)
                SettingItem(
                    icon = Icons.Outlined.Password,
                    label = if (isZh) "随机密码" else "Random Password",
                    trailingText = preferencesManager?.randomPasswordSpec?.length?.let { length ->
                        if (isZh) "${length} 位" else "$length chars"
                    },
                    onClick = onNavigateToRandomPassword,
                    iconColor = themeColors.cyan,
                    colors = themeColors,
                    grouped = true
                )
                SettingsGroupDivider(colors = themeColors)
                SettingToggleItem(
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    label = if (isZh) "声音反馈" else "Sound Feedback",
                    checked = soundEnabled,
                    onCheckedChange = {
                        soundEnabled = it
                        preferencesManager?.soundEnabled = it
                    },
                    iconColor = themeColors.cyan,
                    colors = themeColors,
                    grouped = true
                )
            }
        }

        // Group 3: Security & privacy — calm steel-blue & cyan tones
        Column(verticalArrangement = Arrangement.spacedBy(Spacing10)) {
            SectionTitle(title = if (isZh) "安全与隐私" else "Security & privacy", colors = themeColors)
            SettingsGroupCard(colors = themeColors) {
                if (hasMasterPassword) {
                    InlineSettingPicker(
                        icon = Icons.Outlined.Lock,
                        iconColor = themeColors.blue,
                        label = if (isZh) "自动锁定" else "Auto Lock",
                        valueLabel = currentAutoLockLabel,
                        selectedValue = autoLockDelaySeconds.toString(),
                        options = autoLockDelayOptions.map { (seconds, text) -> DropdownOption(text, seconds.toString()) },
                        expanded = openPicker == SettingsPicker.AUTO_LOCK,
                        isZh = isZh,
                        onToggle = { togglePicker(SettingsPicker.AUTO_LOCK) },
                        onSelected = {
                            openPicker = null
                            autoLockDelaySeconds = it.value.toInt()
                            preferencesManager?.autoLockDelaySeconds = autoLockDelaySeconds
                        }
                    )
                } else {
                    SettingItem(
                        icon = Icons.Outlined.Lock,
                        label = if (isZh) "自动锁定" else "Auto Lock",
                        trailingText = if (isZh) "需先设置主密码" else "Set master password",
                        trailingTextColor = themeColors.warning,
                        onClick = {
                            openPicker = null
                            onNavigateToMasterPassword()
                        },
                        iconColor = themeColors.blue,
                        colors = themeColors,
                        grouped = true
                    )
                }
                SettingsGroupDivider(colors = themeColors)
                SettingToggleItem(
                    icon = Icons.Outlined.ContentPaste,
                    label = if (isZh) "自动清除剪贴板" else "Auto-clear Clipboard",
                    checked = clipboardClearEnabled,
                    onCheckedChange = {
                        if (openPicker == SettingsPicker.CLIPBOARD) openPicker = null
                        clipboardClearEnabled = it
                        preferencesManager?.clipboardClearEnabled = it
                    },
                    iconColor = themeColors.blue,
                    colors = themeColors,
                    grouped = true
                )
                InlineDisclosure(clipboardClearEnabled) {
                    Column {
                        SettingsGroupDivider(colors = themeColors)
                        InlineSettingPicker(
                            icon = Icons.Outlined.Timer,
                            iconColor = themeColors.cyan,
                            label = if (isZh) "清除延迟" else "Clear Delay",
                            valueLabel = currentDelayLabel,
                            selectedValue = clipboardClearDelay.toString(),
                            options = clipboardDelayOptions.map { (seconds, text) -> DropdownOption(text, seconds.toString()) },
                            expanded = openPicker == SettingsPicker.CLIPBOARD,
                            isZh = isZh,
                            onToggle = { togglePicker(SettingsPicker.CLIPBOARD) },
                            onSelected = {
                                openPicker = null
                                clipboardClearDelay = it.value.toInt()
                                preferencesManager?.clipboardClearDelay = clipboardClearDelay
                            }
                        )
                    }
                }
            }
            InlineDisclosure(clipboardClearEnabled) {
                Text(
                    text = if (isZh) "到期后清理仍匹配本应用复制标记的内容；在后台时，返回应用后补清理。"
                    else "Clears matching items copied here when due. Cleanup resumes when you return from the background.",
                    style = MaterialTheme.typography.bodySmall,
                    color = themeColors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing10)
                )
            }
        }

        // Group 4: Data Management — cyan & blue utility tones
        Column(verticalArrangement = Arrangement.spacedBy(Spacing10)) {
            SectionTitle(title = if (isZh) "数据管理" else "Data Management", colors = themeColors)
            SettingsGroupCard(colors = themeColors) {
                SettingItem(
                    icon = Icons.Outlined.Upload,
                    label = if (isZh) "导出密码" else "Export Passwords",
                    onClick = onNavigateToExport,
                    iconColor = themeColors.cyan,
                    colors = themeColors,
                    grouped = true
                )
                SettingsGroupDivider(colors = themeColors)
                SettingItem(
                    icon = Icons.Outlined.Download,
                    label = if (isZh) "导入密码" else "Import Passwords",
                    onClick = onNavigateToImport,
                    iconColor = themeColors.blue,
                    colors = themeColors,
                    grouped = true
                )
                SettingsGroupDivider(colors = themeColors)
                SettingItem(
                    icon = Icons.Outlined.DeleteOutline,
                    label = if (isZh) "回收站" else "Trash",
                    trailingText = if (trashedCount > 0) {
                        if (isZh) "$trashedCount 项" else "$trashedCount"
                    } else {
                        if (isZh) "空" else "Empty"
                    },
                    onClick = onNavigateToTrash,
                    iconColor = if (trashedCount > 0) themeColors.warning else themeColors.onSurfaceVariant,
                    colors = themeColors,
                    grouped = true
                )
            }
        }

        // Group 5: More — calm neutral slate tones
        Column(verticalArrangement = Arrangement.spacedBy(Spacing10)) {
            SectionTitle(title = if (isZh) "更多" else "More", colors = themeColors)
            SettingsGroupCard(colors = themeColors) {
                SettingItem(
                    icon = Icons.AutoMirrored.Outlined.HelpOutline,
                    label = if (isZh) "使用帮助" else "Help",
                    onClick = onNavigateToHelp,
                    iconColor = themeColors.onSurfaceVariant,
                    colors = themeColors,
                    grouped = true
                )
                SettingsGroupDivider(colors = themeColors)
                SettingItem(
                    icon = Icons.Outlined.Lock,
                    label = if (isZh) "隐私条款" else "Privacy Policy",
                    onClick = onNavigateToPrivacy,
                    iconColor = themeColors.onSurfaceVariant,
                    colors = themeColors,
                    grouped = true
                )
                SettingsGroupDivider(colors = themeColors)
                SettingItem(
                    icon = Icons.Outlined.Info,
                    label = if (isZh) "关于" else "About",
                    onClick = onNavigateToAbout,
                    iconColor = themeColors.onSurfaceVariant,
                    colors = themeColors,
                    grouped = true
                )
            }
        }

        Text(
            text = "PassCard v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = themeColors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing4, bottom = Spacing12)
        )
    }
}
