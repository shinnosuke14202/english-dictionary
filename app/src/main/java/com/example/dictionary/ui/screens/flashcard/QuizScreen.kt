package com.example.dictionary.ui.screens.flashcard

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.dictionary.data.local.AppDatabase
import com.example.dictionary.data.local.word.FlashcardRepository
import com.example.dictionary.features.flashcard.FlashcardViewModel
import com.example.dictionary.features.flashcard.FlashcardViewModelFactory
import com.example.dictionary.features.flashcard.QuizQuestion
import com.example.dictionary.network.DictionarySite
import com.example.dictionary.ui.components.AppCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(navController: NavHostController) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val repository = remember { FlashcardRepository(db.flashcardDao()) }
    val dictionarySite = remember { DictionarySite(context) }
    val viewModel: FlashcardViewModel = viewModel(
        factory = FlashcardViewModelFactory(repository, dictionarySite)
    )

    val allCards by viewModel.allFlashcards.collectAsState()
    var questions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var isAnswered by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(allCards) {
        if (allCards.isNotEmpty() && questions.isEmpty()) {
            questions = viewModel.generateQuizQuestions()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Vocabulary Quiz", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (questions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (allCards.size < 4) {
                        Text("Add at least 4 words to your study list to start a quiz!", textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp))
                    } else {
                        CircularProgressIndicator()
                    }
                }
            } else if (currentIndex < questions.size) {
                val currentQuestion = questions[currentIndex]
                
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LinearProgressIndicator(
                        progress = (currentIndex + 1).toFloat() / questions.size,
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    Text(
                        text = "What is the meaning of:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    
                    Text(
                        text = currentQuestion.word,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(modifier = Modifier.height(48.dp))
                    
                    currentQuestion.options.forEach { option ->
                        QuizOptionCard(
                            text = option,
                            isSelected = selectedOption == option,
                            isCorrect = option == currentQuestion.correctMeaning,
                            isAnswered = isAnswered,
                            onClick = {
                                if (!isAnswered) {
                                    selectedOption = option
                                    isAnswered = true
                                    if (option == currentQuestion.correctMeaning) {
                                        score++
                                        viewModel.updateFlashcardMastery(currentQuestion.flashcard, 5)
                                    } else {
                                        viewModel.updateFlashcardMastery(currentQuestion.flashcard, 0)
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    
                    Spacer(modifier = Modifier.weight(1f))
                    
                    if (isAnswered) {
                        Button(
                            onClick = {
                                currentIndex++
                                isAnswered = false
                                selectedOption = null
                            },
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) {
                            Text(if (currentIndex == questions.size - 1) "Finish" else "Next Question")
                        }
                    }
                }
            } else {
                QuizResultView(score, questions.size) { navController.popBackStack() }
            }
        }
    }
}

@Composable
fun QuizOptionCard(
    text: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    isAnswered: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = when {
        isAnswered && isCorrect -> Color(0xFFD1FAE5) // Light Green
        isAnswered && isSelected && !isCorrect -> Color(0xFFFEE2E2) // Light Red
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    
    val borderColor = when {
        isAnswered && isCorrect -> Color(0xFF10B981)
        isAnswered && isSelected && !isCorrect -> Color(0xFFEF4444)
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
    }

    AppCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        backgroundColor = backgroundColor
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = if (isAnswered && (isCorrect || (isSelected && !isCorrect))) Color.Black else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun QuizResultView(score: Int, total: Int, onFinish: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Quiz Complete!", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "You scored $score out of $total",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(onClick = onFinish, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Back to Dashboard")
        }
    }
}
