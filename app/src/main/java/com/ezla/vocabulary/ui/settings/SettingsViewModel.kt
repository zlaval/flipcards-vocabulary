package com.ezla.vocabulary.ui.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.R
import com.ezla.vocabulary.core.sortedByChapterOrder
import com.ezla.vocabulary.data.entity.Topic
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
    val topicOptions: List<Topic> = Topic.entries.toList(),
    val selectedTopics: Set<Topic> = emptySet(),
    val chapterOptions: List<String> = emptyList(),
    val selectedChapters: Set<String> = emptySet(),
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
            val topicOptions = Topic.entries.toList()
            val chapterOptions = runCatching { homeRepository.loadAvailableChapters() }
                .getOrElse { emptyList() }
                .sortedByChapterOrder()
            val active = homeRepository.findActiveCourse()
            if (active == null) {
                _uiState.value = SettingsUiState(
                    selectedDeckSize = null,
                    isLoading = false,
                    hasActiveCurriculum = false,
                    topicOptions = topicOptions,
                    chapterOptions = chapterOptions
                )
            } else {
                val baseOptions = SettingsUiState().deckSizeOptions
                val options =
                    if (active.deckSize in baseOptions) baseOptions else (baseOptions + active.deckSize).sorted()
                val selectedTopics = active.topics()
                    .mapNotNull { raw -> runCatching { Topic.valueOf(raw) }.getOrNull() }
                    .toSet()
                val selectedChapters = active.chapters().toSet()
                val mergedChapters =
                    (chapterOptions + selectedChapters).distinct().sortedByChapterOrder()
                _uiState.value = SettingsUiState(
                    deckSizeOptions = options,
                    selectedDeckSize = active.deckSize,
                    isLoading = false,
                    hasActiveCurriculum = true,
                    topicOptions = topicOptions,
                    selectedTopics = if (selectedTopics.isEmpty()) topicOptions.toSet() else selectedTopics,
                    chapterOptions = mergedChapters,
                    selectedChapters = if (selectedChapters.isEmpty()) mergedChapters.toSet() else selectedChapters
                )
            }
        }
    }

    fun onDeckSizeSelected(value: Int) {
        _uiState.update {
            it.copy(selectedDeckSize = value, error = null)
        }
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

    fun onChapterToggled(chapter: String) {
        _uiState.update { state ->
            val current = state.selectedChapters.toMutableSet()
            if (!current.add(chapter)) {
                current.remove(chapter)
            }
            state.copy(selectedChapters = current, error = null)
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

    fun onChaptersAllToggle(selectAll: Boolean) {
        _uiState.update { state ->
            if (selectAll) {
                state.copy(
                    selectedChapters = state.chapterOptions.toSet(),
                    error = null
                )
            } else {
                state.copy(
                    selectedChapters = emptySet(),
                    error = null
                )
            }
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
        if (current.selectedChapters.isEmpty()) {
            _uiState.value = current.copy(error = R.string.settings_error_chapters_required)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            runCatching {
                homeRepository.updateActiveCourse(
                    deckSize = size,
                    topics = current.selectedTopics
                        .map(Topic::name)
                        .toSqlListLiteral(),
                    chapters = current.selectedChapters
                        .toSqlListLiteral(),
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
