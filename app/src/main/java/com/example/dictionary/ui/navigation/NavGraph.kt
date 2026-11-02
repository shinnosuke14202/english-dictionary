package com.example.dictionary.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.dictionary.ui.screens.search.SearchScreen
import com.example.dictionary.ui.screens.bookmark.BookmarkScreen
import com.example.dictionary.ui.screens.history.HistoryScreen
import com.example.dictionary.ui.screens.detail.DetailScreen
import com.example.dictionary.ui.screens.flashcard.FlashcardScreen
import com.example.dictionary.ui.screens.flashcard.StudySessionScreen
import com.example.dictionary.ui.screens.flashcard.QuizScreen
import com.example.dictionary.ui.screens.flashcard.MatchGameScreen
import com.example.dictionary.ui.screens.settings.SettingsScreen
import com.example.dictionary.ui.theme.Primary

@Composable
fun AppNavigation(navController: NavHostController) {
    val bottomNavItems = listOf(
        Screen.Search,
        Screen.Bookmark,
        Screen.Flashcards,
        Screen.History,
        Screen.Settings
    )

    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route

            if (bottomNavItems.any { it.route == currentRoute }) {
                NavigationBar(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon!!, contentDescription = screen.title) },
                            label = { Text(screen.title) },
                            selected = currentRoute == screen.route,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                selectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                indicatorColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                unselectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            ),
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Search.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Search.route) { SearchScreen(navController) }
            composable(Screen.Bookmark.route) { BookmarkScreen(navController) }
            composable(Screen.Flashcards.route) { FlashcardScreen(navController) }
            composable(Screen.History.route) { HistoryScreen(navController) }
            composable(Screen.Settings.route) { SettingsScreen(navController) }
            composable(Screen.StudySession.route) { backStackEntry ->
                val mode = backStackEntry.arguments?.getString("mode") ?: "due"
                StudySessionScreen(mode, navController)
            }
            composable(Screen.Quiz.route) { QuizScreen(navController) }
            composable(Screen.MatchGame.route) { MatchGameScreen(navController) }
            composable(Screen.FillInBlankQuiz.route) { com.example.dictionary.ui.screens.flashcard.FillInBlankQuizScreen(navController) }
            composable(Screen.Detail.route) { backStackEntry ->
                val wordTitle = backStackEntry.arguments?.getString("wordTitle") ?: ""
                DetailScreen(wordTitle, navController)
            }
        }
    }
}
