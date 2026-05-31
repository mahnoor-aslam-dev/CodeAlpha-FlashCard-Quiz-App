package com.example.data

import kotlinx.coroutines.flow.Flow

class FlashcardRepository(private val flashcardDao: FlashcardDao) {

    val allFlashcards: Flow<List<Flashcard>> = flashcardDao.getAllFlashcards()

    suspend fun insert(flashcard: Flashcard): Long {
        return flashcardDao.insertFlashcard(flashcard)
    }

    suspend fun update(flashcard: Flashcard) {
        flashcardDao.updateFlashcard(flashcard)
    }

    suspend fun delete(flashcard: Flashcard) {
        flashcardDao.deleteFlashcard(flashcard)
    }

    suspend fun seedSampleFlashcards() {
        val samples = listOf(
            Flashcard(question = "What is the capital of Japan?", answer = "Tokyo"),
            Flashcard(question = "What is the powerhouse of the cell?", answer = "Mitochondria"),
            Flashcard(question = "Which planet is known as the Red Planet?", answer = "Mars"),
            Flashcard(question = "How many bones are in the adult human body?", answer = "206"),
            Flashcard(question = "Who painted the Mona Lisa?", answer = "Leonardo da Vinci")
        )
        for (sample in samples) {
            flashcardDao.insertFlashcard(sample)
        }
    }
}
