package com.example.passcard.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.passcard.ui.screens.AppLanguage
import com.example.passcard.ui.theme.ElevationLevel
import com.example.passcard.ui.theme.ErrorDark
import com.example.passcard.ui.theme.LocalThemeColors
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.Radius10
import com.example.passcard.ui.theme.Radius12
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Radius24
import com.example.passcard.ui.theme.SecurityScoreStyle
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing14
import com.example.passcard.ui.theme.Spacing16
import com.example.passcard.ui.theme.Spacing24
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.ui.theme.Spacing8
import com.example.passcard.ui.theme.StatValueStyle
import com.example.passcard.ui.theme.SuccessDark
import com.example.passcard.ui.theme.WarningDark
import com.example.passcard.ui.theme.appleSurface
import com.example.passcard.ui.theme.rememberThemeColors
import com.example.passcard.ui.theme.softShadow

private val ScoreCardGradient = Brush.linearGradient(
    listOf(Color(0xFF1E293E), Color(0xFF2A3854))
)

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun SecurityScoreCard(
    score: Int,
    description: String,
    modifier: Modifier = Modifier,
    currentLanguage: AppLanguage = AppLanguage.CHINESE,
    hasPasswords: Boolean = true,
    localNotice: String? = null,
    totalCount: Int = 0,
    weakCount: Int = 0,
    reusedCount: Int = 0
) {
    val themeColors = rememberThemeColors()
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val safeScore = score.coerceIn(0, 100)
    val isZh = currentLanguage == AppLanguage.CHINESE
    val grade = when {
        !hasPasswords -> if (isZh) "暂无评分" else "No score yet"
        safeScore >= 85 -> if (isZh) "较高" else "Higher score"
        safeScore >= 70 -> if (isZh) "部分需要关注" else "Some items need attention"
        safeScore >= 50 -> if (isZh) "一般" else "Fair"
        else -> if (isZh) "需要改进" else "Needs Work"
    }
    val statusColor = when {
        !hasPasswords -> Color.White.copy(alpha = 0.66f)
        safeScore >= 85 -> SuccessDark
        safeScore >= 50 -> WarningDark
        else -> ErrorDark
    }
    val animatedProgress by animateFloatAsState(
        targetValue = if (hasPasswords) safeScore / 100f else 0f,
        animationSpec = tween(
            durationMillis = if (touchInput) MotionDuration.Emphasized else 0,
            easing = MotionEasing.EnterExit
        ),
        label = "security_score_progress"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .softShadow(
                colors = themeColors,
                shape = RoundedCornerShape(Radius24),
                level = ElevationLevel.Elevated
            )
            .clip(RoundedCornerShape(Radius24))
            .background(ScoreCardGradient)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(statusColor.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.16f),
                        radius = size.maxDimension * 0.65f
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.16f),
                    radius = size.maxDimension * 0.65f
                )
            }
            .padding(Spacing24),
        verticalArrangement = Arrangement.spacedBy(Spacing14)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing12),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isZh) "本地密码健康评分" else "Local password health score",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W700),
                color = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(Radius10))
                    .background(statusColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing16)
        ) {
            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(104.dp)) {
                    val stroke = 9.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(inset, inset)
                    val startAngle = 140f
                    val maxSweep = 260f
                    drawArc(
                        color = Color.White.copy(alpha = 0.14f),
                        startAngle = startAngle,
                        sweepAngle = maxSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    if (hasPasswords && animatedProgress > 0f) {
                        drawArc(
                            color = statusColor,
                            startAngle = startAngle,
                            sweepAngle = maxSweep * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ChangingLabel(
                        text = if (hasPasswords) safeScore.toString() else "—",
                        style = SecurityScoreStyle.copy(fontSize = androidx.compose.ui.unit.TextUnit(34f, androidx.compose.ui.unit.TextUnitType.Sp), lineHeight = androidx.compose.ui.unit.TextUnit(36f, androidx.compose.ui.unit.TextUnitType.Sp)),
                        color = Color.White
                    )
                    if (hasPasswords) {
                        Text(
                            text = "/ 100",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing4)
            ) {
                Text(
                    text = grade,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.W700),
                    color = statusColor
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }
        if (hasPasswords && totalCount > 0) {
            val safeIssues = (weakCount + reusedCount).coerceAtMost(totalCount)
            val healthyShare = ((totalCount - safeIssues).coerceAtLeast(0)).toFloat() / totalCount
            val weakShare = weakCount.coerceAtLeast(0).toFloat() / totalCount
            val reusedShare = reusedCount.coerceAtLeast(0).toFloat() / totalCount
            val totalWeight = (healthyShare + weakShare + reusedShare).coerceAtLeast(1f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.12f)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (healthyShare > 0f) {
                    Box(Modifier.weight(healthyShare / totalWeight).height(6.dp).background(SuccessDark))
                }
                if (weakShare > 0f) {
                    Box(Modifier.weight(weakShare / totalWeight).height(6.dp).background(ErrorDark))
                }
                if (reusedShare > 0f) {
                    Box(Modifier.weight(reusedShare / totalWeight).height(6.dp).background(WarningDark))
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing12),
                verticalArrangement = Arrangement.spacedBy(Spacing4)
            ) {
                ScoreLegendDot(
                    color = SuccessDark,
                    label = if (isZh) "未见异常" else "Healthy"
                )
                if (weakCount > 0) {
                    ScoreLegendDot(
                        color = ErrorDark,
                        label = if (isZh) "弱密码 $weakCount" else "Weak $weakCount"
                    )
                }
                if (reusedCount > 0) {
                    ScoreLegendDot(
                        color = WarningDark,
                        label = if (isZh) "重复 $reusedCount" else "Reused $reusedCount"
                    )
                }
            }
        }
        if (!localNotice.isNullOrBlank()) {
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Text(
                text = localNotice,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.58f)
            )
        }
    }
}

@Composable
fun SecurityStatCard(
    icon: ImageVector,
    value: String,
    label: String,
    backgroundColor: Color,
    iconTint: Color,
    valueColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val themeColors = rememberThemeColors()
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp)
                .appleSurface(colors = themeColors, radius = Radius18)
                .padding(Spacing16),
            verticalArrangement = Arrangement.spacedBy(Spacing8)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(Radius10))
                    .background(backgroundColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(18.dp))
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing4)) {
                ChangingLabel(text = value, style = StatValueStyle, color = valueColor)
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = labelColor
                )
            }
        }
    }

    if (onClick != null) {
        PressableScale(onClick = onClick, modifier = modifier.fillMaxWidth()) {
            content()
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun SecurityListItem(
    iconBackgroundColor: Color,
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = rememberThemeColors()

    PressableScale(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .appleSurface(colors = themeColors, radius = Radius18)
                .padding(Spacing16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing14)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(Radius12))
                    .background(iconBackgroundColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(20.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing4)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W700),
                    color = themeColors.onBackground
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = themeColors.onSurfaceVariant
                )
            }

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
fun SecuritySuggestionItem(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val themeColors = rememberThemeColors()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .appleSurface(colors = themeColors, radius = Radius18)
            .padding(Spacing16),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing12)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(Radius10))
                .background(themeColors.primaryLight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = themeColors.primary,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing4)) {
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
fun SecurityOperationState(
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    val isZh = currentLanguage == AppLanguage.CHINESE
    val colors = LocalThemeColors.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing12)) {
        if (errorMessage == null) {
            LoadingIndicator(
                message = if (isZh) "正在检查密码健康…" else "Checking password health…",
                detail = if (isZh) "只在本机分析，完成后自动显示结果。" else "Analyzed on this device. Results appear when ready."
            )
        } else {
            Text(if (isZh) "暂时无法完成检查" else "Unable to finish the check", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            OutlinedButton(onClick = onRetry) { Text(if (isZh) "重试" else "Retry") }
        }
    }
}

@Composable
private fun ScoreLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.66f)
        )
    }
}
