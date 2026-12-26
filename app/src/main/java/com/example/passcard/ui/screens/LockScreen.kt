package com.example.passcard.ui.screens

import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.passcard.ui.components.PressableScale
import com.example.passcard.ui.theme.*
import com.example.passcard.util.PreferencesManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 锁屏界面 — 输入主密码或指纹解锁
 */
@Composable
fun LockScreen(
    preferencesManager: PreferencesManager,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalThemeColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isZh = preferencesManager.language == "CHINESE"
    val scope = rememberCoroutineScope()

    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    var remainingCooldownSeconds by remember { mutableIntStateOf(preferencesManager.remainingUnlockLockoutSeconds()) }
    var hasAutoPromptedBiometric by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(remainingCooldownSeconds) {
        if (remainingCooldownSeconds > 0) {
            delay(1_000L)
            remainingCooldownSeconds = preferencesManager.remainingUnlockLockoutSeconds()
        }
    }

    // 自动弹出指纹
    fun attemptUnlock() {
        val currentCooldown = preferencesManager.remainingUnlockLockoutSeconds()
        if (currentCooldown > 0) {
            remainingCooldownSeconds = currentCooldown
            return
        }
        if (password.isEmpty() || isVerifying) return
        val candidate = password
        password = ""
        isVerifying = true
        scope.launch {
            val isValid = try {
                withContext(Dispatchers.Default) {
                    preferencesManager.verifyMasterPassword(candidate)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                errorMessage = if (isZh) "暂时无法验证主密码，请重试" else "Unable to verify master password. Try again."
                return@launch
            } finally {
                isVerifying = false
            }
            if (isValid) {
                preferencesManager.clearFailedUnlock()
                remainingCooldownSeconds = 0
                onUnlocked()
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val cooldown = preferencesManager.recordFailedUnlock()
                remainingCooldownSeconds = cooldown
                errorMessage = if (cooldown > 0) {
                    if (isZh) "尝试次数过多，请 ${cooldown} 秒后再试" else "Too many attempts. Try again in ${cooldown}s."
                } else {
                    if (isZh) "密码错误，请重试" else "Incorrect password, try again"
                }
            }
        }
    }

    LaunchedEffect(preferencesManager.biometricEnabled) {
        if (preferencesManager.biometricEnabled && !hasAutoPromptedBiometric) {
            hasAutoPromptedBiometric = true
            triggerBiometric(context, preferencesManager) {
                preferencesManager.clearFailedUnlock()
                remainingCooldownSeconds = 0
                onUnlocked()
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(themeColors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = Spacing28)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(vertical = Spacing24),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 锁图标
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(themeColors.primaryLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = if (isZh) "保险库已锁定" else "Vault locked",
                    tint = themeColors.primary,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(Spacing24))

            Text(
                text = "PASSCARD",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.W700,
                    letterSpacing = androidx.compose.ui.unit.TextUnit(2.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                ),
                color = themeColors.primary.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(Spacing6))

            Text(
                text = if (isZh) "欢迎回来" else "Welcome Back",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.W700),
                color = themeColors.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(Spacing8))

            Text(
                text = if (isZh) "请输入主密码解锁" else "Enter master password to unlock",
                style = MaterialTheme.typography.bodyMedium,
                color = themeColors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(Spacing32))

            // Keep the input still when submitting from the keyboard.
            var passwordFocused by remember { mutableStateOf(false) }
            val touchInput = LocalInputModeManager.current.inputMode == InputMode.Touch
            val borderColor by animateColorAsState(
                targetValue = when {
                    errorMessage != null -> themeColors.error
                    passwordFocused -> themeColors.primary
                    else -> Color.Transparent
                },
                animationSpec = tween(if (touchInput) MotionDuration.Fast else 0, easing = MotionEasing.EnterExit),
                label = "lock_input_border"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                BasicTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .semantics { contentDescription = if (isZh) "主密码" else "Master password" }
                        .onFocusChanged { passwordFocused = it.isFocused }
                        .appleSurface(colors = themeColors, radius = Radius16)
                        .border(
                            width = if (errorMessage != null || passwordFocused) 1.dp else 0.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(Radius16)
                        )
                        .padding(start = Spacing16, end = Spacing4, top = Spacing4, bottom = Spacing4),
                    textStyle = InputTextStyle.copy(color = themeColors.onBackground),
                    cursorBrush = SolidColor(themeColors.primary),
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { attemptUnlock() }),
                    decorationBox = { innerTextField ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = null,
                                tint = themeColors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(Spacing12))
                            Box(modifier = Modifier.weight(1f).padding(vertical = Spacing8)) {
                                if (password.isEmpty()) {
                                    Text(
                                        text = if (isZh) "输入主密码" else "Master password",
                                        color = themeColors.muted,
                                        style = InputTextStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (passwordVisible) {
                                        if (isZh) "隐藏密码" else "Hide password"
                                    } else {
                                        if (isZh) "显示密码" else "Show password"
                                    },
                                    tint = themeColors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                )
            }

            // Reserve space so a validation message doesn't shift the centered form.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .padding(top = Spacing8)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                val displayError = when {
                    remainingCooldownSeconds > 0 -> {
                        if (isZh) "请等待 ${remainingCooldownSeconds} 秒后再试"
                        else "Too many attempts. Wait ${remainingCooldownSeconds}s."
                    }
                    else -> errorMessage
                }
                displayError?.let { message ->
                    Text(
                        text = message,
                        color = themeColors.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing20))

            // 解锁按钮
            Button(
                onClick = { attemptUnlock() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ActionButtonHeight),
                shape = RoundedCornerShape(Radius16),
                colors = ButtonDefaults.buttonColors(containerColor = themeColors.primary, contentColor = themeColors.onPrimary),
                enabled = password.isNotEmpty() && !isVerifying && remainingCooldownSeconds == 0
            ) {
                if (isVerifying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = themeColors.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isZh) "解锁" else "Unlock",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.W700)
                    )
                }
            }

            // 指纹解锁按钮（仅在开启时显示）
            if (preferencesManager.biometricEnabled) {
                Spacer(modifier = Modifier.height(Spacing24))

                PressableScale(
                    enabled = !isVerifying,
                    onClick = {
                        triggerBiometric(context, preferencesManager) {
                            preferencesManager.clearFailedUnlock()
                            remainingCooldownSeconds = 0
                            onUnlocked()
                        }
                    }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(themeColors.primaryLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Fingerprint,
                                contentDescription = null,
                                tint = themeColors.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(Spacing8))
                        Text(
                            text = if (isZh) "点击指纹解锁" else "Tap to use fingerprint",
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * 触发系统指纹/生物识别对话框
 */
private fun triggerBiometric(
    context: Context,
    prefs: PreferencesManager,
    onSuccess: () -> Unit
) {
    val isZh = prefs.language == "CHINESE"
    val activity = context.findFragmentActivity()
    if (activity == null) {
        Toast.makeText(
            context,
            if (isZh) "无法启动指纹验证" else "Unable to start biometric prompt",
            Toast.LENGTH_SHORT
        ).show()
        return
    }

    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.BIOMETRIC_WEAK
    val biometricManager = BiometricManager.from(context)
    val canAuth = biometricManager.canAuthenticate(authenticators)
    if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
        val message = when (canAuth) {
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                if (isZh) "未录入指纹，请先在系统设置中添加" else "No biometrics enrolled"
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                if (isZh) "设备不支持指纹" else "No biometric hardware"
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                if (isZh) "指纹硬件不可用" else "Biometric hardware unavailable"
            else -> if (isZh) "指纹不可用" else "Biometric not available"
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        return
    }

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(if (isZh) "指纹解锁" else "Fingerprint Unlock")
        .setSubtitle(if (isZh) "使用指纹验证身份" else "Verify your identity")
        .setNegativeButtonText(if (isZh) "使用密码" else "Use Password")
        .setAllowedAuthenticators(authenticators)
        .build()

    val biometricPrompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(context),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                val wasCancelled = errorCode == BiometricPrompt.ERROR_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                if (!wasCancelled) {
                    Toast.makeText(context, errString, Toast.LENGTH_SHORT).show()
                }
            }
            override fun onAuthenticationFailed() {
                Toast.makeText(
                    context,
                    if (isZh) "指纹识别失败" else "Fingerprint not recognized",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    )

    biometricPrompt.authenticate(promptInfo)
}

private fun Context.findFragmentActivity(): FragmentActivity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is FragmentActivity) return current
        current = current.baseContext
    }
    return if (current is FragmentActivity) current else null
}
