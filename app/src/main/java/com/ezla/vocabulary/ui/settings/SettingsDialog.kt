package com.ezla.vocabulary.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ezla.vocabulary.R
import com.ezla.vocabulary.data.entity.FrequencyTier
import com.ezla.vocabulary.data.entity.Order
import com.ezla.vocabulary.data.entity.Topic

@Composable
fun SettingsDialog(
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.isCompleted) {
        if (state.isCompleted) {
            onSaved()
            viewModel.onCompletionHandled()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(min = 520.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
        ) {
            when {
                state.isLoading -> {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 32.dp, vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                !state.hasActiveCurriculum -> {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_no_curriculum),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = onDismiss) {
                            Text(text = stringResource(id = R.string.settings_back))
                        }
                    }
                }

                else -> {
                    var selectedTab by rememberSaveable { mutableStateOf(SettingsTab.Filters) }
                    val tabs = SettingsTab.entries.toList()
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_title),
                            style = MaterialTheme.typography.titleLarge
                        )

                        TabRow(selectedTabIndex = tabs.indexOf(selectedTab)) {
                            tabs.forEach { tab ->
                                Tab(
                                    selected = tab == selectedTab,
                                    onClick = { selectedTab = tab },
                                    text = {
                                        Text(
                                            text = stringResource(id = tab.label),
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                )
                            }
                        }

                        when (selectedTab) {
                            SettingsTab.Filters -> {
                                SettingsFiltersTab(
                                    state = state,
                                    onDeckSizeSelected = viewModel::onDeckSizeSelected,
                                    onFrequencySelected = viewModel::onFrequencySelected,
                                    onOrderSelected = viewModel::onOrderSelected,
                                )
                            }

                            SettingsTab.Topics -> {
                                SettingsTopicsTab(
                                    state = state,
                                    onTopicToggle = viewModel::onTopicToggled,
                                    onTopicsAllToggle = viewModel::onTopicsAllToggle,
                                    onTopicMove = viewModel::onTopicMoved,
                                )
                            }
                        }

                        state.error?.let { errorRes ->
                            Text(
                                text = stringResource(id = errorRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = stringResource(id = R.string.settings_cancel))
                            }
                            Button(
                                onClick = viewModel::onSave,
                                enabled = !state.isSaving,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (state.isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(text = stringResource(id = R.string.settings_save))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsFiltersTab(
    state: SettingsUiState,
    onDeckSizeSelected: (Int) -> Unit,
    onFrequencySelected: (FrequencyTier) -> Unit,
    onOrderSelected: (Order) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        SelectionSection(title = stringResource(id = R.string.course_section_deck_size)) {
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

        SelectionSection(title = stringResource(id = R.string.course_section_frequency)) {
            ButtonGrid(
                items = state.frequencyOptions,
                columns = 2
            ) { tier, _, buttonModifier ->
                SelectableButton(
                    text = stringResource(id = tier.labelRes()),
                    selected = state.selectedFrequency == tier,
                    onClick = { onFrequencySelected(tier) },
                    modifier = buttonModifier
                )
            }
        }

        SelectionSection(title = stringResource(id = R.string.course_section_order)) {
            ButtonGrid(
                items = state.orderOptions,
                columns = 2
            ) { option, _, buttonModifier ->
                SelectableButton(
                    text = stringResource(id = option.labelRes()),
                    selected = state.selectedOrder == option,
                    onClick = { onOrderSelected(option) },
                    modifier = buttonModifier
                )
            }
        }
    }
}

@Composable
private fun SettingsTopicsTab(
    state: SettingsUiState,
    onTopicToggle: (Topic) -> Unit,
    onTopicsAllToggle: (Boolean) -> Unit,
    onTopicMove: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        SelectionSection(
            title = stringResource(id = R.string.course_section_topics),
            titleContent = {
                val allSelected = state.topicOptions.isNotEmpty()
                        && state.selectedTopics.size == state.topicOptions.size
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Checkbox(
                        checked = allSelected,
                        onCheckedChange = onTopicsAllToggle
                    )
                    Text(
                        text = stringResource(id = R.string.course_topics_all),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        ) {
            ReorderableTopicList(
                topics = state.topicOptions,
                selectedTopics = state.selectedTopics,
                onToggle = onTopicToggle,
                onMove = onTopicMove,
                maxHeight = 320.dp
            )
        }
    }
}

@Composable
private fun SelectionSection(
    title: String,
    modifier: Modifier = Modifier,
    titleContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            titleContent?.invoke()
        }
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
    Column(modifier = modifier) {
        val rows = items.chunked(safeColumns)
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
        modifier = modifier,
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
            fontWeight = FontWeight.Bold,
            color = if (enabled) contentColor else disabledContent
        )
    }
}

@Composable
private fun ReorderableTopicList(
    topics: List<Topic>,
    selectedTopics: Set<Topic>,
    onToggle: (Topic) -> Unit,
    onMove: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 320.dp
) {
    if (topics.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = stringResource(id = R.string.course_filters_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val listState = rememberLazyListState()
    val lastIndex = topics.lastIndex
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = maxHeight, max = maxHeight),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        itemsIndexed(
            topics,
            key = { _, item -> item.name }
        ) { index, topic ->
            TopicRow(
                topic = topic,
                selected = selectedTopics.contains(topic),
                canMoveUp = index > 0,
                canMoveDown = index < lastIndex,
                onToggle = { onToggle(topic) },
                onMoveUp = { onMove(index, index - 1) },
                onMoveDown = { onMove(index, index + 1) }
            )
        }
    }
}

@Composable
private fun TopicRow(
    topic: Topic,
    selected: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(
            checked = selected,
            onCheckedChange = { onToggle() }
        )
        Text(
            text = topic.displayName,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp
        ) {
            Icon(
                imageVector = Icons.Filled.ArrowUpward,
                contentDescription = null
            )
        }
        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown
        ) {
            Icon(
                imageVector = Icons.Filled.ArrowDownward,
                contentDescription = null
            )
        }
    }
}

@StringRes
private fun FrequencyTier.labelRes(): Int {
    return when (this) {
        FrequencyTier.CORE -> R.string.course_frequency_core
        FrequencyTier.COMMON -> R.string.course_frequency_common
        FrequencyTier.RARE -> R.string.course_frequency_rare
        FrequencyTier.ALL -> R.string.course_frequency_all
    }
}

@StringRes
private fun Order.labelRes(): Int {
    return when (this) {
        Order.Frequency -> R.string.course_order_frequency
        Order.Alphabetical -> R.string.course_order_alphabetical
        Order.Topic -> R.string.course_order_topic
    }
}

private enum class SettingsTab(@StringRes val label: Int) {
    Filters(R.string.settings_tab_filters),
    Topics(R.string.settings_tab_topics)
}
