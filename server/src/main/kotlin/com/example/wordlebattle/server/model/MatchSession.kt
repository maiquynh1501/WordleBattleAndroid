package com.example.wordlebattle.server.model

/**
 * Server-side MatchSession representing an active PvP match.
 * All state is authoritative — clients cannot modify it directly.
 */
data class MatchSession(
    val matchId: String,
    val secretWord: String,
    val playerA: PlayerMatchState,
    val playerB: PlayerMatchState,
    var status: MatchStatus = MatchStatus.ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    var finishedAt: Long? = null,
    var winner: PlayerMatchState? = null,
    var isDraw: Boolean = false
) {
    val winnerId: String? get() = winner?.playerId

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
     *  - the first player to guess the word wins (the match ends at that guess)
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
                winner = playerB
            }
            bDisconnected || bForfeited -> {
                winner = playerA
            }
            // The match ends at the first correct guess (shouldFinish), so at most one player has solved it
            aSolved -> winner = playerA
            bSolved -> winner = playerB
            else -> isDraw = true  // both failed
        }
    }

}
