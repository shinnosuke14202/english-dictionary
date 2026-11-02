package com.example.dictionary.ui.screens.flashcard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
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
import androidx.navigation.NavHostController
import com.example.dictionary.data.local.AppDatabase
import com.example.dictionary.data.local.word.FlashcardRepository
import com.example.dictionary.model.Flashcard
import com.example.dictionary.ui.components.AppCard

data class SentenceQuestion(
    val targetWord: String,
    val blankedSentence: String,
    val originalSentence: String,
    val options: List<String>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FillInBlankQuizScreen(navController: NavHostController) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val repository = remember { FlashcardRepository(db.flashcardDao()) }

    var questions by remember { mutableStateOf<List<SentenceQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var isAnswered by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }

    val fallbackPool = remember {
        listOf("frivolous", "quintessential", "resilience", "ubiquitous", "pragmatic", "ephemeral", "eloquent", "tenacious")
    }

    LaunchedEffect(Unit) {
        repository.getAllFlashcards().collect { cards ->
            val validCards = cards.filter { it.examples.isNotEmpty() }
            if (validCards.isNotEmpty()) {
                val preparedQuestions = validCards.shuffled().take(10).map { card ->
                    val rawSentence = card.examples.first()
                    val target = card.wordTitle.trim()

                    // Replace target word in sentence with blank
                    val regex = Regex("(?i)\\b${Regex.escape(target)}\\b")
                    val blanked = if (regex.containsMatchIn(rawSentence)) {
                        regex.replace(rawSentence, "________")
                    } else {
                        rawSentence.replace(target, "________", ignoreCase = true)
                    }

                    // Build 4 multiple choice options
                    val otherWords = cards
                        .map { it.wordTitle.trim() }
                        .filter { !it.equals(target, ignoreCase = true) }
                        .distinct()
                    val distractors = (otherWords + fallbackPool)
                        .filter { !it.equals(target, ignoreCase = true) }
                        .shuffled()
                        .take(3)

                    val choices = (distractors + target).shuffled()

                    SentenceQuestion(
                        targetWord = target,
                        blankedSentence = blanked,
                        originalSentence = rawSentence,
                        options = choices
                    )
                }
                questions = preparedQuestions
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Sentence Quiz", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (questions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No cards with example sentences found in your study list.\nSearch and save words to unlock Sentence Quiz!",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            } else if (isGameOver) {
                // Victory Summary Screen
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Quiz Complete!", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Score: $score / ${questions.size}", style = MaterialTheme.typography.headlineLarge)
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            currentIndex = 0
                            score = 0
                            selectedOption = null
                            isAnswered = false
                            isGameOver = false
                            questions = questions.shuffled()
                        },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play Again", fontSize = 16.sp)
                    }
                }
            } else {
                val currentQuestion = questions[currentIndex]

                // Progress Bar
                LinearProgressIndicator(
                    progress = { (currentIndex + 1).toFloat() / questions.size },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Question ${currentIndex + 1} of ${questions.size}", style = MaterialTheme.typography.titleMedium)
                    Text("Score: $score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Sentence Question Card
                AppCard(
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(
                            text = "Fill in the blank:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "“${currentQuestion.blankedSentence}”",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 32.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Options Choices
                currentQuestion.options.forEach { option ->
                    val isCorrect = option.equals(currentQuestion.targetWord, ignoreCase = true)
                    val isSelected = option == selectedOption

                    val cardBg = when {
                        !isAnswered -> MaterialTheme.colorScheme.surface
                        isCorrect -> MaterialTheme.colorScheme.tertiaryContainer
                        isSelected -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surface
                    }

                    AppCard(
                        modifier = Modifier.padding(vertical = 6.dp),
                        backgroundColor = cardBg,
                        onClick = {
                            if (!isAnswered) {
                                selectedOption = option
                                isAnswered = true
                                if (isCorrect) score++
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            if (isAnswered) {
                                if (isCorrect) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                } else if (isSelected) {
                                    Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (isAnswered) {
                    Button(
                        onClick = {
                            if (currentIndex < questions.size - 1) {
                                currentIndex++
                                selectedOption = null
                                isAnswered = false
                            } else {
                                isGameOver = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(if (currentIndex < questions.size - 1) "Next Question" else "See Results", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
