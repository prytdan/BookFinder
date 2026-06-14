package com.prytuladanyl.bookfinder.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BookFormatPickerTest {
    @Test
    fun `prefers utf8 plain text over other formats`() {
        val book = sampleBook(
            mapOf(
                "application/epub+zip" to "https://example.com/book.epub",
                "text/plain; charset=utf-8" to "https://example.com/book.txt",
            ),
        )

        assertEquals(
            DownloadFormat("text/plain; charset=utf-8", "https://example.com/book.txt"),
            book.bestDownloadFormat(),
        )
    }

    @Test
    fun `returns null when no supported downloadable format exists`() {
        val book = sampleBook(mapOf("image/jpeg" to "https://example.com/cover.jpg"))

        assertNull(book.bestDownloadFormat())
    }

    private fun sampleBook(formats: Map<String, String>) = Book(
        id = 1,
        title = "Book",
        authors = emptyList(),
        languages = listOf("en"),
        subjects = emptyList(),
        bookshelves = emptyList(),
        downloadCount = 0,
        formats = formats,
    )
}
