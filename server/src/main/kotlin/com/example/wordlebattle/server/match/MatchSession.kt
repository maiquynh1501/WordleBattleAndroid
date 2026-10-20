package com.example.wordlebattle.server.match

/**
 * Server-side MatchSession representing an active PvP match.
 * All state is authoritative — clients cannot modify it directly.
 */
data class PlayerMatchState(
    val playerId: String,
    val username: String,
    val totalScore: Double,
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
    val guessCount: Int get() = guesses.size
    val totalAttempts: Int get() = guesses.size + timedOutCount
    val remainingGuesses: Int get() = (MAX_GUESSES - totalAttempts).coerceAtLeast(0)
    val isFinished: Boolean get() = solved || failed || disconnected || forfeited || totalAttempts >= MAX_GUESSES

    companion object {
        const val MAX_GUESSES = 6
    }
}

enum class MatchStatus {
    WAITING,
    ACTIVE,
    FINISHED
}

data class MatchSession(
    val matchId: String,
    val secretWord: String,
    val playerA: PlayerMatchState,
    val playerB: PlayerMatchState,
    var status: MatchStatus = MatchStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    var finishedAt: Long? = null,
    var winnerId: String? = null,
    var isDraw: Boolean = false
) {
    val leftPlayers: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    fun markPlayerLeft(playerId: String) {
        leftPlayers.add(playerId)
    }

    fun hasPlayerLeft(playerId: String): Boolean = leftPlayers.contains(playerId)

    fun haveBothPlayersLeft(): Boolean =
        leftPlayers.contains(playerA.playerId) && leftPlayers.contains(playerB.playerId)

    companion object {
        const val MAX_GUESSES = 6
        const val GUESS_TIMEOUT_SECONDS = 30
        const val WORD_LENGTH = 5
    }

    fun getPlayerState(playerId: String): PlayerMatchState? {
        return when (playerId) {
            playerA.playerId -> playerA
            playerB.playerId -> playerB
            else -> null
        }
    }

    fun getOpponentState(playerId: String): PlayerMatchState? {
        return when (playerId) {
            playerA.playerId -> playerB
            playerB.playerId -> playerA
            else -> null
        }
    }

    fun containsPlayer(playerId: String): Boolean {
        return playerA.playerId == playerId || playerB.playerId == playerId
    }

    fun areBothFinished(): Boolean {
        return playerA.isFinished && playerB.isFinished
    }

    fun shouldFinish(): Boolean {
        return playerA.solved || playerB.solved || areBothFinished() || playerA.disconnected || playerB.disconnected || playerA.forfeited || playerB.forfeited
    }

    /**
     * Determine the winner based on game rules:
     *  - if one forfeited or disconnected, the other player wins
     *  - if only one solved, that player wins
     *  - if both solved, fewer guesses wins
     *  - if both solved with same guess count, faster total time wins
     *  - if both failed, draw
     */
    fun determineResult() {
        if (status == MatchStatus.FINISHED) return
        status = MatchStatus.FINISHED
        finishedAt = System.currentTimeMillis()

        val aSolved = playerA.solved
        val bSolved = playerB.solved
        val aDisconnected = playerA.disconnected
        val bDisconnected = playerB.disconnected
        val aForfeited = playerA.forfeited
        val bForfeited = playerB.forfeited

        when {
            (aDisconnected || aForfeited) && (bDisconnected || bForfeited) -> {
                isDraw = true
            }
            aDisconnected || aForfeited -> {
                winnerId = playerB.playerId
            }
            bDisconnected || bForfeited -> {
                winnerId = playerA.playerId
            }
            aSolved && bSolved -> {
                when {
                    playerA.totalAttempts < playerB.totalAttempts -> winnerId = playerA.playerId
                    playerB.totalAttempts < playerA.totalAttempts -> winnerId = playerB.playerId
                    else -> {
                        val aTime = playerA.totalCompletionTime(createdAt)
                        val bTime = playerB.totalCompletionTime(createdAt)
                        when {
                            aTime < bTime -> winnerId = playerA.playerId
                            bTime < aTime -> winnerId = playerB.playerId
                            else -> isDraw = true
                        }
                    }
                }
            }
            aSolved -> winnerId = playerA.playerId
            bSolved -> winnerId = playerB.playerId
            else -> isDraw = true  // both failed
        }
    }

    private fun PlayerMatchState.totalCompletionTime(matchStartTime: Long): Long {
        val lastTimestamp = guessTimestamps.lastOrNull() ?: System.currentTimeMillis()
        return (lastTimestamp - matchStartTime).coerceAtLeast(0)
    }
}
