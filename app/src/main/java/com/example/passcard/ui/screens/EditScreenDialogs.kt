package com.example.passcard.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import com.example.passcard.data.PasswordHistoryCodec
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


@Composable
internal fun EditActionSheetContent(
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
internal fun GeneratedPasswordDialog(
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
internal fun editOutlinedTextFieldColors(themeColors: ThemeColors) = OutlinedTextFieldDefaults.colors(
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
internal fun EditPasswordHealthBar(
    assessment: PasswordAssessment,
    duplicateNames: List<String> = emptyList(),
    isZh: Boolean,
    themeColors: ThemeColors
) {
    val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
    val hasDuplicates = duplicateNames.isNotEmpty()
    val duplicateLabel = remember(duplicateNames, isZh) {
        formatDuplicatePasswordWarning(duplicateNames, isZh)
    }
    val (targetColor, targetProgress, label) = when {
        !assessment.isWeak && !hasDuplicates -> Triple(
            themeColors.success,
            1f,
            if (isZh) "密码健康良好" else "Good password health"
        )
        !assessment.isWeak && hasDuplicates -> Triple(
            themeColors.warning,
            0.55f,
            duplicateLabel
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

    Column(
        modifier = Modifier.fillMaxWidth().padding(end = Spacing12, bottom = Spacing4),
        verticalArrangement = Arrangement.spacedBy(Spacing4)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
        if (assessment.isWeak && duplicateLabel.isNotEmpty()) {
            Text(
                text = duplicateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = themeColors.warning,
                modifier = Modifier.padding(start = 56.dp)
            )
        }
    }
}

internal fun formatDuplicatePasswordWarning(duplicateNames: List<String>, isZh: Boolean): String {
    if (duplicateNames.isEmpty()) return ""
    val first = duplicateNames.first().trim().ifEmpty { if (isZh) "未命名记录" else "Untitled item" }
    return if (duplicateNames.size == 1) {
        if (isZh) "与「$first」密码重复" else "Reused with \"$first\""
    } else {
        if (isZh) "与「$first」等 ${duplicateNames.size} 项密码重复"
        else "Reused with \"$first\" and ${duplicateNames.size - 1} more"
    }
}
