package com.ezla.vocabulary.ui.card

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ezla.vocabulary.data.domain.CardDTO
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.ReviewStatus
import com.ezla.vocabulary.data.repository.CardRepository
import com.ezla.vocabulary.data.repository.DeckLoadResult
import com.ezla.vocabulary.analytics.AnalyticsManager
import com.ezla.vocabulary.data.repository.DeckSummary
import com.ezla.vocabulary.data.repository.HomeRepository
import com.ezla.vocabulary.ui.CourseTopBarFlags
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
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
    val courseLevel: Level? = null,
    val incomingCardIds: Set<String> = emptySet(),
)

@HiltViewModel
class CardsViewModel @Inject constructor(
    private val repository: CardRepository,
    private val homeRepository: HomeRepository,
    private val analyticsManager: AnalyticsManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CardsUiState())
    val uiState: StateFlow<CardsUiState> = _uiState.asStateFlow()
    private val courseIdForFlags = MutableStateFlow<String?>(null)
    private val _topBarFlags = MutableStateFlow<CourseTopBarFlags?>(null)
    val topBarFlags: StateFlow<CourseTopBarFlags?> = _topBarFlags.asStateFlow()

    private var inFlightJob: Job? = null
    private var memorizedJob: Job? = null
    private var lastCourseId: String? = null

    init {
        refreshDeck()
        observeFlags()
    }

    private fun observeFlags() {
        viewModelScope.launch {
            combine(
                homeRepository.observeSettingsLanguage(),
                courseIdForFlags.flatMapLatest { id -> homeRepository.observeCourseLanguage(id) }
            ) { settings, course ->
                if (settings == null && course == null) {
                    null
                } else {
                    CourseTopBarFlags(
                        settingsFlag = settings?.toFlagEmoji(),
                        courseFlag = course?.toFlagEmoji()
                    )
                }
            }.collectLatest { _topBarFlags.value = it }
        }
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
        analyticsManager.trackCardStatus("review")
        mark(progressId, ReviewStatus.REVIEW)
    }

    fun markAsKnow(progressId: String) {
        analyticsManager.trackCardStatus("know")
        mark(progressId, ReviewStatus.KNOW)
    }

    fun answerReview(progressId: String, isCorrect: Boolean) {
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
                repository.answerReviewCard(progressId, isCorrect)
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

    fun refreshDeck() {
        launchRequest(showSpinner = uiState.value.cards.isEmpty()) {
            repository.refreshDeck().also { applyResult(it) }
        }
    }

    fun onCurriculumChanged(curriculumId: String?) {
        val target = curriculumId?.takeIf { it.isNotBlank() }
        courseIdForFlags.value = target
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
                memorizedError = null,
                courseLevel = null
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
                val ordered = words.sortedByDescending { it.progress.statusUpdatedAt ?: 0L }
                _uiState.value = _uiState.value.copy(
                    isMemorizedLoading = false,
                    memorizedWords = ordered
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
        val mergeResult = mergeDeck(baseline, result.cards)
        val previousPending = _uiState.value.incomingCardIds
            .filter { id -> mergeResult.cards.any { it.progress.id == id } }
            .toSet()
        val pendingArrivals = previousPending + mergeResult.newCardIds
        lastCourseId = resolvedCurriculumId
        courseIdForFlags.value = resolvedCurriculumId
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            cards = mergeResult.cards,
            summary = result.summary,
            courseLevel = result.level,
            error = null,
            incomingCardIds = pendingArrivals
        )
    }


    fun onCardArrivalHandled(cardId: String) {
        val current = _uiState.value
        if (!current.incomingCardIds.contains(cardId)) return
        _uiState.value = current.copy(
            incomingCardIds = current.incomingCardIds - cardId
        )
    }


    private fun mergeDeck(
        old: List<CardDTO>,
        fresh: List<CardDTO>
    ): DeckMergeResult {
        if (old.isEmpty()) return DeckMergeResult(fresh, emptySet())
        val oldIds = old.map { it.progress.id }
        val freshMap = fresh.associateBy { it.progress.id }
        val reordered = oldIds.mapNotNull { freshMap[it] }
        val newCards = fresh.filterNot { it.progress.id in oldIds }
        val merged = buildList {
            addAll(reordered)
            addAll(newCards)
        }
        return DeckMergeResult(
            cards = merged,
            newCardIds = newCards.map { it.progress.id }.toSet()
        )
    }

    private data class DeckMergeResult(
        val cards: List<CardDTO>,
        val newCardIds: Set<String>
    )
}
