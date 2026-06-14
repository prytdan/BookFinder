package com.prytuladanyl.bookfinder.ui.details

import com.prytuladanyl.bookfinder.MainDispatcherRule
import com.prytuladanyl.bookfinder.core.result.AppResult
import com.prytuladanyl.bookfinder.data.repository.BookRepository
import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.LanguageFilter
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class BookDetailsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `showBook opens immediately then applies saved lookup asynchronously`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val book = sampleBook()
        val savedBook = sampleSavedBook(book)
        val repository = FakeDetailsRepository(savedBook = savedBook, isAvailable = true)
        val viewModel = BookDetailsViewModel(repository, dispatcher)

        viewModel.showBook(book)

        assertTrue(viewModel.uiState.value.isVisible)
        assertEquals(book, viewModel.uiState.value.book)
        assertNull(viewModel.uiState.value.savedBook)

        advanceUntilIdle()

        assertEquals(savedBook, viewModel.uiState.value.savedBook)
        assertTrue(viewModel.uiState.value.isLocalFileAvailable)
    }

    @Test
    fun `showBook does not expose stale missing saved metadata`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val book = sampleBook()
        val savedBook = sampleSavedBook(book)
        val repository = FakeDetailsRepository(savedBook = savedBook, isAvailable = false)
        val viewModel = BookDetailsViewModel(repository, dispatcher)

        viewModel.showBook(book)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.savedBook)
        assertFalse(viewModel.uiState.value.isLocalFileAvailable)
    }

    private fun sampleBook() = Book(
        id = 10,
        title = "Book",
        authors = emptyList(),
        languages = listOf("en"),
        subjects = emptyList(),
        bookshelves = emptyList(),
        downloadCount = 1,
        formats = mapOf("text/plain" to "https://example.com/book.txt"),
    )

    private fun sampleSavedBook(book: Book) = SavedBook(
        book = book,
        formatMimeType = "text/plain",
        sourceUrl = "https://example.com/book.txt",
        localFileName = "book.txt",
        fileSizeBytes = 12L,
        savedAtMillis = 1L,
    )
}

private class FakeDetailsRepository(
    private val savedBook: SavedBook?,
    private val isAvailable: Boolean,
) : BookRepository {
    override val recentSearches: Flow<List<String>> = MutableStateFlow(emptyList())
    override val savedBooks: Flow<List<SavedBook>> = MutableStateFlow(emptyList())

    override suspend fun searchBooks(query: String, language: LanguageFilter): AppResult<List<Book>> =
        AppResult.Success(emptyList())

    override suspend fun addRecentSearch(query: String) = Unit

    override suspend fun removeRecentSearch(query: String) = Unit

    override suspend fun saveForOffline(book: Book): AppResult<SavedBook> = error("Not used")

    override suspend fun findSavedBook(bookId: Int): SavedBook? = savedBook?.takeIf { it.book.id == bookId }

    override suspend fun isLocalFileAvailable(savedBook: SavedBook): Boolean = isAvailable

    override fun localFile(savedBook: SavedBook): File = File(savedBook.localFileName)
}
