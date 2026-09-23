package com.example.wordlebattle.data.dictionary

import com.example.wordlebattle.data.model.TileStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordleDictionaryTest {

    @Test
    fun testDictionarySizes() {
        assertEquals(2315, WordleDictionary.VALID_GUESSES.size)
        assertEquals(2102, WordleDictionary.ANSWER_WORDS.size)
    }

    @Test
    fun testAnswerWordsSubsetOfValidGuesses() {
        val validSet = WordleDictionary.VALID_GUESSES_SET
        for (word in WordleDictionary.ANSWER_WORDS) {
            assertTrue("Word $word from ANSWER_WORDS must be in VALID_GUESSES", validSet.contains(word))
        }
    }

    @Test
    fun testGetRandomWord() {
        val word = WordleDictionary.getRandomWord()
        assertTrue(WordleDictionary.ANSWER_WORDS.contains(word))
    }

    @Test
    fun testIsValidWord() {
        assertTrue(WordleDictionary.isValidWord("STARE"))
        assertTrue(WordleDictionary.isValidWord("stare"))
        assertFalse(WordleDictionary.isValidWord("INVALID"))
        assertFalse(WordleDictionary.isValidWord("12345"))
        assertFalse(WordleDictionary.isValidWord("STAR"))
    }

    @Test
    fun testCheckGuessExactMatch() {
        val tiles = WordleDictionary.checkGuess("STARE", "STARE")
        assertEquals(List(5) { TileStatus.CORRECT }, tiles)
    }

    @Test
    fun testCheckGuessPartialMatch() {
        // Secret: STARE
        // Guess:  SLATE
        // Matches: S(C), L(A), A(C), T(P), E(C)
        val tiles = WordleDictionary.checkGuess("SLATE", "STARE")
        assertEquals(TileStatus.CORRECT, tiles[0]) // S
        assertEquals(TileStatus.ABSENT, tiles[1])  // L
        assertEquals(TileStatus.CORRECT, tiles[2]) // A
        assertEquals(TileStatus.PRESENT, tiles[3]) // T
        assertEquals(TileStatus.CORRECT, tiles[4]) // E
    }
}
