package com.example.wordlebattle.ui.pvp

import com.example.wordlebattle.shared.model.OnlinePlayer
import org.junit.Assert.*
import org.junit.Test

class PvPLobbyStateTest {

    data class SkillInfo(val label: String, val hexColor: String)

    private fun getSkillLabelAndColor(player: OnlinePlayer): SkillInfo {
        return when {
            player.pvpScore >= 10.0 || player.totalScore >= 10.0 -> SkillInfo("Cao thủ", "#f87171")
            player.pvpScore >= 3.0 || player.totalScore >= 3.0 -> SkillInfo("Trung bình", "#eab308")
            else -> SkillInfo("Mới chơi", "#64748b")
        }
    }

    private fun determineButtonState(
        player: OnlinePlayer,
        lobbyStatus: LobbyStatus,
        waitingTargetId: String?
    ): Pair<String, Boolean> {
        val isIdle = player.status == "idle"
        val isOffline = player.status == "offline"
        val isWaiting = lobbyStatus == LobbyStatus.WAITING && waitingTargetId == player.id
        val canChallenge = isIdle && lobbyStatus == LobbyStatus.IDLE

        return when {
            isWaiting -> Pair("CHỜ...", false)
            canChallenge -> Pair("MỜI", true)
            isOffline -> Pair("OFFLINE", false)
            else -> Pair("BẬN", false)
        }
    }

    @Test
    fun testSkillLabelMapping() {
        val novice = OnlinePlayer(id = "1", username = "Novice", totalScore = 1.0, pvpScore = 1.0, status = "idle")
        assertEquals(SkillInfo("Mới chơi", "#64748b"), getSkillLabelAndColor(novice))

        val intermediate = OnlinePlayer(id = "2", username = "Inter", totalScore = 4.5, pvpScore = 4.5, status = "idle")
        assertEquals(SkillInfo("Trung bình", "#eab308"), getSkillLabelAndColor(intermediate))

        val master = OnlinePlayer(id = "3", username = "Master", totalScore = 12.0, pvpScore = 12.0, status = "idle")
        assertEquals(SkillInfo("Cao thủ", "#f87171"), getSkillLabelAndColor(master))
    }

    @Test
    fun testLobbyButtonState_Idle() {
        val player = OnlinePlayer(id = "p1", username = "Alice", totalScore = 2.0, pvpScore = 2.0, status = "idle")
        val (text, enabled) = determineButtonState(player, LobbyStatus.IDLE, null)
        assertEquals("MỜI", text)
        assertTrue(enabled)
    }

    @Test
    fun testLobbyButtonState_WaitingTarget() {
        val target = OnlinePlayer(id = "p1", username = "Alice", totalScore = 2.0, pvpScore = 2.0, status = "idle")
        val (text, enabled) = determineButtonState(target, LobbyStatus.WAITING, "p1")
        assertEquals("CHỜ...", text)
        assertFalse(enabled)
    }

    @Test
    fun testLobbyButtonState_WaitingOtherPlayerDisabled() {
        val other = OnlinePlayer(id = "p2", username = "Bob", totalScore = 2.0, pvpScore = 2.0, status = "idle")
        val (text, enabled) = determineButtonState(other, LobbyStatus.WAITING, "p1")
        assertEquals("BẬN", text)
        assertFalse(enabled)
    }

    @Test
    fun testLobbyButtonState_Offline() {
        val offlinePlayer = OnlinePlayer(id = "p3", username = "Charlie", totalScore = 0.0, pvpScore = 0.0, status = "offline")
        val (text, enabled) = determineButtonState(offlinePlayer, LobbyStatus.IDLE, null)
        assertEquals("OFFLINE", text)
        assertFalse(enabled)
    }

    @Test
    fun testInviteBlockedWhenTargetBecameBusyOrOffline() {
        // The target was idle when the confirm dialog opened, then the online list changed
        val busy = OnlinePlayer(id = "p1", username = "Alice", totalScore = 2.0, pvpScore = 2.0, status = "busy")
        val offline = busy.copy(status = "offline")
        val idle = busy.copy(status = "idle")
        assertEquals("target_busy", PvPLobbyViewModel.inviteBlockReason(busy))
        assertEquals("target_offline", PvPLobbyViewModel.inviteBlockReason(offline))
        assertNull(PvPLobbyViewModel.inviteBlockReason(idle))
        // Unknown target: let the server decide
        assertNull(PvPLobbyViewModel.inviteBlockReason(null))
    }

    @Test
    fun testLobbyButtonState_Busy() {
        val busyPlayer = OnlinePlayer(id = "p4", username = "David", totalScore = 5.0, pvpScore = 5.0, status = "busy")
        val (text, enabled) = determineButtonState(busyPlayer, LobbyStatus.IDLE, null)
        assertEquals("BẬN", text)
        assertFalse(enabled)
    }
}
