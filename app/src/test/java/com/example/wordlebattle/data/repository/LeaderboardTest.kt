package com.example.wordlebattle.data.repository

import com.example.wordlebattle.shared.model.LeaderboardEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class LeaderboardTest {

    @Test
    fun testLeaderboardSortingRules() {
        val entry1 = LeaderboardEntry("1", "UserA", 10.0, 20.0, 3.0, 40.0, 10, 5, false)
        val entry2 = LeaderboardEntry("2", "UserB", 10.0, 25.0, 3.0, 40.0, 10, 5, false) // higher avg opp score
        val entry3 = LeaderboardEntry("3", "UserC", 15.0, 10.0, 4.0, 50.0, 10, 8, false) // higher total score

        val list = mutableListOf(entry1, entry2, entry3)
        list.sortWith(
            compareByDescending<LeaderboardEntry> { it.totalScore }
                .thenByDescending { it.avgOpponentScore }
                .thenBy { it.avgGuessesWin }
                .thenBy { it.avgTimeWin }
        )

        assertEquals("3", list[0].id)
        assertEquals("2", list[1].id)
        assertEquals("1", list[2].id)
    }
}
