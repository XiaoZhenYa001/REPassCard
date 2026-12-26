package com.example.passcard.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.example.passcard.ui.screens.PasswordItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.map

class PasswordRepository(
    private val passwordDao: PasswordDao,
    private val searchRanker: PasswordSearchRanker = PasswordSearchRanker()
) {
    companion object {
        const val PASSWORD_PAGE_SIZE = 40
        private const val HOME_RECENT_LIMIT = 5
        private const val HOME_FILTERED_LIMIT = 20
    }
    
    private val recentPasswords: Flow<List<PasswordItem>> = passwordDao.getRecentPasswords(HOME_RECENT_LIMIT).map { entities ->
        entities.map { it.toPasswordItem() }
    }

    val allPasswords: Flow<List<PasswordItem>> = passwordDao.observeAllPasswords().map { entities ->
        entities.map { it.toPasswordItem() }
    }

    val trashedPasswords: Flow<List<PasswordItem>> by lazy {
        passwordDao.observeTrashedPasswords().map { entities ->
            entities.map { it.toPasswordItem() }
        }
    }

    val trashedPasswordCount: Flow<Int> by lazy {
        passwordDao.getTrashedPasswordCount()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val healthSnapshot: Flow<PasswordHealthSnapshot> = passwordDao.observeAllPasswords().mapLatest { entities ->
        withContext(Dispatchers.Default) {
            PasswordHealthAnalyzer.analyze(entities.map { it.toPasswordItem() })
        }
    }

    val weakPasswords: Flow<List<PasswordItem>> = healthSnapshot.map { it.weakPasswords }
    val reusedPasswordGroups: Flow<List<ReusedPasswordGroup>> = healthSnapshot.map { it.reusedPasswordGroups }

    val passwordCount: Flow<Int> = passwordDao.getPasswordCount()

    val categories: Flow<List<String>> = passwordDao.getCategories().map(PasswordCategories::availableKeys)

    fun getHomePasswords(query: PasswordSearch, category: String?): Flow<List<PasswordItem>> = when {
        query.keyword.isNotEmpty() -> searchHomeRankedPasswords(query, category).map { ranked ->
            ranked.map { it.item }
        }
        category != null -> getPasswordsByCategory(category)
        else -> recentPasswords
    }

    fun getHomeRankedPasswords(query: PasswordSearch, category: String?): Flow<List<RankedPasswordItem>> = when {
        query.keyword.isNotEmpty() -> searchHomeRankedPasswords(query, category)
        category != null -> getPasswordsByCategory(category).map { items ->
            items.map { RankedPasswordItem(item = it, score = 0, match = null) }
        }
        else -> recentPasswords.map { items ->
            items.map { RankedPasswordItem(item = it, score = 0, match = null) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun searchHomeRankedPasswords(query: PasswordSearch, category: String?): Flow<List<RankedPasswordItem>> =
        allPasswords.mapLatest { items ->
            withContext(Dispatchers.Default) {
                searchRanker.search(
                    items = items,
                    query = query,
                    category = category,
                    sortOrder = PasswordSortOrder.UPDATED_DESC,
                    limit = HOME_FILTERED_LIMIT
                )
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun searchAllRankedPasswords(
        query: PasswordSearch,
        category: String? = null,
        sortOrder: PasswordSortOrder = PasswordSortOrder.UPDATED_DESC
    ): Flow<List<RankedPasswordItem>> = allPasswords.mapLatest { items ->
        withContext(Dispatchers.Default) {
            searchRanker.search(
                items = items,
                query = query,
                category = category,
                sortOrder = sortOrder
            )
        }
    }

    val securityStats: Flow<PasswordSecurityStats> = healthSnapshot.map { it.stats }

    fun getPagedPasswords(
        query: PasswordSearch,
        category: String? = null,
        sortOrder: PasswordSortOrder = PasswordSortOrder.UPDATED_DESC
    ): Flow<PagingData<PasswordItem>> {
        if (query.keyword.isNotEmpty()) {
            return searchAllRankedPasswords(query, category, sortOrder).map { ranked ->
                PagingData.from(ranked.map { it.item })
            }
        }
        val categories = PasswordCategories.aliases(category)
        val matches = query.matchedCategories()
        return Pager(
            config = PagingConfig(
                pageSize = PASSWORD_PAGE_SIZE,
                prefetchDistance = 8,
                initialLoadSize = PASSWORD_PAGE_SIZE,
                enablePlaceholders = false
            ),
            pagingSourceFactory = {
                passwordDao.getPagedPasswords(
                    field = query.field?.column,
                    query = query.keyword,
                    prefix = query.prefix,
                    contains = query.contains,
                    filterCategory = category != null,
                    categories = categories,
                    matchedCategories = matches,
                    sortOrder = sortOrder.key
                )
            }
        ).flow.map { pagingData ->
            pagingData.map { it.toPasswordItem() }
        }
    }

    fun countFilteredPasswords(query: PasswordSearch, category: String? = null): Flow<Int> {
        if (query.keyword.isNotEmpty()) {
            return searchAllRankedPasswords(query, category).map { it.size }
        }
        return passwordDao.countFilteredPasswords(
            field = query.field?.column,
            query = query.keyword,
            contains = query.contains,
            filterCategory = category != null,
            categories = PasswordCategories.aliases(category),
            matchedCategories = query.matchedCategories()
        )
    }
    
    fun getPasswordsByCategory(category: String): Flow<List<PasswordItem>> {
        return passwordDao.getPasswordsByCategory(PasswordCategories.aliases(category), HOME_FILTERED_LIMIT).map { entities ->
            entities.map { it.toPasswordItem() }
        }
    }

    private fun PasswordSearch.matchedCategories(): List<String> =
        if (keyword.isEmpty()) listOf("") else PasswordCategories.searchAliases(keyword)

    suspend fun getPasswordById(id: String): PasswordItem? {
        return passwordDao.getPasswordById(id)?.toPasswordItem()
    }

    suspend fun getAllPasswordItemsSnapshot(): List<PasswordItem> {
        return passwordDao.getAllPasswordsSnapshot().map { it.toPasswordItem() }
    }
    
    suspend fun insertPassword(item: PasswordItem) {
        passwordDao.insertPassword(item.toPasswordEntity())
    }
    
    suspend fun insertAllPasswords(items: List<PasswordItem>) {
        passwordDao.insertAllPasswords(items.map { it.toPasswordEntity() })
    }

    suspend fun replaceAllPasswords(items: List<PasswordItem>) {
        passwordDao.replaceAllPasswords(items.map { it.toPasswordEntity() })
    }
    
    suspend fun updatePassword(item: PasswordItem) {
        passwordDao.updatePassword(item.toPasswordEntity())
    }

    suspend fun setPinned(id: String, isPinned: Boolean, updatedAt: Long = System.currentTimeMillis()) {
        passwordDao.setPinned(id = id, isPinned = isPinned, updatedAt = updatedAt)
    }

    suspend fun updateCategoryForIds(ids: List<String>, category: String) {
        if (ids.isEmpty()) return
        passwordDao.updateCategoryForIds(ids, PasswordCategories.key(category))
    }

    suspend fun findDuplicatePasswordNames(password: String, excludeId: String): List<String> {
        if (password.isEmpty()) return emptyList()
        return passwordDao.findDuplicatePasswordNames(password, excludeId)
    }

    suspend fun deletePasswordsByIds(ids: List<String>) {
        if (ids.isEmpty()) return
        passwordDao.moveToTrashByIds(ids)
    }
    
    suspend fun deletePassword(item: PasswordItem) {
        passwordDao.moveToTrashById(item.id)
    }
    
    suspend fun deletePasswordById(id: String) {
        passwordDao.moveToTrashById(id)
    }

    suspend fun restorePasswordById(id: String) {
        passwordDao.restoreFromTrashById(id)
    }

    suspend fun restorePasswordsByIds(ids: List<String>) {
        if (ids.isEmpty()) return
        passwordDao.restoreFromTrashByIds(ids)
    }

    suspend fun permanentlyDeletePasswordById(id: String) {
        passwordDao.deletePasswordAndClearLinks(id)
    }

    suspend fun emptyTrash(): Int = passwordDao.emptyTrash()

    suspend fun purgeExpiredTrash(nowMillis: Long = System.currentTimeMillis()): Int {
        return passwordDao.purgeExpiredTrash(TrashPolicy.expirationCutoffMillis(nowMillis))
    }
    
    suspend fun deleteAllPasswords() {
        passwordDao.deleteAllPasswords()
    }
}

data class ReusedPasswordGroup(
    val items: List<PasswordItem>
) {
    val label: String = items.firstOrNull()?.password.orEmpty()
    val count: Int = items.size
}
