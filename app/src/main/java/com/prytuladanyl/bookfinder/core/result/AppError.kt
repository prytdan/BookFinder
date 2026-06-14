package com.prytuladanyl.bookfinder.core.result

sealed interface AppError {
    data class Network(val detail: String? = null) : AppError
    data object ServerTimeout : AppError
    data class Download(val detail: String? = null) : AppError
    data object NotFound : AppError
    data class Disk(val detail: String? = null) : AppError
    data object NoDownloadableFormat : AppError
    data class Validation(val message: String) : AppError
    data class Unknown(val message: String) : AppError
}

fun AppError.toUserMessage(): String = when (this) {
    is AppError.Disk -> listOfNotNull(
        "Could not write the book to local storage.",
        detail?.takeIf { it.isNotBlank() },
    ).joinToString(" ")
    is AppError.Download -> listOfNotNull(
        "Could not download the book file.",
        detail?.takeIf { it.isNotBlank() && !it.isConnectivityDetail() },
    ).joinToString(" ")
    is AppError.Network -> "Could not connect to the book catalogue. Check your internet connection and try again."
    AppError.NoDownloadableFormat -> "No supported downloadable text or EPUB format is available."
    AppError.ServerTimeout -> "The server did not respond in time. It may be busy; please try again."
    AppError.NotFound -> "The requested book was not found."
    is AppError.Unknown -> message.ifBlank { "Something went wrong." }
    is AppError.Validation -> message
}

private fun String.isConnectivityDetail(): Boolean {
    val normalized = lowercase()
    return normalized.contains("unable to resolve host") ||
        normalized.contains("failed to connect") ||
        normalized.contains("no address associated") ||
        normalized.contains("network is unreachable")
}
