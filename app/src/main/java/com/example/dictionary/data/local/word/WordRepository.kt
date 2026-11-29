package com.example.dictionary.data.local.word

import com.example.dictionary.model.Word

class WordRepository(private val wordDao: WordDao) {
    fun getBookmarks() = wordDao.getBookmarks()
    fun getWordsByTitle(title: String) = wordDao.findWordByTitle(title)
    suspend fun setBookmarkStatus(title: String, isBookmarked: Boolean) = wordDao.setBookmarkStatus(title, isBookmarked)
    suspend fun removeBookmarksByTitles(titles: List<String>) = wordDao.removeBookmarksByTitles(titles)
    suspend fun getCachedWordsByTitle(title: String) = wordDao.getCachedWordsByTitle(title)
    suspend fun insertWordCacheList(words: List<Word>) = wordDao.insertWordCacheList(words)
}
