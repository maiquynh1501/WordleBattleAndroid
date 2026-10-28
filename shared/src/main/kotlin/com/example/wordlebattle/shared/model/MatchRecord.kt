package com.example.wordlebattle.shared.model

import kotlinx.serialization.Serializable

// One finished game of one player (table tblMatchHistory). score and date are derived from result and createdAt
@Serializable
data class MatchRecord(
    val id: String,
    val matchId: String,
    val playerId: String,
    val opponentId: String,
    val opponentUsername: String,
    val opponentTotalScore: Double,
    val result: String, // "win" | "draw" | "loss"
    val score: Double,
    val myGuesses: Int,
    val opponentGuesses: Int,
    val myTime: Double,
    val opponentTime: Double,
    val mode: String, // "pvp" | "pve" | "practice"
    val secretWord: String = "",
    val createdAt: Long,
    val date: String
)
