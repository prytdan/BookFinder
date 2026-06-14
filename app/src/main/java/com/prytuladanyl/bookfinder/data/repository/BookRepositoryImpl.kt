package com.prytuladanyl.bookfinder.data.repository

import android.util.Log
import com.prytuladanyl.bookfinder.core.result.AppError
import com.prytuladanyl.bookfinder.core.result.AppResult
import com.prytuladanyl.bookfinder.data.local.BookFileStorage
import com.prytuladanyl.bookfinder.data.local.BookDownloadException
import com.prytuladanyl.bookfinder.data.local.RecentSearchDataSource
import com.prytuladanyl.bookfinder.data.local.SavedBookStorage
import com.prytuladanyl.bookfinder.data.network.GutendexApi
import com.prytuladanyl.bookfinder.data.network.toDomain
import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.LanguageFilter
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import com.prytuladanyl.bookfinder.domain.model.bestDownloadFormat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException

class BookRepositoryImpl(
    private val api: GutendexApi,
    private val recentSearchStore: RecentSearchDataSource,
    private val savedBookStorage: SavedBookStorage,
    private val bookFileStorage: BookFileStorage,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BookRepository {
    override val recentSearches: Flow<List<String>> = recentSearchStore.recentSearches
    override val savedBooks: Flow<List<SavedBook>> = savedBookStorage.savedBooks

    override suspend fun searchBooks(query: String, language: LanguageFilter): AppResult<List<Book>> =
        runCatching {
            api.searchBooks(query = query.trim(), language = language.apiCode)
                .results
                .map { it.toDomain() }
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = {
                logError("Search failed", it)
                AppResult.Failure(it.toAppError())
            },
        )

    override suspend fun addRecentSearch(query: String) {
        recentSearchStore.add(query)
    }

    override suspend fun removeRecentSearch(query: String) {
        recentSearchStore.remove(query)
    }

    override suspend fun saveForOffline(book: Book): AppResult<SavedBook> {
        val existing = findSavedBook(book.id)
        if (existing != null) return AppResult.Success(existing)

        val format = book.bestDownloadFormat()
            ?: return AppResult.Failure(AppError.NoDownloadableFormat)

        return runCatching {
            withContext(ioDispatcher) {
                val downloaded = bookFileStorage.download(book, format)
                SavedBook(
                    book = book,
                    formatMimeType = format.mimeType,
                    sourceUrl = format.url,
                    localFileName = downloaded.fileName,
                    fileSizeBytes = downloaded.sizeBytes,
                    savedAtMillis = System.currentTimeMillis(),
                ).also { savedBookStorage.upsert(it) }
            }
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = {
                logError("Save for offline failed", it)
                AppResult.Failure(it.toSaveError())
            },
        )
    }

    override suspend fun findSavedBook(bookId: Int): SavedBook? = withContext(ioDispatcher) {
        savedBookStorage.findAndRepair(bookId)
    }

    override suspend fun isLocalFileAvailable(savedBook: SavedBook): Boolean = withContext(ioDispatcher) {
        savedBookStorage.isAvailable(savedBook)
    }

    override fun localFile(savedBook: SavedBook): File = bookFileStorage.fileFor(savedBook.localFileName)
}

private fun logError(message: String, throwable: Throwable) {
    runCatching { Log.e("BookRepository", message, throwable) }
}

private fun Throwable.toAppError(): AppError = when (this) {
    is HttpException -> if (code() == 404) AppError.NotFound else AppError.Network("HTTP ${code()}")
    is SocketTimeoutException -> AppError.ServerTimeout
    is IOException -> AppError.Network(message)
    else -> AppError.Unknown(message.orEmpty())
}

internal fun Throwable.toSaveError(): AppError = when (this) {
    is BookDownloadException.Http -> AppError.Download("HTTP $code")
    is BookDownloadException.Timeout -> AppError.ServerTimeout
    is BookDownloadException.Network -> AppError.Download(message)
    is BookDownloadException.Disk -> AppError.Disk(message)
    is SocketTimeoutException -> AppError.ServerTimeout
    is IOException -> AppError.Download(message)
    else -> AppError.Unknown(message.orEmpty())
}
