package com.example.wordlebattle.data.repository

import android.content.Context
import com.example.wordlebattle.data.local.AppDatabase
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.model.PlayerEntity

class GameRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val playerDao = db.playerDao()
    private val gameRecordDao = db.gameRecordDao()

    suspend fun saveGameResult(player: Player, record: GameRecord): Player {
        // Save record to DB
        gameRecordDao.insertRecord(record)

        // Update player total score
        val newTotalScore = player.totalScore + record.score
        playerDao.updatePlayer(
            PlayerEntity(
                id = player.id,
                username = player.username,
                passwordHash = player.passwordHash,
                totalScore = newTotalScore
            )
        )

        val updatedHistory = gameRecordDao.getRecordsForPlayer(player.id)
        return player.copy(
            totalScore = newTotalScore,
            gameHistory = updatedHistory
        )
    }

    suspend fun getPlayer(playerId: String): Player? {
        val entity = playerDao.getPlayerById(playerId) ?: return null
        val history = gameRecordDao.getRecordsForPlayer(playerId)
        return Player(
            id = entity.id,
            username = entity.username,
            passwordHash = entity.passwordHash,
            totalScore = entity.totalScore,
            gameHistory = history
        )
    }
}
