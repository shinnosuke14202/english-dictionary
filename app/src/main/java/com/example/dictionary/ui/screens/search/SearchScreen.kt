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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.dictionary.utils.TtsHelper
import com.example.dictionary.utils.UiState

data class WordOfTheDayItem(
    val word: String,
    val type: String,
    val ipa: String,
    val meaning: String,
    val example: String
)

val CURATED_WORDS_OF_DAY = listOf(
    WordOfTheDayItem("serendipity", "noun", "/ˌser.ənˈdɪp.ə.ti/", "The occurrence of events by chance in a happy or beneficial way.", "Finding this dictionary app was pure serendipity!"),
    WordOfTheDayItem("eloquent", "adjective", "/ˈel.ə.kwənt/", "Fluent or persuasive in speaking or writing.", "She gave an eloquent speech that moved the audience."),
    WordOfTheDayItem("resilience", "noun", "/rɪˈzɪl.jəns/", "The capacity to withstand or recover quickly from difficulties.", "Her resilience helped her overcome every obstacle."),
    WordOfTheDayItem("ephemeral", "adjective", "/ɪˈfem.ər.əl/", "Lasting for a very short time; fleeting.", "Fame in the digital age can be quite ephemeral."),
    WordOfTheDayItem("quintessential", "adjective", "/ˌkwɪn.təˈsen.ʃəl/", "Representing the most perfect or typical example of a quality or class.", "He is the quintessential gentleman."),
    WordOfTheDayItem("ubiquitous", "adjective", "/juːˈbɪk.wə.təs/", "Present, appearing, or found everywhere.", "Smartphones have become ubiquitous in modern society.")
)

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

    var wordOfDayIndex by remember { mutableIntStateOf((System.currentTimeMillis() / (1000 * 60 * 60 * 24) % CURATED_WORDS_OF_DAY.size).toInt()) }
    val currentWordOfDay = CURATED_WORDS_OF_DAY[wordOfDayIndex]
    val ttsHelper = remember { TtsHelper(context) }

    DisposableEffect(Unit) {
        onDispose { ttsHelper.shutdown() }
    }

    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    fun performSearch(word: String) {
        keyboardController?.hide()
        focusManager.clearFocus()
        viewModel.getWordMeaning(word)
        showSuggestions = false
        addToHistory(context, word)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .statusBarsPadding()
    ) {
        AppSearchBar(
            query = query,
            onQueryChange = {
                query = it
                if (it.isBlank()) {
                    showSuggestions = false
                } else {
                    showSuggestions = true
                    viewModel.getWordSuggestion(it)
                }
            },
            onSearch = { performSearch(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            if (query.isBlank()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    WordOfTheDayBanner(
                        item = currentWordOfDay,
                        onSpeak = { ttsHelper.speak(currentWordOfDay.word) },
                        onShuffle = {
                            wordOfDayIndex = (wordOfDayIndex + 1) % CURATED_WORDS_OF_DAY.size
                        },
                        onClick = {
                            navController.navigate(Screen.Detail.createRoute(currentWordOfDay.word))
                        }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    EmptyState()
                }
            } else {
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
                            Column(modifier = Modifier.fillMaxSize()) {
                                WordOfTheDayBanner(
                                    item = currentWordOfDay,
                                    onSpeak = { ttsHelper.speak(currentWordOfDay.word) },
                                    onShuffle = {
                                        wordOfDayIndex = (wordOfDayIndex + 1) % CURATED_WORDS_OF_DAY.size
                                    },
                                    onClick = {
                                        navController.navigate(Screen.Detail.createRoute(currentWordOfDay.word))
                                    }
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                EmptyState()
                            }
                        }
                    }
                    is UiState.Error -> {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                    }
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

@Composable
fun WordOfTheDayBanner(
    item: WordOfTheDayItem,
    onSpeak: () -> Unit,
    onShuffle: () -> Unit,
    onClick: () -> Unit
) {
    AppCard(
        onClick = onClick,
        backgroundColor = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "WORD OF THE DAY",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(onClick = onShuffle, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Discover Another Word",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.word,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.type,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontStyle = FontStyle.Italic
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.ipa,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                FilledTonalIconButton(onClick = onSpeak) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Pronounce")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = item.meaning,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "“${item.example}”",
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
            )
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = word.type,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "• ${word.source}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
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
