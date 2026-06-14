package com.prytuladanyl.bookfinder.data.network

import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.Person

fun BookDto.toDomain(): Book = Book(
    id = id,
    title = title.orEmpty(),
    authors = authors.map { it.toDomain() }.filter { it.name.isNotBlank() },
    languages = languages,
    subjects = subjects,
    bookshelves = bookshelves,
    downloadCount = downloadCount ?: 0,
    formats = formats.mapNotNull { (key, value) ->
        value?.takeIf { it.isNotBlank() }?.let { key to it }
    }.toMap(),
)

fun PersonDto.toDomain(): Person = Person(
    name = name.orEmpty(),
    birthYear = birthYear,
    deathYear = deathYear,
)
