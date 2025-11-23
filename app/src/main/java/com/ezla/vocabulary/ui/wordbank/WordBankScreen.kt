package com.ezla.vocabulary.ui.wordbank

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ezla.vocabulary.R
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.repository.WordBankEntry
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.Locale

@Composable
fun WordBankRoute(
    onBack: () -> Unit,
    viewModel: WordBankViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    WordBankScreen(
        state = state,
        onBack = onBack,
        onLoadMore = { viewModel.loadNextPage() },
        onRetry = viewModel::retry,
        onReschedule = viewModel::reschedule
    )
}

@Composable
fun WordBankScreen(
    state: WordBankUiState,
    onBack: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onReschedule: (WordBankEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var selectedEntry by remember { mutableStateOf<WordBankEntry?>(null) }
    BackHandler(onBack = onBack)

    LaunchedEffect(
        listState,
        state.entries.size,
        state.isAppending,
        state.endReached,
        state.isInitialLoading
    ) {
        if (state.endReached || state.isInitialLoading) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .distinctUntilChanged()
            .map { lastVisible ->
                val total = state.entries.size
                lastVisible >= total - 5
            }
            .distinctUntilChanged()
            .collect { shouldLoad ->
                if (shouldLoad && !state.isAppending && !state.endReached) {
                    onLoadMore()
                }
            }
    }

    selectedEntry?.let { entry ->
        WordInfoDialog(
            entry = entry,
            onDismiss = { selectedEntry = null }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = stringResource(id = R.string.word_bank_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 12.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        when {
            state.isInitialLoading && state.entries.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingState()
                }
            }

            state.error != null && state.entries.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        message = state.error,
                        onRetry = onRetry
                    )
                }
            }

            state.entries.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState()
                }
            }

            else -> {
                val groupedItems = remember(state.entries) { buildWordBankItems(state.entries) }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f, fill = true)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = groupedItems,
                            key = {
                                when (it) {
                                    is WordBankRowItem.Header -> it.key
                                    is WordBankRowItem.Entry -> it.entry.progressId
                                }
                            }
                        ) { item ->
                            when (item) {
                                is WordBankRowItem.Header -> WordBankHeaderRow(text = item.text)
                                is WordBankRowItem.Entry -> WordBankListItem(
                                    entry = item.entry,
                                    onInfoClick = { selectedEntry = it },
                                    onSchedule = onReschedule,
                                    isScheduling = state.reschedulingIds.contains(item.entry.progressId)
                                )
                            }
                        }

                        if (state.isAppending) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                    }

                    if (state.error != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        ErrorBanner(
                            message = state.error,
                            onRetry = onRetry,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordBankListItem(
    entry: WordBankEntry,
    onInfoClick: (WordBankEntry) -> Unit,
    onSchedule: (WordBankEntry) -> Unit,
    isScheduling: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        tonalElevation = 2.dp,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth()
    ) {
        RowContent(
            entry = entry,
            onInfoClick = onInfoClick,
            onSchedule = onSchedule,
            isScheduling = isScheduling
        )
    }
}

@Composable
private fun RowContent(
    entry: WordBankEntry,
    onInfoClick: (WordBankEntry) -> Unit,
    onSchedule: (WordBankEntry) -> Unit,
    isScheduling: Boolean
) {
    val translation = entry.settingsLexeme
        ?.takeIf { it.isNotBlank() && !it.equals(entry.lexeme, ignoreCase = true) }
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            androidx.compose.foundation.layout.Row {
                Text(
                    text = entry.lexeme,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                translation?.let { translated ->
                    Text(
                        text = " - $translated",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        IconButton(onClick = { onInfoClick(entry) }) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = stringResource(id = R.string.word_bank_info_content_description)
            )
        }
        IconButton(
            onClick = { onSchedule(entry) },
            enabled = !isScheduling
        ) {
            if (isScheduling) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = stringResource(id = R.string.word_bank_reschedule_content_description)
                )
            }
        }
    }
}

@Composable
private fun LevelBadge(
    level: Level,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Text(
            text = level.name,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun WordInfoDialog(
    entry: WordBankEntry,
    onDismiss: () -> Unit
) {
    val translation = entry.settingsLexeme
        ?.takeIf { it.isNotBlank() && !it.equals(entry.lexeme, ignoreCase = true) }
    val synonyms = entry.courseSynonyms
        ?.split(",", ";")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        .orEmpty()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            modifier = Modifier.heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 260.dp, max = 420.dp)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = entry.lexeme,
                        style = MaterialTheme.typography.headlineSmall.bump(),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    LevelBadge(level = entry.level)
                }
                translation?.let {
                    Text(
                        text = "($it)",
                        style = MaterialTheme.typography.labelMedium.bump(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(id = R.string.word_bank_definition_label),
                    style = MaterialTheme.typography.labelLarge.bump(),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = entry.settingsDefinition?.takeIf { it.isNotBlank() }
                        ?: "-",
                    style = MaterialTheme.typography.bodyMedium.bump(),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(id = R.string.word_bank_example_label),
                    style = MaterialTheme.typography.labelLarge.bump(),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = entry.courseExample?.takeIf { it.isNotBlank() }?.let(::renderBoldText)
                        ?: buildAnnotatedString { append("-") },
                    style = MaterialTheme.typography.bodyLarge.bump(),
                    color = MaterialTheme.colorScheme.onSurface
                )
                entry.settingsExample?.takeIf { it.isNotBlank() }?.let { exampleTranslation ->
                    Text(
                        text = renderBoldText("($exampleTranslation)"),
                        style = MaterialTheme.typography.bodySmall.bump(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(id = R.string.word_bank_synonyms_label),
                    style = MaterialTheme.typography.labelLarge.bump(),
                    color = MaterialTheme.colorScheme.primary
                )
                if (synonyms.isEmpty()) {
                    Text(
                        text = "-",
                        style = MaterialTheme.typography.bodyMedium.bump(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        synonyms.forEach { synonym ->
                            Text(
                                text = "• $synonym",
                                style = MaterialTheme.typography.bodyMedium.bump(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(id = R.string.word_bank_close),
                            style = MaterialTheme.typography.labelLarge.bump()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(id = R.string.word_bank_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onRetry) {
                Text(text = stringResource(id = R.string.word_bank_retry))
            }
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        tonalElevation = 3.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.weight(1f))
            Button(onClick = onRetry) {
                Text(text = stringResource(id = R.string.word_bank_retry))
            }
        }
    }
}

private sealed interface WordBankRowItem {
    data class Header(val key: String, val text: String) : WordBankRowItem
    data class Entry(val entry: WordBankEntry) : WordBankRowItem
}

private fun buildWordBankItems(entries: List<WordBankEntry>): List<WordBankRowItem> {
    if (entries.isEmpty()) return emptyList()
    val items = mutableListOf<WordBankRowItem>()
    var lastGroup: Pair<String, Level>? = null
    entries.forEach { entry ->
        val groupKey = entry.languageCode to entry.level
        if (groupKey != lastGroup) {
            val headerText = buildHeaderText(entry)
            items.add(
                WordBankRowItem.Header(
                    key = "header-${entry.languageCode}-${entry.level.name}",
                    text = headerText
                )
            )
            lastGroup = groupKey
        }
        items.add(WordBankRowItem.Entry(entry))
    }
    return items
}

private fun buildHeaderText(entry: WordBankEntry): String {
    val flagEmoji = toFlagEmoji(entry.languageFlag)
    val languageLabel = listOfNotNull(
        flagEmoji,
        entry.languageName?.takeIf { it.isNotBlank() } ?: entry.languageCode.uppercase(Locale.ROOT)
    ).joinToString(" ")
    return listOf(languageLabel, entry.level.name).joinToString(" - ")
}

private fun toFlagEmoji(flag: String?): String? {
    if (flag.isNullOrBlank()) return null
    if (flag.length > 2) return flag
    if (flag.length != 2) return null
    val upper = flag.uppercase(Locale.ROOT)
    val base = 0x1F1E6
    val offset = 'A'.code
    val first = base + (upper[0].code - offset)
    val second = base + (upper[1].code - offset)
    return String(Character.toChars(first)) + String(Character.toChars(second))
}

@Composable
private fun WordBankHeaderRow(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 8.dp)
    )
}

private fun renderBoldText(raw: String): androidx.compose.ui.text.AnnotatedString {
    return buildAnnotatedString {
        var index = 0
        while (index < raw.length) {
            val start = raw.indexOf("<b>", index, ignoreCase = true)
            if (start == -1) {
                append(raw.substring(index))
                break
            }
            append(raw.substring(index, start))
            val end = raw.indexOf("</b>", start, ignoreCase = true)
            if (end == -1) {
                append(raw.substring(start))
                break
            }
            val contentStart = start + 3
            val content = raw.substring(contentStart, end)
            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                append(content)
            }
            index = end + 4
        }
    }
}

private fun TextStyle.bump(delta: TextUnit = 2.sp): TextStyle {
    val newSize = when (fontSize.type) {
        TextUnitType.Unspecified -> delta
        else -> (fontSize.value + delta.value).sp
    }
    return this.copy(fontSize = newSize)
}
