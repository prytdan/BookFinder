package com.prytuladanyl.bookfinder.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.prytuladanyl.bookfinder.ui.details.BookDetailsSheet
import com.prytuladanyl.bookfinder.ui.details.BookDetailsViewModel
import com.prytuladanyl.bookfinder.ui.search.SearchScreen
import com.prytuladanyl.bookfinder.ui.search.SearchViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookFinderApp(
    searchViewModel: SearchViewModel,
    detailsViewModel: BookDetailsViewModel,
) {
    val detailsState by detailsViewModel.uiState.collectAsState()
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.material3.MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SearchScreen(
                viewModel = searchViewModel,
                onBookSelected = detailsViewModel::showBook,
                onSavedBookSelected = detailsViewModel::showSavedBook,
            )
        }

        if (detailsState.isVisible && detailsState.book != null) {
            ModalBottomSheet(
                onDismissRequest = detailsViewModel::close,
                sheetState = sheetState,
                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            ) {
                BookDetailsSheet(
                    state = detailsState,
                    onClose = detailsViewModel::close,
                    onSave = detailsViewModel::saveForOffline,
                    onOpenFile = { savedBook ->
                        coroutineScope.launch {
                            val file = detailsViewModel.localFile(savedBook)
                            if (!detailsViewModel.isLocalFileAvailable(savedBook)) {
                                Toast.makeText(
                                    context,
                                    "The saved file is missing. Save it again to open it offline.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            } else {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file,
                                )
                                val intent = Intent(Intent.ACTION_VIEW)
                                    .setDataAndType(uri, savedBook.formatMimeType)
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

                                try {
                                    context.startActivity(Intent.createChooser(intent, "Open saved book"))
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(
                                        context,
                                        "No app found to open this file. The book is still saved offline.",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            }
                        }
                    },
                    formatFileSize = { bytes ->
                        android.text.format.Formatter.formatShortFileSize(context, bytes)
                    },
                )
            }
        }
    }
}
