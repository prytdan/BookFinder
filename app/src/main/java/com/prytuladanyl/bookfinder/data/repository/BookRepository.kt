package com.prytuladanyl.bookfinder.data.repository

import com.prytuladanyl.bookfinder.core.result.AppResult
import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.LanguageFilter
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import kotlinx.coroutines.flow.Flow
import java.io.File

interface BookRepository {
    val recentSearches: Flow<List<String>>
    val savedBooks: Flow<List<SavedBook>>

    suspend fun searchBooks(query: String, language: LanguageFilter): AppResult<List<Book>>
    suspend fun addRecentSearch(query: String)
    suspend fun removeRecentSearch(query: String)
    suspend fun saveForOffline(book: Book): AppResult<SavedBook>
    suspend fun findSavedBook(bookId: Int): SavedBook?
    suspend fun isLocalFileAvailable(savedBook: SavedBook): Boolean
    fun localFile(savedBook: SavedBook): File
}
