package com.example.wordlebattle.shared.protocol

import com.example.wordlebattle.shared.model.LeaderboardEntry
import com.example.wordlebattle.shared.model.MatchRecord
import com.example.wordlebattle.shared.model.OnlinePlayer
import kotlinx.serialization.Serializable

// Payloads of the JSON messages exchanged over TCP; one copy used by both the app and the server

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
    val matchId: String = "",
    // "pve" (scored) or "practice" (saved in the history, never scored)
    val mode: String = "pve"
)

@Serializable
data class PveMatchResultAckPayload(
    val success: Boolean,
    val matchId: String,
    val isDuplicate: Boolean = false,
    val error: String? = null,
    // The player's scores after this result, so the client can show them without a local copy
    val pvpScore: Double? = null,
    val pveScore: Double? = null,
    val totalScore: Double? = null
)

@Serializable
data class HistoryResponsePayload(
    val records: List<MatchRecord> = emptyList()
)

@Serializable
data class LeaderboardResponsePayload(
    val entries: List<LeaderboardEntry> = emptyList()
)

@Serializable
data class UpdateScorePayload(
    val pveScore: Double? = null,
    val pvpScore: Double? = null
)

@Serializable
data class OnlinePlayersUpdatePayload(
    val players: List<OnlinePlayer> = emptyList()
)

@Serializable
data class AllPlayersResponsePayload(
    val players: List<OnlinePlayer> = emptyList()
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

