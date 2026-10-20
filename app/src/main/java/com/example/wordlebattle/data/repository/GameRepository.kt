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

    suspend fun saveGameResult(player: Player, record: GameRecord, authoritativeTotalScore: Double? = null): Player {
        // Save record to DB
        gameRecordDao.insertRecord(record)

        val updatedHistory = gameRecordDao.getRecordsForPlayer(player.id)
        val persistentPlayer = playerDao.getPlayerById(player.id)
        val curPvp = persistentPlayer?.pvpScore ?: player.pvpScore
        val curPve = persistentPlayer?.pveScore ?: player.pveScore
        val curTotal = persistentPlayer?.totalScore ?: player.totalScore
        val isSynced = persistentPlayer?.isScoreSynced ?: player.isScoreSynced

        // Determine updated scores:
        // 1. Authoritative server total score takes absolute precedence (e.g. from PvP MATCH_END).
        // 2. For competitive modes without an immediate server total, increment the component score and totalScore.
        // 3. For practice mode or unranked games, keep persistent scores unchanged.
        // NEVER recalculate and overwrite totalScore using incomplete local history.
        val (newPvp, newPve, newTotal) = when {
            authoritativeTotalScore != null -> {
                val delta = authoritativeTotalScore - curTotal
                val updatedPvp = if (record.mode == "pvp" || record.mode == "multiplayer") curPvp + delta else curPvp
                val updatedPve = if (record.mode == "pve") curPve + delta else curPve
                Triple(updatedPvp, updatedPve, authoritativeTotalScore)
            }
            record.mode == "practice" || record.mode == "singleplayer" -> {
                Triple(curPvp, curPve, curTotal)
            }
            record.mode == "pve" -> {
                val updatedPve = curPve + record.score
                Triple(curPvp, updatedPve, curPvp + updatedPve)
            }
            else -> { // pvp or multiplayer
                val updatedPvp = curPvp + record.score
                Triple(updatedPvp, curPve, updatedPvp + curPve)
            }
        }

        playerDao.updatePlayer(
            PlayerEntity(
                id = player.id,
                username = player.username,
                passwordHash = player.passwordHash,
                totalScore = newTotal,
                pvpScore = newPvp,
                pveScore = newPve,
                isScoreSynced = isSynced
            )
        )

        return player.copy(
            totalScore = newTotal,
            cachedPvpScore = newPvp,
            cachedPveScore = newPve,
            isScoreSynced = isSynced,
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
            cachedPvpScore = if (entity.isScoreSynced) entity.pvpScore else null,
            cachedPveScore = if (entity.isScoreSynced) entity.pveScore else null,
            isScoreSynced = entity.isScoreSynced,
            gameHistory = history
        )
    }
}
