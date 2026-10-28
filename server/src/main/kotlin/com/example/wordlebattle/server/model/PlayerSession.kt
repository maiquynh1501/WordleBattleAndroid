package com.example.wordlebattle.server.model

import com.example.wordlebattle.shared.model.Player
import com.example.wordlebattle.server.network.ClientConnection
import java.util.UUID

data class PlayerSession(
    val id: String = UUID.randomUUID().toString(),
    @Volatile var player: Player,
    @Volatile var status: String = "idle",
    val connection: ClientConnection
) {
    val playerId: String get() = player.id
    val username: String get() = player.username
    var pvpScore: Double
        get() = player.pvpScore
        set(value) { player = player.copy(pvpScore = value) }
    var pveScore: Double
        get() = player.pveScore
        set(value) { player = player.copy(pveScore = value) }
    var totalScore: Double
        get() = player.totalScore
        set(value) { player = player.copy(totalScore = value) }
}
