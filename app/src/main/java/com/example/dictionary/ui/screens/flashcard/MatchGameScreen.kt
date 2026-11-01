package com.example.dictionary.ui.screens.flashcard

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.dictionary.data.local.AppDatabase
import com.example.dictionary.data.local.word.FlashcardRepository
import com.example.dictionary.features.flashcard.FlashcardViewModel
import com.example.dictionary.features.flashcard.FlashcardViewModelFactory
import com.example.dictionary.network.DictionarySite
import com.example.dictionary.ui.components.AppCard
import kotlinx.coroutines.delay

data class MatchItem(
    val id: String,
    val text: String,
    val isWord: Boolean,
    val wordId: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchGameScreen(navController: NavHostController) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val repository = remember { FlashcardRepository(db.flashcardDao()) }
    val dictionarySite = remember { DictionarySite(context) }
    val viewModel: FlashcardViewModel = viewModel(
        factory = FlashcardViewModelFactory(repository, dictionarySite)
    )

    val allCards by viewModel.allFlashcards.collectAsState()

    var matchItems by remember { mutableStateOf<List<MatchItem>>(emptyList()) }
    var selectedWordItem by remember { mutableStateOf<MatchItem?>(null) }
    var selectedMeaningItem by remember { mutableStateOf<MatchItem?>(null) }
    var matchedItemIds by remember { mutableStateOf(setOf<String>()) }
    var isMismatch by remember { mutableStateOf(false) }

    var timerSeconds by remember { mutableIntStateOf(0) }
    var isGameRunning by remember { mutableStateOf(false) }
    var isGameComplete by remember { mutableStateOf(false) }

    fun startNewGame() {
        if (allCards.size < 4) return
        val gameCards = allCards.shuffled().take(6)

        val words = gameCards.map {
            MatchItem(id = "w_${it.id}", text = it.wordTitle, isWord = true, wordId = it.wordTitle)
        }
        val meanings = gameCards.map {
            MatchItem(id = "m_${it.id}", text = it.meaning, isWord = false, wordId = it.wordTitle)
        }

        matchItems = (words + meanings).shuffled()
        selectedWordItem = null
        selectedMeaningItem = null
        matchedItemIds = emptySet()
        timerSeconds = 0
        isMismatch = false
        isGameComplete = false
        isGameRunning = true
    }

    LaunchedEffect(allCards) {
        if (allCards.size >= 4 && matchItems.isEmpty()) {
            startNewGame()
        }
    }

    // Timer Effect
    LaunchedEffect(isGameRunning, isGameComplete) {
        while (isGameRunning && !isGameComplete) {
            delay(1000L)
            timerSeconds++
        }
    }

    // Check Match Effect
    LaunchedEffect(selectedWordItem, selectedMeaningItem) {
        val word = selectedWordItem
        val meaning = selectedMeaningItem
        if (word != null && meaning != null) {
            if (word.wordId == meaning.wordId) {
                // Correct Match
                matchedItemIds = matchedItemIds + word.id + meaning.id
                selectedWordItem = null
                selectedMeaningItem = null

                if (matchedItemIds.size == matchItems.size) {
                    isGameComplete = true
                    isGameRunning = false
                }
            } else {
                // Mismatch
                isMismatch = true
                delay(800L)
                selectedWordItem = null
                selectedMeaningItem = null
                isMismatch = false
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Word Match Game", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (allCards.size >= 4) {
                        IconButton(onClick = { startNewGame() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Restart Game")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (allCards.size < 4) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Add at least 4 flashcards to play the Word Match Game!",
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(32.dp),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else if (isGameComplete) {
                MatchGameVictoryView(
                    seconds = timerSeconds,
                    pairsCount = matchItems.size / 2,
                    onPlayAgain = { startNewGame() },
                    onFinish = { navController.popBackStack() }
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pairs Matched: ${matchedItemIds.size / 2} / ${matchItems.size / 2}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = "⏱ ${timerSeconds}s",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(matchItems, key = { it.id }) { item ->
                            val isMatched = matchedItemIds.contains(item.id)
                            val isSelected = (item.isWord && selectedWordItem?.id == item.id) || (!item.isWord && selectedMeaningItem?.id == item.id)

                            MatchCard(
                                item = item,
                                isSelected = isSelected,
                                isMatched = isMatched,
                                isMismatch = isMismatch && isSelected,
                                onClick = {
                                    if (!isMatched && !isMismatch) {
                                        if (item.isWord) {
                                            selectedWordItem = item
                                        } else {
                                            selectedMeaningItem = item
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MatchCard(
    item: MatchItem,
    isSelected: Boolean,
    isMatched: Boolean,
    isMismatch: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = when {
        isMatched -> Color(0xFFD1FAE5) // Light Green
        isMismatch -> Color(0xFFFEE2E2) // Light Red
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val contentColor = when {
        isMatched -> Color(0xFF065F46)
        isMismatch -> Color(0xFF991B1B)
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp),
        onClick = onClick,
        backgroundColor = if (isMatched) backgroundColor.copy(alpha = 0.5f) else backgroundColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isMatched) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Matched",
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(32.dp)
                )
            } else {
                Text(
                    text = item.text,
                    style = if (item.isWord) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
                    fontWeight = if (item.isWord) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
fun MatchGameVictoryView(
    seconds: Int,
    pairsCount: Int,
    onPlayAgain: () -> Unit,
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Extension,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text("Victory!", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Matched $pairsCount pairs in $seconds seconds!",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onPlayAgain,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Play Again", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Back to Dashboard")
        }
    }
}
