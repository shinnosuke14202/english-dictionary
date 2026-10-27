package com.example.dictionary.ui.screens.flashcard

import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.dictionary.features.flashcard.FlashcardViewModel
import com.example.dictionary.features.flashcard.FlashcardViewModelFactory
import com.example.dictionary.model.Flashcard
import com.example.dictionary.network.DictionarySite
import com.example.dictionary.ui.components.AppCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudySessionScreen(mode: String, navController: NavHostController) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val repository = remember { FlashcardRepository(db.flashcardDao()) }
    val dictionarySite = remember { DictionarySite(context) }
    val viewModel: FlashcardViewModel = viewModel(
        factory = FlashcardViewModelFactory(repository, dictionarySite)
    )
    val settingsManager = remember { com.example.dictionary.data.preferences.SettingsManager(context) }
    val batchSize = remember { settingsManager.studyBatchSize.coerceAtLeast(1) }

    val liveDueCards by viewModel.dueFlashcards.collectAsState()
    val allCards by viewModel.allFlashcards.collectAsState()
    
    var sessionCards by remember { mutableStateOf<List<Flashcard>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    var isSessionComplete by remember { mutableStateOf(false) }
    var isBatchPause by remember { mutableStateOf(false) }

    val player = remember { ExoPlayer.Builder(context).build() }

    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    // Initialize session cards only once
    LaunchedEffect(liveDueCards, allCards) {
        if (sessionCards.isEmpty() && !isSessionComplete) {
            val source = if (mode == "all") allCards else liveDueCards
            if (source.isNotEmpty()) {
                sessionCards = source.shuffled()
            }
        }
    }

    // Check if we finished all cards or reached batch boundary
    LaunchedEffect(currentIndex, sessionCards) {
        if (sessionCards.isNotEmpty()) {
            if (currentIndex >= sessionCards.size) {
                isSessionComplete = true
                isBatchPause = false
            } else if (currentIndex > 0 && currentIndex % batchSize == 0) {
                isBatchPause = true
            }
        }
    }

    val currentRoundNumber = (currentIndex / batchSize) + 1
    val totalRounds = (sessionCards.size + batchSize - 1) / batchSize.coerceAtLeast(1)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (mode == "all") "Review All (Round $currentRoundNumber/$totalRounds)" else "Daily Study (Round $currentRoundNumber/$totalRounds)", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            if (isSessionComplete || (sessionCards.isEmpty() && !isSessionComplete && (mode == "all" || liveDueCards.isEmpty()))) {
                SessionCompleteView(
                    isEmpty = sessionCards.isEmpty() && currentIndex == 0
                ) {
                    navController.popBackStack()
                }
            } else if (isBatchPause) {
                BatchCompleteView(
                    roundNumber = currentRoundNumber - 1,
                    batchSize = batchSize,
                    remainingCards = sessionCards.size - currentIndex,
                    onContinue = { isBatchPause = false },
                    onFinish = { navController.popBackStack() }
                )
            } else if (currentIndex < sessionCards.size) {
                val currentCard = sessionCards[currentIndex]
                val cardIndexInBatch = (currentIndex % batchSize) + 1
                val totalCardsInCurrentBatch = (sessionCards.size - (currentIndex / batchSize * batchSize)).coerceAtMost(batchSize)
                
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    LinearProgressIndicator(
                        progress = { (cardIndexInBatch.toFloat() / totalCardsInCurrentBatch).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Card $cardIndexInBatch of $totalCardsInCurrentBatch (Overall ${currentIndex + 1}/${sessionCards.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )

                        Row {
                            // Quick Mark Mastered Button
                            IconButton(onClick = {
                                viewModel.markAsMastered(currentCard)
                                isFlipped = false
                                currentIndex++
                            }) {
                                Icon(Icons.Default.Done, contentDescription = "Mark Mastered", tint = Color(0xFF10B981))
                            }

                            // Quick Delete Card Button
                            IconButton(onClick = {
                                viewModel.removeFlashcard(currentCard.wordTitle)
                                isFlipped = false
                                currentIndex++
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Card", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    FlipCard(
                        flashcard = currentCard,
                        isFlipped = isFlipped,
                        onFlip = { isFlipped = !isFlipped },
                        onPlaySound = { soundUrl ->
                            if (soundUrl.isNotBlank()) {
                                player.setMediaItem(MediaItem.fromUri(soundUrl))
                                player.prepare()
                                player.play()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(36.dp))

                    if (isFlipped) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GradingButton("Again", viewModel.getIntervalPreview(currentCard, 0), Color(0xFFEF4444), Modifier.weight(1f)) {
                                viewModel.updateFlashcardMastery(currentCard, 0)
                                isFlipped = false
                                currentIndex++
                            }
                            GradingButton("Hard", viewModel.getIntervalPreview(currentCard, 3), Color(0xFFF59E0B), Modifier.weight(1f)) {
                                viewModel.updateFlashcardMastery(currentCard, 3)
                                isFlipped = false
                                currentIndex++
                            }
                            GradingButton("Good", viewModel.getIntervalPreview(currentCard, 4), Color(0xFF3B82F6), Modifier.weight(1f)) {
                                viewModel.updateFlashcardMastery(currentCard, 4)
                                isFlipped = false
                                currentIndex++
                            }
                            GradingButton("Easy", viewModel.getIntervalPreview(currentCard, 5), Color(0xFF10B981), Modifier.weight(1f)) {
                                viewModel.updateFlashcardMastery(currentCard, 5)
                                isFlipped = false
                                currentIndex++
                            }
                        }
                    } else {
                        Text(
                            "Tap card to flip & reveal meaning",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
fun FlipCard(flashcard: Flashcard, isFlipped: Boolean, onFlip: () -> Unit, onPlaySound: (String) -> Unit) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
    )

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(350.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable { onFlip() }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (rotation <= 90f) {
                // Front
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = flashcard.wordTitle,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = flashcard.type,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = flashcard.ipa,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )

                    if (flashcard.soundUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        FilledTonalIconButton(
                            onClick = { onPlaySound(flashcard.soundUrl) }
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play Audio")
                        }
                    }
                }
            } else {
                // Back
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = flashcard.meaning,
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    if (flashcard.examples.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "“${flashcard.examples.first()}”",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GradingButton(label: String, interval: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(interval, fontSize = 10.sp, fontWeight = FontWeight.Normal, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun BatchCompleteView(
    roundNumber: Int,
    batchSize: Int,
    remainingCards: Int,
    onContinue: () -> Unit,
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Round $roundNumber Complete!",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "You've completed $batchSize words in this round. $remainingCards cards remaining in session.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Continue Next $batchSize Words", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Finish Session")
        }
    }
}

@Composable
fun SessionCompleteView(isEmpty: Boolean = false, onFinish: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isEmpty) "All Caught Up!" else "Session Complete!",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (isEmpty) "No cards due for review right now." else "Great job! You've reviewed your cards.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = onFinish, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Back to Dashboard")
        }
    }
}

