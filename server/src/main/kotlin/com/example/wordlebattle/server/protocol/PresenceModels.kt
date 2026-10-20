package com.example.wordlebattle.server.protocol

import kotlinx.serialization.Serializable

@Serializable
data class OnlinePlayerDto(
    val id: String,
    val username: String,
    val totalScore: Double,
    val pvpScore: Double = 0.0,
    val status: String = "idle"
)

@Serializable
data class OnlinePlayersUpdatePayload(
    val players: List<OnlinePlayerDto>
)

@Serializable
data class AllPlayersResponsePayload(
    val players: List<OnlinePlayerDto> = emptyList()
)

@Serializable
data class PveMatchResultPayload(
    val result: String,
    val guesses: Int = 0,
    val timeSeconds: Double = 0.0,
    val opponentUsername: String = "Wordle Bot",
    val matchId: String = ""
)

@Serializable
data class PveMatchResultAckPayload(
    val success: Boolean,
    val matchId: String,
    val isDuplicate: Boolean = false,
    val error: String? = null
)

@Serializable
data class MatchHistoryRecordDto(
    val id: String,
    val matchId: String,
    val playerId: String,
    val opponentId: String,
    val opponentUsername: String,
    val opponentTotalScore: Double,
    val result: String,
    val score: Double,
    val myGuesses: Int,
    val opponentGuesses: Int,
    val myTime: Double,
    val opponentTime: Double,
    val mode: String,
    val secretWord: String = "",
    val date: String,
    val createdAt: Long
)

@Serializable
data class HistoryResponsePayload(
    val records: List<MatchHistoryRecordDto>
)

@Serializable
data class LeaderboardEntryDto(
    val id: String,
    val username: String,
    val totalScore: Double,
    val avgOpponentScore: Double = 0.0,
    val avgGuessesWin: Double = 0.0,
    val avgTimeWin: Double = 0.0,
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val isMe: Boolean = false
)

@Serializable
data class LeaderboardResponsePayload(
    val entries: List<LeaderboardEntryDto>
)

@Serializable
data class UpdateScorePayload(
    val pveScore: Double? = null,
    val pvpScore: Double? = null
)

@Serializable
data class SetPlayerStatusPayload(
    val status: String
)
