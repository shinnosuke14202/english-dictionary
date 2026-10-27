package com.example.dictionary.ui.screens.search

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.dictionary.data.local.AppDatabase
import com.example.dictionary.data.local.word.WordRepository
import com.example.dictionary.features.word.WordViewModel
import com.example.dictionary.features.word.WordViewModelFactory
import com.example.dictionary.model.Word
import com.example.dictionary.network.DictionarySite
import com.example.dictionary.ui.components.AppCard
import com.example.dictionary.ui.components.AppSearchBar
import com.example.dictionary.ui.navigation.Screen
import com.example.dictionary.utils.HISTORY_LIST
import com.example.dictionary.utils.HISTORY_PREFS
import com.example.dictionary.utils.UiState

@Composable
fun SearchScreen(navController: NavHostController) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val wordRepository = remember { WordRepository(db.wordDao()) }
    val dictionarySite = remember { DictionarySite(context) }
    val viewModel: WordViewModel = viewModel(
        factory = WordViewModelFactory(dictionarySite, wordRepository)
    )

    var query by remember { mutableStateOf("") }
    var showSuggestions by remember { mutableStateOf(false) }
    val wordUiState by viewModel.wordUiState.collectAsState()
    val suggestUiState by viewModel.suggestUiState.collectAsState()

    fun performSearch(word: String) {
        viewModel.getWordMeaning(word)
        showSuggestions = false
        addToHistory(context, word)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .statusBarsPadding()
    ) {
        Text(
            text = "Vocabulary",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "What word are we learning today?",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        AppSearchBar(
            query = query,
            onQueryChange = {
                query = it
                showSuggestions = true
                viewModel.getWordSuggestion(it)
            },
            onSearch = { performSearch(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = wordUiState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Success -> {
                    val words = state.data
                    if (words.isNotEmpty()) {
                        WordResultList(words) { word ->
                            navController.navigate(Screen.Detail.createRoute(word.title))
                        }
                    } else {
                        EmptyState()
                    }
                }
                is UiState.Error -> {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
            }

            // Suggestions popup
            if (showSuggestions && query.isNotEmpty() && suggestUiState is UiState.Success) {
                val suggestions = (suggestUiState as UiState.Success<List<String>>).data
                if (suggestions.isNotEmpty()) {
                    AppCard(
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Column {
                            suggestions.take(5).forEach { suggestion ->
                                Text(
                                    text = suggestion,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            query = suggestion
                                            performSearch(suggestion)
                                        }
                                        .padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun addToHistory(context: Context, title: String) {
    val sharedPreferences = context.getSharedPreferences(HISTORY_PREFS, Context.MODE_PRIVATE)
    val history = sharedPreferences.getString(HISTORY_LIST, "") ?: ""
    val historyItems = history.split(",").filter { it.isNotBlank() }.toMutableList()
    
    // Avoid duplicates and keep newest first
    historyItems.remove(title)
    historyItems.add(0, title)
    
    // Limit history size if needed (e.g., 100 items)
    val limitedHistory = if (historyItems.size > 100) historyItems.take(100) else historyItems
    
    sharedPreferences.edit().putString(HISTORY_LIST, limitedHistory.joinToString(",")).apply()
}

@Composable
fun WordResultList(words: List<Word>, onWordClick: (Word) -> Unit) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.animateContentSize()
    ) {
        items(words) { word ->
            AppCard(onClick = { onWordClick(word) }) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = word.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = word.type,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = word.meaning,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Search for a word to see its meaning", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
    }
}
