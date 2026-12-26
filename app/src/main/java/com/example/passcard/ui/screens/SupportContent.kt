package com.example.passcard.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.passcard.BuildConfig
import com.example.passcard.R
import com.example.passcard.ui.components.PressableScale
import com.example.passcard.ui.theme.IconBgBlue
import com.example.passcard.ui.theme.IconBgCyan
import com.example.passcard.ui.theme.IconBgGray
import com.example.passcard.ui.theme.IconBgGreen
import com.example.passcard.ui.theme.IconBgOrange
import com.example.passcard.ui.theme.IconBgPurple
import com.example.passcard.ui.theme.IconBgRed
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.Radius10
import com.example.passcard.ui.theme.Radius12
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Radius24
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.ui.theme.Spacing6
import com.example.passcard.ui.theme.Spacing8
import com.example.passcard.ui.theme.Spacing10
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing14
import com.example.passcard.ui.theme.Spacing16
import com.example.passcard.ui.theme.Spacing20
import com.example.passcard.ui.theme.Spacing24
import com.example.passcard.ui.theme.ThemeColors
import com.example.passcard.ui.theme.appleSurface
import com.example.passcard.ui.theme.rememberThemeColors
import kotlinx.coroutines.delay

private const val USER_COMMUNITY_GROUP_ID = "1039889570"

@Composable
fun HelpContent(
    currentLanguage: AppLanguage,
    onBack: () -> Unit,
    onNavigateToSearchHelp: () -> Unit,
    onNavigateToCloudBackupHelp: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState()
) {
    val themeColors = rememberThemeColors()
    val isZh = currentLanguage == AppLanguage.CHINESE
    val helpItems = if (isZh) {
        listOf(
            HelpEntry("添加密码", "点击底部导航栏的 + 按钮添加新的密码记录。", Icons.Outlined.Add, IconBgPurple),
            HelpEntry("查看密码", "在密码列表中点击任意条目，查看或进入编辑详情。", Icons.Outlined.Visibility, IconBgBlue),
            HelpEntry("复制密码", "点击列表右侧的复制按钮，或在详情中复制密码。空密码不会触发复制。", Icons.Outlined.ContentCopy, IconBgGreen),
            HelpEntry("编辑密码", "进入条目后修改名称、账号、密码、分类和备注。", Icons.Outlined.Edit, IconBgOrange),
            HelpEntry("删除密码", "删除的记录会先移入回收站并保留 30 天，可在「设置 → 回收站」中恢复或彻底清除。", Icons.Outlined.Delete, IconBgRed),
            HelpEntry("分类管理", "在编辑页选择或添加分类。搜索与分类可同时使用；未分类条目也可单独筛选。", Icons.Outlined.Category, IconBgCyan),
            HelpEntry("主题切换", "在设置中选择浅色、深色或跟随系统。", Icons.Outlined.DarkMode, IconBgGray)
        )
    } else {
        listOf(
            HelpEntry("Add Password", "Tap the + button in the bottom bar to add a new record.", Icons.Outlined.Add, IconBgPurple),
            HelpEntry("View Password", "Tap any password item to view or edit details.", Icons.Outlined.Visibility, IconBgBlue),
            HelpEntry("Copy Password", "Tap the copy button on a list item or copy in details. Empty passwords cannot be copied.", Icons.Outlined.ContentCopy, IconBgGreen),
            HelpEntry("Edit Password", "Open an item to edit name, account, password, category, and notes.", Icons.Outlined.Edit, IconBgOrange),
            HelpEntry("Delete Password", "Deleted records move to Trash for 30 days and can be restored or permanently removed in Settings → Trash.", Icons.Outlined.Delete, IconBgRed),
            HelpEntry("Categories", "Choose or add a category in the editor. Combine search with category filters, including Uncategorized.", Icons.Outlined.Category, IconBgCyan),
            HelpEntry("Theme", "Choose light, dark, or system theme in settings.", Icons.Outlined.DarkMode, IconBgGray)
        )
    }

    SupportScaffold(
        title = if (isZh) "使用帮助" else "Help",
        onBack = onBack,
        backContentDescription = if (isZh) "返回" else "Back",
        themeColors = themeColors,
        modifier = modifier,
        scrollState = scrollState
    ) {
        HelpItem(
            entry = HelpEntry(
                title = if (isZh) "云同步与加密备份" else "Cloud Sync & Encrypted Backup",
                description = if (isZh) "了解备份密码、指纹授权、历史恢复和云端配置。" else "Learn backup passwords, biometric authorization, history restore, and cloud setup.",
                icon = Icons.Outlined.CloudDone,
                iconColor = IconBgBlue
            ),
            themeColors = themeColors,
            onClick = onNavigateToCloudBackupHelp
        )
        HelpItem(
            entry = HelpEntry(
                title = if (isZh) "搜索密码" else "Search Passwords",
                description = if (isZh) "了解搜索结果优先级和 /t 字段检索语法。" else "Learn result priority and /t field search syntax.",
                icon = Icons.Outlined.Search,
                iconColor = IconBgPurple
            ),
            themeColors = themeColors,
            onClick = onNavigateToSearchHelp
        )
        helpItems.forEach { entry ->
            HelpItem(entry = entry, themeColors = themeColors)
        }
    }
}

@Composable
fun SearchHelpContent(
    currentLanguage: AppLanguage,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = rememberThemeColors()
    val isZh = currentLanguage == AppLanguage.CHINESE

    SupportScaffold(
        title = if (isZh) "搜索密码" else "Search Passwords",
        onBack = onBack,
        backContentDescription = if (isZh) "返回" else "Back",
        themeColors = themeColors,
        modifier = modifier
    ) {
        PrivacySection(
            title = if (isZh) "搜索范围与相关性排序" else "Search scope and relevance",
            content = if (isZh) {
                "搜索覆盖整个保险库并保留当前分类筛选，结果按相关性自动排序。字段权重依次为名称、网址域名、账号/邮箱/手机、分类、自定义字段与备注；同一字段内优先完全匹配、开头匹配和词边界匹配，支持空格多词组合、英文缩写、轻度拼写容错以及中文拼音/首字母检索（Android 10 及以上）。置顶记录在同相关性下优先显示。"
            } else {
                "Search covers your entire vault within the selected category and ranks results by relevance across name, website domain, account/email/phone, category, custom fields, and notes. Exact, prefix, and word-boundary matches rank highest, with support for multi-word queries, acronyms, light typo tolerance, and Chinese Pinyin on Android 10+. Pinned items break ties within the same relevance tier."
            },
            themeColors = themeColors
        )
        PrivacySection(
            title = if (isZh) "字段检索" else "Field Search",
            content = if (isZh) {
                "点击搜索框展开名称、账号、邮箱、网址或备注标签即可限定搜索范围，再次点击已选标签可以移除。也可以用 /t 字段 关键词 查找其他字段，例如 /t 手机 138、/t 分类 工作 或 /t 密码 关键词。"
            } else {
                "Tap the search box to reveal Name, Account, Email, Website, or Note chips to narrow your search. Tap a selected chip again to remove it. You can also use /t field keyword for any field, such as /t phone 138, /t category Work, or /t password keyword."
            },
            themeColors = themeColors
        )
        PrivacySection(
            title = if (isZh) "隐私保护" else "Privacy Protection",
            content = if (isZh) {
                "为避免意外暴露密码片段，全局搜索不会匹配密码明文；仅在使用 /t 密码 关键词 限定密码范围时才会检索，且列表只提示“匹配密码”，不会额外明文展示密码或自定义字段内容。"
            } else {
                "To avoid exposing password fragments, global search excludes plaintext passwords. Password matching only runs when explicitly scoped with /t password keyword, and results only show a generic match hint without revealing password or custom field values."
            },
            themeColors = themeColors
        )
    }
}

@Composable
fun CloudBackupHelpContent(
    currentLanguage: AppLanguage,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = rememberThemeColors()
    val isZh = currentLanguage == AppLanguage.CHINESE

    SupportScaffold(
        title = if (isZh) "云同步与加密备份" else "Cloud Sync & Encrypted Backup",
        onBack = onBack,
        backContentDescription = if (isZh) "返回" else "Back",
        themeColors = themeColors,
        modifier = modifier
    ) {
        CloudHelpDiagram(currentLanguage = currentLanguage, themeColors = themeColors)
        PrivacySection(
            title = if (isZh) "需要先完成云端配置" else "Cloud Configuration Is Required",
            content = if (isZh) {
                "云同步只连接你填写的真实 S3 兼容对象存储。Endpoint、Bucket、Access Key 和 Secret Key 未填写完整时，同步按钮不会执行上传或下载。"
            } else {
                "Cloud sync only connects to the real S3-compatible storage you configure. Upload and download stay disabled until Endpoint, Bucket, Access Key, and Secret Key are complete."
            },
            themeColors = themeColors
        )
        PrivacySection(
            title = if (isZh) "单独设置备份密码" else "Set A Separate Backup Password",
            content = if (isZh) {
                "首次备份时单独设置并确认备份密码。密码仅在本机派生密钥，云端只保存密文。可在本机开启生物识别授权，之后用指纹等系统生物识别取用保存的备份密码。换机或重装后，需要输入备份时使用的密码；忘记密码将无法解密备份。"
            } else {
                "Set and confirm a separate backup password for the first backup. It derives the encryption key on this device; the cloud stores ciphertext only. Enable biometric authorization to use the saved password on this device. After changing devices or reinstalling, enter the password used for that backup. A forgotten password cannot decrypt the backup."
            },
            themeColors = themeColors
        )
        PrivacySection(
            title = if (isZh) "历史恢复与后台备份" else "History Restore And Background Backup",
            content = if (isZh) {
                "历史备份可选择本机保护副本或云端已提交版本；本机历史可离线使用。恢复前会先保存当前记录，历史恢复只替换本机数据。后台自动备份需要单独授权在本机加密保存备份密码，不会在后台弹出指纹验证；关闭自动备份可撤销这份授权。"
            } else {
                "Choose a local protection copy or committed cloud version in Backup history. Local history works offline. A restore first saves the current records and changes only this device. Automatic backup requires separate consent to store an encrypted backup password for unattended use. It cannot show a biometric prompt in the background; disable automatic backup to revoke that authorization."
            },
            themeColors = themeColors
        )
        PrivacySection(
            title = if (isZh) "建议使用 STS 临时密钥" else "Prefer STS Temporary Credentials",
            content = if (isZh) {
                "如果云服务支持，优先使用权限受限、可过期的 STS 临时密钥。长期 SecretKey 建议只用于个人受限子账号，并避免赋予删除整个 Bucket 的权限。"
            } else {
                "Use restricted, expiring STS credentials when your provider supports them. Permanent SecretKeys should be limited to personal restricted accounts and should not grant broad bucket deletion permissions."
            },
            themeColors = themeColors
        )
    }
}

@Composable
fun PrivacyContent(
    currentLanguage: AppLanguage,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = rememberThemeColors()
    val isZh = currentLanguage == AppLanguage.CHINESE
    val sections = if (isZh) {
        listOf(
            "数据收集" to "我们只在应用功能需要时保存必要信息，不会收集你的密码或敏感个人信息。",
            "本地存储" to "密码数据保存在你的设备本地。启用云同步时，云端只保存加密后的备份文件。",
            "加密保护" to "本地数据库和云端备份均使用加密保护，备份密码不会上传到云端。本机保存的备份密码由 Android Keystore 保护，生物识别仅用于授权取用。",
            "第三方访问" to "我们不会与任何第三方分享你的个人信息。",
            "数据权利" to "你可以随时删除本地数据，也可以手动清理云端备份。",
            "政策更新" to "我们可能会不时更新隐私条款，重要变更会在应用内提示。"
        )
    } else {
        listOf(
            "Data Collection" to "We store only the minimum information needed for app functionality. We do not collect your passwords or sensitive personal data.",
            "Local Storage" to "Password data is stored locally on your device. When cloud sync is enabled, the cloud only stores encrypted backup files.",
            "Encryption" to "The local database and cloud backups are encrypted. Backup passwords are never uploaded. Android Keystore protects a saved backup password on this device; biometric authentication authorizes its use.",
            "Third Party Access" to "We do not share your personal information with any third parties.",
            "Data Rights" to "You can delete local data at any time and manually remove cloud backups.",
            "Policy Updates" to "We may update this policy from time to time. Important changes will be shown inside the app."
        )
    }

    SupportScaffold(
        title = if (isZh) "隐私条款" else "Privacy Policy",
        onBack = onBack,
        backContentDescription = if (isZh) "返回" else "Back",
        themeColors = themeColors,
        modifier = modifier
    ) {
        sections.forEach { (sectionTitle, content) ->
            PrivacySection(title = sectionTitle, content = content, themeColors = themeColors)
        }
    }
}

@Composable
fun AboutContent(
    currentLanguage: AppLanguage,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = rememberThemeColors()
    val isZh = currentLanguage == AppLanguage.CHINESE
    val features = if (isZh) {
        listOf(
            "SQLCipher 本地数据库加密",
            "生物识别解锁",
            "加密 Vault 备份",
            "CSV / JSON 导入导出",
            "分类、搜索与随机密码工具"
        )
    } else {
        listOf(
            "SQLCipher local database encryption",
            "Biometric unlock",
            "Encrypted vault backup",
            "CSV / JSON import and export",
            "Categories, search, and random password tools"
        )
    }

    SupportScaffold(
        title = if (isZh) "关于" else "About",
        onBack = onBack,
        backContentDescription = if (isZh) "返回" else "Back",
        themeColors = themeColors,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .appleSurface(colors = themeColors, radius = Radius24)
                .padding(Spacing24),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(Radius24))
                    .background(themeColors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.mipmap.passcard_launcher_foreground),
                    contentDescription = if (isZh) "PassCard 图标" else "PassCard icon",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(Spacing8)
                )
            }
            Spacer(modifier = Modifier.height(Spacing16))
            Text(
                text = "PassCard",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.W800),
                color = themeColors.onBackground
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                color = themeColors.onSurfaceVariant
            )
        }
        PrivacySection(
            title = if (isZh) "应用定位" else "Positioning",
            content = if (isZh) {
                "PassCard 是一款专注本地安全、真实云端备份和可控恢复的密码管理应用。"
            } else {
                "PassCard is a password manager focused on local security, real cloud backups, and controlled recovery."
            },
            themeColors = themeColors
        )
        SupportCard(themeColors = themeColors) {
            Text(
                text = if (isZh) "功能特点" else "Features",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W700),
                color = themeColors.onBackground
            )
            Spacer(modifier = Modifier.height(Spacing12))
            features.forEach { feature ->
                Text(
                    text = "• $feature",
                    style = MaterialTheme.typography.bodyMedium,
                    color = themeColors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(Spacing4))
            }
        }
        CommunityGroupCard(
            groupId = USER_COMMUNITY_GROUP_ID,
            isZh = isZh,
            themeColors = themeColors
        )
        Text(
            text = "© 2026 XiaoZhen. " + if (isZh) "保留所有权利。" else "All rights reserved.",
            style = MaterialTheme.typography.bodySmall,
            color = themeColors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CommunityGroupCard(
    groupId: String,
    isZh: Boolean,
    themeColors: ThemeColors
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    var copyCount by remember { mutableIntStateOf(0) }
    val copied = copyCount > 0
    val animDuration = if (touchInput) MotionDuration.Fast else 0

    LaunchedEffect(copyCount) {
        if (copied) {
            delay(1_500L)
            copyCount = 0
        }
    }

    val badgeBg by animateColorAsState(
        targetValue = if (copied) themeColors.successContainer else themeColors.primaryLight,
        animationSpec = tween(animDuration, easing = MotionEasing.EnterExit),
        label = "community_copy_bg"
    )
    val badgeFg by animateColorAsState(
        targetValue = if (copied) themeColors.success else themeColors.primary,
        animationSpec = tween(animDuration, easing = MotionEasing.EnterExit),
        label = "community_copy_fg"
    )

    PressableScale(
        onClick = {
            val copiedOk = runCatching {
                val clipboard = context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val label = if (isZh) "用户交流群" else "User Community"
                clipboard.setPrimaryClip(ClipData.newPlainText(label, groupId))
            }.isSuccess
            if (copiedOk) {
                copyCount++
                if (touchInput) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                Toast.makeText(
                    context,
                    if (isZh) "已复制群号 $groupId" else "Copied group ID $groupId",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    context,
                    if (isZh) "无法复制群号" else "Could not copy group ID",
                    Toast.LENGTH_SHORT
                ).show()
            }
        },
        pressScale = 0.985f,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (copied) stateDescription = if (isZh) "已复制群号" else "Group ID copied"
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .appleSurface(colors = themeColors, radius = Radius18)
                .padding(Spacing16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing12)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(Radius10))
                    .background(IconBgBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Groups,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing4)
            ) {
                Text(
                    text = if (isZh) "用户交流群" else "User Community",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W700),
                    color = themeColors.onBackground
                )
                Text(
                    text = groupId,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.W600
                    ),
                    color = themeColors.primary
                )
                Text(
                    text = if (isZh) "点击复制群号，欢迎反馈建议与交流体验" else "Tap to copy group ID for feedback and discussion",
                    style = MaterialTheme.typography.bodySmall,
                    color = themeColors.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius10))
                    .background(badgeBg)
                    .padding(horizontal = Spacing10, vertical = Spacing6),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing4)
            ) {
                Icon(
                    imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (copied) {
                        if (isZh) "已复制" else "Copied"
                    } else {
                        if (isZh) "复制" else "Copy"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.W600),
                    color = badgeFg
                )
            }
        }
    }
}

@Composable
private fun SupportScaffold(
    title: String,
    onBack: () -> Unit,
    backContentDescription: String,
    themeColors: ThemeColors,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(themeColors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = Spacing20, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
                    .clip(RoundedCornerShape(Radius12))
                    .background(themeColors.surface)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = backContentDescription,
                    tint = themeColors.onBackground,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(Spacing14))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = themeColors.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = Spacing20)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing16)
        ) {
            Spacer(modifier = Modifier.height(Spacing4))
            content()
        }
    }
}

@Composable
private fun HelpItem(
    entry: HelpEntry,
    themeColors: ThemeColors,
    onClick: (() -> Unit)? = null
) {
    if (onClick != null) {
        PressableScale(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            HelpItemRow(entry = entry, themeColors = themeColors, showChevron = true)
        }
    } else {
        HelpItemRow(entry = entry, themeColors = themeColors, showChevron = false)
    }
}

@Composable
private fun HelpItemRow(
    entry: HelpEntry,
    themeColors: ThemeColors,
    showChevron: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .appleSurface(colors = themeColors, radius = Radius18)
            .padding(Spacing16),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing12)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(Radius10))
                .background(entry.iconColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = entry.title,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W700),
                color = themeColors.onBackground
            )
            Spacer(modifier = Modifier.height(Spacing4))
            Text(
                text = entry.description,
                style = MaterialTheme.typography.bodySmall,
                color = themeColors.onSurfaceVariant
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = themeColors.muted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CloudHelpDiagram(currentLanguage: AppLanguage, themeColors: ThemeColors) {
    val isZh = currentLanguage == AppLanguage.CHINESE
    SupportCard(themeColors = themeColors) {
        Text(
            text = if (isZh) "同步流程" else "Sync Flow",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W700),
            color = themeColors.onBackground
        )
        Spacer(modifier = Modifier.height(Spacing12))
        CloudHelpStep(
            icon = Icons.Outlined.Lock,
            title = if (isZh) "1. 本机加密" else "1. Encrypt Locally",
            description = if (isZh) "备份密码在本机派生加密密钥，指纹授权取用本机保存的密码。" else "The backup password derives the encryption key locally. Biometrics can authorize its saved copy.",
            iconColor = IconBgPurple,
            themeColors = themeColors
        )
        CloudHelpStep(
            icon = Icons.Outlined.CloudUpload,
            title = if (isZh) "2. 上传密文" else "2. Upload Ciphertext",
            description = if (isZh) "云端对象存储保存的是加密后的备份文件。" else "Object storage receives the encrypted backup file.",
            iconColor = IconBgBlue,
            themeColors = themeColors
        )
        CloudHelpStep(
            icon = Icons.Outlined.Security,
            title = if (isZh) "3. 恢复时校验" else "3. Verify On Restore",
            description = if (isZh) "换机恢复时输入备份密码；本机可使用已授权的指纹。" else "Enter the backup password on a new device, or authorize its saved copy with biometrics.",
            iconColor = IconBgGreen,
            themeColors = themeColors
        )
    }
}

@Composable
private fun CloudHelpStep(
    icon: ImageVector,
    title: String,
    description: String,
    iconColor: Color,
    themeColors: ThemeColors
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing12),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing8)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(Radius10))
                .background(iconColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W700),
                color = themeColors.onBackground
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = themeColors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PrivacySection(
    title: String,
    content: String,
    themeColors: ThemeColors
) {
    SupportCard(themeColors = themeColors) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W700),
            color = themeColors.onBackground
        )
        Spacer(modifier = Modifier.height(Spacing8))
        Text(
            text = content,
            style = MaterialTheme.typography.bodySmall,
            color = themeColors.onSurfaceVariant
        )
    }
}

@Composable
private fun SupportCard(
    themeColors: ThemeColors,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .appleSurface(colors = themeColors, radius = Radius18)
            .padding(Spacing16),
        content = content
    )
}

private data class HelpEntry(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val iconColor: Color
)
