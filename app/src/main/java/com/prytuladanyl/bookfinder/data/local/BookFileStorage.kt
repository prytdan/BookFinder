package com.prytuladanyl.bookfinder.data.local

import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.DownloadFormat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException

class BookFileStorage(
    private val rootDir: File,
    private val client: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    fun fileFor(savedFileName: String): File = File(rootDir, savedFileName)

    suspend fun download(book: Book, format: DownloadFormat): DownloadedFile = withContext(ioDispatcher) {
        downloadBlocking(book, format)
    }

    private fun downloadBlocking(book: Book, format: DownloadFormat): DownloadedFile {
        try {
            if (!rootDir.exists() && !rootDir.mkdirs()) {
                throw IOException("Could not create storage directory.")
            }
        } catch (exception: IOException) {
            throw BookDownloadException.Disk("Could not create storage directory.", exception)
        } catch (exception: SecurityException) {
            throw BookDownloadException.Disk("Storage permission denied.", exception)
        }

        val request = Request.Builder().url(format.url).build()
        val response = try {
            client.newCall(request).execute()
        } catch (exception: SocketTimeoutException) {
            throw BookDownloadException.Timeout(exception)
        } catch (exception: IOException) {
            throw BookDownloadException.Network(exception.message, exception)
        }

        response.use {
            if (!response.isSuccessful) {
                throw BookDownloadException.Http(response.code)
            }

            val body = response.body ?: throw BookDownloadException.Network("Empty response body.")
            val fileName = "${book.id}-${book.title.toSafeFilePart()}${format.extension()}"
            val outputFile = File(rootDir, fileName)

            try {
                body.byteStream().use { input ->
                    outputFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            } catch (exception: IOException) {
                outputFile.delete()
                throw BookDownloadException.Disk(exception.message, exception)
            } catch (exception: SecurityException) {
                outputFile.delete()
                throw BookDownloadException.Disk("Storage permission denied.", exception)
            }

            return DownloadedFile(
                fileName = outputFile.name,
                sizeBytes = outputFile.length(),
            )
        }
    }
}

sealed class BookDownloadException(message: String, cause: Throwable? = null) : IOException(message, cause) {
    class Http(val code: Int) : BookDownloadException("Download failed with HTTP $code.")
    class Network(message: String?, cause: Throwable? = null) : BookDownloadException(message ?: "Network error.", cause)
    class Timeout(cause: Throwable) : BookDownloadException("Download timed out.", cause)
    class Disk(message: String?, cause: Throwable? = null) : BookDownloadException(message ?: "Disk write failed.", cause)
}

data class DownloadedFile(
    val fileName: String,
    val sizeBytes: Long,
)

private fun String.toSafeFilePart(): String = lowercase()
    .replace(Regex("[^a-z0-9]+"), "-")
    .trim('-')
    .take(48)
    .ifBlank { "book" }

private fun DownloadFormat.extension(): String = when {
    mimeType == "application/epub+zip" -> ".epub"
    url.substringBefore('?').endsWith(".epub") -> ".epub"
    else -> ".txt"
}
