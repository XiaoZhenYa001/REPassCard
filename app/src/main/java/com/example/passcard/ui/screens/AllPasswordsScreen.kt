package com.example.passcard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.example.passcard.data.PasswordCategories
import com.example.passcard.data.PasswordSearch
import com.example.passcard.data.PasswordSortOrder
import com.example.passcard.data.SearchMatch
import com.example.passcard.data.formatSearchMatchHint
import com.example.passcard.ui.components.CategoryTagRow
import com.example.passcard.ui.components.DropdownOption
import com.example.passcard.ui.components.DropdownSelectMenu
import com.example.passcard.ui.components.LoadingIndicator
import com.example.passcard.ui.components.PasswordListItem
import com.example.passcard.ui.components.PasswordSearchBar
import com.example.passcard.ui.components.PressableScale
import com.example.passcard.ui.theme.ElevationLevel
import com.example.passcard.ui.theme.MotionDuration
import com.example.passcard.ui.theme.MotionEasing
import com.example.passcard.ui.theme.Radius12
import com.example.passcard.ui.theme.Radius18
import com.example.passcard.ui.theme.Radius20
import com.example.passcard.ui.theme.Spacing12
import com.example.passcard.ui.theme.Spacing14
import com.example.passcard.ui.theme.Spacing16
import com.example.passcard.ui.theme.Spacing20
import com.example.passcard.ui.theme.Spacing4
import com.example.passcard.ui.theme.Spacing6
import com.example.passcard.ui.theme.Spacing8
import com.example.passcard.ui.theme.appleSurface
import com.example.passcard.ui.theme.rememberThemeColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllPasswordsScreen(
    onBack: () -> Unit,
    onPasswordClick: (PasswordItem) -> Unit,
    modifier: Modifier = Modifier,
    pagedPasswords: Flow<PagingData<PasswordItem>> = flowOf(PagingData.empty()),
    passwordCount: Int = 0,
    filteredCount: Int? = null,
    sortOrder: PasswordSortOrder = PasswordSortOrder.UPDATED_DESC,
    onSortOrderChange: (PasswordSortOrder) -> Unit = {},
    categories: List<String> = emptyList(),
    selectedCategory: String? = null,
    onCategorySelected: (String?) -> Unit = {},
    onAddPassword: () -> Unit = {},
    onBatchUpdateCategory: (suspend (List<String>, String) -> Unit)? = null,
    onBatchDeletePasswords: (suspend (List<String>) -> Unit)? = null,
    onBatchExportPasswords: ((Set<String>) -> Unit)? = null,
    searchQuery: PasswordSearch = PasswordSearch(),
    onSearchQueryChange: (PasswordSearch) -> Unit = {},
    searchMatchHints: Map<String, SearchMatch> = emptyMap(),
    currentLanguage: AppLanguage = AppLanguage.CHINESE,
    listState: LazyListState = rememberLazyListState()
) {
    val themeColors = rememberThemeColors()
    val isZh = currentLanguage == AppLanguage.CHINESE
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val scope = rememberCoroutineScope()
    val lazyPasswords = pagedPasswords.collectAsLazyPagingItems()
    val isInitialLoading = lazyPasswords.loadState.refresh is LoadState.Loading
    val isAppendLoading = lazyPasswords.loadState.append is LoadState.Loading
    val refreshError = lazyPasswords.loadState.refresh as? LoadState.Error
    val appendError = lazyPasswords.loadState.append as? LoadState.Error
    val isFiltered = searchQuery.keyword.isNotBlank() || searchQuery.field != null || selectedCategory != null
    val displayedFilteredCount = filteredCount ?: lazyPasswords.itemCount
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val sortOptions = remember(isZh) {
        listOf(
            DropdownOption(
                label = if (isZh) "最近更新" else "Updated",
                value = PasswordSortOrder.UPDATED_DESC.key,
                icon = Icons.Outlined.Update
            ),
            DropdownOption(
                label = if (isZh) "名称 A–Z" else "Name A–Z",
                value = PasswordSortOrder.NAME_ASC.key,
                icon = Icons.Outlined.SortByAlpha
            ),
            DropdownOption(
                label = if (isZh) "创建时间" else "Created",
                value = PasswordSortOrder.CREATED_DESC.key,
                icon = Icons.Outlined.Schedule
            )
        )
    }
    val currentSortLabel = sortOptions.firstOrNull { it.value == sortOrder.key }?.label
        ?: (if (isZh) "最近更新" else "Updated")
    val showScrollToTop by remember { derivedStateOf { listState.firstVisibleItemIndex >= 5 } }
    val haptic = LocalHapticFeedback.current
    val batchEnabled = onBatchUpdateCategory != null || onBatchDeletePasswords != null || onBatchExportPasswords != null
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isBatchBusy by remember { mutableStateOf(false) }

    fun exitSelection() {
        selectionMode = false
        selectedIds = emptySet()
        showCategoryDialog = false
        showDeleteConfirm = false
    }

    fun toggleSelected(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
        if (selectedIds.isEmpty()) selectionMode = false
    }

    BackHandler(enabled = selectionMode) {
        if (!isBatchBusy) exitSelection()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(themeColors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .padding(horizontal = Spacing20, vertical = Spacing4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing12)
            ) {
                PressableScale(onClick = { if (selectionMode) exitSelection() else onBack() }) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(Radius12))
                            .background(themeColors.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selectionMode) Icons.Outlined.Close else Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = if (selectionMode) {
                                if (isZh) "取消选择" else "Cancel selection"
                            } else {
                                if (isZh) "返回" else "Back"
                            },
                            tint = themeColors.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = if (selectionMode) {
                        if (isZh) "已选 ${selectedIds.size} 项" else "${selectedIds.size} selected"
                    } else {
                        AppStrings.allPasswords(currentLanguage)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = themeColors.onBackground,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (selectionMode) {
                    val loadedIds = (0 until lazyPasswords.itemCount)
                        .mapNotNull { lazyPasswords.peek(it)?.id }
                        .toSet()
                    val allLoadedSelected = loadedIds.isNotEmpty() && loadedIds.all { it in selectedIds }
                    TextButton(
                        enabled = loadedIds.isNotEmpty() && !isBatchBusy,
                        onClick = {
                            selectedIds = if (allLoadedSelected) emptySet() else loadedIds
                            if (selectedIds.isEmpty()) selectionMode = false
                        }
                    ) {
                        Text(
                            text = if (allLoadedSelected) {
                                if (isZh) "取消全选" else "Clear"
                            } else {
                                if (isZh) "全选" else "All"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else {
                    PressableScale(onClick = onAddPassword) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(Radius12))
                                .background(themeColors.primaryLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = if (isZh) "添加密码" else "Add password",
                                tint = themeColors.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Search and feedback scroll with the results when the IME leaves little height.
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(top = Spacing8, bottom = 72.dp)
            ) {
                item(key = "all_passwords:search", contentType = "search") {
                    SearchField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        currentLanguage = currentLanguage
                    )
                }
                if (categories.isNotEmpty() || selectedCategory != null) {
                    item(key = "all_passwords:categories", contentType = "categories") {
                        CategoryTagRow(
                            categories = categories,
                            selectedCategory = selectedCategory,
                            onCategorySelected = onCategorySelected,
                            modifier = Modifier.padding(horizontal = Spacing16).padding(bottom = Spacing8),
                            isChinese = isZh
                        )
                    }
                }
                item(key = "all_passwords:count", contentType = "count") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing20)
                            .padding(bottom = Spacing8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing8)
                    ) {
                        Text(
                            text = if (isInitialLoading) {
                                if (isZh) "正在加载..." else "Loading..."
                            } else if (!isFiltered) {
                                AppStrings.itemsCount(passwordCount, currentLanguage)
                            } else if (searchQuery.keyword.isNotBlank()) {
                                if (isZh) "按相关性 · $displayedFilteredCount 项"
                                else "Best match · $displayedFilteredCount items"
                            } else {
                                if (isZh) "筛选结果 · $displayedFilteredCount 项"
                                else "Filtered · $displayedFilteredCount items"
                            },
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isFiltered && !isInitialLoading) {
                            TextButton(
                                onClick = {
                                    onSearchQueryChange(PasswordSearch())
                                    onCategorySelected(null)
                                },
                                contentPadding = PaddingValues(horizontal = Spacing8, vertical = 0.dp)
                            ) {
                                Text(
                                    text = if (isZh) "重置" else "Reset",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        if (batchEnabled && !selectionMode && lazyPasswords.itemCount > 0 && !isInitialLoading) {
                            TextButton(
                                onClick = { selectionMode = true },
                                contentPadding = PaddingValues(horizontal = Spacing8, vertical = 0.dp)
                            ) {
                                Text(
                                    text = if (isZh) "选择" else "Select",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = themeColors.muted
                                )
                            }
                        }
                        Box {
                            TextButton(
                                onClick = { sortMenuExpanded = true },
                                contentPadding = PaddingValues(horizontal = Spacing8, vertical = 0.dp)
                            ) {
                                Text(
                                    text = currentSortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = themeColors.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = if (isZh) "排序方式" else "Sort order",
                                    tint = themeColors.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            DropdownSelectMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                                options = sortOptions,
                                selectedValue = sortOrder.key,
                                onOptionSelected = { option ->
                                    PasswordSortOrder.entries.firstOrNull { it.key == option.value }?.let(onSortOrderChange)
                                }
                            )
                        }
                    }
                }
                when {
                    isInitialLoading -> item(key = "all_passwords:loading", contentType = "loading") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                            LoadingIndicator(if (isZh) "正在读取保险库…" else "Reading your vault…")
                        }
                    }
                    refreshError != null -> item(key = "all_passwords:error", contentType = "error") {
                        ErrorState(
                            title = if (isZh) "加载失败" else "Failed to load",
                            description = refreshError.error.message ?: if (isZh) "请稍后重试。" else "Please try again later.",
                            onRetry = { lazyPasswords.retry() },
                            currentLanguage = currentLanguage
                        )
                    }
                    lazyPasswords.itemCount == 0 -> item(key = "all_passwords:empty", contentType = "empty") {
                        EmptyState(
                            hasQuery = isFiltered,
                            currentLanguage = currentLanguage,
                            onAddPassword = onAddPassword,
                            onClearFilters = { onSearchQueryChange(PasswordSearch()); onCategorySelected(null) }
                        )
                    }
                    else -> {
                        items(
                            count = lazyPasswords.itemCount,
                            key = lazyPasswords.itemKey { "password:${it.id}" },
                            contentType = { "password" }
                        ) { index ->
                            val item = lazyPasswords[index]
                            if (item != null) {
                                PasswordListItem(
                                    name = item.name.ifBlank { if (isZh) "未命名记录" else "Untitled item" },
                                    modifier = Modifier
                                        .animateItem(
                                            fadeInSpec = tween(if (touchInput) MotionDuration.Fast else 0, easing = MotionEasing.EnterExit),
                                            placementSpec = tween(
                                                if (touchInput) MotionDuration.Standard else 0,
                                                easing = MotionEasing.EnterExit
                                            ),
                                            fadeOutSpec = tween(if (touchInput) MotionDuration.Fast else 0, easing = MotionEasing.EnterExit)
                                        )
                                        .padding(horizontal = Spacing20)
                                        .padding(bottom = Spacing12),
                                    email = item.accountLabel(),
                                    password = item.password,
                                    iconText = item.name.take(1).uppercase(),
                                    iconType = item.iconType,
                                    iconValue = item.iconValue,
                                    copyContentDescription = if (isZh) "复制密码" else "Copy password",
                                    copiedToastMessage = if (isZh) "已复制密码" else "Password copied",
                                    copyFailedMessage = if (isZh) "无法复制" else "Could not copy",
                                    isPinned = item.isPinned,
                                    matchHint = searchMatchHints[item.id]?.let { formatSearchMatchHint(it, isZh) },
                                    selectionMode = selectionMode,
                                    selected = item.id in selectedIds,
                                    onLongClick = if (batchEnabled) {
                                        {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (!selectionMode) {
                                                selectionMode = true
                                                selectedIds = setOf(item.id)
                                            } else {
                                                toggleSelected(item.id)
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        if (selectionMode) {
                                            toggleSelected(item.id)
                                        } else {
                                            onPasswordClick(item)
                                        }
                                    }
                                )
                            }
                        }
                        if (isAppendLoading) {
                            item(key = "all_passwords:append_loading", contentType = "loading") {
                                LoadingMoreRow(currentLanguage = currentLanguage)
                            }
                        }
                        if (appendError != null) {
                            item(key = "all_passwords:append_error", contentType = "error") {
                                TextButton(
                                    onClick = { lazyPasswords.retry() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isZh) "加载更多失败，点击重试" else "Load more failed. Tap to retry.")
                                }
                            }
                        }
                    }
                }
            }
        }

        val duration = if (touchInput) MotionDuration.Standard else 0
        AnimatedVisibility(
            visible = showScrollToTop && !selectionMode,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = Spacing20, bottom = Spacing20),
            enter = fadeIn(tween(duration, easing = MotionEasing.EnterExit)) +
                scaleIn(initialScale = 0.88f, animationSpec = tween(duration, easing = MotionEasing.EnterExit)),
            exit = fadeOut(tween(duration, easing = MotionEasing.EnterExit)) +
                scaleOut(targetScale = 0.88f, animationSpec = tween(duration, easing = MotionEasing.EnterExit))
        ) {
            PressableScale(
                enabled = showScrollToTop,
                onClick = {
                    scope.launch {
                        if (touchInput) listState.animateScrollToItem(0) else listState.scrollToItem(0)
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .appleSurface(colors = themeColors, radius = Radius20, level = ElevationLevel.Floating)
                        .padding(horizontal = Spacing14, vertical = Spacing8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing6)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = null,
                        tint = themeColors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isZh) "顶部" else "Top",
                        style = MaterialTheme.typography.labelMedium,
                        color = themeColors.onBackground
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = selectionMode && selectedIds.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = Spacing20, vertical = Spacing16),
            enter = fadeIn(tween(duration, easing = MotionEasing.EnterExit)) +
                slideInVertically(tween(duration, easing = MotionEasing.Drawer)) { it / 2 },
            exit = fadeOut(tween(duration, easing = MotionEasing.EnterExit)) +
                slideOutVertically(tween(duration, easing = MotionEasing.EnterExit)) { it / 2 }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .appleSurface(colors = themeColors, radius = Radius20, level = ElevationLevel.Floating)
                    .padding(horizontal = Spacing8, vertical = Spacing6),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBatchUpdateCategory != null) {
                    TextButton(
                        enabled = !isBatchBusy,
                        onClick = { showCategoryDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.DriveFileMove,
                            contentDescription = null,
                            tint = themeColors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(Spacing6))
                        Text(if (isZh) "分类" else "Category", color = themeColors.onBackground)
                    }
                }
                if (onBatchExportPasswords != null) {
                    TextButton(
                        enabled = !isBatchBusy,
                        onClick = {
                            val ids = selectedIds
                            exitSelection()
                            onBatchExportPasswords(ids)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileUpload,
                            contentDescription = null,
                            tint = themeColors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(Spacing6))
                        Text(if (isZh) "导出" else "Export", color = themeColors.onBackground)
                    }
                }
                if (onBatchDeletePasswords != null) {
                    TextButton(
                        enabled = !isBatchBusy,
                        onClick = { showDeleteConfirm = true }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = themeColors.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(Spacing6))
                        Text(if (isZh) "删除" else "Delete", color = themeColors.error)
                    }
                }
            }
        }
    }

    if (showCategoryDialog && onBatchUpdateCategory != null) {
        val choices = remember(categories) {
            listOf("") + PasswordCategories.availableKeys(PasswordCategories.commonKeys + categories).filter { it.isNotEmpty() }
        }
        AlertDialog(
            onDismissRequest = { if (!isBatchBusy) showCategoryDialog = false },
            title = {
                Text(
                    if (isZh) "批量修改分类（${selectedIds.size} 项）"
                    else "Move ${selectedIds.size} items to category"
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    choices.forEachIndexed { index, key ->
                        if (index > 0) HorizontalDivider(thickness = 0.5.dp, color = themeColors.border)
                        Text(
                            text = PasswordCategories.label(key, isZh),
                            style = MaterialTheme.typography.bodyMedium,
                            color = themeColors.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isBatchBusy) {
                                    val ids = selectedIds.toList()
                                    isBatchBusy = true
                                    scope.launch {
                                        runCatching { onBatchUpdateCategory(ids, key) }
                                            .onSuccess { exitSelection() }
                                        isBatchBusy = false
                                    }
                                }
                                .padding(vertical = Spacing12, horizontal = Spacing4)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !isBatchBusy, onClick = { showCategoryDialog = false }) {
                    Text(if (isZh) "取消" else "Cancel")
                }
            }
        )
    }

    if (showDeleteConfirm && onBatchDeletePasswords != null) {
        AlertDialog(
            onDismissRequest = { if (!isBatchBusy) showDeleteConfirm = false },
            title = {
                Text(
                    if (isZh) "将 ${selectedIds.size} 条密码移入回收站？"
                    else "Move ${selectedIds.size} passwords to Trash?"
                )
            },
            text = {
                Text(
                    if (isZh) "记录将在回收站保留 30 天，期间可在「设置 → 回收站」恢复。"
                    else "Items stay in Trash for 30 days and can be restored from Settings → Trash."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isBatchBusy,
                    colors = ButtonDefaults.textButtonColors(contentColor = themeColors.error),
                    onClick = {
                        val ids = selectedIds.toList()
                        isBatchBusy = true
                        scope.launch {
                            runCatching { onBatchDeletePasswords(ids) }
                                .onSuccess { exitSelection() }
                            isBatchBusy = false
                        }
                    }
                ) {
                    Text(if (isZh) "移入回收站" else "Move to Trash")
                }
            },
            dismissButton = {
                TextButton(enabled = !isBatchBusy, onClick = { showDeleteConfirm = false }) {
                    Text(if (isZh) "取消" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun SearchField(
    value: PasswordSearch,
    onValueChange: (PasswordSearch) -> Unit,
    currentLanguage: AppLanguage
) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing20).padding(bottom = Spacing16)
    ) {
        PasswordSearchBar(
            value = value,
            onValueChange = onValueChange,
            placeholder = AppStrings.searchPasswords(currentLanguage),
            isChinese = currentLanguage == AppLanguage.CHINESE
        )
    }
}

@Composable
private fun EmptyState(
    hasQuery: Boolean,
    currentLanguage: AppLanguage,
    onAddPassword: () -> Unit,
    onClearFilters: () -> Unit
) {
    val themeColors = rememberThemeColors()
    val isZh = currentLanguage == AppLanguage.CHINESE
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing20, vertical = Spacing12),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .appleSurface(colors = themeColors, radius = Radius18)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing8)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = themeColors.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = if (hasQuery) {
                    if (isZh) "没有匹配的密码" else "No matching passwords"
                } else {
                    if (isZh) "还没有保存密码" else "No passwords saved yet"
                },
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = themeColors.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (hasQuery) {
                    if (isZh) "请尝试其他关键词。" else "Try another keyword."
                } else {
                    if (isZh) "添加第一条记录，开始管理你的密码。" else "Add your first item to start managing passwords."
                },
                style = MaterialTheme.typography.bodySmall,
                color = themeColors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            TextButton(onClick = if (hasQuery) onClearFilters else onAddPassword) {
                Text(if (hasQuery) { if (isZh) "清除筛选" else "Clear filters" }
                    else { if (isZh) "添加密码" else "Add password" })
            }
        }
    }
}

@Composable
private fun LoadingMoreRow(currentLanguage: AppLanguage) {
    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        LoadingIndicator(if (currentLanguage == AppLanguage.CHINESE) "正在加载更多…" else "Loading more…", compact = true)
    }
}

@Composable
private fun ErrorState(
    title: String,
    description: String,
    onRetry: () -> Unit,
    currentLanguage: AppLanguage
) {
    val themeColors = rememberThemeColors()
    val isZh = currentLanguage == AppLanguage.CHINESE
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing20, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = themeColors.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(Spacing8))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = themeColors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(Spacing12))
        TextButton(onClick = onRetry) {
            Text(if (isZh) "重试" else "Retry")
        }
    }
}
