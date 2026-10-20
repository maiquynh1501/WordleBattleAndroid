package com.example.wordlebattle.server.protocol

import kotlinx.serialization.Serializable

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
data class MatchReadyPayload(
    val matchId: String,
    val opponent: OpponentDto
)

@Serializable
data class CancelInvitePayload(
    val fromId: String = "",
    val targetId: String = ""
)
