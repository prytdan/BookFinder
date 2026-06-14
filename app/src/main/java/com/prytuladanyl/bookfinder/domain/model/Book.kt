package com.prytuladanyl.bookfinder.domain.model

data class Book(
    val id: Int,
    val title: String,
    val authors: List<Person>,
    val languages: List<String>,
    val subjects: List<String>,
    val bookshelves: List<String>,
    val downloadCount: Int,
    val formats: Map<String, String>,
)

data class Person(
    val name: String,
    val birthYear: Int?,
    val deathYear: Int?,
)

data class DownloadFormat(
    val mimeType: String,
    val url: String,
)

data class SavedBook(
    val book: Book,
    val formatMimeType: String,
    val sourceUrl: String,
    val localFileName: String,
    val fileSizeBytes: Long,
    val savedAtMillis: Long,
)

enum class LanguageFilter(val label: String, val apiCode: String?) {
    Any("Any", null),
    English("English", "en"),
    French("French", "fr"),
    German("German", "de"),
    Spanish("Spanish", "es"),
    Italian("Italian", "it"),
    Russian("Russian", "ru"),
}
