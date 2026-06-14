package com.prytuladanyl.bookfinder.domain.model

private val PreferredFormats = listOf(
    "text/plain; charset=utf-8",
    "text/plain",
    "application/epub+zip",
)

fun Book.bestDownloadFormat(): DownloadFormat? {
    val entries = formats
        .filterValues { it.startsWith("http://") || it.startsWith("https://") }

    for (preferred in PreferredFormats) {
        entries[preferred]?.let { return DownloadFormat(preferred, it) }
    }

    return entries.entries
        .firstOrNull { (mimeType, _) ->
            mimeType.startsWith("text/plain") || mimeType == "application/epub+zip"
        }
        ?.let { DownloadFormat(it.key, it.value) }
}
