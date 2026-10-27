package com.example.wordlebattle.data.dictionary

import com.example.wordlebattle.data.model.TileStatus

data class GuessResult(
    val word: String,
    val tiles: List<TileStatus>
)
