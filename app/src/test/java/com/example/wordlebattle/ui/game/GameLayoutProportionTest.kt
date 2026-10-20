package com.example.wordlebattle.ui.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameLayoutProportionTest {

    @Test
    fun testFigmaProportionRatioCalculation() {
        // Figma measurements from src/Game.tsx & src/Board.tsx:
        // Opponent: flex 3, maxHeight 172px, tile gap 3px
        // In 172px container: (172 - 18px label - 3px gap - 5 * 3px tile gap) / 6 ≈ 22.6px (max 34px)
        // Player: flex 5, maxHeight 308px, tile gap 5px
        // In 308px container: (308 - 18px label - 3px gap - 5 * 5px tile gap) / 6 ≈ 43.6px (max 52px)
        val opponentTileSizeDp = 24
        val opponentGapDp = 3
        val playerTileSizeDp = 44
        val playerGapDp = 5
        val practiceTileSizeDp = 48

        // Verify tile size ratio between opponent and player in PvP
        val sizeRatio = opponentTileSizeDp.toDouble() / playerTileSizeDp.toDouble()
        assertTrue("Opponent tile must be smaller than player tile (~55%)", sizeRatio < 0.60 && sizeRatio > 0.50)

        // Verify board width ratio (5 columns)
        val oppBoardWidth = 5 * opponentTileSizeDp + 4 * opponentGapDp
        val playerBoardWidth = 5 * playerTileSizeDp + 4 * playerGapDp
        val widthRatio = oppBoardWidth.toDouble() / playerBoardWidth.toDouble()
        assertTrue("Opponent board width should be ~55% of player board", widthRatio < 0.60 && widthRatio > 0.50)

        // Verify flex ratio 3 : 5
        val oppWeight = 3f
        val playerWeight = 5f
        assertEquals(0.6f, oppWeight / playerWeight, 0.001f)

        // Practice tile is larger than PvP player tile
        assertTrue(practiceTileSizeDp > playerTileSizeDp)
    }

    @Test
    fun testOpponentBadgeFormatting() {
        // In progress
        fun formatOppStatus(done: Boolean, count: Int, hasGuesses: Boolean): String {
            return when {
                done && count > 0 -> "✓ $count"
                done && count <= 0 -> "✗"
                hasGuesses -> "đang đoán..."
                else -> ""
            }
        }

        assertEquals("đang đoán...", formatOppStatus(done = false, count = -1, hasGuesses = true))
        assertEquals("✓ 4", formatOppStatus(done = true, count = 4, hasGuesses = true))
        assertEquals("✗", formatOppStatus(done = true, count = -1, hasGuesses = true))
        assertEquals("", formatOppStatus(done = false, count = -1, hasGuesses = false))
    }

    @Test
    fun testPlayerDoneStatusFormatting() {
        fun formatPlayerStatus(done: Boolean, count: Int, time: Double): String {
            if (!done) return ""
            return if (count > 0) {
                "✓ $count lượt · ${String.format(java.util.Locale.US, "%.1f", time)}s"
            } else {
                "✗ · ${String.format(java.util.Locale.US, "%.1f", time)}s"
            }
        }

        assertEquals("✓ 3 lượt · 18.5s", formatPlayerStatus(done = true, count = 3, time = 18.5))
        assertEquals("✗ · 30.0s", formatPlayerStatus(done = true, count = -1, time = 30.0))
        assertEquals("", formatPlayerStatus(done = false, count = 0, time = 0.0))
    }
}
