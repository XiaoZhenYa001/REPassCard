package com.example.passcard.ui.screens

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.passcard.ui.components.ExportFormat
import com.example.passcard.util.CsvExporter
import com.example.passcard.util.CsvImporter
import com.example.passcard.util.ExportPasswordEntry
import com.example.passcard.util.FileFormatDetector
import com.example.passcard.util.ImportIssue
import com.example.passcard.util.ImportDeduplication
import com.example.passcard.util.ImportRecordContent
import com.example.passcard.util.PasswordEntryCsv
import com.example.passcard.util.JsonExporter
import com.example.passcard.util.JsonImporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainFileActions(
    val launchImportPicker: () -> Unit,
    val requestExport: (ExportFormat) -> Unit,
    val closeImportPreview: () -> Unit,
    val commitSelectedImports: () -> Unit,
    val handleReceiptAction: (ImportReceiptActionType?) -> Unit
)

@Composable
fun rememberMainFileActions(
    readUiState: () -> MainUiState,
    currentLanguage: AppLanguage,
    updateUiState: ((MainUiState) -> MainUiState) -> Unit,
    loadAllPasswords: suspend () -> List<PasswordItem>,
    onImportPasswords: (suspend (List<PasswordItem>) -> Unit)?,
    onSavePassword: (suspend (PasswordItem) -> Unit)?,
    offerSavedExportShare: suspend (savedMessage: String, shareLabel: String) -> Boolean
): MainFileActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestLanguage by rememberUpdatedState(currentLanguage)
    val latestLoadAllPasswords by rememberUpdatedState(loadAllPasswords)
    val latestOnImportPasswords by rememberUpdatedState(onImportPasswords)
    val latestOnSavePassword by rememberUpdatedState(onSavePassword)
    fun isFileOperationRunning(): Boolean = readUiState().fileOperationStage != null

    fun closeImportPreview() {
        updateUiState {
            it.copy(
                route = MainRoute.Tabs,
                importEntries = emptyList(),
                importSelectedIds = emptySet(),
                importIssues = emptyList(),
                importReceipt = null,
                showImportReceipt = false,
                importFinished = false,
                fileOperationStage = null
            )
        }
    }

    fun commitSelectedImports() {
        if (isFileOperationRunning()) return
        val state = readUiState()
        val language = latestLanguage
        if (state.importFinished) return
        if (state.importSelectedIds.isEmpty()) {
            updateUiState {
                it.copy(showImportReceipt = true, importReceipt = buildNoSelectionReceipt(language))
            }
            return
        }

        updateUiState { it.copy(fileOperationStage = FileOperationStage.IMPORTING) }
        scope.launch {
            val startedAt = System.currentTimeMillis()
            try {
                val passwordSnapshot = withContext(Dispatchers.IO) { latestLoadAllPasswords() }
                val selectedEntries = withContext(Dispatchers.Default) {
                    state.importEntries.filter { it.id in state.importSelectedIds }
                }
                if (selectedEntries.isEmpty()) {
                    updateUiState {
                        it.copy(showImportReceipt = true, importReceipt = buildNoSelectionReceipt(language))
                    }
                    return@launch
                }
                val (toInsert, duplicateSkipped) = withContext(Dispatchers.Default) {
                    val flags = ImportDeduplication.duplicateFlags(
                        passwordSnapshot.map { it.importContent() }, selectedEntries.map { it.importContent() }
                    )
                    val existingIds = passwordSnapshot.map { it.id }.toSet()
                    val existingByContent = passwordSnapshot.associateBy({ it.importContent() }, { it.id })
                    val accepted = selectedEntries.filterIndexed { index, _ -> !flags[index] }
                    val assignedIds = accepted.map { "import_${UUID.randomUUID()}" }
                    val sourceIdToVaultId = HashMap<String, String>()
                    selectedEntries.forEachIndexed { index, entry ->
                        if (flags[index] && entry.sourceId.isNotBlank()) {
                            existingByContent[entry.importContent()]?.let { existingId ->
                                sourceIdToVaultId[entry.sourceId] = existingId
                            }
                        }
                    }
                    accepted.forEachIndexed { index, entry ->
                        if (entry.sourceId.isNotBlank()) {
                            sourceIdToVaultId[entry.sourceId] = assignedIds[index]
                        }
                    }
                    val newPasswords = accepted.mapIndexed { index, entry ->
                        val resolvedLink = when {
                            entry.linkedAccountId.isBlank() -> ""
                            entry.linkedAccountId in sourceIdToVaultId -> sourceIdToVaultId.getValue(entry.linkedAccountId)
                            entry.linkedAccountId in existingIds -> entry.linkedAccountId
                            else -> ""
                        }
                        PasswordItem(
                            id = assignedIds[index],
                            name = entry.service,
                            username = entry.username,
                            phone = entry.phone,
                            email = entry.email,
                            website = entry.website,
                            password = entry.password,
                            category = entry.category,
                            note = entry.note,
                            iconType = entry.iconType,
                            iconValue = entry.iconValue,
                            linkedAccountId = if (resolvedLink == assignedIds[index]) "" else resolvedLink,
                            customFields = entry.customFields
                        )
                    }
                    newPasswords to flags.count { it }
                }

                if (toInsert.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        val importPasswords = latestOnImportPasswords
                        if (importPasswords != null) {
                            importPasswords(toInsert)
                        } else {
                            val savePassword = latestOnSavePassword
                                ?: error("Vault is not available for import")
                            toInsert.forEach { savePassword(it) }
                        }
                    }
                }

                val skippedInPreview = state.importEntries.count {
                    it.isDuplicate && it.id !in state.importSelectedIds
                }
                val receipt = buildImportDoneReceipt(
                    importedCount = toInsert.size,
                    duplicateSkipped = duplicateSkipped,
                    parseIssueCount = state.importIssues.size,
                    selectedCount = selectedEntries.size,
                    durationMillis = System.currentTimeMillis() - startedAt,
                    language = language,
                    skippedInPreview = skippedInPreview
                )
                updateUiState {
                    val completed = toInsert.isNotEmpty()
                    it.copy(
                        importReceipt = receipt,
                        showImportReceipt = true,
                        importFinished = completed,
                        importEntries = if (completed) emptyList() else it.importEntries,
                        importSelectedIds = if (completed) emptySet() else it.importSelectedIds
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                val message = if (language == AppLanguage.CHINESE) {
                    "导入未完成，请重试。"
                } else {
                    "Import did not complete. Please try again."
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            } finally {
                updateUiState { it.copy(fileOperationStage = null, exportTargetIds = null) }
            }
        }
    }

    fun exportPasswords(format: ExportFormat, uri: Uri) {
        if (isFileOperationRunning()) return
        val language = latestLanguage
        updateUiState { it.copy(fileOperationStage = FileOperationStage.EXPORTING) }
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            var complete = false
            try {
                withContext(Dispatchers.IO) {
                    val resolver = context.contentResolver
                    val targetIds = readUiState().exportTargetIds
                    val sourceItems = latestLoadAllPasswords().let { items ->
                        if (targetIds != null) items.filter { it.id in targetIds } else items
                    }
                    val exportData = sourceItems.map { password ->
                        ExportPasswordEntry(
                            service = password.name,
                            username = password.username,
                            phone = password.phone,
                            email = password.email,
                            website = password.website,
                            password = password.password,
                            note = password.note,
                            category = password.category,
                            iconType = password.iconType,
                            iconValue = password.iconValue,
                            id = password.id,
                            linkedAccountId = password.linkedAccountId,
                            customFields = password.customFields
                        )
                    }
                    checkNotNull(resolver.openOutputStream(uri)).bufferedWriter(Charsets.UTF_8).use { writer ->
                        when (format) {
                            ExportFormat.CSV -> CsvExporter.writeCsv(writer, exportData)
                            ExportFormat.JSON -> writer.write(JsonExporter.createJsonContent(exportData))
                        }
                    }
                    complete = true
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                val failureMessage = if (language == AppLanguage.CHINESE) {
                    "导出失败，请检查所选位置后重试。"
                } else {
                    "Export failed. Check the chosen location and try again."
                }
                Toast.makeText(context, failureMessage, Toast.LENGTH_SHORT).show()
                return@launch
            } finally {
                if (!complete) withContext(NonCancellable + Dispatchers.IO) {
                    runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                }
                updateUiState { it.copy(fileOperationStage = null, exportTargetIds = null) }
            }
            val zh = language == AppLanguage.CHINESE
            if (offerSavedExportShare(
                    if (zh) "明文文件已保存" else "Plaintext file saved",
                    if (zh) "分享" else "Share"
                )
            ) {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = format.mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching { context.startActivity(Intent.createChooser(send, null)) }
                    .onFailure {
                        val message = if (zh) "无法打开分享菜单" else "Unable to open sharing"
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    val importFilePickerLauncher = rememberVaultFileLauncher("open-import", remember { ActivityResultContracts.OpenDocument() }) { uri ->
        if (uri == null || isFileOperationRunning()) return@rememberVaultFileLauncher
        val language = latestLanguage
        updateUiState { it.copy(fileOperationStage = FileOperationStage.PARSING_IMPORT) }
        scope.launch {
            val startedAt = System.currentTimeMillis()
            try {
                val prepared = withContext(Dispatchers.IO) {
                    val passwordSnapshot = latestLoadAllPasswords()
                    val (format, content) = FileFormatDetector.detectFromUri(context, uri)
                    val parsed = when (format) {
                        FileFormatDetector.FileFormat.JSON -> JsonImporter.parseJsonContent(content)
                        FileFormatDetector.FileFormat.CSV -> CsvImporter.parseCsvContent(content)
                    }
                    val flags = ImportDeduplication.duplicateFlags(
                        passwordSnapshot.map { it.importContent() }, parsed.entries.map { it.importContent() }
                    )
                    val batchId = UUID.randomUUID().toString()
                    val entries = parsed.entries.mapIndexed { index, entry ->
                        ImportEntry(
                            id = "preview_${batchId}_$index",
                            service = entry.service,
                            username = entry.username,
                            phone = entry.phone,
                            email = entry.email,
                            website = entry.website,
                            password = entry.password,
                            note = entry.note,
                            category = entry.category,
                            sourceRow = entry.sourceRow,
                            isDuplicate = flags[index],
                            iconType = entry.iconType,
                            iconValue = entry.iconValue,
                            sourceId = entry.sourceId,
                            linkedAccountId = entry.linkedAccountId,
                            customFields = entry.customFields
                        )
                    }
                    val selectedIds = entries.filterNot { it.isDuplicate }.map { it.id }.toSet()
                    val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "file"
                    PreparedImport(
                        entries = entries,
                        selectedIds = selectedIds,
                        issues = parsed.issues.map { it.copy(rawRow = "") },
                        receipt = buildParseReceipt(parsed, flags.count { it }, fileName,
                            System.currentTimeMillis() - startedAt, language)
                    )
                }
                updateUiState {
                    it.copy(
                        route = MainRoute.ImportPreview,
                        importEntries = prepared.entries,
                        importSelectedIds = prepared.selectedIds,
                        importIssues = prepared.issues,
                        importReceipt = prepared.receipt,
                        showImportReceipt = true,
                        importFinished = false
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val reason = error.message ?: if (language == AppLanguage.CHINESE) "无法解析文件" else "Unable to parse file"
                updateUiState {
                    it.copy(
                        route = MainRoute.ImportPreview,
                        importEntries = emptyList(),
                        importSelectedIds = emptySet(),
                        importIssues = listOf(ImportIssue(rowNumber = 0, reason = reason, rawRow = "")),
                        importReceipt = buildParseFailureReceipt(reason, language),
                        showImportReceipt = true,
                        importFinished = false
                    )
                }
            } finally {
                updateUiState { it.copy(fileOperationStage = null, exportTargetIds = null) }
            }
        }
    }

    val csvLocation = rememberVaultFileLauncher("save-csv", remember {
        ActivityResultContracts.CreateDocument(ExportFormat.CSV.mimeType)
    }) { uri ->
        if (uri != null) exportPasswords(ExportFormat.CSV, uri)
    }
    val jsonLocation = rememberVaultFileLauncher("save-json", remember {
        ActivityResultContracts.CreateDocument(ExportFormat.JSON.mimeType)
    }) { uri ->
        if (uri != null) exportPasswords(ExportFormat.JSON, uri)
    }

    return remember(importFilePickerLauncher, csvLocation, jsonLocation) {
        MainFileActions(
            launchImportPicker = {
                if (!isFileOperationRunning()) importFilePickerLauncher(IMPORT_MIME_TYPES)
            },
            requestExport = requestExport@ { format ->
                if (isFileOperationRunning()) return@requestExport
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
                val name = "passwords_export_${timestamp}.${format.extension}"
                when (format) {
                    ExportFormat.CSV -> csvLocation(name)
                    ExportFormat.JSON -> jsonLocation(name)
                }
            },
            closeImportPreview = { if (!isFileOperationRunning()) closeImportPreview() },
            commitSelectedImports = ::commitSelectedImports,
            handleReceiptAction = handleReceiptAction@ { action ->
                if (isFileOperationRunning()) return@handleReceiptAction
                when (action) {
                    ImportReceiptActionType.START_IMPORT -> commitSelectedImports()
                    ImportReceiptActionType.PICK_FILE -> {
                        closeImportPreview()
                        importFilePickerLauncher(IMPORT_MIME_TYPES)
                    }
                    ImportReceiptActionType.SHOW_ISSUES -> {
                        updateUiState { it.copy(showImportReceipt = false) }
                    }
                    ImportReceiptActionType.CLOSE_PREVIEW -> {
                        closeImportPreview()
                    }
                    null -> Unit
                }
            }
        )
    }
}

@Composable
private fun <I, O> rememberVaultFileLauncher(
    key: String,
    contract: ActivityResultContract<I, O>,
    onResult: (O) -> Unit
): (I) -> Unit {
    val registry = checkNotNull(LocalActivityResultRegistryOwner.current).activityResultRegistry
    val currentCallback by rememberUpdatedState(onResult)
    var launcher by remember { mutableStateOf<ActivityResultLauncher<I>?>(null) }
    DisposableEffect(registry, key, contract) {
        // A file picker can outlive this composition when the vault locks. The registry
        // delivers the result to the same key when the user unlocks the vault again.
        val registered = registry.register("passcard-file-$key", contract) { currentCallback(it) }
        launcher = registered
        onDispose { registered.unregister() }
    }
    return remember { { input -> launcher?.launch(input) ?: Unit } }
}

private val IMPORT_MIME_TYPES = arrayOf(
    "text/csv",
    "text/comma-separated-values",
    "application/csv",
    "text/tab-separated-values",
    "application/json",
    "text/json",
    "*/*"
)

private data class PreparedImport(
    val entries: List<ImportEntry>,
    val selectedIds: Set<String>,
    val issues: List<ImportIssue>,
    val receipt: ImportReceiptUi
)

private fun PasswordItem.importContent() = ImportRecordContent(
    name, username, phone, email, password, note, category, iconType, iconValue, website, customFields
)

private fun PasswordEntryCsv.importContent() = ImportRecordContent(
    service, username, phone, email, password, note, category, iconType, iconValue, website, customFields
)

private fun ImportEntry.importContent() = ImportRecordContent(
    service, username, phone, email, password, note, category, iconType, iconValue, website, customFields
)
