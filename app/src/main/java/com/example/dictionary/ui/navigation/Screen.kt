package com.example.dictionary.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector? = null) {
    object Search : Screen("search", "Search", Icons.Default.Home)
    object Bookmark : Screen("bookmark", "Bookmark", Icons.Default.Star)
    object Flashcards : Screen("flashcards", "Study", Icons.Default.School)
    object History : Screen("history", "History", Icons.Default.History)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    object Detail : Screen("detail/{wordTitle}", "Detail") {
        fun createRoute(wordTitle: String) = "detail/$wordTitle"
    }
    object StudySession : Screen("study_session/{mode}", "Study Session") {
        fun createRoute(mode: String) = "study_session/$mode"
    }
    object Quiz : Screen("quiz", "Quiz")
    object MatchGame : Screen("match_game", "Word Match")
    object FillInBlankQuiz : Screen("fill_in_blank_quiz", "Sentence Quiz")
}
