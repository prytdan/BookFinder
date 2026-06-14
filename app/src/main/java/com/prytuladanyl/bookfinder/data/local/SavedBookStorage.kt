package com.prytuladanyl.bookfinder.data.local

import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

class SavedBookStorage(
    private val rootDir: File,
    moshi: Moshi,
) {
    private val metadataFile = File(rootDir, "saved_books.json")
    private val listType = Types.newParameterizedType(List::class.java, SavedBookRecord::class.java)
    private val adapter = moshi.adapter<List<SavedBookRecord>>(listType)
    private val savedBooksState = MutableStateFlow(loadValidRecordsForInitialState().map { it.toDomain() })

    val savedBooks: StateFlow<List<SavedBook>> = savedBooksState

    @Synchronized
    fun upsert(savedBook: SavedBook) {
        rootDir.mkdirs()
        val updated = (loadValidRecordsAndRepairMetadata().filterNot { it.book.id == savedBook.book.id } + savedBook.toRecord())
            .sortedByDescending { it.savedAtMillis }
        metadataFile.writeText(adapter.toJson(updated))
        savedBooksState.value = updated.map { it.toDomain() }
    }

    @Synchronized
    fun findAndRepair(bookId: Int): SavedBook? =
        refreshAndRepair().firstOrNull { it.book.id == bookId }

    @Synchronized
    fun isAvailable(savedBook: SavedBook): Boolean = File(rootDir, savedBook.localFileName).isFile

    @Synchronized
    fun refreshAndRepair(): List<SavedBook> {
        val records = loadValidRecordsAndRepairMetadata()
        savedBooksState.value = records.map { it.toDomain() }
        return savedBooksState.value
    }

    private fun loadValidRecordsForInitialState(): List<SavedBookRecord> =
        loadRecords().filter { File(rootDir, it.localFileName).isFile }

    private fun loadValidRecordsAndRepairMetadata(): List<SavedBookRecord> {
        val records = loadRecords()
        val validRecords = records.filter { File(rootDir, it.localFileName).isFile }
        if (validRecords.size != records.size) {
            rootDir.mkdirs()
            metadataFile.writeText(adapter.toJson(validRecords))
        }
        return validRecords
    }

    private fun loadRecords(): List<SavedBookRecord> {
        if (!metadataFile.exists()) return emptyList()
        return runCatching {
            adapter.fromJson(metadataFile.readText()).orEmpty()
        }.getOrDefault(emptyList())
    }
}

data class SavedBookRecord(
    val book: Book,
    val formatMimeType: String,
    val sourceUrl: String,
    val localFileName: String,
    val fileSizeBytes: Long,
    val savedAtMillis: Long,
)

private fun SavedBookRecord.toDomain(): SavedBook = SavedBook(
    book = book,
    formatMimeType = formatMimeType,
    sourceUrl = sourceUrl,
    localFileName = localFileName,
    fileSizeBytes = fileSizeBytes,
    savedAtMillis = savedAtMillis,
)

private fun SavedBook.toRecord(): SavedBookRecord = SavedBookRecord(
    book = book,
    formatMimeType = formatMimeType,
    sourceUrl = sourceUrl,
    localFileName = localFileName,
    fileSizeBytes = fileSizeBytes,
    savedAtMillis = savedAtMillis,
)
