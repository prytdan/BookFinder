package com.prytuladanyl.bookfinder.ui.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.Person
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import java.text.NumberFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookDetailsSheet(
    state: BookDetailsUiState,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onOpenFile: (SavedBook) -> Unit,
    formatFileSize: (Long) -> String,
) {
    val book = state.book ?: return
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        SheetHandle()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = book.authors.joinToString { it.name }.ifBlank { "Unknown author" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close details")
            }
        }

        HeroMetadata(book)

        OfflineAction(
            state = state,
            onSave = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSave()
            },
            onOpenFile = onOpenFile,
            formatFileSize = formatFileSize,
        )

        DetailSection(
            title = "Authors",
            icon = Icons.Rounded.Person,
            values = book.authors.map { it.displayName() }.ifEmpty { listOf("Unknown author") },
        )
        DetailSection(
            title = "Languages",
            icon = Icons.Rounded.Language,
            values = book.languages.ifEmpty { listOf("Unknown") },
        )
        DetailSection(
            title = "Subjects",
            icon = Icons.Rounded.LibraryBooks,
            values = book.subjects.ifEmpty { listOf("No subjects listed") },
            maxValues = 10,
        )
        DetailSection(
            title = "Bookshelves",
            icon = Icons.Rounded.LibraryBooks,
            values = book.bookshelves.ifEmpty { listOf("No bookshelves listed") },
            maxValues = 10,
        )
        DetailSection(
            title = "Available formats",
            icon = Icons.Rounded.FileOpen,
            values = book.formats.keys.map { it.toFormatLabel() }.distinct().sorted(),
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SheetHandle() {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 5.dp)
                .background(MaterialTheme.colorScheme.outline, RoundedCornerShape(50)),
        )
    }
}

@Composable
private fun HeroMetadata(book: Book) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MetadataCard(
            label = "Downloads",
            value = NumberFormat.getIntegerInstance().format(book.downloadCount),
            modifier = Modifier.weight(1f),
        )
        MetadataCard(
            label = "Languages",
            value = book.languages.joinToString().ifBlank { "Unknown" },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MetadataCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun OfflineAction(
    state: BookDetailsUiState,
    onSave: () -> Unit,
    onOpenFile: (SavedBook) -> Unit,
    formatFileSize: (Long) -> String,
) {
    val savedBook = state.savedBook.takeIf { state.isLocalFileAvailable }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Crossfade(targetState = savedBook != null, label = "offline-state") { available ->
                if (available && savedBook != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Available Offline", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Size: ${formatFileSize(savedBook.fileSizeBytes)}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        Button(
                            onClick = { onOpenFile(savedBook) },
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Book")
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onSave,
                            enabled = !state.isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (state.isSaving) "Downloading..." else "Save for Offline")
                        }
                        AnimatedVisibility(state.isSaving) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    "Downloading book file...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            state.saveError?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    values: List<String>,
    maxValues: Int = Int.MAX_VALUE,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            values.take(maxValues).forEach { value ->
                FormatChip(value)
            }
            if (values.size > maxValues) {
                FormatChip("+${values.size - maxValues} more")
            }
        }
    }
}

@Composable
private fun FormatChip(value: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = value,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Person.displayName(): String {
    val years = listOfNotNull(birthYear, deathYear).joinToString("-")
    return if (years.isBlank()) name else "$name ($years)"
}

private fun String.toFormatLabel(): String = when {
    startsWith("text/plain") -> "Plain Text"
    this == "application/epub+zip" -> "EPUB"
    this == "application/pdf" -> "PDF"
    contains("html") -> "HTML"
    contains("jpeg") -> "Cover"
    contains("rdf") -> "RDF"
    else -> substringAfter('/').uppercase()
}
