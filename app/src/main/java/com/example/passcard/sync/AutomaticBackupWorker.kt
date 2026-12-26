package com.example.passcard.sync

import android.content.Context
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.passcard.data.AppDatabase
import com.example.passcard.data.AutomaticBackupKeyStore
import com.example.passcard.util.AutoUploadFrequency
import com.example.passcard.util.AutoUploadStatus
import com.example.passcard.util.PreferencesManager
import com.example.passcard.util.SyncSecurityMode
import kotlinx.coroutines.CancellationException

class AutomaticBackupWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(appContext, workerParameters) {

    override suspend fun doWork(): Result {
        val preferences = PreferencesManager(applicationContext)
        val authorization = VaultMutationGate.run {
            if (preferences.autoUploadFrequency == AutoUploadFrequency.OFF ||
                !preferences.hasVerifiedCloudConnection) return@run null
            val connection = preferences.readCloudConnection()
            val problem = when {
                preferences.syncSecurityMode != SyncSecurityMode.CONVENIENCE -> "安全模式已变化，请重新授权自动上传"
                !connection.isComplete -> "云端连接配置不完整"
                else -> null
            }
            val backupPassword = if (problem == null) AutomaticBackupKeyStore.read(applicationContext) else null
            if (backupPassword == null) {
                preferences.recordAutoUpload(AutoUploadStatus.ERROR, problem ?: "自动上传密钥不可用，请重新授权")
                null
            } else connection to backupPassword
        } ?: return Result.success()
        val (connection, backupPassword) = authorization

        suspend fun record(status: AutoUploadStatus, message: String) {
            VaultMutationGate.run {
                if (preferences.autoUploadFrequency != AutoUploadFrequency.OFF &&
                    preferences.hasVerifiedCloudConnection && preferences.readCloudConnection() == connection) {
                    preferences.recordAutoUpload(status, message)
                }
            }
        }

        return try {
            val passwords = AppDatabase.getInstance(applicationContext)
                .passwordDao()
                .getAllPasswordsSnapshot()
            val repository = CloudSyncRepository(applicationContext, preferences, connection)
            val snapshot = repository.fetchCloudSnapshot(passwords.size)
            when (AutomaticBackupPolicy.decide(snapshot, preferences.lastSyncedCloudVaultRevision)) {
                AutomaticBackupDecision.SKIP_EMPTY_LOCAL -> {
                    record(AutoUploadStatus.SKIPPED_EMPTY, "本地保险库为空，已跳过上传")
                    Result.success()
                }
                AutomaticBackupDecision.STOP_FOR_CLOUD_CONFLICT -> {
                    record(AutoUploadStatus.CONFLICT, "云端包含较新修订，需要手动处理")
                    Result.success()
                }
                AutomaticBackupDecision.UPLOAD -> {
                    repository.uploadEncryptedVault(
                        backupPassword = backupPassword,
                        passwords = passwords,
                        deviceId = preferences.getOrCreateInstallationId(),
                        deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                        userConfirmedEmptyOverwrite = false,
                        loadPasswords = {
                            AppDatabase.getInstance(applicationContext).passwordDao().getAllPasswordsSnapshot()
                                .also { if (it.isEmpty()) throw EmptyAutomaticVaultException() }
                        },
                        automatic = true
                    ).getOrThrow()
                    record(AutoUploadStatus.SUCCESS, "加密备份已自动上传")
                    Result.success()
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: CloudConnectionChangedException) {
            Result.success()
        } catch (error: EmptyAutomaticVaultException) {
            record(AutoUploadStatus.SKIPPED_EMPTY, "本地保险库为空，已跳过上传")
            Result.success()
        } catch (error: CloudWriteConflictException) {
            record(AutoUploadStatus.CONFLICT, "云端备份已更新，请先保留本地记录并手动处理")
            Result.success()
        } catch (error: javax.crypto.BadPaddingException) {
            record(AutoUploadStatus.ERROR, "云端备份密码不匹配，请重新授权自动上传")
            Result.failure()
        } catch (error: CloudConditionalWriteCheckException) {
            record(AutoUploadStatus.ERROR, error.detail)
            val transient = error.reason == CloudConditionalWriteFailure.REQUEST_FAILED ||
                (error.reason == CloudConditionalWriteFailure.HTTP_ERROR &&
                    error.httpStatus?.let { it in 500..599 && it != 501 } == true)
            if (transient && runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        } catch (error: Throwable) {
            record(
                AutoUploadStatus.ERROR,
                error.message?.takeIf { it.isNotBlank() } ?: "自动上传失败"
            )
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    private class EmptyAutomaticVaultException : IllegalStateException()

    companion object {
        private const val MAX_RETRIES = 3
    }
}
