package com.example.passcard.util

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.security.MessageDigest
import java.util.UUID

/**
 * 用户偏好设置管理器
 * 使用 SharedPreferences 持久化存储用户设置
 */
class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    
    companion object {
        private const val PREFS_NAME = "repasscard_prefs"
        
        // Keys
        private const val KEY_THEME = "theme"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_CLIPBOARD_CLEAR_ENABLED = "clipboard_clear_enabled"
        private const val KEY_CLIPBOARD_CLEAR_DELAY = "clipboard_clear_delay"
        private const val KEY_AUTO_LOCK_DELAY_SECONDS = "auto_lock_delay_seconds"
        private const val KEY_MASTER_PASSWORD_HASH = "master_password_hash"
        private const val KEY_MASTER_PASSWORD_KDF_VERSION = "master_password_kdf_version"
        private const val KEY_MASTER_PASSWORD_KDF_ITERATIONS = "master_password_kdf_iterations"
        private const val KEY_MASTER_PASSWORD_SALT = "master_password_salt"
        private const val KEY_MASTER_PASSWORD_VERIFIER = "master_password_verifier"
        private const val KEY_MASTER_UNLOCK_FAILED_ATTEMPTS = "master_unlock_failed_attempts"
        private const val KEY_MASTER_UNLOCK_LOCKOUT_UNTIL = "master_unlock_lockout_until"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_SYNC_SECURITY_MODE = "sync_security_mode"
        private const val KEY_OBJECT_PREFIX = "cloud_object_prefix"
        private const val KEY_S3_ENDPOINT = "s3_endpoint"
        private const val KEY_S3_REGION = "s3_region"
        private const val KEY_S3_BUCKET = "s3_bucket"
        private const val KEY_S3_ACCESS_KEY = "s3_access_key"
        private const val KEY_S3_SECRET_KEY = "s3_secret_key"
        private const val KEY_S3_ACCESS_KEY_ENCRYPTED = "s3_access_key_encrypted"
        private const val KEY_S3_ACCESS_KEY_IV = "s3_access_key_iv"
        private const val KEY_S3_SECRET_KEY_ENCRYPTED = "s3_secret_key_encrypted"
        private const val KEY_S3_SECRET_KEY_IV = "s3_secret_key_iv"
        private const val KEY_S3_SESSION_TOKEN_ENCRYPTED = "s3_session_token_encrypted"
        private const val KEY_S3_SESSION_TOKEN_IV = "s3_session_token_iv"
        private const val KEY_VERIFIED_CLOUD_CONNECTION = "verified_cloud_connection"
        private const val KEY_VAULT_REVISION = "vault_revision"
        private const val KEY_LAST_SYNCED_CLOUD_VAULT_REVISION = "last_synced_cloud_vault_revision"
        private const val KEY_LAST_CLOUD_UPDATED_AT = "last_cloud_updated_at"
        private const val KEY_LAST_CLOUD_ETAG = "last_cloud_etag"
        private const val KEY_LAST_LOCAL_SYNC_AT = "last_local_sync_at"
        private const val KEY_AUTO_UPLOAD_FREQUENCY = "auto_upload_frequency"
        private const val KEY_LAST_AUTO_UPLOAD_AT = "last_auto_upload_at"
        private const val KEY_LAST_AUTO_UPLOAD_STATUS = "last_auto_upload_status"
        private const val KEY_LAST_AUTO_UPLOAD_MESSAGE = "last_auto_upload_message"
        private const val KEY_INSTALLATION_ID = "installation_id"
        private const val KEY_RANDOM_PASSWORD_LENGTH = "random_password_length"
        private const val KEY_RANDOM_PASSWORD_UPPERCASE = "random_password_uppercase"
        private const val KEY_RANDOM_PASSWORD_LOWERCASE = "random_password_lowercase"
        private const val KEY_RANDOM_PASSWORD_NUMBERS = "random_password_numbers"
        private const val KEY_RANDOM_PASSWORD_SYMBOLS = "random_password_symbols"
        private const val KEY_RANDOM_PASSWORD_UPPERCASE_CHARACTERS = "random_password_uppercase_characters"
        private const val KEY_RANDOM_PASSWORD_LOWERCASE_CHARACTERS = "random_password_lowercase_characters"
        private const val KEY_RANDOM_PASSWORD_NUMBER_CHARACTERS = "random_password_number_characters"
        private const val KEY_RANDOM_PASSWORD_SYMBOL_CHARACTERS = "random_password_symbol_characters"
        
        // Default Values
        private const val DEFAULT_THEME = "LIGHT"
        private const val DEFAULT_LANGUAGE = "CHINESE"
        private const val DEFAULT_SOUND_ENABLED = true
        private const val DEFAULT_CLIPBOARD_CLEAR_ENABLED = true
        private const val DEFAULT_CLIPBOARD_CLEAR_DELAY = 30
        private const val DEFAULT_AUTO_LOCK_DELAY_SECONDS = 30
    }
    
    var theme: String
        get() = prefs.getString(KEY_THEME, DEFAULT_THEME) ?: DEFAULT_THEME
        set(value) = prefs.edit { putString(KEY_THEME, value) }
    
    var language: String
        get() = prefs.getString(KEY_LANGUAGE, DEFAULT_LANGUAGE) ?: DEFAULT_LANGUAGE
        set(value) = prefs.edit { putString(KEY_LANGUAGE, value) }
    
    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ENABLED, DEFAULT_SOUND_ENABLED)
        set(value) = prefs.edit { putBoolean(KEY_SOUND_ENABLED, value) }
    
    var clipboardClearEnabled: Boolean
        get() = prefs.getBoolean(KEY_CLIPBOARD_CLEAR_ENABLED, DEFAULT_CLIPBOARD_CLEAR_ENABLED)
        set(value) = prefs.edit { putBoolean(KEY_CLIPBOARD_CLEAR_ENABLED, value) }
    
    var clipboardClearDelay: Int
        get() = prefs.getInt(KEY_CLIPBOARD_CLEAR_DELAY, DEFAULT_CLIPBOARD_CLEAR_DELAY)
            .coerceIn(15, 300)
        set(value) = prefs.edit { putInt(KEY_CLIPBOARD_CLEAR_DELAY, value.coerceIn(15, 300)) }

    var autoLockDelaySeconds: Int
        get() = prefs.getInt(KEY_AUTO_LOCK_DELAY_SECONDS, DEFAULT_AUTO_LOCK_DELAY_SECONDS)
            .coerceIn(0, 300)
        set(value) = prefs.edit { putInt(KEY_AUTO_LOCK_DELAY_SECONDS, value.coerceIn(0, 300)) }
    
    // ---- 主密码 ----
    
    val hasMasterPassword: Boolean
        get() = prefs.contains(KEY_MASTER_PASSWORD_VERIFIER) ||
            prefs.contains(KEY_MASTER_PASSWORD_HASH)
    
    fun setMasterPassword(password: String) {
        val record = MasterPasswordKdf.create(password)
        prefs.edit {
            putInt(KEY_MASTER_PASSWORD_KDF_VERSION, record.version)
            putInt(KEY_MASTER_PASSWORD_KDF_ITERATIONS, record.iterations)
            putString(KEY_MASTER_PASSWORD_SALT, record.saltBase64)
            putString(KEY_MASTER_PASSWORD_VERIFIER, record.verifierBase64)
            remove(KEY_MASTER_PASSWORD_HASH)
            remove(KEY_MASTER_UNLOCK_FAILED_ATTEMPTS)
            remove(KEY_MASTER_UNLOCK_LOCKOUT_UNTIL)
        }
    }
    
    fun verifyMasterPassword(password: String): Boolean {
        if (prefs.contains(KEY_MASTER_PASSWORD_VERIFIER)) {
            val record = readMasterPasswordRecord() ?: return false
            return MasterPasswordKdf.verify(password, record)
        }

        val legacyHash = prefs.getString(KEY_MASTER_PASSWORD_HASH, null) ?: return false
        val matchesLegacy = MessageDigest.isEqual(
            legacyHash.toByteArray(Charsets.US_ASCII),
            hashLegacyPassword(password).toByteArray(Charsets.US_ASCII)
        )
        if (matchesLegacy) {
            setMasterPassword(password)
        }
        return matchesLegacy
    }
    
    fun clearMasterPassword(currentPassword: String): Boolean = MasterPasswordRemoval.remove(
        currentPassword = currentPassword,
        verify = ::verifyMasterPassword,
        clearProtection = {
            prefs.edit {
                remove(KEY_MASTER_PASSWORD_HASH)
                remove(KEY_MASTER_PASSWORD_KDF_VERSION)
                remove(KEY_MASTER_PASSWORD_KDF_ITERATIONS)
                remove(KEY_MASTER_PASSWORD_SALT)
                remove(KEY_MASTER_PASSWORD_VERIFIER)
                remove(KEY_MASTER_UNLOCK_FAILED_ATTEMPTS)
                remove(KEY_MASTER_UNLOCK_LOCKOUT_UNTIL)
                putBoolean(KEY_BIOMETRIC_ENABLED, false)
            }
        }
    )
    
    // ---- 指纹解锁 ----

    fun remainingUnlockLockoutSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        val until = prefs.getLong(KEY_MASTER_UNLOCK_LOCKOUT_UNTIL, 0L)
        return MasterPasswordLockoutPolicy.remainingSeconds(until, nowMillis)
    }

    fun recordFailedUnlock(nowMillis: Long = System.currentTimeMillis()): Int {
        val attempts = prefs.getInt(KEY_MASTER_UNLOCK_FAILED_ATTEMPTS, 0) + 1
        val cooldown = MasterPasswordLockoutPolicy.cooldownSecondsForAttempts(attempts)
        val lockoutUntil = MasterPasswordLockoutPolicy.nextLockoutUntilMillis(attempts, nowMillis)
        prefs.edit {
            putInt(KEY_MASTER_UNLOCK_FAILED_ATTEMPTS, attempts)
            putLong(KEY_MASTER_UNLOCK_LOCKOUT_UNTIL, lockoutUntil)
        }
        return cooldown
    }

    fun clearFailedUnlock() {
        prefs.edit {
            remove(KEY_MASTER_UNLOCK_FAILED_ATTEMPTS)
            remove(KEY_MASTER_UNLOCK_LOCKOUT_UNTIL)
        }
    }
    
    var biometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_BIOMETRIC_ENABLED, value) }

    var syncSecurityMode: SyncSecurityMode
        get() = runCatching {
            SyncSecurityMode.valueOf(
                prefs.getString(KEY_SYNC_SECURITY_MODE, SyncSecurityMode.MAXIMUM_SECURITY.name)
                    ?: SyncSecurityMode.MAXIMUM_SECURITY.name
            )
        }.getOrDefault(SyncSecurityMode.MAXIMUM_SECURITY)
        set(value) = prefs.edit { putString(KEY_SYNC_SECURITY_MODE, value.name) }

    val hasVerifiedCloudConnection: Boolean
        get() = prefs.getBoolean(KEY_VERIFIED_CLOUD_CONNECTION, false)

    internal fun readCloudConnection(): CloudConnection = CloudConnection(
        endpoint = prefs.getString(KEY_S3_ENDPOINT, "").orEmpty(),
        region = prefs.getString(KEY_S3_REGION, "").orEmpty(),
        bucket = prefs.getString(KEY_S3_BUCKET, "").orEmpty(),
        accessKey = getEncryptedString(KEY_S3_ACCESS_KEY_ENCRYPTED, KEY_S3_ACCESS_KEY_IV, KEY_S3_ACCESS_KEY),
        secretKey = getEncryptedString(KEY_S3_SECRET_KEY_ENCRYPTED, KEY_S3_SECRET_KEY_IV, KEY_S3_SECRET_KEY),
        sessionToken = getEncryptedString(KEY_S3_SESSION_TOKEN_ENCRYPTED, KEY_S3_SESSION_TOKEN_IV, null),
        objectPrefix = prefs.getString(KEY_OBJECT_PREFIX, "").orEmpty()
    ).normalized()

    /** Call under the vault mutation gate after verifying the exact connection. */
    internal fun saveVerifiedCloudConnection(value: CloudConnection): Boolean {
        val previous = readCloudConnection()
        if (hasVerifiedCloudConnection && previous == value) return false
        val accessKey = KeystoreStringCipher.encrypt(value.accessKey)
        val secretKey = KeystoreStringCipher.encrypt(value.secretKey)
        val sessionToken = value.sessionToken.takeIf { it.isNotBlank() }?.let(KeystoreStringCipher::encrypt)

        val editor = prefs.edit()
            .putString(KEY_S3_ENDPOINT, value.endpoint)
            .putString(KEY_S3_REGION, value.region)
            .putString(KEY_S3_BUCKET, value.bucket)
            .putString(KEY_OBJECT_PREFIX, value.objectPrefix)
            .putString(KEY_AUTO_UPLOAD_FREQUENCY, AutoUploadFrequency.OFF.name)
            .putString(KEY_SYNC_SECURITY_MODE, SyncSecurityMode.MAXIMUM_SECURITY.name)
            .putBoolean(KEY_VERIFIED_CLOUD_CONNECTION, true)
            .remove(KEY_LAST_AUTO_UPLOAD_AT)
            .remove(KEY_LAST_AUTO_UPLOAD_STATUS)
            .remove(KEY_LAST_AUTO_UPLOAD_MESSAGE)
        editor.putEncryptedString(accessKey, KEY_S3_ACCESS_KEY_ENCRYPTED, KEY_S3_ACCESS_KEY_IV, KEY_S3_ACCESS_KEY)
        editor.putEncryptedString(secretKey, KEY_S3_SECRET_KEY_ENCRYPTED, KEY_S3_SECRET_KEY_IV, KEY_S3_SECRET_KEY)
        editor.putEncryptedString(sessionToken, KEY_S3_SESSION_TOKEN_ENCRYPTED, KEY_S3_SESSION_TOKEN_IV, null)
        if (!previous.hasSameTarget(value)) {
            editor.remove(KEY_LAST_SYNCED_CLOUD_VAULT_REVISION)
                .remove(KEY_LAST_CLOUD_UPDATED_AT)
                .remove(KEY_LAST_CLOUD_ETAG)
                .remove(KEY_LAST_LOCAL_SYNC_AT)
        }
        check(editor.commit()) { "无法保存已验证的云端连接。" }
        return true
    }

    var vaultRevision: Long
        get() = prefs.getLong(KEY_VAULT_REVISION, 0L)
        set(value) = prefs.edit { putLong(KEY_VAULT_REVISION, value.coerceAtLeast(0L)) }

    var lastSyncedCloudVaultRevision: Long
        get() = prefs.getLong(KEY_LAST_SYNCED_CLOUD_VAULT_REVISION, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_SYNCED_CLOUD_VAULT_REVISION, value.coerceAtLeast(0L)) }

    var lastCloudUpdatedAt: Long
        get() = prefs.getLong(KEY_LAST_CLOUD_UPDATED_AT, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_CLOUD_UPDATED_AT, value.coerceAtLeast(0L)) }

    var lastCloudEtag: String
        get() = prefs.getString(KEY_LAST_CLOUD_ETAG, "") ?: ""
        set(value) = prefs.edit { putString(KEY_LAST_CLOUD_ETAG, value) }

    fun recordCloudSync(revision: Long, updatedAt: Long, etag: String) {
        prefs.edit {
            putLong(KEY_VAULT_REVISION, revision.coerceAtLeast(0L))
            putLong(KEY_LAST_SYNCED_CLOUD_VAULT_REVISION, revision.coerceAtLeast(0L))
            putLong(KEY_LAST_CLOUD_UPDATED_AT, updatedAt.coerceAtLeast(0L))
            putString(KEY_LAST_CLOUD_ETAG, etag)
            putLong(KEY_LAST_LOCAL_SYNC_AT, System.currentTimeMillis())
        }
    }

    var lastLocalSyncAt: Long
        get() = prefs.getLong(KEY_LAST_LOCAL_SYNC_AT, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_LOCAL_SYNC_AT, value.coerceAtLeast(0L)) }

    var autoUploadFrequency: AutoUploadFrequency
        get() = enumPreference(KEY_AUTO_UPLOAD_FREQUENCY, AutoUploadFrequency.OFF)
        set(value) = prefs.edit { putString(KEY_AUTO_UPLOAD_FREQUENCY, value.name) }

    var lastAutoUploadAt: Long
        get() = prefs.getLong(KEY_LAST_AUTO_UPLOAD_AT, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_AUTO_UPLOAD_AT, value.coerceAtLeast(0L)) }

    var lastAutoUploadStatus: AutoUploadStatus
        get() = enumPreference(KEY_LAST_AUTO_UPLOAD_STATUS, AutoUploadStatus.NEVER)
        set(value) = prefs.edit { putString(KEY_LAST_AUTO_UPLOAD_STATUS, value.name) }

    var lastAutoUploadMessage: String
        get() = prefs.getString(KEY_LAST_AUTO_UPLOAD_MESSAGE, "") ?: ""
        set(value) = prefs.edit { putString(KEY_LAST_AUTO_UPLOAD_MESSAGE, value.take(240)) }

    fun recordAutoUpload(status: AutoUploadStatus, message: String, occurredAt: Long = System.currentTimeMillis()) {
        prefs.edit {
            putLong(KEY_LAST_AUTO_UPLOAD_AT, occurredAt.coerceAtLeast(0L))
            putString(KEY_LAST_AUTO_UPLOAD_STATUS, status.name)
            putString(KEY_LAST_AUTO_UPLOAD_MESSAGE, message.take(240))
        }
    }

    @Synchronized
    fun getOrCreateInstallationId(): String {
        prefs.getString(KEY_INSTALLATION_ID, null)?.takeIf { it.isNotBlank() }?.let { return it }
        return UUID.randomUUID().toString().also { generated ->
            prefs.edit { putString(KEY_INSTALLATION_ID, generated) }
        }
    }

    var randomPasswordSpec: RandomPasswordSpec
        get() = RandomPasswordSpec(
            length = prefs.getInt(KEY_RANDOM_PASSWORD_LENGTH, RandomPasswordSpec.DEFAULT_LENGTH),
            includeUppercase = prefs.getBoolean(KEY_RANDOM_PASSWORD_UPPERCASE, true),
            includeLowercase = prefs.getBoolean(KEY_RANDOM_PASSWORD_LOWERCASE, true),
            includeNumbers = prefs.getBoolean(KEY_RANDOM_PASSWORD_NUMBERS, true),
            includeSymbols = prefs.getBoolean(KEY_RANDOM_PASSWORD_SYMBOLS, true),
            uppercaseCharacters = prefs.getString(KEY_RANDOM_PASSWORD_UPPERCASE_CHARACTERS, null)
                ?: PasswordCharacterGroup.Uppercase.availableCharacters,
            lowercaseCharacters = prefs.getString(KEY_RANDOM_PASSWORD_LOWERCASE_CHARACTERS, null)
                ?: PasswordCharacterGroup.Lowercase.availableCharacters,
            numberCharacters = prefs.getString(KEY_RANDOM_PASSWORD_NUMBER_CHARACTERS, null)
                ?: PasswordCharacterGroup.Numbers.availableCharacters,
            symbolCharacters = prefs.getString(KEY_RANDOM_PASSWORD_SYMBOL_CHARACTERS, null)
                ?: PasswordCharacterGroup.Symbols.availableCharacters
        ).normalized()
        set(value) {
            val normalized = value.normalized()
            prefs.edit {
                putInt(KEY_RANDOM_PASSWORD_LENGTH, normalized.length)
                putBoolean(KEY_RANDOM_PASSWORD_UPPERCASE, normalized.includeUppercase)
                putBoolean(KEY_RANDOM_PASSWORD_LOWERCASE, normalized.includeLowercase)
                putBoolean(KEY_RANDOM_PASSWORD_NUMBERS, normalized.includeNumbers)
                putBoolean(KEY_RANDOM_PASSWORD_SYMBOLS, normalized.includeSymbols)
                putString(KEY_RANDOM_PASSWORD_UPPERCASE_CHARACTERS, normalized.uppercaseCharacters)
                putString(KEY_RANDOM_PASSWORD_LOWERCASE_CHARACTERS, normalized.lowercaseCharacters)
                putString(KEY_RANDOM_PASSWORD_NUMBER_CHARACTERS, normalized.numberCharacters)
                putString(KEY_RANDOM_PASSWORD_SYMBOL_CHARACTERS, normalized.symbolCharacters)
            }
        }

    fun nextVaultRevision(): Long {
        val next = vaultRevision + 1L
        vaultRevision = next
        return next
    }
    
    // ---- 工具 ----
    
    fun clear() {
        prefs.edit { clear() }
    }
    
    private fun readMasterPasswordRecord(): MasterPasswordRecord? {
        val salt = prefs.getString(KEY_MASTER_PASSWORD_SALT, null) ?: return null
        val verifier = prefs.getString(KEY_MASTER_PASSWORD_VERIFIER, null) ?: return null
        return MasterPasswordRecord(
            version = prefs.getInt(KEY_MASTER_PASSWORD_KDF_VERSION, -1),
            iterations = prefs.getInt(KEY_MASTER_PASSWORD_KDF_ITERATIONS, -1),
            saltBase64 = salt,
            verifierBase64 = verifier
        )
    }

    private fun hashLegacyPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(password.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    private inline fun <reified T : Enum<T>> enumPreference(key: String, default: T): T {
        val stored = prefs.getString(key, default.name) ?: default.name
        return enumValues<T>().firstOrNull { it.name == stored } ?: default
    }

    private fun getEncryptedString(
        encryptedKey: String,
        ivKey: String,
        legacyPlaintextKey: String?
    ): String {
        val encrypted = prefs.getString(encryptedKey, null)
        val iv = prefs.getString(ivKey, null)
        if (!encrypted.isNullOrBlank() && !iv.isNullOrBlank()) {
            return runCatching { KeystoreStringCipher.decrypt(encrypted, iv) }.getOrDefault("")
        }

        val legacy = legacyPlaintextKey?.let { prefs.getString(it, null) }.orEmpty()
        if (legacy.isNotBlank()) {
            putEncryptedString(legacy, encryptedKey, ivKey, legacyPlaintextKey)
        }
        return legacy
    }

    private fun putEncryptedString(
        value: String,
        encryptedKey: String,
        ivKey: String,
        legacyPlaintextKey: String?
    ) {
        prefs.edit {
            putEncryptedString(value.takeIf { it.isNotBlank() }?.let(KeystoreStringCipher::encrypt),
                encryptedKey, ivKey, legacyPlaintextKey)
        }
    }

    private fun SharedPreferences.Editor.putEncryptedString(
        value: EncryptedString?,
        encryptedKey: String,
        ivKey: String,
        legacyPlaintextKey: String?
    ) {
        if (value == null) {
            remove(encryptedKey)
            remove(ivKey)
        } else {
            putString(encryptedKey, value.ciphertext)
            putString(ivKey, value.iv)
        }
        if (legacyPlaintextKey != null) remove(legacyPlaintextKey)
    }
}

enum class SyncSecurityMode {
    MAXIMUM_SECURITY,
    CONVENIENCE
}

enum class AutoUploadFrequency(val intervalDays: Long) {
    OFF(0),
    DAILY(1),
    WEEKLY(7),
    MONTHLY(30)
}

enum class AutoUploadStatus {
    NEVER,
    SUCCESS,
    SKIPPED_EMPTY,
    CONFLICT,
    ERROR
}
