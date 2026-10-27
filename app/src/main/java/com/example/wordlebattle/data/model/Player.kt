package com.example.wordlebattle.data.model

data class Player(
    val id: String,
    val username: String,
    val passwordHash: String,
    val totalScore: Double,
    val cachedPvpScore: Double? = null,
    val cachedPveScore: Double? = null,
    val isScoreSynced: Boolean = false,
    val gameHistory: List<GameRecord> = emptyList()
) {
    val pvpScore: Double
        get() = cachedPvpScore ?: gameHistory.filter { it.mode == "pvp" || it.mode == "multiplayer" }.sumOf { it.score }

    val pveScore: Double
        get() = cachedPveScore ?: gameHistory.filter { it.mode == "pve" }.sumOf { it.score }

    val computedTotalScore: Double
        get() = pvpScore + pveScore
}

