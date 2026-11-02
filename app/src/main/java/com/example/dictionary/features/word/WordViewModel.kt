package com.example.dictionary.features.word

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dictionary.data.local.word.WordRepository
import com.example.dictionary.model.Word
import com.example.dictionary.network.DictionarySite
import com.example.dictionary.utils.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WordViewModel(
    private val repository: WordRepository,
    private val dictionarySite: DictionarySite
) : ViewModel() {

    private val _wordUiState = MutableStateFlow<UiState<List<Word>>>(UiState.Success(emptyList()))
    val wordUiState: StateFlow<UiState<List<Word>>> = _wordUiState.asStateFlow()

    private val _suggestUiState = MutableStateFlow<UiState<List<String>>>(UiState.Success(emptyList()))
    val suggestUiState: StateFlow<UiState<List<String>>> = _suggestUiState.asStateFlow()

    private val _bookmarks = MutableStateFlow<List<Word>>(emptyList())
    val bookmarks: StateFlow<List<Word>> = _bookmarks.asStateFlow()

    init {
        getAllWords()
    }

    fun getWordMeaning(word: String) {
        if (word.isBlank()) return
        _wordUiState.value = UiState.Loading
        viewModelScope.launch {
            try {
                // Check local offline cache
                val cachedWords = withContext(Dispatchers.IO) {
                    repository.getCachedWordsByTitle(word.trim())
                }

                val networkResults = runCatching {
                    withContext(Dispatchers.IO) {
                        dictionarySite.getWordMeaning(word)
                    }
                }.getOrNull()

                if (!networkResults.isNullOrEmpty()) {
                    // Cache fresh results to local database
                    withContext(Dispatchers.IO) {
                        repository.insertWordCacheList(networkResults)
                    }
                    _wordUiState.value = UiState.Success(networkResults)
                } else if (cachedWords.isNotEmpty()) {
                    // Serve cached definitions offline
                    _wordUiState.value = UiState.Success(cachedWords)
                } else {
                    _wordUiState.value = UiState.Error("No definitions found for '$word'.")
                }
            } catch (e: Exception) {
                _wordUiState.value = UiState.Error(e.message ?: "An error occurred!")
            }
        }
    }

    fun getWordSuggestion(word: String) {
        if (word.isBlank()) {
            _suggestUiState.value = UiState.Success(emptyList())
            return
        }
        viewModelScope.launch {
            try {
                val results = withContext(Dispatchers.IO) {
                    dictionarySite.getSearchSuggestions(word)
                }
                _suggestUiState.value = UiState.Success(results)
            } catch (e: Exception) {
                _suggestUiState.value = UiState.Error(e.message ?: "An error occurred!")
            }
        }
    }

    fun clearSuggestions() {
        _suggestUiState.value = UiState.Success(emptyList())
    }

    private fun getAllWords() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.getAllWords().collect {
                _bookmarks.value = it
            }
        }
    }

    fun toggleBookmark(word: Word) {
        viewModelScope.launch(Dispatchers.IO) {
            val isBookmarked = _bookmarks.value.any { it.title == word.title }
            if (isBookmarked) {
                repository.deleteWord(word)
            } else {
                repository.insertWord(word)
            }
        }
    }

    fun deleteWordsByTitles(titles: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.deleteWordsByTitles(titles)
            } catch (e: Exception) {
                // Log error
            }
        }
    }

    fun isBookmarked(wordTitle: String): Flow<Boolean> = bookmarks.map { list ->
        list.any { it.title.equals(wordTitle, ignoreCase = true) }
    }
}
