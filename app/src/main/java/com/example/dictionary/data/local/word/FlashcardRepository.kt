package com.example.dictionary.data.local.word

import com.example.dictionary.model.Flashcard
import kotlinx.coroutines.flow.Flow

class FlashcardRepository(private val dao: FlashcardDao) {
    fun getAllFlashcards(): Flow<List<Flashcard>> = dao.getAllFlashcards()
    
    fun getDueFlashcards(currentTime: Long): Flow<List<Flashcard>> = dao.getDueFlashcards(currentTime)
    
    fun getDueCount(currentTime: Long): Flow<Int> = dao.getDueCount(currentTime)
    
    suspend fun getFlashcardByTitle(title: String): Flashcard? = dao.getFlashcardByTitle(title)
    
    suspend fun insertFlashcard(flashcard: Flashcard) = dao.insertFlashcard(flashcard)
    
    suspend fun updateFlashcard(flashcard: Flashcard) = dao.updateFlashcard(flashcard)
    
    suspend fun deleteFlashcard(flashcard: Flashcard) = dao.deleteFlashcard(flashcard)
    
    suspend fun deleteFlashcardByTitle(title: String) = dao.deleteFlashcardByTitle(title)

    suspend fun deleteFlashcardsByTitles(titles: List<String>) = dao.deleteFlashcardsByTitles(titles)
}
