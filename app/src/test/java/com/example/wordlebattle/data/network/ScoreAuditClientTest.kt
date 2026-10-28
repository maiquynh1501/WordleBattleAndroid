package com.example.wordlebattle.data.network

import com.example.wordlebattle.shared.protocol.CancelRematchPayload
import com.example.wordlebattle.shared.protocol.LeaveMatchPayload
import com.example.wordlebattle.shared.protocol.LoginRequestPayload
import com.example.wordlebattle.shared.protocol.Message
import com.example.wordlebattle.shared.protocol.PveMatchResultPayload
import com.example.wordlebattle.shared.protocol.RematchRequestPayload
import com.example.wordlebattle.shared.protocol.RematchResponsePayload
import com.example.wordlebattle.shared.protocol.RematchResultPayload
import com.example.wordlebattle.shared.protocol.RespondInvitePayload
import com.example.wordlebattle.shared.protocol.SendInvitePayload
import com.example.wordlebattle.shared.protocol.SubmitGuessPayload
import com.example.wordlebattle.shared.protocol.UpdateScorePayload
import com.example.wordlebattle.shared.model.OnlinePlayer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoreAuditClientTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun testPveMatchResultPayload_SerializesAsJsonObjectNotString() {
        val payload = PveMatchResultPayload(
            result = "win",
            guesses = 5,
            timeSeconds = 68.569,
            opponentUsername = "Bot - Dễ",
            matchId = "test-match-123"
        )

        // Simulate TcpSocketClient.send payloadStr creation
        val obj: Any = payload
        val payloadStr: String = when (obj) {
            is String -> obj
            is LoginRequestPayload -> json.encodeToString(obj)
            is SendInvitePayload -> json.encodeToString(obj)
            is RespondInvitePayload -> json.encodeToString(obj)
            is SubmitGuessPayload -> json.encodeToString(obj)
            is RematchRequestPayload -> json.encodeToString(obj)
            is RematchResponsePayload -> json.encodeToString(obj)
            is CancelRematchPayload -> json.encodeToString(obj)
            is RematchResultPayload -> json.encodeToString(obj)
            is LeaveMatchPayload -> json.encodeToString(obj)
            is PveMatchResultPayload -> json.encodeToString(obj)
            is UpdateScorePayload -> json.encodeToString(obj)
            else -> json.encodeToString(obj.toString())
        }

        // Must start with '{', NOT '"'
        assertTrue("payloadStr must start with '{', actual: $payloadStr", payloadStr.startsWith("{"))
        assertFalse("payloadStr must not start with '\"'", payloadStr.startsWith("\""))
        assertTrue("payloadStr must contain result=win", payloadStr.contains("\"result\":\"win\""))
        assertTrue("payloadStr must contain guesses=5", payloadStr.contains("\"guesses\":5"))
        assertTrue("payloadStr must contain opponentUsername", payloadStr.contains("\"opponentUsername\":\"Bot - Dễ\""))
        assertTrue("payloadStr must contain matchId", payloadStr.contains("\"matchId\":\"test-match-123\""))

        // Wrap into Message
        val msg = Message(type = "PVE_MATCH_RESULT", payload = payloadStr)
        val fullMsgStr = json.encodeToString(msg)

        val decodedMsg = json.decodeFromString<Message>(fullMsgStr)
        assertEquals("PVE_MATCH_RESULT", decodedMsg.type)

        // Server must be able to decode it into PveMatchResultPayload without exception
        val decodedPayload = json.decodeFromString<PveMatchResultPayload>(decodedMsg.payload)
        assertEquals("win", decodedPayload.result)
        assertEquals(5, decodedPayload.guesses)
        assertEquals(68.569, decodedPayload.timeSeconds, 0.001)
        assertEquals("Bot - Dễ", decodedPayload.opponentUsername)
        assertEquals("test-match-123", decodedPayload.matchId)
    }

    @Test
    fun testOnlinePlayerDto_HasPvpScore_AndMapsToOnlinePlayer() {
        val jsonStr = """
            {
                "id": "p2",
                "username": "OpponentPro",
                "totalScore": 7.5,
                "pvpScore": 5.0,
                "status": "idle"
            }
        """.trimIndent()

        val dto = json.decodeFromString<OnlinePlayer>(jsonStr)
        assertEquals("p2", dto.id)
        assertEquals("OpponentPro", dto.username)
        assertEquals(7.5, dto.totalScore, 0.001)
        assertEquals(5.0, dto.pvpScore, 0.001)

        val player = OnlinePlayer(
            id = dto.id,
            username = dto.username,
            totalScore = dto.totalScore,
            pvpScore = dto.pvpScore,
            status = dto.status
        )

        // Rule 1.2: Opponent card in PvP Lobby MUST show pvpScore (5.0), NOT totalScore (7.5)
        val scoreFormatted = String.format(java.util.Locale.US, "%.1f", player.pvpScore)
        assertEquals("5.0", scoreFormatted)
    }

    @Test
    fun testOnlinePlayerDto_BackwardCompatibility_DefaultsPvpScoreToZero() {
        val legacyJsonStr = """
            {
                "id": "p3",
                "username": "LegacyPlayer",
                "totalScore": 3.0,
                "status": "idle"
            }
        """.trimIndent()

        val dto = json.decodeFromString<OnlinePlayer>(legacyJsonStr)
        assertEquals(3.0, dto.totalScore, 0.001)
        assertEquals(0.0, dto.pvpScore, 0.001)
    }
}
