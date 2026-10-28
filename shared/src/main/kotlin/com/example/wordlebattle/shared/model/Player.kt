package com.example.wordlebattle.shared.model

import kotlinx.serialization.Serializable

// A player account (table tblPlayer on the server). totalScore is derived (pvpScore + pveScore); tblPlayer does not store it
@Serializable
data class Player(
    val id: String,
    val username: String,
    val passwordHash: String,
    val pvpScore: Double = 0.0,
    val pveScore: Double = 0.0,
    val totalScore: Double = 0.0
)
