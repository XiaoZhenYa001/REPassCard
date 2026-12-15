package com.example.passcard.data

import androidx.room.*
import androidx.paging.PagingSource
import kotlinx.coroutines.flow.Flow

private const val PASSWORD_SEARCH_QUERY = """
    SELECT * FROM passwords
    WHERE (:filterCategory = 0 OR TRIM(category) COLLATE NOCASE IN (:categories))
        AND (:query = ''
            OR ((:field IS NULL OR :field = 'name') AND name LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'username') AND username LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'phone') AND phone LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'email') AND email LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'password') AND password LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'category') AND
                (category LIKE :contains ESCAPE '\' OR TRIM(category) COLLATE NOCASE IN (:matchedCategories)))
            OR ((:field IS NULL OR :field = 'note') AND note LIKE :contains ESCAPE '\')
            OR ((:field IS NULL OR :field = 'website') AND website LIKE :contains ESCAPE '\'))
    ORDER BY
        CASE
            WHEN :query = '' THEN 0
            WHEN (:field IS NULL OR :field = 'name') AND name = :query COLLATE NOCASE THEN 0
            WHEN (:field IS NULL OR :field = 'name') AND name LIKE :prefix ESCAPE '\' THEN 1
            WHEN (:field IS NULL OR :field = 'name') AND name LIKE :contains ESCAPE '\' THEN 2
            WHEN (:field IS NULL OR :field = 'username') AND username = :query COLLATE NOCASE THEN 10
            WHEN (:field IS NULL OR :field = 'username') AND username LIKE :prefix ESCAPE '\' THEN 11
            WHEN (:field IS NULL OR :field = 'username') AND username LIKE :contains ESCAPE '\' THEN 12
            WHEN (:field IS NULL OR :field = 'phone') AND phone = :query THEN 20
            WHEN (:field IS NULL OR :field = 'phone') AND phone LIKE :prefix ESCAPE '\' THEN 21
            WHEN (:field IS NULL OR :field = 'phone') AND phone LIKE :contains ESCAPE '\' THEN 22
            WHEN (:field IS NULL OR :field = 'email') AND email = :query COLLATE NOCASE THEN 30
            WHEN (:field IS NULL OR :field = 'email') AND email LIKE :prefix ESCAPE '\' THEN 31
            WHEN (:field IS NULL OR :field = 'email') AND email LIKE :contains ESCAPE '\' THEN 32
            WHEN (:field IS NULL OR :field = 'password') AND password = :query THEN 40
            WHEN (:field IS NULL OR :field = 'password') AND password LIKE :prefix ESCAPE '\' THEN 41
            WHEN (:field IS NULL OR :field = 'password') AND password LIKE :contains ESCAPE '\' THEN 42
            WHEN (:field IS NULL OR :field = 'category') AND category = :query COLLATE NOCASE THEN 50
            WHEN (:field IS NULL OR :field = 'category') AND category LIKE :prefix ESCAPE '\' THEN 51
            WHEN (:field IS NULL OR :field = 'category') AND
                (category LIKE :contains ESCAPE '\' OR TRIM(category) COLLATE NOCASE IN (:matchedCategories)) THEN 52
            WHEN (:field IS NULL OR :field = 'note') AND note = :query COLLATE NOCASE THEN 60
            WHEN (:field IS NULL OR :field = 'note') AND note LIKE :prefix ESCAPE '\' THEN 61
            WHEN (:field IS NULL OR :field = 'note') AND note LIKE :contains ESCAPE '\' THEN 62
            WHEN (:field IS NULL OR :field = 'website') AND website = :query COLLATE NOCASE THEN 70
            WHEN (:field IS NULL OR :field = 'website') AND website LIKE :prefix ESCAPE '\' THEN 71
            WHEN (:field IS NULL OR :field = 'website') AND website LIKE :contains ESCAPE '\' THEN 72
            ELSE 99
        END,
        updatedAt DESC
"""

@Dao
interface PasswordDao {
    @Query("SELECT * FROM passwords ORDER BY updatedAt DESC LIMIT :limit")
    fun getRecentPasswords(limit: Int): Flow<List<PasswordEntity>>

    @Query("SELECT DISTINCT category FROM passwords ORDER BY category COLLATE NOCASE")
    fun getCategories(): Flow<List<String>>

    @Query("SELECT * FROM passwords ORDER BY updatedAt DESC")
    fun observeAllPasswords(): Flow<List<PasswordEntity>>

    @Query("SELECT * FROM passwords ORDER BY updatedAt DESC")
    suspend fun getAllPasswordsSnapshot(): List<PasswordEntity>

    @Query(PASSWORD_SEARCH_QUERY)
    fun getPagedPasswords(
        field: String?, query: String, prefix: String, contains: String,
        filterCategory: Boolean, categories: List<String>, matchedCategories: List<String>
    ): PagingSource<Int, PasswordEntity>

    @Query("SELECT * FROM passwords WHERE id = :id")
    suspend fun getPasswordById(id: String): PasswordEntity?

    @Query("SELECT * FROM passwords WHERE TRIM(category) COLLATE NOCASE IN (:categories) ORDER BY updatedAt DESC LIMIT :limit")
    fun getPasswordsByCategory(categories: List<String>, limit: Int): Flow<List<PasswordEntity>>

    @Query(PASSWORD_SEARCH_QUERY + " LIMIT :limit")
    fun searchPasswords(
        field: String?, query: String, prefix: String, contains: String,
        filterCategory: Boolean, categories: List<String>, matchedCategories: List<String>, limit: Int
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
    
    @Query("DELETE FROM passwords")
    suspend fun deleteAllPasswords()
    
    @Query("SELECT COUNT(*) FROM passwords")
    fun getPasswordCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM passwords WHERE length(password) < 10 OR password NOT GLOB '*[0-9]*' OR password NOT GLOB '*[A-Z]*' OR password NOT GLOB '*[a-z]*'")
    fun getWeakPasswordCount(): Flow<Int>

    @Query("SELECT * FROM passwords WHERE length(password) < 10 OR password NOT GLOB '*[0-9]*' OR password NOT GLOB '*[A-Z]*' OR password NOT GLOB '*[a-z]*' ORDER BY updatedAt DESC")
    fun getWeakPasswords(): Flow<List<PasswordEntity>>

    @Query("SELECT COUNT(*) FROM passwords WHERE password != '' AND password IN (SELECT password FROM passwords WHERE password != '' GROUP BY password HAVING COUNT(*) > 1)")
    fun getReusedPasswordCount(): Flow<Int>

    @Query("SELECT * FROM passwords WHERE password != '' AND password IN (SELECT password FROM passwords WHERE password != '' GROUP BY password HAVING COUNT(*) > 1) ORDER BY password ASC, updatedAt DESC")
    fun getReusedPasswords(): Flow<List<PasswordEntity>>

    @Query("SELECT COUNT(*) FROM passwords WHERE category = :category")
    fun getPasswordCountByCategory(category: String): Flow<Int>
}
