package com.example.wordlebattle.data.network

import com.example.wordlebattle.ui.pve.PvELobbyFragment
import org.junit.Assert.assertEquals
import org.junit.Test

// PvE history now comes only from the server (filtered by mode in PvELobbyViewModel); only the row label is client logic
class PvEHistoryIntegrityClientTest {

    @Test
    fun testFormatBotOpponentLabel_StrictlyFormatsWithoutBotUsernames() {
        // Must strictly display Bot - Khó, Bot - Trung bình, Bot - Dễ, or Bot
        // Always displays the difficulty label, never any other opponent name
        assertEquals("Bot - Khó", PvELobbyFragment.formatBotOpponentLabel("hard", "Bot - Khó"))
        assertEquals("Bot - Khó", PvELobbyFragment.formatBotOpponentLabel("HARD", "Bot - Khó"))
        assertEquals("Bot - Trung bình", PvELobbyFragment.formatBotOpponentLabel("medium", "Bot - Trung bình"))
        assertEquals("Bot - Dễ", PvELobbyFragment.formatBotOpponentLabel("easy", "Bot - Dễ"))

        // When skill level is not explicitly present, recover from known bot identity
        assertEquals("Bot - Khó", PvELobbyFragment.formatBotOpponentLabel(null, "Bot - Khó"))
        assertEquals("Bot - Trung bình", PvELobbyFragment.formatBotOpponentLabel("", "Bot - Trung bình"))
        assertEquals("Bot - Dễ", PvELobbyFragment.formatBotOpponentLabel(null, "Bot - Dễ"))

        // When bot identity is truly unknown or not present, fallback to "Bot"
        assertEquals("Bot", PvELobbyFragment.formatBotOpponentLabel(null, null))
        assertEquals("Bot", PvELobbyFragment.formatBotOpponentLabel(null, "Bot"))
        assertEquals("Bot", PvELobbyFragment.formatBotOpponentLabel(null, "Wordle Bot"))
        assertEquals("Bot", PvELobbyFragment.formatBotOpponentLabel(null, "UnknownOpponent"))

        // Fallback inference if username had difficulty in legacy string
        assertEquals("Bot - Khó", PvELobbyFragment.formatBotOpponentLabel(null, "Bot - Khó"))
        assertEquals("Bot - Trung bình", PvELobbyFragment.formatBotOpponentLabel(null, "Bot - Trung bình"))
        assertEquals("Bot - Dễ", PvELobbyFragment.formatBotOpponentLabel(null, "Bot - Dễ"))
    }
}
