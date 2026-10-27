package com.example.dictionary.data.local.word

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.dictionary.model.Flashcard
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards ORDER BY next_review ASC")
    fun getAllFlashcards(): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE next_review <= :currentTime ORDER BY next_review ASC")
    fun getDueFlashcards(currentTime: Long): Flow<List<Flashcard>>

    @Query("SELECT COUNT(*) FROM flashcards WHERE next_review <= :currentTime")
    fun getDueCount(currentTime: Long): Flow<Int>

    @Query("SELECT * FROM flashcards WHERE word_title = :title LIMIT 1")
    suspend fun getFlashcardByTitle(title: String): Flashcard?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(flashcard: Flashcard)

    @Update
    suspend fun updateFlashcard(flashcard: Flashcard)

    @Delete
    suspend fun deleteFlashcard(flashcard: Flashcard)

    @Query("DELETE FROM flashcards WHERE word_title = :title")
    suspend fun deleteFlashcardByTitle(title: String)

    @Query("DELETE FROM flashcards WHERE word_title IN (:titles)")
    suspend fun deleteFlashcardsByTitles(titles: List<String>)
}
