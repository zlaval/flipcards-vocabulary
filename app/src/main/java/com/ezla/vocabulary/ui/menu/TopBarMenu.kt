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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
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
    currentCourseId: String? = null
) {
    var topMenuExpanded by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val showSettings = route == Routes.Card
    val showCourseFlags = route == Routes.Card && courseFlags != null
    val menuState by viewModel.uiState.collectAsState()

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(stringResource(R.string.delete_course_confirmation_title)) },
            text = { Text(stringResource(R.string.delete_course_confirmation_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val targetId = currentCourseId ?: menuState.activeCourseId
                        if (targetId != null) {
                            viewModel.deleteCourse(targetId)
                        }
                        showDeleteConfirmation = false
                    }
                ) {
                    Text(stringResource(R.string.delete_course_button), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            }
        )
    }

    if (showImportDialog) {
        ImportCustomDictionaryDialog(
            onDismiss = { showImportDialog = false },
            onImport = viewModel::onImportCsv,
            courses = menuState.courses.filter { it.level == Level.CUS },
            importStatus = menuState.importStatus,
            onResetStatus = viewModel::resetImportStatus
        )
    }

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
                        text = if (level == Level.CUS && currentCourseId != null) {
                            menuState.courses.find { it.id == currentCourseId }?.customName ?: level.name
                        } else {
                            level.name
                        },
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

                DropdownMenuItem(
                    text = {
                        Text(text = stringResource(id = R.string.menu_custom_directory))
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        topMenuExpanded = false
                        showImportDialog = true
                    }
                )

                HorizontalDivider()

                if (route == Routes.Card) {
                    DropdownMenuItem(
                        text = {
                            Text(text = stringResource(id = R.string.menu_delete_course), color = MaterialTheme.colorScheme.error)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            topMenuExpanded = false
                            showDeleteConfirmation = true
                        }
                    )

                    HorizontalDivider()
                }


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
                is MenuEvent.NavigateHome -> {
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.Home) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportCustomDictionaryDialog(
    onDismiss: () -> Unit,
    onImport: (Uri, String) -> Unit,
    courses: List<CourseEntity>,
    importStatus: ImportStatus,
    onResetStatus: () -> Unit
) {
    var collectionName by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && collectionName.isNotBlank()) {
            onImport(uri, collectionName)
        }
    }

    if (importStatus == ImportStatus.Success) {
        AlertDialog(
            onDismissRequest = {
                onResetStatus()
                onDismiss()
            },
            confirmButton = {
                TextButton(onClick = {
                    onResetStatus()
                    onDismiss()
                }) {
                    Text("OK")
                }
            },
            title = { Text(stringResource(R.string.import_success)) },
            text = { Text(stringResource(R.string.import_success)) }
        )
        return
    }

    if (importStatus == ImportStatus.Error) {
        AlertDialog(
            onDismissRequest = { onResetStatus() },
            confirmButton = {
                TextButton(onClick = { onResetStatus() }) {
                    Text("OK")
                }
            },
            title = { Text(stringResource(R.string.import_error)) },
            text = { Text(stringResource(R.string.import_error)) }
        )
        return
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            modifier = Modifier.widthIn(min = 280.dp, max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.import_csv_title),
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    text = stringResource(id = R.string.import_csv_description),
                    style = MaterialTheme.typography.bodyMedium
                )

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = collectionName,
                        onValueChange = { collectionName = it; expanded = true },
                        label = { Text("Collection Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable, true),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                    )

                    if (courses.isNotEmpty()) {
                        val filteredCourses = courses.filter { it.customName?.contains(collectionName, ignoreCase = true) == true || collectionName.isEmpty() }.distinctBy { it.customName }
                        if (filteredCourses.isNotEmpty()) {
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                filteredCourses.forEach { course ->
                                    DropdownMenuItem(text = { Text(course.customName ?: "CUS") }, onClick = {
                                        collectionName = course.customName ?: "CUS"
                                        expanded = false
                                    })
                                }
                            }
                        }
                    }
                }

                androidx.compose.material3.Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(id = R.string.import_csv_header),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                        Text(
                            text = stringResource(id = R.string.import_csv_example_1),
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                        Text(
                            text = stringResource(id = R.string.import_csv_example_2),
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.settings_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = { launcher.launch("text/*") },
                        enabled = importStatus != ImportStatus.Loading && collectionName.isNotBlank()
                    ) {
                        if (importStatus == ImportStatus.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        } else {
                            Text(stringResource(R.string.import_csv_button))
                        }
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

                grouped.forEach { entry ->
                    val language = state.languages[entry.key]
                    LanguageCourseList(
                        language = language,
                        courses = entry.value.sortedBy { it.level.name },
                        onCourseSelected = onCourseSelected
                    )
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
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 8.dp)
        ) {
            courses.sortedBy { it.level.name }.forEach { course ->
                val isActive = course.active
                val containerColor =
                    if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent
                val contentColor =
                    if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(containerColor, RoundedCornerShape(10.dp))
                        .clickable { onCourseSelected(course) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = course.customName ?: course.level.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor
                    )
                }
            }
        }
    }
}
