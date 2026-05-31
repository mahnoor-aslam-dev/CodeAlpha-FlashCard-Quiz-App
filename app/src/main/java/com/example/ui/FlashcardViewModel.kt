package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Flashcard
import com.example.data.FlashcardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FlashcardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FlashcardRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = FlashcardRepository(database.flashcardDao())

        // Seed if first run / empty
        viewModelScope.launch {
            val currentCards = repository.allFlashcards.first()
            if (currentCards.isEmpty()) {
                repository.seedSampleFlashcards()
            }
        }
    }

    val flashcards: StateFlow<List<Flashcard>> = repository.allFlashcards
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isAnswerRevealed = MutableStateFlow(false)
    val isAnswerRevealed: StateFlow<Boolean> = _isAnswerRevealed.asStateFlow()

    fun nextCard() {
        val currentList = flashcards.value
        if (currentList.isNotEmpty()) {
            _currentIndex.value = (_currentIndex.value + 1) % currentList.size
            _isAnswerRevealed.value = false
        }
    }

    fun previousCard() {
        val currentList = flashcards.value
        if (currentList.isNotEmpty()) {
            _currentIndex.value = if (_currentIndex.value <= 0) {
                currentList.size - 1
            } else {
                _currentIndex.value - 1
            }
            _isAnswerRevealed.value = false
        }
    }

    fun setAnswerRevealed(revealed: Boolean) {
        _isAnswerRevealed.value = revealed
    }

    fun toggleAnswerRevealed() {
        _isAnswerRevealed.value = !_isAnswerRevealed.value
    }

    fun addFlashcard(question: String, answer: String) {
        viewModelScope.launch {
            if (question.isNotBlank() && answer.isNotBlank()) {
                val newCard = Flashcard(question = question.trim(), answer = answer.trim())
                repository.insert(newCard)
                // If it's the first card added, make sure index points to 0
                if (flashcards.value.isEmpty()) {
                    _currentIndex.value = 0
                }
            }
        }
    }

    fun updateFlashcard(flashcard: Flashcard, question: String, answer: String) {
        viewModelScope.launch {
            if (question.isNotBlank() && answer.isNotBlank()) {
                val updated = flashcard.copy(question = question.trim(), answer = answer.trim())
                repository.update(updated)
            }
        }
    }

    fun deleteFlashcard(flashcard: Flashcard) {
        viewModelScope.launch {
            val list = flashcards.value
            val deletedIndex = list.indexOfFirst { it.id == flashcard.id }
            repository.delete(flashcard)
            
            // Adjust current index gracefully if we delete the current card
            if (list.size <= 1) {
                _currentIndex.value = 0
            } else if (deletedIndex == _currentIndex.value) {
                _currentIndex.value = if (_currentIndex.value >= list.size - 1) {
                    list.size - 2
                } else {
                    _currentIndex.value
                }
            } else if (deletedIndex < _currentIndex.value) {
                _currentIndex.value = _currentIndex.value - 1
            }
            _isAnswerRevealed.value = false
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            // Delete all current first
            val currentList = flashcards.value
            for (card in currentList) {
                repository.delete(card)
            }
            repository.seedSampleFlashcards()
            _currentIndex.value = 0
            _isAnswerRevealed.value = false
        }
    }

    // Factory for ViewModel to pass application context
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(FlashcardViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return FlashcardViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
