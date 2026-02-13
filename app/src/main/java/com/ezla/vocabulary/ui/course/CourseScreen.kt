package com.ezla.vocabulary.ui.course

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ezla.vocabulary.R
import com.ezla.vocabulary.data.entity.FrequencyTier
import com.ezla.vocabulary.data.entity.LanguageEntity
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.Order
import com.ezla.vocabulary.data.entity.Topic
import java.util.Locale

@Composable
fun CourseRoute(
    onStart: () -> Unit = {},
    onLevelChanged: (Level?) -> Unit = {},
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

    LaunchedEffect(state.selectedLevel) {
        onLevelChanged(state.selectedLevel)
    }


    CourseScreen(
        state = state,
        onLanguageSelected = viewModel::onLanguageSelected,
        onLevelSelected = viewModel::onLevelSelected,
        onDeckSizeSelected = viewModel::onDeckSizeSelected,
        onFrequencySelected = viewModel::onFrequencySelected,
        onOrderSelected = viewModel::onOrderSelected,
        onTopicToggle = viewModel::onTopicToggled,
        onTopicsAllToggle = viewModel::onTopicsAllToggle,
        onTopicMove = viewModel::onTopicMoved,
        onNextClick = viewModel::onNextStep,
        onBackClick = viewModel::onBackStep,
        onStartClick = viewModel::onStartClick,
    )

}

@Composable
fun CourseScreen(
    state: CourseUiState,
    onLanguageSelected: (String) -> Unit,
    onLevelSelected: (Level) -> Unit,
    onDeckSizeSelected: (Int) -> Unit,
    onFrequencySelected: (FrequencyTier) -> Unit = {},
    onOrderSelected: (Order) -> Unit,
    onTopicToggle: (Topic) -> Unit,
    onTopicsAllToggle: (Boolean) -> Unit,
    onTopicMove: (Int, Int) -> Unit,
    onNextClick: () -> Unit,
    onBackClick: () -> Unit,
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

    val canProceed = state.selectedLanguageCode != null
            && state.selectedLevel != null
            && state.selectedDeckSize != null
            && state.selectedFrequency != null
            && state.languageOptions.isNotEmpty()

    val canStart = canProceed
            && state.selectedOrder != null
            && state.selectedTopics.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (state.step) {
                CourseStep.Basics -> BasicsContent(
                    state = state,
                    onLanguageSelected = onLanguageSelected,
                    onLevelSelected = onLevelSelected,
                    onDeckSizeSelected = onDeckSizeSelected,
                    onFrequencySelected = onFrequencySelected,
                    modifier = Modifier.fillMaxSize()
                )

                CourseStep.Details -> DetailsContent(
                    state = state,
                    onOrderSelected = onOrderSelected,
                    onTopicToggle = onTopicToggle,
                    onTopicsAllToggle = onTopicsAllToggle,
                    onTopicMove = onTopicMove,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (state.step == CourseStep.Basics) {
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(8.dp),
                onClick = onNextClick,
                enabled = canProceed
            ) {
                Text(
                    text = stringResource(R.string.course_button_next),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    onClick = onBackClick,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.course_button_back),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(8.dp),
                    onClick = onStartClick,
                    enabled = canStart
                ) {
                    Text(
                        text = stringResource(R.string.course_button_start),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun BasicsContent(
    state: CourseUiState,
    onLanguageSelected: (String) -> Unit,
    onLevelSelected: (Level) -> Unit,
    onDeckSizeSelected: (Int) -> Unit,
    onFrequencySelected: (FrequencyTier) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(32.dp)
    ) {
        SelectionSection(title = stringResource(R.string.course_section_language)) {
            LanguageSelector(
                languages = state.languageOptions,
                selectedCode = state.selectedLanguageCode,
                onLanguageSelected = onLanguageSelected
            )
        }

        SelectionSection(
            title = stringResource(R.string.course_section_level),
        ) {
            val selectedLanguageKey = state.selectedLanguageCode?.lowercase(Locale.ROOT)
            val occupiedLevels = selectedLanguageKey?.let { key ->
                state.occupiedLevelsByLanguage[key].orEmpty()
            }.orEmpty()

            val standardLevels = state.levelOptions.filter { it.key != Level.CUS }
            val customLevel = state.levelOptions.find { it.key == Level.CUS }

            if (state.levelOptions.isEmpty()) {
                Text(
                    text = stringResource(R.string.course_levels_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                ButtonGrid(
                    items = standardLevels,
                    columns = 2,
                    isEnabled = { option ->
                        selectedLanguageKey != null && option.key !in occupiedLevels
                    }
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

                if (customLevel != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val isCustomSelected = state.selectedLevel == Level.CUS
                    val isEnabled = selectedLanguageKey != null
                    SelectableButton(
                        text = stringResource(R.string.course_level_custom),
                        selected = isCustomSelected,
                        onClick = { onLevelSelected(Level.CUS) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEnabled
                    )
                }
            }
        }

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

        SelectionSection(title = stringResource(R.string.course_section_frequency)) {
            val isCustomSelected = state.selectedLevel == Level.CUS
            ButtonGrid(
                items = state.frequencyOptions,
                columns = 2,
                isEnabled = { !isCustomSelected }
            ) { tier, enabled, buttonModifier ->
                SelectableButton(
                    text = stringResource(tier.labelRes()),
                    selected = state.selectedFrequency == tier,
                    onClick = { onFrequencySelected(tier) },
                    modifier = buttonModifier,
                    enabled = enabled
                )
            }
        }
    }
}

@Composable
private fun DetailsContent(
    state: CourseUiState,
    onOrderSelected: (Order) -> Unit,
    onTopicToggle: (Topic) -> Unit,
    onTopicsAllToggle: (Boolean) -> Unit,
    onTopicMove: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val filterListHeight = (screenHeight * 0.65f).coerceAtLeast(320.dp)
    val isCustomSelected = state.selectedLevel == Level.CUS

    Column(
        modifier = modifier
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(32.dp)
    ) {
        SelectionSection(title = stringResource(R.string.course_section_order)) {
            ButtonGrid(
                items = state.orderOptions,
                columns = 3,
                isEnabled = { !isCustomSelected }
            ) { order, enabled, buttonModifier ->
                SelectableButton(
                    text = stringResource(order.labelRes()),
                    selected = state.selectedOrder == order,
                    onClick = { onOrderSelected(order) },
                    modifier = buttonModifier,
                    enabled = enabled
                )
            }
        }

        SelectionSection(
            title = stringResource(R.string.course_section_topics),
            titleContent = {
                val allSelected = state.topicOptions.isNotEmpty()
                        && state.selectedTopics.size == state.topicOptions.size
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Checkbox(
                        checked = allSelected,
                        onCheckedChange = { onTopicsAllToggle(it) },
                        enabled = !isCustomSelected
                    )
                    Text(
                        text = stringResource(R.string.course_topics_all),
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
                maxHeight = filterListHeight,
                enabled = !isCustomSelected
            )
        }
    }
}

@Composable
private fun ReorderableTopicList(
    topics: List<Topic>,
    selectedTopics: Set<Topic>,
    onToggle: (Topic) -> Unit,
    onMove: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 320.dp,
    enabled: Boolean = true
) {
    if (topics.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight),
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
                canMoveUp = index > 0 && enabled,
                canMoveDown = index < lastIndex && enabled,
                onToggle = { onToggle(topic) },
                onMoveUp = { onMove(index, index - 1) },
                onMoveDown = { onMove(index, index + 1) },
                enabled = enabled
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
    modifier: Modifier = Modifier,
    enabled: Boolean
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
            onCheckedChange = { onToggle() },
            enabled = enabled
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
                contentDescription = stringResource(R.string.course_section_topics)
            )
        }
        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown
        ) {
            Icon(
                imageVector = Icons.Filled.ArrowDownward,
                contentDescription = stringResource(R.string.course_section_topics)
            )
        }
    }
}

@Composable
private fun LanguageSelector(
    languages: List<LanguageEntity>,
    selectedCode: String?,
    onLanguageSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (languages.isEmpty()) {
        Text(
            text = stringResource(R.string.course_languages_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        items(languages, key = { it.code }) { language ->
            LanguageItem(
                language = language,
                selected = language.code == selectedCode,
                onClick = { onLanguageSelected(language.code) },
                modifier = Modifier
                    .width(96.dp)
            )
        }
    }
}

@Composable
private fun LanguageItem(
    language: LanguageEntity,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = language.toFlagEmoji(),
            style = MaterialTheme.typography.headlineMedium,
            color = contentColor
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = language.name,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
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
    titleContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier) {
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
            if (titleContent != null) {
                titleContent()
            }
        }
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


