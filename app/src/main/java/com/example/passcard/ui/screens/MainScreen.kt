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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.PagingData
import com.example.passcard.data.PasswordHealthSnapshot
import com.example.passcard.data.PasswordSearch
import com.example.passcard.data.PasswordSecurityStats
import com.example.passcard.ui.components.*
import com.example.passcard.ui.theme.*
import com.example.passcard.util.PreferencesManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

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
    passwordCount: Int = passwords.size,
    isHomeLoading: Boolean = false,
    homeErrorMessage: String? = null,
    healthSnapshot: PasswordHealthSnapshot? = null,
    isHealthLoading: Boolean = false,
    healthErrorMessage: String? = null,
    onRetryData: () -> Unit = {},
    pagedPasswords: Flow<PagingData<PasswordItem>> = flowOf(PagingData.empty()),
    categories: List<String> = emptyList(),
    securityStats: PasswordSecurityStats = PasswordSecurityStats(),
    loadAllPasswords: suspend () -> List<PasswordItem> = { passwords },
    allPasswordsFlow: Flow<List<PasswordItem>> = flowOf(passwords),
    loadPasswordById: (suspend (String) -> PasswordItem?)? = null,
    onHomeSearchQueryChange: (PasswordSearch) -> Unit = {},
    onHomeCategoryChange: (String?) -> Unit = {},
    onAllPasswordsSearchQueryChange: (PasswordSearch) -> Unit = {},
    onAllPasswordsCategoryChange: (String?) -> Unit = {},
    onSavePassword: (suspend (PasswordItem) -> Unit)? = null,
    onImportPasswords: (suspend (List<PasswordItem>) -> Unit)? = null,
    onReplacePasswords: (suspend (List<PasswordItem>) -> Unit)? = null,
    onDeletePassword: (suspend (String) -> Unit)? = null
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
        passwordCount = passwordCount,
        isHomeLoading = isHomeLoading,
        homeErrorMessage = homeErrorMessage,
        healthSnapshot = healthSnapshot,
        isHealthLoading = isHealthLoading,
        healthErrorMessage = healthErrorMessage,
        onRetryData = onRetryData,
        pagedPasswords = pagedPasswords,
        categories = categories,
        securityStats = securityStats,
        loadAllPasswords = loadAllPasswords,
        allPasswordsFlow = allPasswordsFlow,
        loadPasswordById = loadPasswordById,
        onHomeSearchQueryChange = onHomeSearchQueryChange,
        onHomeCategoryChange = onHomeCategoryChange,
        onAllPasswordsSearchQueryChange = onAllPasswordsSearchQueryChange,
        onAllPasswordsCategoryChange = onAllPasswordsCategoryChange,
        onSavePassword = onSavePassword,
        onImportPasswords = onImportPasswords,
        onReplacePasswords = onReplacePasswords,
        onDeletePassword = onDeletePassword,
        modifier = modifier
    )
}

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
    passwordCount: Int = passwords.size,
    isHomeLoading: Boolean = false,
    homeErrorMessage: String? = null,
    healthSnapshot: PasswordHealthSnapshot? = null,
    isHealthLoading: Boolean = false,
    healthErrorMessage: String? = null,
    onRetryData: () -> Unit = {},
    pagedPasswords: Flow<PagingData<PasswordItem>> = flowOf(PagingData.empty()),
    categories: List<String> = emptyList(),
    securityStats: PasswordSecurityStats = PasswordSecurityStats(),
    loadAllPasswords: suspend () -> List<PasswordItem> = { passwords },
    allPasswordsFlow: Flow<List<PasswordItem>> = flowOf(passwords),
    loadPasswordById: (suspend (String) -> PasswordItem?)? = null,
    onHomeSearchQueryChange: (PasswordSearch) -> Unit = {},
    onHomeCategoryChange: (String?) -> Unit = {},
    onAllPasswordsSearchQueryChange: (PasswordSearch) -> Unit = {},
    onAllPasswordsCategoryChange: (String?) -> Unit = {},
    onSavePassword: (suspend (PasswordItem) -> Unit)? = null,
    onImportPasswords: (suspend (List<PasswordItem>) -> Unit)? = null,
    onReplacePasswords: (suspend (List<PasswordItem>) -> Unit)? = null,
    onDeletePassword: (suspend (String) -> Unit)? = null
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
    val homeScrollState = rememberLazyListState()
    val securityScrollState = rememberScrollState()
    val cloudScrollState = rememberLazyListState()
    val allPasswordsListState = rememberLazyListState()
    val settingsScrollState = rememberScrollState()
    val helpScrollState = rememberScrollState()
    val stateHolder = navigationState ?: remember { MainNavigationState() }
    var allPasswordsSearchQuery by stateHolder.allPasswordsSearchQuery
    var allPasswordsCategory by stateHolder.allPasswordsCategory
    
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
            listOf(
                DropdownOption(if (displayedLanguage == AppLanguage.CHINESE) "浅色" else "Light", "LIGHT"),
                DropdownOption(if (displayedLanguage == AppLanguage.CHINESE) "深色" else "Dark", "DARK"),
                DropdownOption(if (displayedLanguage == AppLanguage.CHINESE) "跟随系统" else "System", "SYSTEM")
            )
        }
        val languageOptions = remember {
            listOf(
                DropdownOption("中文", "CHINESE"),
                DropdownOption("English", "ENGLISH")
            )
        }
        val themeOptionSet = remember(themeOptions) { DropdownOptionSet(themeOptions) }
        val languageOptionSet = remember(languageOptions) { DropdownOptionSet(languageOptions) }
        val overlayState = remember(
            uiState.showThemeDropdown,
            uiState.themeDropdownOffset,
            uiState.themeDropdownSize,
            uiState.showLanguageDropdown,
            uiState.languageDropdownOffset,
            uiState.languageDropdownSize,
            uiState.showExportFormatPicker,
            uiState.fileOperationStage
        ) {
            MainOverlayUiState(
                showThemeDropdown = uiState.showThemeDropdown,
                themeDropdownOffset = uiState.themeDropdownOffset,
                themeDropdownSize = uiState.themeDropdownSize,
                showLanguageDropdown = uiState.showLanguageDropdown,
                languageDropdownOffset = uiState.languageDropdownOffset,
                languageDropdownSize = uiState.languageDropdownSize,
                showExportFormatPicker = uiState.showExportFormatPicker,
                fileOperationStage = uiState.fileOperationStage
            )
        }

        val currentThemeLabel = themeOptions.find { it.value == currentTheme }?.label
            ?: (if (displayedLanguage == AppLanguage.CHINESE) "浅色" else "Light")
        val currentLanguageLabel = languageOptions.find { it.value == languageKey }?.label ?: "中文"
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

    fun selectTab(tab: TabItem) {
        if (tab == uiState.selectedTab) return
        appearanceTransition?.clear()
        val updateTab = {
            uiState = uiState.copy(selectedTab = tab, showThemeDropdown = false, showLanguageDropdown = false)
        }
        if (touchInput) {
            val logicalDirection = if (tab.ordinal > uiState.selectedTab.ordinal) 1 else -1
            val direction = if (layoutDirection == LayoutDirection.Rtl) -logicalDirection else logicalDirection
            tabTransition.requestNavigation(direction, updateTab)
        } else {
            tabTransition.clear()
            updateTab()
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
                val allVaultPasswords by allPasswordsFlow.collectAsStateWithLifecycle(initialValue = passwords)
                val cachedPassword = route.initialPassword
                    ?: route.passwordId?.let { id ->
                        allVaultPasswords.find { it.id == id } ?: passwords.find { it.id == id }
                    }
                val resolvedState by produceState(
                    initialValue = (cachedPassword != null || route.passwordId == null || loadPasswordById == null) to cachedPassword,
                    key1 = route.passwordId,
                    key2 = cachedPassword
                ) {
                    if (cachedPassword != null || route.passwordId == null || loadPasswordById == null) {
                        value = true to cachedPassword
                    } else {
                        val fetched = runCatching { loadPasswordById(route.passwordId) }.getOrNull()
                        value = true to fetched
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
                                onOpenLinkedRecord = { target ->
                                    uiState = uiState.copy(route = navigateToLinkedEditRoute(route, target))
                                },
                                onBack = { uiState = uiState.copy(route = route.returnRoute) },
                                onSave = { updatedPassword ->
                                    onSavePassword?.invoke(updatedPassword)
                                },
                                onDelete = {
                                    route.passwordId?.let { onDeletePassword?.invoke(it) }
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
                BackHandler { uiState = uiState.copy(route = MainRoute.Tabs) }
                Box(modifier = Modifier.fillMaxSize()) {
                    AllPasswordsScreen(
                        currentLanguage = displayedLanguage,
                        onBack = { uiState = uiState.copy(route = MainRoute.Tabs) },
                        pagedPasswords = pagedPasswords,
                        passwordCount = passwordCount,
                        categories = categories,
                        selectedCategory = allPasswordsCategory,
                        onCategorySelected = { category ->
                            allPasswordsCategory = category
                            onAllPasswordsCategoryChange(category)
                        },
                        onAddPassword = { uiState = uiState.copy(route = MainRoute.EditPassword(null, returnRoute = MainRoute.AllPasswords)) },
                        searchQuery = allPasswordsSearchQuery,
                        onSearchQueryChange = { query ->
                            allPasswordsSearchQuery = query
                            onAllPasswordsSearchQueryChange(query)
                        },
                        listState = allPasswordsListState,
                        onPasswordClick = { item -> uiState = uiState.copy(passwordDetails = item) }
                    )
                }
            }

            MainRoute.Help -> {
                BackHandler { uiState = uiState.copy(route = MainRoute.Tabs) }
                Box(modifier = Modifier.fillMaxSize()) {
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
                BackHandler { uiState = uiState.copy(route = MainRoute.Help) }
                Box(modifier = Modifier.fillMaxSize()) {
                    SearchHelpContent(
                        currentLanguage = displayedLanguage,
                        onBack = { uiState = uiState.copy(route = MainRoute.Help) }
                    )
                }
            }

            MainRoute.CloudBackupHelp -> {
                BackHandler { uiState = uiState.copy(route = MainRoute.Help) }
                Box(modifier = Modifier.fillMaxSize()) {
                    CloudBackupHelpContent(
                        currentLanguage = displayedLanguage,
                        onBack = { uiState = uiState.copy(route = MainRoute.Help) }
                    )
                }
            }

            MainRoute.Privacy -> {
                BackHandler { uiState = uiState.copy(route = MainRoute.Tabs) }
                Box(modifier = Modifier.fillMaxSize()) {
                    PrivacyContent(currentLanguage = displayedLanguage, onBack = { uiState = uiState.copy(route = MainRoute.Tabs) })
                }
            }

            MainRoute.About -> {
                BackHandler { uiState = uiState.copy(route = MainRoute.Tabs) }
                Box(modifier = Modifier.fillMaxSize()) {
                    AboutContent(currentLanguage = displayedLanguage, onBack = { uiState = uiState.copy(route = MainRoute.Tabs) })
                }
            }

            MainRoute.MasterPasswordSetup -> {
                BackHandler { uiState = uiState.copy(route = MainRoute.Tabs) }
                Box(modifier = Modifier.fillMaxSize()) {
                    SetupMasterPasswordScreen(
                        preferencesManager = preferencesManager ?: return@routeContent,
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
                BackHandler { uiState = uiState.copy(route = MainRoute.Tabs) }
                Box(modifier = Modifier.fillMaxSize()) {
                    RandomPasswordSettingsScreen(
                        preferencesManager = preferencesManager,
                        currentLanguage = displayedLanguage,
                        onBack = { uiState = uiState.copy(route = MainRoute.Tabs) }
                    )
                }
            }

            MainRoute.WeakPasswords -> {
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

            MainRoute.ReusedPasswords -> {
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

            MainRoute.Tabs -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = themeColors.background,
                    bottomBar = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(bottom = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TabBar(
                                selectedTab = uiState.selectedTab,
                                isChinese = displayedLanguage == AppLanguage.CHINESE,
                                onTabSelected = ::selectTab,
                                onAddClick = { uiState = uiState.copy(route = MainRoute.EditPassword(null)) }
                            )
                        }
                    }
                ) { innerPadding ->
                    AppearanceTransitionHost(
                        controller = tabTransition,
                        provideController = false,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .background(themeColors.background)
                    ) {
                            when (uiState.selectedTab) {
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
                                onNavigateToSecurity = { selectTab(TabItem.SECURITY) },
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
                                    uiState = uiState.copy(showExportFormatPicker = true)
                                },
                                onThemeDropdownToggle = { offset, size ->
                                    uiState = uiState.copy(
                                        showThemeDropdown = !uiState.showThemeDropdown,
                                        themeDropdownOffset = offset,
                                        themeDropdownSize = size,
                                        showLanguageDropdown = false
                                    )
                                },
                                currentThemeLabel = currentThemeLabel,
                                onLanguageDropdownToggle = { offset, size ->
                                    uiState = uiState.copy(
                                        showLanguageDropdown = !uiState.showLanguageDropdown,
                                        languageDropdownOffset = offset,
                                        languageDropdownSize = size,
                                        showThemeDropdown = false
                                    )
                                },
                                currentLanguageLabel = currentLanguageLabel,
                                onNavigateToHelp = { uiState = uiState.copy(route = MainRoute.Help) },
                                onNavigateToPrivacy = { uiState = uiState.copy(route = MainRoute.Privacy) },
                                onNavigateToAbout = { uiState = uiState.copy(route = MainRoute.About) },
                                onNavigateToMasterPassword = { uiState = uiState.copy(route = MainRoute.MasterPasswordSetup) },
                                onNavigateToRandomPassword = { uiState = uiState.copy(route = MainRoute.RandomPasswordSettings) },
                                scrollState = settingsScrollState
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
        uiState.passwordDetails?.let { item ->
            val originalId = remember { item.id }
            val allVaultPasswords by allPasswordsFlow.collectAsStateWithLifecycle(initialValue = passwords)
            val resolvedItem = allVaultPasswords.firstOrNull { it.id == item.id } ?: item
            PasswordDetailsSheet(
                password = resolvedItem,
                cardOrigin = cardOrigin.takeIf { item.id == originalId },
                currentLanguage = displayedLanguage,
                allPasswords = allVaultPasswords,
                onDismiss = { uiState = uiState.copy(passwordDetails = null) },
                onOpenPassword = { target ->
                    uiState = uiState.copy(passwordDetails = target)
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
            currentTheme = currentTheme,
            languageKey = languageKey,
            themeOptions = themeOptionSet,
            languageOptions = languageOptionSet,
            onDismissTheme = { uiState = uiState.copy(showThemeDropdown = false) },
            onThemeSelected = { option, origin ->
                uiState = uiState.copy(showThemeDropdown = false)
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
            onDismissLanguage = { uiState = uiState.copy(showLanguageDropdown = false) },
            onLanguageSelected = { option ->
                uiState = uiState.copy(showLanguageDropdown = false)
                if (option.value != languageKey) {
                    val applyLanguage = {
                        preferencesManager?.language = option.value
                        onThemeChanged?.invoke()
                        Unit
                    }
                    tabTransition.clear()
                    if (appearanceTransition != null && touchInput) {
                        appearanceTransition.requestLanguage(applyLanguage)
                    } else {
                        appearanceTransition?.clear()
                        applyLanguage()
                    }
                }
            },
            onExportFormatSelected = { format ->
                uiState = uiState.copy(showExportFormatPicker = false)
                fileActions.requestExport(format)
            },
            onDismissExportPicker = { uiState = uiState.copy(showExportFormatPicker = false) }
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
    val transition = when (mainNavigationDirection(initialRoute, targetRoute)) {
        MainNavigationDirection.FORWARD -> {
            slideInHorizontally(
                initialOffsetX = { width -> direction * width / 12 },
                animationSpec = tween(MotionDuration.Emphasized, easing = MotionEasing.EnterExit)
            ) + fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)) togetherWith slideOutHorizontally(
                targetOffsetX = { width -> -direction * width / 24 },
                animationSpec = tween(MotionDuration.Exit, easing = MotionEasing.EnterExit)
            ) + fadeOut(tween(MotionDuration.Exit, easing = MotionEasing.EnterExit))
        }

        MainNavigationDirection.BACKWARD -> {
            slideInHorizontally(
                initialOffsetX = { width -> -direction * width / 24 },
                animationSpec = tween(MotionDuration.Emphasized, easing = MotionEasing.EnterExit)
            ) + fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)) togetherWith slideOutHorizontally(
                targetOffsetX = { width -> direction * width / 12 },
                animationSpec = tween(MotionDuration.Exit, easing = MotionEasing.EnterExit)
            ) + fadeOut(tween(MotionDuration.Exit, easing = MotionEasing.EnterExit))
        }

        MainNavigationDirection.REPLACE -> {
            fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EnterExit)) togetherWith
                fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.EnterExit))
        }
    }
    return transition
}

