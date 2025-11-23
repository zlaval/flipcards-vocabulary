package com.ezla.vocabulary.ui.wordbank

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.data.entity.ReviewStatus
import com.ezla.vocabulary.data.repository.WordBankEntry
import com.ezla.vocabulary.data.repository.WordBankRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.LinkedHashMap
private const val DEFAULT_PAGE_SIZE = 60

data class WordBankUiState(
    val entries: List<WordBankEntry> = emptyList(),
    val isInitialLoading: Boolean = true,
    val isAppending: Boolean = false,
    val endReached: Boolean = false,
    val error: String? = null,
    val reschedulingIds: Set<String> = emptySet(),
)

@HiltViewModel
class WordBankViewModel @Inject constructor(
    private val repository: WordBankRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordBankUiState())
    val uiState: StateFlow<WordBankUiState> = _uiState.asStateFlow()

    private var nextOffset: Int = 0
    private var isLoading: Boolean = false

    init {
        loadNextPage(reset = true)
    }

    fun loadNextPage(reset: Boolean = false) {
        if (isLoading) return
        if (!reset && _uiState.value.endReached) return

        val offset = if (reset) 0 else nextOffset
        val append = !reset && offset > 0

        isLoading = true
        _uiState.update { state ->
            when {
                reset -> state.copy(isInitialLoading = true, error = null, endReached = false)
                append -> state.copy(isAppending = true, error = null)
                else -> state
            }
        }

        viewModelScope.launch {
            runCatching {
                repository.load(
                    status = ReviewStatus.KNOW,
                    limit = DEFAULT_PAGE_SIZE,
                    offset = offset,
                )
            }.onSuccess { items ->
                _uiState.update { state ->
                    val merged = mergeEntries(
                        current = if (reset) emptyList() else state.entries,
                        incoming = items
                    )
                    val sorted = sortEntries(merged)
                    val endReached = items.size < DEFAULT_PAGE_SIZE || sorted.size == state.entries.size
                    nextOffset = sorted.size
                    state.copy(
                        entries = sorted,
                        isInitialLoading = false,
                        isAppending = false,
                        endReached = endReached,
                        error = null
                    )
                }
            }.onFailure { throwable ->
                _uiState.update { state ->
                    state.copy(
                        isInitialLoading = false,
                        isAppending = false,
                        error = throwable.message ?: "Unable to load word bank"
                    )
                }
            }
            isLoading = false
        }
    }

    fun retry() {
        loadNextPage(reset = true)
    }

    fun reschedule(entry: WordBankEntry) {
        val progressId = entry.progressId
        val inFlight = _uiState.value.reschedulingIds
        if (inFlight.contains(progressId)) return

        _uiState.update { state ->
            state.copy(
                reschedulingIds = state.reschedulingIds + progressId,
                error = null
            )
        }

        viewModelScope.launch {
            runCatching {
                repository.rescheduleToReview(progressId)
            }.onSuccess {
                var updatedSize = nextOffset
                _uiState.update { state ->
                    val updatedEntries = state.entries.filterNot { it.progressId == progressId }
                    val sorted = sortEntries(updatedEntries)
                    updatedSize = sorted.size
                    state.copy(
                        entries = sorted,
                        reschedulingIds = state.reschedulingIds - progressId
                    )
                }
                nextOffset = updatedSize
            }.onFailure { throwable ->
                _uiState.update { state ->
                    state.copy(
                        reschedulingIds = state.reschedulingIds - progressId,
                        error = throwable.message ?: "Unable to reschedule word"
                    )
                }
            }
        }
    }
}

private fun mergeEntries(
    current: List<WordBankEntry>,
    incoming: List<WordBankEntry>
): List<WordBankEntry> {
    if (incoming.isEmpty()) return current
    val merged = LinkedHashMap<String, WordBankEntry>(current.size + incoming.size)
    current.forEach { entry -> merged.putIfAbsent(entry.progressId, entry) }
    incoming.forEach { entry -> merged.putIfAbsent(entry.progressId, entry) }
    return merged.values.toList()
}

private fun sortEntries(entries: List<WordBankEntry>): List<WordBankEntry> {
    return entries.sortedWith(
        compareBy<WordBankEntry> { it.languageCode.lowercase() }
            .thenBy { it.level.ordinal }
            .thenBy { it.lexeme.lowercase() }
    )
}
