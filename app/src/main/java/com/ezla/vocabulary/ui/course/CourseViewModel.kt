package com.ezla.vocabulary.ui.course

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.Topic
import com.ezla.vocabulary.data.entity.toSqlListLiteral
import com.ezla.vocabulary.data.repository.HomeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val DEFAULT_LANGUAGE_CODE = "en"

data class LevelOption(val key: Level)

data class CourseUiState(
    val isLoading: Boolean = true,
    val levelOptions: List<LevelOption> = emptyList(),
    val deckSizeOptions: List<Int> = listOf(5, 10, 15, 20),
    val selectedLevel: Level? = null,
    val selectedDeckSize: Int = 10,
    val selectedLanguageCode: String = DEFAULT_LANGUAGE_CODE,
    val occupiedLevels: Set<Level> = emptySet(),
    val topicOptions: List<Topic> = Topic.entries.toList(),
    val chapterOptions: List<String> = emptyList(),
    val selectedTopics: Set<Topic> = Topic.entries.toSet(),
    val selectedChapters: Set<String> = emptySet(),
)

@HiltViewModel
class CourseViewModel @Inject constructor(
    private val repository: HomeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CourseUiState())
    val uiState: StateFlow<CourseUiState> = _uiState.asStateFlow()
    private val _events = MutableSharedFlow<CourseEvent>(replay = 0, extraBufferCapacity = 1)
    val events: SharedFlow<CourseEvent> = _events.asSharedFlow()

    init {
        observeCourses()
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val chapterOptions =
                runCatching { repository.loadAvailableChapters() }.getOrElse { emptyList() }
            val availableTopics = Topic.entries.toList()
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    levelOptions = Level.entries.map { LevelOption(it) },
                    selectedDeckSize = state.selectedDeckSize,
                    topicOptions = availableTopics,
                    chapterOptions = chapterOptions,
                    selectedTopics = availableTopics.toSet(),
                    selectedChapters = emptySet(),
                )
            }
        }
    }

    fun onLevelSelected(level: Level) {
        _uiState.update { state ->
            if (state.occupiedLevels.contains(level)) {
                state
            } else {
                state.copy(selectedLevel = level)
            }
        }
    }

    fun onDeckSizeSelected(size: Int) {
        _uiState.update { it.copy(selectedDeckSize = size) }
    }

    fun onTopicToggled(topic: Topic) {
        _uiState.update { state ->
            val current = state.selectedTopics.toMutableSet()
            if (!current.add(topic)) {
                current.remove(topic)
            }
            state.copy(selectedTopics = current)
        }
    }

    fun onChapterToggled(chapter: String) {
        _uiState.update { state ->
            val current = state.selectedChapters.toMutableSet()
            if (!current.add(chapter)) {
                current.remove(chapter)
            }
            state.copy(selectedChapters = current)
        }
    }


    fun onStartClick() {
        val currentState = _uiState.value
        val level = currentState.selectedLevel ?: return
        if (currentState.occupiedLevels.contains(level)) {
            return
        }
        if (currentState.selectedTopics.isEmpty() || currentState.selectedChapters.isEmpty()) {
            return
        }
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            runCatching {
                repository.saveCourse(
                    level = level,
                    deckSize = currentState.selectedDeckSize,
                    topics = currentState.selectedTopics.map { it.name }.toSqlListLiteral(),
                    chapters = currentState.selectedChapters.toSqlListLiteral(),
                )
            }.onSuccess {
                _events.emit(CourseEvent.NavigateToCards)
            }.onFailure {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(isLoading = false) }
    }

    private fun observeCourses() {
        viewModelScope.launch {
            repository.observeCourses().collect { courses ->
                val occupied = courses.map { entry -> entry.level }.toSet()
                _uiState.update { state ->
                    val adjustedSelection = state.selectedLevel?.takeIf { !occupied.contains(it) }
                    state.copy(
                        occupiedLevels = occupied,
                        selectedLevel = adjustedSelection
                    )
                }
            }
        }
    }
}

sealed interface CourseEvent {
    data object NavigateToCards : CourseEvent
}

