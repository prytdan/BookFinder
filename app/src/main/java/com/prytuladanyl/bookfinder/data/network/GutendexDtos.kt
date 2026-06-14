package com.prytuladanyl.bookfinder.data.network

import com.squareup.moshi.Json

data class GutendexResponseDto(
    val count: Int = 0,
    val next: String? = null,
    val previous: String? = null,
    val results: List<BookDto> = emptyList(),
)

data class BookDto(
    val id: Int,
    val title: String?,
    val authors: List<PersonDto> = emptyList(),
    val languages: List<String> = emptyList(),
    val subjects: List<String> = emptyList(),
    val bookshelves: List<String> = emptyList(),
    @Json(name = "download_count") val downloadCount: Int? = null,
    val formats: Map<String, String?> = emptyMap(),
)

data class PersonDto(
    val name: String?,
    @Json(name = "birth_year") val birthYear: Int? = null,
    @Json(name = "death_year") val deathYear: Int? = null,
)
