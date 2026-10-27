package com.example.dictionary.features.flashcard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dictionary.data.local.word.FlashcardRepository
import com.example.dictionary.model.Flashcard
import com.example.dictionary.model.Word
import com.example.dictionary.network.DictionarySite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class FlashcardViewModel(
    private val repository: FlashcardRepository,
    private val dictionarySite: DictionarySite
) : ViewModel() {

    private val _allFlashcards = MutableStateFlow<List<Flashcard>>(emptyList())
    val allFlashcards: StateFlow<List<Flashcard>> = _allFlashcards.asStateFlow()

    // Derived reactive due cards
    val dueFlashcards: StateFlow<List<Flashcard>> = _allFlashcards.map { list ->
        list.filter { it.nextReview <= System.currentTimeMillis() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dueCount: StateFlow<Int> = dueFlashcards.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val newCount: StateFlow<Int> = _allFlashcards.map { list ->
        list.count { it.repetitions == 0 }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val learningCount: StateFlow<Int> = _allFlashcards.map { list ->
        list.count { it.repetitions in 1..4 }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val masteredCount: StateFlow<Int> = _allFlashcards.map { list ->
        list.count { it.repetitions >= 5 }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val masteryPercentage: StateFlow<Int> = _allFlashcards.map { list ->
        if (list.isEmpty()) 0 else ((list.count { it.repetitions >= 5 }.toDouble() / list.size) * 100).toInt()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllFlashcards().collect { _allFlashcards.value = it }
        }
    }

    fun addWordToFlashcards(word: Word) {
        viewModelScope.launch {
            val existing = repository.getFlashcardByTitle(word.title)
            if (existing == null) {
                val flashcard = Flashcard(
                    wordTitle = word.title,
                    type = word.type,
                    ipa = word.ipa,
                    meaning = word.meaning,
                    examples = word.examples,
                    soundUrl = word.soundUrl,
                    nextReview = System.currentTimeMillis()
                )
                repository.insertFlashcard(flashcard)
            }
        }
    }

    fun addWordsFromTitles(titles: List<String>) {
        _isProcessing.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                titles.forEach { title ->
                    val existing = repository.getFlashcardByTitle(title)
                    if (existing == null) {
                        val results = dictionarySite.getWordMeaning(title)
                        if (results.isNotEmpty()) {
                            val word = results[0]
                            val flashcard = Flashcard(
                                wordTitle = word.title,
                                type = word.type,
                                ipa = word.ipa,
                                meaning = word.meaning,
                                examples = word.examples,
                                soundUrl = word.soundUrl,
                                nextReview = System.currentTimeMillis()
                            )
                            repository.insertFlashcard(flashcard)
                        }
                    }
                }
            } catch (e: Exception) {
                // Log or handle error
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun isWordInFlashcards(title: String): Flow<Boolean> = allFlashcards.map { list ->
        list.any { it.wordTitle.equals(title, ignoreCase = true) }
    }

    fun removeFlashcard(title: String) {
        viewModelScope.launch {
            repository.deleteFlashcardByTitle(title)
        }
    }

    fun removeFlashcardsByTitles(titles: List<String>) {
        viewModelScope.launch {
            repository.deleteFlashcardsByTitles(titles)
        }
    }

    fun markAsMastered(flashcard: Flashcard) {
        viewModelScope.launch {
            val nextReviewCalendar = Calendar.getInstance()
            nextReviewCalendar.add(Calendar.DAY_OF_YEAR, 30)
            val updated = flashcard.copy(
                repetitions = 5,
                interval = 30,
                nextReview = nextReviewCalendar.timeInMillis,
                lastReview = System.currentTimeMillis()
            )
            repository.updateFlashcard(updated)
        }
    }

    fun resetMastery(flashcard: Flashcard) {
        viewModelScope.launch {
            val updated = flashcard.copy(
                repetitions = 0,
                interval = 0,
                easeFactor = 2.5,
                nextReview = System.currentTimeMillis(),
                lastReview = System.currentTimeMillis()
            )
            repository.updateFlashcard(updated)
        }
    }

    fun updateFlashcardMastery(flashcard: Flashcard, quality: Int) {
        viewModelScope.launch {
            val n = if (quality < 3) 0 else flashcard.repetitions + 1
            val ef = (flashcard.easeFactor + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02))).coerceAtLeast(1.3)
            
            val i = when {
                quality < 3 -> 0
                n == 1 -> 1
                n == 2 -> 3
                n == 3 -> 6
                else -> Math.ceil(flashcard.interval * ef).toInt().coerceAtLeast(1)
            }

            val nextReviewCalendar = Calendar.getInstance()
            if (i == 0) {
                // Review in 10 minutes for "Again"
                nextReviewCalendar.add(Calendar.MINUTE, 10)
            } else {
                nextReviewCalendar.add(Calendar.DAY_OF_YEAR, i)
            }
            
            val updatedCard = flashcard.copy(
                repetitions = n,
                easeFactor = ef,
                interval = i,
                nextReview = nextReviewCalendar.timeInMillis,
                lastReview = System.currentTimeMillis()
            )
            
            repository.updateFlashcard(updatedCard)
        }
    }

    fun getIntervalPreview(flashcard: Flashcard, quality: Int): String {
        return when (quality) {
            0 -> "<10m"
            3 -> "1d"
            4 -> {
                val n = flashcard.repetitions + 1
                val i = when (n) {
                    1 -> 1
                    2 -> 3
                    else -> (flashcard.interval * flashcard.easeFactor).toInt().coerceAtLeast(2)
                }
                "${i}d"
            }
            5 -> {
                val n = flashcard.repetitions + 1
                val i = when (n) {
                    1 -> 2
                    2 -> 5
                    else -> (flashcard.interval * flashcard.easeFactor * 1.3).toInt().coerceAtLeast(4)
                }
                "${i}d"
            }
            else -> "1d"
        }
    }

    // Quiz Logic
    fun generateQuizQuestions(): List<QuizQuestion> {
        val cards = _allFlashcards.value.shuffled()
        if (cards.size < 4) return emptyList()

        return cards.map { correctCard ->
            val distractors = cards.filter { it.id != correctCard.id }
                .shuffled()
                .take(3)
                .map { it.meaning }
            
            val options = (distractors + correctCard.meaning).shuffled()
            
            QuizQuestion(
                word = correctCard.wordTitle,
                correctMeaning = correctCard.meaning,
                options = options,
                flashcard = correctCard
            )
        }
    }
}

data class QuizQuestion(
    val word: String,
    val correctMeaning: String,
    val options: List<String>,
    val flashcard: Flashcard
)
