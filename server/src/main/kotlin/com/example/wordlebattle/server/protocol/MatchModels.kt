package com.example.wordlebattle.server.protocol

import kotlinx.serialization.Serializable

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
data class OpponentProgressPayload(
    val matchId: String,
    val opponentGuessCount: Int,
    val opponentFinished: Boolean,
    val guess: String = "",
    val result: List<String> = emptyList()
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

