package com.example.wordlebattle.data.repository

import android.content.Context
import com.example.wordlebattle.data.local.AppDatabase
import com.example.wordlebattle.data.local.SessionManager
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.model.PlayerEntity
import java.util.UUID

class AuthRepository(context: Context) {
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
            gameHistory = history
        )
    }

    suspend fun login(username: String, password: String): Result<Player> {
        val trimmedU = username.trim()
        val trimmedP = password.trim()
        if (trimmedU.isEmpty() || trimmedP.isEmpty()) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập đầy đủ thông tin."))
        }
        val found = playerDao.getPlayerByUsername(trimmedU)
            ?: return Result.failure(IllegalArgumentException("Tài khoản không tồn tại."))
        if (found.passwordHash != trimmedP) {
            return Result.failure(IllegalArgumentException("Mật khẩu không đúng."))
        }

        sessionManager.setSessionId(found.id)
        val history = gameRecordDao.getRecordsForPlayer(found.id)
        val player = Player(
            id = found.id,
            username = found.username,
            passwordHash = found.passwordHash,
            totalScore = found.totalScore,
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
        if (playerDao.getPlayerByUsername(u) != null) {
            return Result.failure(IllegalArgumentException("Tên người dùng đã tồn tại."))
        }
        if (p.length < 4) {
            return Result.failure(IllegalArgumentException("Mật khẩu phải ít nhất 4 ký tự."))
        }

        val newEntity = PlayerEntity(
            id = UUID.randomUUID().toString(),
            username = u,
            passwordHash = p,
            totalScore = 0.0
        )
        playerDao.insertPlayer(newEntity)
        sessionManager.setSessionId(newEntity.id)

        val player = Player(
            id = newEntity.id,
            username = newEntity.username,
            passwordHash = newEntity.passwordHash,
            totalScore = 0.0,
            gameHistory = emptyList()
        )
        return Result.success(player)
    }

    fun logout() {
        sessionManager.clearSession()
    }
}
