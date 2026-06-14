package com.prytuladanyl.bookfinder.data.network

import org.junit.Assert.assertEquals
import org.junit.Test

class BookMapperTest {
    @Test
    fun `maps gutendex dto to domain model with safe defaults`() {
        val dto = BookDto(
            id = 84,
            title = "Frankenstein",
            authors = listOf(PersonDto(name = "Mary Wollstonecraft Shelley", birthYear = 1797, deathYear = 1851)),
            languages = listOf("en"),
            subjects = listOf("Gothic fiction"),
            bookshelves = listOf("Gothic Fiction"),
            downloadCount = 123,
            formats = mapOf(
                "text/plain; charset=utf-8" to "https://example.com/frankenstein.txt",
                "image/jpeg" to null,
            ),
        )

        val book = dto.toDomain()

        assertEquals(84, book.id)
        assertEquals("Frankenstein", book.title)
        assertEquals("Mary Wollstonecraft Shelley", book.authors.single().name)
        assertEquals(1797, book.authors.single().birthYear)
        assertEquals(listOf("en"), book.languages)
        assertEquals(listOf("Gothic fiction"), book.subjects)
        assertEquals(listOf("Gothic Fiction"), book.bookshelves)
        assertEquals(123, book.downloadCount)
        assertEquals(mapOf("text/plain; charset=utf-8" to "https://example.com/frankenstein.txt"), book.formats)
    }
}
