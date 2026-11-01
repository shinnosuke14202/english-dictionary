@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.example.dictionary.ui.screens.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Speed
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
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.navigation.NavHostController
import com.example.dictionary.data.local.AppDatabase
import com.example.dictionary.data.local.word.FlashcardRepository
import com.example.dictionary.data.local.word.WordRepository
import com.example.dictionary.features.flashcard.FlashcardViewModel
import com.example.dictionary.features.flashcard.FlashcardViewModelFactory
import com.example.dictionary.features.word.WordViewModel
import com.example.dictionary.features.word.WordViewModelFactory
import com.example.dictionary.model.Word
import com.example.dictionary.network.DictionarySite
import com.example.dictionary.ui.components.AppCard
import com.example.dictionary.ui.navigation.Screen
import com.example.dictionary.utils.TtsHelper
import com.example.dictionary.utils.UiState

@Suppress("UnstableApi")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val player = remember {
        val dataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setUserAgent(com.example.dictionary.network.OKHttpWebClient.USER_AGENT)
            .setAllowCrossProtocolRedirects(true)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(dataSourceFactory))
            .build()
    }
    val ttsHelper = remember { TtsHelper(context) }
    var isSlowSpeech by remember { mutableStateOf(false) }

    LaunchedEffect(wordUiState) {
        if (settingsManager.isAutoAddEnabled && wordUiState is UiState.Success) {
            val word = (wordUiState as UiState.Success<List<Word>>).data.firstOrNull()
            if (word != null) {
                flashcardViewModel.addWordToFlashcards(word)
            }
        }
    }

    DisposableEffect(wordTitle) {
        wordViewModel.getWordMeaning(wordTitle)
        onDispose {
            player.release()
            ttsHelper.shutdown()
        }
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
                    val meanings = state.data
                    if (meanings.isNotEmpty()) {
                        WordDetailContent(
                            meanings = meanings,
                            isSlowSpeech = isSlowSpeech,
                            onToggleSlowSpeech = { isSlowSpeech = !isSlowSpeech },
                            onPlaySound = { soundUrl ->
                                if (soundUrl.isNotEmpty()) {
                                    player.setMediaItem(MediaItem.fromUri(soundUrl))
                                    player.prepare()
                                    player.play()
                                } else {
                                    val firstWord = meanings.first()
                                    ttsHelper.speak(firstWord.title, if (isSlowSpeech) 0.75f else 1.0f)
                                }
                            },
                            onSpeakText = { text ->
                                ttsHelper.speak(text, if (isSlowSpeech) 0.75f else 1.0f)
                            },
                            onWordClick = { synonym ->
                                navController.navigate(Screen.Detail.createRoute(synonym))
                            }
                        )
                    }
                }
                is UiState.Error -> Text(state.message, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDetailContent(
    meanings: List<Word>,
    isSlowSpeech: Boolean,
    onToggleSlowSpeech: () -> Unit,
    onPlaySound: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onWordClick: (String) -> Unit
) {
    val firstWord = meanings.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Hero Header Card
        AppCard {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = firstWord.title,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (firstWord.ipa.isNotBlank()) {
                    Text(
                        text = firstWord.ipa,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                AssistChip(
                    onClick = { },
                    label = { Text("Source: ${firstWord.source}", fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { onPlaySound(firstWord.soundUrl) },
                        shape = androidx.compose.foundation.shape.CircleShape
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSlowSpeech) "Listen (0.75x)" else "Listen (1.0x)")
                    }

                    FilterChip(
                        selected = isSlowSpeech,
                        onClick = onToggleSlowSpeech,
                        label = { Text("Slow") },
                        leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Meanings (${meanings.size})",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Display ALL meanings on 1 page
        meanings.forEachIndexed { index, wordItem ->
            AppCard(modifier = Modifier.padding(vertical = 6.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Meaning ${index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (wordItem.type.isNotBlank()) {
                            SuggestionChip(
                                onClick = { },
                                label = { Text(wordItem.type, fontStyle = FontStyle.Italic) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = wordItem.meaning,
                        style = MaterialTheme.typography.bodyLarge,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Medium
                    )

                    // Examples for this meaning
                    if (wordItem.examples.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Examples:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        wordItem.examples.forEach { example ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSpeakText(example) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "“$example”",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = FontStyle.Italic,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Speak Example",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // First 5 Synonyms
                    if (wordItem.synonyms.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Synonyms:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            wordItem.synonyms.take(5).forEach { synonym ->
                                SuggestionChip(
                                    onClick = { onWordClick(synonym) },
                                    label = { Text(synonym, fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    // First 5 Antonyms
                    if (wordItem.antonyms.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Antonyms:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            wordItem.antonyms.take(5).forEach { antonym ->
                                SuggestionChip(
                                    onClick = { onWordClick(antonym) },
                                    label = { Text(antonym, fontSize = 12.sp) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Standalone Top-Level Quotes Section at the Bottom
        val allQuotes = remember(meanings) {
            meanings.flatMap { it.quotes }.distinct().filter { it.isNotBlank() }
        }

        if (allQuotes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Literary Quotes & Citations",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))

            AppCard(
                backgroundColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    allQuotes.forEachIndexed { qIdx, quote ->
                        if (qIdx > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.2f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSpeakText(quote) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = quote,
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f),
                                lineHeight = 22.sp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Speak Quote",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
