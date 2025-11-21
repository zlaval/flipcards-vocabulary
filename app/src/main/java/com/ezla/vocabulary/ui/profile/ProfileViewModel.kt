package com.ezla.vocabulary.ui.profile

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.R
import com.ezla.vocabulary.data.entity.LanguageEntity
import com.ezla.vocabulary.data.repository.HomeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ProfileUiState(
    val languages: List<LanguageEntity> = emptyList(),
    val selectedLanguageCode: String? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    @StringRes val error: Int? = null,
    val isCompleted: Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val homeRepository: HomeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        observeLanguages()
    }

    private fun observeLanguages() {
        viewModelScope.launch {
            combine(
                homeRepository.observeLanguages(),
                homeRepository.observeSettingsLanguage()
            ) { languages, selected ->
                val available = languages.filter { it.active }
                available to selected?.code
            }.collectLatest { (languages, selectedCode) ->
                _uiState.update { state ->
                    val retainedSelection = state.selectedLanguageCode
                        ?.takeIf { code -> languages.any { it.code == code } }
                    val resolvedSelection = retainedSelection
                        ?: selectedCode?.takeIf { code -> languages.any { it.code == code } }
                        ?: languages.firstOrNull()?.code
                    state.copy(
                        languages = languages,
                        selectedLanguageCode = resolvedSelection,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onLanguageSelected(code: String) {
        _uiState.update { it.copy(selectedLanguageCode = code, error = null) }
    }

    fun onSave() {
        val target = _uiState.value.selectedLanguageCode
        if (target.isNullOrBlank()) {
            _uiState.update { it.copy(error = R.string.profile_error_language_required) }
            return
        }
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            runCatching { homeRepository.updateSettingsLanguage(target) }
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false, isCompleted = true) }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            error = R.string.profile_error_save_failed
                        )
                    }
                }
        }
    }

    fun onCompletionHandled() {
        _uiState.update { it.copy(isCompleted = false) }
    }

    private inline fun MutableStateFlow<ProfileUiState>.update(
        transform: (ProfileUiState) -> ProfileUiState
    ) {
        value = transform(value)
    }
}
