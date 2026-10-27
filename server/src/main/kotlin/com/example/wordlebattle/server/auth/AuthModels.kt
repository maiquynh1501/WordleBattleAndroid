package com.example.wordlebattle.server.auth

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestPayload(
    val username: String,
    val password: String = "",
    // SHA-256 of the password, sent by clients re-authenticating from their local session
    // so the plain password never has to be stored on the device.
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

