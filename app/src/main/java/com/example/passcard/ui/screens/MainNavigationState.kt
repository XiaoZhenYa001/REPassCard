package com.example.passcard.ui.screens

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.passcard.data.PasswordSearch
import com.example.passcard.ui.components.TabItem
import com.example.passcard.util.ImportIssue

/** Kept by the unlocked vault's ViewModel, so configuration changes preserve navigation. */
class MainNavigationState {
    val uiState = mutableStateOf(MainUiState())
    val allPasswordsSearchQuery = mutableStateOf(PasswordSearch())
    val allPasswordsCategory = mutableStateOf<String?>(null)

    fun clear() {
        uiState.value = MainUiState()
        allPasswordsSearchQuery.value = PasswordSearch()
        allPasswordsCategory.value = null
    }
}

enum class FileOperationStage { PARSING_IMPORT, IMPORTING, EXPORTING }

@Immutable
data class MainUiState(
    val selectedTab: TabItem = TabItem.HOME,
    val route: MainRoute = MainRoute.Tabs,
    val passwordDetails: PasswordItem? = null,
    val importEntries: List<ImportEntry> = emptyList(),
    val importSelectedIds: Set<String> = emptySet(),
    val importIssues: List<ImportIssue> = emptyList(),
    val importReceipt: ImportReceiptUi? = null,
    val showImportReceipt: Boolean = false,
    val importFinished: Boolean = false,
    val fileOperationStage: FileOperationStage? = null,
    val selectedCategory: String? = null,
    val searchQuery: PasswordSearch = PasswordSearch(),
    val showThemeDropdown: Boolean = false,
    val themeDropdownOffset: IntOffset = IntOffset.Zero,
    val themeDropdownSize: IntSize = IntSize.Zero,
    val showLanguageDropdown: Boolean = false,
    val languageDropdownOffset: IntOffset = IntOffset.Zero,
    val languageDropdownSize: IntSize = IntSize.Zero,
    val showExportFormatPicker: Boolean = false
) {
    val isImportBusy: Boolean
        get() = fileOperationStage == FileOperationStage.PARSING_IMPORT ||
            fileOperationStage == FileOperationStage.IMPORTING
}

@Immutable
sealed interface MainRoute {
    data object Tabs : MainRoute
    data class EditPassword(
        val passwordId: String?,
        val initialPassword: PasswordItem? = null,
        val returnRoute: MainRoute = Tabs,
        val prefilledName: String = "",
        val expandFromSheet: Boolean = false
    ) : MainRoute
    data object ImportPreview : MainRoute
    data object AllPasswords : MainRoute
    data object Help : MainRoute
    data object SearchHelp : MainRoute
    data object CloudBackupHelp : MainRoute
    data object Privacy : MainRoute
    data object About : MainRoute
    data object MasterPasswordSetup : MainRoute
    data object RandomPasswordSettings : MainRoute
    data object WeakPasswords : MainRoute
    data object ReusedPasswords : MainRoute
}

internal enum class MainNavigationDirection {
    FORWARD,
    BACKWARD,
    REPLACE
}

internal fun mainNavigationDirection(
    initialRoute: MainRoute,
    targetRoute: MainRoute
): MainNavigationDirection {
    val initialDepth = initialRoute.navigationDepth()
    val targetDepth = targetRoute.navigationDepth()
    return when {
        targetDepth > initialDepth -> MainNavigationDirection.FORWARD
        targetDepth < initialDepth -> MainNavigationDirection.BACKWARD
        else -> MainNavigationDirection.REPLACE
    }
}

private fun MainRoute.navigationDepth(): Int {
    return when (this) {
        MainRoute.Tabs -> 0
        is MainRoute.EditPassword -> returnRoute.navigationDepth() + 1
        MainRoute.SearchHelp,
        MainRoute.CloudBackupHelp -> 2
        else -> 1
    }
}

internal fun navigateToLinkedEditRoute(
    current: MainRoute.EditPassword,
    target: PasswordItem
): MainRoute.EditPassword {
    if (current.passwordId == null) {
        return MainRoute.EditPassword(
            passwordId = target.id,
            initialPassword = target,
            returnRoute = current.returnRoute
        )
    }
    var cursor: MainRoute = current.returnRoute
    while (cursor is MainRoute.EditPassword) {
        if (cursor.passwordId == target.id) {
            return cursor.copy(initialPassword = target)
        }
        cursor = cursor.returnRoute
    }
    return MainRoute.EditPassword(
        passwordId = target.id,
        initialPassword = target,
        returnRoute = current.copy(initialPassword = null)
    )
}
