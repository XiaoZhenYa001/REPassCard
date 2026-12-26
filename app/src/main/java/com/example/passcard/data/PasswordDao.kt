package com.example.passcard.data

import androidx.room.*
import androidx.paging.PagingSource
import kotlinx.coroutines.flow.Flow

private const val PASSWORD_FILTER_WHERE = """
    WHERE deletedAt IS NULL
        AND (:filterCategory = 0 OR TRIM(category) COLLATE NOCASE IN (:categories))
        AND (:query = ''
            OR ((:field IS NULL OR :field = 'name') AND name LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'website') AND website LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'username') AND username LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'phone') AND phone LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'email') AND email LIKE :contains ESCAPE '\')
            OR (:field = 'password' AND password LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'category') AND
                (category LIKE :contains ESCAPE '\' OR TRIM(category) COLLATE NOCASE IN (:matchedCategories)))
            OR ((:field IS NULL OR :field = 'note') AND note LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'custom') AND json_valid(customFieldsJson) AND EXISTS (
                SELECT 1 FROM json_each(passwords.customFieldsJson) AS cf
                WHERE json_extract(cf.value, '$.label') LIKE :contains ESCAPE '\'
                    OR json_extract(cf.value, '$.value') LIKE :contains ESCAPE '\'
            )))
"""

private const val PASSWORD_ORDER_BY = """
    ORDER BY
        CASE WHEN :query = '' THEN isPinned ELSE 0 END DESC,
        CASE
            WHEN :query = '' THEN 0
            WHEN (:field IS NULL OR :field = 'name') AND name = :query COLLATE NOCASE THEN 0
            WHEN (:field IS NULL OR :field = 'name') AND name LIKE :prefix ESCAPE '\' THEN 1
            WHEN (:field IS NULL OR :field = 'name') AND name LIKE :contains ESCAPE '\' THEN 2
            WHEN (:field IS NULL OR :field = 'website') AND website = :query COLLATE NOCASE THEN 10
            WHEN (:field IS NULL OR :field = 'website') AND website LIKE :prefix ESCAPE '\' THEN 11
            WHEN (:field IS NULL OR :field = 'website') AND website LIKE :contains ESCAPE '\' THEN 12
            WHEN (:field IS NULL OR :field = 'username') AND username = :query COLLATE NOCASE THEN 20
            WHEN (:field IS NULL OR :field = 'username') AND username LIKE :prefix ESCAPE '\' THEN 21
            WHEN (:field IS NULL OR :field = 'username') AND username LIKE :contains ESCAPE '\' THEN 22
            WHEN (:field IS NULL OR :field = 'email') AND email = :query COLLATE NOCASE THEN 30
            WHEN (:field IS NULL OR :field = 'email') AND email LIKE :prefix ESCAPE '\' THEN 31
            WHEN (:field IS NULL OR :field = 'email') AND email LIKE :contains ESCAPE '\' THEN 32
            WHEN (:field IS NULL OR :field = 'phone') AND phone = :query THEN 40
            WHEN (:field IS NULL OR :field = 'phone') AND phone LIKE :prefix ESCAPE '\' THEN 41
            WHEN (:field IS NULL OR :field = 'phone') AND phone LIKE :contains ESCAPE '\' THEN 42
            WHEN :field = 'password' AND password = :query THEN 50
            WHEN :field = 'password' AND password LIKE :prefix ESCAPE '\' THEN 51
            WHEN :field = 'password' AND password LIKE :contains ESCAPE '\' THEN 52
            WHEN (:field IS NULL OR :field = 'category') AND category = :query COLLATE NOCASE THEN 60
            WHEN (:field IS NULL OR :field = 'category') AND category LIKE :prefix ESCAPE '\' THEN 61
            WHEN (:field IS NULL OR :field = 'category') AND
                (category LIKE :contains ESCAPE '\' OR TRIM(category) COLLATE NOCASE IN (:matchedCategories)) THEN 62
            WHEN (:field IS NULL OR :field = 'custom') AND json_valid(customFieldsJson) AND EXISTS (
                SELECT 1 FROM json_each(passwords.customFieldsJson) AS cf
                WHERE json_extract(cf.value, '$.label') LIKE :contains ESCAPE '\'
                    OR json_extract(cf.value, '$.value') LIKE :contains ESCAPE '\'
            ) THEN 70
            WHEN (:field IS NULL OR :field = 'note') AND note = :query COLLATE NOCASE THEN 80
            WHEN (:field IS NULL OR :field = 'note') AND note LIKE :prefix ESCAPE '\' THEN 81
            WHEN (:field IS NULL OR :field = 'note') AND note LIKE :contains ESCAPE '\' THEN 82
            ELSE 99
        END,
        isPinned DESC,
        CASE WHEN :sortOrder = 'NAME_ASC' THEN (CASE WHEN TRIM(name) = '' THEN 1 ELSE 0 END) END ASC,
        CASE WHEN :sortOrder = 'NAME_ASC' THEN LOWER(TRIM(name)) END ASC,
        CASE WHEN :sortOrder = 'CREATED_DESC' THEN createdAt END DESC,
        updatedAt DESC,
        id ASC
"""

private const val PASSWORD_SEARCH_QUERY = "SELECT * FROM passwords " + PASSWORD_FILTER_WHERE + PASSWORD_ORDER_BY
private const val PASSWORD_FILTER_COUNT_QUERY = "SELECT COUNT(*) FROM passwords " + PASSWORD_FILTER_WHERE

@Dao
interface PasswordDao {
    @Query("SELECT * FROM passwords WHERE deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC LIMIT :limit")
    fun getRecentPasswords(limit: Int): Flow<List<PasswordEntity>>

    @Query("SELECT DISTINCT category FROM passwords WHERE deletedAt IS NULL ORDER BY category COLLATE NOCASE")
    fun getCategories(): Flow<List<String>>

    @Query("SELECT * FROM passwords WHERE deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllPasswords(): Flow<List<PasswordEntity>>

    @Query("SELECT * FROM passwords WHERE deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getAllPasswordsSnapshot(): List<PasswordEntity>

    @Query("SELECT * FROM passwords WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC, id ASC")
    fun observeTrashedPasswords(): Flow<List<PasswordEntity>>

    @Query("SELECT COUNT(*) FROM passwords WHERE deletedAt IS NOT NULL")
    fun getTrashedPasswordCount(): Flow<Int>

    @Query("SELECT name FROM passwords WHERE deletedAt IS NULL AND password = :password AND id != :excludeId ORDER BY updatedAt DESC")
    suspend fun findDuplicatePasswordNames(password: String, excludeId: String): List<String>

    @Query(PASSWORD_SEARCH_QUERY)
    fun getPagedPasswords(
        field: String?, query: String, prefix: String, contains: String,
        filterCategory: Boolean, categories: List<String>, matchedCategories: List<String>,
        sortOrder: String = "UPDATED_DESC"
    ): PagingSource<Int, PasswordEntity>

    @Query(PASSWORD_FILTER_COUNT_QUERY)
    fun countFilteredPasswords(
        field: String?, query: String, contains: String,
        filterCategory: Boolean, categories: List<String>, matchedCategories: List<String>
    ): Flow<Int>

    @Query("SELECT * FROM passwords WHERE id = :id AND deletedAt IS NULL")
    suspend fun getPasswordById(id: String): PasswordEntity?

    @Query("SELECT * FROM passwords WHERE deletedAt IS NULL AND TRIM(category) COLLATE NOCASE IN (:categories) ORDER BY isPinned DESC, updatedAt DESC LIMIT :limit")
    fun getPasswordsByCategory(categories: List<String>, limit: Int): Flow<List<PasswordEntity>>

    @Query(PASSWORD_SEARCH_QUERY + " LIMIT :limit")
    fun searchPasswords(
        field: String?, query: String, prefix: String, contains: String,
        filterCategory: Boolean, categories: List<String>, matchedCategories: List<String>,
        limit: Int, sortOrder: String = "UPDATED_DESC"
    ): Flow<List<PasswordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPassword(password: PasswordEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPasswords(passwords: List<PasswordEntity>)

    @Transaction
    suspend fun replaceAllPasswords(passwords: List<PasswordEntity>) {
        deleteAllPasswords()
        if (passwords.isNotEmpty()) {
            insertAllPasswords(passwords)
        }
    }
    
    @Update
    suspend fun updatePassword(password: PasswordEntity)

    @Query("UPDATE passwords SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :id AND deletedAt IS NULL")
    suspend fun setPinned(id: String, isPinned: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE passwords SET category = :category, updatedAt = :updatedAt WHERE id IN (:ids) AND deletedAt IS NULL")
    suspend fun updateCategoryForIdsChunk(ids: List<String>, category: String, updatedAt: Long)

    @Query("UPDATE passwords SET deletedAt = :deletedAt, isPinned = 0, updatedAt = :deletedAt WHERE id = :id AND deletedAt IS NULL")
    suspend fun moveToTrashById(id: String, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE passwords SET deletedAt = :deletedAt, isPinned = 0, updatedAt = :deletedAt WHERE id IN (:ids) AND deletedAt IS NULL")
    suspend fun moveToTrashByIdsChunk(ids: List<String>, deletedAt: Long)

    @Query("UPDATE passwords SET deletedAt = NULL, updatedAt = :restoredAt WHERE id = :id AND deletedAt IS NOT NULL")
    suspend fun restoreFromTrashById(id: String, restoredAt: Long = System.currentTimeMillis())

    @Query("UPDATE passwords SET deletedAt = NULL, updatedAt = :restoredAt WHERE id IN (:ids) AND deletedAt IS NOT NULL")
    suspend fun restoreFromTrashByIdsChunk(ids: List<String>, restoredAt: Long)

    @Query("SELECT id FROM passwords WHERE deletedAt IS NOT NULL AND deletedAt <= :cutoffMillis")
    suspend fun getExpiredTrashedIds(cutoffMillis: Long): List<String>

    @Query("SELECT id FROM passwords WHERE deletedAt IS NOT NULL")
    suspend fun getAllTrashedIds(): List<String>

    @Query("UPDATE passwords SET linkedAccountId = '' WHERE linkedAccountId IN (:ids)")
    suspend fun clearLinkedAccountReferencesForIdsChunk(ids: List<String>)

    @Query("DELETE FROM passwords WHERE id IN (:ids)")
    suspend fun deletePasswordsByIdsChunk(ids: List<String>)

    @Transaction
    suspend fun updateCategoryForIds(ids: List<String>, category: String, updatedAt: Long = System.currentTimeMillis()) {
        ids.distinct().chunked(500).forEach { chunk ->
            updateCategoryForIdsChunk(chunk, category, updatedAt)
        }
    }

    @Transaction
    suspend fun moveToTrashByIds(ids: List<String>, deletedAt: Long = System.currentTimeMillis()) {
        ids.distinct().chunked(500).forEach { chunk ->
            moveToTrashByIdsChunk(chunk, deletedAt)
        }
    }

    @Transaction
    suspend fun restoreFromTrashByIds(ids: List<String>, restoredAt: Long = System.currentTimeMillis()) {
        ids.distinct().chunked(500).forEach { chunk ->
            restoreFromTrashByIdsChunk(chunk, restoredAt)
        }
    }

    @Transaction
    suspend fun deletePasswordsAndClearLinks(ids: List<String>) {
        ids.distinct().chunked(500).forEach { chunk ->
            clearLinkedAccountReferencesForIdsChunk(chunk)
            deletePasswordsByIdsChunk(chunk)
        }
    }
    
    @Delete
    suspend fun deletePassword(password: PasswordEntity)
    
    @Query("DELETE FROM passwords WHERE id = :id")
    suspend fun deletePasswordById(id: String)

    @Query("UPDATE passwords SET linkedAccountId = '' WHERE linkedAccountId = :id")
    suspend fun clearLinkedAccountReferences(id: String)

    @Transaction
    suspend fun deletePasswordAndClearLinks(id: String) {
        clearLinkedAccountReferences(id)
        deletePasswordById(id)
    }

    @Transaction
    suspend fun purgeExpiredTrash(cutoffMillis: Long): Int {
        val expiredIds = getExpiredTrashedIds(cutoffMillis)
        if (expiredIds.isEmpty()) return 0
        deletePasswordsAndClearLinks(expiredIds)
        return expiredIds.size
    }

    @Transaction
    suspend fun emptyTrash(): Int {
        val trashedIds = getAllTrashedIds()
        if (trashedIds.isEmpty()) return 0
        deletePasswordsAndClearLinks(trashedIds)
        return trashedIds.size
    }
    
    @Query("DELETE FROM passwords")
    suspend fun deleteAllPasswords()
    
    @Query("SELECT COUNT(*) FROM passwords WHERE deletedAt IS NULL")
    fun getPasswordCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM passwords WHERE deletedAt IS NULL AND category = :category")
    fun getPasswordCountByCategory(category: String): Flow<Int>
}
