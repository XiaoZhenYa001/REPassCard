package com.example.passcard.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.passcard.data.PasswordSecurityStats
import com.example.passcard.ui.components.LocalBottomBarInset
import com.example.passcard.ui.components.PressableScale
import com.example.passcard.ui.components.SectionTitle
import com.example.passcard.ui.components.SecurityOperationState
import com.example.passcard.ui.components.SecurityScoreCard
import com.example.passcard.ui.components.SecurityStatCard
import com.example.passcard.ui.components.SecuritySuggestionItem
import com.example.passcard.ui.theme.LocalThemeColors
import com.example.passcard.ui.theme.Radius10
import com.example.passcard.ui.theme.Radius12
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Spacing10
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing14
import com.example.passcard.ui.theme.Spacing16
import com.example.passcard.ui.theme.Spacing20
import com.example.passcard.ui.theme.Spacing24
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.ui.theme.Spacing6
import com.example.passcard.ui.theme.ThemeColors
import com.example.passcard.ui.theme.appleSurface

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun SecurityContent(
    currentLanguage: AppLanguage,
    stats: PasswordSecurityStats,
    onOpenAllPasswords: () -> Unit,
    onOpenWeakPasswords: () -> Unit,
    onOpenReusedPasswords: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    val themeColors = LocalThemeColors.current
    val isZh = currentLanguage == AppLanguage.CHINESE

    val scoreDesc = when {
        stats.totalCount == 0 -> if (isZh) "保险库为空，添加密码后即可生成安全评分。" else "Your vault is empty. Add passwords to generate a score."
        !stats.hasScore -> if (isZh) "当前记录未保存可评估的密码，暂无评分。" else "These records have no password to assess. No score is available."
        stats.weakCount == 0 && stats.reusedCount == 0 -> if (isZh) "本地检查暂未发现明显的弱密码或重复使用。" else "Local checks found no obvious weak or reused passwords."
        else -> if (isZh) "评分基于密码长度、常见模式和重复使用，请优先处理下方项目。" else "The score uses length, predictable patterns and reuse. Review the items below first."
    }

    val localNotice = if (isZh) {
        "仅在本机进行启发式检查，未查询密码泄露。" +
            if (stats.passwordlessCount > 0) " ${stats.passwordlessCount} 条未保存密码的记录不参与评分。" else ""
    } else {
        "Local heuristics only; breaches are not checked." +
            if (stats.passwordlessCount > 0) " ${stats.passwordlessCount} records without a password are excluded." else ""
    }

    val bottomBarInset = LocalBottomBarInset.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(themeColors.background)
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
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (isZh) "安全中心" else "Security Center",
                style = MaterialTheme.typography.headlineLarge,
                color = themeColors.onBackground
            )
        }
        if (isLoading || errorMessage != null) {
            SecurityOperationState(
                currentLanguage = currentLanguage,
                errorMessage = errorMessage,
                onRetry = onRetry,
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)
            )
            return@Column
        }
        SecurityScoreCard(
            score = stats.score,
            description = scoreDesc,
            currentLanguage = currentLanguage,
            hasPasswords = stats.hasScore,
            localNotice = localNotice,
            totalCount = (stats.totalCount - stats.passwordlessCount).coerceAtLeast(0),
            weakCount = stats.weakCount,
            reusedCount = stats.reusedCount
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val singleColumn = maxWidth < 240.dp * LocalDensity.current.fontScale
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing12),
                verticalArrangement = Arrangement.spacedBy(Spacing12),
                maxItemsInEachRow = if (singleColumn) 1 else 3
            ) {
                SecurityStatCard(
                    icon = Icons.Outlined.Storage,
                    value = stats.totalCount.toString(),
                    label = if (isZh) "记录总数" else "Records",
                    backgroundColor = themeColors.surfaceVariant,
                    iconTint = themeColors.onSurfaceVariant,
                    valueColor = themeColors.onBackground,
                    labelColor = themeColors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAllPasswords
                )
                SecurityStatCard(
                    icon = Icons.Outlined.Warning,
                    value = stats.weakCount.toString(),
                    label = if (isZh) "弱密码" else "Weak",
                    backgroundColor = if (stats.weakCount > 0) themeColors.errorContainer else themeColors.surfaceVariant,
                    iconTint = if (stats.weakCount > 0) themeColors.error else themeColors.onSurfaceVariant,
                    valueColor = if (stats.weakCount > 0) themeColors.error else themeColors.onBackground,
                    labelColor = themeColors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenWeakPasswords
                )
                SecurityStatCard(
                    icon = Icons.Outlined.Refresh,
                    value = stats.reusedCount.toString(),
                    label = if (isZh) "重复使用" else "Reused",
                    backgroundColor = if (stats.reusedCount > 0) themeColors.warningContainer else themeColors.surfaceVariant,
                    iconTint = if (stats.reusedCount > 0) themeColors.warning else themeColors.onSurfaceVariant,
                    valueColor = if (stats.reusedCount > 0) themeColors.warning else themeColors.onBackground,
                    labelColor = themeColors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenReusedPasswords
                )
            }
        }
        if (stats.weakCount > 0 || stats.reusedCount > 0) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing10)) {
                SectionTitle(title = if (isZh) "优先修复建议" else "Priority Fixes", colors = themeColors)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appleSurface(colors = themeColors, radius = Radius18)
                ) {
                    if (stats.weakCount > 0) {
                        PriorityFixRow(
                            icon = Icons.Outlined.LockOpen,
                            iconTint = themeColors.error,
                            iconBg = themeColors.errorContainer,
                            title = if (isZh) "更新 ${stats.weakCount} 个弱密码" else "Strengthen ${stats.weakCount} weak passwords",
                            subtitle = if (isZh) "替换为至少 15 位的随机密码或长口令" else "Replace with 15+ char random passwords or passphrases",
                            actionLabel = if (isZh) "立即处理" else "Review",
                            colors = themeColors,
                            onClick = onOpenWeakPasswords
                        )
                    }
                    if (stats.weakCount > 0 && stats.reusedCount > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = Spacing16),
                            thickness = 0.5.dp,
                            color = themeColors.border
                        )
                    }
                    if (stats.reusedCount > 0) {
                        PriorityFixRow(
                            icon = Icons.Outlined.Refresh,
                            iconTint = themeColors.warning,
                            iconBg = themeColors.warningContainer,
                            title = if (isZh) "拆分 ${stats.reusedCount} 个重复密码账户" else "Separate ${stats.reusedCount} reused accounts",
                            subtitle = if (isZh) "为每个重要站点设置独立密码，避免连锁泄露" else "Give each account a unique password to limit exposure",
                            actionLabel = if (isZh) "立即处理" else "Review",
                            colors = themeColors,
                            onClick = onOpenReusedPasswords
                        )
                    }
                }
            }
        } else if (stats.hasScore) {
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
                        .clip(RoundedCornerShape(Radius12))
                        .background(themeColors.successContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = themeColors.success,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing4)) {
                    Text(
                        text = if (isZh) "本地安全检查全部通过" else "All local checks passed",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W700),
                        color = themeColors.onBackground
                    )
                    Text(
                        text = if (isZh) "当前未发现明显弱密码或重复使用的密码。" else "No obvious weak or reused passwords detected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = themeColors.onSurfaceVariant
                    )
                }
            }
        }
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing10)) {
            SectionTitle(title = if (isZh) "安全建议" else "Security Suggestions", colors = themeColors)
            SecuritySuggestionItem(
                title = if (isZh) "为每个账户使用独立密码" else "Use a unique password for each account",
                description = if (isZh) {
                    "建议使用至少 15 个字符的独立随机密码，或由不相关词语组成的长口令。修改记录前，先在对应网站或应用中更换密码；重要账户建议开启两步验证。"
                } else {
                    "Use a unique random password of at least 15 characters, or a long passphrase made of unrelated words. Change it on the service before updating the saved item, and enable 2FA for important accounts."
                }
            )
        }
    }
}

@Composable
private fun PriorityFixRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    actionLabel: String,
    colors: ThemeColors,
    onClick: () -> Unit
) {
    PressableScale(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing14)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(Radius12))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing4)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W700),
                    color = colors.onBackground
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius10))
                    .background(colors.primaryLight)
                    .padding(horizontal = Spacing10, vertical = Spacing6)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary
                )
            }
        }
    }
}
