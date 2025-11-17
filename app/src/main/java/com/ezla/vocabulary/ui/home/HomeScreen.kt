package com.ezla.vocabulary.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ezla.vocabulary.R
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.entity.LanguageEntity
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeRoute(
    onContinueCourse: () -> Unit,
    onNewCourse: () -> Unit,
    onNavigateToCards: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.NavigateToCards -> onNavigateToCards(event.curriculumId)
            }
        }
    }

    HomeScreen(
        state = state,
        onContinueCourse = onContinueCourse,
        onNewCourse = onNewCourse,
        onCourseSelected = viewModel::onCourseSelected
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onContinueCourse: () -> Unit,
    onNewCourse: () -> Unit,
    onCourseSelected: (CourseEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val scrollState = rememberScrollState()
    val reviewColor = MaterialTheme.colorScheme.tertiary
    val knownColor = MaterialTheme.colorScheme.secondary
    val screenHeight =
        LocalConfiguration.current.screenHeightDp.dp //LocalWindowInfo.current.containerSize.height.dp
    val chartHeight = (screenHeight / 4f).coerceAtLeast(140.dp)
    val weeksProgress = state.progress
    val courseListHeight = (screenHeight / 3f).coerceAtLeast(220.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.home_progress_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                HomeProgressChart(
                    data = weeksProgress,
                    knownColor = knownColor,
                    reviewColor = reviewColor,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        HomeActionButtons(
            activeCurriculum = state.activeCurriculum,
            activeLanguage = state.activeCurriculum?.languageCode
                ?.lowercase(Locale.ROOT)
                ?.let { code -> state.languages[code] },
            onContinueCourse = onContinueCourse,
            onNewCourse = onNewCourse
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(courseListHeight),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 0.dp
        ) {
            val hasAnyCourse = state.courses.isNotEmpty()
            val inactiveCourses = state.courses.filterNot { it.active }
            when {
                !hasAnyCourse -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(id = R.string.home_courses_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                inactiveCourses.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(id = R.string.home_courses_inactive_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    val languageMap = state.languages
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        val grouped = inactiveCourses
                            .groupBy { it.languageCode.lowercase(Locale.ROOT) }
                            .entries
                            .sortedBy { entry ->
                                languageMap[entry.key]?.name ?: entry.key
                            }
                        itemsIndexed(
                            grouped,
                            key = { _, item -> item.key }
                        ) { groupIndex, entry ->
                            LanguageCourseGroup(
                                language = languageMap[entry.key],
                                courses = entry.value.sortedBy { it.level.name },
                                onCourseSelected = onCourseSelected
                            )
                            if (groupIndex < grouped.lastIndex) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeProgressChart(
    data: List<HomeDailyProgress>,
    knownColor: Color,
    reviewColor: Color,
    modifier: Modifier = Modifier
) {

    val today = remember { LocalDate.now() }
    val availableBars = data.filter { it.total > 0 }
    val maxValue = availableBars.maxOfOrNull { it.total } ?: 0
    val safeMax = maxOf(maxValue, 1)

    BoxWithConstraints(modifier = modifier) {
        val chartHeight = maxHeight
        val labelHeight = 24.dp
        val barAreaHeight = (chartHeight - labelHeight).coerceAtLeast(0.dp)
        Row(
            modifier = Modifier
                .fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEach { day ->
                val reviewFraction =
                    if (day.reviewCount > 0) day.reviewCount / safeMax.toFloat() else 0f
                val knownFraction =
                    if (day.knownCount > 0) day.knownCount / safeMax.toFloat() else 0f
                val hasData = reviewFraction > 0f || knownFraction > 0f

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barAreaHeight)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            if (reviewFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(barAreaHeight * reviewFraction)
                                        .background(reviewColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.reviewCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            if (knownFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(barAreaHeight * knownFraction)
                                        .background(knownColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.knownCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            if (!hasData) {
                                Spacer(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val labelColor =
                        if (day.date == today) Color.Red else MaterialTheme.colorScheme.onSurface
                    val dayLabel = day.date.dayOfWeek
                        .getDisplayName(TextStyle.SHORT, Locale.getDefault())
                        .take(1)
                        .uppercase(Locale.getDefault())
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = labelColor
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeActionButtons(
    activeCurriculum: CourseEntity?,
    activeLanguage: LanguageEntity?,
    onContinueCourse: () -> Unit,
    onNewCourse: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val primaryLabel = activeCurriculum?.let {
            stringResource(id = R.string.home_button_continue_label, it.level)
        } ?: stringResource(id = R.string.home_button_new_course)
        if (activeCurriculum != null) {
            val flag = activeLanguage?.toFlagEmoji()
            Button(
                onClick = onContinueCourse,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (flag != null) {
                        Text(
                            text = flag,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Button(
                onClick = onNewCourse,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Text(text = stringResource(id = R.string.home_button_new_course))
            }
        } else {
            Button(
                onClick = onNewCourse,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(text = primaryLabel)
                }
            }
        }
    }
}

@Composable
private fun LanguageCourseGroup(
    language: LanguageEntity?,
    courses: List<CourseEntity>,
    onCourseSelected: (CourseEntity) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            language?.toFlagEmoji()?.let { flag ->
                Text(
                    text = flag,
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Text(
                text = language?.name ?: courses.firstOrNull()?.languageCode ?: "",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            courses.forEachIndexed { index, course ->
                LanguageCourseRow(
                    course = course,
                    onClick = { onCourseSelected(course) }
                )
                if (index < courses.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageCourseRow(
    course: CourseEntity,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(72.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(8.dp)
                )
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = course.level.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "${course.level.name} - ${course.frequencyTier.name}",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
