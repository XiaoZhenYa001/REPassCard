package com.example.passcard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.passcard.data.LinkedAccountGraph
import com.example.passcard.data.PasswordCategories
import com.example.passcard.data.PasswordHealthAnalyzer
import com.example.passcard.ui.components.CardSheetGeometry
import com.example.passcard.ui.components.CopyPasswordButton
import com.example.passcard.ui.components.InlineDisclosure
import com.example.passcard.ui.components.OnCredentialSurfacePaused
import com.example.passcard.ui.components.rememberDisclosureProgress
import com.example.passcard.ui.components.PasswordCardOrigin
import com.example.passcard.ui.components.PasswordIcon
import com.example.passcard.ui.components.PasswordWebsiteButton
import com.example.passcard.ui.components.PressableScale
import com.example.passcard.ui.components.computeCardSheetGeometry
import com.example.passcard.ui.components.passwordWebsiteUri
import com.example.passcard.ui.theme.LocalThemeColors
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.Radius10
import com.example.passcard.ui.theme.Radius12
import com.example.passcard.ui.theme.Radius14
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Radius24
import com.example.passcard.ui.theme.Spacing10
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing14
import com.example.passcard.ui.theme.Spacing16
import com.example.passcard.ui.theme.Spacing20
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.ui.theme.Spacing6
import com.example.passcard.ui.theme.Spacing8
import com.example.passcard.ui.theme.ThemeColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal const val DETAILS_SHEET_SCRIM_ALPHA = 0.42f

@Composable
internal fun PasswordDetailsSheet(
    password: PasswordItem,
    currentLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onExpandToEdit: (geometry: CardSheetGeometry, sheetHeightPx: Float, scrollPx: Int) -> Unit,
    cardOrigin: PasswordCardOrigin? = null,
    allPasswords: List<PasswordItem> = emptyList(),
    onOpenPassword: ((PasswordItem) -> Unit)? = null,
    onTogglePin: ((PasswordItem) -> Unit)? = null
) {
    val zh = currentLanguage == AppLanguage.CHINESE
    val colors = LocalThemeColors.current
    val density = LocalDensity.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val scope = rememberCoroutineScope()

    var showingPassword by remember(password.id) { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var handedOffToEdit by remember { mutableStateOf(false) }
    val scrollState = remember(password.id) { ScrollState(0) }

    val openProgress = remember { Animatable(if (touchInput) 0f else 1f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf<Job?>(null) }
    var viewportWidthPx by remember { mutableFloatStateOf(0f) }
    var viewportHeightPx by remember { mutableFloatStateOf(0f) }
    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }

    val cardBounds = cardOrigin?.bounds
    val hasCardMorph = touchInput && cardBounds != null

    fun effectiveFraction(): Float {
        val dragFraction = if (sheetHeightPx > 0f) {
            (dragOffsetPx / sheetHeightPx).coerceIn(0f, 1f)
        } else {
            0f
        }
        return (openProgress.value * (1f - dragFraction)).coerceIn(0f, 1f)
    }

    OnCredentialSurfacePaused { showingPassword = false }

    DisposableEffect(cardOrigin, hasCardMorph) {
        if (cardOrigin != null && hasCardMorph) {
            cardOrigin.opacityProvider = { (effectiveFraction() / 0.16f).coerceIn(0f, 1f) }
        }
        onDispose {
            if (cardOrigin != null && !handedOffToEdit) {
                cardOrigin.clearActiveMotion()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (touchInput) {
            openProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (hasCardMorph) MotionDuration.Sheet + 80 else MotionDuration.Sheet + 40,
                    easing = MotionEasing.Drawer
                )
            )
        } else {
            openProgress.snapTo(1f)
        }
    }

    fun dismissSheet() {
        if (closing) return
        settling?.cancel()
        showingPassword = false
        closing = true
        if (!touchInput) {
            cardOrigin?.clearActiveMotion()
            onDismiss()
            return
        }
        scope.launch {
            if (dragOffsetPx > 0f && sheetHeightPx > 0f) {
                animate(
                    initialValue = dragOffsetPx,
                    targetValue = sheetHeightPx,
                    animationSpec = tween(
                        durationMillis = MotionDuration.Exit + 60,
                        easing = MotionEasing.EnterExit
                    )
                ) { value, _ -> dragOffsetPx = value }
            } else {
                openProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = if (hasCardMorph) MotionDuration.Emphasized else MotionDuration.Exit + 60,
                        easing = MotionEasing.Drawer
                    )
                )
            }
            cardOrigin?.clearActiveMotion()
            onDismiss()
        }
    }

    // Update synchronously so nested scroll consumes exactly the distance drawn this frame.
    fun dragBy(delta: Float): Float {
        if (closing || sheetHeightPx <= 0f) return 0f
        settling?.cancel()
        val before = dragOffsetPx
        dragOffsetPx = (before + delta).coerceIn(0f, sheetHeightPx)
        return dragOffsetPx - before
    }

    fun settleDrag(velocityY: Float) {
        if (closing || dragOffsetPx <= 0f || settling?.isActive == true) return
        val threshold = with(density) { (sheetHeightPx * 0.24f).coerceIn(48.dp.toPx(), 112.dp.toPx()) }
        val fling = with(density) { dragOffsetPx > 10.dp.toPx() && velocityY > 360.dp.toPx() }
        if (dragOffsetPx > threshold || fling) {
            dismissSheet()
        } else {
            settling = scope.launch {
                animate(
                    initialValue = dragOffsetPx,
                    targetValue = 0f,
                    initialVelocity = velocityY,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { value, _ -> dragOffsetPx = value.coerceIn(0f, sheetHeightPx) }
            }
        }
    }

    fun triggerEdit() {
        if (closing) return
        settling?.cancel()
        showingPassword = false
        closing = true
        handedOffToEdit = true
        val listRadiusPx = with(density) { Radius18.toPx() }
        val detailRadiusPx = with(density) { Radius24.toPx() }
        val geometry = computeCardSheetGeometry(
            fraction = effectiveFraction(),
            viewportWidth = viewportWidthPx,
            viewportHeight = viewportHeightPx,
            sheetHeight = sheetHeightPx,
            rootOriginInWindow = rootOriginInWindow,
            cardBoundsInWindow = cardBounds.takeIf { hasCardMorph },
            listRadiusPx = listRadiusPx,
            detailRadiusPx = detailRadiusPx
        )
        onExpandToEdit(geometry, sheetHeightPx, scrollState.value)
    }

    BackHandler { dismissSheet() }

    val nestedScrollConnection = remember(scope, density, touchInput) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (closing) return Offset.Zero
                val dy = available.y
                if (dy < 0f && dragOffsetPx > 0f && source == NestedScrollSource.UserInput) {
                    return Offset(0f, dragBy(dy))
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (closing) return Offset.Zero
                val dy = available.y
                if (dy > 0f && source == NestedScrollSource.UserInput) {
                    return Offset(0f, dragBy(dy))
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffsetPx > 0f) {
                    settleDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (dragOffsetPx > 0f) {
                    settleDrag(available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val handleDragState = rememberDraggableState { delta -> dragBy(delta) }

    val sheetPaneTitle = password.name.ifBlank { if (zh) "密码详情" else "Password details" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPlaced { coordinates ->
                viewportWidthPx = coordinates.size.width.toFloat()
                viewportHeightPx = coordinates.size.height.toFloat()
                rootOriginInWindow = coordinates.positionInWindow()
            }
    ) {
        // Scrim synced 1:1 with card expansion progress and downward drag.
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    drawRect(Color.Black.copy(alpha = DETAILS_SHEET_SCRIM_ALPHA * effectiveFraction()))
                }
                .clickable(
                    enabled = !closing,
                    onClickLabel = if (zh) "关闭密码详情" else "Close password details",
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = ::dismissSheet
                )
        )

        val cardTransformModifier = if (hasCardMorph) {
            Modifier
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    alpha = (effectiveFraction() / 0.16f).coerceIn(0f, 1f)
                }
                .drawWithCache {
                    val outline = Path()
                    val listRadiusPx = Radius18.toPx()
                    val detailRadiusPx = Radius24.toPx()
                    onDrawWithContent {
                        val f = effectiveFraction()
                        if (f <= 0f || viewportHeightPx <= 0f || sheetHeightPx <= 0f) return@onDrawWithContent
                        val geom = computeCardSheetGeometry(
                            fraction = f,
                            viewportWidth = size.width,
                            viewportHeight = viewportHeightPx,
                            sheetHeight = size.height,
                            rootOriginInWindow = rootOriginInWindow,
                            cardBoundsInWindow = cardBounds,
                            listRadiusPx = listRadiusPx,
                            detailRadiusPx = detailRadiusPx
                        )
                        val restingTop = (viewportHeightPx - size.height).coerceAtLeast(0f)
                        val localLeft = geom.left
                        val localTop = geom.top - restingTop
                        val upper = CornerRadius(geom.upperRadiusPx)
                        val lower = CornerRadius(geom.lowerRadiusPx)
                        outline.reset()
                        outline.addRoundRect(
                            RoundRect(
                                left = localLeft,
                                top = localTop,
                                right = localLeft + geom.width,
                                bottom = localTop + geom.height,
                                topLeftCornerRadius = upper,
                                topRightCornerRadius = upper,
                                bottomLeftCornerRadius = lower,
                                bottomRightCornerRadius = lower
                            )
                        )
                        clipPath(outline) {
                            translate(localLeft, localTop) {
                                this@onDrawWithContent.drawContent()
                            }
                        }
                    }
                }
                .background(colors.surface)
        } else {
            Modifier
                .graphicsLayer {
                    val hiddenOffset = (1f - openProgress.value) * size.height
                    translationY = (hiddenOffset + dragOffsetPx).coerceAtLeast(0f)
                }
                .clip(RoundedCornerShape(topStart = Radius24, topEnd = Radius24))
                .background(colors.surface)
        }

        // Bottom sheet surface in the same window so Stage 1 (list card -> sheet)
        // and Stage 2 (sheet -> EditScreen) expand continuously without collapsing.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 24.dp)
                .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                .then(cardTransformModifier)
                .nestedScroll(nestedScrollConnection)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .semantics { paneTitle = sheetPaneTitle }
        ) {
            AnimatedContent(
                targetState = password,
                contentKey = { it.id },
                transitionSpec = {
                    val anim = if (touchInput) {
                        fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)) togetherWith
                            fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.EnterExit))
                    } else {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    }
                    anim.using(SizeTransform(clip = true) { _, _ ->
                        tween(if (touchInput) MotionDuration.Emphasized else 0, easing = MotionEasing.Drawer)
                    })
                },
                label = "details_record_switch"
            ) { currentPassword ->
                val currentScroll = if (currentPassword.id == password.id) {
                    scrollState
                } else {
                    remember(currentPassword.id) { ScrollState(0) }
                }
                val controlsAlphaProvider: () -> Float = if (hasCardMorph) {
                    { ((effectiveFraction() - 0.3f) / 0.7f).coerceIn(0f, 1f) }
                } else {
                    { 1f }
                }
                PasswordDetailsCardBody(
                    password = currentPassword,
                    currentLanguage = currentLanguage,
                    allPasswords = allPasswords,
                    scrollState = currentScroll,
                    showingPassword = showingPassword && currentPassword.id == password.id,
                    onTogglePassword = { showingPassword = !showingPassword },
                    interactive = !closing && currentPassword.id == password.id,
                    handleAlpha = controlsAlphaProvider,
                    controlsAlpha = controlsAlphaProvider,
                    handleModifier = Modifier.draggable(
                        state = handleDragState,
                        orientation = Orientation.Vertical,
                        enabled = !closing,
                        onDragStarted = { settling?.cancel() },
                        onDragStopped = { velocity -> settleDrag(velocity) }
                    ),
                    onEditClick = ::triggerEdit,
                    onOpenPassword = onOpenPassword,
                    onTogglePin = onTogglePin?.let { callback -> { callback(currentPassword) } }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PasswordDetailsCardBody(
    password: PasswordItem,
    currentLanguage: AppLanguage,
    allPasswords: List<PasswordItem>,
    scrollState: ScrollState,
    showingPassword: Boolean,
    onTogglePassword: () -> Unit,
    interactive: Boolean,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
    handleAlpha: () -> Float = { 1f },
    controlsAlpha: () -> Float = { 1f },
    handleModifier: Modifier = Modifier,
    onOpenPassword: ((PasswordItem) -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null
) {
    val zh = currentLanguage == AppLanguage.CHINESE
    val colors = LocalThemeColors.current
    val website = remember(password.website) { passwordWebsiteUri(password.website) }
    val copyFailure = if (zh) "无法复制" else "Could not copy"
    val assessment = remember(password.password) { PasswordHealthAnalyzer.assessPassword(password.password) }
    val linkedAccount = remember(password.linkedAccountId, allPasswords) {
        if (password.linkedAccountId.isBlank()) null
        else allPasswords.firstOrNull { it.id == password.linkedAccountId }
    }
    val linkedPlatforms = remember(password.id, allPasswords) {
        LinkedAccountGraph.linkedPlatformsFor(password.id, allPasswords)
    }
    var historyExpanded by remember(password.id) { mutableStateOf(false) }
    var revealedHistoryIndex by remember(password.id) { mutableStateOf<Int?>(null) }
    val historyProgress = rememberDisclosureProgress(historyExpanded, MotionDuration.Standard)
    OnCredentialSurfacePaused { revealedHistoryIndex = null }
    val updatedLabel = remember(password.updatedAt, zh) {
        if (password.updatedAt > 0L) {
            val formatted = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(password.updatedAt))
            if (zh) "更新于 $formatted" else "Updated $formatted"
        } else {
            ""
        }
    }

    val cardContainerColor = colors.surfaceVariant.copy(alpha = if (colors.isDark) 0.55f else 0.7f)
    val showPasswordRow = password.password.isNotEmpty() || linkedAccount == null
    val hasCredentialFields = password.username.isNotBlank() ||
        password.email.isNotBlank() ||
        password.phone.isNotBlank() ||
        linkedAccount != null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // Drag handle area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(handleModifier)
                .padding(top = Spacing12, bottom = Spacing8),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .graphicsLayer { alpha = handleAlpha() }
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.border.copy(alpha = if (colors.isDark) 0.9f else 1f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState, enabled = interactive)
                .padding(start = Spacing20, end = Spacing20, top = Spacing4, bottom = Spacing20),
            verticalArrangement = Arrangement.spacedBy(Spacing14)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing12)
            ) {
                PasswordIcon(
                    label = password.name,
                    iconType = password.iconType,
                    iconValue = password.iconValue,
                    size = 48.dp,
                    cornerRadius = Radius14
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing4)) {
                    Text(
                        text = password.name.ifBlank { if (zh) "未命名记录" else "Untitled item" },
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing8),
                        verticalArrangement = Arrangement.spacedBy(Spacing4)
                    ) {
                        if (password.category.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Radius10))
                                    .background(colors.primaryLight)
                                    .padding(horizontal = Spacing8, vertical = 2.dp)
                            ) {
                                Text(
                                    text = PasswordCategories.label(password.category, zh),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primary
                                )
                            }
                        }
                        if (password.website.isNotBlank()) {
                            Text(
                                text = website?.host ?: password.website,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (onTogglePin != null) {
                    IconButton(
                        enabled = interactive,
                        onClick = onTogglePin,
                        modifier = Modifier.graphicsLayer { alpha = controlsAlpha() }
                    ) {
                        Icon(
                            imageVector = if (password.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (password.isPinned) {
                                if (zh) "取消置顶" else "Unpin"
                            } else {
                                if (zh) "置顶" else "Pin"
                            },
                            tint = if (password.isPinned) colors.primary else colors.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                TextButton(
                    enabled = interactive,
                    onClick = onEditClick,
                    modifier = Modifier.graphicsLayer { alpha = controlsAlpha() }
                ) {
                    Text(
                        text = if (zh) "编辑" else "Edit",
                        color = colors.primary,
                        fontWeight = FontWeight.W600
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = controlsAlpha() },
                verticalArrangement = Arrangement.spacedBy(Spacing14)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius18))
                        .background(cardContainerColor)
                ) {
                    if (password.username.isNotBlank()) {
                        DetailCopyRow(
                            label = if (zh) "账号" else "Account",
                            value = password.username,
                            copyDescription = if (zh) "复制账号" else "Copy account",
                            copiedDescription = if (zh) "已复制账号" else "Account copied",
                            copyFailure = copyFailure,
                            colors = colors,
                            enabled = interactive
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    }
                    if (password.email.isNotBlank()) {
                        DetailCopyRow(
                            label = if (zh) "联系邮箱" else "Contact email",
                            value = password.email,
                            copyDescription = if (zh) "复制联系邮箱" else "Copy contact email",
                            copiedDescription = if (zh) "已复制联系邮箱" else "Contact email copied",
                            copyFailure = copyFailure,
                            colors = colors,
                            enabled = interactive
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    }
                    if (password.phone.isNotBlank()) {
                        DetailCopyRow(
                            label = AppStrings.phone(currentLanguage),
                            value = password.phone,
                            copyDescription = if (zh) "复制手机号" else "Copy phone",
                            copiedDescription = if (zh) "已复制手机号" else "Phone copied",
                            copyFailure = copyFailure,
                            colors = colors,
                            enabled = interactive
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                    }

                    if (showPasswordRow) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing14, vertical = Spacing12),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(Spacing4)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing8)
                                ) {
                                    Text(
                                        text = AppStrings.passwordLabel(currentLanguage),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurfaceVariant
                                    )
                                    if (assessment.isWeak) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(Radius10))
                                                .background(colors.warningContainer)
                                                .padding(horizontal = Spacing6, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (zh) "建议加强密码" else "Weak password",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.warning
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = when {
                                        password.password.isEmpty() -> if (zh) "未保存密码" else "No password saved"
                                        showingPassword -> password.password
                                        else -> "••••••••"
                                    },
                                    style = if (showingPassword && password.password.isNotEmpty()) {
                                        MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace)
                                    } else {
                                        MaterialTheme.typography.bodyLarge
                                    },
                                    color = if (password.password.isEmpty()) colors.muted else colors.onSurface
                                )
                            }
                            if (password.password.isNotEmpty()) {
                                IconButton(enabled = interactive, onClick = onTogglePassword) {
                                    Icon(
                                        imageVector = if (showingPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (showingPassword) {
                                            if (zh) "隐藏密码" else "Hide password"
                                        } else {
                                            if (zh) "显示密码" else "Show password"
                                        },
                                        tint = colors.onSurfaceVariant
                                    )
                                }
                                CopyPasswordButton(
                                    text = password.password,
                                    themeColors = colors,
                                    contentDescription = if (zh) "复制密码" else "Copy password",
                                    copiedContentDescription = if (zh) "已复制密码" else "Password copied",
                                    failureMessage = copyFailure,
                                    enabled = interactive,
                                    buttonSize = 40.dp
                                )
                            }
                        }
                    }

                    linkedAccount?.let { source ->
                        if (showPasswordRow) {
                            HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                        }
                        val sourceName = source.name.ifBlank { if (zh) "关联账号" else "Linked account" }
                        val sourceSubtitle = listOf(source.name, source.accountLabel())
                            .filter { it.isNotBlank() }
                            .distinct()
                            .joinToString(" · ")
                        DetailLinkedRow(
                            title = if (zh) "通过 $sourceName 登录" else "Sign in with $sourceName",
                            subtitle = sourceSubtitle,
                            item = source,
                            colors = colors,
                            enabled = interactive && onOpenPassword != null,
                            onClick = { onOpenPassword?.invoke(source) }
                        )
                    }
                }

                if (password.website.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius18))
                            .background(cardContainerColor)
                            .padding(horizontal = Spacing14, vertical = Spacing12),
                        verticalArrangement = Arrangement.spacedBy(Spacing4)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (zh) "网址" else "Website",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    text = password.website,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            CopyPasswordButton(
                                text = password.website,
                                themeColors = colors,
                                contentDescription = if (zh) "复制网址" else "Copy website",
                                copiedContentDescription = if (zh) "已复制网址" else "Website copied",
                                failureMessage = copyFailure,
                                enabled = interactive,
                                buttonSize = 40.dp
                            )
                        }
                    }
                }

                if (password.note.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius18))
                            .background(cardContainerColor)
                            .padding(horizontal = Spacing14, vertical = Spacing12),
                        verticalArrangement = Arrangement.spacedBy(Spacing4)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = AppStrings.note(currentLanguage),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            CopyPasswordButton(
                                text = password.note,
                                themeColors = colors,
                                contentDescription = if (zh) "复制备注" else "Copy note",
                                copiedContentDescription = if (zh) "已复制备注" else "Note copied",
                                failureMessage = copyFailure,
                                enabled = interactive,
                                buttonSize = 40.dp
                            )
                        }
                        Text(
                            text = password.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface
                        )
                    }
                }

                if (password.customFields.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius18))
                            .background(cardContainerColor)
                    ) {
                        password.customFields.forEachIndexed { index, field ->
                            if (index > 0) {
                                HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                            }
                            DetailCopyRow(
                                label = field.label,
                                value = field.value.ifBlank { if (zh) "未填写" else "Empty" },
                                copyDescription = if (zh) "复制${field.label}" else "Copy ${field.label}",
                                copiedDescription = if (zh) "已复制${field.label}" else "${field.label} copied",
                                copyFailure = copyFailure,
                                colors = colors,
                                enabled = interactive && field.value.isNotBlank(),
                                showCopy = field.value.isNotBlank()
                            )
                        }
                    }
                }

                if (linkedPlatforms.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Spacing6)
                    ) {
                        Text(
                            text = if (zh) "已关联的平台" else "Linked platforms",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = Spacing4)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radius18))
                                .background(cardContainerColor)
                        ) {
                            linkedPlatforms.forEachIndexed { index, platform ->
                                if (index > 0) {
                                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                                }
                                DetailLinkedRow(
                                    title = platform.name.ifBlank { if (zh) "未命名记录" else "Untitled item" },
                                    subtitle = platform.accountLabel(),
                                    item = platform,
                                    colors = colors,
                                    enabled = interactive && onOpenPassword != null,
                                    onClick = { onOpenPassword?.invoke(platform) }
                                )
                            }
                        }
                    }
                }

                if (password.passwordHistory.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius18))
                            .background(cardContainerColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = interactive) {
                                    historyExpanded = !historyExpanded
                                    if (!historyExpanded) revealedHistoryIndex = null
                                }
                                .padding(horizontal = Spacing14, vertical = Spacing12),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing8)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = colors.muted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (zh) "历史密码 · ${password.passwordHistory.size} 条"
                                else "Password history · ${password.passwordHistory.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colors.muted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = 180f * historyProgress.value }
                            )
                        }
                        InlineDisclosure(historyExpanded, historyProgress) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                password.passwordHistory.forEachIndexed { index, entry ->
                                    HorizontalDivider(thickness = 0.5.dp, color = colors.border)
                                    val isRevealed = revealedHistoryIndex == index
                                    val dateText = remember(entry.changedAt) {
                                        SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(entry.changedAt))
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Spacing14, vertical = Spacing10),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing4)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = if (isRevealed) entry.password else "••••••••",
                                                style = if (isRevealed) {
                                                    MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                                                } else {
                                                    MaterialTheme.typography.bodyMedium
                                                },
                                                color = colors.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = dateText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.muted
                                            )
                                        }
                                        IconButton(
                                            enabled = interactive && historyExpanded,
                                            onClick = { revealedHistoryIndex = if (isRevealed) null else index }
                                        ) {
                                            Icon(
                                                imageVector = if (isRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                contentDescription = if (isRevealed) {
                                                    if (zh) "隐藏历史密码" else "Hide previous password"
                                                } else {
                                                    if (zh) "显示历史密码" else "Show previous password"
                                                },
                                                tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        CopyPasswordButton(
                                            text = entry.password,
                                            themeColors = colors,
                                            contentDescription = if (zh) "复制历史密码" else "Copy previous password",
                                            copiedContentDescription = if (zh) "已复制历史密码" else "Previous password copied",
                                            failureMessage = copyFailure,
                                            enabled = interactive && historyExpanded,
                                            buttonSize = 40.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (
                    !hasCredentialFields &&
                    password.website.isBlank() &&
                    password.note.isBlank() &&
                    password.password.isEmpty() &&
                    password.customFields.isEmpty() &&
                    linkedPlatforms.isEmpty()
                ) {
                    Text(
                        text = if (zh) "这条记录尚未填写详细信息。" else "No detailed fields saved for this record yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                if (updatedLabel.isNotEmpty()) {
                    Text(
                        text = updatedLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing12),
                    verticalArrangement = Arrangement.spacedBy(Spacing8)
                ) {
                    FilledTonalButton(
                        enabled = interactive,
                        onClick = onEditClick,
                        shape = RoundedCornerShape(Radius12),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.primaryLight,
                            contentColor = colors.primary
                        )
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.padding(end = Spacing6).size(18.dp)
                        )
                        Text(
                            text = if (zh) "编辑记录" else "Edit",
                            fontWeight = FontWeight.W600
                        )
                    }
                    if (website != null) PasswordWebsiteButton(website, zh, enabled = interactive)
                }
            }
        }
    }
}

@Composable
private fun DetailLinkedRow(
    title: String,
    subtitle: String,
    item: PasswordItem,
    colors: ThemeColors,
    enabled: Boolean,
    onClick: () -> Unit
) {
    PressableScale(
        onClick = onClick,
        enabled = enabled,
        pressScale = 0.985f,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing14, vertical = Spacing10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing12)
        ) {
            PasswordIcon(
                label = item.name,
                iconType = item.iconType,
                iconValue = item.iconValue,
                size = 34.dp,
                cornerRadius = Radius10
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.W600),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DetailCopyRow(
    label: String,
    value: String,
    copyDescription: String,
    copiedDescription: String,
    copyFailure: String,
    colors: ThemeColors,
    enabled: Boolean,
    showCopy: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing14, vertical = Spacing10),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = if (showCopy) colors.onSurface else colors.muted
            )
        }
        if (showCopy) {
            Spacer(Modifier.width(Spacing8))
            CopyPasswordButton(
                text = value,
                themeColors = colors,
                contentDescription = copyDescription,
                copiedContentDescription = copiedDescription,
                failureMessage = copyFailure,
                enabled = enabled,
                buttonSize = 40.dp
            )
        }
    }
}
