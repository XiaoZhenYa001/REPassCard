package com.example.passcard.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.passcard.R
import com.example.passcard.data.PasswordCategories
import com.example.passcard.data.PasswordSearch
import com.example.passcard.data.PasswordSecurityStats
import com.example.passcard.data.SearchMatch
import com.example.passcard.data.formatSearchMatchHint
import com.example.passcard.ui.components.CategoryTagRow
import com.example.passcard.ui.components.ChangingLabel
import com.example.passcard.ui.components.InlineDisclosure
import com.example.passcard.ui.components.LoadingIndicator
import com.example.passcard.ui.components.LocalBottomBarInset
import com.example.passcard.ui.components.PasswordListItem
import com.example.passcard.ui.components.PasswordSearchBar
import com.example.passcard.ui.components.PressableScale
import com.example.passcard.ui.components.rememberDisclosureProgress
import com.example.passcard.ui.theme.appleListRowSurface
import com.example.passcard.ui.theme.IconBgBlue
import com.example.passcard.ui.theme.LocalThemeColors
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.Radius10
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Radius20
import com.example.passcard.ui.theme.Spacing10
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing16
import com.example.passcard.ui.theme.Spacing20
import com.example.passcard.ui.theme.Spacing24
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.ui.theme.Spacing8
import com.example.passcard.ui.theme.StatValueStyle
import com.example.passcard.ui.theme.appleSurface

@Composable
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
fun HomeContent(
    passwords: PasswordListSnapshot,
    selectedCategory: String?,
    searchQuery: PasswordSearch,
    currentLanguage: AppLanguage,
    welcomeText: String,
    searchPlaceholder: String,
    passwordCount: Int,
    securityStats: PasswordSecurityStats,
    availableCategories: List<String>,
    recentText: String,
    viewAllText: String,
    onCategorySelected: (String?) -> Unit,
    onSearchQueryChange: (PasswordSearch) -> Unit,
    onNavigateToAllPasswords: () -> Unit,
    onOpenAllPasswords: () -> Unit,
    onNavigateToSecurity: () -> Unit,
    onPasswordClick: (String) -> Unit,
    onAddPassword: () -> Unit,
    onAddPasswordWithName: ((String) -> Unit)? = null,
    onImportPasswords: (() -> Unit)? = null,
    onLockVault: (() -> Unit)? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    isHealthLoading: Boolean = false,
    healthErrorMessage: String? = null,
    searchMatchHints: Map<String, SearchMatch> = emptyMap(),
    scrollState: LazyListState = rememberLazyListState()
) {
    val themeColors = LocalThemeColors.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val isZh = currentLanguage == AppLanguage.CHINESE
    val passwordItems = passwords.items
    var searchFocused by remember { mutableStateOf(false) }
    val isSearching = searchQuery.keyword.isNotBlank()
    val isFiltering = isSearching || selectedCategory != null
    val compactSearch = isSearching || (searchFocused && WindowInsets.isImeVisible)
    val overview = rememberDisclosureProgress(!compactSearch, MotionDuration.Standard)
    val emptyVault = !isFiltering && !searchFocused && !isLoading && errorMessage == null &&
        passwordCount == 0 && passwordItems.isEmpty()
    val attentionCount = securityStats.weakCount + securityStats.reusedCount

    val bottomBarInset = LocalBottomBarInset.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding(),
        state = scrollState,
        contentPadding = PaddingValues(
            start = Spacing20,
            end = Spacing20,
            top = Spacing20,
            bottom = Spacing20 + bottomBarInset
        )
    ) {
        item(key = "home_header", contentType = "header") {
            InlineDisclosure(!compactSearch, overview) {
                Row(
                    modifier = Modifier.padding(bottom = if (emptyVault) 0.dp else Spacing24),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing4)
                    ) {
                        Text(text = welcomeText, style = MaterialTheme.typography.bodyMedium, color = themeColors.onSurfaceVariant)
                        Text(
                            text = if (isZh) "我的保险库" else "My Vault",
                            style = MaterialTheme.typography.headlineLarge,
                            color = themeColors.onBackground
                        )
                    }
                    if (onLockVault != null) {
                        IconButton(enabled = !compactSearch, onClick = onLockVault) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = if (isZh) "立即锁定" else "Lock now",
                                tint = themeColors.primary
                            )
                        }
                    }
                }
            }
        }

        if (!emptyVault) {
            item(key = "home_search", contentType = "search") {
                PasswordSearchBar(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = searchPlaceholder,
                    isChinese = isZh,
                    onFocusChanged = { searchFocused = it }
                )
            }
        }

        item(key = "home_metrics", contentType = "metrics") {
            if (emptyVault) return@item
            InlineDisclosure(!compactSearch, overview) {
                BoxWithConstraints(Modifier.fillMaxWidth().padding(top = Spacing24)) {
                    val singleColumn = maxWidth < 280.dp * LocalDensity.current.fontScale
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing12),
                        verticalArrangement = Arrangement.spacedBy(Spacing12),
                        maxItemsInEachRow = if (singleColumn) 1 else 2
                    ) {
                        HomeMetricCard(
                            value = if (isLoading && passwordCount == 0) "—" else passwordCount.toString(),
                            label = if (isZh) "所有密码" else "All passwords",
                            icon = Icons.Outlined.VpnKey,
                            iconColor = IconBgBlue,
                            onClick = onOpenAllPasswords,
                            enabled = !compactSearch,
                            modifier = Modifier.weight(1f)
                        )
                        HomeMetricCard(
                            value = if (!securityStats.hasScore || isHealthLoading || healthErrorMessage != null) "—" else securityStats.score.toString(),
                            valueSuffix = if (securityStats.hasScore && !isHealthLoading && healthErrorMessage == null) "/ 100" else null,
                            label = if (isZh) "密码健康" else "Password health",
                            subtitle = if (securityStats.hasScore && !isHealthLoading && healthErrorMessage == null && attentionCount > 0) {
                                if (isZh) "$attentionCount 项待关注" else "$attentionCount to review"
                            } else null,
                            subtitleColor = if (securityStats.weakCount > 0) themeColors.error else themeColors.warning,
                            icon = Icons.Outlined.Shield,
                            iconColor = themeColors.primary,
                            onClick = onNavigateToSecurity,
                            enabled = !compactSearch,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (availableCategories.isNotEmpty() || selectedCategory != null) {
            item(key = "metrics_categories_spacing", contentType = "spacing") {
                Spacer(Modifier.height(if (compactSearch) Spacing4 else Spacing16))
            }
            item(key = "home_categories", contentType = "categories") {
                CategoryTagRow(categories = availableCategories, selectedCategory = selectedCategory,
                    onCategorySelected = onCategorySelected, isChinese = isZh)
            }
        }

        if (!emptyVault) {
            item(key = "categories_results_spacing", contentType = "spacing") {
                Spacer(Modifier.height(if (compactSearch) Spacing4 else Spacing24))
            }
            item(key = "home_results_header", contentType = "results_header") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing12), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isSearching) {
                            if (isZh) "搜索结果" else "Search Results"
                        } else if (selectedCategory != null) {
                            PasswordCategories.label(selectedCategory, isZh)
                        } else {
                            recentText
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = themeColors.onBackground,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(onClick = onNavigateToAllPasswords) {
                        Text(
                            text = viewAllText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W700),
                            color = themeColors.primary
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            item(key = "home_read_error", contentType = "error") {
                Card(colors = CardDefaults.cardColors(containerColor = themeColors.errorContainer)) {
                    Column(Modifier.fillMaxWidth().padding(Spacing16)) {
                        Text(if (isZh) "暂时无法读取当前结果" else "Unable to read these results",
                            style = MaterialTheme.typography.bodyMedium, color = themeColors.error)
                        Text(if (isZh) "请重试；已有内容不表示本次读取成功。" else "Try again; any existing results may be out of date.",
                            style = MaterialTheme.typography.bodySmall, color = themeColors.onSurfaceVariant)
                        TextButton(onClick = onRetry) { Text(if (isZh) "重新加载" else "Try again") }
                    }
                }
            }
        }
        if (isLoading && passwordItems.isEmpty()) {
            item(key = "home_skeleton", contentType = "loading") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing12),
                    verticalArrangement = Arrangement.spacedBy(Spacing10)
                ) {
                    repeat(3) { HomeSkeletonRow() }
                }
            }
        } else if (isLoading) {
            item(key = "home_loading", contentType = "loading") {
                LoadingIndicator(if (isZh) "正在读取保险库…" else "Reading your vault…",
                    Modifier.fillMaxWidth().padding(vertical = Spacing16), compact = true)
            }
        }
        if (passwordItems.isEmpty() && !isLoading && errorMessage == null) {
            item(key = "results_empty_spacing", contentType = "spacing") { Spacer(Modifier.height(Spacing12)) }
            item(key = "home_empty", contentType = "empty") {
                val quickCreateKeyword = if (searchQuery.field == null) searchQuery.keyword.trim() else ""
                HomeEmptyState(
                    isSearching = isFiltering,
                    isZh = isZh,
                    quickCreateName = quickCreateKeyword.takeIf { it.isNotEmpty() && onAddPasswordWithName != null },
                    onQuickCreate = { onAddPasswordWithName?.invoke(quickCreateKeyword) },
                    onAddPassword = onAddPassword,
                    onImportPasswords = if (emptyVault) onImportPasswords else null,
                    onClearFilters = { onSearchQueryChange(PasswordSearch()); onCategorySelected(null) }
                )
            }
        } else {
            itemsIndexed(
                items = passwordItems,
                key = { _, password -> password.id },
                contentType = { _, _ -> "password" }
            ) { index, password ->
                PasswordListItem(
                    name = password.name.ifBlank { if (isZh) "未命名记录" else "Untitled item" },
                    email = password.accountLabel(),
                    password = password.password,
                    iconText = password.name.take(1).uppercase(),
                    iconType = password.iconType,
                    iconValue = password.iconValue,
                    copyContentDescription = if (isZh) "复制密码" else "Copy password",
                    copiedToastMessage = if (isZh) "已复制密码" else "Password copied",
                    copyFailedMessage = if (isZh) "无法复制" else "Could not copy",
                    isPinned = password.isPinned,
                    matchHint = searchMatchHints[password.id]?.let { formatSearchMatchHint(it, isZh) },
                    onClick = { onPasswordClick(password.id) },
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = tween(if (touchInput) MotionDuration.Fast else 0, easing = MotionEasing.EnterExit),
                            placementSpec = tween(if (touchInput) MotionDuration.Standard else 0, easing = MotionEasing.EnterExit),
                            fadeOutSpec = tween(if (touchInput) MotionDuration.Fast else 0, easing = MotionEasing.EnterExit)
                        )
                        .padding(top = if (index == 0) Spacing12 else Spacing10)
                )
            }
        }
    }
}

@Composable
private fun HomeMetricCard(
    value: String,
    label: String,
    icon: ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier,
    valueSuffix: String? = null,
    subtitle: String? = null,
    subtitleColor: Color? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val themeColors = LocalThemeColors.current
    val cardModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 116.dp)
        .appleSurface(colors = themeColors, radius = Radius20)
        .padding(Spacing16)

    val content: @Composable () -> Unit = {
        Column(
            modifier = cardModifier,
            verticalArrangement = Arrangement.spacedBy(Spacing8)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(Radius10))
                        .background(iconColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (onClick != null) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = themeColors.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing4)) {
                ChangingLabel(
                    text = value,
                    style = StatValueStyle,
                    color = themeColors.onBackground,
                    modifier = Modifier.alignByBaseline()
                )
                if (valueSuffix != null) {
                    Text(
                        text = valueSuffix,
                        style = MaterialTheme.typography.bodySmall,
                        color = themeColors.onSurfaceVariant,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = themeColors.onSurfaceVariant
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = subtitleColor ?: themeColors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (onClick != null) {
        PressableScale(onClick = onClick, enabled = enabled, modifier = modifier) {
            content()
        }
    } else {
        Box(modifier = modifier) {
            content()
        }
    }
}

@Composable
private fun HomeEmptyState(
    isSearching: Boolean,
    isZh: Boolean,
    quickCreateName: String?,
    onQuickCreate: () -> Unit,
    onAddPassword: () -> Unit,
    onImportPasswords: (() -> Unit)?,
    onClearFilters: () -> Unit
) {
    val themeColors = LocalThemeColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .appleSurface(colors = themeColors, radius = Radius18)
            .padding(Spacing24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing10)
    ) {
        if (isSearching) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(Radius18))
                    .background(themeColors.primaryLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = themeColors.primary)
            }
        } else {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(Radius20))
                    .background(if (themeColors.isDark) themeColors.surfaceVariant.copy(alpha = 0.55f) else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.empty_records_icon),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(84.dp)
                        .graphicsLayer { alpha = if (themeColors.isDark) 0.88f else 1f }
                )
            }
        }
        Text(
            text = if (isSearching) {
                if (isZh) "没有匹配的密码" else "No matching passwords"
            } else {
                if (isZh) "还没有保存密码" else "No passwords saved yet"
            },
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = themeColors.onBackground,
            textAlign = TextAlign.Center
        )
        if (isSearching) {
            if (quickCreateName != null) {
                FilledTonalButton(onClick = onQuickCreate) {
                    Text(
                        text = if (isZh) "新建「$quickCreateName」" else "Add \"$quickCreateName\"",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(onClick = onClearFilters) {
                Text(if (isZh) "清除筛选" else "Clear filters")
            }
        } else {
            FilledTonalButton(onClick = onAddPassword) {
                Text(if (isZh) "添加第一条密码" else "Add your first password")
            }
            if (onImportPasswords != null) {
                TextButton(onClick = onImportPasswords) {
                    Text(if (isZh) "导入已有记录" else "Import existing passwords")
                }
            }
        }
    }
}

@Composable
private fun HomeSkeletonRow() {
    val themeColors = LocalThemeColors.current
    val transition = rememberInfiniteTransition(label = "home_skeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = MotionEasing.EnterExit),
            repeatMode = RepeatMode.Reverse
        ),
        label = "home_skeleton_alpha"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .appleListRowSurface(colors = themeColors, radius = Radius18)
            .padding(horizontal = Spacing16, vertical = 12.dp)
            .graphicsLayer { alpha = pulse },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing12)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(Radius10))
                .background(themeColors.surfaceVariant)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.48f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(themeColors.surfaceVariant)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.30f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(themeColors.surfaceVariant)
            )
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(Radius10))
                .background(themeColors.surfaceVariant)
        )
    }
}
