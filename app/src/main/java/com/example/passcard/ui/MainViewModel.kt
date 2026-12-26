package com.example.passcard.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.passcard.data.AppDatabase
import com.example.passcard.data.PasswordRepository
import com.example.passcard.data.PasswordHealthSnapshot
import com.example.passcard.data.PasswordSearch
import com.example.passcard.data.PasswordSortOrder
import com.example.passcard.data.RankedPasswordItem
import com.example.passcard.data.SearchMatch
import com.example.passcard.ui.screens.PasswordItem
import com.example.passcard.ui.screens.MainNavigationState
import com.example.passcard.ui.screens.CloudOperationState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    val navigationState = MainNavigationState()
    val cloudOperationState = CloudOperationState(viewModelScope)
    private val repositoryState = MutableStateFlow<PasswordRepository?>(null)

    private var initializationJob: Job? = null
    private val repositoryFailure = MutableStateFlow<Throwable?>(null)
    private val _dataReadError = MutableStateFlow<String?>(null)

    private val _startupError = MutableStateFlow<String?>(null)
    val startupError: StateFlow<String?> = _startupError.asStateFlow()

    private val homeSearchQuery = MutableStateFlow(PasswordSearch())
    private val allPasswordsSearchQuery = MutableStateFlow(PasswordSearch())
    private val homeCategory = MutableStateFlow<String?>(null)
    private val allPasswordsCategory = MutableStateFlow<String?>(null)
    private val allPasswordsSortOrder = MutableStateFlow(PasswordSortOrder.UPDATED_DESC)

    private val debouncedHomeSearchQuery = homeSearchQuery
        .debounce { query -> if (query.keyword.isEmpty()) 0L else 250L }
        .distinctUntilChanged()

    private val debouncedAllPasswordsSearchQuery = allPasswordsSearchQuery
        .debounce { query -> if (query.keyword.isEmpty()) 0L else 250L }
        .distinctUntilChanged()

    val homeReadState: StateFlow<HomeReadState> = combine(
        debouncedHomeSearchQuery, homeCategory, repositoryState.filterNotNull()
    ) { query, category, repository -> Triple(query, category, repository) }
        .flatMapLatest { (query, category, repository) ->
            repository.getHomeRankedPasswords(query, category).readStates().map { readState ->
                val ranked = readState.data
                val itemsState = DataReadState(
                    data = ranked?.map { it.item },
                    isLoading = readState.isLoading,
                    errorMessage = readState.errorMessage
                )
                val matchMap = ranked?.mapNotNull { entry ->
                    entry.match?.let { entry.item.id to it }
                }?.toMap().orEmpty()
                HomeReadState(query, category, itemsState, matchMap)
            }
        }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeReadState())

    val passwords: StateFlow<List<PasswordItem>> = combine(homeReadState, homeSearchQuery, homeCategory) { state, query, category ->
        state.passwordsFor(query, category)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val homeMatchHints: StateFlow<Map<String, SearchMatch>> = combine(homeReadState, homeSearchQuery, homeCategory) { state, query, category ->
        state.matchesFor(query, category)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val isHomeLoading: StateFlow<Boolean> = combine(homeReadState, homeSearchQuery, homeCategory, repositoryState) { state, query, category, repository ->
        repository == null || state.isLoadingFor(query, category)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val homeErrorMessage: StateFlow<String?> = combine(homeReadState, homeSearchQuery, homeCategory, _dataReadError, repositoryState) { state, query, category, error, repository ->
        if (repository == null) null else state.errorFor(query, category) ?: error
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val passwordCount: StateFlow<Int> = observeRepository("Password count failed", 0) { it.passwordCount }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val trashedPasswords: StateFlow<List<PasswordItem>> = observeRepository("Trashed passwords failed", emptyList<PasswordItem>()) { it.trashedPasswords }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashedPasswordCount: StateFlow<Int> = observeRepository("Trashed count failed", 0) { it.trashedPasswordCount }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val allPasswordsRankedSearch: StateFlow<AllRankedSearchState> = combine(
        debouncedAllPasswordsSearchQuery,
        allPasswordsCategory,
        allPasswordsSortOrder,
        repositoryState.filterNotNull()
    ) { query, category, sortOrder, repository -> AllQueryParams(query, category, sortOrder, repository) }
        .flatMapLatest { params ->
            if (params.query.keyword.isEmpty()) {
                kotlinx.coroutines.flow.flowOf(
                    AllRankedSearchState(params.query, params.category, params.sortOrder, null)
                )
            } else {
                params.repository.searchAllRankedPasswords(params.query, params.category, params.sortOrder)
                    .map { ranked ->
                        AllRankedSearchState(params.query, params.category, params.sortOrder, ranked)
                    }
                    .catch { error ->
                        _dataReadError.value = buildErrorMessage("Searching passwords failed", error)
                        emit(AllRankedSearchState(params.query, params.category, params.sortOrder, emptyList()))
                    }
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AllRankedSearchState())

    val pagedPasswords: Flow<PagingData<PasswordItem>> = combine(
        debouncedAllPasswordsSearchQuery,
        allPasswordsCategory,
        allPasswordsSortOrder,
        repositoryState.filterNotNull()
    ) { query, category, sortOrder, repository -> AllQueryParams(query, category, sortOrder, repository) }
        .flatMapLatest { params ->
            if (params.query.keyword.isNotEmpty()) {
                allPasswordsRankedSearch
                    .map { state ->
                        if (state.query == params.query &&
                            state.category == params.category &&
                            state.sortOrder == params.sortOrder &&
                            state.results != null
                        ) {
                            PagingData.from(state.results.map { it.item })
                        } else {
                            null
                        }
                    }
                    .filterNotNull()
            } else {
                params.repository.getPagedPasswords(params.query, params.category, params.sortOrder).catch { error ->
                    _dataReadError.value = buildErrorMessage("Paging passwords failed", error)
                    emit(PagingData.empty())
                }
            }
        }
        .flowOn(Dispatchers.Default)
        .cachedIn(viewModelScope)

    val allPasswordsFilteredCount: StateFlow<Int?> = combine(
        debouncedAllPasswordsSearchQuery,
        allPasswordsCategory,
        repositoryState.filterNotNull()
    ) { query, category, repository -> Triple(query, category, repository) }
        .flatMapLatest { (query, category, repository) ->
            if (query.keyword.isNotEmpty()) {
                allPasswordsRankedSearch.map { state ->
                    if (state.query == query && state.category == category) state.results?.size else null
                }
            } else {
                repository.countFilteredPasswords(query, category)
                    .map<Int, Int?> { it }
                    .catch { emit(null) }
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val allPasswordsMatchHints: StateFlow<Map<String, SearchMatch>> = combine(
        allPasswordsRankedSearch,
        allPasswordsSearchQuery,
        allPasswordsCategory
    ) { state, query, category ->
        if (query.keyword.isNotEmpty() && state.query == query && state.category == category && state.results != null) {
            state.results.mapNotNull { entry -> entry.match?.let { entry.item.id to it } }.toMap()
        } else {
            emptyMap()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val categories: StateFlow<List<String>> = observeRepository("Categories failed", emptyList<String>()) { it.categories }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allPasswords: StateFlow<List<PasswordItem>> = observeRepository("All passwords failed", emptyList<PasswordItem>()) { it.allPasswords }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Projects only link-relevant fields so editing an unrelated secret or note skips recomposition. */
    val linkedAccountsFlow: Flow<List<PasswordItem>> = allPasswords
        .map { items ->
            items.map { item ->
                item.copy(password = "", note = "", customFields = emptyList(), passwordHistory = emptyList())
            }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val healthState: StateFlow<DataReadState<PasswordHealthSnapshot>> = combine(repositoryState, repositoryFailure) { repository, error -> repository to error }
        .flatMapLatest { (repository, error) ->
            if (repository != null) repository.healthSnapshot.readStates()
            else kotlinx.coroutines.flow.flowOf(DataReadState<PasswordHealthSnapshot>(isLoading = error == null, errorMessage = error?.message))
        }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DataReadState())

    private fun <T> observeRepository(scope: String, fallback: T, read: (PasswordRepository) -> Flow<T>): Flow<T> =
        repositoryState.filterNotNull().flatMapLatest { repository ->
            read(repository).catch { error ->
                _dataReadError.value = buildErrorMessage(scope, error)
                emit(fallback)
            }
        }.flowOn(Dispatchers.Default)

    init {
        loadData()
    }

    private fun loadData() {
        if (initializationJob?.isActive == true) return
        _startupError.value = null
        _dataReadError.value = null
        repositoryFailure.value = null
        repositoryState.value = null
        initializationJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val repository = PasswordRepository(
                    AppDatabase.getInstance(getApplication()).passwordDao()
                )
                runCatching { repository.purgeExpiredTrash() }
                repositoryState.value = repository
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                repositoryFailure.value = error
                _startupError.value = buildErrorMessage("Database startup failed", error)
            }
        }

    }

    fun retryLoading() = loadData()

    fun setAllPasswordsSearchQuery(query: PasswordSearch) {
        allPasswordsSearchQuery.value = query.normalized()
    }

    fun setHomeSearchQuery(query: PasswordSearch) {
        homeSearchQuery.value = query.normalized()
    }

    fun setHomeCategory(category: String?) {
        homeCategory.value = category
    }

    fun setAllPasswordsCategory(category: String?) {
        allPasswordsCategory.value = category
    }

    fun setAllPasswordsSortOrder(order: PasswordSortOrder) {
        allPasswordsSortOrder.value = order
    }

    suspend fun setPasswordPinned(id: String, isPinned: Boolean) {
        check(!cloudOperationState.isRestoring)
        withContext(Dispatchers.IO) {
            awaitRepository().setPinned(id, isPinned)
        }
    }

    suspend fun batchUpdateCategory(ids: List<String>, category: String) {
        if (ids.isEmpty()) return
        check(!cloudOperationState.isRestoring)
        withContext(Dispatchers.IO) {
            awaitRepository().updateCategoryForIds(ids, category)
        }
    }

    suspend fun batchDeletePasswords(ids: List<String>) {
        if (ids.isEmpty()) return
        check(!cloudOperationState.isRestoring)
        withContext(Dispatchers.IO) {
            awaitRepository().deletePasswordsByIds(ids)
        }
    }

    suspend fun addPassword(item: PasswordItem) {
        check(!cloudOperationState.isRestoring)
        withContext(Dispatchers.IO) {
            awaitRepository().insertPassword(item)
        }
    }

    fun updatePassword(item: PasswordItem) {
        viewModelScope.launch(Dispatchers.IO) {
            if (cloudOperationState.isRestoring) return@launch
            awaitRepository().updatePassword(item)
        }
    }

    suspend fun importPasswords(items: List<PasswordItem>) {
        if (items.isEmpty()) return
        check(!cloudOperationState.isRestoring)
        withContext(Dispatchers.IO) {
            awaitRepository().insertAllPasswords(items)
        }
    }

    suspend fun replaceAllPasswords(items: List<PasswordItem>) {
        withContext(Dispatchers.IO) {
            awaitRepository().replaceAllPasswords(items)
        }
    }

    suspend fun deletePasswordById(id: String) {
        check(!cloudOperationState.isRestoring)
        withContext(Dispatchers.IO) {
            awaitRepository().deletePasswordById(id)
        }
    }

    suspend fun restorePasswordById(id: String) {
        check(!cloudOperationState.isRestoring)
        withContext(Dispatchers.IO) {
            awaitRepository().restorePasswordById(id)
        }
    }

    suspend fun restorePasswordsByIds(ids: List<String>) {
        if (ids.isEmpty()) return
        check(!cloudOperationState.isRestoring)
        withContext(Dispatchers.IO) {
            awaitRepository().restorePasswordsByIds(ids)
        }
    }

    suspend fun permanentlyDeletePasswordById(id: String) {
        check(!cloudOperationState.isRestoring)
        withContext(Dispatchers.IO) {
            awaitRepository().permanentlyDeletePasswordById(id)
        }
    }

    suspend fun emptyTrash(): Int {
        check(!cloudOperationState.isRestoring)
        return withContext(Dispatchers.IO) {
            awaitRepository().emptyTrash()
        }
    }

    suspend fun purgeExpiredTrash() {
        if (cloudOperationState.isRestoring) return
        withContext(Dispatchers.IO) {
            runCatching { awaitRepository().purgeExpiredTrash() }
        }
    }

    suspend fun findDuplicatePasswordNames(password: String, excludeId: String): List<String> {
        if (password.isEmpty()) return emptyList()
        return withContext(Dispatchers.IO) {
            runCatching { awaitRepository().findDuplicatePasswordNames(password, excludeId) }
                .getOrDefault(emptyList())
        }
    }

    suspend fun getAllPasswordsSnapshot(): List<PasswordItem> {
        return awaitRepository().getAllPasswordItemsSnapshot()
    }

    suspend fun getPasswordById(id: String): PasswordItem? {
        return withContext(Dispatchers.IO) {
            awaitRepository().getPasswordById(id)
        }
    }

    override fun onCleared() {
        navigationState.clear()
        repositoryState.value = null
        _startupError.value = null
        super.onCleared()
    }

    private suspend fun awaitRepository(): PasswordRepository {
        return awaitInitializedValue(repositoryState, repositoryFailure)
    }

    private fun buildErrorMessage(scope: String, error: Throwable): String {
        return "$scope: ${error.message ?: error::class.java.simpleName}"
    }

    private data class AllQueryParams(
        val query: PasswordSearch,
        val category: String?,
        val sortOrder: PasswordSortOrder,
        val repository: PasswordRepository
    )

    private data class AllRankedSearchState(
        val query: PasswordSearch = PasswordSearch(),
        val category: String? = null,
        val sortOrder: PasswordSortOrder = PasswordSortOrder.UPDATED_DESC,
        val results: List<RankedPasswordItem>? = null
    )
}
