package com.example.dictionary.ui.screens.history

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.dictionary.data.local.AppDatabase
import com.example.dictionary.data.local.word.FlashcardRepository
import com.example.dictionary.features.flashcard.FlashcardViewModel
import com.example.dictionary.features.flashcard.FlashcardViewModelFactory
import com.example.dictionary.network.DictionarySite
import com.example.dictionary.ui.components.AppCard
import com.example.dictionary.ui.navigation.Screen
import com.example.dictionary.utils.HISTORY_LIST
import com.example.dictionary.utils.HISTORY_PREFS
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(navController: NavHostController) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val flashcardRepository = remember { FlashcardRepository(db.flashcardDao()) }
    val dictionarySite = remember { DictionarySite(context) }
    val flashcardViewModel: FlashcardViewModel = viewModel(
        factory = FlashcardViewModelFactory(flashcardRepository, dictionarySite)
    )

    val isProcessing by flashcardViewModel.isProcessing.collectAsState()
    var allHistoryItems by remember { mutableStateOf(listOf<String>()) }
    var selectedWords by remember { mutableStateOf(setOf<String>()) }
    val isSelectionMode = selectedWords.isNotEmpty()
    
    var currentPage by remember { mutableIntStateOf(1) }
    val pageSize = 10

    fun loadHistory() {
        val sharedPreferences = context.getSharedPreferences(HISTORY_PREFS, Context.MODE_PRIVATE)
        val historyText = sharedPreferences.getString(HISTORY_LIST, "") ?: ""
        allHistoryItems = historyText.split(",").filter { it.isNotBlank() }
    }

    LaunchedEffect(Unit) {
        loadHistory()
    }

    val totalPages = remember(allHistoryItems) {
        ceil(allHistoryItems.size.toDouble() / pageSize).toInt().coerceAtLeast(1)
    }

    val pageItems = remember(allHistoryItems, currentPage) {
        val start = (currentPage - 1) * pageSize
        val end = (start + pageSize).coerceAtMost(allHistoryItems.size)
        if (start < allHistoryItems.size) allHistoryItems.subList(start, end) else emptyList()
    }

    Scaffold(
        topBar = {
            if (isSelectionMode) {
                CenterAlignedTopAppBar(
                    title = { Text("${selectedWords.size} selected") },
                    navigationIcon = {
                        IconButton(onClick = { selectedWords = emptySet() }) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel")
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            flashcardViewModel.addWordsFromTitles(selectedWords.toList())
                            selectedWords = emptySet()
                        }) {
                            Icon(Icons.Default.School, contentDescription = "Add to Study")
                        }
                        IconButton(onClick = {
                            deleteHistoryItems(context, selectedWords.toList())
                            selectedWords = emptySet()
                            loadHistory()
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .statusBarsPadding()
        ) {
            if (!isSelectionMode) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "History",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Your recent word explorations",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(24.dp))
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (allHistoryItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Your history is empty", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                }
            } else {
                if (isProcessing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(pageItems) { word ->
                            val isSelected = selectedWords.contains(word)
                            
                            AppCard(
                                backgroundColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                modifier = Modifier.combinedClickable(
                                    onClick = {
                                        if (isSelectionMode) {
                                            selectedWords = if (isSelected) selectedWords - word else selectedWords + word
                                        } else {
                                            navController.navigate(Screen.Detail.createRoute(word))
                                        }
                                    },
                                    onLongClick = {
                                        selectedWords = selectedWords + word
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = word,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    if (totalPages > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).navigationBarsPadding(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { if (currentPage > 1) currentPage-- },
                                enabled = currentPage > 1
                            ) { Text("Prev") }
                            
                            Spacer(modifier = Modifier.width(16.dp))
                            
                            Text(
                                text = "Page $currentPage / $totalPages",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            
                            Spacer(modifier = Modifier.width(16.dp))
                            
                            TextButton(
                                onClick = { if (currentPage < totalPages) currentPage++ },
                                enabled = currentPage < totalPages
                            ) { Text("Next") }
                        }
                    } else {
                        Spacer(modifier = Modifier.navigationBarsPadding())
                    }
                }
            }
        }
    }
}

private fun deleteHistoryItems(context: Context, wordsToDelete: List<String>) {
    val sharedPreferences = context.getSharedPreferences(HISTORY_PREFS, Context.MODE_PRIVATE)
    val historyText = sharedPreferences.getString(HISTORY_LIST, "") ?: ""
    val historyItems = historyText.split(",").filter { it.isNotBlank() }.toMutableList()
    
    historyItems.removeAll(wordsToDelete)
    
    sharedPreferences.edit().putString(HISTORY_LIST, historyItems.joinToString(",")).apply()
}
