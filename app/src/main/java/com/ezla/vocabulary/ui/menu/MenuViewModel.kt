package com.ezla.vocabulary.ui.menu

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.entity.LanguageEntity
import com.ezla.vocabulary.data.repository.HomeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale

enum class ImportStatus {
    Idle, Loading, Success, Error
}

data class MenuUiState(
    val isLoading: Boolean = true,
    val languages: Map<String, LanguageEntity> = emptyMap(),
    val courses: List<CourseEntity> = emptyList(),
    val importStatus: ImportStatus = ImportStatus.Idle
) {
    val activeCourseId: String?
        get() = courses.firstOrNull { it.active }?.id
}

@HiltViewModel
class MenuViewModel @Inject constructor(
    private val repository: HomeRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(MenuUiState())
    val uiState: StateFlow<MenuUiState> = _uiState.asStateFlow()

    private val _importStatus = MutableStateFlow(ImportStatus.Idle)

    private val _events = MutableSharedFlow<MenuEvent>(replay = 0, extraBufferCapacity = 1)
    val events: SharedFlow<MenuEvent> = _events.asSharedFlow()

    init {
        observeState()
    }

    private fun observeState() {
        viewModelScope.launch {
            combine(
                repository.observeCourses(),
                repository.observeLanguages(),
                _importStatus
            ) { courses, languages, importStatus ->
                val languageMap = languages.associateBy { it.code.lowercase(Locale.ROOT) }
                MenuUiState(
                    isLoading = false,
                    languages = languageMap,
                    courses = courses,
                    importStatus = importStatus
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun onImportCsv(uri: Uri, collectionName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _importStatus.value = ImportStatus.Loading
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val lines = inputStream.bufferedReader().readLines()
                    repository.importCustomDictionary(lines, collectionName)
                }
            }.onSuccess {
                _importStatus.value = ImportStatus.Success
            }.onFailure {
                it.printStackTrace()
                _importStatus.value = ImportStatus.Error
            }
        }
    }

    fun resetImportStatus() {
        _importStatus.value = ImportStatus.Idle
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

    fun deleteCourse(courseId: String) {
        viewModelScope.launch {
            runCatching {
                repository.deleteCourse(courseId)
            }.onSuccess {
                _events.emit(MenuEvent.NavigateHome)
            }.onFailure {
                it.printStackTrace()
            }
        }
    }
}

sealed interface MenuEvent {
    data class NavigateToCourse(val courseId: String) : MenuEvent
    data object NavigateHome : MenuEvent
}
