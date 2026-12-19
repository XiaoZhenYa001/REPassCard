package com.example.passcard.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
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
import androidx.compose.ui.unit.sp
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

    val cardTint = Brush.horizontalGradient(
        colors = listOf(
            iconTint.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
            Color.Transparent
        )
    )
    val badgeText = if (hasMasterPassword) {
        if (isZh) "已开启" else "Active"
    } else {
        if (isZh) "去设置" else "Set up"
    }

    PressableScale(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .appleSurface(colors = colors, radius = Radius18)
                .background(cardTint)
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
                ChangingLabel(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W700),
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                ChangingLabel(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius10))
                    .background(iconBg)
                    .padding(horizontal = Spacing10, vertical = Spacing4),
                contentAlignment = Alignment.Center
            ) {
                ChangingLabel(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.W600),
                    color = iconTint,
                    maxLines = 1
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
    trailingTextColor: Color = Color.Unspecified,
    showChevron: Boolean = true,
    iconColor: Color = Color.Unspecified,
    onPositioned: ((offset: IntOffset, size: IntSize) -> Unit)? = null,
    colors: ThemeColors = rememberThemeColors(),
    trailingIcon: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
    trailingExpanded: Boolean = false,
    grouped: Boolean = false,
    trailingTextModifier: Modifier = Modifier,
    disclosureProgress: State<Float>? = null
) {
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val animDuration = if (touchInput) MotionDuration.Standard else 0
    val rotation = disclosureProgress ?: rememberDisclosureProgress(trailingExpanded, MotionDuration.Standard)
    val resolvedIconColor = if (iconColor == Color.Unspecified) colors.primary else iconColor
    val idleTrailingColor = if (trailingTextColor == Color.Unspecified) colors.onSurfaceVariant else trailingTextColor
    val trailingColor by animateColorAsState(
        targetValue = if (trailingExpanded) colors.primary else idleTrailingColor,
        animationSpec = tween(durationMillis = animDuration, easing = MotionEasing.EnterExit),
        label = "setting_trailing_text_color"
    )
    val trailingIconColor by animateColorAsState(
        targetValue = if (trailingExpanded) colors.primary else colors.muted,
        animationSpec = tween(durationMillis = animDuration, easing = MotionEasing.EnterExit),
        label = "setting_trailing_icon_color"
    )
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
                SettingIconBox(icon = icon, accentColor = resolvedIconColor, colors = colors)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing4)
                ) {
                    ChangingLabel(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                        color = colors.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (stackTrailing && trailingText != null) {
                        Text(
                            text = trailingText,
                            modifier = trailingTextModifier,
                            style = MaterialTheme.typography.bodySmall,
                            color = trailingColor
                        )
                    }
                }
                if (!stackTrailing && trailingText != null) {
                    Text(
                        text = trailingText,
                        modifier = trailingTextModifier,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W500),
                        color = trailingColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showChevron) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = trailingIconColor,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = rotation.value * 180f }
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
    iconColor: Color = Color.Unspecified,
    activeTrackColor: Color = Color.Unspecified,
    colors: ThemeColors = rememberThemeColors(),
    grouped: Boolean = false
) {
    val resolvedIconColor = if (iconColor == Color.Unspecified) colors.primary else iconColor
    val resolvedTrackColor = if (activeTrackColor == Color.Unspecified) colors.primary else activeTrackColor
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
            SettingIconBox(icon = icon, accentColor = resolvedIconColor, colors = colors)
            ChangingLabel(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IosToggle(checked = checked, activeTrackColor = resolvedTrackColor, colors = colors)
        }
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    colors: ThemeColors = rememberThemeColors()
) {
    ChangingLabel(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 12.5.sp,
            fontWeight = FontWeight.W600,
            letterSpacing = 0.4.sp
        ),
        color = colors.onSurfaceVariant,
        modifier = modifier.padding(start = Spacing4)
    )
}

@Composable
private fun SettingIconBox(
    icon: ImageVector,
    accentColor: Color,
    colors: ThemeColors
) {
    val containerAlpha = if (colors.isDark) 0.18f else 0.12f
    Box(
        modifier = Modifier
            .size(SettingIconSize)
            .clip(RoundedCornerShape(Radius10))
            .background(accentColor.copy(alpha = containerAlpha)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun IosToggle(
    checked: Boolean,
    activeTrackColor: Color,
    colors: ThemeColors
) {
    val touch = LocalInputModeManager.current.inputMode == InputMode.Touch
    val knobPosition = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(if (touch) MotionDuration.Standard else 0, easing = MotionEasing.EnterExit),
        label = "toggle_offset"
    )
    val travel = with(LocalDensity.current) { 20.dp.toPx() }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val inactiveTrack = if (colors.isDark) {
        colors.surfaceVariant
    } else {
        lerp(colors.surfaceVariant, colors.muted, 0.22f)
    }
    val trackShape = RoundedCornerShape(15.dp)
    val knobShape = RoundedCornerShape(13.dp)
    val knobOffColor = if (colors.isDark) Color(0xFFE6ECF8) else Color.White
    val knobOnColor = if (colors.isDark) colors.onPrimary else Color.White

    Box(
        modifier = Modifier
            .width(50.dp)
            .height(30.dp)
            .clip(trackShape)
            .drawBehind { drawRect(lerp(inactiveTrack, activeTrackColor, knobPosition.value)) }
            .border(
                width = 0.5.dp,
                color = lerp(colors.border.copy(alpha = if (colors.isDark) 0.7f else 0.9f), Color.Transparent, knobPosition.value),
                shape = trackShape
            )
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer { translationX = direction * travel * knobPosition.value }
                .shadow(
                    elevation = if (colors.isDark) 1.dp else 2.dp,
                    shape = knobShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.18f)
                )
                .clip(knobShape)
                .drawBehind { drawRect(lerp(knobOffColor, knobOnColor, knobPosition.value)) }
        )
    }
}
