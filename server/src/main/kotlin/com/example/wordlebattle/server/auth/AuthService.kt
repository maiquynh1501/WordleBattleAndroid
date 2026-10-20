package com.example.wordlebattle.server.auth

import com.example.wordlebattle.server.db.DatabaseFactory
import com.example.wordlebattle.server.db.PlayerRepository

class AuthService(
    private val playerRepository: PlayerRepository,
    private val autoCreateOnLogin: Boolean = false
) {

    fun login(payload: LoginRequestPayload): LoginResponsePayload {
        val u = payload.username.trim()
        val p = payload.password.trim()

        if (u.isEmpty() || p.isEmpty()) {
            return LoginResponsePayload(
                success = false,
                error = "Vui lòng nhập đầy đủ thông tin tài khoản và mật khẩu."
            )
        }

        var player = playerRepository.findByUsername(u)
        if (player == null) {
            if (autoCreateOnLogin) {
                player = playerRepository.createPlayer(
                    username = u,
                    plainPassword = p
                )
                println("[AuthService] Auto-created player account for: $u (${player.id}) [pvp=${player.pvpScore}, pve=${player.pveScore}, total=${player.totalScore}]")
            } else {
                return LoginResponsePayload(
                    success = false,
                    error = "Tài khoản không tồn tại."
                )
            }
        } else {
            val inputHash = DatabaseFactory.hashPassword(p)
            if (player.passwordHash != inputHash) {
                return LoginResponsePayload(
                    success = false,
                    error = "Mật khẩu không đúng."
                )
            }
        }

        println("[AuthService] Login successful for user: ${player.username} (${player.id}) [pvp=${player.pvpScore}, pve=${player.pveScore}, total=${player.totalScore}]")
        return LoginResponsePayload(
            success = true,
            playerId = player.id,
            username = player.username,
            pvpScore = player.pvpScore,
            pveScore = player.pveScore,
            totalScore = player.totalScore,
            error = null
        )
    }

    fun register(payload: RegisterRequestPayload): RegisterResponsePayload {
        val u = payload.username.trim()
        val p = payload.password.trim()

        if (u.isEmpty() || p.isEmpty()) {
            return RegisterResponsePayload(
                success = false,
                error = "Vui lòng nhập đầy đủ thông tin tài khoản và mật khẩu."
            )
        }

        if (u.length < 3 || u.length > 18) {
            return RegisterResponsePayload(
                success = false,
                error = "Tên người dùng phải từ 3–18 ký tự."
            )
        }

        if (!u.matches(Regex("^[a-zA-Z0-9_]+$"))) {
            return RegisterResponsePayload(
                success = false,
                error = "Tên người dùng chỉ gồm chữ cái, số và dấu gạch dưới (_)."
            )
        }

        if (p.length < 4) {
            return RegisterResponsePayload(
                success = false,
                error = "Mật khẩu phải có ít nhất 4 ký tự."
            )
        }

        val existing = playerRepository.findByUsername(u)
        if (existing != null) {
            return RegisterResponsePayload(
                success = false,
                error = "Tên người dùng đã tồn tại."
            )
        }

        val player = playerRepository.createPlayer(
            username = u,
            plainPassword = p
        )
        println("[AuthService] Registered new player account for: $u (${player.id}) [pvp=${player.pvpScore}, pve=${player.pveScore}, total=${player.totalScore}]")

        return RegisterResponsePayload(
            success = true,
            playerId = player.id,
            username = player.username,
            pvpScore = player.pvpScore,
            pveScore = player.pveScore,
            totalScore = player.totalScore,
            error = null
        )
    }
}

