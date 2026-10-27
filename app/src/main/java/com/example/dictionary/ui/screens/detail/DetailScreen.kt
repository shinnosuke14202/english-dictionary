package com.example.dictionary.ui.screens.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.dictionary.data.local.AppDatabase
import com.example.dictionary.data.local.word.WordRepository
import com.example.dictionary.data.local.word.FlashcardRepository
import com.example.dictionary.features.word.WordViewModel
import com.example.dictionary.features.word.WordViewModelFactory
import com.example.dictionary.features.flashcard.FlashcardViewModel
import com.example.dictionary.features.flashcard.FlashcardViewModelFactory
import com.example.dictionary.network.DictionarySite
import com.example.dictionary.ui.components.AppCard
import com.example.dictionary.utils.UiState
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(wordTitle: String, navController: NavHostController) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    
    val wordRepository = remember { WordRepository(db.wordDao()) }
    val dictionarySite = remember { DictionarySite(context) }
    val wordViewModel: WordViewModel = viewModel(
        factory = WordViewModelFactory(dictionarySite, wordRepository)
    )

    val flashcardRepository = remember { FlashcardRepository(db.flashcardDao()) }
    val flashcardViewModel: FlashcardViewModel = viewModel(
        factory = FlashcardViewModelFactory(flashcardRepository, dictionarySite)
    )

    val wordUiState by wordViewModel.wordUiState.collectAsState()
    val isBookmarked by wordViewModel.isBookmarked(wordTitle).collectAsState(initial = false)
    val isInFlashcards by flashcardViewModel.isWordInFlashcards(wordTitle).collectAsState(initial = false)

    val settingsManager = remember { com.example.dictionary.data.preferences.SettingsManager(context) }
    val player = remember { ExoPlayer.Builder(context).build() }

    LaunchedEffect(wordUiState) {
        if (settingsManager.isAutoAddEnabled && wordUiState is UiState.Success) {
            val word = (wordUiState as UiState.Success<List<com.example.dictionary.model.Word>>).data.firstOrNull()
            if (word != null) {
                flashcardViewModel.addWordToFlashcards(word)
            }
        }
    }

    DisposableEffect(wordTitle) {
        wordViewModel.getWordMeaning(wordTitle)
        onDispose { player.release() }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Definition", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val currentWord = (wordUiState as? UiState.Success)?.data?.firstOrNull()
                    if (currentWord != null) {
                        IconButton(onClick = {
                            if (isInFlashcards) flashcardViewModel.removeFlashcard(currentWord.title)
                            else flashcardViewModel.addWordToFlashcards(currentWord)
                        }) {
                            Icon(
                                imageVector = if (isInFlashcards) Icons.Filled.School else Icons.Outlined.School,
                                contentDescription = "Flashcard",
                                tint = if (isInFlashcards) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(onClick = { wordViewModel.toggleBookmark(currentWord) }) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Bookmark",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = wordUiState) {
                is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                is UiState.Success -> {
                    val word = state.data.firstOrNull()
                    if (word != null) {
                        WordDetailContent(word) { soundUrl ->
                            if (soundUrl.isNotEmpty()) {
                                player.setMediaItem(MediaItem.fromUri(soundUrl))
                                player.prepare()
                                player.play()
                            }
                        }
                    }
                }
                is UiState.Error -> Text(state.message, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

@Composable
fun WordDetailContent(word: com.example.dictionary.model.Word, onPlaySound: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        AppCard {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = word.title,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = word.ipa,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                FilledTonalButton(
                    onClick = { onPlaySound(word.soundUrl) },
                    shape = androidx.compose.foundation.shape.CircleShape
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Listen")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Meaning",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = word.type,
            style = MaterialTheme.typography.bodyLarge,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        AppCard(backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)) {
            Text(
                text = word.meaning,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
                lineHeight = 28.sp
            )
        }

        if (word.examples.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Examples",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            word.examples.forEach { example ->
                AppCard(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = "“$example”",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
