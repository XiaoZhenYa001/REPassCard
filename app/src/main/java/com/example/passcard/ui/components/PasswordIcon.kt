package com.example.passcard.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.passcard.ui.theme.LocalThemeColors
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.cachedRoundedShape
import com.example.passcard.util.PasswordIconStorage
import com.example.passcard.util.PasswordIconType
import com.example.passcard.util.passwordIconPaletteIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class GeneratedIconOption(
    val value: String,
    val zhLabel: String,
    val enLabel: String
)

data class EmojiIconOption(
    val emoji: String,
    val zhKeywords: String,
    val enKeywords: String
)

val generatedIconOptions = listOf(
    GeneratedIconOption("", "自动", "Auto"),
    GeneratedIconOption("shield", "安全", "Secure"),
    GeneratedIconOption("key", "钥匙", "Key"),
    GeneratedIconOption("card", "卡片", "Card"),
    GeneratedIconOption("work", "工作", "Work"),
    GeneratedIconOption("cloud", "云端", "Cloud")
)

val emojiIconOptions = listOf(
    EmojiIconOption("🔐", "密码 安全 锁", "password secure lock"),
    EmojiIconOption("🔑", "钥匙 登录", "key login"),
    EmojiIconOption("🛡️", "盾牌 安全", "shield security"),
    EmojiIconOption("📧", "邮箱 邮件", "email mail"),
    EmojiIconOption("💬", "社交 聊天 微信", "social chat wechat"),
    EmojiIconOption("📱", "手机 应用", "mobile app"),
    EmojiIconOption("🏦", "银行 金融", "bank finance"),
    EmojiIconOption("💳", "支付 卡 金融", "payment card finance"),
    EmojiIconOption("🛒", "购物 商店", "shopping store"),
    EmojiIconOption("🛍️", "购物 商品", "shopping goods"),
    EmojiIconOption("🎮", "游戏", "game"),
    EmojiIconOption("💼", "工作 公司", "work company"),
    EmojiIconOption("🧾", "账单 发票", "bill invoice"),
    EmojiIconOption("☁️", "云 服务", "cloud service"),
    EmojiIconOption("🖥️", "电脑 服务器", "computer server"),
    EmojiIconOption("🗄️", "数据库 服务器", "database server"),
    EmojiIconOption("📚", "学习 文档", "study docs"),
    EmojiIconOption("🎓", "教育 学校", "education school"),
    EmojiIconOption("🎬", "视频 影视", "video movie"),
    EmojiIconOption("🎵", "音乐", "music"),
    EmojiIconOption("✈️", "旅行 出行", "travel"),
    EmojiIconOption("🚗", "汽车 出行", "car travel"),
    EmojiIconOption("🏠", "家庭 家", "home family"),
    EmojiIconOption("📌", "其他 标记", "other pin")
)

@Composable
fun PasswordIcon(
    label: String,
    iconType: String,
    iconValue: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 12.dp
) {
    when (iconType) {
        PasswordIconType.IMAGE -> ImagePasswordIcon(
            label = label,
            iconValue = iconValue,
            modifier = modifier,
            size = size,
            cornerRadius = cornerRadius
        )
        PasswordIconType.EMOJI -> EmojiPasswordIcon(
            emoji = iconValue.ifBlank { "🔐" },
            modifier = modifier,
            size = size,
            cornerRadius = cornerRadius
        )
        else -> GeneratedPasswordIcon(
            label = label,
            iconValue = iconValue,
            modifier = modifier,
            size = size,
            cornerRadius = cornerRadius
        )
    }
}

@Composable
private fun ImagePasswordIcon(
    label: String,
    iconValue: String,
    modifier: Modifier,
    size: Dp,
    cornerRadius: Dp
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val targetPx = remember(size, density) {
        with(density) { size.roundToPx() }.coerceIn(64, 384)
    }
    var loadedFromCache by remember(iconValue, targetPx) {
        mutableStateOf(PasswordIconStorage.getCachedIconBitmap(iconValue, targetPx) != null)
    }
    var bitmap by remember(iconValue, targetPx) {
        mutableStateOf(PasswordIconStorage.getCachedIconBitmap(iconValue, targetPx))
    }

    LaunchedEffect(iconValue, targetPx) {
        if (bitmap == null) {
            val decoded = withContext(Dispatchers.IO) {
                PasswordIconStorage.decodeIconBitmap(context, iconValue, targetPx)
            }
            if (decoded != null) {
                loadedFromCache = false
                bitmap = decoded
            }
        }
    }

    val loaded = bitmap
    val shape = remember(cornerRadius) { cachedRoundedShape(cornerRadius) }
    val imageAlpha by animateFloatAsState(
        targetValue = if (loaded != null) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (loadedFromCache || !touchInput) 0 else MotionDuration.Fast,
            easing = MotionEasing.EnterExit
        ),
        label = "icon_fade"
    )

    Box(modifier = modifier.size(size).clip(shape)) {
        if (loaded == null || imageAlpha < 1f) {
            GeneratedPasswordIcon(
                label = label,
                iconValue = "",
                size = size,
                cornerRadius = cornerRadius
            )
        }
        if (loaded != null) {
            val imageBitmap = remember(loaded) { loaded.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = imageAlpha }
            )
        }
    }
}

@Composable
private fun EmojiPasswordIcon(
    emoji: String,
    modifier: Modifier,
    size: Dp,
    cornerRadius: Dp
) {
    val themeColors = LocalThemeColors.current
    val shape = remember(cornerRadius) { cachedRoundedShape(cornerRadius) }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(themeColors.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = emoji,
            fontSize = (size.value * 0.46f).sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun GeneratedPasswordIcon(
    label: String,
    iconValue: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 12.dp
) {
    val shape = remember(cornerRadius) { cachedRoundedShape(cornerRadius) }
    val brush = remember(label, iconValue) {
        GENERATED_BRUSHES[passwordIconPaletteIndex(label + iconValue, GENERATED_BRUSHES.size)]
    }
    val presetIcon = remember(iconValue) { generatedPresetVector(iconValue) }
    val symbol = remember(label, presetIcon) {
        if (presetIcon != null) "" else label.trim().take(1).uppercase().ifBlank { "P" }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(brush),
        contentAlignment = Alignment.Center
    ) {
        if (presetIcon != null) {
            Icon(
                imageVector = presetIcon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.52f)
            )
        } else {
            Text(
                text = symbol,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.W800,
                    fontSize = (size.value * 0.36f).sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun generatedPresetVector(iconValue: String): ImageVector? {
    return when (iconValue) {
        "shield" -> Icons.Outlined.Shield
        "key" -> Icons.Outlined.Key
        "card" -> Icons.Outlined.CreditCard
        "work" -> Icons.Outlined.WorkOutline
        "cloud" -> Icons.Outlined.Cloud
        else -> null
    }
}

private val GENERATED_BRUSHES: List<Brush> = listOf(
    listOf(Color(0xFF4769A6), Color(0xFF5D89C4)),
    listOf(Color(0xFF3A7B7C), Color(0xFF55A19A)),
    listOf(Color(0xFF5A5D9E), Color(0xFF7C79BF)),
    listOf(Color(0xFF3D7D5C), Color(0xFF60A37E)),
    listOf(Color(0xFF9C6942), Color(0xFFC78F5B)),
    listOf(Color(0xFF945168), Color(0xFFB96E88)),
    listOf(Color(0xFF3F7191), Color(0xFF619ABA)),
    listOf(Color(0xFF5E6A82), Color(0xFF818EA8))
).map { Brush.linearGradient(it) }

