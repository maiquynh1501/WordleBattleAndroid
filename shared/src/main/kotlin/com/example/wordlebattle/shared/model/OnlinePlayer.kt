package com.example.wordlebattle.shared.model

import kotlinx.serialization.Serializable

// A player as shown in the online list, with presence status
@Serializable
data class OnlinePlayer(
    override val id: String,
    override val username: String,
    override val totalScore: Double,
    val pvpScore: Double = 0.0,
    val status: String = "idle" // "idle" | "busy" | "offline"
) : GameOpponent
