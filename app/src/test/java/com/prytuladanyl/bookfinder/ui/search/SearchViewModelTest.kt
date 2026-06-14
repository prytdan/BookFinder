package com.prytuladanyl.bookfinder.ui.search

import com.prytuladanyl.bookfinder.MainDispatcherRule
import com.prytuladanyl.bookfinder.core.network.ConnectivityMonitor
import com.prytuladanyl.bookfinder.core.result.AppResult
import com.prytuladanyl.bookfinder.data.repository.BookRepository
import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.LanguageFilter
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `search validates trimmed minimum query before hitting repository`() = runTest {
        val repository = FakeBookRepository()
        val viewModel = SearchViewModel(
            repository = repository,
            connectivityMonitor = FakeConnectivityMonitor(),
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
        )

        viewModel.onQueryChange(" a ")
        viewModel.search()

        assertEquals("Enter at least 2 characters.", viewModel.uiState.value.validationError)
        assertEquals(0, repository.searchCalls)
    }

    @Test
    fun `successful search trims query stores recent and exposes results`() = runTest {
        val repository = FakeBookRepository()
        repository.searchResult = AppResult.Success(listOf(sampleBook()))
        val viewModel = SearchViewModel(
            repository = repository,
            connectivityMonitor = FakeConnectivityMonitor(),
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
        )

        viewModel.onQueryChange("  tolstoy  ")
        viewModel.search()

        assertEquals("tolstoy", repository.lastQuery)
        assertEquals("tolstoy", repository.addedRecent.single())
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf(sampleBook()), viewModel.uiState.value.results)
    }

    @Test
    fun `search passes selected language to repository`() = runTest {
        val repository = FakeBookRepository()
        val viewModel = SearchViewModel(
            repository = repository,
            connectivityMonitor = FakeConnectivityMonitor(),
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
        )

        viewModel.onLanguageChange(LanguageFilter.French)
        viewModel.onQueryChange("frankenstein")
        viewModel.search()

        assertEquals(LanguageFilter.French, repository.lastLanguage)
    }

    @Test
    fun `slower old search cannot overwrite newer search`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeBookRepository()
        val viewModel = SearchViewModel(
            repository = repository,
            connectivityMonitor = FakeConnectivityMonitor(),
            ioDispatcher = dispatcher,
        )
        val oldBook = sampleBook(id = 1, title = "Old")
        val newBook = sampleBook(id = 2, title = "New")

        repository.searchHandler = { query, _ ->
            if (query == "old") {
                kotlinx.coroutines.delay(1_000)
                AppResult.Success(listOf(oldBook))
            } else {
                AppResult.Success(listOf(newBook))
            }
        }

        viewModel.onQueryChange("old")
        viewModel.search()
        advanceTimeBy(100)
        viewModel.onQueryChange("new")
        viewModel.search()
        advanceUntilIdle()

        assertEquals(listOf(newBook), viewModel.uiState.value.results)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `offline search after successful result shows friendly connection error without repository call`() = runTest {
        val repository = FakeBookRepository()
        val connectivityMonitor = FakeConnectivityMonitor(online = true)
        val viewModel = SearchViewModel(
            repository = repository,
            connectivityMonitor = connectivityMonitor,
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
        )
        repository.searchResult = AppResult.Success(listOf(sampleBook()))

        viewModel.onQueryChange("tolstoy")
        viewModel.search()

        assertEquals(1, repository.searchCalls)
        assertEquals(listOf(sampleBook()), viewModel.uiState.value.results)

        connectivityMonitor.online = false
        viewModel.onQueryChange("moby")
        viewModel.search()

        assertEquals(1, repository.searchCalls)
        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.results.isEmpty())
        assertEquals(
            "Could not connect to the book catalogue. Check your internet connection and try again.",
            viewModel.uiState.value.errorMessage,
        )
    }

    private fun sampleBook(id: Int = 1, title: String = "War and Peace") = Book(
        id = id,
        title = title,
        authors = emptyList(),
        languages = listOf("en"),
        subjects = emptyList(),
        bookshelves = emptyList(),
        downloadCount = 1,
        formats = emptyMap(),
    )
}

private class FakeConnectivityMonitor(
    var online: Boolean = true,
) : ConnectivityMonitor {
    override fun isOnline(): Boolean = online
}

private class FakeBookRepository : BookRepository {
    override val recentSearches: Flow<List<String>> = MutableStateFlow(emptyList())
    override val savedBooks: Flow<List<SavedBook>> = MutableStateFlow(emptyList())
    var searchCalls = 0
    var lastQuery: String? = null
    var lastLanguage: LanguageFilter? = null
    val addedRecent = mutableListOf<String>()
    var searchResult: AppResult<List<Book>> = AppResult.Success(emptyList())
    var searchHandler: (suspend (String, LanguageFilter) -> AppResult<List<Book>>)? = null

    override suspend fun searchBooks(query: String, language: LanguageFilter): AppResult<List<Book>> {
        searchCalls++
        lastQuery = query
        lastLanguage = language
        return searchHandler?.invoke(query, language) ?: searchResult
    }

    override suspend fun addRecentSearch(query: String) {
        addedRecent += query
    }

    override suspend fun removeRecentSearch(query: String) = Unit

    override suspend fun saveForOffline(book: Book): AppResult<SavedBook> {
        error("Not used")
    }

    override suspend fun findSavedBook(bookId: Int): SavedBook? = null

    override suspend fun isLocalFileAvailable(savedBook: SavedBook): Boolean = true

    override fun localFile(savedBook: SavedBook): File = File(savedBook.localFileName)
}
