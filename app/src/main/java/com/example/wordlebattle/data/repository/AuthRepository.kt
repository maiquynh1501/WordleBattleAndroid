package com.example.wordlebattle.data.repository

import android.content.Context
import com.example.wordlebattle.data.local.AppDatabase
import com.example.wordlebattle.data.local.SessionManager
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.model.PlayerEntity
import java.util.UUID
import kotlinx.coroutines.launch

class AuthRepository(
    context: Context,
    private val tcpPvPRepository: TcpPvPRepositoryImpl = TcpPvPRepositoryImpl.getInstance()
) {
    private val db = AppDatabase.getInstance(context)
    private val playerDao = db.playerDao()
    private val gameRecordDao = db.gameRecordDao()
    private val sessionManager = SessionManager(context)

    suspend fun getSessionPlayer(): Player? {
        val id = sessionManager.getSessionId() ?: return null
        val entity = playerDao.getPlayerById(id) ?: return null
        val history = gameRecordDao.getRecordsForPlayer(id)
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

    suspend fun syncServerScores(username: String, pvpScore: Double, pveScore: Double, totalScore: Double) {
        val entity = playerDao.getPlayerByUsername(username) ?: return
        playerDao.updateScores(
            id = entity.id,
            pvpScore = pvpScore,
            pveScore = pveScore,
            totalScore = totalScore,
            isSynced = true
        )
    }

    suspend fun syncServerScore(username: String, serverScore: Double) {
        val entity = playerDao.getPlayerByUsername(username) ?: return
        playerDao.updateScores(
            id = entity.id,
            pvpScore = entity.pvpScore,
            pveScore = entity.pveScore,
            totalScore = serverScore,
            isSynced = true
        )
    }

    suspend fun syncServerProfile(
        username: String,
        serverPlayerId: String,
        serverScore: Double,
        serverPvpScore: Double = 0.0,
        serverPveScore: Double = 0.0
    ) {
        val entity = playerDao.getPlayerByUsername(username) ?: return
        if (entity.id != serverPlayerId) {
            gameRecordDao.updatePlayerIdForRecords(oldId = entity.id, newId = serverPlayerId)
            playerDao.deletePlayerById(entity.id)
        }
        playerDao.insertPlayer(
            PlayerEntity(
                id = serverPlayerId,
                username = entity.username,
                passwordHash = entity.passwordHash,
                totalScore = serverScore,
                pvpScore = serverPvpScore,
                pveScore = serverPveScore,
                isScoreSynced = true
            )
        )
        sessionManager.setSessionId(serverPlayerId)
    }

    suspend fun login(username: String, password: String): Result<Player> {
        val trimmedU = username.trim()
        val trimmedP = password.trim()
        if (trimmedU.isEmpty() || trimmedP.isEmpty()) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập đầy đủ thông tin."))
        }

        // 1. Authenticate with Server as the single source of truth
        val serverResult = tcpPvPRepository.loginWithServer(trimmedU, trimmedP)
        if (serverResult.isFailure) {
            return Result.failure(serverResult.exceptionOrNull() ?: IllegalArgumentException("Đăng nhập thất bại."))
        }

        val serverResp = serverResult.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Không nhận được phản hồi từ máy chủ."))

        val serverPlayerId = serverResp.playerId
            ?: return Result.failure(IllegalArgumentException(serverResp.error ?: "Đăng nhập thất bại."))
        val serverUsername = serverResp.username ?: trimmedU
        val serverTotalScore = serverResp.totalScore
        val serverPvpScore = serverResp.pvpScore
        val serverPveScore = serverResp.pveScore

        // 2. Reconcile with Room local cache
        val existing = playerDao.getPlayerByUsername(trimmedU)
        if (existing != null && existing.id != serverPlayerId) {
            // Migrate local records to server-authoritative UUID
            gameRecordDao.updatePlayerIdForRecords(oldId = existing.id, newId = serverPlayerId)
            playerDao.deletePlayerById(existing.id)
        }

        // Use server-authoritative scores with isScoreSynced = true
        val playerEntity = PlayerEntity(
            id = serverPlayerId,
            username = serverUsername,
            passwordHash = trimmedP,
            totalScore = serverTotalScore,
            pvpScore = serverPvpScore,
            pveScore = serverPveScore,
            isScoreSynced = true
        )
        playerDao.insertPlayer(playerEntity)
        sessionManager.setSessionId(serverPlayerId)

        // Request server history sync for competitive match records
        try {
            tcpPvPRepository.fetchHistory()
        } catch (_: Exception) {}

        val history = gameRecordDao.getRecordsForPlayer(serverPlayerId)
        val player = Player(
            id = serverPlayerId,
            username = serverUsername,
            passwordHash = trimmedP,
            totalScore = serverTotalScore,
            cachedPvpScore = serverPvpScore,
            cachedPveScore = serverPveScore,
            isScoreSynced = true,
            gameHistory = history
        )
        return Result.success(player)
    }

    suspend fun register(username: String, password: String): Result<Player> {
        val u = username.trim()
        val p = password.trim()
        if (u.length < 3 || u.length > 18) {
            return Result.failure(IllegalArgumentException("Tên người dùng từ 3–18 ký tự."))
        }
        if (!u.matches(Regex("^[a-zA-Z0-9_]+$"))) {
            return Result.failure(IllegalArgumentException("Tên chỉ gồm chữ cái, số và dấu _."))
        }
        if (p.length < 4) {
            return Result.failure(IllegalArgumentException("Mật khẩu phải ít nhất 4 ký tự."))
        }
        if (playerDao.getPlayerByUsername(u) != null) {
            return Result.failure(IllegalArgumentException("Tên người dùng đã tồn tại."))
        }

        // 1. Explicit registration with Server as the single source of truth
        val serverResult = tcpPvPRepository.registerWithServer(u, p)
        if (serverResult.isFailure) {
            return Result.failure(serverResult.exceptionOrNull() ?: IllegalArgumentException("Đăng ký thất bại."))
        }

        val serverResp = serverResult.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Không nhận được phản hồi từ máy chủ."))

        if (!serverResp.success || serverResp.playerId == null) {
            return Result.failure(IllegalArgumentException(serverResp.error ?: "Đăng ký thất bại."))
        }

        val serverPlayerId = serverResp.playerId
        val serverUsername = serverResp.username ?: u
        val serverTotalScore = serverResp.totalScore
        val serverPvpScore = serverResp.pvpScore
        val serverPveScore = serverResp.pveScore

        // 2. Save into Room local cache with isScoreSynced = true
        val playerEntity = PlayerEntity(
            id = serverPlayerId,
            username = serverUsername,
            passwordHash = p,
            totalScore = serverTotalScore,
            pvpScore = serverPvpScore,
            pveScore = serverPveScore,
            isScoreSynced = true
        )
        playerDao.insertPlayer(playerEntity)
        sessionManager.setSessionId(serverPlayerId)

        val player = Player(
            id = serverPlayerId,
            username = serverUsername,
            passwordHash = p,
            totalScore = serverTotalScore,
            cachedPvpScore = serverPvpScore,
            cachedPveScore = serverPveScore,
            isScoreSynced = true,
            gameHistory = emptyList()
        )
        return Result.success(player)
    }


    fun logout() {
        try {
            com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().currentUserId = null
            com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().currentUsername = null
            com.example.wordlebattle.data.network.TcpSocketClient.getInstance().disconnect()
        } catch (_: Exception) {}
        sessionManager.clearSession()
    }
}
