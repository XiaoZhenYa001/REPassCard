package com.example.passcard.ui.screens

import android.content.Context
import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.PagingData
import com.example.passcard.data.PasswordHealthSnapshot
import com.example.passcard.data.PasswordSearch
import com.example.passcard.data.PasswordSecurityStats
import com.example.passcard.data.PasswordSortOrder
import com.example.passcard.data.SearchMatch
import com.example.passcard.ui.MainViewModel
import com.example.passcard.ui.components.*
import com.example.passcard.ui.theme.*
import com.example.passcard.util.PreferencesManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Isolates vault flow collection below MainActivity so unrelated updates don't recompose the root. */
@Composable
fun MainVaultScreen(
    viewModel: MainViewModel,
    onLockVault: (() -> Unit)?,
    preferencesManager: PreferencesManager?,
    currentTheme: String,
    onThemeChanged: (() -> Unit)?,
    languageKey: String,
    modifier: Modifier = Modifier
) {
    val passwords by viewModel.passwords.collectAsStateWithLifecycle()
    val homeMatchHints by viewModel.homeMatchHints.collectAsStateWithLifecycle()
    val passwordCount by viewModel.passwordCount.collectAsStateWithLifecycle()
    val trashedPasswords by viewModel.trashedPasswords.collectAsStateWithLifecycle()
    val trashedPasswordCount by viewModel.trashedPasswordCount.collectAsStateWithLifecycle()
    val allPasswordsFilteredCount by viewModel.allPasswordsFilteredCount.collectAsStateWithLifecycle()
    val allPasswordsMatchHints by viewModel.allPasswordsMatchHints.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val healthState by viewModel.healthState.collectAsStateWithLifecycle()
    val isHomeLoading by viewModel.isHomeLoading.collectAsStateWithLifecycle()
    val homeErrorMessage by viewModel.homeErrorMessage.collectAsStateWithLifecycle()

    MainScreen(
        modifier = modifier,
        navigationState = viewModel.navigationState,
        cloudOperationState = viewModel.cloudOperationState,
        onLockVault = onLockVault,
        preferencesManager = preferencesManager,
        currentTheme = currentTheme,
        onThemeChanged = onThemeChanged,
        languageKey = languageKey,
        passwords = passwords,
        homeMatchHints = homeMatchHints,
        passwordCount = passwordCount,
        trashedPasswords = trashedPasswords,
        trashedPasswordCount = trashedPasswordCount,
        isHomeLoading = isHomeLoading,
        pagedPasswords = viewModel.pagedPasswords,
        filteredPasswordCount = allPasswordsFilteredCount,
        allPasswordsMatchHints = allPasswordsMatchHints,
        categories = categories,
        securityStats = healthState.data?.stats ?: PasswordSecurityStats(),
        healthSnapshot = healthState.data,
        isHealthLoading = healthState.isLoading,
        healthErrorMessage = healthState.errorMessage,
        homeErrorMessage = homeErrorMessage,
        onRetryData = viewModel::retryLoading,
        loadAllPasswords = viewModel::getAllPasswordsSnapshot,
        allPasswordsFlow = viewModel.allPasswords,
        linkedAccountsFlow = viewModel.linkedAccountsFlow,
        loadPasswordById = viewModel::getPasswordById,
        findDuplicatePasswordNames = viewModel::findDuplicatePasswordNames,
        onHomeSearchQueryChange = viewModel::setHomeSearchQuery,
        onHomeCategoryChange = viewModel::setHomeCategory,
        onAllPasswordsSearchQueryChange = viewModel::setAllPasswordsSearchQuery,
        onAllPasswordsCategoryChange = viewModel::setAllPasswordsCategory,
        onAllPasswordsSortOrderChange = viewModel::setAllPasswordsSortOrder,
        onTogglePinPassword = { id, isPinned -> viewModel.setPasswordPinned(id, isPinned) },
        onBatchUpdateCategory = { ids, category -> viewModel.batchUpdateCategory(ids, category) },
        onBatchDeletePasswords = { ids -> viewModel.batchDeletePasswords(ids) },
        onSavePassword = { item -> viewModel.addPassword(item) },
        onImportPasswords = { items -> viewModel.importPasswords(items) },
        onReplacePasswords = { items -> viewModel.replaceAllPasswords(items) },
        onDeletePassword = { id -> viewModel.deletePasswordById(id) },
        onRestorePassword = { id -> viewModel.restorePasswordById(id) },
        onRestorePasswords = { ids -> viewModel.restorePasswordsByIds(ids) },
        onPermanentlyDeletePassword = { id -> viewModel.permanentlyDeletePasswordById(id) },
        onEmptyTrash = { viewModel.emptyTrash() },
        onPurgeExpiredTrash = { viewModel.purgeExpiredTrash() }
    )
}

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    navigationState: MainNavigationState? = null,
    cloudOperationState: CloudOperationState? = null,
    onLockVault: (() -> Unit)? = null,
    preferencesManager: PreferencesManager? = null,
    onThemeChanged: (() -> Unit)? = null,
    currentTheme: String = "LIGHT",
    languageKey: String = "CHINESE",
    passwords: List<PasswordItem> = emptyList(),
    homeMatchHints: Map<String, SearchMatch> = emptyMap(),
    passwordCount: Int = passwords.size,
    trashedPasswords: List<PasswordItem> = emptyList(),
    trashedPasswordCount: Int = trashedPasswords.size,
    isHomeLoading: Boolean = false,
    homeErrorMessage: String? = null,
    healthSnapshot: PasswordHealthSnapshot? = null,
    isHealthLoading: Boolean = false,
    healthErrorMessage: String? = null,
    onRetryData: () -> Unit = {},
    pagedPasswords: Flow<PagingData<PasswordItem>> = flowOf(PagingData.empty()),
    filteredPasswordCount: Int? = null,
    allPasswordsMatchHints: Map<String, SearchMatch> = emptyMap(),
    categories: List<String> = emptyList(),
    securityStats: PasswordSecurityStats = PasswordSecurityStats(),
    loadAllPasswords: suspend () -> List<PasswordItem> = { passwords },
    allPasswordsFlow: Flow<List<PasswordItem>> = flowOf(passwords),
    linkedAccountsFlow: Flow<List<PasswordItem>> = allPasswordsFlow,
    loadPasswordById: (suspend (String) -> PasswordItem?)? = null,
    findDuplicatePasswordNames: (suspend (String, String) -> List<String>)? = null,
    onHomeSearchQueryChange: (PasswordSearch) -> Unit = {},
    onHomeCategoryChange: (String?) -> Unit = {},
    onAllPasswordsSearchQueryChange: (PasswordSearch) -> Unit = {},
    onAllPasswordsCategoryChange: (String?) -> Unit = {},
    onAllPasswordsSortOrderChange: (PasswordSortOrder) -> Unit = {},
    onTogglePinPassword: (suspend (String, Boolean) -> Unit)? = null,
    onBatchUpdateCategory: (suspend (List<String>, String) -> Unit)? = null,
    onBatchDeletePasswords: (suspend (List<String>) -> Unit)? = null,
    onSavePassword: (suspend (PasswordItem) -> Unit)? = null,
    onImportPasswords: (suspend (List<PasswordItem>) -> Unit)? = null,
    onReplacePasswords: (suspend (List<PasswordItem>) -> Unit)? = null,
    onDeletePassword: (suspend (String) -> Unit)? = null,
    onRestorePassword: (suspend (String) -> Unit)? = null,
    onRestorePasswords: (suspend (List<String>) -> Unit)? = null,
    onPermanentlyDeletePassword: (suspend (String) -> Unit)? = null,
    onEmptyTrash: (suspend () -> Int)? = null,
    onPurgeExpiredTrash: (suspend () -> Unit)? = null
) {
    MainContainer(
        navigationState = navigationState,
        cloudOperationState = cloudOperationState,
        onLockVault = onLockVault,
        preferencesManager = preferencesManager,
        onThemeChanged = onThemeChanged,
        currentTheme = currentTheme,
        languageKey = languageKey,
        passwords = passwords,
        homeMatchHints = homeMatchHints,
        passwordCount = passwordCount,
        trashedPasswords = trashedPasswords,
        trashedPasswordCount = trashedPasswordCount,
        isHomeLoading = isHomeLoading,
        homeErrorMessage = homeErrorMessage,
        healthSnapshot = healthSnapshot,
        isHealthLoading = isHealthLoading,
        healthErrorMessage = healthErrorMessage,
        onRetryData = onRetryData,
        pagedPasswords = pagedPasswords,
        filteredPasswordCount = filteredPasswordCount,
        allPasswordsMatchHints = allPasswordsMatchHints,
        categories = categories,
        securityStats = securityStats,
        loadAllPasswords = loadAllPasswords,
        allPasswordsFlow = allPasswordsFlow,
        linkedAccountsFlow = linkedAccountsFlow,
        loadPasswordById = loadPasswordById,
        findDuplicatePasswordNames = findDuplicatePasswordNames,
        onHomeSearchQueryChange = onHomeSearchQueryChange,
        onHomeCategoryChange = onHomeCategoryChange,
        onAllPasswordsSearchQueryChange = onAllPasswordsSearchQueryChange,
        onAllPasswordsCategoryChange = onAllPasswordsCategoryChange,
        onAllPasswordsSortOrderChange = onAllPasswordsSortOrderChange,
        onTogglePinPassword = onTogglePinPassword,
        onBatchUpdateCategory = onBatchUpdateCategory,
        onBatchDeletePasswords = onBatchDeletePasswords,
        onSavePassword = onSavePassword,
        onImportPasswords = onImportPasswords,
        onReplacePasswords = onReplacePasswords,
        onDeletePassword = onDeletePassword,
        onRestorePassword = onRestorePassword,
        onRestorePasswords = onRestorePasswords,
        onPermanentlyDeletePassword = onPermanentlyDeletePassword,
        onEmptyTrash = onEmptyTrash,
        onPurgeExpiredTrash = onPurgeExpiredTrash,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainContainer(
    modifier: Modifier = Modifier,
    navigationState: MainNavigationState? = null,
    cloudOperationState: CloudOperationState? = null,
    onLockVault: (() -> Unit)? = null,
    preferencesManager: PreferencesManager? = null,
    onThemeChanged: (() -> Unit)? = null,
    currentTheme: String = "LIGHT",
    languageKey: String = "CHINESE",
    passwords: List<PasswordItem> = emptyList(),
    homeMatchHints: Map<String, SearchMatch> = emptyMap(),
    passwordCount: Int = passwords.size,
    trashedPasswords: List<PasswordItem> = emptyList(),
    trashedPasswordCount: Int = trashedPasswords.size,
    isHomeLoading: Boolean = false,
    homeErrorMessage: String? = null,
    healthSnapshot: PasswordHealthSnapshot? = null,
    isHealthLoading: Boolean = false,
    healthErrorMessage: String? = null,
    onRetryData: () -> Unit = {},
    pagedPasswords: Flow<PagingData<PasswordItem>> = flowOf(PagingData.empty()),
    filteredPasswordCount: Int? = null,
    allPasswordsMatchHints: Map<String, SearchMatch> = emptyMap(),
    categories: List<String> = emptyList(),
    securityStats: PasswordSecurityStats = PasswordSecurityStats(),
    loadAllPasswords: suspend () -> List<PasswordItem> = { passwords },
    allPasswordsFlow: Flow<List<PasswordItem>> = flowOf(passwords),
    linkedAccountsFlow: Flow<List<PasswordItem>> = allPasswordsFlow,
    loadPasswordById: (suspend (String) -> PasswordItem?)? = null,
    findDuplicatePasswordNames: (suspend (String, String) -> List<String>)? = null,
    onHomeSearchQueryChange: (PasswordSearch) -> Unit = {},
    onHomeCategoryChange: (String?) -> Unit = {},
    onAllPasswordsSearchQueryChange: (PasswordSearch) -> Unit = {},
    onAllPasswordsCategoryChange: (String?) -> Unit = {},
    onAllPasswordsSortOrderChange: (PasswordSortOrder) -> Unit = {},
    onTogglePinPassword: (suspend (String, Boolean) -> Unit)? = null,
    onBatchUpdateCategory: (suspend (List<String>, String) -> Unit)? = null,
    onBatchDeletePasswords: (suspend (List<String>) -> Unit)? = null,
    onSavePassword: (suspend (PasswordItem) -> Unit)? = null,
    onImportPasswords: (suspend (List<PasswordItem>) -> Unit)? = null,
    onReplacePasswords: (suspend (List<PasswordItem>) -> Unit)? = null,
    onDeletePassword: (suspend (String) -> Unit)? = null,
    onRestorePassword: (suspend (String) -> Unit)? = null,
    onRestorePasswords: (suspend (List<String>) -> Unit)? = null,
    onPermanentlyDeletePassword: (suspend (String) -> Unit)? = null,
    onEmptyTrash: (suspend () -> Int)? = null,
    onPurgeExpiredTrash: (suspend () -> Unit)? = null
) {
    val context = LocalContext.current
    val appearanceTransition = LocalAppearanceTransitionController.current
    val tabTransition = rememberAppearanceTransitionController()
    val configuration = LocalConfiguration.current
    val cardOrigin = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        PasswordCardOrigin()
    }
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val layoutDirection = LocalLayoutDirection.current
    val displayedLanguage = remember(languageKey) {
        if (languageKey == "ENGLISH") AppLanguage.ENGLISH else AppLanguage.CHINESE
    }

    val themeColors = LocalThemeColors.current
    val snackbarHost = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val homeScrollState = rememberLazyListState()
    val securityScrollState = rememberScrollState()
    val cloudScrollState = rememberLazyListState()
    val allPasswordsListState = rememberLazyListState()
    val settingsScrollState = rememberScrollState()
    val helpScrollState = rememberScrollState()
    val stateHolder = navigationState ?: remember { MainNavigationState() }
    var allPasswordsSearchQuery by stateHolder.allPasswordsSearchQuery
    var allPasswordsCategory by stateHolder.allPasswordsCategory
    var allPasswordsSortOrder by stateHolder.allPasswordsSortOrder
    
    var uiState by stateHolder.uiState
    var sheetExpansionHandoff by remember { mutableStateOf<SheetExpansionHandoff?>(null) }
    val sheetExpandProgress = remember { Animatable(0f) }

    LaunchedEffect(sheetExpansionHandoff) {
        val handoff = sheetExpansionHandoff ?: return@LaunchedEffect
        sheetExpandProgress.snapTo(0f)
        sheetExpandProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = MotionDuration.SheetExpand,
                easing = MotionEasing.Drawer
            )
        )
        if (sheetExpansionHandoff === handoff) {
            sheetExpansionHandoff = null
            sheetExpandProgress.snapTo(0f)
            cardOrigin.clearActiveMotion()
        }
    }
    LaunchedEffect(uiState.route) {
        if (uiState.route !is MainRoute.EditPassword && sheetExpansionHandoff != null) {
            sheetExpansionHandoff = null
            sheetExpandProgress.snapTo(0f)
            cardOrigin.clearActiveMotion()
        }
    }
    SideEffect {
        if (uiState.route != MainRoute.Tabs) {
            appearanceTransition?.clear()
            tabTransition.clear()
        }
    }
    DisposableEffect(appearanceTransition, tabTransition) {
        onDispose {
            appearanceTransition?.clear()
            tabTransition.clear()
        }
    }
    var biometricEnabled by remember { mutableStateOf(preferencesManager?.biometricEnabled ?: false) }
    val homePasswordSnapshot = remember(passwords) { PasswordListSnapshot(passwords) }
        // 计算字符串（非 Composable）
        val welcomeText = if (displayedLanguage == AppLanguage.CHINESE) "欢迎回来" else "Welcome Back"
        val searchPlaceholder = if (displayedLanguage == AppLanguage.CHINESE) "搜索密码..." else "Search passwords..."
        val recentText = if (displayedLanguage == AppLanguage.CHINESE) "最近更新" else "Recently updated"
        val viewAllText = if (displayedLanguage == AppLanguage.CHINESE) "查看全部" else "View All"

        val themeOptions = remember(displayedLanguage) {
            val isZh = displayedLanguage == AppLanguage.CHINESE
            listOf(
                DropdownOption(
                    label = if (isZh) "浅色" else "Light",
                    value = "LIGHT",
                    subtitle = if (isZh) "明亮通透" else "Bright & crisp",
                    icon = Icons.Outlined.LightMode
                ),
                DropdownOption(
                    label = if (isZh) "深色" else "Dark",
                    value = "DARK",
                    subtitle = if (isZh) "柔和护眼" else "Easy on eyes",
                    icon = Icons.Outlined.DarkMode
                ),
                DropdownOption(
                    label = if (isZh) "跟随系统" else "System",
                    value = "SYSTEM",
                    subtitle = if (isZh) "自动匹配系统" else "Match device",
                    icon = Icons.Outlined.BrightnessAuto
                )
            )
        }
        val languageOptions = remember(displayedLanguage) {
            val isZh = displayedLanguage == AppLanguage.CHINESE
            listOf(
                DropdownOption(
                    label = "中文",
                    value = "CHINESE",
                    subtitle = if (isZh) "简体中文" else "Simplified Chinese",
                    badgeText = "中"
                ),
                DropdownOption(
                    label = "English",
                    value = "ENGLISH",
                    subtitle = if (isZh) "英语" else "English",
                    badgeText = "EN"
                )
            )
        }
        val overlayState = remember(
            uiState.showExportFormatPicker,
            uiState.fileOperationStage
        ) {
            MainOverlayUiState(
                showExportFormatPicker = uiState.showExportFormatPicker,
                fileOperationStage = uiState.fileOperationStage
            )
        }

        val currentThemeLabel = themeOptions.find { it.value == currentTheme }?.label
            ?: (if (displayedLanguage == AppLanguage.CHINESE) "浅色" else "Light")
    val fileActions = rememberMainFileActions(
        readUiState = { uiState },
        currentLanguage = displayedLanguage,
        updateUiState = { transform -> uiState = transform(uiState) },
        loadAllPasswords = loadAllPasswords,
        onImportPasswords = onImportPasswords,
        onSavePassword = onSavePassword,
        offerSavedExportShare = { message, shareLabel ->
            snackbarHost.showSnackbar(message = message, actionLabel = shareLabel, duration = SnackbarDuration.Long) ==
                SnackbarResult.ActionPerformed
        }
    )

    fun openAllPasswords(query: PasswordSearch = PasswordSearch(), category: String? = null) {
        allPasswordsSearchQuery = query
        allPasswordsCategory = category
        onAllPasswordsSearchQueryChange(query)
        onAllPasswordsCategoryChange(category)
        uiState = uiState.copy(route = MainRoute.AllPasswords)
    }

    fun showMovedToTrashSnackbar(ids: List<String>) {
        if (ids.isEmpty()) return
        val restoreAction: (suspend (List<String>) -> Unit)? = onRestorePasswords ?: onRestorePassword?.let { single ->
            { list -> list.forEach { single(it) } }
        }
        coroutineScope.launch {
            snackbarHost.currentSnackbarData?.dismiss()
            val isZh = displayedLanguage == AppLanguage.CHINESE
            val message = if (isZh) {
                if (ids.size == 1) "已移入回收站（保留 30 天）" else "已将 ${ids.size} 项移入回收站（保留 30 天）"
            } else {
                if (ids.size == 1) "Moved to Trash (kept for 30 days)" else "Moved ${ids.size} items to Trash (kept for 30 days)"
            }
            val result = snackbarHost.showSnackbar(
                message = message,
                actionLabel = if (restoreAction != null) {
                    if (isZh) "撤销" else "Undo"
                } else {
                    null
                },
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed && restoreAction != null) {
                runCatching { restoreAction(ids) }
            }
        }
    }

    Box(modifier.fillMaxSize()) {
    CompositionLocalProvider(LocalPasswordCardOrigin provides cardOrigin) {
    AnimatedContent(
        targetState = uiState.route,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            // Every route fills the viewport; no container size interpolation is needed.
            mainRouteTransition(initialState, targetState, layoutDirection, touchInput).using(null)
        },
        label = "main_route_content"
    ) routeContent@{ route ->
        when (route) {
            is MainRoute.EditPassword -> {
                val allVaultPasswords by linkedAccountsFlow.collectAsStateWithLifecycle(initialValue = passwords)
                val cachedPassword = route.initialPassword
                    ?: route.passwordId?.let { id ->
                        allVaultPasswords.find { it.id == id } ?: passwords.find { it.id == id }
                    }
                var resolvedState by remember(route.passwordId, cachedPassword) {
                    mutableStateOf(
                        (cachedPassword != null || route.passwordId == null || loadPasswordById == null) to cachedPassword
                    )
                }
                LaunchedEffect(route.passwordId, cachedPassword) {
                    if (cachedPassword != null || route.passwordId == null || loadPasswordById == null) {
                        resolvedState = true to cachedPassword
                    } else {
                        val fetched = runCatching { loadPasswordById(route.passwordId) }.getOrNull()
                        resolvedState = true to fetched
                    }
                }
                val activeHandoff = sheetExpansionHandoff?.takeIf {
                    route.expandFromSheet && it.item.id == route.passwordId
                }
                val density = LocalDensity.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (activeHandoff != null) {
                                Modifier.drawBehind {
                                    val p = sheetExpandProgress.value
                                    drawRect(Color.Black.copy(alpha = DETAILS_SHEET_SCRIM_ALPHA * (1f - p * 0.25f)))
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (activeHandoff != null) {
                                    val start = activeHandoff.geometry
                                    Modifier
                                        .graphicsLayer {
                                            val p = sheetExpandProgress.value
                                            val left = lerp(start.left, 0f, p)
                                            val top = lerp(start.top, 0f, p)
                                            val right = lerp(start.left + start.width, size.width, p)
                                            val bottom = lerp(start.top + start.height, size.height, p)
                                            val upper = lerp(start.upperRadiusPx, 0f, p)
                                            val lower = lerp(start.lowerRadiusPx, 0f, p)
                                            clip = true
                                            shape = ExpandingCardRectShape(left, top, right, bottom, upper, lower)
                                        }
                                        .drawBehind {
                                            val p = sheetExpandProgress.value
                                            drawRect(lerp(themeColors.surface, themeColors.background, p))
                                        }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        if (!resolvedState.first) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(themeColors.background),
                                contentAlignment = Alignment.Center
                            ) {
                                LoadingIndicator(
                                    if (displayedLanguage == AppLanguage.CHINESE) "正在加载记录…" else "Loading record…"
                                )
                            }
                        } else {
                            EditScreen(
                                password = resolvedState.second,
                                prefilledName = route.prefilledName,
                                currentLanguage = displayedLanguage,
                                randomPasswordSpec = preferencesManager?.randomPasswordSpec,
                                availableCategories = categories,
                                loadAllPasswords = loadAllPasswords,
                                allPasswords = allVaultPasswords,
                                findDuplicatePasswordNames = findDuplicatePasswordNames,
                                onOpenLinkedRecord = { target ->
                                    uiState = uiState.copy(route = navigateToLinkedEditRoute(route, target))
                                },
                                onBack = { uiState = uiState.copy(route = route.returnRoute) },
                                onSave = { updatedPassword ->
                                    onSavePassword?.invoke(updatedPassword)
                                },
                                onDelete = {
                                    route.passwordId?.let { deletedId ->
                                        onDeletePassword?.invoke(deletedId)
                                        showMovedToTrashSnackbar(listOf(deletedId))
                                    }
                                },
                                modifier = if (activeHandoff != null) {
                                    Modifier.graphicsLayer {
                                        val p = sheetExpandProgress.value
                                        alpha = ((p - 0.12f) / 0.54f).coerceIn(0f, 1f)
                                        translationY = (1f - p) * 24.dp.toPx()
                                    }
                                } else {
                                    Modifier
                                }
                            )
                        }

                        if (activeHandoff != null) {
                            val start = activeHandoff.geometry
                            val handoffScroll = remember(activeHandoff) { ScrollState(activeHandoff.scrollPx) }
                            val handoffHeightDp = with(density) { activeHandoff.sheetHeightPx.toDp() }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(handoffHeightDp)
                                    .graphicsLayer {
                                        val p = sheetExpandProgress.value
                                        translationX = lerp(start.left, 0f, p)
                                        translationY = lerp(start.top, 0f, p) - p * 16.dp.toPx()
                                        alpha = (1f - p / 0.32f).coerceIn(0f, 1f)
                                    }
                            ) {
                                PasswordDetailsCardBody(
                                    password = activeHandoff.item,
                                    currentLanguage = displayedLanguage,
                                    allPasswords = allVaultPasswords,
                                    scrollState = handoffScroll,
                                    showingPassword = false,
                                    onTogglePassword = {},
                                    interactive = false,
                                    handleAlpha = { (1f - sheetExpandProgress.value / 0.22f).coerceIn(0f, 1f) },
                                    onEditClick = {}
                                )
                            }
                        }
                    }
                }
            }

            MainRoute.ImportPreview -> {
                ImportPreviewScreen(
                    entries = uiState.importEntries,
                    selectedIds = uiState.importSelectedIds,
                    issues = uiState.importIssues,
                    receipt = if (uiState.showImportReceipt) uiState.importReceipt else null,
                    currentLanguage = displayedLanguage,
                    isBusy = uiState.isImportBusy,
                    importFinished = uiState.importFinished,
                    onToggleSelected = { id, selected ->
                        uiState = uiState.copy(
                            importSelectedIds = if (selected) {
                                uiState.importSelectedIds + id
                            } else {
                                uiState.importSelectedIds - id
                            }
                        )
                    },
                    onToggleSelectAll = { checked ->
                        val selectableIds = uiState.importEntries.map { it.id }.toSet()
                        uiState = uiState.copy(
                            importSelectedIds = if (checked) selectableIds else emptySet()
                        )
                    },
                    onConfirm = fileActions.commitSelectedImports,
                    onCancel = { fileActions.closeImportPreview() },
                    onDismissReceipt = {
                        if (uiState.importFinished) fileActions.closeImportPreview()
                        else uiState = uiState.copy(showImportReceipt = false)
                    },
                    onPrimaryReceiptAction = { fileActions.handleReceiptAction(uiState.importReceipt?.primaryAction) },
                    onSecondaryReceiptAction = { fileActions.handleReceiptAction(uiState.importReceipt?.secondaryAction) }
                )
            }

            MainRoute.AllPasswords -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }) {
                    AllPasswordsScreen(
                        currentLanguage = displayedLanguage,
                        onBack = { uiState = uiState.copy(route = MainRoute.Tabs) },
                        pagedPasswords = pagedPasswords,
                        passwordCount = passwordCount,
                        filteredCount = filteredPasswordCount,
                        sortOrder = allPasswordsSortOrder,
                        onSortOrderChange = { order ->
                            allPasswordsSortOrder = order
                            onAllPasswordsSortOrderChange(order)
                        },
                        categories = categories,
                        selectedCategory = allPasswordsCategory,
                        onCategorySelected = { category ->
                            allPasswordsCategory = category
                            onAllPasswordsCategoryChange(category)
                        },
                        onAddPassword = { uiState = uiState.copy(route = MainRoute.EditPassword(null, returnRoute = MainRoute.AllPasswords)) },
                        onBatchUpdateCategory = onBatchUpdateCategory,
                        onBatchDeletePasswords = onBatchDeletePasswords?.let { batchDelete ->
                            { ids ->
                                batchDelete(ids)
                                showMovedToTrashSnackbar(ids)
                            }
                        },
                        onBatchExportPasswords = { ids ->
                            uiState = uiState.copy(showExportFormatPicker = true, exportTargetIds = ids)
                        },
                        searchQuery = allPasswordsSearchQuery,
                        onSearchQueryChange = { query ->
                            allPasswordsSearchQuery = query
                            onAllPasswordsSearchQueryChange(query)
                        },
                        searchMatchHints = allPasswordsMatchHints,
                        listState = allPasswordsListState,
                        onPasswordClick = { item -> uiState = uiState.copy(passwordDetails = item) }
                    )
                }
            }

            MainRoute.Help -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }) {
                    HelpContent(
                        currentLanguage = displayedLanguage,
                        onBack = { uiState = uiState.copy(route = MainRoute.Tabs) },
                        onNavigateToSearchHelp = { uiState = uiState.copy(route = MainRoute.SearchHelp) },
                        onNavigateToCloudBackupHelp = { uiState = uiState.copy(route = MainRoute.CloudBackupHelp) },
                        scrollState = helpScrollState
                    )
                }
            }

            MainRoute.SearchHelp -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Help) }) {
                    SearchHelpContent(
                        currentLanguage = displayedLanguage,
                        onBack = { uiState = uiState.copy(route = MainRoute.Help) }
                    )
                }
            }

            MainRoute.CloudBackupHelp -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Help) }) {
                    CloudBackupHelpContent(
                        currentLanguage = displayedLanguage,
                        onBack = { uiState = uiState.copy(route = MainRoute.Help) }
                    )
                }
            }

            MainRoute.Privacy -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }) {
                    PrivacyContent(currentLanguage = displayedLanguage, onBack = { uiState = uiState.copy(route = MainRoute.Tabs) })
                }
            }

            MainRoute.About -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }) {
                    AboutContent(currentLanguage = displayedLanguage, onBack = { uiState = uiState.copy(route = MainRoute.Tabs) })
                }
            }

            MainRoute.MasterPasswordSetup -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }) {
                    SetupMasterPasswordScreen(
                        preferencesManager = preferencesManager ?: return@PredictiveBackRoute,
                        currentLanguage = displayedLanguage,
                        onBack = {
                            uiState = uiState.copy(route = MainRoute.Tabs)
                            biometricEnabled = preferencesManager.biometricEnabled
                            onThemeChanged?.invoke()
                        },
                        onPasswordSet = {
                            uiState = uiState.copy(route = MainRoute.Tabs)
                            biometricEnabled = preferencesManager.biometricEnabled
                            onThemeChanged?.invoke()
                        }
                    )
                }
            }

            MainRoute.RandomPasswordSettings -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }) {
                    RandomPasswordSettingsScreen(
                        preferencesManager = preferencesManager,
                        currentLanguage = displayedLanguage,
                        onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }
                    )
                }
            }

            MainRoute.Trash -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }) {
                    TrashScreen(
                        items = trashedPasswords,
                        currentLanguage = displayedLanguage,
                        onBack = { uiState = uiState.copy(route = MainRoute.Tabs) },
                        onRestore = { id -> onRestorePassword?.invoke(id) },
                        onPermanentDelete = { id -> onPermanentlyDeletePassword?.invoke(id) },
                        onEmptyTrash = { onEmptyTrash?.invoke() ?: 0 },
                        onPurgeExpired = { onPurgeExpiredTrash?.invoke() }
                    )
                }
            }

            MainRoute.WeakPasswords -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }) {
                    WeakPasswordsScreen(
                        currentLanguage = displayedLanguage,
                        items = healthSnapshot?.weakPasswords.orEmpty(),
                        isLoading = isHealthLoading,
                        errorMessage = healthErrorMessage,
                        onRetry = onRetryData,
                        assessments = healthSnapshot?.assessmentsById.orEmpty(),
                        onBack = { uiState = uiState.copy(route = MainRoute.Tabs) },
                        onPasswordClick = { item ->
                            uiState = uiState.copy(
                                route = MainRoute.EditPassword(
                                    passwordId = item.id,
                                    initialPassword = item,
                                    returnRoute = MainRoute.WeakPasswords
                                )
                            )
                        }
                    )
                }
            }

            MainRoute.ReusedPasswords -> {
                PredictiveBackRoute(onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }) {
                    ReusedPasswordsScreen(
                        currentLanguage = displayedLanguage,
                        groups = healthSnapshot?.reusedPasswordGroups.orEmpty(),
                        isLoading = isHealthLoading,
                        errorMessage = healthErrorMessage,
                        onRetry = onRetryData,
                        onBack = { uiState = uiState.copy(route = MainRoute.Tabs) },
                        onPasswordClick = { item ->
                            uiState = uiState.copy(
                                route = MainRoute.EditPassword(
                                    passwordId = item.id,
                                    initialPassword = item,
                                    returnRoute = MainRoute.ReusedPasswords
                                )
                            )
                        }
                    )
                }
            }

            MainRoute.Tabs -> {
                val tabs = TabItem.entries
                val pagerState = rememberPagerState(
                    initialPage = uiState.selectedTab.ordinal,
                    pageCount = { tabs.size }
                )
                val focusManager = LocalFocusManager.current
                val imeVisible = WindowInsets.isImeVisible
                var tabScrollJob by remember { mutableStateOf<Job?>(null) }

                fun navigateToTab(tab: TabItem) {
                    focusManager.clearFocus()
                    appearanceTransition?.clear()
                    tabTransition.clear()
                    if (uiState.selectedTab != tab) {
                        uiState = uiState.copy(selectedTab = tab)
                    }
                    val target = tab.ordinal
                    if (pagerState.currentPage == target && pagerState.currentPageOffsetFraction == 0f) {
                        return
                    }
                    tabScrollJob?.cancel()
                    tabScrollJob = coroutineScope.launch {
                        if (touchInput) {
                            val distance = abs(target - pagerState.currentPage).coerceAtLeast(1)
                            val duration = MotionDuration.Navigation + (distance - 1) * 30
                            pagerState.animateScrollToPage(
                                page = target,
                                animationSpec = tween(durationMillis = duration, easing = MotionEasing.Drawer)
                            )
                        } else {
                            pagerState.scrollToPage(target)
                        }
                    }
                }

                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.isScrollInProgress to pagerState.settledPage }
                        .collect { (scrolling, settled) ->
                            if (scrolling) {
                                focusManager.clearFocus()
                                appearanceTransition?.clear()
                                tabTransition.clear()
                            } else if (tabScrollJob?.isActive != true) {
                                val settledTab = tabs[settled]
                                if (uiState.selectedTab != settledTab) {
                                    uiState = uiState.copy(selectedTab = settledTab)
                                }
                            }
                        }
                }

                val pagerScrollEnabled = !imeVisible &&
                    uiState.passwordDetails == null &&
                    !uiState.showExportFormatPicker

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = themeColors.background,
                    bottomBar = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0f to themeColors.background.copy(alpha = 0f),
                                        0.5f to themeColors.background.copy(alpha = if (themeColors.isDark) 0.72f else 0.78f),
                                        1f to themeColors.background.copy(alpha = 0.94f)
                                    )
                                )
                                .navigationBarsPadding()
                                .padding(top = 12.dp, bottom = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TabBar(
                                selectedTab = tabs[pagerState.currentPage],
                                isChinese = displayedLanguage == AppLanguage.CHINESE,
                                onTabSelected = ::navigateToTab,
                                onAddClick = { uiState = uiState.copy(route = MainRoute.EditPassword(null)) },
                                pagePosition = { pagerState.currentPage + pagerState.currentPageOffsetFraction }
                            )
                        }
                    }
                ) { innerPadding ->
                    val bottomBarInset = innerPadding.calculateBottomPadding()
                    val tabStateHolder = rememberSaveableStateHolder()
                    CompositionLocalProvider(LocalBottomBarInset provides bottomBarInset) {
                        HorizontalPager(
                            state = pagerState,
                            key = { tabs[it].name },
                            beyondViewportPageCount = 1,
                            userScrollEnabled = pagerScrollEnabled,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(themeColors.background)
                        ) { page ->
                            val activeTab = tabs[page]
                            tabStateHolder.SaveableStateProvider(key = activeTab.name) {
                                when (activeTab) {
                                    TabItem.HOME -> HomeContent(
                                        passwords = homePasswordSnapshot,
                                        selectedCategory = uiState.selectedCategory,
                                        searchQuery = uiState.searchQuery,
                                        currentLanguage = displayedLanguage,
                                        welcomeText = welcomeText,
                                        searchPlaceholder = searchPlaceholder,
                                        passwordCount = passwordCount,
                                        securityStats = securityStats,
                                        availableCategories = categories,
                                        recentText = recentText,
                                        viewAllText = viewAllText,
                                        onCategorySelected = {
                                            uiState = uiState.copy(selectedCategory = it)
                                            onHomeCategoryChange(it)
                                        },
                                        onSearchQueryChange = {
                                            uiState = uiState.copy(searchQuery = it)
                                            onHomeSearchQueryChange(it)
                                        },
                                        onNavigateToAllPasswords = { openAllPasswords(uiState.searchQuery, uiState.selectedCategory) },
                                        onOpenAllPasswords = { openAllPasswords() },
                                        onNavigateToSecurity = { navigateToTab(TabItem.SECURITY) },
                                        onPasswordClick = { id ->
                                            passwords.find { it.id == id }?.let { item ->
                                                uiState = uiState.copy(passwordDetails = item)
                                            }
                                        },
                                        onAddPassword = { uiState = uiState.copy(route = MainRoute.EditPassword(null)) },
                                        onAddPasswordWithName = { name ->
                                            uiState = uiState.copy(route = MainRoute.EditPassword(passwordId = null, prefilledName = name))
                                        },
                                        onImportPasswords = fileActions.launchImportPicker,
                                        onLockVault = onLockVault.takeIf { preferencesManager?.hasMasterPassword == true },
                                        isLoading = isHomeLoading,
                                        errorMessage = homeErrorMessage,
                                        onRetry = onRetryData,
                                        isHealthLoading = isHealthLoading,
                                        healthErrorMessage = healthErrorMessage,
                                        searchMatchHints = homeMatchHints,
                                        scrollState = homeScrollState
                                    )

                                    TabItem.SECURITY -> SecurityContent(
                                        currentLanguage = displayedLanguage,
                                        stats = securityStats,
                                        isLoading = isHealthLoading,
                                        errorMessage = healthErrorMessage,
                                        onRetry = onRetryData,
                                        onOpenAllPasswords = { openAllPasswords() },
                                        onOpenWeakPasswords = { uiState = uiState.copy(route = MainRoute.WeakPasswords) },
                                        onOpenReusedPasswords = { uiState = uiState.copy(route = MainRoute.ReusedPasswords) },
                                        scrollState = securityScrollState
                                    )

                                    TabItem.SETTINGS -> SettingsContent(
                                        currentLanguage = displayedLanguage,
                                        preferencesManager = preferencesManager,
                                        biometricEnabled = biometricEnabled,
                                        onBiometricEnabledChange = { enabled ->
                                            val unavailableMessage = if (enabled) {
                                                biometricUnavailableMessage(context, displayedLanguage)
                                            } else {
                                                null
                                            }
                                            if (unavailableMessage == null) {
                                                biometricEnabled = enabled
                                                preferencesManager?.biometricEnabled = enabled
                                            } else {
                                                Toast.makeText(context, unavailableMessage, Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        onNavigateToImport = {
                                            fileActions.launchImportPicker()
                                        },
                                        onNavigateToExport = {
                                            uiState = uiState.copy(showExportFormatPicker = true, exportTargetIds = null)
                                        },
                                        currentTheme = currentTheme,
                                        currentThemeLabel = currentThemeLabel,
                                        themeOptions = themeOptions,
                                        onThemeSelected = { option, origin ->
                                            if (option.value != currentTheme) {
                                                val applyTheme = {
                                                    preferencesManager?.theme = option.value
                                                    onThemeChanged?.invoke()
                                                    Unit
                                                }
                                                val nextDark = when (option.value) {
                                                    "DARK" -> true
                                                    "SYSTEM" -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
                                                    else -> false
                                                }
                                                tabTransition.clear()
                                                if (appearanceTransition != null && nextDark != themeColors.isDark && touchInput) {
                                                    appearanceTransition.requestTheme(origin, applyTheme)
                                                } else {
                                                    appearanceTransition?.clear()
                                                    applyTheme()
                                                }
                                            }
                                        },
                                        languageOptions = languageOptions,
                                        onLanguageSelected = { option ->
                                            if (option.value != languageKey) {
                                                tabTransition.clear()
                                                appearanceTransition?.clear()
                                                preferencesManager?.language = option.value
                                                onThemeChanged?.invoke()
                                            }
                                        },
                                        onNavigateToHelp = { uiState = uiState.copy(route = MainRoute.Help) },
                                        onNavigateToPrivacy = { uiState = uiState.copy(route = MainRoute.Privacy) },
                                        onNavigateToAbout = { uiState = uiState.copy(route = MainRoute.About) },
                                        onNavigateToMasterPassword = { uiState = uiState.copy(route = MainRoute.MasterPasswordSetup) },
                                        onNavigateToRandomPassword = { uiState = uiState.copy(route = MainRoute.RandomPasswordSettings) },
                                        trashedCount = trashedPasswordCount,
                                        onNavigateToTrash = { uiState = uiState.copy(route = MainRoute.Trash) },
                                        scrollState = settingsScrollState,
                                        isPageActive = pagerState.currentPage == TabItem.SETTINGS.ordinal
                                    )

                                    TabItem.CLOUD -> CloudSyncContent(
                                        currentLanguage = displayedLanguage,
                                        themeColors = themeColors,
                                        preferencesManager = preferencesManager,
                                        operationState = cloudOperationState,
                                        localItemCount = passwordCount,
                                        loadAllPasswords = loadAllPasswords,
                                        replaceVaultPasswords = { restored ->
                                            onReplacePasswords?.invoke(restored)
                                        },
                                        scrollState = cloudScrollState
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
        uiState.passwordDetails?.let { item ->
            val originalId = remember { item.id }
            val allVaultPasswords by allPasswordsFlow.collectAsStateWithLifecycle(initialValue = passwords)
            val linkCandidates by linkedAccountsFlow.collectAsStateWithLifecycle(initialValue = passwords)
            val resolvedItem = allVaultPasswords.firstOrNull { it.id == item.id } ?: item
            PasswordDetailsSheet(
                password = resolvedItem,
                cardOrigin = cardOrigin.takeIf { item.id == originalId },
                currentLanguage = displayedLanguage,
                allPasswords = linkCandidates,
                onDismiss = { uiState = uiState.copy(passwordDetails = null) },
                onOpenPassword = { target ->
                    uiState = uiState.copy(passwordDetails = target)
                },
                onTogglePin = onTogglePinPassword?.let { togglePin ->
                    { target ->
                        val nextPinned = !target.isPinned
                        coroutineScope.launch {
                            runCatching { togglePin(target.id, nextPinned) }
                                .onSuccess {
                                    uiState = uiState.copy(
                                        passwordDetails = uiState.passwordDetails?.takeIf { it.id == target.id }?.copy(isPinned = nextPinned)
                                    )
                                }
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        if (displayedLanguage == AppLanguage.CHINESE) "置顶操作失败，请重试" else "Could not update pin state",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        }
                    }
                },
                onExpandToEdit = { geometry, sheetHeightPx, scrollPx ->
                    val animateExpand = touchInput && sheetHeightPx > 0f
                    if (animateExpand) {
                        if (item.id == originalId && cardOrigin.bounds != null) {
                            cardOrigin.opacityProvider = { 1f }
                        }
                        sheetExpansionHandoff = SheetExpansionHandoff(
                            item = resolvedItem,
                            geometry = geometry,
                            sheetHeightPx = sheetHeightPx,
                            scrollPx = scrollPx
                        )
                    } else {
                        sheetExpansionHandoff = null
                        cardOrigin.clearActiveMotion()
                    }
                    uiState = uiState.copy(
                        passwordDetails = null,
                        route = MainRoute.EditPassword(
                            passwordId = resolvedItem.id,
                            initialPassword = resolvedItem,
                            returnRoute = uiState.route,
                            expandFromSheet = animateExpand
                        )
                    )
                }
            )
        }
        SnackbarHost(snackbarHost, Modifier.align(Alignment.TopCenter).statusBarsPadding())
        MainOverlayLayer(
            state = overlayState,
            currentLanguage = displayedLanguage,
            onExportFormatSelected = { format ->
                uiState = uiState.copy(showExportFormatPicker = false)
                fileActions.requestExport(format)
            },
            onDismissExportPicker = { uiState = uiState.copy(showExportFormatPicker = false, exportTargetIds = null) }
        )
    }
}

private fun biometricUnavailableMessage(
    context: Context,
    language: AppLanguage
): String? {
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.BIOMETRIC_WEAK
    return when (BiometricManager.from(context).canAuthenticate(authenticators)) {
        BiometricManager.BIOMETRIC_SUCCESS -> null
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> if (language == AppLanguage.CHINESE) {
            "请先在系统设置中录入指纹"
        } else {
            "Enroll a fingerprint in system settings first."
        }
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> if (language == AppLanguage.CHINESE) {
            "此设备不支持指纹解锁"
        } else {
            "This device does not support fingerprint unlock."
        }
        else -> if (language == AppLanguage.CHINESE) {
            "指纹功能暂时不可用，请稍后重试"
        } else {
            "Fingerprint is temporarily unavailable. Try again later."
        }
    }
}

private data class SheetExpansionHandoff(
    val item: PasswordItem,
    val geometry: CardSheetGeometry,
    val sheetHeightPx: Float,
    val scrollPx: Int
)

private fun mainRouteTransition(
    initialRoute: MainRoute,
    targetRoute: MainRoute,
    layoutDirection: LayoutDirection,
    touchInput: Boolean
): ContentTransform {
    // Keyboard navigation should respond immediately, as tab navigation already does.
    if (!touchInput) return EnterTransition.None togetherWith ExitTransition.None

    // Seamless upward expansion from the details card directly into EditScreen.
    if (initialRoute !is MainRoute.EditPassword &&
        targetRoute is MainRoute.EditPassword &&
        targetRoute.expandFromSheet
    ) {
        return ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = scaleOut(
                targetScale = 0.965f,
                animationSpec = tween(MotionDuration.SheetExpand, easing = MotionEasing.Drawer)
            ) + fadeOut(
                animationSpec = tween(durationMillis = 1, delayMillis = MotionDuration.SheetExpand - 1)
            ),
            targetContentZIndex = 2f
        )
    }

    // Matching vertical exit when returning from an editor expanded from the details card.
    if (initialRoute is MainRoute.EditPassword &&
        initialRoute.expandFromSheet &&
        targetRoute !is MainRoute.EditPassword
    ) {
        return ContentTransform(
            targetContentEnter = scaleIn(
                initialScale = 0.965f,
                animationSpec = tween(MotionDuration.Emphasized + 40, easing = MotionEasing.Drawer)
            ) + fadeIn(
                animationSpec = tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)
            ),
            initialContentExit = slideOutVertically(
                targetOffsetY = { height -> height / 6 },
                animationSpec = tween(MotionDuration.Emphasized, easing = MotionEasing.EnterExit)
            ) + fadeOut(
                animationSpec = tween(MotionDuration.Exit + 40, easing = MotionEasing.EnterExit)
            ),
            targetContentZIndex = 0f
        )
    }

    val direction = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
    val movement = tween<IntOffset>(MotionDuration.Navigation, easing = MotionEasing.Drawer)
    val depth = targetRoute.navigationDepth().toFloat()
    // Push and pop traverse the same path. Only the foreground page needs a fading layer.
    return when (mainNavigationDirection(initialRoute, targetRoute)) {
        MainNavigationDirection.FORWARD -> ContentTransform(
            targetContentEnter = slideInHorizontally(movement) { direction * it / 6 } +
                fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)),
            initialContentExit = slideOutHorizontally(movement) { -direction * it / 12 },
            targetContentZIndex = depth
        )
        MainNavigationDirection.BACKWARD -> ContentTransform(
            targetContentEnter = slideInHorizontally(movement) { -direction * it / 12 },
            initialContentExit = slideOutHorizontally(movement) { direction * it / 6 } +
                fadeOut(tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)),
            targetContentZIndex = depth
        )
        MainNavigationDirection.REPLACE -> ContentTransform(
            targetContentEnter = fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)),
            initialContentExit = fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.EnterExit)),
            targetContentZIndex = depth
        )
    }
}

