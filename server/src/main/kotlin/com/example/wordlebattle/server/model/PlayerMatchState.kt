package com.example.wordlebattle.server.model

import com.example.wordlebattle.shared.model.Player
// State of one player inside a MatchSession (composition: lives and dies with the match)
data class PlayerMatchState(
    val id: String = java.util.UUID.randomUUID().toString(),
    val player: Player,
    val guesses: MutableList<String> = mutableListOf(),
    val results: MutableList<List<String>> = mutableListOf(),
    var solved: Boolean = false,
    var failed: Boolean = false,
    var disconnected: Boolean = false,
    var forfeited: Boolean = false,
    var guessTimestamps: MutableList<Long> = mutableListOf(),
    var lastGuessStartTime: Long = System.currentTimeMillis(),
    var timedOutCount: Int = 0
) {
    val playerId: String get() = player.id
    val username: String get() = player.username
    val totalScore: Double get() = player.totalScore
    val guessCount: Int get() = guesses.size
    val totalAttempts: Int get() = guesses.size + timedOutCount
    val remainingGuesses: Int get() = (MAX_GUESSES - totalAttempts).coerceAtLeast(0)
    val isFinished: Boolean get() = solved || failed || disconnected || forfeited || totalAttempts >= MAX_GUESSES

    companion object {
        const val MAX_GUESSES = 6
    }
}
