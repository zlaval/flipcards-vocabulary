package com.ezla.vocabulary.ui.menu

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ezla.vocabulary.R
import com.ezla.vocabulary.data.entity.CourseEntity
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.data.entity.LanguageEntity
import com.ezla.vocabulary.ui.CourseTopBarFlags
import com.ezla.vocabulary.ui.Routes
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Menu(
    navController: NavHostController,
    route: String,
    onSettingsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    courseFlags: CourseTopBarFlags? = null,
    courseLevel: Level? = null,
    viewModel: MenuViewModel = hiltViewModel(),
) {
    var topMenuExpanded by remember { mutableStateOf(false) }
    val showSettings = route == Routes.Card
    val showCourseFlags = route == Routes.Card && courseFlags != null
    val menuState by viewModel.uiState.collectAsState()

    CenterAlignedTopAppBar(
        title = {
            if (showCourseFlags) {
                CourseFlagsTitle(courseFlags)
            } else {
                Text("")
            }
        },
        navigationIcon = {
            Image(
                painter = painterResource(id = R.drawable.header),
                contentDescription = null,
                modifier = Modifier.height(32.dp)
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        actions = {
            courseLevel?.let { level ->
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .offset(x = (-6).dp)
                        .background(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = level.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            IconButton(
                onClick = { topMenuExpanded = true },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(id = R.string.menu_settings),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            DropdownMenu(
                expanded = topMenuExpanded,
                onDismissRequest = { topMenuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(text = stringResource(id = R.string.menu_home))
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        topMenuExpanded = false
                        navController.navigate(Routes.Home) {
                            popUpTo(Routes.Home) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )

                if (showSettings) {
                    DropdownMenuItem(
                        text = {
                            Text(text = stringResource(id = R.string.menu_settings))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            topMenuExpanded = false
                            onSettingsClick()
                        }
                    )
                }

                DropdownMenuItem(
                    text = {
                        Text(text = stringResource(id = R.string.menu_profile))
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        topMenuExpanded = false
                        onProfileClick()
                    }
                )

                HorizontalDivider()

                DropdownMenuItem(
                    text = {
                        Text(text = stringResource(id = R.string.menu_dictionary))
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        topMenuExpanded = false
                        navController.navigate(Routes.WordBank)
                    }
                )

                HorizontalDivider()
                CoursePickerMenu(
                    state = menuState,
                    onCourseSelected = { course ->
                        topMenuExpanded = false
                        viewModel.onCourseSelected(course)
                    }
                )
            }

        }
    )

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is MenuEvent.NavigateToCourse -> {
                    navController.navigate(Routes.cardRoute(event.courseId)) {
                        launchSingleTop = true
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseFlagsTitle(flags: CourseTopBarFlags) {
    val hasBase = flags.settingsFlag != null
    val hasOverlay = flags.courseFlag != null
    if (!hasBase && !hasOverlay) {
        Text("")
        return
    }
    Box(
        modifier = Modifier
            .height(30.dp)
            .width(50.dp),
           // .background(Color.Gray)
           // .border(1.dp,Color.Gray, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        flags.settingsFlag?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.Unspecified,
                modifier = Modifier.align(Alignment.Center)
                    .offset(x=(-8).dp,y = (3).dp)
            )
        }
        flags.courseFlag?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 8.dp, y = (-3).dp),
                color = Color.Unspecified
            )
        }
    }
}

@Composable
private fun CoursePickerMenu(
    state: MenuUiState,
    onCourseSelected: (CourseEntity) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(id = R.string.menu_courses),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        when {
            state.isLoading -> {
                Text(
                    text = stringResource(id = R.string.menu_courses_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            state.courses.isEmpty() -> {
                Text(
                    text = stringResource(id = R.string.menu_courses_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
                val grouped = state.courses
                    .groupBy { it.languageCode.lowercase(Locale.ROOT) }
                    .entries
                    .sortedBy { entry -> state.languages[entry.key]?.name ?: entry.key }

                grouped.forEachIndexed { index, entry ->
                    val language = state.languages[entry.key]
                    LanguageCourseList(
                        language = language,
                        courses = entry.value.sortedBy { it.level.name },
                        onCourseSelected = onCourseSelected
                    )
                    if (index < grouped.lastIndex) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageCourseList(
    language: LanguageEntity?,
    courses: List<CourseEntity>,
    onCourseSelected: (CourseEntity) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val flag = language?.toFlagEmoji().orEmpty()
        val name = language?.name ?: courses.firstOrNull()?.languageCode ?: ""
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (flag.isNotBlank()) {
                Text(text = flag, style = MaterialTheme.typography.bodyLarge)
            }
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 6.dp)
        ) {
            courses.forEach { course ->
                val isActive = course.active
                val containerColor =
                    if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                val contentColor =
                    if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                Box(
                    modifier = Modifier
                        .background(containerColor, RoundedCornerShape(10.dp))
                        .border(
                            width = 1.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(
                                alpha = 0.6f
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onCourseSelected(course) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = course.level.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor
                    )
                }
            }
        }
    }
}
