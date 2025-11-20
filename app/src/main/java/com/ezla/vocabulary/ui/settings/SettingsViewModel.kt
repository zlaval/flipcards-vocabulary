package com.ezla.vocabulary.ui.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.R
import com.ezla.vocabulary.data.entity.Topic
import com.ezla.vocabulary.data.entity.FrequencyTier
import com.ezla.vocabulary.data.entity.Order
import com.ezla.vocabulary.data.entity.toSqlListLiteral
import com.ezla.vocabulary.data.repository.HomeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val deckSizeOptions: List<Int> = listOf(5, 10, 15, 20),
    val selectedDeckSize: Int? = null,
    val frequencyOptions: List<FrequencyTier> = FrequencyTier.entries.toList(),
    val selectedFrequency: FrequencyTier? = null,
    val orderOptions: List<Order> = Order.entries.toList(),
    val selectedOrder: Order? = null,
    val topicOptions: List<Topic> = Topic.entries
        .sortedBy { it.displayName },
    val selectedTopics: Set<Topic> = emptySet(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    @StringRes val error: Int? = null,
    val isCompleted: Boolean = false,
    val hasActiveCurriculum: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val homeRepository: HomeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadActiveCurriculum()
    }

    private fun loadActiveCurriculum() {
        viewModelScope.launch {
            val topicOptions = Topic.entries.sortedBy { it.displayName }
            val active = homeRepository.findActiveCourse()
            if (active == null) {
                _uiState.value = SettingsUiState(
                    selectedDeckSize = null,
                    isLoading = false,
                    hasActiveCurriculum = false,
                    topicOptions = topicOptions,
                    selectedTopics = topicOptions.toSet(),
                )
            } else {
                val baseOptions = SettingsUiState().deckSizeOptions
                val options =
                    if (active.deckSize in baseOptions) baseOptions else (baseOptions + active.deckSize).sorted()
                val selectedTopicsInOrder = active.topics()
                    .mapNotNull { raw -> runCatching { Topic.valueOf(raw) }.getOrNull() }
                val orderedTopicOptions = buildList {
                    addAll(selectedTopicsInOrder)
                    topicOptions.forEach { topic ->
                        if (!selectedTopicsInOrder.contains(topic)) {
                            add(topic)
                        }
                    }
                }.distinct()

                _uiState.value = SettingsUiState(
                    deckSizeOptions = options,
                    selectedDeckSize = active.deckSize,
                    selectedFrequency = active.frequencyTier,
                    selectedOrder = active.order,
                    isLoading = false,
                    hasActiveCurriculum = true,
                    topicOptions = orderedTopicOptions,
                    selectedTopics = selectedTopicsInOrder.toSet()
                        .ifEmpty { orderedTopicOptions.toSet() },
                )
            }
        }
    }

    fun onDeckSizeSelected(value: Int) {
        _uiState.update {
            it.copy(selectedDeckSize = value, error = null)
        }
    }

    fun onFrequencySelected(tier: FrequencyTier) {
        _uiState.update { it.copy(selectedFrequency = tier, error = null) }
    }

    fun onOrderSelected(order: Order) {
        _uiState.update { it.copy(selectedOrder = order, error = null) }
    }

    fun onTopicToggled(topic: Topic) {
        _uiState.update { state ->
            val current = state.selectedTopics.toMutableSet()
            if (!current.add(topic)) {
                current.remove(topic)
            }
            state.copy(selectedTopics = current, error = null)
        }
    }


    fun onTopicsAllToggle(selectAll: Boolean) {
        _uiState.update { state ->
            if (selectAll) {
                state.copy(
                    selectedTopics = state.topicOptions.toSet(),
                    error = null
                )
            } else {
                state.copy(
                    selectedTopics = emptySet(),
                    error = null
                )
            }
        }
    }

    fun onTopicMoved(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            if (fromIndex == toIndex) return@update state
            if (fromIndex !in state.topicOptions.indices || toIndex !in state.topicOptions.indices) {
                return@update state
            }
            val updated = state.topicOptions.toMutableList()
            val item = updated.removeAt(fromIndex)
            updated.add(toIndex, item)
            state.copy(topicOptions = updated)
        }
    }


    fun onSave() {
        val current = _uiState.value
        if (current.isSaving) return
        val size = current.selectedDeckSize
        if (size == null || size <= 0) {
            _uiState.value = current.copy(error = R.string.settings_error_no_deck_size)
            return
        }

        if (current.selectedTopics.isEmpty()) {
            _uiState.value = current.copy(error = R.string.settings_error_topics_required)
            return
        }
        val frequency = current.selectedFrequency
        if (frequency == null) {
            _uiState.value = current.copy(error = R.string.settings_error_frequency_required)
            return
        }
        val order = current.selectedOrder
        if (order == null) {
            _uiState.value = current.copy(error = R.string.settings_error_order_required)
            return
        }
        val orderedTopics = current.topicOptions.filter { topic -> current.selectedTopics.contains(topic) }
        if (orderedTopics.isEmpty()) {
            _uiState.value = current.copy(error = R.string.settings_error_topics_required)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            runCatching {
                homeRepository.updateActiveCourse(
                    deckSize = size,
                    topics = orderedTopics
                        .map(Topic::name)
                        .toSqlListLiteral(),
                    order = order,
                    frequencyTier = frequency,
                )
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, isCompleted = true, error = null) }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = R.string.settings_error_save_failed
                    )
                }
            }
        }
    }

    fun onCompletionHandled() {
        _uiState.update { it.copy(isCompleted = false) }
    }

    private inline fun MutableStateFlow<SettingsUiState>.update(
        transform: (SettingsUiState) -> SettingsUiState
    ) {
        value = transform(value)
    }
}
