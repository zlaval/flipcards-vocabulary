package com.ezla.vocabulary.ui.card

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.data.domain.CardDTO
import com.ezla.vocabulary.data.entity.ReviewStatus
import com.ezla.vocabulary.data.repository.CardRepository
import com.ezla.vocabulary.data.repository.DeckLoadResult
import com.ezla.vocabulary.data.repository.DeckSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CardsUiState(
    val isLoading: Boolean = true,
    val cards: List<CardDTO> = emptyList(),
    val summary: DeckSummary = DeckSummary(),
    val error: String? = null,
    val memorizedWords: List<CardDTO> = emptyList(),
    val isMemorizedVisible: Boolean = false,
    val isMemorizedLoading: Boolean = false,
    val memorizedError: String? = null,
)

private const val DEFAULT_LANGUAGE_CODE = "en"

@HiltViewModel
class CardsViewModel @Inject constructor(
    private val repository: CardRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CardsUiState())
    val uiState: StateFlow<CardsUiState> = _uiState.asStateFlow()

    private var inFlightJob: Job? = null
    private var memorizedJob: Job? = null
    private var lastCourseId: String? = null

    init {
        refreshDeck()
    }

    fun putBack(progressId: String) {
        val card = _uiState.value.let {cs->
            cs.cards.firstOrNull { it.progress.id == progressId }
        }
        if (card != null && card.isReview()){
            mark(progressId, ReviewStatus.REVIEW)
        }else{
            _uiState.value = _uiState.value.let { state ->
                val mutable = state.cards.toMutableList()
                val index = mutable.indexOfFirst { it.progress.id == progressId }
                if (index >= 0) {
                    val card = mutable.removeAt(index)
                    mutable.add(card)
                }
                state.copy(cards = mutable, isLoading = false)
            }
        }

    }

    fun markAsReview(progressId: String) {
        mark(progressId, ReviewStatus.REVIEW)
    }

    fun markAsKnow(progressId: String) {
        mark(progressId, ReviewStatus.KNOW)
    }

    fun refreshDeck() {
        launchRequest(showSpinner = uiState.value.cards.isEmpty()) {
            repository.refreshDeck().also { applyResult(it) }
        }
    }

    fun onCurriculumChanged(curriculumId: String?) {
        val target = curriculumId?.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            inFlightJob?.join()
            if (lastCourseId == target) {
                return@launch
            }
            memorizedJob?.cancel()
            memorizedJob = null
            _uiState.value = _uiState.value.copy(
                cards = emptyList(),
                summary = DeckSummary(),
                isLoading = true,
                error = null,
                memorizedWords = emptyList(),
                isMemorizedVisible = false,
                isMemorizedLoading = false,
                memorizedError = null
            )
            launchRequest(showSpinner = true) {
                repository.refreshDeck().also { applyResult(it) }
            }
        }
    }



    fun onMemorizedTileClick() {
        val current = _uiState.value
        if (current.isMemorizedLoading) {
            return
        }
        _uiState.value = current.copy(
            isMemorizedVisible = true,
            isMemorizedLoading = true,
            memorizedError = null
        )
        memorizedJob?.cancel()
        memorizedJob = viewModelScope.launch {
            runCatching {
                repository.loadMemorized(lastCourseId)
            }.onSuccess { words ->
                _uiState.value = _uiState.value.copy(
                    isMemorizedLoading = false,
                    memorizedWords = words
                )
            }.onFailure { throwable ->
                _uiState.value = _uiState.value.copy(
                    isMemorizedLoading = false,
                    memorizedWords = emptyList(),
                    memorizedError = throwable.message ?: "Unknown error"
                )
            }
            memorizedJob = null
        }
    }

    fun onMemorizedDismiss() {
        memorizedJob?.cancel()
        memorizedJob = null
        _uiState.value = _uiState.value.copy(
            isMemorizedVisible = false,
            isMemorizedLoading = false,
            memorizedError = null
        )
    }

    private fun mark(progressId: String, status: ReviewStatus) {
        if (inFlightJob?.isActive == true) return
        val current = _uiState.value
        val baseline = current.cards.filterNot { it.progress.id == progressId }
        if (baseline.size == current.cards.size) {
            return
        }

        _uiState.value = current.copy(
            cards = baseline,
            isLoading = baseline.isEmpty(),
            error = null
        )

        inFlightJob = viewModelScope.launch {
            runCatching {
                repository.markProgress(progressId, status)
            }.onSuccess { result ->
                applyResult(result)
            }.onFailure { throwable ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = throwable.message ?: "Unknown error"
                )
            }
            inFlightJob = null
        }
    }

    private fun launchRequest(showSpinner: Boolean, block: suspend () -> Unit) {
        if (inFlightJob?.isActive == true) return
        _uiState.value = _uiState.value.copy(
            isLoading = showSpinner,
            error = null
        )
        inFlightJob = viewModelScope.launch {
            runCatching { block() }
                .onFailure { throwable ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = throwable.message ?: "Unknown error"
                    )
                }
            inFlightJob = null
        }
    }

    private fun applyResult(result: DeckLoadResult) {
        val previousCurriculumId = lastCourseId
        val resolvedCurriculumId = result.courseId.ifBlank { null }
        val baseline = if (previousCurriculumId == null || previousCurriculumId == resolvedCurriculumId) {
            _uiState.value.cards
        } else {
            emptyList()
        }
        val merged = mergeDeck(baseline, result.cards)
        lastCourseId = resolvedCurriculumId
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            cards = merged,
            summary = result.summary,
            error = null
        )
    }


    private fun mergeDeck(
        old: List<CardDTO>,
        fresh: List<CardDTO>
    ): List<CardDTO> {
        if (old.isEmpty()) return fresh
        val oldIds = old.map { it.progress.id }
        val freshMap = fresh.associateBy { it.progress.id }
        val reordered = oldIds.mapNotNull { freshMap[it] }
        val newCards = fresh.filterNot { it.progress.id in oldIds }
        return buildList {
            if (reordered.size > 2) {
                addAll(reordered.take(2))
                addAll(newCards)
                addAll(reordered.drop(2))
            } else {
                addAll(reordered)
                addAll(newCards)
            }
        }
    }
}
