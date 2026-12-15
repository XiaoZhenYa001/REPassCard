package com.example.passcard.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.passcard.ui.theme.IconBgPurple
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.MotionScale
import com.example.passcard.ui.theme.ProfileIconSize
import com.example.passcard.ui.theme.Radius10
import com.example.passcard.ui.theme.Radius14
import com.example.passcard.ui.theme.Radius16
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.SettingIconSize
import com.example.passcard.ui.theme.SettingItemHeight
import com.example.passcard.ui.theme.Spacing10
import com.example.passcard.ui.theme.Spacing14
import com.example.passcard.ui.theme.Spacing16
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.ui.theme.ThemeColors
import com.example.passcard.ui.theme.appleSurface
import com.example.passcard.ui.theme.rememberThemeColors

@Composable
fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    colors: ThemeColors = rememberThemeColors(),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .appleSurface(colors = colors, radius = Radius18),
        content = content
    )
}

@Composable
fun SettingsGroupDivider(
    colors: ThemeColors = rememberThemeColors()
) {
    HorizontalDivider(
        modifier = Modifier.padding(start = 66.dp, end = Spacing16),
        thickness = 0.5.dp,
        color = colors.border
    )
}

@Composable
fun VaultProtectionCard(
    hasMasterPassword: Boolean,
    biometricEnabled: Boolean,
    autoLockLabel: String,
    isZh: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ThemeColors = rememberThemeColors()
) {
    val icon = if (hasMasterPassword) Icons.Outlined.VerifiedUser else Icons.Outlined.Shield
    val iconTint = if (hasMasterPassword) colors.success else colors.warning
    val iconBg = if (hasMasterPassword) colors.successContainer else colors.warningContainer
    val title = if (hasMasterPassword) {
        if (isZh) "主密码保护已开启" else "Master password active"
    } else {
        if (isZh) "尚未设置主密码" else "No master password set"
    }
    val subtitle = if (hasMasterPassword) {
        val unlockMode = if (biometricEnabled) {
            if (isZh) "生物识别已开启" else "Biometrics on"
        } else {
            if (isZh) "仅主密码解锁" else "Password only"
        }
        val lockText = if (isZh) "自动锁定：$autoLockLabel" else "Auto lock: $autoLockLabel"
        "$unlockMode · $lockText"
    } else {
        if (isZh) "点击开启锁屏与生物识别保护" else "Tap to enable lock screen & biometric protection"
    }

    PressableScale(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .appleSurface(colors = colors, radius = Radius18)
                .padding(Spacing16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing14)
        ) {
            Box(
                modifier = Modifier
                    .size(ProfileIconSize)
                    .clip(RoundedCornerShape(Radius14))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing4)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W700),
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun SettingItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    showChevron: Boolean = true,
    iconBackgroundColor: Color = IconBgPurple,
    onPositioned: ((offset: IntOffset, size: IntSize) -> Unit)? = null,
    colors: ThemeColors = rememberThemeColors(),
    trailingIcon: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
    grouped: Boolean = false
) {
    val positionedModifier = if (onPositioned != null) {
        Modifier.onGloballyPositioned { coordinates ->
            val position = coordinates.positionInWindow()
            onPositioned(
                IntOffset(position.x.toInt(), position.y.toInt()),
                IntSize(coordinates.size.width, coordinates.size.height)
            )
        }
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .then(positionedModifier)
    ) {
        val stackTrailing = maxWidth < 320.dp * LocalDensity.current.fontScale
        PressableScale(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            pressScale = if (grouped) 0.985f else MotionScale.Pressed
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SettingItemHeight)
                    .then(if (grouped) Modifier else Modifier.appleSurface(colors = colors, radius = Radius16))
                    .padding(horizontal = Spacing16, vertical = Spacing10),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing14)
            ) {
                SettingIconBox(icon = icon, backgroundColor = iconBackgroundColor)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing4)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                        color = colors.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (stackTrailing && trailingText != null) {
                        Text(
                            text = trailingText,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                if (!stackTrailing && trailingText != null) {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W500),
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showChevron) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = colors.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingToggleItem(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    iconBackgroundColor: Color = IconBgPurple,
    colors: ThemeColors = rememberThemeColors(),
    grouped: Boolean = false
) {
    PressableScale(
        onClick = { onCheckedChange(!checked) },
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            role = Role.Switch
            toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
        },
        pressScale = if (grouped) 0.985f else MotionScale.Pressed
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SettingItemHeight)
                .then(if (grouped) Modifier else Modifier.appleSurface(colors = colors, radius = Radius16))
                .padding(horizontal = Spacing16, vertical = Spacing10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing14)
        ) {
            SettingIconBox(icon = icon, backgroundColor = iconBackgroundColor)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IosToggle(checked = checked, colors = colors)
        }
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    colors: ThemeColors = rememberThemeColors()
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = colors.onSurfaceVariant,
        modifier = modifier.padding(start = Spacing4)
    )
}

@Composable
private fun SettingIconBox(
    icon: ImageVector,
    backgroundColor: Color
) {
    Box(
        modifier = Modifier
            .size(SettingIconSize)
            .clip(RoundedCornerShape(Radius10))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun IosToggle(
    checked: Boolean,
    colors: ThemeColors
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.success else colors.surfaceVariant,
        animationSpec = tween(durationMillis = MotionDuration.Standard, easing = MotionEasing.EnterExit),
        label = "toggle_track"
    )
    val knobPosition = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = MotionDuration.Standard, easing = MotionEasing.EnterExit),
        label = "toggle_offset"
    )
    val travel = with(LocalDensity.current) { 20.dp.toPx() }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f

    Box(
        modifier = Modifier
            .width(50.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(trackColor)
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer { translationX = direction * travel * knobPosition.value }
                .clip(RoundedCornerShape(13.dp))
                .background(Color.White)
        )
    }
}
