package com.prytuladanyl.bookfinder.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prytuladanyl.bookfinder.core.network.ConnectivityMonitor
import com.prytuladanyl.bookfinder.core.result.AppError
import com.prytuladanyl.bookfinder.core.result.AppResult
import com.prytuladanyl.bookfinder.core.result.toUserMessage
import com.prytuladanyl.bookfinder.data.repository.BookRepository
import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.LanguageFilter
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SearchViewModel(
    private val repository: BookRepository,
    private val connectivityMonitor: ConnectivityMonitor,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()
    private var loadingMessageJob: Job? = null
    private var searchJob: Job? = null
    private var searchRequestId = 0

    init {
        viewModelScope.launch {
            repository.recentSearches.collect { recent ->
                _uiState.update { it.copy(recentSearches = recent) }
            }
        }
        viewModelScope.launch {
            repository.savedBooks.collect { saved ->
                _uiState.update { it.copy(savedBooks = saved) }
            }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update {
            it.copy(
                query = query,
                validationError = null,
                errorMessage = null,
            )
        }
    }

    fun onLanguageChange(language: LanguageFilter) {
        _uiState.update { it.copy(selectedLanguage = language, errorMessage = null) }
    }

    fun search(queryOverride: String? = null) {
        val trimmedQuery = (queryOverride ?: uiState.value.query).trim()
        val selectedLanguage = uiState.value.selectedLanguage
        val validationError = validateQuery(trimmedQuery)
        if (validationError != null) {
            _uiState.update {
                it.copy(
                    query = trimmedQuery,
                    validationError = validationError,
                    errorMessage = null,
                )
            }
            return
        }

        if (!connectivityMonitor.isOnline()) {
            searchJob?.cancel()
            loadingMessageJob?.cancel()
            _uiState.update {
                it.copy(
                    query = trimmedQuery,
                    isLoading = false,
                    hasSearched = true,
                    lastSubmittedQuery = trimmedQuery,
                    loadingMessage = null,
                    validationError = null,
                    results = emptyList(),
                    errorMessage = AppError.Network().toUserMessage(),
                )
            }
            return
        }

        searchJob?.cancel()
        loadingMessageJob?.cancel()
        val requestId = ++searchRequestId
        _uiState.update {
            it.copy(
                query = trimmedQuery,
                isLoading = true,
                hasSearched = true,
                lastSubmittedQuery = trimmedQuery,
                loadingMessage = "Searching Gutendex...",
                validationError = null,
                errorMessage = null,
                results = emptyList(),
            )
        }

        loadingMessageJob = viewModelScope.launch {
            delay(5_000L)
            _uiState.update {
                if (it.isLoading && requestId == searchRequestId) {
                    it.copy(loadingMessage = "Please be patient, search may take some time.")
                } else {
                    it
                }
            }
            delay(25_000L)
            _uiState.update {
                if (it.isLoading && requestId == searchRequestId) {
                    it.copy(loadingMessage = "Still searching. Some book searches can take about a minute.")
                } else {
                    it
                }
            }
        }

        searchJob = viewModelScope.launch(ioDispatcher) {
            repository.addRecentSearch(trimmedQuery)
            when (val result = repository.searchBooks(trimmedQuery, selectedLanguage)) {
                is AppResult.Success -> _uiState.update {
                    if (requestId != searchRequestId) return@update it
                    it.copy(
                        isLoading = false,
                        loadingMessage = null,
                        results = result.value,
                    )
                }

                is AppResult.Failure -> _uiState.update {
                    if (requestId != searchRequestId) return@update it
                    it.copy(
                        isLoading = false,
                        loadingMessage = null,
                        results = emptyList(),
                        errorMessage = result.error.toUserMessage(),
                    )
                }
            }
        }
    }

    fun retryLastSearch() {
        search(uiState.value.lastSubmittedQuery.ifBlank { uiState.value.query })
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch {
            repository.removeRecentSearch(query)
        }
    }

    private fun validateQuery(query: String): String? = when {
        query.isBlank() -> "Enter a search query."
        query.length < 2 -> "Enter at least 2 characters."
        else -> null
    }
}

data class SearchUiState(
    val query: String = "",
    val selectedLanguage: LanguageFilter = LanguageFilter.Any,
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val lastSubmittedQuery: String = "",
    val loadingMessage: String? = null,
    val results: List<Book> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val savedBooks: List<SavedBook> = emptyList(),
    val validationError: String? = null,
    val errorMessage: String? = null,
)
