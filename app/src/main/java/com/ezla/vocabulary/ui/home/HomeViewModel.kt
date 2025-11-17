package com.ezla.vocabulary.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.entity.LanguageEntity
import com.ezla.vocabulary.data.entity.ReviewStatus
import com.ezla.vocabulary.data.repository.DailyStatusCount
import com.ezla.vocabulary.data.repository.HomeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private const val HISTORY_DAYS = 7

data class HomeDailyProgress(
    val date: LocalDate,
    val knownCount: Int,
    val reviewCount: Int,
) {
    val total: Int = knownCount + reviewCount
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val progress: List<HomeDailyProgress> = emptyList(),
    val courses: List<CourseEntity> = emptyList(),
    val languages: Map<String, LanguageEntity> = emptyMap(),
) {
    val activeCurriculum: CourseEntity?
        get() = courses.firstOrNull { it.active }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: HomeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    private val _events = MutableSharedFlow<HomeEvent>(replay = 0, extraBufferCapacity = 1)
    val events: SharedFlow<HomeEvent> = _events.asSharedFlow()

    init {
        observeState()
    }

    private fun observeState() {
        viewModelScope.launch {
            combine(
                repository.observeDailyStatusCounts(HISTORY_DAYS),
                repository.observeCourses(),
                repository.observeLanguages()
            ) { stats, courses, languages ->
                val chartData = stats.toChartData()
                val languageMap = languages.associateBy { it.code.lowercase(Locale.ROOT) }
                HomeUiState(
                    isLoading = false,
                    progress = chartData,
                    courses = courses,
                    languages = languageMap
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun onCourseSelected(course: CourseEntity) {
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            runCatching {
                repository.activateCourse(course.id)
            }.onSuccess {
                _events.emit(HomeEvent.NavigateToCards(course.id))
            }.onFailure {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun List<DailyStatusCount>.toChartData(): List<HomeDailyProgress> {
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val days = (HISTORY_DAYS - 1 downTo 0).map { offset ->
            today.minusDays(offset.toLong())
        }
        val grouped = groupBy { it.date }
        return days.map { day ->
            val entries = grouped[day].orEmpty()
            val known = entries.firstOrNull { it.status == ReviewStatus.KNOW }?.count ?: 0
            val review = entries.firstOrNull { it.status == ReviewStatus.REVIEW }?.count ?: 0
            HomeDailyProgress(
                date = day,
                knownCount = known,
                reviewCount = review
            )
        }
    }
}

sealed interface HomeEvent {
    data class NavigateToCards(val curriculumId: String) : HomeEvent
}
