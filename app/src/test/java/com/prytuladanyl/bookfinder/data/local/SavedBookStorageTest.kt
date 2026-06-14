package com.prytuladanyl.bookfinder.data.local

import com.prytuladanyl.bookfinder.data.network.NetworkModule
import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.Person
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SavedBookStorageTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun `upsert persists saved books and reloads from disk`() {
        val root = temporaryFolder.newFolder()
        val storage = SavedBookStorage(root, NetworkModule.moshi())
        val savedBook = SavedBook(
            book = sampleBook(),
            formatMimeType = "text/plain",
            sourceUrl = "https://example.com/book.txt",
            localFileName = "1-book.txt",
            fileSizeBytes = 42L,
            savedAtMillis = 100L,
        )
        root.resolve(savedBook.localFileName).writeText("saved")

        storage.upsert(savedBook)

        val reloaded = SavedBookStorage(root, NetworkModule.moshi())
        assertEquals(savedBook, reloaded.savedBooks.value.single())
    }

    @Test
    fun `stale metadata is filtered when local file is missing`() {
        val root = temporaryFolder.newFolder()
        val storage = SavedBookStorage(root, NetworkModule.moshi())
        val savedBook = SavedBook(
            book = sampleBook(),
            formatMimeType = "text/plain",
            sourceUrl = "https://example.com/book.txt",
            localFileName = "missing-book.txt",
            fileSizeBytes = 42L,
            savedAtMillis = 100L,
        )

        root.resolve(savedBook.localFileName).writeText("saved")
        storage.upsert(savedBook)
        root.resolve(savedBook.localFileName).delete()

        val reloaded = SavedBookStorage(root, NetworkModule.moshi())
        assertTrue(reloaded.savedBooks.value.isEmpty())
        assertEquals(null, reloaded.findAndRepair(savedBook.book.id))
        assertTrue(root.resolve("saved_books.json").readText().contains("[]"))
    }

    private fun sampleBook() = Book(
        id = 1,
        title = "Book",
        authors = listOf(Person("Author", 1900, 1970)),
        languages = listOf("en"),
        subjects = emptyList(),
        bookshelves = emptyList(),
        downloadCount = 10,
        formats = mapOf("text/plain" to "https://example.com/book.txt"),
    )
}
