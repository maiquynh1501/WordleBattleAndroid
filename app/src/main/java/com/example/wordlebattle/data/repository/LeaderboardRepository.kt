package com.example.wordlebattle.data.repository

import android.content.Context
import com.example.wordlebattle.data.local.AppDatabase
import com.example.wordlebattle.data.model.Player

data class LeaderboardEntry(
    val id: String,
    val username: String,
    val totalScore: Double,
    val avgOpponentScore: Double,
    val avgGuessesWin: Double,
    val avgTimeWin: Double,
    val gamesPlayed: Int,
    val wins: Int,
    val isMe: Boolean
)

class LeaderboardRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val playerDao = db.playerDao()
    private val gameRecordDao = db.gameRecordDao()

    suspend fun getLeaderboard(currentUserId: String): List<LeaderboardEntry> {
        val botEntries = BotRepository.BOTS.map { bot ->
            LeaderboardEntry(
                id = bot.id,
                username = bot.username,
                totalScore = bot.totalScore,
                avgOpponentScore = bot.avgOpponentScore,
                avgGuessesWin = bot.avgGuessesWin,
                avgTimeWin = bot.avgTimeWin,
                gamesPlayed = bot.gamesPlayed,
                wins = Math.round(bot.gamesPlayed * 0.55).toInt(),
                isMe = false
            )
        }

        val playerEntities = playerDao.getAllPlayers()
        val playerEntries = playerEntities.map { entity ->
            val history = gameRecordDao.getRecordsForPlayer(entity.id)
            val winningGames = history.filter { it.result == "win" && it.myGuesses > 0 }
            
            val avgOpponentScore = if (history.isNotEmpty()) {
                history.sumOf { it.opponentTotalScore } / history.size
            } else 0.0

            val avgGuessesWin = if (winningGames.isNotEmpty()) {
                winningGames.sumOf { it.myGuesses }.toDouble() / winningGames.size
            } else 999.0

            val avgTimeWin = if (winningGames.isNotEmpty()) {
                winningGames.sumOf { it.myTime } / winningGames.size
            } else 99999.0

            LeaderboardEntry(
                id = entity.id,
                username = entity.username,
                totalScore = entity.totalScore,
                avgOpponentScore = avgOpponentScore,
                avgGuessesWin = avgGuessesWin,
                avgTimeWin = avgTimeWin,
                gamesPlayed = history.size,
                wins = winningGames.size,
                isMe = entity.id == currentUserId
            )
        }

        val allEntries = (botEntries + playerEntries).toMutableList()

        // Exact sorting from prototype:
        // 1. Total score DESC
        // 2. Average opponent score DESC
        // 3. Average successful guesses ASC
        // 4. Average successful completion time ASC
        allEntries.sortWith(
            compareByDescending<LeaderboardEntry> { it.totalScore }
                .thenByDescending { it.avgOpponentScore }
                .thenBy { it.avgGuessesWin }
                .thenBy { it.avgTimeWin }
        )

        return allEntries
    }
}
