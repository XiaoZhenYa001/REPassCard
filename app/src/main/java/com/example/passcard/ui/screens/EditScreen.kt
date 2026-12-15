package com.example.passcard.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.passcard.data.CustomField
import com.example.passcard.data.CustomFieldsCodec
import com.example.passcard.data.LinkedAccountGraph
import com.example.passcard.data.PasswordAssessment
import com.example.passcard.data.PasswordCategories
import com.example.passcard.data.PasswordHealthAnalyzer
import com.example.passcard.data.PasswordWeakReason
import com.example.passcard.ui.components.*
import com.example.passcard.ui.theme.*
import com.example.passcard.util.LocalIconImage
import com.example.passcard.util.PasswordCharacterGroup
import com.example.passcard.util.PasswordIconStorage
import com.example.passcard.util.PasswordIconType
import com.example.passcard.util.RandomPasswordGenerator
import com.example.passcard.util.RandomPasswordSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ICON_PICKER_MIME_TYPES = arrayOf(
    "image/*",
    "image/svg+xml",
    "application/svg+xml",
    "text/xml",
    "application/xml",
    "*/*"
)

private enum class ExtraFieldKey {
    WEBSITE,
    PHONE,
    EMAIL,
    CATEGORY,
    NOTE
}

private enum class EditSheetMode {
    ADD_INFO,
    PICK_CATEGORY,
    CREATE_CATEGORY,
    PICK_LINKED_ACCOUNT,
    ADD_CUSTOM_FIELD
}

data class EditUiState(
    val id: String = "",
    val name: String = "",
    val username: String = "",
    val phone: String = "",
    val email: String = "",
    val password: String = "",
    val category: String = "",
    val note: String = "",
    val iconType: String = PasswordIconType.GENERATED,
    val iconValue: String = "",
    val isNew: Boolean = true,
    val website: String = "",
    val linkedAccountId: String = "",
    val customFields: List<CustomField> = emptyList()
)

// EditUiState 的 Saver，用于 rememberSaveable 防止屏幕旋转数据丢失
val EditUiStateSaver = listSaver<EditUiState, Any>(
    save = { state ->
        listOf(
            state.id,
            state.name,
            state.username,
            state.phone,
            state.email,
            state.password,
            state.category,
            state.note,
            state.iconType,
            state.iconValue,
            state.isNew,
            state.website,
            state.linkedAccountId,
            CustomFieldsCodec.encode(state.customFields)
        )
    },
    restore = { list ->
        EditUiState(
            id = list[0] as String,
            name = list[1] as String,
            username = list[2] as String,
            phone = list[3] as String,
            email = list[4] as String,
            password = list[5] as String,
            category = list[6] as String,
            note = list[7] as String,
            iconType = list[8] as String,
            iconValue = list[9] as String,
            isNew = list[10] as Boolean,
            website = list.getOrNull(11) as? String ?: "",
            linkedAccountId = list.getOrNull(12) as? String ?: "",
            customFields = CustomFieldsCodec.decode(list.getOrNull(13) as? String)
        )
    }
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EditScreen(
    onBack: () -> Unit,
    onSave: suspend (PasswordItem) -> Unit,
    onDelete: suspend () -> Unit,
    modifier: Modifier = Modifier,
    password: PasswordItem? = null,
    prefilledName: String = "",
    currentLanguage: AppLanguage = AppLanguage.CHINESE,
    randomPasswordSpec: RandomPasswordSpec? = null,
    availableCategories: List<String> = emptyList(),
    loadAllPasswords: suspend () -> List<PasswordItem> = { emptyList() },
    allPasswords: List<PasswordItem> = emptyList(),
    onOpenLinkedRecord: ((PasswordItem) -> Unit)? = null
) {
    val themeColors = LocalThemeColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }
    var snackbarJob by remember { mutableStateOf<Job?>(null) }
    val isZh = currentLanguage == AppLanguage.CHINESE

    fun triggerHaptic(type: HapticFeedbackType = HapticFeedbackType.TextHandleMove) {
        if (touchInput) haptic.performHapticFeedback(type)
    }

    val nameFocus = remember { FocusRequester() }
    val accountFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val websiteFocus = remember { FocusRequester() }
    val phoneFocus = remember { FocusRequester() }
    val emailFocus = remember { FocusRequester() }
    val noteFocus = remember { FocusRequester() }
    val customFocusPool = remember { mutableListOf<FocusRequester>() }

    val websiteBringIntoView = remember { BringIntoViewRequester() }
    val phoneBringIntoView = remember { BringIntoViewRequester() }
    val emailBringIntoView = remember { BringIntoViewRequester() }
    val categoryBringIntoView = remember { BringIntoViewRequester() }
    val noteBringIntoView = remember { BringIntoViewRequester() }
    val customBringIntoView = remember { BringIntoViewRequester() }

    val generationSpec = remember(randomPasswordSpec) {
        (randomPasswordSpec ?: RandomPasswordSpec()).normalized()
    }

    val initialState = remember(password, prefilledName) {
        if (password != null) {
            EditUiState(
                id = password.id,
                name = password.name,
                username = password.username,
                phone = password.phone,
                email = password.email,
                website = password.website,
                password = password.password,
                category = password.category,
                note = password.note,
                iconType = password.iconType,
                iconValue = password.iconValue,
                isNew = false,
                linkedAccountId = password.linkedAccountId,
                customFields = password.customFields
            )
        } else {
            EditUiState(name = prefilledName)
        }
    }

    var uiState by rememberSaveable(password?.id, prefilledName, stateSaver = EditUiStateSaver) {
        mutableStateOf(initialState)
    }

    val initialExtraKeys = remember(password) {
        buildList {
            if (password != null) {
                if (password.website.isNotBlank()) add(ExtraFieldKey.WEBSITE)
                if (password.phone.isNotBlank()) add(ExtraFieldKey.PHONE)
                if (password.email.isNotBlank()) add(ExtraFieldKey.EMAIL)
                if (password.category.isNotBlank()) add(ExtraFieldKey.CATEGORY)
                if (password.note.isNotBlank()) add(ExtraFieldKey.NOTE)
            }
        }.joinToString(",") { it.name }
    }
    var visibleExtraKeysSerialized by rememberSaveable(password?.id) {
        mutableStateOf(initialExtraKeys)
    }
    // Undo runs after recomposition and must read the fields currently on screen.
    val visibleExtraFields by remember(password?.id) {
        derivedStateOf {
            visibleExtraKeysSerialized.split(",").mapNotNull { token ->
                ExtraFieldKey.entries.firstOrNull { it.name == token }
            }
        }
    }

    fun setVisibleExtraFields(fields: List<ExtraFieldKey>) {
        visibleExtraKeysSerialized = fields.distinct().joinToString(",") { it.name }
    }

    var showLocalPassword by rememberSaveable(password?.id) {
        mutableStateOf(password == null || password.password.isNotEmpty() || password.linkedAccountId.isBlank())
    }
    val hidePasswordRow = uiState.linkedAccountId.isNotBlank() && uiState.password.isEmpty() && !showLocalPassword

    var fallbackVaultItems by remember { mutableStateOf<List<PasswordItem>>(emptyList()) }
    LaunchedEffect(allPasswords.isEmpty()) {
        if (allPasswords.isEmpty()) {
            fallbackVaultItems = runCatching { withContext(Dispatchers.IO) { loadAllPasswords() } }.getOrDefault(emptyList())
        }
    }
    val vaultItems = if (allPasswords.isNotEmpty()) allPasswords else fallbackVaultItems

    val linkedAccount = remember(uiState.linkedAccountId, vaultItems) {
        if (uiState.linkedAccountId.isBlank()) null else vaultItems.firstOrNull { it.id == uiState.linkedAccountId }
    }
    val linkedPlatforms = remember(uiState.id, uiState.isNew, vaultItems) {
        if (uiState.isNew || uiState.id.isBlank()) emptyList()
        else LinkedAccountGraph.linkedPlatformsFor(uiState.id, vaultItems)
    }

    // Keep the previous result visible during the debounce so typing doesn't move the form.
    val passwordAssessment by produceState<PasswordAssessment?>(
        initialValue = null,
        key1 = uiState.password
    ) {
        val candidate = uiState.password
        if (candidate.isEmpty()) {
            value = null
            return@produceState
        }
        delay(100)
        val assessed = withContext(Dispatchers.Default) {
            PasswordHealthAnalyzer.assessPassword(candidate)
        }
        value = assessed
    }

    val categories = remember(availableCategories, uiState.category) {
        PasswordCategories.availableKeys(PasswordCategories.commonKeys + availableCategories + uiState.category)
            .filter { it.isNotEmpty() }
    }

    val hasChanges = uiState != initialState
    val isScrolled by remember { derivedStateOf { scrollState.value > 4 } }

    var pendingLeaveAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var generatedCandidate by remember { mutableStateOf<String?>(null) }
    var regenerateTick by remember { mutableIntStateOf(0) }
    if (generatedCandidate != null) OnCredentialSurfacePaused { generatedCandidate = null }

    var activeSheet by remember { mutableStateOf<EditSheetMode?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    var shakeTrigger by remember { mutableIntStateOf(0) }
    var iconPopTrigger by remember { mutableIntStateOf(0) }
    var passwordFlashTrigger by remember { mutableIntStateOf(0) }
    var linkFlashTrigger by remember { mutableIntStateOf(0) }
    var lastAddedExtraKey by remember { mutableStateOf<ExtraFieldKey?>(null) }
    var extraFlashTrigger by remember { mutableIntStateOf(0) }
    var lastAddedCustomIndex by remember { mutableIntStateOf(-1) }
    var customFlashTrigger by remember { mutableIntStateOf(0) }

    fun requestLeave(action: () -> Unit) {
        if (isSaving) return
        if (hasChanges) {
            pendingLeaveAction = action
        } else {
            action()
        }
    }

    BackHandler { requestLeave(onBack) }

    // Icon picker state (retaining full PassCard image/emoji/generated icon capabilities)
    val originalIconType = password?.iconType ?: PasswordIconType.GENERATED
    val originalIconValue = password?.iconValue.orEmpty()
    var showIconPicker by remember { mutableStateOf(false) }
    var pickerIconType by remember { mutableStateOf(uiState.iconType) }
    var pickerIconValue by remember { mutableStateOf(uiState.iconValue) }
    var deleteOldIconOnSave by rememberSaveable { mutableStateOf(true) }
    var localImages by remember { mutableStateOf<List<LocalIconImage>>(emptyList()) }
    var busyImageUri by remember { mutableStateOf<String?>(null) }
    var isImportingImage by remember { mutableStateOf(false) }

    fun showImageError(error: Throwable) {
        Toast.makeText(
            context,
            error.message ?: if (isZh) "图片处理失败" else "Image processing failed",
            Toast.LENGTH_LONG
        ).show()
    }

    fun hasImageReadPermission(): Boolean {
        return PasswordIconStorage.requiredReadPermissions().any { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun loadLocalImages() {
        scope.launch {
            val result = withContext(Dispatchers.IO) { PasswordIconStorage.listLocalImages(context) }
            result.onSuccess { localImages = it }
                .onFailure { showImageError(it) }
        }
    }

    val imagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            loadLocalImages()
        } else {
            val message = if (isZh) {
                "无法读取本地图片：请允许图片访问权限，或使用上传按钮选择图片。"
            } else {
                "Cannot read local images. Allow image access or use Upload to pick an image."
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    fun refreshLocalImages() {
        if (!hasImageReadPermission()) {
            imagePermissionLauncher.launch(PasswordIconStorage.requiredReadPermissions())
        } else {
            loadLocalImages()
        }
    }

    val uploadIconLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        scope.launch {
            isImportingImage = true
            val result = withContext(Dispatchers.IO) { PasswordIconStorage.importPickedIcon(context, uri) }
            result.onSuccess { saved ->
                pickerIconType = PasswordIconType.IMAGE
                pickerIconValue = saved.uriString
                refreshLocalImages()
                saved.warning?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
            }.onFailure { showImageError(it) }
            isImportingImage = false
        }
    }

    fun processLocalImage(image: LocalIconImage) {
        scope.launch {
            busyImageUri = image.uriString
            val result = withContext(Dispatchers.IO) { PasswordIconStorage.optimizeLibraryImage(context, image) }
            result.onSuccess { saved ->
                pickerIconType = PasswordIconType.IMAGE
                pickerIconValue = saved.uriString
                refreshLocalImages()
                saved.warning?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
            }.onFailure { showImageError(it) }
            busyImageUri = null
        }
    }

    fun shouldShowDeleteOldIconOption(): Boolean {
        return originalIconType == PasswordIconType.IMAGE &&
            originalIconValue.isNotBlank() &&
            (pickerIconType != originalIconType || pickerIconValue != originalIconValue)
    }

    suspend fun deleteOldIconIfNeeded() {
        if (!deleteOldIconOnSave) return
        if (originalIconType != PasswordIconType.IMAGE || originalIconValue.isBlank()) return
        if (uiState.iconType == originalIconType && uiState.iconValue == originalIconValue) return

        val referenceCount = runCatching {
            loadAllPasswords().count { item ->
                item.iconType == PasswordIconType.IMAGE && item.iconValue == originalIconValue
            }
        }.getOrDefault(Int.MAX_VALUE)

        if (referenceCount == 0) {
            val result = withContext(Dispatchers.IO) { PasswordIconStorage.deleteIcon(context, originalIconValue) }
            result.onFailure { showImageError(it) }
        }
    }

    fun buildSaveItem(): PasswordItem? {
        val cleanedCustom = CustomFieldsCodec.sanitize(uiState.customFields)
        val isAllBlank = uiState.name.isBlank() &&
            uiState.username.isBlank() &&
            uiState.phone.isBlank() &&
            uiState.email.isBlank() &&
            uiState.website.isBlank() &&
            uiState.password.isBlank() &&
            uiState.category.isBlank() &&
            uiState.note.isBlank() &&
            uiState.linkedAccountId.isBlank() &&
            cleanedCustom.isEmpty()

        if (isAllBlank) {
            shakeTrigger++
            triggerHaptic(HapticFeedbackType.LongPress)
            runCatching { nameFocus.requestFocus() }
            val message = if (isZh) "请至少填写一项信息" else "Please fill at least one field"
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            return null
        }

        val now = System.currentTimeMillis()
        val id = uiState.id.ifEmpty { java.util.UUID.randomUUID().toString() }
        val safeLinkedId = if (uiState.linkedAccountId == id) "" else uiState.linkedAccountId
        return PasswordItem(
            id = id,
            name = uiState.name,
            username = uiState.username,
            phone = uiState.phone,
            email = uiState.email,
            website = uiState.website,
            password = uiState.password,
            category = PasswordCategories.key(uiState.category),
            note = uiState.note,
            iconType = uiState.iconType,
            iconValue = uiState.iconValue,
            createdAt = password?.createdAt ?: now,
            updatedAt = now,
            revision = password?.revision ?: 0L,
            deviceId = password?.deviceId.orEmpty(),
            deletedAt = password?.deletedAt,
            linkedAccountId = safeLinkedId,
            customFields = cleanedCustom
        )
    }

    fun showUndoSnackbar(message: String, onUndo: () -> Unit) {
        snackbarJob?.cancel()
        snackbarJob = scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (isZh) "撤销" else "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                triggerHaptic()
                onUndo()
            }
        }
    }

    fun addExtraField(key: ExtraFieldKey) {
        if (key !in visibleExtraFields) {
            setVisibleExtraFields(visibleExtraFields + key)
        }
        lastAddedExtraKey = key
        extraFlashTrigger++
        triggerHaptic()
        scope.launch {
            delay(120)
            val bringIntoView = when (key) {
                ExtraFieldKey.WEBSITE -> websiteBringIntoView
                ExtraFieldKey.PHONE -> phoneBringIntoView
                ExtraFieldKey.EMAIL -> emailBringIntoView
                ExtraFieldKey.CATEGORY -> categoryBringIntoView
                ExtraFieldKey.NOTE -> noteBringIntoView
            }
            runCatching { bringIntoView.bringIntoView() }
            when (key) {
                ExtraFieldKey.WEBSITE -> runCatching { websiteFocus.requestFocus() }
                ExtraFieldKey.PHONE -> runCatching { phoneFocus.requestFocus() }
                ExtraFieldKey.EMAIL -> runCatching { emailFocus.requestFocus() }
                ExtraFieldKey.NOTE -> runCatching { noteFocus.requestFocus() }
                ExtraFieldKey.CATEGORY -> Unit
            }
        }
    }

    fun removeExtraField(key: ExtraFieldKey) {
        val currentList = visibleExtraFields
        val removedIndex = currentList.indexOf(key)
        val previousValue = when (key) {
            ExtraFieldKey.WEBSITE -> uiState.website
            ExtraFieldKey.PHONE -> uiState.phone
            ExtraFieldKey.EMAIL -> uiState.email
            ExtraFieldKey.CATEGORY -> uiState.category
            ExtraFieldKey.NOTE -> uiState.note
        }
        val fieldLabel = when (key) {
            ExtraFieldKey.WEBSITE -> if (isZh) "网址" else "Website"
            ExtraFieldKey.PHONE -> if (isZh) "手机号" else "Phone number"
            ExtraFieldKey.EMAIL -> if (isZh) "联系邮箱" else "Contact email"
            ExtraFieldKey.CATEGORY -> if (isZh) "分类" else "Category"
            ExtraFieldKey.NOTE -> if (isZh) "备注" else "Note"
        }
        setVisibleExtraFields(currentList - key)
        uiState = when (key) {
            ExtraFieldKey.WEBSITE -> uiState.copy(website = "")
            ExtraFieldKey.PHONE -> uiState.copy(phone = "")
            ExtraFieldKey.EMAIL -> uiState.copy(email = "")
            ExtraFieldKey.CATEGORY -> uiState.copy(category = "")
            ExtraFieldKey.NOTE -> uiState.copy(note = "")
        }
        triggerHaptic()
        if (previousValue.isNotBlank()) {
            showUndoSnackbar(
                message = if (isZh) "已移除「$fieldLabel」" else "Removed \"$fieldLabel\""
            ) {
                val restoredFields = visibleExtraFields.toMutableList()
                if (key in restoredFields) return@showUndoSnackbar
                val insertAt = removedIndex.coerceIn(0, restoredFields.size)
                restoredFields.add(insertAt, key)
                setVisibleExtraFields(restoredFields)
                uiState = when (key) {
                    ExtraFieldKey.WEBSITE -> uiState.copy(website = previousValue)
                    ExtraFieldKey.PHONE -> uiState.copy(phone = previousValue)
                    ExtraFieldKey.EMAIL -> uiState.copy(email = previousValue)
                    ExtraFieldKey.CATEGORY -> uiState.copy(category = previousValue)
                    ExtraFieldKey.NOTE -> uiState.copy(note = previousValue)
                }
                lastAddedExtraKey = key
                extraFlashTrigger++
            }
        }
    }

    while (customFocusPool.size < uiState.customFields.size) {
        customFocusPool.add(FocusRequester())
    }
    val trailingFocusOrder = buildList<FocusRequester> {
        if (!hidePasswordRow) add(passwordFocus)
        visibleExtraFields.forEach { key ->
            when (key) {
                ExtraFieldKey.WEBSITE -> add(websiteFocus)
                ExtraFieldKey.PHONE -> add(phoneFocus)
                ExtraFieldKey.EMAIL -> add(emailFocus)
                ExtraFieldKey.NOTE -> add(noteFocus)
                ExtraFieldKey.CATEGORY -> Unit
            }
        }
        uiState.customFields.indices.forEach { idx ->
            add(customFocusPool[idx])
        }
    }
    fun nextFocusAfter(current: FocusRequester): FocusRequester? {
        val idx = trailingFocusOrder.indexOf(current)
        return if (idx in 0 until trailingFocusOrder.lastIndex) trailingFocusOrder[idx + 1] else null
    }
    fun keyboardOptionsFor(next: FocusRequester?) = KeyboardOptions(
        imeAction = if (next != null) ImeAction.Next else ImeAction.Done
    )
    fun keyboardActionsFor(next: FocusRequester?) = KeyboardActions(
        onNext = { next?.let { runCatching { it.requestFocus() } } ?: focusManager.clearFocus() },
        onDone = { focusManager.clearFocus() }
    )

    val headerBorderColor by animateColorAsState(
        targetValue = if (isScrolled) themeColors.border else Color.Transparent,
        animationSpec = tween(if (touchInput) MotionDuration.Standard else 0),
        label = "editor_header_border"
    )
    val saveBgColor by animateColorAsState(
        targetValue = if (hasChanges) themeColors.primary else themeColors.primaryLight,
        animationSpec = tween(if (touchInput) MotionDuration.Standard else 0),
        label = "save_btn_bg"
    )
    val saveContentColor by animateColorAsState(
        targetValue = if (hasChanges) themeColors.onPrimary else themeColors.primary,
        animationSpec = tween(if (touchInput) MotionDuration.Standard else 0),
        label = "save_btn_fg"
    )
    val saveBorderColor by animateColorAsState(
        targetValue = if (hasChanges) Color.Transparent else themeColors.primary.copy(alpha = 0.24f),
        animationSpec = tween(if (touchInput) MotionDuration.Standard else 0),
        label = "save_btn_border"
    )

    val expandDuration = if (touchInput) MotionDuration.Emphasized else 0
    val collapseDuration = if (touchInput) MotionDuration.Exit else 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(themeColors.background)
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        // Sticky scroll-aware top bar (Cancel | Title | Save)
        Surface(
            color = themeColors.background,
            shadowElevation = if (isScrolled && !themeColors.isDark) 3.dp else 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = Spacing16, vertical = Spacing6)
                ) {
                    PressableScale(
                        onClick = { requestLeave(onBack) },
                        enabled = !isSaving,
                        modifier = Modifier.align(Alignment.CenterStart)
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(Radius10))
                                .padding(horizontal = Spacing8, vertical = Spacing6),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = if (isZh) "取消" else "Cancel",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.W500
                                ),
                                color = themeColors.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = if (uiState.isNew) {
                            if (isZh) "新建记录" else "New record"
                        } else {
                            if (isZh) "编辑记录" else "Edit record"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.W700,
                            letterSpacing = (-0.2).sp
                        ),
                        color = themeColors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 84.dp)
                    )

                    PressableScale(
                        enabled = !isSaving,
                        modifier = Modifier.align(Alignment.CenterEnd),
                        onClick = {
                            val item = buildSaveItem() ?: return@PressableScale
                            isSaving = true
                            scope.launch {
                                try {
                                    onSave(item)
                                    deleteOldIconIfNeeded()
                                    onBack()
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    Toast.makeText(
                                        context,
                                        if (isZh) "保存失败，请重试。" else "Save failed. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } finally {
                                    isSaving = false
                                }
                            }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(Radius12))
                                .background(saveBgColor)
                                .border(1.dp, saveBorderColor, RoundedCornerShape(Radius12))
                                .padding(horizontal = Spacing16, vertical = Spacing8),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isSaving) {
                                    if (isZh) "保存中…" else "Saving…"
                                } else {
                                    AppStrings.save(currentLanguage)
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.W600
                                ),
                                color = saveContentColor
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = headerBorderColor)
            }
        }

        // Scrollable editor body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = Spacing20)
                .padding(top = Spacing14, bottom = 44.dp)
        ) {
            // Hero Identity Card
            EditIdentityCard(
                name = uiState.name,
                onNameChange = { uiState = uiState.copy(name = it) },
                iconType = uiState.iconType,
                iconValue = uiState.iconValue,
                enabled = !isSaving,
                labelText = if (isZh) "服务名称" else "Service name",
                placeholderText = if (isZh) "输入名称" else "Enter name",
                changeIconDescription = AppStrings.changeIcon(currentLanguage),
                nameFocusRequester = nameFocus,
                onAvatarClick = {
                    if (isSaving) return@EditIdentityCard
                    pickerIconType = uiState.iconType
                    pickerIconValue = uiState.iconValue
                    deleteOldIconOnSave = true
                    showIconPicker = true
                },
                onNext = { runCatching { accountFocus.requestFocus() } },
                shakeTrigger = shakeTrigger,
                iconPopTrigger = iconPopTrigger
            )

            // Section 1: Login Info
            Spacer(modifier = Modifier.height(Spacing24))
            EditSectionHeader(title = if (isZh) "登录信息" else "Login info")
            EditFieldGroup {
                val afterAccount = trailingFocusOrder.firstOrNull()
                EditGroupedFieldRow(
                    icon = Icons.Outlined.PersonOutline,
                    label = if (isZh) "账号" else "Account",
                    value = uiState.username,
                    onValueChange = { uiState = uiState.copy(username = it) },
                    placeholder = if (isZh) "用户名或邮箱" else "Username or email",
                    enabled = !isSaving,
                    focusRequester = accountFocus,
                    keyboardOptions = keyboardOptionsFor(afterAccount),
                    keyboardActions = keyboardActionsFor(afterAccount)
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = !hidePasswordRow,
                    enter = expandVertically(tween(expandDuration, easing = MotionEasing.EnterExit)) +
                        fadeIn(tween(expandDuration, easing = MotionEasing.EnterExit)),
                    exit = shrinkVertically(tween(collapseDuration, easing = MotionEasing.EnterExit)) +
                        fadeOut(tween(collapseDuration, easing = MotionEasing.EnterExit))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        EditGroupDivider()
                        val afterPassword = nextFocusAfter(passwordFocus)
                        EditGroupedFieldRow(
                            icon = Icons.Outlined.Key,
                            label = AppStrings.passwordLabel(currentLanguage),
                            value = uiState.password,
                            onValueChange = { uiState = uiState.copy(password = it) },
                            placeholder = if (isZh) "输入密码" else "Enter password",
                            isPassword = true,
                            enabled = !isSaving,
                            focusRequester = passwordFocus,
                            flashTrigger = passwordFlashTrigger,
                            showDescription = if (isZh) "显示密码" else "Show password",
                            hideDescription = if (isZh) "隐藏密码" else "Hide password",
                            copyDescription = if (isZh) "复制密码" else "Copy password",
                            copiedDescription = if (isZh) "已复制密码" else "Password copied",
                            copyFailureMessage = if (isZh) "无法复制" else "Could not copy",
                            keyboardOptions = keyboardOptionsFor(afterPassword),
                            keyboardActions = KeyboardActions(
                                onNext = { afterPassword?.let { runCatching { it.requestFocus() } } ?: focusManager.clearFocus() },
                                onDone = {
                                    defaultKeyboardAction(ImeAction.Done)
                                    focusManager.clearFocus()
                                }
                            ),
                            labelAction = {
                                PressableScale(
                                    enabled = !isSaving,
                                    onClick = {
                                        focusManager.clearFocus()
                                        triggerHaptic()
                                        regenerateTick++
                                        generatedCandidate = RandomPasswordGenerator.generate(generationSpec)
                                    },
                                    modifier = Modifier.semantics { role = Role.Button }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 30.dp)
                                            .clip(RoundedCornerShape(Radius10))
                                            .background(themeColors.primaryLight)
                                            .padding(horizontal = Spacing10, vertical = Spacing4),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing4)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoFixHigh,
                                            contentDescription = null,
                                            tint = themeColors.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (isZh) "生成密码" else "Generate Password",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.W600
                                            ),
                                            color = themeColors.primary
                                        )
                                    }
                                }
                            },
                            supportingContent = {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = uiState.password.isNotEmpty() && passwordAssessment != null,
                                    enter = expandVertically(tween(expandDuration, easing = MotionEasing.EnterExit)) +
                                        fadeIn(tween(expandDuration, easing = MotionEasing.EnterExit)),
                                    exit = shrinkVertically(tween(collapseDuration, easing = MotionEasing.EnterExit)) +
                                        fadeOut(tween(collapseDuration, easing = MotionEasing.EnterExit))
                                ) {
                                    passwordAssessment?.let { assessment ->
                                        EditPasswordHealthBar(
                                            assessment = assessment,
                                            isZh = isZh,
                                            themeColors = themeColors
                                        )
                                    }
                                }
                            }
                        )
                    }
                }

                // Linked login account row (conditional)
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.linkedAccountId.isNotBlank(),
                    enter = expandVertically(tween(expandDuration, easing = MotionEasing.EnterExit)) +
                        fadeIn(tween(expandDuration, easing = MotionEasing.EnterExit)),
                    exit = shrinkVertically(tween(collapseDuration, easing = MotionEasing.EnterExit)) +
                        fadeOut(tween(collapseDuration, easing = MotionEasing.EnterExit))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        EditGroupDivider()
                        val targetName = linkedAccount?.name?.ifBlank { null }
                            ?: if (isZh) "关联账号" else "Linked account"
                        val targetDetail = linkedAccount?.accountLabel().orEmpty()
                        EditLinkedAccountRow(
                            title = if (isZh) "通过 $targetName 登录" else "Sign in with $targetName",
                            subtitle = targetDetail,
                            iconLabel = linkedAccount?.name.orEmpty(),
                            iconType = linkedAccount?.iconType ?: PasswordIconType.GENERATED,
                            iconValue = linkedAccount?.iconValue.orEmpty(),
                            enabled = !isSaving,
                            canOpen = linkedAccount != null && onOpenLinkedRecord != null,
                            flashTrigger = linkFlashTrigger,
                            onClick = {
                                linkedAccount?.let { target ->
                                    onOpenLinkedRecord?.let { open -> requestLeave { open(target) } }
                                }
                            },
                            unlinkDescription = if (isZh) "解除登录关联" else "Unlink login account",
                            onUnlink = {
                                val previousLinkedId = uiState.linkedAccountId
                                val previousShowLocal = showLocalPassword
                                uiState = uiState.copy(linkedAccountId = "")
                                showLocalPassword = true
                                triggerHaptic()
                                showUndoSnackbar(
                                    message = if (isZh) "已解除登录关联" else "Login link removed"
                                ) {
                                    uiState = uiState.copy(linkedAccountId = previousLinkedId)
                                    showLocalPassword = previousShowLocal
                                    linkFlashTrigger++
                                }
                            }
                        )
                    }
                }
            }

            // Section 2: Additional Info (progressive disclosure — hidden when empty)
            val hasAdditionalInfo = visibleExtraFields.isNotEmpty() || uiState.customFields.isNotEmpty()
            androidx.compose.animation.AnimatedVisibility(
                visible = hasAdditionalInfo,
                enter = expandVertically(tween(expandDuration, easing = MotionEasing.EnterExit)) +
                    fadeIn(tween(expandDuration, easing = MotionEasing.EnterExit)),
                exit = shrinkVertically(tween(collapseDuration, easing = MotionEasing.EnterExit)) +
                    fadeOut(tween(collapseDuration, easing = MotionEasing.EnterExit))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(Spacing24))
                    EditSectionHeader(title = if (isZh) "附加信息" else "Additional info")
                    EditFieldGroup {
                        var rowCount = 0
                        visibleExtraFields.forEach { key ->
                            if (rowCount > 0) EditGroupDivider()
                            rowCount++
                            val flash = if (lastAddedExtraKey == key) extraFlashTrigger else 0
                            when (key) {
                                ExtraFieldKey.WEBSITE -> {
                                    val next = nextFocusAfter(websiteFocus)
                                    EditGroupedFieldRow(
                                        icon = Icons.Outlined.Language,
                                        label = if (isZh) "网址" else "Website",
                                        value = uiState.website,
                                        onValueChange = { uiState = uiState.copy(website = it) },
                                        placeholder = "https://example.com",
                                        enabled = !isSaving,
                                        keyboardType = KeyboardType.Uri,
                                        focusRequester = websiteFocus,
                                        modifier = Modifier.bringIntoViewRequester(websiteBringIntoView),
                                        flashTrigger = flash,
                                        keyboardOptions = keyboardOptionsFor(next),
                                        keyboardActions = keyboardActionsFor(next),
                                        removeDescription = if (isZh) "移除网址" else "Remove website",
                                        onRemove = { removeExtraField(ExtraFieldKey.WEBSITE) }
                                    )
                                }

                                ExtraFieldKey.PHONE -> {
                                    val next = nextFocusAfter(phoneFocus)
                                    EditGroupedFieldRow(
                                        icon = Icons.Outlined.PhoneAndroid,
                                        label = if (isZh) "手机号" else "Phone number",
                                        value = uiState.phone,
                                        onValueChange = { uiState = uiState.copy(phone = it) },
                                        placeholder = if (isZh) "填写手机号" else "Enter phone number",
                                        enabled = !isSaving,
                                        keyboardType = KeyboardType.Phone,
                                        focusRequester = phoneFocus,
                                        modifier = Modifier.bringIntoViewRequester(phoneBringIntoView),
                                        flashTrigger = flash,
                                        keyboardOptions = keyboardOptionsFor(next),
                                        keyboardActions = keyboardActionsFor(next),
                                        removeDescription = if (isZh) "移除手机号" else "Remove phone",
                                        onRemove = { removeExtraField(ExtraFieldKey.PHONE) }
                                    )
                                }

                                ExtraFieldKey.EMAIL -> {
                                    val next = nextFocusAfter(emailFocus)
                                    EditGroupedFieldRow(
                                        icon = Icons.Outlined.Email,
                                        label = if (isZh) "联系邮箱" else "Contact email",
                                        value = uiState.email,
                                        onValueChange = { uiState = uiState.copy(email = it) },
                                        placeholder = if (isZh) "填写联系邮箱" else "Enter email address",
                                        enabled = !isSaving,
                                        keyboardType = KeyboardType.Email,
                                        focusRequester = emailFocus,
                                        modifier = Modifier.bringIntoViewRequester(emailBringIntoView),
                                        flashTrigger = flash,
                                        keyboardOptions = keyboardOptionsFor(next),
                                        keyboardActions = keyboardActionsFor(next),
                                        removeDescription = if (isZh) "移除联系邮箱" else "Remove email",
                                        onRemove = { removeExtraField(ExtraFieldKey.EMAIL) }
                                    )
                                }

                                ExtraFieldKey.CATEGORY -> EditCategorySummary(
                                    selectedCategory = PasswordCategories.key(uiState.category),
                                    isZh = isZh,
                                    onChoose = {
                                        focusManager.clearFocus()
                                        activeSheet = EditSheetMode.PICK_CATEGORY
                                    },
                                    onRemove = { removeExtraField(ExtraFieldKey.CATEGORY) },
                                    modifier = Modifier.bringIntoViewRequester(categoryBringIntoView),
                                    enabled = !isSaving
                                )

                                ExtraFieldKey.NOTE -> EditGroupedFieldRow(
                                    icon = Icons.Outlined.Description,
                                    label = AppStrings.note(currentLanguage),
                                    value = uiState.note,
                                    onValueChange = { uiState = uiState.copy(note = it) },
                                    placeholder = if (isZh) "填写备注..." else "Add note...",
                                    isMultiline = true,
                                    enabled = !isSaving,
                                    focusRequester = noteFocus,
                                    modifier = Modifier.bringIntoViewRequester(noteBringIntoView),
                                    flashTrigger = flash,
                                    removeDescription = if (isZh) "移除备注" else "Remove note",
                                    onRemove = { removeExtraField(ExtraFieldKey.NOTE) }
                                )
                            }
                        }

                        uiState.customFields.forEachIndexed { index, field ->
                            if (rowCount > 0) EditGroupDivider()
                            rowCount++
                            val flash = if (lastAddedCustomIndex == index) customFlashTrigger else 0
                            val fieldFocus = customFocusPool[index]
                            val next = nextFocusAfter(fieldFocus)
                            EditGroupedFieldRow(
                                icon = Icons.Outlined.Tune,
                                label = field.label,
                                value = field.value,
                                onValueChange = { updatedValue ->
                                    val updatedList = uiState.customFields.toMutableList()
                                    if (index in updatedList.indices) {
                                        updatedList[index] = field.copy(value = updatedValue)
                                        uiState = uiState.copy(customFields = updatedList)
                                    }
                                },
                                placeholder = if (isZh) "填写${field.label}" else "Enter ${field.label}",
                                enabled = !isSaving,
                                focusRequester = fieldFocus,
                                modifier = if (index == lastAddedCustomIndex) {
                                    Modifier.bringIntoViewRequester(customBringIntoView)
                                } else {
                                    Modifier
                                },
                                flashTrigger = flash,
                                keyboardOptions = keyboardOptionsFor(next),
                                keyboardActions = keyboardActionsFor(next),
                                removeDescription = if (isZh) "移除${field.label}" else "Remove ${field.label}",
                                onRemove = {
                                    val removedField = field
                                    val updatedList = uiState.customFields.toMutableList()
                                    if (index in updatedList.indices) {
                                        updatedList.removeAt(index)
                                        uiState = uiState.copy(customFields = updatedList)
                                        triggerHaptic()
                                        showUndoSnackbar(
                                            message = if (isZh) "已移除「${removedField.label}」" else "Removed \"${removedField.label}\""
                                        ) {
                                            val restoredList = uiState.customFields.toMutableList()
                                            val insertAt = index.coerceIn(0, restoredList.size)
                                            restoredList.add(insertAt, removedField)
                                            uiState = uiState.copy(customFields = restoredList)
                                            lastAddedCustomIndex = insertAt
                                            customFlashTrigger++
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Section 3: Linked Platforms (reverse links pointing to this record)
            androidx.compose.animation.AnimatedVisibility(
                visible = linkedPlatforms.isNotEmpty(),
                enter = expandVertically(tween(expandDuration, easing = MotionEasing.EnterExit)) +
                    fadeIn(tween(expandDuration, easing = MotionEasing.EnterExit)),
                exit = shrinkVertically(tween(collapseDuration, easing = MotionEasing.EnterExit)) +
                    fadeOut(tween(collapseDuration, easing = MotionEasing.EnterExit))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(Spacing24))
                    EditSectionHeader(title = if (isZh) "已关联的平台" else "Linked platforms")
                    EditFieldGroup {
                        linkedPlatforms.forEachIndexed { index, platform ->
                            if (index > 0) EditGroupDivider(startInset = 62.dp)
                            EditLinkedAccountRow(
                                title = platform.name.ifBlank { if (isZh) "未命名记录" else "Untitled item" },
                                subtitle = platform.accountLabel(),
                                iconLabel = platform.name,
                                iconType = platform.iconType,
                                iconValue = platform.iconValue,
                                enabled = !isSaving,
                                canOpen = onOpenLinkedRecord != null,
                                onClick = {
                                    onOpenLinkedRecord?.let { open -> requestLeave { open(platform) } }
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Spacing16))
            EditAddButton(
                text = if (isZh) "添加信息" else "Add info",
                enabled = !isSaving,
                onClick = {
                    focusManager.clearFocus()
                    activeSheet = EditSheetMode.ADD_INFO
                }
            )

            // Delete button for existing records
            if (!uiState.isNew) {
                Spacer(modifier = Modifier.height(Spacing24))
                DeleteButton(
                    text = if (isZh) "删除记录" else "Delete record",
                    onClick = { if (!isSaving) showDeleteDialog = true }
                )
            }
        }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = Spacing16, vertical = Spacing12)
        ) { data ->
            val containerColor = if (themeColors.isDark) themeColors.surfaceVariant else themeColors.onBackground
            val contentColor = if (themeColors.isDark) themeColors.onBackground else themeColors.surface
            val actionColor = if (themeColors.isDark) themeColors.primary else PrimaryDarkMode
            Surface(
                shape = RoundedCornerShape(Radius14),
                color = containerColor,
                border = if (themeColors.isDark) BorderStroke(0.5.dp, themeColors.border) else null,
                shadowElevation = if (themeColors.isDark) 0.dp else 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Spacing16, end = Spacing8, top = Spacing8, bottom = Spacing8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing8)
                ) {
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.W500),
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    data.visuals.actionLabel?.let { label ->
                        TextButton(
                            onClick = { data.performAction() },
                            contentPadding = PaddingValues(horizontal = Spacing12, vertical = Spacing4)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W700),
                                color = actionColor
                            )
                        }
                    }
                }
            }
        }
    }

    activeSheet?.let { sheetMode ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var closing by remember { mutableStateOf(false) }
        fun closeSheet(afterClose: () -> Unit = {}) {
            if (closing) return
            closing = true
            scope.launch {
                try {
                    sheetState.hide()
                    if (!sheetState.isVisible) {
                        activeSheet = null
                        afterClose()
                    }
                } finally {
                    closing = false
                }
            }
        }
        ModalBottomSheet(
            onDismissRequest = { if (!closing) activeSheet = null },
            sheetState = sheetState,
            containerColor = themeColors.surface,
            contentColor = themeColors.onSurface,
            shape = RoundedCornerShape(topStart = Radius26, topEnd = Radius26),
            tonalElevation = 0.dp
        ) {
            EditActionSheetContent(
                mode = sheetMode,
                isZh = isZh,
                uiState = uiState,
                categories = categories,
                visibleExtraFields = visibleExtraFields,
                hidePasswordRow = hidePasswordRow,
                vaultItems = vaultItems,
                onChangeMode = { if (!closing) activeSheet = it },
                onClose = { closeSheet() },
                onSelectCategory = { category ->
                    closeSheet {
                        uiState = uiState.copy(category = PasswordCategories.key(category))
                        addExtraField(ExtraFieldKey.CATEGORY)
                    }
                },
                onShowStandalonePassword = {
                    closeSheet {
                        showLocalPassword = true
                        passwordFlashTrigger++
                        triggerHaptic()
                        scope.launch {
                            delay(120)
                            runCatching { passwordFocus.requestFocus() }
                        }
                    }
                },
                onAddExtraField = { key ->
                    closeSheet { addExtraField(key) }
                },
                onSelectLinkedAccount = { picked ->
                    closeSheet {
                        uiState = uiState.copy(linkedAccountId = picked.id)
                        showLocalPassword = uiState.password.isNotEmpty()
                        linkFlashTrigger++
                        triggerHaptic()
                    }
                },
                onAddCustomField = { label, value ->
                    closeSheet {
                        val newList = uiState.customFields + CustomField(label = label, value = value)
                        uiState = uiState.copy(customFields = newList)
                        lastAddedCustomIndex = newList.lastIndex
                        customFlashTrigger++
                        triggerHaptic()
                        scope.launch {
                            delay(120)
                            runCatching { customBringIntoView.bringIntoView() }
                        }
                    }
                }
            )
        }
    }

    generatedCandidate?.let { candidate ->
        GeneratedPasswordDialog(
            candidate = candidate,
            regenerateTick = regenerateTick,
            spec = generationSpec,
            replacingExistingPassword = !uiState.isNew && uiState.password.isNotEmpty(),
            isChinese = isZh,
            onRegenerate = {
                triggerHaptic()
                regenerateTick++
                generatedCandidate = RandomPasswordGenerator.generate(generationSpec)
            },
            onDismiss = { generatedCandidate = null },
            onUse = {
                triggerHaptic()
                uiState = uiState.copy(password = candidate)
                showLocalPassword = true
                passwordFlashTrigger++
                generatedCandidate = null
            }
        )
    }

    pendingLeaveAction?.let { leaveAction ->
        EditDialogCard(
            title = if (isZh) "放弃未保存的修改？" else "Discard unsaved changes?",
            onDismissRequest = { pendingLeaveAction = null }
        ) {
            Text(
                text = if (isZh) "离开后，本次修改不会保存。" else "Your changes will be lost when you leave.",
                style = MaterialTheme.typography.bodyMedium,
                color = themeColors.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing4),
                horizontalArrangement = Arrangement.spacedBy(Spacing8, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { pendingLeaveAction = null },
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Text(
                        text = if (isZh) "继续编辑" else "Keep editing",
                        color = themeColors.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        pendingLeaveAction = null
                        leaveAction()
                    },
                    modifier = Modifier.heightIn(min = 42.dp),
                    shape = RoundedCornerShape(Radius12),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = themeColors.errorContainer,
                        contentColor = themeColors.error
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
                ) {
                    Text(
                        text = if (isZh) "放弃修改" else "Discard",
                        fontWeight = FontWeight.W600
                    )
                }
            }
        }
    }

    if (showDeleteDialog) {
        val deleteMessage = buildString {
            append(uiState.name.ifBlank { if (isZh) "未命名记录" else "Untitled item" })
            if (linkedPlatforms.isNotEmpty()) {
                append("\n\n")
                append(
                    if (isZh) {
                        "删除后，已关联此账号的 ${linkedPlatforms.size} 个平台将自动解除关联。"
                    } else {
                        "${linkedPlatforms.size} linked platform(s) will be automatically unlinked."
                    }
                )
            }
        }
        EditDialogCard(
            title = if (isZh) "删除这条密码记录？" else "Delete this password?",
            onDismissRequest = { if (!isSaving) showDeleteDialog = false },
            dismissOnBackPress = !isSaving,
            dismissOnClickOutside = !isSaving
        ) {
            Text(
                text = deleteMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = themeColors.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing4),
                horizontalArrangement = Arrangement.spacedBy(Spacing8, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = !isSaving,
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Text(
                        text = if (isZh) "取消" else "Cancel",
                        color = themeColors.onSurfaceVariant
                    )
                }
                Button(
                    enabled = !isSaving,
                    onClick = {
                        isSaving = true
                        scope.launch {
                            try {
                                onDelete()
                                showDeleteDialog = false
                                onBack()
                            } catch (error: CancellationException) {
                                throw error
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    if (isZh) "删除失败，请重试。" else "Delete failed. Please try again.",
                                    Toast.LENGTH_LONG
                                ).show()
                            } finally {
                                isSaving = false
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 42.dp),
                    shape = RoundedCornerShape(Radius12),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = themeColors.error,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = if (isZh) "删除" else "Delete",
                        fontWeight = FontWeight.W600
                    )
                }
            }
        }
    }

    if (showIconPicker) {
        PasswordIconPickerSheet(
            currentLanguage = currentLanguage,
            label = uiState.name,
            selectedIconType = pickerIconType,
            selectedIconValue = pickerIconValue,
            localImages = localImages,
            busyImageUri = busyImageUri,
            isImportingImage = isImportingImage,
            canDeleteOldImage = shouldShowDeleteOldIconOption(),
            deleteOldImage = deleteOldIconOnSave,
            onDeleteOldImageChange = { deleteOldIconOnSave = it },
            onSelectedIconChange = { type, value ->
                pickerIconType = type
                pickerIconValue = value
            },
            onRefreshLocalImages = { refreshLocalImages() },
            onLocalImageClick = { image -> processLocalImage(image) },
            onUploadClick = { uploadIconLauncher.launch(ICON_PICKER_MIME_TYPES) },
            onDismiss = { showIconPicker = false },
            onConfirm = {
                val changed = pickerIconType != uiState.iconType || pickerIconValue != uiState.iconValue
                uiState = uiState.copy(iconType = pickerIconType, iconValue = pickerIconValue)
                if (changed) iconPopTrigger++
                showIconPicker = false
            }
        )
    }
}

@Composable
private fun EditActionSheetContent(
    mode: EditSheetMode,
    isZh: Boolean,
    uiState: EditUiState,
    categories: List<String>,
    visibleExtraFields: List<ExtraFieldKey>,
    hidePasswordRow: Boolean,
    vaultItems: List<PasswordItem>,
    onChangeMode: (EditSheetMode) -> Unit,
    onClose: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onShowStandalonePassword: () -> Unit,
    onAddExtraField: (ExtraFieldKey) -> Unit,
    onSelectLinkedAccount: (PasswordItem) -> Unit,
    onAddCustomField: (label: String, value: String) -> Unit
) {
    val themeColors = LocalThemeColors.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val title = when (mode) {
        EditSheetMode.ADD_INFO -> if (isZh) "添加信息" else "Add info"
        EditSheetMode.PICK_CATEGORY -> if (isZh) "选择分类" else "Choose category"
        EditSheetMode.CREATE_CATEGORY -> if (isZh) "新建分类" else "New category"
        EditSheetMode.PICK_LINKED_ACCOUNT -> if (isZh) "选择登录账号" else "Select login account"
        EditSheetMode.ADD_CUSTOM_FIELD -> if (isZh) "添加自定义字段" else "Add custom field"
    }
    val parentMode = when (mode) {
        EditSheetMode.ADD_INFO -> null
        EditSheetMode.CREATE_CATEGORY -> EditSheetMode.PICK_CATEGORY
        EditSheetMode.PICK_CATEGORY -> EditSheetMode.ADD_INFO.takeIf { ExtraFieldKey.CATEGORY !in visibleExtraFields }
        else -> EditSheetMode.ADD_INFO
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = Spacing20)
            .padding(bottom = Spacing20)
    ) {
        // Sheet header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = Spacing12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing8)
        ) {
            if (parentMode != null) {
                PressableScale(
                    onClick = { onChangeMode(parentMode) },
                    modifier = Modifier.semantics { role = Role.Button }
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(Radius10)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = if (isZh) "返回" else "Back",
                            tint = themeColors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.W700
                ),
                color = themeColors.onBackground,
                modifier = Modifier.weight(1f)
            )
            PressableScale(
                onClick = onClose,
                modifier = Modifier.semantics { role = Role.Button }
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(Radius14))
                        .background(themeColors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = if (isZh) "关闭" else "Close",
                        tint = themeColors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                val transform = if (!touchInput) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    val forward = initialState == EditSheetMode.ADD_INFO || targetState == EditSheetMode.CREATE_CATEGORY
                    val enterOffset: (Int) -> Int = { full -> if (forward) full / 12 else -full / 16 }
                    val exitOffset: (Int) -> Int = { full -> if (forward) -full / 16 else full / 12 }
                    (slideInHorizontally(
                        initialOffsetX = enterOffset,
                        animationSpec = tween(MotionDuration.Emphasized, easing = MotionEasing.EnterExit)
                    ) + fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.EnterExit))) togetherWith
                        (slideOutHorizontally(
                            targetOffsetX = exitOffset,
                            animationSpec = tween(MotionDuration.Exit, easing = MotionEasing.EnterExit)
                        ) + fadeOut(tween(MotionDuration.Exit, easing = MotionEasing.EnterExit)))
                }
                transform.using(SizeTransform { _, _ ->
                    tween(if (touchInput) MotionDuration.Emphasized else 0, easing = MotionEasing.Drawer)
                })
            },
            label = "edit_sheet_mode"
        ) { currentMode ->
            when (currentMode) {
                EditSheetMode.ADD_INFO -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing4)
                    ) {
                        EditSheetOptionRow(
                            title = if (uiState.linkedAccountId.isNotBlank()) {
                                if (isZh) "更换登录账号" else "Change login account"
                            } else {
                                if (isZh) "关联登录账号" else "Link login account"
                            },
                            subtitle = if (isZh) "例如使用 Google 登录" else "e.g. Sign in with Google",
                            icon = Icons.Outlined.Link,
                            onClick = { onChangeMode(EditSheetMode.PICK_LINKED_ACCOUNT) }
                        )

                        if (hidePasswordRow) {
                            EditSheetOptionRow(
                                title = if (isZh) "独立密码" else "Standalone password",
                                subtitle = if (isZh) "为此记录单独保存密码" else "Store a separate password for this item",
                                icon = Icons.Outlined.Key,
                                trailingIcon = Icons.Outlined.Add,
                                onClick = onShowStandalonePassword
                            )
                        }

                        if (ExtraFieldKey.WEBSITE !in visibleExtraFields) {
                            EditSheetOptionRow(
                                title = if (isZh) "网址" else "Website",
                                icon = Icons.Outlined.Language,
                                trailingIcon = Icons.Outlined.Add,
                                onClick = { onAddExtraField(ExtraFieldKey.WEBSITE) }
                            )
                        }
                        if (ExtraFieldKey.PHONE !in visibleExtraFields) {
                            EditSheetOptionRow(
                                title = if (isZh) "手机号" else "Phone number",
                                icon = Icons.Outlined.PhoneAndroid,
                                trailingIcon = Icons.Outlined.Add,
                                onClick = { onAddExtraField(ExtraFieldKey.PHONE) }
                            )
                        }
                        if (ExtraFieldKey.EMAIL !in visibleExtraFields) {
                            EditSheetOptionRow(
                                title = if (isZh) "联系邮箱" else "Contact email",
                                icon = Icons.Outlined.Email,
                                trailingIcon = Icons.Outlined.Add,
                                onClick = { onAddExtraField(ExtraFieldKey.EMAIL) }
                            )
                        }
                        if (ExtraFieldKey.CATEGORY !in visibleExtraFields) {
                            EditSheetOptionRow(
                                title = if (isZh) "分类" else "Category",
                                icon = Icons.Outlined.LocalOffer,
                                onClick = { onChangeMode(EditSheetMode.PICK_CATEGORY) }
                            )
                        }
                        if (ExtraFieldKey.NOTE !in visibleExtraFields) {
                            EditSheetOptionRow(
                                title = if (isZh) "备注" else "Note",
                                icon = Icons.Outlined.Description,
                                trailingIcon = Icons.Outlined.Add,
                                onClick = { onAddExtraField(ExtraFieldKey.NOTE) }
                            )
                        }

                        EditSheetOptionRow(
                            title = if (isZh) "自定义字段" else "Custom field",
                            subtitle = if (isZh) "自己命名，例如国家/地区" else "Custom label, e.g. Region",
                            icon = Icons.Outlined.PostAdd,
                            onClick = { onChangeMode(EditSheetMode.ADD_CUSTOM_FIELD) }
                        )
                    }
                }

                EditSheetMode.PICK_CATEGORY -> EditCategoryChoices(
                    categories = categories,
                    selectedCategory = uiState.category,
                    isZh = isZh,
                    onSelect = onSelectCategory,
                    onCreate = { onChangeMode(EditSheetMode.CREATE_CATEGORY) },
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp)
                )

                EditSheetMode.CREATE_CATEGORY -> {
                    var name by rememberSaveable { mutableStateOf("") }
                    val nameFocus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { nameFocus.requestFocus() }
                    fun submit() {
                        if (name.isBlank()) return
                        val existing = categories.firstOrNull { PasswordCategories.matches(it, name) }
                        onSelectCategory(existing ?: name.trim())
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing16)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
                            shape = RoundedCornerShape(Radius14),
                            colors = editOutlinedTextFieldColors(themeColors),
                            label = { Text(if (isZh) "分类名称" else "Category name") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submit() })
                        )
                        Button(
                            enabled = name.isNotBlank(),
                            onClick = ::submit,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(Radius14),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = themeColors.primary,
                                contentColor = themeColors.onPrimary
                            )
                        ) {
                            Text(if (isZh) "使用此分类" else "Use this category")
                        }
                    }
                }

                EditSheetMode.PICK_LINKED_ACCOUNT -> {
                    val candidates = remember(vaultItems, uiState.id) {
                        vaultItems.filter { candidate ->
                            LinkedAccountGraph.canLinkTo(uiState.id, candidate.id, vaultItems)
                        }
                    }
                    var filterQuery by remember { mutableStateOf("") }
                    val filtered = remember(candidates, filterQuery) {
                        val q = filterQuery.trim()
                        if (q.isEmpty()) candidates
                        else candidates.filter { item ->
                            item.name.contains(q, ignoreCase = true) ||
                                item.username.contains(q, ignoreCase = true) ||
                                item.email.contains(q, ignoreCase = true) ||
                                item.phone.contains(q, ignoreCase = true)
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Spacing8)
                    ) {
                        if (candidates.size > 5) {
                            OutlinedTextField(
                                value = filterQuery,
                                onValueChange = { filterQuery = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(Radius12),
                                colors = editOutlinedTextFieldColors(themeColors),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                placeholder = {
                                    Text(if (isZh) "搜索账号..." else "Search accounts...")
                                }
                            )
                        }

                        if (filtered.isEmpty()) {
                            Text(
                                text = if (candidates.isEmpty()) {
                                    if (isZh) "暂无可关联的其他账号" else "No other accounts available to link"
                                } else {
                                    if (isZh) "没有匹配的账号" else "No matching accounts"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = themeColors.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = Spacing20, horizontal = Spacing8)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 360.dp),
                                verticalArrangement = Arrangement.spacedBy(Spacing4)
                            ) {
                                items(filtered, key = { it.id }) { item ->
                                    EditSheetOptionRow(
                                        title = item.name.ifBlank { if (isZh) "未命名记录" else "Untitled item" },
                                        subtitle = item.accountLabel(),
                                        selected = item.id == uiState.linkedAccountId,
                                        leadingContent = {
                                            PasswordIcon(
                                                label = item.name,
                                                iconType = item.iconType,
                                                iconValue = item.iconValue,
                                                size = 36.dp,
                                                cornerRadius = Radius10
                                            )
                                        },
                                        onClick = { onSelectLinkedAccount(item) }
                                    )
                                }
                            }
                        }
                    }
                }

                EditSheetMode.ADD_CUSTOM_FIELD -> {
                    var labelInput by remember { mutableStateOf("") }
                    var valueInput by remember { mutableStateOf("") }
                    var showLabelError by remember { mutableStateOf(false) }
                    val labelFocus = remember { FocusRequester() }
                    val valueFocus = remember { FocusRequester() }

                    LaunchedEffect(Unit) {
                        delay(80)
                        runCatching { labelFocus.requestFocus() }
                    }

                    fun submitCustomField() {
                        val trimmedLabel = labelInput.trim()
                        if (trimmedLabel.isEmpty()) {
                            showLabelError = true
                            runCatching { labelFocus.requestFocus() }
                            return
                        }
                        onAddCustomField(trimmedLabel, valueInput.trim())
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing12)
                    ) {
                        OutlinedTextField(
                            value = labelInput,
                            onValueChange = {
                                labelInput = it
                                if (showLabelError && it.isNotBlank()) showLabelError = false
                            },
                            singleLine = true,
                            isError = showLabelError,
                            modifier = Modifier.fillMaxWidth().focusRequester(labelFocus),
                            shape = RoundedCornerShape(Radius12),
                            colors = editOutlinedTextFieldColors(themeColors),
                            label = { Text(if (isZh) "字段名称" else "Field name") },
                            placeholder = { Text(if (isZh) "例如：国家/地区" else "e.g. Region") },
                            supportingText = if (showLabelError) {
                                { Text(if (isZh) "请填写字段名称" else "Please enter a field name") }
                            } else {
                                null
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { runCatching { valueFocus.requestFocus() } })
                        )

                        OutlinedTextField(
                            value = valueInput,
                            onValueChange = { valueInput = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().focusRequester(valueFocus),
                            shape = RoundedCornerShape(Radius12),
                            colors = editOutlinedTextFieldColors(themeColors),
                            label = { Text(if (isZh) "字段内容" else "Field value") },
                            placeholder = { Text(if (isZh) "例如：日本" else "e.g. Japan") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitCustomField() })
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = Spacing4),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = ::submitCustomField,
                                modifier = Modifier.heightIn(min = 44.dp),
                                shape = RoundedCornerShape(Radius12),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = themeColors.primary,
                                    contentColor = themeColors.onPrimary
                                )
                            ) {
                                Text(
                                    text = if (isZh) "添加字段" else "Add field",
                                    fontWeight = FontWeight.W600
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneratedPasswordDialog(
    candidate: String,
    regenerateTick: Int,
    spec: RandomPasswordSpec,
    replacingExistingPassword: Boolean,
    isChinese: Boolean,
    onRegenerate: () -> Unit,
    onDismiss: () -> Unit,
    onUse: () -> Unit
) {
    val colors = LocalThemeColors.current
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val groups = remember(spec, isChinese) {
        PasswordCharacterGroup.entries
            .filter { spec.selectedCharacters(it).isNotEmpty() }
            .map {
                when (it) {
                    PasswordCharacterGroup.Uppercase -> if (isChinese) "大写字母" else "uppercase"
                    PasswordCharacterGroup.Lowercase -> if (isChinese) "小写字母" else "lowercase"
                    PasswordCharacterGroup.Numbers -> if (isChinese) "数字" else "numbers"
                    PasswordCharacterGroup.Symbols -> if (isChinese) "符号" else "symbols"
                }
            }
            .joinToString(if (isChinese) "、" else ", ")
    }

    // Keep the displayed password identical to what the copy and use actions will return.
    val previewScale = remember { Animatable(1f) }
    LaunchedEffect(regenerateTick, touchInput) {
        if (touchInput) {
            previewScale.snapTo(MotionScale.Enter)
            previewScale.animateTo(1f, tween(MotionDuration.Standard, easing = MotionEasing.EnterExit))
        } else {
            previewScale.snapTo(1f)
        }
    }

    EditDialogCard(
        title = if (isChinese) "预览随机密码" else "Password preview",
        onDismissRequest = onDismiss
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius14))
                .background(colors.primaryLight)
                .padding(start = Spacing14, end = Spacing6, top = Spacing12, bottom = Spacing12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing8)
        ) {
            Text(
                text = candidate,
                modifier = Modifier.weight(1f).graphicsLayer {
                    scaleX = previewScale.value
                    scaleY = previewScale.value
                },
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.W600,
                    letterSpacing = 0.5.sp
                ),
                color = colors.onBackground,
                textAlign = TextAlign.Center
            )
            CopyPasswordButton(
                text = candidate,
                themeColors = colors,
                contentDescription = if (isChinese) "复制候选密码" else "Copy suggested password",
                copiedContentDescription = if (isChinese) "已复制候选密码" else "Suggested password copied",
                failureMessage = if (isChinese) "无法复制" else "Could not copy",
                buttonSize = 36.dp,
                touchSize = 40.dp,
                filled = false
            )
        }

        Text(
            text = if (isChinese) "${spec.length} 位 · $groups" else "${spec.length} characters · $groups",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        if (replacingExistingPassword) {
            Text(
                text = if (isChinese) {
                    "请在网站或应用中完成改密后再保存记录。"
                } else {
                    "Change the password on the website or app before saving this record."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.warning
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(top = Spacing4),
            verticalArrangement = Arrangement.spacedBy(Spacing8)
        ) {
            Button(
                onClick = onUse,
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                shape = RoundedCornerShape(Radius12),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text(
                    text = if (isChinese) "使用此密码" else "Use this password",
                    fontWeight = FontWeight.W600
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing8)
            ) {
                OutlinedButton(
                    onClick = onRegenerate,
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    shape = RoundedCornerShape(Radius12),
                    border = BorderStroke(1.dp, colors.border),
                    contentPadding = PaddingValues(horizontal = Spacing10, vertical = Spacing8)
                ) {
                    Text(
                        text = if (isChinese) "换一个" else "Generate another",
                        color = colors.onBackground
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = Spacing14, vertical = Spacing8)
                ) {
                    Text(
                        text = if (isChinese) "取消" else "Cancel",
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun editOutlinedTextFieldColors(themeColors: ThemeColors) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = themeColors.onBackground,
    unfocusedTextColor = themeColors.onBackground,
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedBorderColor = themeColors.primary,
    unfocusedBorderColor = themeColors.border,
    focusedLabelColor = themeColors.primary,
    unfocusedLabelColor = themeColors.onSurfaceVariant,
    focusedLeadingIconColor = themeColors.primary,
    unfocusedLeadingIconColor = themeColors.muted,
    focusedPlaceholderColor = themeColors.muted,
    unfocusedPlaceholderColor = themeColors.muted,
    cursorColor = themeColors.primary,
    errorBorderColor = themeColors.error,
    errorLabelColor = themeColors.error,
    errorSupportingTextColor = themeColors.error
)

@Composable
private fun EditPasswordHealthBar(
    assessment: PasswordAssessment,
    isZh: Boolean,
    themeColors: ThemeColors
) {
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val (targetColor, targetProgress, label) = when {
        !assessment.isWeak -> Triple(
            themeColors.success,
            1f,
            if (isZh) "密码健康良好" else "Good password health"
        )
        assessment.reasons.all { it == PasswordWeakReason.TOO_SHORT } -> Triple(
            themeColors.warning,
            0.55f,
            assessment.reasons.joinToString(if (isZh) " · " else " / ") { it.healthDescription(isZh) }
        )
        else -> Triple(
            themeColors.error,
            0.3f,
            assessment.reasons.joinToString(if (isZh) " · " else " / ") { it.healthDescription(isZh) }
        )
    }
    val animDuration = if (touchInput) MotionDuration.Standard else 0
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(animDuration, easing = MotionEasing.EnterExit),
        label = "pw_health_color"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(animDuration, easing = MotionEasing.EnterExit),
        label = "pw_health_progress"
    )

    Row(
        modifier = Modifier.fillMaxWidth().padding(end = Spacing12, bottom = Spacing4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing8)
    ) {
        LinearProgressIndicator(
            progress = { animatedProgress },
            color = animatedColor,
            trackColor = themeColors.surfaceVariant,
            modifier = Modifier
                .width(48.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = animatedColor
        )
    }
}
