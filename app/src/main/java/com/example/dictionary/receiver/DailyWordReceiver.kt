package com.example.dictionary.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.dictionary.data.local.AppDatabase
import com.example.dictionary.data.preferences.SettingsManager
import com.example.dictionary.utils.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class DailyWordReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settingsManager = SettingsManager(context)
        if (!settingsManager.isDailyNotificationEnabled) return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val flashcards = db.flashcardDao().getAllFlashcards().firstOrNull()
                val card = flashcards?.shuffled()?.firstOrNull()

                if (card != null) {
                    NotificationHelper.sendDailyWordNotification(
                        context,
                        card.wordTitle,
                        "${card.type} · ${card.meaning}"
                    )
                } else {
                    NotificationHelper.sendDailyWordNotification(
                        context,
                        "Expand Your Vocabulary",
                        "Open the dictionary app today to discover and study new words!"
                    )
                }
            } catch (e: Exception) {
                // Safely catch
            }
        }
    }
}
