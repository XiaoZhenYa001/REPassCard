package com.example.passcard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.example.passcard.data.ReusedPasswordGroup
import com.example.passcard.data.PasswordHealthAnalyzer
import com.example.passcard.data.PasswordAssessment
import com.example.passcard.data.PasswordWeakReason
import com.example.passcard.ui.components.PasswordIcon
import com.example.passcard.ui.components.PressableScale
import com.example.passcard.ui.components.SecurityOperationState
import com.example.passcard.ui.components.PasswordWebsiteButton
import com.example.passcard.ui.components.passwordWebsiteUri
import com.example.passcard.ui.theme.LocalThemeColors
import com.example.passcard.ui.theme.Radius12
import com.example.passcard.ui.theme.Radius13
import com.example.passcard.ui.theme.Radius16
import com.example.passcard.ui.theme.Radius8
import com.example.passcard.ui.theme.Spacing6
import com.example.passcard.ui.theme.Spacing8
import com.example.passcard.ui.theme.appleSurface

@Composable
fun WeakPasswordsScreen(
    currentLanguage: AppLanguage,
    items: List<PasswordItem>,
    onBack: () -> Unit,
    onPasswordClick: (PasswordItem) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    assessments: Map<String, PasswordAssessment> = emptyMap()
) {
    val isZh = currentLanguage == AppLanguage.CHINESE
    BackHandler(onBack = onBack)
    SecurityListScaffold(
        title = if (isZh) "弱密码" else "Weak Passwords",
        subtitle = if (isLoading) (if (isZh) "正在本机检查…" else "Checking locally…") else if (errorMessage != null) (if (isZh) "检查未完成" else "Check incomplete") else if (isZh) "${items.size} 个账户需要关注" else "${items.size} accounts need attention",
        onBack = onBack,
        backContentDescription = if (isZh) "返回" else "Back",
        modifier = modifier
    ) {
        if (isLoading || errorMessage != null) {
            item { SecurityOperationState(currentLanguage, modifier = Modifier.fillMaxWidth().padding(top = 64.dp), errorMessage = errorMessage, onRetry = onRetry) }
        } else if (items.isEmpty()) {
            item { EmptySecurityState(if (isZh) "本地检查未发现明显弱密码" else "No obvious weak passwords found locally") }
        } else {
            item(key = "guidance") { SecurityIssueGuidance(isZh) }
            items(items, key = { it.id }) { item ->
                WeakPasswordRow(
                    item = item,
                    currentLanguage = currentLanguage,
                    assessment = assessments[item.id],
                    onClick = { onPasswordClick(item) }
                )
            }
        }
    }
}

@Composable
fun ReusedPasswordsScreen(
    currentLanguage: AppLanguage,
    groups: List<ReusedPasswordGroup>,
    onBack: () -> Unit,
    onPasswordClick: (PasswordItem) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    val isZh = currentLanguage == AppLanguage.CHINESE
    BackHandler(onBack = onBack)
    val accountCount = remember(groups) { groups.sumOf { it.count } }
    SecurityListScaffold(
        title = if (isZh) "重复使用" else "Reused Passwords",
        subtitle = if (isLoading) (if (isZh) "正在本机检查…" else "Checking locally…") else if (errorMessage != null) (if (isZh) "检查未完成" else "Check incomplete") else if (isZh) "${groups.size} 组，共 $accountCount 个账户" else "${groups.size} groups, $accountCount accounts",
        onBack = onBack,
        backContentDescription = if (isZh) "返回" else "Back",
        modifier = modifier,
        itemSpacing = 0.dp
    ) {
        if (isLoading || errorMessage != null) {
            item { SecurityOperationState(currentLanguage, modifier = Modifier.fillMaxWidth().padding(top = 64.dp), errorMessage = errorMessage, onRetry = onRetry) }
        } else if (groups.isEmpty()) {
            item { EmptySecurityState(if (isZh) "没有发现重复使用的密码" else "No reused passwords") }
        } else {
            item(key = "guidance") { SecurityIssueGuidance(isZh, Modifier.padding(bottom = 12.dp)) }
            groups.forEach { group ->
                val groupKey = group.items.minOf { it.id }
                item(key = "reused_header:$groupKey", contentType = "reused_header") {
                    ReusedPasswordGroupHeader(group = group, currentLanguage = currentLanguage)
                }
                itemsIndexed(
                    items = group.items,
                    key = { _, item -> "reused_account:${item.id}" },
                    contentType = { _, _ -> "reused_account" }
                ) { index, item ->
                    ReusedPasswordAccountRow(
                        item = item,
                        currentLanguage = currentLanguage,
                        isLast = index == group.items.lastIndex,
                        onClick = { onPasswordClick(item) }
                    )
                }
                item(key = "reused_spacing:$groupKey", contentType = "spacing") {
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SecurityListScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    backContentDescription: String,
    modifier: Modifier = Modifier,
    itemSpacing: Dp = 12.dp,
    content: LazyListScope.() -> Unit
) {
    val themeColors = LocalThemeColors.current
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
                .heightIn(min = 64.dp)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = backContentDescription,
                    tint = themeColors.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = themeColors.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = themeColors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
            content = content
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeakPasswordRow(
    item: PasswordItem,
    currentLanguage: AppLanguage,
    assessment: PasswordAssessment?,
    onClick: () -> Unit
) {
    val themeColors = LocalThemeColors.current
    val isZh = currentLanguage == AppLanguage.CHINESE
    val reasons = remember(assessment, currentLanguage) {
        assessment?.reasons?.map { it.healthDescription(isZh) }.orEmpty()
            .ifEmpty { listOf(if (isZh) "本地检查建议改进" else "Local checks suggest an improvement") }
    }
    PressableScale(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .appleSurface(colors = themeColors, radius = Radius16)
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            PasswordIcon(
                label = item.name.ifBlank { if (isZh) "未命名" else "Untitled" },
                iconType = item.iconType,
                iconValue = item.iconValue,
                size = 42.dp,
                cornerRadius = Radius13
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = item.name.ifBlank { if (isZh) "未命名" else "Untitled" },
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = themeColors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.accountLabel().isNotBlank()) {
                    Text(
                        text = item.accountLabel(),
                        style = MaterialTheme.typography.bodySmall,
                        color = themeColors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing6),
                    verticalArrangement = Arrangement.spacedBy(Spacing6)
                ) {
                    reasons.forEach { reason ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(Radius8))
                                .background(themeColors.errorContainer)
                                .padding(horizontal = Spacing8, vertical = 3.dp)
                        ) {
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.labelSmall,
                                color = themeColors.error
                            )
                        }
                    }
                }
                SecurityRecordActions(item.website, isZh, onClick)
            }
        }
    }
}

@Composable
private fun ReusedPasswordGroupHeader(
    group: ReusedPasswordGroup,
    currentLanguage: AppLanguage
) {
    val themeColors = LocalThemeColors.current
    val isZh = currentLanguage == AppLanguage.CHINESE
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(themeColors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(themeColors.warningContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Warning, contentDescription = null, tint = themeColors.warning)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isZh) "同一密码被 ${group.count} 个账户使用" else "Same password used by ${group.count} accounts",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = themeColors.onBackground
                )
            }
        }
    }
}

@Composable
private fun ReusedPasswordAccountRow(
    item: PasswordItem,
    currentLanguage: AppLanguage,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val themeColors = LocalThemeColors.current
    val isZh = currentLanguage == AppLanguage.CHINESE
    val shape = RoundedCornerShape(
        bottomStart = if (isLast) 16.dp else 0.dp,
        bottomEnd = if (isLast) 16.dp else 0.dp
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(themeColors.surface)
            .padding(horizontal = 16.dp)
            .padding(bottom = if (isLast) 16.dp else 8.dp)
    ) {
        PressableScale(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(Radius12))
                    .background(themeColors.surfaceVariant.copy(alpha = 0.55f))
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PasswordIcon(
                    label = item.name.ifBlank { if (isZh) "未命名" else "Untitled" },
                    iconType = item.iconType,
                    iconValue = item.iconValue,
                    size = 40.dp,
                    cornerRadius = Radius12
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.name.ifBlank { if (isZh) "未命名" else "Untitled" },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = themeColors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.accountLabel().isNotBlank()) {
                        Text(
                            text = item.accountLabel(),
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SecurityRecordActions(item.website, isZh, onClick)
                }
            }
        }
    }
}

@Composable
private fun SecurityIssueGuidance(isChinese: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = if (isChinese) "先在对应网站或应用更换密码，然后更新这里的记录。"
            else "Change the password on each website or app, then update the record here.",
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalThemeColors.current.onSurfaceVariant
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecurityRecordActions(website: String, isChinese: Boolean, onEdit: () -> Unit) {
    val uri = remember(website) { passwordWebsiteUri(website) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (uri != null) PasswordWebsiteButton(uri, isChinese)
        TextButton(onClick = onEdit) { Text(if (isChinese) "更新记录" else "Update record") }
    }
}

@Composable
private fun EmptySecurityState(text: String) {
    val themeColors = LocalThemeColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 80.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = themeColors.onSurfaceVariant)
    }
}

internal fun PasswordWeakReason.healthDescription(isZh: Boolean): String = when (this) {
    PasswordWeakReason.TOO_SHORT -> if (isZh) "少于 ${PasswordHealthAnalyzer.RECOMMENDED_LENGTH} 个字符" else "Under ${PasswordHealthAnalyzer.RECOMMENDED_LENGTH} characters"
    PasswordWeakReason.COMMON_PASSWORD -> if (isZh) "常见密码或简单变体" else "Common password or simple variation"
    PasswordWeakReason.REPEATED_PATTERN -> if (isZh) "重复字符或重复片段" else "Repeated characters or patterns"
    PasswordWeakReason.PREDICTABLE_SEQUENCE -> if (isZh) "连续字符或键盘顺序" else "Character or keyboard sequence"
}
