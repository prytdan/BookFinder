package com.prytuladanyl.bookfinder.data.repository

import com.prytuladanyl.bookfinder.core.result.AppError
import com.prytuladanyl.bookfinder.core.result.AppResult
import com.prytuladanyl.bookfinder.data.local.BookFileStorage
import com.prytuladanyl.bookfinder.data.local.RecentSearchDataSource
import com.prytuladanyl.bookfinder.data.local.SavedBookStorage
import com.prytuladanyl.bookfinder.data.network.BookDto
import com.prytuladanyl.bookfinder.data.network.GutendexApi
import com.prytuladanyl.bookfinder.data.network.GutendexResponseDto
import com.prytuladanyl.bookfinder.data.network.NetworkModule
import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.LanguageFilter
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BookRepositoryImplTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun `save returns no format error when book has no supported download`() = runTest {
        val repository = repository(
            dispatcher = StandardTestDispatcher(testScheduler),
            client = okHttpClient(code = 200),
        )

        val result = repository.saveForOffline(sampleBook(formats = mapOf("image/jpeg" to "https://example.com/a.jpg")))

        assertEquals(AppResult.Failure(AppError.NoDownloadableFormat), result)
    }

    @Test
    fun `save maps download http failure to download error`() = runTest {
        val repository = repository(
            dispatcher = StandardTestDispatcher(testScheduler),
            client = okHttpClient(code = 503),
        )

        val result = repository.saveForOffline(sampleBook())

        assertEquals(AppResult.Failure(AppError.Download("HTTP 503")), result)
    }

    private fun repository(
        dispatcher: TestDispatcher,
        client: OkHttpClient,
    ) = BookRepositoryImpl(
        api = FakeGutendexApi(),
        recentSearchStore = FakeRecentSearchDataSource(),
        savedBookStorage = SavedBookStorage(temporaryFolder.newFolder(), NetworkModule.moshi()),
        bookFileStorage = BookFileStorage(temporaryFolder.newFolder(), client, dispatcher),
        ioDispatcher = dispatcher,
    )

    private fun sampleBook(
        formats: Map<String, String> = mapOf("text/plain" to "https://example.com/book.txt"),
    ) = Book(
        id = 1,
        title = "Book",
        authors = emptyList(),
        languages = listOf("en"),
        subjects = emptyList(),
        bookshelves = emptyList(),
        downloadCount = 0,
        formats = formats,
    )

    private fun okHttpClient(code: Int) = OkHttpClient.Builder()
        .addInterceptor(Interceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("Response")
                .body("body".toResponseBody("text/plain".toMediaType()))
                .build()
        })
        .build()
}

private class FakeRecentSearchDataSource : RecentSearchDataSource {
    override val recentSearches: Flow<List<String>> = MutableStateFlow(emptyList())

    override suspend fun add(query: String) = Unit

    override suspend fun remove(query: String) = Unit
}

private class FakeGutendexApi : GutendexApi {
    override suspend fun searchBooks(query: String, language: String?): GutendexResponseDto =
        GutendexResponseDto()

    override suspend fun getBook(id: Int): BookDto = error("Not used")
}
