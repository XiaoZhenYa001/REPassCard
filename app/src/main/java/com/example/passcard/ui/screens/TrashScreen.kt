package com.example.passcard.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.passcard.data.TrashPolicy
import com.example.passcard.ui.components.PasswordIcon
import com.example.passcard.ui.components.PressableScale
import com.example.passcard.ui.theme.LocalThemeColors
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.Radius10
import com.example.passcard.ui.theme.Radius12
import com.example.passcard.ui.theme.Radius13
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Spacing10
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing14
import com.example.passcard.ui.theme.Spacing16
import com.example.passcard.ui.theme.Spacing20
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.ui.theme.Spacing6
import com.example.passcard.ui.theme.Spacing8
import com.example.passcard.ui.theme.appleListRowSurface
import com.example.passcard.ui.theme.appleSurface
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrashScreen(
    items: List<PasswordItem>,
    currentLanguage: AppLanguage,
    onBack: () -> Unit,
    onRestore: suspend (String) -> Unit,
    onPermanentDelete: suspend (String) -> Unit,
    onEmptyTrash: suspend () -> Int,
    onPurgeExpired: suspend () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val themeColors = LocalThemeColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val isZh = currentLanguage == AppLanguage.CHINESE
    var isBusy by remember { mutableStateOf(false) }
    var pendingPermanentDelete by remember { mutableStateOf<PasswordItem?>(null) }
    var showEmptyConfirm by remember { mutableStateOf(false) }
    val nowMillis = remember(items) { System.currentTimeMillis() }

    LaunchedEffect(Unit) {
        onPurgeExpired()
    }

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
                .padding(horizontal = Spacing20, vertical = Spacing4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing12)
        ) {
            PressableScale(onClick = onBack) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(Radius12))
                        .background(themeColors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = if (isZh) "返回" else "Back",
                        tint = themeColors.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = if (isZh) "回收站" else "Trash",
                style = MaterialTheme.typography.titleLarge,
                color = themeColors.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (items.isNotEmpty()) {
                TextButton(
                    enabled = !isBusy,
                    onClick = { showEmptyConfirm = true }
                ) {
                    Text(
                        text = if (isZh) "清空" else "Empty",
                        color = themeColors.error,
                        fontWeight = FontWeight.W600
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Spacing20,
                end = Spacing20,
                top = Spacing12,
                bottom = Spacing20
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing12)
        ) {
            item(key = "trash_notice", contentType = "notice") {
                Text(
                    text = if (isZh) {
                        "删除的记录会保留 ${TrashPolicy.RETENTION_DAYS} 天，到期后将自动彻底清除。"
                    } else {
                        "Deleted items stay here for ${TrashPolicy.RETENTION_DAYS} days before permanent removal."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = themeColors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing4)
                )
            }

            if (items.isEmpty()) {
                item(key = "trash_empty", contentType = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing12)
                            .appleSurface(colors = themeColors, radius = Radius18)
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing10)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(Radius12))
                                .background(themeColors.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = themeColors.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (isZh) "回收站为空" else "Trash is empty",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = themeColors.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isZh) "你删除的密码会暂存于此，方便随时找回。" else "Deleted passwords appear here so you can recover them if needed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(
                    items = items,
                    key = { "trash:${it.id}" },
                    contentType = { "trash_item" }
                ) { item ->
                    val remainingDays = item.deletedAt?.let { TrashPolicy.remainingDays(it, nowMillis) }
                        ?: TrashPolicy.RETENTION_DAYS
                    TrashPasswordRow(
                        item = item,
                        remainingDays = remainingDays,
                        isZh = isZh,
                        enabled = !isBusy,
                        onRestore = {
                            isBusy = true
                            scope.launch {
                                runCatching { onRestore(item.id) }
                                    .onSuccess {
                                        Toast.makeText(
                                            context,
                                            if (isZh) "已恢复记录" else "Record restored",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .onFailure {
                                        Toast.makeText(
                                            context,
                                            if (isZh) "恢复失败，请重试" else "Restore failed. Try again.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                isBusy = false
                            }
                        },
                        onDeleteForever = { pendingPermanentDelete = item },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(if (touchInput) MotionDuration.Fast else 0, easing = MotionEasing.EnterExit),
                            placementSpec = tween(if (touchInput) MotionDuration.Standard else 0, easing = MotionEasing.EnterExit),
                            fadeOutSpec = tween(if (touchInput) MotionDuration.Fast else 0, easing = MotionEasing.EnterExit)
                        )
                    )
                }
            }
        }
    }

    pendingPermanentDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!isBusy) pendingPermanentDelete = null },
            title = {
                Text(if (isZh) "彻底删除这条记录？" else "Delete permanently?")
            },
            text = {
                val displayName = target.name.ifBlank { if (isZh) "未命名记录" else "Untitled item" }
                Text(
                    if (isZh) "「$displayName」将被永久清除，无法恢复，且相关关联引用也会一并移除。"
                    else "\"$displayName\" will be permanently removed and cannot be recovered."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy,
                    colors = ButtonDefaults.textButtonColors(contentColor = themeColors.error),
                    onClick = {
                        isBusy = true
                        scope.launch {
                            runCatching { onPermanentDelete(target.id) }
                                .onSuccess { pendingPermanentDelete = null }
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        if (isZh) "删除失败，请重试" else "Delete failed. Try again.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            isBusy = false
                        }
                    }
                ) {
                    Text(if (isZh) "彻底删除" else "Delete forever")
                }
            },
            dismissButton = {
                TextButton(enabled = !isBusy, onClick = { pendingPermanentDelete = null }) {
                    Text(if (isZh) "取消" else "Cancel")
                }
            }
        )
    }

    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) showEmptyConfirm = false },
            title = {
                Text(if (isZh) "清空回收站？" else "Empty Trash?")
            },
            text = {
                Text(
                    if (isZh) "回收站中的 ${items.size} 条记录将被永久清除，无法恢复。"
                    else "${items.size} item(s) in Trash will be permanently deleted and cannot be recovered."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy,
                    colors = ButtonDefaults.textButtonColors(contentColor = themeColors.error),
                    onClick = {
                        isBusy = true
                        scope.launch {
                            runCatching { onEmptyTrash() }
                                .onSuccess { showEmptyConfirm = false }
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        if (isZh) "清空失败，请重试" else "Could not empty Trash. Try again.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            isBusy = false
                        }
                    }
                ) {
                    Text(if (isZh) "全部清空" else "Empty Trash")
                }
            },
            dismissButton = {
                TextButton(enabled = !isBusy, onClick = { showEmptyConfirm = false }) {
                    Text(if (isZh) "取消" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun TrashPasswordRow(
    item: PasswordItem,
    remainingDays: Int,
    isZh: Boolean,
    enabled: Boolean,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalThemeColors.current
    val name = item.name.ifBlank { if (isZh) "未命名记录" else "Untitled item" }
    val account = item.accountLabel()
    val retentionLabel = when {
        remainingDays <= 0 -> if (isZh) "即将自动清除" else "Expiring soon"
        remainingDays == 1 -> if (isZh) "剩余 1 天自动清除" else "1 day left"
        else -> if (isZh) "剩余 $remainingDays 天自动清除" else "$remainingDays days left"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .appleListRowSurface(colors = themeColors, radius = Radius18)
            .padding(horizontal = Spacing14, vertical = Spacing12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PasswordIcon(
            label = name,
            iconType = item.iconType,
            iconValue = item.iconValue,
            size = 42.dp,
            cornerRadius = Radius13
        )
        Spacer(modifier = Modifier.width(Spacing12))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W600),
                color = themeColors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (account.isNotBlank()) {
                Text(
                    text = account,
                    style = MaterialTheme.typography.bodySmall,
                    color = themeColors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = retentionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (remainingDays <= 3) themeColors.warning else themeColors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(Spacing8))
        PressableScale(onClick = onRestore, enabled = enabled) {
            Box(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(Radius10))
                    .background(themeColors.primaryLight)
                    .padding(horizontal = Spacing10, vertical = Spacing6),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing4)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestoreFromTrash,
                        contentDescription = null,
                        tint = themeColors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isZh) "恢复" else "Restore",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W600),
                        color = themeColors.primary
                    )
                }
            }
        }
        IconButton(
            onClick = onDeleteForever,
            enabled = enabled
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteForever,
                contentDescription = if (isZh) "彻底删除" else "Delete permanently",
                tint = themeColors.error,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
