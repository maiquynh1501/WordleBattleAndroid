package com.example.wordlebattle.data.network

import kotlinx.serialization.Serializable

@Serializable
data class Message(
    val type: String,
    val payload: String = ""
)

@Serializable
data class LoginRequestPayload(
    val username: String,
    val password: String = "",
    // SHA-256 of the password, used for automatic re-login from the stored session
    val passwordHash: String = ""
)

@Serializable
data class LoginResponsePayload(
    val success: Boolean,
    val playerId: String? = null,
    val username: String? = null,
    val pvpScore: Double = 0.0,
    val pveScore: Double = 0.0,
    val totalScore: Double = 0.0,
    val error: String? = null
)

@Serializable
data class RegisterRequestPayload(
    val username: String,
    val password: String = ""
)

@Serializable
data class RegisterResponsePayload(
    val success: Boolean,
    val playerId: String? = null,
    val username: String? = null,
    val pvpScore: Double = 0.0,
    val pveScore: Double = 0.0,
    val totalScore: Double = 0.0,
    val error: String? = null
)


@Serializable
data class PveMatchResultPayload(
    val result: String,
    val guesses: Int = 0,
    val timeSeconds: Double = 0.0,
    val opponentId: String = "bot",
    val opponentUsername: String = "Bot",
    val opponentGuesses: Int = 6,
    val secretWord: String = "",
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
    val records: List<MatchHistoryRecordDto> = emptyList()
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
    val entries: List<LeaderboardEntryDto> = emptyList()
)

@Serializable
data class UpdateScorePayload(
    val pveScore: Double? = null,
    val pvpScore: Double? = null
)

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
    val players: List<OnlinePlayerDto> = emptyList()
)

@Serializable
data class AllPlayersResponsePayload(
    val players: List<OnlinePlayerDto> = emptyList()
)

@Serializable
data class SendInvitePayload(
    val targetId: String
)

@Serializable
data class ReceiveInvitePayload(
    val fromId: String,
    val fromUsername: String,
    val fromScore: Double
)

@Serializable
data class RespondInvitePayload(
    val fromId: String,
    val accept: Boolean
)

@Serializable
data class InviteResultPayload(
    val targetId: String,
    val accepted: Boolean,
    val reason: String? = null
)

@Serializable
data class OpponentDto(
    val id: String,
    val username: String,
    val totalScore: Double
)

@Serializable
data class GameStartPayload(
    val matchId: String,
    val maxGuesses: Int = 6,
    val guessTimeoutSeconds: Int = 30,
    val wordLength: Int = 5,
    val opponent: OpponentDto
)

@Serializable
data class SubmitGuessPayload(
    val matchId: String,
    val guess: String
)

@Serializable
data class GuessResultPayload(
    val matchId: String,
    val guess: String,
    val result: List<String>,
    val guessNumber: Int,
    val isCorrect: Boolean,
    val remainingGuesses: Int
)

@Serializable
data class GuessErrorPayload(
    val matchId: String,
    val reason: String
)

@Serializable
data class GuessTimeoutPayload(
    val matchId: String,
    val guessNumber: Int,
    val remainingGuesses: Int
)

@Serializable
data class OpponentProgressPayload(
    val matchId: String,
    val opponentGuessCount: Int,
    val opponentFinished: Boolean,
    val guess: String = "",
    val result: List<String> = emptyList()
)

@Serializable
data class MatchEndPayload(
    val matchId: String,
    val winnerId: String? = null,
    val isDraw: Boolean = false,
    val reason: String,
    val secretWord: String,
    val yourGuesses: Int,
    val opponentGuesses: Int,
    val yourSolved: Boolean,
    val opponentSolved: Boolean,
    val yourTotalScore: Double = 0.0,
    val opponentTotalScore: Double = 0.0
)

@Serializable
data class RematchRequestPayload(
    val matchId: String
)

@Serializable
data class ReceiveRematchPayload(
    val matchId: String,
    val fromId: String,
    val fromUsername: String
)

@Serializable
data class RematchResponsePayload(
    val matchId: String,
    val accept: Boolean
)

@Serializable
data class CancelRematchPayload(
    val matchId: String
)

@Serializable
data class RematchResultPayload(
    val matchId: String,
    val accepted: Boolean,
    val reason: String? = null,
    val opponentUsername: String? = null
)

@Serializable
data class LeaveMatchPayload(
    val matchId: String
)

@Serializable
data class CancelInvitePayload(
    val fromId: String = "",
    val targetId: String = ""
)

@Serializable
data class SetPlayerStatusPayload(
    val status: String
)

