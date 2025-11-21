package com.ezla.vocabulary.ui.menu

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.ezla.vocabulary.R
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.ui.CourseTopBarFlags
import com.ezla.vocabulary.ui.Routes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Menu(
    navController: NavHostController,
    route: String,
    onSettingsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    courseFlags: CourseTopBarFlags? = null,
    courseLevel: Level? = null,
) {
    var topMenuExpanded by remember { mutableStateOf(false) }
    val showSettings = route == Routes.Card
    val showCourseFlags = route == Routes.Card && courseFlags != null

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
            }

        }
    )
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
