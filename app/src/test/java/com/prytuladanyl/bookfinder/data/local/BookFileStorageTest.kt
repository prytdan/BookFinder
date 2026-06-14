package com.prytuladanyl.bookfinder.data.local

import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.DownloadFormat
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class BookFileStorageTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun `download stores response body in app-local file`() = runTest {
        val client = OkHttpClient.Builder()
            .addInterceptor(fakeDownloadInterceptor("hello book"))
            .build()
        val storage = BookFileStorage(temporaryFolder.newFolder(), client, StandardTestDispatcher(testScheduler))

        val downloaded = storage.download(
            book = Book(
                id = 7,
                title = "A Test Book",
                authors = emptyList(),
                languages = listOf("en"),
                subjects = emptyList(),
                bookshelves = emptyList(),
                downloadCount = 0,
                formats = emptyMap(),
            ),
            format = DownloadFormat("text/plain", "https://example.com/book.txt"),
        )

        val file = storage.fileFor(downloaded.fileName)
        assertTrue(file.exists())
        assertEquals("hello book", file.readText())
        assertEquals(10L, downloaded.sizeBytes)
    }

    @Test
    fun `download throws http failure for unsuccessful response`() = runTest {
        val client = OkHttpClient.Builder()
            .addInterceptor(fakeDownloadInterceptor("not found", code = 404))
            .build()
        val storage = BookFileStorage(temporaryFolder.newFolder(), client, StandardTestDispatcher(testScheduler))

        var exception: BookDownloadException.Http? = null
        try {
            storage.download(
                book = sampleBook(),
                format = DownloadFormat("text/plain", "https://example.com/book.txt"),
            )
            fail("Expected HTTP download failure")
        } catch (caught: BookDownloadException.Http) {
            exception = caught
        }

        assertEquals(404, exception?.code)
    }

    private fun sampleBook() = Book(
        id = 7,
        title = "A Test Book",
        authors = emptyList(),
        languages = listOf("en"),
        subjects = emptyList(),
        bookshelves = emptyList(),
        downloadCount = 0,
        formats = emptyMap(),
    )

    private fun fakeDownloadInterceptor(body: String, code: Int = 200) = Interceptor { chain ->
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(body.toResponseBody("text/plain".toMediaType()))
            .build()
    }
}
