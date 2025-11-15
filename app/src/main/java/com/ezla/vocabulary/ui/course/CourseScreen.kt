package com.ezla.vocabulary.ui.course

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ezla.vocabulary.R
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.Topic

@Composable
fun CourseRoute(
    onStart: () -> Unit = {},
    viewModel: CourseViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                CourseEvent.NavigateToCards -> {
                    onStart()
                    viewModel.onNavigationHandled()
                }
            }
        }
    }


    CourseScreen(
        state = state,
        onLevelSelected = viewModel::onLevelSelected,
        onDeckSizeSelected = viewModel::onDeckSizeSelected,
        onTopicToggle = viewModel::onTopicToggled,
        onChapterToggle = viewModel::onChapterToggled,
        onStartClick = { viewModel.onStartClick() },
    )

}

@Composable
fun CourseScreen(
    state: CourseUiState,
    onLevelSelected: (Level) -> Unit,
    onDeckSizeSelected: (Int) -> Unit,
    onTopicToggle: (Topic) -> Unit,
    onChapterToggle: (String) -> Unit,
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showInitialLoading = state.isLoading && state.levelOptions.isEmpty()
    if (showInitialLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val scrollState = rememberScrollState()
    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
            ) {
                val filterListHeight = 220.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SelectionSection(
                        title = stringResource(R.string.course_section_topics),
                        modifier = Modifier.weight(1f)
                    ) {
                        ScrollableCheckboxList(
                            items = state.topicOptions,
                            isSelected = { option -> state.selectedTopics.contains(option) },
                            label = { option -> option.displayName },
                            onToggle = onTopicToggle,
                            maxHeight = filterListHeight
                        )
                    }

                    SelectionSection(
                        title = stringResource(R.string.course_section_chapters),
                        modifier = Modifier.weight(1f)
                    ) {
                        ScrollableCheckboxList(
                            items = state.chapterOptions,
                            isSelected = { state.selectedChapters.contains(it) },
                            label = { it },
                            onToggle = onChapterToggle,
                            maxHeight = filterListHeight
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                SelectionSection(
                    title = stringResource(R.string.course_section_level),
                ) {
                    if (state.levelOptions.isEmpty()) {
                        Text(
                            text = stringResource(R.string.course_levels_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        ButtonGrid(
                            items = state.levelOptions,
                            columns = 2,
                            isEnabled = { option -> option.key !in state.occupiedLevels }
                        ) { option, enabled, buttonModifier ->
                            val isSelected = state.selectedLevel == option.key && enabled
                            SelectableButton(
                                text = option.key.name,
                                selected = isSelected,
                                onClick = { onLevelSelected(option.key) },
                                modifier = buttonModifier,
                                enabled = enabled
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                SelectionSection(title = stringResource(R.string.course_section_deck_size)) {
                    ButtonGrid(
                        items = state.deckSizeOptions,
                        columns = state.deckSizeOptions.size.coerceAtLeast(1)
                    ) { size, _, buttonModifier ->
                        SelectableButton(
                            text = size.toString(),
                            selected = state.selectedDeckSize == size,
                            onClick = { onDeckSizeSelected(size) },
                            modifier = buttonModifier
                        )
                    }
                }

            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(8.dp),
                onClick = onStartClick,
                enabled = state.selectedLevel != null
                        && state.selectedTopics.isNotEmpty()
                        && state.selectedChapters.isNotEmpty()
            ) {
                Text(
                    text = stringResource(R.string.course_button_next),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

}

@Composable
private fun <T> ScrollableCheckboxList(
    items: List<T>,
    isSelected: (T) -> Boolean,
    label: (T) -> String,
    onToggle: (T) -> Unit,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 220.dp
) {
    if (items.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(maxHeight),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = stringResource(R.string.course_filters_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val listState = rememberLazyListState()
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .height(maxHeight),
        state = listState
    ) {
        items(items) { item ->
            FilterRow(
                text = label(item),
                selected = isSelected(item),
                onClick = { onToggle(item) }
            )
        }
    }
}

@Composable
private fun FilterRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = selected,
            onCheckedChange = { onClick() }
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun SelectionSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun <T> ButtonGrid(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 12.dp,
    verticalSpacing: Dp = 12.dp,
    isEnabled: (T) -> Boolean = { true },
    buttonContent: @Composable (item: T, enabled: Boolean, modifier: Modifier) -> Unit
) {
    val safeColumns = columns.coerceAtLeast(1)
    val rows = items.chunked(safeColumns)
    Column(modifier = modifier) {
        rows.forEachIndexed { index, rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing)
            ) {
                rowItems.forEach { item ->
                    val enabled = isEnabled(item)
                    buttonContent(
                        item,
                        enabled,
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                }
                repeat(safeColumns - rowItems.size) {
                    Spacer(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                }
            }
            if (index < rows.lastIndex) {
                Spacer(modifier = Modifier.height(verticalSpacing))
            }
        }
    }
}

@Composable
private fun SelectableButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val defaultColor = MaterialTheme.colorScheme.surfaceVariant
    val selectedColor = MaterialTheme.colorScheme.primary
    val disabledContainer = defaultColor.copy(alpha = 0.5f)
    val disabledContent = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
    val containerColor = when {
        !enabled -> disabledContainer
        selected -> selectedColor
        else -> defaultColor
    }
    val contentColor = when {
        !enabled -> disabledContent
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Button(
        onClick = onClick,
        modifier = modifier
            .height(48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = disabledContainer,
            disabledContentColor = disabledContent
        ),
        enabled = enabled,
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) contentColor else disabledContent
        )
    }
}


