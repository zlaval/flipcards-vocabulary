package com.ezla.vocabulary.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ezla.vocabulary.data.entity.Level
import com.ezla.vocabulary.ui.card.CardsRoute
import com.ezla.vocabulary.ui.course.CourseRoute
import com.ezla.vocabulary.ui.home.HomeRoute
import com.ezla.vocabulary.ui.menu.Menu
import com.ezla.vocabulary.analytics.AnalyticsManager
import com.ezla.vocabulary.ui.profile.ProfileDialog
import com.ezla.vocabulary.ui.wordbank.WordBankRoute

data class CourseTopBarFlags(
    val settingsFlag: String?,
    val courseFlag: String?,
)

object Routes {
    const val Home = "home"
    const val Course = "course"
    const val Card = "card"

    const val WordBank = "wordbank"

    const val NavCourseId = "courseId"

    fun cardRoute(courseId: String? = null): String {
        return if (courseId.isNullOrBlank()) {
            Card
        } else {
            "${Card}?$NavCourseId=$courseId"
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNav(
    navController: NavHostController = rememberNavController(),
    analyticsManager: AnalyticsManager
) {

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val normalizedRoute = currentRoute?.substringBefore("?") ?: ""
    val currentCourseId = navBackStackEntry?.arguments?.getString(Routes.NavCourseId)

    var showSettingsDialog by remember { mutableStateOf(false) }
    var cardsTopBarFlags by remember { mutableStateOf<CourseTopBarFlags?>(null) }
    var courseTopBarLevel by remember { mutableStateOf<Level?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var profileRefreshTrigger by remember { mutableStateOf(0) }
    if (normalizedRoute != Routes.Card && cardsTopBarFlags != null) {
        cardsTopBarFlags = null
    }
    if (normalizedRoute != Routes.Course && normalizedRoute != Routes.Card && courseTopBarLevel != null) {
        courseTopBarLevel = null
    }

    LaunchedEffect(normalizedRoute) {
        normalizedRoute?.let {
            analyticsManager.trackScreenView(it)
        }
    }

    Scaffold(
        topBar = {
            Menu(
                navController = navController,
                route = normalizedRoute,
                onSettingsClick = { showSettingsDialog = true },
                onProfileClick = { showProfileDialog = true },
                courseFlags = if (normalizedRoute == Routes.Card) cardsTopBarFlags else null,
                courseLevel = if (normalizedRoute == Routes.Course || normalizedRoute == Routes.Card) courseTopBarLevel else null,
                currentCourseId = currentCourseId
            )
        }
    ) { paddingValues ->
        if (showProfileDialog) {
            ProfileDialog(
                onDismiss = { showProfileDialog = false },
                onSaved = {
                    showProfileDialog = false
                    profileRefreshTrigger++
                }
            )
        }

        NavHost(
            navController = navController,
            startDestination = Routes.Home,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            composable(route = Routes.Home) {
                HomeRoute(
                    onContinueCourse = {
                        navController.navigate(Routes.cardRoute()) {
                            launchSingleTop = true
                        }
                    },
                    onNewCourse = {
                        navController.navigate(Routes.Course) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToCards = { courseId ->
                        navController.navigate(Routes.cardRoute(courseId)) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(route = Routes.Course) {
                CourseRoute(
                    onStart = {
                        navController.navigate(Routes.cardRoute()) {
                            launchSingleTop = true
                        }
                    },
                    onLevelChanged = { courseTopBarLevel = it }
                )
            }
            composable(
                route = "${Routes.Card}?${Routes.NavCourseId}={${Routes.NavCourseId}}",
                arguments = listOf(
                    navArgument(Routes.NavCourseId) {
                        nullable = true
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val passedCourseId = backStackEntry.arguments
                    ?.getString(Routes.NavCourseId)
                    ?.takeIf { it.isNotBlank() }
                CardsRoute(
                    activeCourseId = passedCourseId,
                    showSettingsDialog = showSettingsDialog,
                    onSettingsDismiss = { showSettingsDialog = false },
                    onSettingsSaved = {
                        showSettingsDialog = false
                    },
                    profileRefreshTrigger = profileRefreshTrigger,
                    onTopBarFlagsChanged = { cardsTopBarFlags = it },
                    onTopBarLevelChanged = { courseTopBarLevel = it }
                )
            }
            composable(route = Routes.WordBank) {
                WordBankRoute(
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

