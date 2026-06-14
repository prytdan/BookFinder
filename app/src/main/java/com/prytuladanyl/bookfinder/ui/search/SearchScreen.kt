package com.prytuladanyl.bookfinder.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ElevatedFilterChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prytuladanyl.bookfinder.domain.model.Book
import com.prytuladanyl.bookfinder.domain.model.LanguageFilter
import com.prytuladanyl.bookfinder.domain.model.SavedBook
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onBookSelected: (Book) -> Unit,
    onSavedBookSelected: (SavedBook) -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val resultsListState = rememberLazyListState()
    val savedListState = rememberLazyListState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Header()
        }
        item {
            SearchPanel(
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onLanguageChange = viewModel::onLanguageChange,
                onSearch = { viewModel.search() },
            )
        }
        item {
            AnimatedVisibility(state.recentSearches.isNotEmpty()) {
                RecentSearches(
                    queries = state.recentSearches,
                    onQuerySelected = { query ->
                        selectedTab = 0
                        viewModel.onQueryChange(query)
                        viewModel.search(query)
                    },
                    onQueryRemove = viewModel::removeRecentSearch,
                )
            }
        }
        item {
            PremiumTabs(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
            )
        }
        item {
            Crossfade(targetState = selectedTab, label = "tab-content") { tab ->
                if (tab == 0) {
                    ResultsContent(
                        state = state,
                        listState = resultsListState,
                        onBookSelected = onBookSelected,
                        onRetry = viewModel::retryLastSearch,
                    )
                } else {
                    SavedBooksContent(
                        savedBooks = state.savedBooks,
                        listState = savedListState,
                        onSavedBookSelected = onSavedBookSelected,
                    )
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "BookFinder",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Classic books, saved beautifully.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SearchPanel(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onLanguageChange: (LanguageFilter) -> Unit,
    onSearch: () -> Unit,
) {
    val trimmedQuery = state.query.trim()
    val canSearch = trimmedQuery.length >= 2 && !state.isLoading

    Column(
        modifier = Modifier.animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PremiumSearchField(
            query = state.query,
            error = state.validationError ?: if (trimmedQuery.isNotEmpty() && trimmedQuery.length < 2) {
                "Enter at least 2 characters."
            } else {
                null
            },
            onQueryChange = onQueryChange,
            onClear = { onQueryChange("") },
        )
        LanguageChips(
            selected = state.selectedLanguage,
            onLanguageSelected = onLanguageChange,
        )
        SearchButton(
            enabled = canSearch,
            isLoading = state.isLoading,
            onClick = onSearch,
        )
    }
}

@Composable
private fun PremiumSearchField(
    query: String,
    error: String?,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .semantics { contentDescription = "Search books by title or author" },
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                    ),
                    modifier = Modifier.weight(1f),
                    decorationBox = { innerTextField ->
                        if (query.isBlank()) {
                            Text(
                                text = "Search title or author",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        innerTextField()
                    },
                )
                AnimatedVisibility(query.isNotBlank()) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            androidx.compose.animation.AnimatedVisibility(error != null) {
                Text(
                    text = error.orEmpty(),
                    modifier = Modifier.padding(start = 14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun LanguageChips(
    selected: LanguageFilter,
    onLanguageSelected: (LanguageFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LanguageFilter.entries.forEach { language ->
            FilterChip(
                selected = selected == language,
                onClick = { onLanguageSelected(language) },
                label = { Text(if (language == LanguageFilter.Any) "All" else language.label) },
                leadingIcon = if (selected == language) {
                    { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    null
                },
                shape = RoundedCornerShape(50),
            )
        }
    }
}

@Composable
private fun SearchButton(
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        Crossfade(targetState = isLoading, label = "search-button") { loading ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (loading) {
                    ShimmerDot()
                    Spacer(Modifier.width(10.dp))
                    Text("Searching")
                } else {
                    Text("Search", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun RecentSearches(
    queries: List<String>,
    onQuerySelected: (String) -> Unit,
    onQueryRemove: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Recent searches", style = MaterialTheme.typography.titleMedium)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            queries.forEach { query ->
                ElevatedFilterChip(
                    selected = false,
                    onClick = { onQuerySelected(query) },
                    label = { Text(query, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = {
                        IconButton(
                            onClick = { onQueryRemove(query) },
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove $query", modifier = Modifier.size(16.dp))
                        }
                    },
                    shape = RoundedCornerShape(50),
                )
            }
        }
    }
}

@Composable
private fun PremiumTabs(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.primary,
            divider = {},
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { onTabSelected(0) },
                text = { Text("Results") },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { onTabSelected(1) },
                text = { Text("Saved") },
            )
        }
    }
}

@Composable
private fun ResultsContent(
    state: SearchUiState,
    listState: LazyListState,
    onBookSelected: (Book) -> Unit,
    onRetry: () -> Unit,
) {
    Crossfade(
        targetState = when {
            state.isLoading -> "loading"
            state.errorMessage != null -> "error"
            state.hasSearched && state.results.isEmpty() -> "empty-results"
            !state.hasSearched && state.recentSearches.isEmpty() -> "discover"
            else -> "results"
        },
        label = "results-state",
    ) { target ->
        when (target) {
            "loading" -> LoadingSkeleton(message = state.loadingMessage)
            "error" -> ErrorState(message = state.errorMessage.orEmpty(), onRetry = onRetry)
            "empty-results" -> EmptyState(
                title = "No books found",
                message = "Try a different spelling or broaden the language filter.",
            )
            "discover" -> EmptyState(
                title = "Discover thousands of classic books",
                message = "Try searching for Tolstoy, Frankenstein, or Moby Dick.",
            )
            else -> BookList(
                books = state.results,
                listState = listState,
                onBookSelected = onBookSelected,
            )
        }
    }
}

@Composable
private fun BookList(
    books: List<Book>,
    listState: LazyListState,
    onBookSelected: (Book) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.height(520.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(books, key = { _, book -> book.id }) { index, book ->
            BookResultCard(
                book = book,
                animationDelayMillis = index * 40,
                onClick = { onBookSelected(book) },
            )
        }
    }
}

@Composable
private fun SavedBooksContent(
    savedBooks: List<SavedBook>,
    listState: LazyListState,
    onSavedBookSelected: (SavedBook) -> Unit,
) {
    if (savedBooks.isEmpty()) {
        EmptyState(
            title = "Your offline shelf is empty",
            message = "Saved books will appear here with file size and offline status.",
            icon = Icons.Rounded.Download,
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.height(520.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(savedBooks, key = { _, savedBook -> savedBook.book.id }) { index, savedBook ->
            SavedBookCard(
                savedBook = savedBook,
                animationDelayMillis = index * 40,
                onClick = { onSavedBookSelected(savedBook) },
            )
        }
    }
}

@Composable
private fun BookResultCard(
    book: Book,
    animationDelayMillis: Int,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.985f else 1f, label = "card-press")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .animateContentSize(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BookAvatar(book.title)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = book.authors.joinToString { it.name }.ifBlank { "Unknown author" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Badge(book.languages.joinToString().ifBlank { "Unknown" })
                    Text(
                        text = "${NumberFormat.getIntegerInstance().format(book.downloadCount)} downloads",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SavedBookCard(
    savedBook: SavedBook,
    animationDelayMillis: Int,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val savedDate = remember(savedBook.savedAtMillis) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(savedBook.savedAtMillis))
    }

    BookResultCard(
        book = savedBook.book,
        animationDelayMillis = animationDelayMillis,
        onClick = onClick,
    )
    Text(
        text = "Available offline - ${android.text.format.Formatter.formatShortFileSize(context, savedBook.fileSizeBytes)} - $savedDate",
        modifier = Modifier.padding(start = 18.dp, top = 2.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun BookAvatar(title: String) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.secondary),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title.firstOrNull()?.uppercase().orEmpty(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun Badge(text: String) {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondary) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun LoadingSkeleton(message: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = message ?: "Searching Gutendex...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        repeat(4) {
            ShimmerCard()
        }
    }
}

@Composable
private fun ShimmerCard() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer-x",
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.surfaceVariant,
        ),
        start = Offset(x - 500f, 0f),
        end = Offset(x, 0f),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(brush),
    )
}

@Composable
private fun ShimmerDot() {
    val transition = rememberInfiniteTransition(label = "dot")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "dot-alpha",
    )
    Box(
        modifier = Modifier
            .size(10.dp)
            .graphicsLayer { this.alpha = alpha }
            .background(MaterialTheme.colorScheme.onPrimary, CircleShape),
    )
}

@Composable
private fun EmptyState(
    title: String,
    message: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.Book,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.secondary) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier
                    .padding(18.dp)
                    .size(34.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            Icons.Rounded.CloudOff,
            contentDescription = null,
            modifier = Modifier.size(38.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(18.dp),
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Try again")
        }
    }
}
