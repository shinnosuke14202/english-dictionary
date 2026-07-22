package com.example.dictionary.model

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(tableName = "flashcards")
data class Flashcard(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "word_title") val wordTitle: String,
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "ipa") val ipa: String,
    @ColumnInfo(name = "meaning") val meaning: String,
    @ColumnInfo(name = "examples") val examples: List<String>,
    @ColumnInfo(name = "sound_url") val soundUrl: String,
    
    // Spaced Repetition Fields
    @ColumnInfo(name = "next_review") val nextReview: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "interval") val interval: Int = 0, // Days
    @ColumnInfo(name = "ease_factor") val easeFactor: Double = 2.5,
    @ColumnInfo(name = "repetitions") val repetitions: Int = 0,
    @ColumnInfo(name = "last_review") val lastReview: Long = System.currentTimeMillis()
) : Parcelable
