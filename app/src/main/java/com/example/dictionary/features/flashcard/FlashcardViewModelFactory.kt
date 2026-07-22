package com.example.dictionary.features.flashcard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.dictionary.data.local.word.FlashcardRepository
import com.example.dictionary.network.DictionarySite

class FlashcardViewModelFactory(
    private val repository: FlashcardRepository,
    private val dictionarySite: DictionarySite
): ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FlashcardViewModel::class.java)) {
            return FlashcardViewModel(repository, dictionarySite) as T
        }
        throw IllegalArgumentException("Unknown Viewmodel")
    }
}
