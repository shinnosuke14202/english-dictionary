package com.example.dictionary.model

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity
data class Word(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "ipa") val ipa: String,
    @ColumnInfo(name = "soundUrl") val soundUrl: String,
    @ColumnInfo(name = "meaning") val meaning: String,
    @ColumnInfo(name = "examples") val examples: List<String>,
    @ColumnInfo(name = "synonyms") val synonyms: List<String> = emptyList(),
    @ColumnInfo(name = "antonyms") val antonyms: List<String> = emptyList(),
    @ColumnInfo(name = "translations") val translations: Map<String, String> = emptyMap(),
    @ColumnInfo(name = "source") val source: String = "FreeDictionaryAPI.com",
    @ColumnInfo(name = "quotes") val quotes: List<String> = emptyList(),
    @ColumnInfo(name = "isBookmarked") val isBookmarked: Boolean = false
) : Parcelable
