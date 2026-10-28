package com.example.wordlebattle.shared.model

enum class SkillLevel {
    EASY,
    MEDIUM,
    HARD;

    fun getLabel(): String = when (this) {
        EASY -> "Dễ"
        MEDIUM -> "Trung bình"
        HARD -> "Khó"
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
