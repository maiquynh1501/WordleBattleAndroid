package com.example.wordlebattle.server.leaderboard

import com.example.wordlebattle.server.db.MatchHistoryRepository
import com.example.wordlebattle.server.db.PlayerRepository
import com.example.wordlebattle.server.protocol.LeaderboardEntryDto

class LeaderboardService(
    private val playerRepository: PlayerRepository,
    private val matchHistoryRepository: MatchHistoryRepository
) {
    fun getLeaderboard(currentUserId: String = ""): List<LeaderboardEntryDto> {
        val allPlayers = playerRepository.getAllPlayers()
        val allHistory = matchHistoryRepository.getAllCompetitiveRecords()
        val historyByPlayer = allHistory.groupBy { it.playerId }

        val entries = allPlayers.map { player ->
            val pHistory = historyByPlayer[player.id] ?: emptyList()
            val winningGames = pHistory.filter { it.result == "win" && it.myGuesses > 0 }

            val avgOppScore = if (pHistory.isNotEmpty()) {
                pHistory.map { it.opponentTotalScore }.average()
            } else 0.0

            val avgGuesses = if (winningGames.isNotEmpty()) {
                winningGames.map { it.myGuesses.toDouble() }.average()
            } else 999.0

            val avgTime = if (winningGames.isNotEmpty()) {
                winningGames.map { it.myTime }.average()
            } else 99999.0

            LeaderboardEntryDto(
                id = player.id,
                username = player.username,
                totalScore = player.totalScore,
                avgOpponentScore = avgOppScore,
                avgGuessesWin = avgGuesses,
                avgTimeWin = avgTime,
                gamesPlayed = pHistory.size,
                wins = winningGames.size,
                isMe = (player.id == currentUserId)
            )
        }

        return entries.sortedWith(
            compareByDescending<LeaderboardEntryDto> { it.totalScore }
                .thenByDescending { it.avgOpponentScore }
                .thenBy { it.avgGuessesWin }
                .thenBy { it.avgTimeWin }
                .thenBy { it.username }
        )
    }
}
