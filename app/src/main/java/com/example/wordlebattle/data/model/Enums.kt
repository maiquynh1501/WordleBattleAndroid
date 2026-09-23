package com.example.wordlebattle.data.model

enum class GameType {
    PRACTICE,
    PVE,
    PVP;

    fun toGameMode(): GameMode = when (this) {
        PRACTICE -> GameMode.PRACTICE
        PVE -> GameMode.PVE
        PVP -> GameMode.PVP
    }

    companion object {
        fun fromString(value: String): GameType = when (value.lowercase()) {
            "practice" -> PRACTICE
            "pve" -> PVE
            "pvp" -> PVP
            else -> PRACTICE
        }
    }
}

enum class GameMode {
    PRACTICE,
    PVE,
    PVP,
    SINGLEPLAYER,
    MULTIPLAYER;

    fun toValue(): String = name.lowercase()

    companion object {
        fun fromString(value: String): GameMode = when (value.lowercase()) {
            "practice" -> PRACTICE
            "pve" -> PVE
            "pvp" -> PVP
            "singleplayer" -> SINGLEPLAYER
            "multiplayer" -> MULTIPLAYER
            else -> PRACTICE
        }
    }
}

enum class TileStatus {
    CORRECT,
    PRESENT,
    ABSENT,
    EMPTY,
    ACTIVE;

    fun toValue(): String = name.lowercase()
}

enum class SkillLevel {
    EASY,
    MEDIUM,
    HARD;

    fun getLabel(): String = when (this) {
        EASY -> "Dễ"
        MEDIUM -> "Trung bình"
        HARD -> "Khó"
    }

    fun getLeaderboardLabel(): String = when (this) {
        EASY -> "Mới chơi"
        MEDIUM -> "Trung bình"
        HARD -> "Cao thủ"
    }

    companion object {
        fun fromString(value: String): SkillLevel = when (value.lowercase()) {
            "easy" -> EASY
            "medium" -> MEDIUM
            "hard" -> HARD
            else -> MEDIUM
        }
    }
}
