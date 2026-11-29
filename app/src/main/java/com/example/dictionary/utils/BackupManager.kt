package com.example.dictionary.utils

import android.content.Context
import android.content.Intent
import com.example.dictionary.data.local.AppDatabase
import com.google.gson.GsonBuilder
import kotlinx.coroutines.flow.firstOrNull

object BackupManager {
    suspend fun exportVocabularyJson(context: Context): String {
        val db = AppDatabase.getInstance(context)
        val flashcards = db.flashcardDao().getAllFlashcards().firstOrNull() ?: emptyList()
        val words = db.wordDao().getBookmarks().firstOrNull() ?: emptyList()

        val backupData = mapOf(
            "app" to "English Dictionary",
            "version" to 3,
            "exportTime" to System.currentTimeMillis(),
            "flashcardsCount" to flashcards.size,
            "bookmarksCount" to words.size,
            "flashcards" to flashcards,
            "bookmarks" to words
        )

        val gson = GsonBuilder().setPrettyPrinting().create()
        return gson.toJson(backupData)
    }

    fun shareVocabularyText(context: Context, jsonText: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "English Dictionary Backup")
            putExtra(Intent.EXTRA_TEXT, jsonText)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Vocabulary Backup")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
