package com.example.dictionary.data.local.word

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.dictionary.model.Word
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Query("SELECT * FROM word WHERE isBookmarked = 1")
    fun getBookmarks(): Flow<List<Word>>

    @Query("SELECT * FROM word WHERE title = :title")
    fun findWordByTitle(title: String): Flow<List<Word>>

    @Query("UPDATE word SET isBookmarked = :isBookmarked WHERE LOWER(title) = LOWER(:title)")
    suspend fun setBookmarkStatus(title: String, isBookmarked: Boolean)

    @Query("UPDATE word SET isBookmarked = 0 WHERE title IN (:titles)")
    suspend fun removeBookmarksByTitles(titles: List<String>)

    @Query("SELECT * FROM word WHERE LOWER(title) = LOWER(:title)")
    suspend fun getCachedWordsByTitle(title: String): List<Word>

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertWordCacheList(words: List<Word>)
}
