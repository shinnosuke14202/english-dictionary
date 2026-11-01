package com.example.dictionary.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.dictionary.data.local.word.WordDao
import com.example.dictionary.data.local.word.FlashcardDao
import com.example.dictionary.model.Word
import com.example.dictionary.model.Flashcard
import com.example.dictionary.utils.Converters

@Database(entities = [Word::class, Flashcard::class], version = 5, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun flashcardDao(): FlashcardDao

    companion object {
        private const val DATABASE_NAME = "words.db"

        @Volatile
        private var _instance: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase {
            synchronized(this) {
                var instance = _instance
                if (instance == null) {
                    instance = Room.databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        DATABASE_NAME
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    _instance = instance
                }
                return instance
            }
        }
    }
}
