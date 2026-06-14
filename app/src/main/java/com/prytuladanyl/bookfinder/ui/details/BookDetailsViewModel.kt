package com.prytuladanyl.bookfinder.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prytuladanyl.bookfinder.core.result.AppResult
import com.prytuladanyl.bookfinder.core.result.toUserMessage
import com.prytuladanyl.bookfinder.data.repository.BookRepository
import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class BookDetailsViewModel(
    private val repository: BookRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(BookDetailsUiState())
    val uiState: StateFlow<BookDetailsUiState> = _uiState.asStateFlow()

    fun showBook(book: Book) {
        _uiState.value = BookDetailsUiState(
            isVisible = true,
            book = book,
        )
        viewModelScope.launch(ioDispatcher) {
            val savedBook = repository.findSavedBook(book.id)
            val isAvailable = savedBook?.let { repository.isLocalFileAvailable(it) } == true
            _uiState.update {
                if (it.book?.id == book.id && it.isVisible) {
                    it.copy(
                        savedBook = savedBook.takeIf { isAvailable },
                        isLocalFileAvailable = isAvailable,
                    )
                } else {
                    it
                }
            }
        }
    }

    fun showSavedBook(savedBook: SavedBook) {
        _uiState.value = BookDetailsUiState(
            isVisible = true,
            book = savedBook.book,
            savedBook = savedBook,
            isLocalFileAvailable = true,
        )
        viewModelScope.launch(ioDispatcher) {
            val isAvailable = repository.isLocalFileAvailable(savedBook)
            _uiState.update {
                if (it.book?.id == savedBook.book.id && it.isVisible) {
                    it.copy(
                        savedBook = savedBook.takeIf { isAvailable },
                        isLocalFileAvailable = isAvailable,
                        saveError = if (isAvailable) null else "The saved file is missing. Save it again to make it available offline.",
                    )
                } else {
                    it
                }
            }
        }
    }

    fun close() {
        _uiState.value = BookDetailsUiState()
    }

    fun saveForOffline() {
        val book = uiState.value.book ?: return
        _uiState.update { it.copy(isSaving = true, saveError = null) }

        viewModelScope.launch(ioDispatcher) {
            when (val result = repository.saveForOffline(book)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isSaving = false,
                        savedBook = result.value,
                        isLocalFileAvailable = true,
                    )
                }

                is AppResult.Failure -> _uiState.update {
                    it.copy(isSaving = false, saveError = result.error.toUserMessage())
                }
            }
        }
    }

    fun localFile(savedBook: SavedBook): File = repository.localFile(savedBook)

    suspend fun isLocalFileAvailable(savedBook: SavedBook): Boolean = repository.isLocalFileAvailable(savedBook)
}

data class BookDetailsUiState(
    val isVisible: Boolean = false,
    val book: Book? = null,
    val savedBook: SavedBook? = null,
    val isLocalFileAvailable: Boolean = false,
    val isSaving: Boolean = false,
    val saveError: String? = null,
)
