package com.ezla.vocabulary.ui.course

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.data.entity.FrequencyTier
import com.ezla.vocabulary.data.entity.LanguageEntity
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.Order
import com.ezla.vocabulary.data.entity.Topic
import com.ezla.vocabulary.analytics.AnalyticsManager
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
import java.util.Locale

enum class CourseStep {
    Basics,
    Details
}

data class LevelOption(val key: Level)

data class CourseUiState(
    val isLoading: Boolean = true,
    val step: CourseStep = CourseStep.Basics,
    val languageOptions: List<LanguageEntity> = emptyList(),
    val selectedLanguageCode: String? = null,
    val levelOptions: List<LevelOption> = emptyList(),
    val deckSizeOptions: List<Int> = listOf(5, 10, 15, 20),
    val selectedLevel: Level? = null,
    val selectedDeckSize: Int? = null,
    val frequencyOptions: List<FrequencyTier> = FrequencyTier.entries.toList(),
    val selectedFrequency: FrequencyTier? = null,
    val orderOptions: List<Order> = Order.entries.toList(),
    val selectedOrder: Order? = null,
    val occupiedLevelsByLanguage: Map<String, Set<Level>> = emptyMap(),
    val topicOptions: List<Topic> = Topic.entries.toList(),
    val selectedTopics: Set<Topic> = Topic.entries.toSet(),
)

@HiltViewModel
class CourseViewModel @Inject constructor(
    private val repository: HomeRepository,
    private val analyticsManager: AnalyticsManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CourseUiState())
    val uiState: StateFlow<CourseUiState> = _uiState.asStateFlow()
    private val _events = MutableSharedFlow<CourseEvent>(replay = 0, extraBufferCapacity = 1)
    val events: SharedFlow<CourseEvent> = _events.asSharedFlow()

    init {
        observeCourses()
        observeLanguages()
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val availableTopics = Topic.entries.sortedBy { it.displayName }
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    levelOptions = Level.entries.map { LevelOption(it) },
                    topicOptions = availableTopics,
                    selectedTopics = availableTopics.toSet(),
                )
            }
        }
    }

    fun onLevelSelected(level: Level) {
        _uiState.update { state ->
            val languageKey = state.selectedLanguageCode?.lowercase(Locale.ROOT)
                ?: return@update state
            val occupied = state.occupiedLevelsByLanguage[languageKey].orEmpty()
            if (occupied.contains(level)) return@update state

            if (level == Level.CUS) {
                state.copy(
                    selectedLevel = level,
                    selectedFrequency = FrequencyTier.ALL
                )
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

    fun onTopicsAllToggle(selectAll: Boolean) {
        _uiState.update { state ->
            val updated = if (selectAll) {
                state.topicOptions.toSet()
            } else {
                emptySet()
            }
            state.copy(selectedTopics = updated)
        }
    }

    fun onTopicMoved(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            if (fromIndex == toIndex) return@update state
            if (fromIndex !in state.topicOptions.indices || toIndex !in state.topicOptions.indices) {
                return@update state
            }
            val current = state.topicOptions.toMutableList()
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            state.copy(topicOptions = current)
        }
    }

    fun onLanguageSelected(code: String) {
        val options = _uiState.value.languageOptions
        if (options.any { it.code == code }) {
            _uiState.update { state ->
                val languageKey = code.lowercase(Locale.ROOT)
                val occupied = state.occupiedLevelsByLanguage[languageKey].orEmpty()
                val adjustedLevel = state.selectedLevel?.takeUnless { occupied.contains(it) }
                state.copy(
                    selectedLanguageCode = code,
                    selectedLevel = adjustedLevel
                )
            }
        }
    }

    fun onFrequencySelected(tier: FrequencyTier) {
        _uiState.update { it.copy(selectedFrequency = tier) }
    }

    fun onOrderSelected(order: Order) {
        _uiState.update { it.copy(selectedOrder = order) }
    }

    fun onNextStep() {
        val current = _uiState.value
        if (!current.isBasicsValid()) return

        _uiState.update { state ->
            if (state.selectedLevel == Level.CUS) {
                state.copy(
                    step = CourseStep.Details,
                    selectedOrder = Order.Alphabetical,
                    selectedTopics = state.topicOptions.toSet()
                )
            } else {
                state.copy(step = CourseStep.Details)
            }
        }
    }

    fun onBackStep() {
        _uiState.update { it.copy(step = CourseStep.Basics) }
    }

    fun onStartClick() {
        val currentState = _uiState.value
        if (!currentState.isBasicsValid() || !currentState.isDetailsValid()) {
            return
        }
        val languageCode = currentState.selectedLanguageCode ?: return
        val level = currentState.selectedLevel ?: return
        val languageKey = languageCode.lowercase(Locale.ROOT)
        if (currentState.occupiedLevelsByLanguage[languageKey].orEmpty().contains(level)) {
            return
        }
        val deckSize = currentState.selectedDeckSize ?: return
        val topics = currentState.selectedTopics
        if (topics.isEmpty()) return
        val orderedTopics = currentState.topicOptions.filter { topics.contains(it) }
        val frequency = currentState.selectedFrequency ?: return
        val order = currentState.selectedOrder ?: return
        val activeTopic = orderedTopics.firstOrNull() ?: Topic.animal
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            analyticsManager.trackNewCourse(languageCode, level.name)
            runCatching {
                repository.saveCourse(
                    languageCode = languageCode,
                    level = level,
                    deckSize = deckSize,
                    topics = orderedTopics.map { it.name }.toSqlListLiteral(),
                    order = order,
                    frequencyTier = frequency,
                    activeTopic = activeTopic,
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
                val occupied = courses
                    .groupBy { entry -> entry.languageCode.lowercase(Locale.ROOT) }
                    .mapValues { entry -> entry.value.map { it.level }.toSet() }
                _uiState.update { state ->
                    val selectedLanguage = state.selectedLanguageCode?.lowercase(Locale.ROOT)
                    val selectedLevel = state.selectedLevel
                    val adjustedSelection = when {
                        selectedLanguage == null || selectedLevel == null -> selectedLevel
                        else -> {
                            val occupiedLevels = occupied[selectedLanguage].orEmpty()
                            selectedLevel.takeUnless { occupiedLevels.contains(it) }
                        }
                    }
                    state.copy(
                        occupiedLevelsByLanguage = occupied,
                        selectedLevel = adjustedSelection
                    )
                }
            }
        }
    }

    private fun observeLanguages() {
        viewModelScope.launch {
            repository.observeAvailableLanguages().collect { languages ->
                _uiState.update { state ->
                    val selected = state.selectedLanguageCode?.takeIf { code ->
                        languages.any { it.code == code }
                    }
                    state.copy(
                        languageOptions = languages,
                        selectedLanguageCode = selected
                    )
                }
            }
        }
    }

    private fun CourseUiState.isBasicsValid(): Boolean {
        return selectedLanguageCode != null
                && selectedLevel != null
                && selectedDeckSize != null
                && selectedFrequency != null
    }

    private fun CourseUiState.isDetailsValid(): Boolean {
        return selectedOrder != null && selectedTopics.isNotEmpty()
    }
}

sealed interface CourseEvent {
    data object NavigateToCards : CourseEvent
}
