package com.ezla.vocabulary.ui.card

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ezla.vocabulary.R
import com.ezla.vocabulary.data.domain.CardDTO
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.repository.DeckSummary
import com.ezla.vocabulary.ui.CourseTopBarFlags
import com.ezla.vocabulary.ui.component.CardOrientation
import com.ezla.vocabulary.ui.component.FlashCard
import com.ezla.vocabulary.ui.component.FlipCard
import com.ezla.vocabulary.ui.settings.SettingsDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

@Composable
fun CardsRoute(
    activeCourseId: String? = null,
    viewModel: CardsViewModel = hiltViewModel(),
    showSettingsDialog: Boolean = false,
    onSettingsDismiss: () -> Unit = {},
    onSettingsSaved: () -> Unit = {},
    profileRefreshTrigger: Int = 0,
    onTopBarFlagsChanged: (CourseTopBarFlags?) -> Unit = {},
    onTopBarLevelChanged: (Level?) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestViewModel by rememberUpdatedState(viewModel)
    val latestCourseId by rememberUpdatedState(activeCourseId)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                latestViewModel.refreshDeck()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(latestCourseId) {
        viewModel.onCurriculumChanged(latestCourseId)
    }

    val flags by viewModel.topBarFlags.collectAsState()
    LaunchedEffect(flags) {
        onTopBarFlagsChanged(flags)
    }
    DisposableEffect(Unit) {
        onDispose { onTopBarFlagsChanged(null) }
    }

    LaunchedEffect(state.courseLevel) {
        onTopBarLevelChanged(state.courseLevel)
    }
    DisposableEffect(Unit) {
        onDispose { onTopBarLevelChanged(null) }
    }

    LaunchedEffect(profileRefreshTrigger) {
        if (profileRefreshTrigger > 0) {
            viewModel.refreshDeck()
        }
    }

    CardsScreen(
        state = state,
        onPutBack = viewModel::putBack,
        onMarkReview = viewModel::markAsReview,
        onMarkKnow = viewModel::markAsKnow,
        onReviewAnswer = viewModel::answerReview,
        onCardArrivalHandled = viewModel::onCardArrivalHandled,
        onMemorizedClick = viewModel::onMemorizedTileClick,
        onMemorizedDismiss = viewModel::onMemorizedDismiss
    )

    if (showSettingsDialog) {
        SettingsDialog(
            onDismiss = onSettingsDismiss,
            onSaved = {
                viewModel.refreshDeck()
                onSettingsSaved()
            }
        )
    }
}

@Composable
fun CardsScreen(
    state: CardsUiState,
    onPutBack: (String) -> Unit,
    onMarkReview: (String) -> Unit,
    onMarkKnow: (String) -> Unit,
    onReviewAnswer: (String, Boolean) -> Unit,
    onCardArrivalHandled: (String) -> Unit,
    onMemorizedClick: () -> Unit,
    onMemorizedDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deck = state.cards
    val context = LocalContext.current
    val activity = remember(context) { context as? Activity }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    BackHandler {
        if (activity?.moveTaskToBack(true) != true) {
            activity?.finish()
        }
    }

    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.Top
        ) {
            SummaryColumn(
                summary = state.summary,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 280.dp),
                onMemorizedClick = onMemorizedClick
            )
            DeckContent(
                deck = deck,
                state = state,
                onPutBack = onPutBack,
                onMarkReview = onMarkReview,
                onMarkKnow = onMarkKnow,
                onReviewAnswer = onReviewAnswer,
                onCardArrivalHandled = onCardArrivalHandled,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            SummaryRow(
                summary = state.summary,
                onMemorizedClick = onMemorizedClick
            )
            Spacer(modifier = Modifier.height(20.dp))
            DeckContent(
                deck = deck,
                state = state,
                onPutBack = onPutBack,
                onMarkReview = onMarkReview,
                onMarkKnow = onMarkKnow,
                onReviewAnswer = onReviewAnswer,
                onCardArrivalHandled = onCardArrivalHandled,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }

    if (state.isMemorizedVisible) {
        MemorizedWordsDialog(
            words = state.memorizedWords,
            isLoading = state.isMemorizedLoading,
            error = state.memorizedError,
            onDismiss = onMemorizedDismiss
        )
    }
}

@Composable
private fun DeckContent(
    deck: List<CardDTO>,
    state: CardsUiState,
    onPutBack: (String) -> Unit,
    onMarkReview: (String) -> Unit,
    onMarkKnow: (String) -> Unit,
    onReviewAnswer: (String, Boolean) -> Unit,
    onCardArrivalHandled: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        when {
            deck.isEmpty() && state.isLoading -> {
                CircularProgressIndicator()
            }

            deck.isEmpty() && state.error != null -> {
                Text(
                    text = state.error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            deck.isEmpty() -> {
                EmptyDeck(Modifier.fillMaxSize())
            }

            else -> CardDeck(
                deck = deck,
                state = state,
                onPutBack = onPutBack,
                onMarkReview = onMarkReview,
                onMarkKnow = onMarkKnow,
                onReviewAnswer = onReviewAnswer,
                onCardArrivalHandled = onCardArrivalHandled
            )
        }
    }
}

@Composable
private fun SummaryRow(
    summary: DeckSummary,
    modifier: Modifier = Modifier,
    onMemorizedClick: () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryTile(
            modifier = Modifier
                .weight(1f),
            title = stringResource(id = R.string.cards_summary_remaining),
            value = summary.remaining,
            numberColor = Color(0xFFD32F2F)
        )
        SummaryTile(
            modifier = Modifier
                .weight(1f),
            title = stringResource(id = R.string.cards_summary_memorized),
            value = summary.review,
            numberColor = Color(0xFFF57C00),
            onClick = onMemorizedClick,
            showInfoIcon = true
        )
        SummaryTile(
            modifier = Modifier
                .weight(1f),
            title = stringResource(id = R.string.cards_summary_known),
            value = summary.know,
            numberColor = Color(0xFF1976D2)
        )
    }
}

@Composable
private fun SummaryColumn(
    summary: DeckSummary,
    modifier: Modifier = Modifier,
    onMemorizedClick: () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryTile(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(id = R.string.cards_summary_remaining),
            value = summary.remaining,
            numberColor = Color(0xFFD32F2F)
        )
        SummaryTile(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(id = R.string.cards_summary_memorized),
            value = summary.review,
            numberColor = Color(0xFFF57C00),
            onClick = onMemorizedClick,
            showInfoIcon = true
        )
        SummaryTile(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(id = R.string.cards_summary_known),
            value = summary.know,
            numberColor = Color(0xFF1976D2)
        )
    }
}

@Composable
private fun SummaryTile(
    modifier: Modifier,
    title: String,
    value: Int,
    numberColor: Color,
    onClick: (() -> Unit)? = null,
    showInfoIcon: Boolean = false
) {
    Column(
        modifier = modifier
            .height(96.dp)
            .background(Color.White, RoundedCornerShape(12.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Black
            )
            if (showInfoIcon) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineLarge,
                color = numberColor
            )
        }
    }
}

@Composable
private fun MemorizedWordsDialog(
    words: List<CardDTO>,
    isLoading: Boolean,
    error: String?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(id = R.string.cards_memorized_title))
        },
        text = {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                error != null -> {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                words.isEmpty() -> {
                    Text(
                        text = stringResource(id = R.string.cards_memorized_empty),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(words, key = { it.progress.id }) { card ->
                            MemorizedWordItem(card)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.cards_memorized_close))
            }
        }
    )
}

@Composable
private fun MemorizedWordItem(card: CardDTO) {
    val courseWord = card.backWord.lexeme
    val settingsWord = card.frontWord.lexeme
    val streakLabel = "(${card.progress.streak})"
    val isCourseWordLong = courseWord.length > 16
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        if (isCourseWordLong) {
            Text(
                text = courseWord,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "- $settingsWord $streakLabel",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = courseWord,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "- $settingsWord $streakLabel",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CardDeck(
    deck: List<CardDTO>,
    state: CardsUiState,
    onPutBack: (String) -> Unit,
    onMarkReview: (String) -> Unit,
    onMarkKnow: (String) -> Unit,
    onReviewAnswer: (String, Boolean) -> Unit,
    onCardArrivalHandled: (String) -> Unit,
) {
    val arrivingCards = remember(deck, state.incomingCardIds) {
        deck.filter { state.incomingCardIds.contains(it.progress.id) }
    }
    val stableDeck = remember(deck, state.incomingCardIds) {
        deck.filterNot { state.incomingCardIds.contains(it.progress.id) }
    }

    if (stableDeck.isEmpty()) {
        return
    }

    val topCard = stableDeck.first()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val cardWidth = 350.dp
    val cardHeight = 270.dp
    val isReviewCard = topCard.isReview()

    val dismissThreshold = with(density) { 20.dp.toPx() }
    val dismissTarget = with(density) { 420.dp.toPx() }
    val recycleSlideDistance = dismissTarget * 0.7f
    val putBackSettleDistance = with(density) { 28.dp.toPx() }

    val offsetX = remember(topCard.progress.id) { Animatable(0f) }
    val offsetY = remember(topCard.progress.id) { Animatable(0f) }
    val scale = remember(topCard.progress.id) { Animatable(1f) }
    val zIndex = remember(topCard.progress.id) { Animatable(1f) }
    var isAnimating by remember { mutableStateOf(false) }
    var selectionLocked by remember(topCard.progress.id) { mutableStateOf(false) }
    var reviewFeedback by remember { mutableStateOf<ReviewFeedback?>(null) }

    LaunchedEffect(topCard.progress.id) {
        offsetX.snapTo(0f)
        offsetY.snapTo(0f)
        scale.snapTo(1f)
        zIndex.snapTo(1f)
    }

    val indicatorState by remember(topCard.progress.id) {
        derivedStateOf {
            if (topCard.isReview()) {
                return@derivedStateOf Indicator(null, 0f)
            }
            val x = offsetX.value
            val y = offsetY.value
            val absX = abs(x)
            val absY = abs(y)
            val gesture = resolveGesture(
                x = x,
                y = y,
                absX = absX,
                absY = absY,
                dismissThreshold = dismissThreshold
            )
            val magnitude = max(absX, absY)
            val progress = (magnitude / dismissThreshold).coerceIn(0f, 1f)
            val alpha = if (gesture != null) 0.15f + progress * 0.85f else 0f
            Indicator(gesture, alpha)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                DeckBackgroundLayers(width = cardWidth, height = cardHeight)
                DeckBackground(deck = stableDeck, width = cardWidth, height = cardHeight)
                arrivingCards.forEach { card ->
                    ArrivingCard(
                        card = card,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        onArrivalHandled = onCardArrivalHandled
                    )
                }

                key(topCard.progress.id) {
                    val indicatorLabel = indicatorState.labelRes?.let { resId -> stringResource(resId) }
                    var cardModifier = Modifier
                        .width(cardWidth)
                        .height(cardHeight)
                        .graphicsLayer {
                            translationX = offsetX.value
                            translationY = offsetY.value
                            scaleX = scale.value
                            scaleY = scale.value
                            rotationZ = (offsetX.value / 28f).coerceIn(-12f, 12f)
                        }
                        .zIndex(zIndex.value)
                    cardModifier = cardModifier.pointerInput(topCard.progress.id) {
                        detectDragGestures(
                            onDragStart = {
                                if (isAnimating || selectionLocked) return@detectDragGestures
                                scope.launch {
                                    zIndex.stop()
                                    zIndex.snapTo(1f)
                                }
                            },
                            onDrag = { _, dragAmount ->
                                if (isAnimating || selectionLocked) return@detectDragGestures
                                val currentX = offsetX.value
                                val currentY = offsetY.value
                                scope.launch {
                                    offsetX.stop()
                                    offsetY.stop()
                                    zIndex.stop()
                                    scale.stop()
                                    offsetX.snapTo(currentX + dragAmount.x)
                                    offsetY.snapTo(currentY + dragAmount.y)
                                    scale.snapTo(1f)
                                    zIndex.snapTo(1f)
                                }
                            },
                            onDragEnd = {
                                if (isAnimating || selectionLocked) return@detectDragGestures
                                val currentX = offsetX.value
                                val currentY = offsetY.value
                                val shouldDismissLeft = currentX <= -dismissThreshold
                                val shouldDismissUp = currentY <= -dismissThreshold
                                val shouldDismissRight = currentX >= dismissThreshold
                                val shouldDismissDown = currentY >= dismissThreshold
                                val hasDismissAction =
                                    shouldDismissLeft || shouldDismissUp || shouldDismissRight || shouldDismissDown
                                if (hasDismissAction) {
                                    isAnimating = true
                                    val removeCard = shouldDismissRight || shouldDismissDown
                                    scope.launch {
                                        try {
                                            if (removeCard) {
                                                val targetX = when {
                                                    shouldDismissRight -> dismissTarget
                                                    shouldDismissLeft -> -dismissTarget
                                                    else -> currentX
                                                }
                                                val targetY = when {
                                                    shouldDismissDown -> dismissTarget
                                                    shouldDismissUp -> -dismissTarget
                                                    else -> currentY
                                                }
                                                animateOffsets(
                                                    offsetX,
                                                    offsetY,
                                                    targetX,
                                                    targetY
                                                )
                                                when {
                                                    shouldDismissRight || shouldDismissDown -> {
                                                        if (isReviewCard) {
                                                            selectionLocked = true
                                                            onReviewAnswer(topCard.progress.id, true)
                                                        } else {
                                                            when {
                                                                shouldDismissRight -> onMarkReview(topCard.progress.id)
                                                                shouldDismissDown -> onMarkKnow(topCard.progress.id)
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                val targetX =
                                                    if (shouldDismissLeft) -recycleSlideDistance else currentX
                                                val targetY =
                                                    if (shouldDismissUp) -recycleSlideDistance else currentY
                                                animatePutBack(
                                                    offsetX = offsetX,
                                                    offsetY = offsetY,
                                                    scale = scale,
                                                    zIndex = zIndex,
                                                    slideOutX = targetX,
                                                    slideOutY = targetY,
                                                    settleOffsetY = putBackSettleDistance
                                                )
                                                onPutBack(topCard.progress.id)
                                            }
                                            offsetX.snapTo(0f)
                                            offsetY.snapTo(0f)
                                            scale.snapTo(1f)
                                            zIndex.snapTo(1f)
                                        } finally {
                                            isAnimating = false
                                        }
                                    }
                                } else {
                                    isAnimating = true
                                    scope.launch {
                                        try {
                                            animateCardReturnToCenter(
                                                offsetX,
                                                offsetY,
                                                scale,
                                                zIndex
                                            )
                                        } finally {
                                            isAnimating = false
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                if (isAnimating || selectionLocked) return@detectDragGestures
                                isAnimating = true
                                scope.launch {
                                    try {
                                        animateCardReturnToCenter(
                                            offsetX,
                                            offsetY,
                                            scale,
                                            zIndex
                                        )
                                    } finally {
                                        isAnimating = false
                                    }
                                }
                            }
                        )
                    }
                    FlipCard(
                        modifier = cardModifier,
                        front = {
                            FlashCard(
                                data = topCard,
                                orientation = CardOrientation.FRONT,
                                indicatorLabel = indicatorLabel,
                                indicatorAlpha = indicatorState.alpha,
                                showIndicator = true
                            )
                        },
                        back = {
                            FlashCard(
                                data = topCard,
                                orientation = CardOrientation.BACK,
                                indicatorLabel = indicatorLabel,
                                indicatorAlpha = indicatorState.alpha,
                                showIndicator = true
                            )
                        }
                    )
                }

                state.error?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(modifier = Modifier.weight(if (isReviewCard) 1f else 2f))
            if (isReviewCard) {
                val options = remember(topCard.progress.id) {
                    (topCard.choices + topCard.backWord.lexeme)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .shuffled()
                        .take(4)
                }
                MultipleChoiceOptions(
                    options = options,
                    enabled = !selectionLocked && options.size >= 2,
                    onOptionSelected = { selected ->
                        if (selectionLocked) return@MultipleChoiceOptions
                        selectionLocked = true
                        val isCorrect = selected == topCard.backWord.lexeme
                        reviewFeedback = ReviewFeedback(
                            isCorrect = isCorrect,
                            correctAnswer = topCard.backWord.lexeme
                        )
                        scope.launch {
                            delay(1000)
                            reviewFeedback = null
                        }
                        onReviewAnswer(topCard.progress.id, isCorrect)
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        reviewFeedback?.let { feedback ->
            ReviewFeedbackOverlay(feedback = feedback)
        }
    }
}

private fun resolveGesture(
    x: Float,
    y: Float,
    absX: Float,
    absY: Float,
    dismissThreshold: Float
): GestureType? {
    val shouldDismissRight = x >= dismissThreshold
    val shouldDismissDown = y >= dismissThreshold
    val shouldDismissLeft = x <= -dismissThreshold
    val shouldDismissUp = y <= -dismissThreshold

    return when {
        shouldDismissRight -> GestureType.Review
        shouldDismissDown -> GestureType.Know
        shouldDismissLeft || shouldDismissUp -> GestureType.PutBack
        absX == 0f && absY == 0f -> null
        absX > absY -> if (x >= 0f) GestureType.Review else GestureType.PutBack
        else -> if (y >= 0f) GestureType.Know else GestureType.PutBack
    }
}

private enum class GestureType { Review, PutBack, Know }

private data class Indicator(
    val gesture: GestureType?,
    val alpha: Float
) {
    val labelRes: Int?
        get() = when (gesture) {
            GestureType.Review -> R.string.cards_indicator_learnt
            GestureType.PutBack -> R.string.cards_indicator_put_back
            GestureType.Know -> R.string.cards_indicator_skip
            null -> null
        }
}

private data class ReviewFeedback(
    val isCorrect: Boolean,
    val correctAnswer: String
)

@Composable
private fun ReviewFeedbackOverlay(feedback: ReviewFeedback) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val circleColor = if (feedback.isCorrect) Color(0xFF2E7D32) else Color(0xFFC62828)
            val icon = if (feedback.isCorrect) Icons.Filled.Check else Icons.Filled.Close
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(circleColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
            if (!feedback.isCorrect) {
                Text(
                    text = stringResource(id = R.string.cards_correct_answer, feedback.correctAnswer),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DeckBackgroundLayers(
    width: Dp,
    height: Dp
) {
    val layerSpecs = listOf(
        Triple(-12.dp, -10.dp, 0.18f),
        Triple(-8.dp, -7.dp, 0.12f),
        Triple(-4.dp, -4.dp, 0.08f)
    )

    layerSpecs.forEach { (offsetX, offsetY, alpha) ->
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .offset(x = offsetX, y = offsetY)
                .graphicsLayer { shadowElevation = 6.dp.toPx() }
                .background(Color.White, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(width)
                    .height(height)
                    .background(
                        Color.White.copy(alpha = alpha),
                        RoundedCornerShape(12.dp)
                    )
            )
        }
    }
}

@Composable
private fun MultipleChoiceOptions(
    options: List<String>,
    enabled: Boolean,
    onOptionSelected: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(id = R.string.cards_review_prompt),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        options.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { choice ->
                    Button(
                        onClick = { onOptionSelected(choice) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        enabled = enabled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE0E0E0),
                            contentColor = Color.Black,
                            disabledContainerColor = Color(0xFFEEEEEE),
                            disabledContentColor = Color.Gray
                        )
                    ) {
                        Text(
                            text = choice,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DeckBackground(
    deck: List<CardDTO>,
    width: Dp,
    height: Dp
) {
    val behindCards = deck.drop(1).take(2).reversed()
    behindCards.forEach { card ->
        Box(
            modifier = Modifier
                .width(width)
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            FlashCard(
                data = card,
                orientation = CardOrientation.FRONT
            )
        }
    }
}

@Composable
private fun EmptyDeck(modifier: Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(id = R.string.cards_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(id = R.string.cards_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private suspend fun animateOffsets(
    offsetX: Animatable<Float, AnimationVector1D>,
    offsetY: Animatable<Float, AnimationVector1D>,
    targetX: Float,
    targetY: Float
) {
    coroutineScope {
        launch { offsetX.animateTo(targetX, tween(durationMillis = 220)) }
        launch { offsetY.animateTo(targetY, tween(durationMillis = 220)) }
    }
}

private suspend fun animatePutBack(
    offsetX: Animatable<Float, AnimationVector1D>,
    offsetY: Animatable<Float, AnimationVector1D>,
    scale: Animatable<Float, AnimationVector1D>,
    zIndex: Animatable<Float, AnimationVector1D>,
    slideOutX: Float,
    slideOutY: Float,
    settleOffsetY: Float
) {
    scale.stop()
    zIndex.stop()
    coroutineScope {
        launch { offsetX.animateTo(slideOutX, tween(durationMillis = 160)) }
        launch { offsetY.animateTo(slideOutY, tween(durationMillis = 160)) }
    }
    coroutineScope {
        launch { scale.animateTo(0.94f, tween(durationMillis = 200)) }
        launch { offsetX.animateTo(0f, tween(durationMillis = 240)) }
        launch { offsetY.animateTo(settleOffsetY, tween(durationMillis = 240)) }
        launch { zIndex.animateTo(-1f, tween(durationMillis = 200)) }
    }
    coroutineScope {
        launch { offsetY.animateTo(settleOffsetY * 0.6f, tween(durationMillis = 160)) }
        launch { scale.animateTo(0.9f, tween(durationMillis = 160)) }
        launch { zIndex.animateTo(-0.6f, tween(durationMillis = 160)) }
    }
}

private suspend fun animateCardReturnToCenter(
    offsetX: Animatable<Float, AnimationVector1D>,
    offsetY: Animatable<Float, AnimationVector1D>,
    scale: Animatable<Float, AnimationVector1D>,
    zIndex: Animatable<Float, AnimationVector1D>
) {
    coroutineScope {
        launch { offsetX.animateTo(0f, tween(durationMillis = 220)) }
        launch { offsetY.animateTo(0f, tween(durationMillis = 220)) }
        launch { scale.animateTo(1f, tween(durationMillis = 220)) }
        launch { zIndex.animateTo(1f, tween(durationMillis = 220)) }
    }
}

@Composable
private fun ArrivingCard(
    card: CardDTO,
    cardWidth: Dp,
    cardHeight: Dp,
    onArrivalHandled: (String) -> Unit
) {
    val density = LocalDensity.current
    val arrivalDistance = with(density) { 480.dp.toPx() }
    val settleDistance = with(density) { 28.dp.toPx() }

    val offsetY = remember { Animatable(-arrivalDistance) }
    val scale = remember { Animatable(1f) }

    LaunchedEffect(card.progress.id) {
        offsetY.animateTo(
            targetValue = settleDistance,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
        onArrivalHandled(card.progress.id)
    }

    Box(
        modifier = Modifier
            .width(cardWidth)
            .height(cardHeight)
            .graphicsLayer {
                translationY = offsetY.value
                scaleX = scale.value
                scaleY = scale.value
            }
            .zIndex(-1f)
    ) {
        FlashCard(
            data = card,
            orientation = CardOrientation.FRONT
        )
    }
}
