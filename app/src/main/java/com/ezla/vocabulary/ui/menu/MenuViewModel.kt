package com.ezla.vocabulary.ui.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.entity.LanguageEntity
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
import kotlinx.coroutines.launch
import java.util.Locale

data class MenuUiState(
    val isLoading: Boolean = true,
    val languages: Map<String, LanguageEntity> = emptyMap(),
    val courses: List<CourseEntity> = emptyList(),
) {
    val activeCourseId: String?
        get() = courses.firstOrNull { it.active }?.id
}

@HiltViewModel
class MenuViewModel @Inject constructor(
    private val repository: HomeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MenuUiState())
    val uiState: StateFlow<MenuUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<MenuEvent>(replay = 0, extraBufferCapacity = 1)
    val events: SharedFlow<MenuEvent> = _events.asSharedFlow()

    init {
        observeState()
    }

    private fun observeState() {
        viewModelScope.launch {
            combine(
                repository.observeCourses(),
                repository.observeLanguages()
            ) { courses, languages ->
                val languageMap = languages.associateBy { it.code.lowercase(Locale.ROOT) }
                MenuUiState(
                    isLoading = false,
                    languages = languageMap,
                    courses = courses
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun onCourseSelected(course: CourseEntity) {
        viewModelScope.launch {
            if (course.active) {
                _events.emit(MenuEvent.NavigateToCourse(course.id))
                return@launch
            }
            runCatching {
                repository.activateCourse(course.id)
            }.onSuccess {
                _events.emit(MenuEvent.NavigateToCourse(course.id))
            }
        }
    }
}

sealed interface MenuEvent {
    data class NavigateToCourse(val courseId: String) : MenuEvent
}
