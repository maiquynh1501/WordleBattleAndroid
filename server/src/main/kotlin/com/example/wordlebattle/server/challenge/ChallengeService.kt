package com.example.wordlebattle.server.challenge

import com.example.wordlebattle.server.match.MatchSessionManager
import com.example.wordlebattle.server.network.ClientConnection
import com.example.wordlebattle.server.network.ConnectionManager
import com.example.wordlebattle.server.protocol.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.*
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class PendingInvitation(
    val inviterId: String,
    val targetId: String,
    val createdAt: Long = System.currentTimeMillis(),
    var timeoutJob: Job? = null
)

class ChallengeService(
    private val connectionManager: ConnectionManager,
    var matchSessionManager: MatchSessionManager? = null
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val pendingInvites = ConcurrentHashMap<String, PendingInvitation>()
    private val lock = Any()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    init {
        connectionManager.addOnPlayerDisconnectedListener { pid ->
            onPlayerDisconnected(pid)
        }
    }

    fun shutdown() {
        scope.cancel()
    }

    fun getPendingInvitesCount(): Int = pendingInvites.size
    fun hasPendingInviteFrom(inviterId: String): Boolean = pendingInvites.values.any { it.inviterId == inviterId }
    fun hasPendingInviteFor(targetId: String): Boolean = pendingInvites.values.any { it.targetId == targetId }

    fun sendInvite(inviterConnection: ClientConnection, payloadStr: String) {
        val inviterId = inviterConnection.authenticatedPlayerId ?: return
        val inviterSession = connectionManager.getPlayerSession(inviterId) ?: return

        val req = try {
            json.decodeFromString<SendInvitePayload>(payloadStr)
        } catch (_: Exception) {
            return
        }

        val targetId = req.targetId
        println("[ChallengeService] SEND_INVITE request: inviter=$inviterId, target=$targetId")

        // 1. Cannot invite self
        if (targetId == inviterId) {
            val result = InviteResultPayload(targetId = targetId, accepted = false, reason = "cannot_invite_self")
            val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(result))
            inviterConnection.send(json.encodeToString(msg))
            return
        }

        // 2. Inviter must be idle
        if (inviterSession.status != "idle") {
            println("[ChallengeService] SEND_INVITE rejected: inviter $inviterId is busy (status=${inviterSession.status})")
            val result = InviteResultPayload(targetId = targetId, accepted = false, reason = "player_busy")
            val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(result))
            inviterConnection.send(json.encodeToString(msg))
            return
        }

        // 3. Target must be online
        val targetSession = connectionManager.getPlayerSession(targetId)
        if (targetSession == null) {
            println("[ChallengeService] SEND_INVITE rejected: target $targetId is offline")
            val result = InviteResultPayload(targetId = targetId, accepted = false, reason = "target_offline")
            val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(result))
            inviterConnection.send(json.encodeToString(msg))
            return
        }

        // 4. Target must be idle
        if (targetSession.status != "idle") {
            println("[ChallengeService] SEND_INVITE rejected: target $targetId status is '${targetSession.status}' (not idle)")
            val result = InviteResultPayload(targetId = targetId, accepted = false, reason = "target_busy")
            val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(result))
            inviterConnection.send(json.encodeToString(msg))
            return
        }

        // 4.1. Target must not be in active match
        if (matchSessionManager?.getMatchForPlayer(targetId) != null) {
            println("[ChallengeService] SEND_INVITE rejected: target $targetId is in an active match")
            val result = InviteResultPayload(targetId = targetId, accepted = false, reason = "target_busy")
            val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(result))
            inviterConnection.send(json.encodeToString(msg))
            return
        }

        // Valid: store pending invitation and schedule 15s timeout
        val inviteKey = "$inviterId->$targetId"
        val invite = PendingInvitation(
            inviterId = inviterId,
            targetId = targetId,
            createdAt = System.currentTimeMillis()
        )
        val timeoutJob = scope.launch {
            delay(15_000L)
            handleInviteTimeout(inviteKey, inviterId, targetId)
        }
        invite.timeoutJob = timeoutJob

        synchronized(lock) {
            val oldInvite = pendingInvites.put(inviteKey, invite)
            oldInvite?.timeoutJob?.cancel()
        }

        // Send RECEIVE_INVITE to target
        val receivePayload = ReceiveInvitePayload(
            fromId = inviterSession.playerId,
            fromUsername = inviterSession.username,
            fromScore = inviterSession.totalScore
        )
        val msg = Message(type = "RECEIVE_INVITE", payload = json.encodeToString(receivePayload))
        targetSession.connection.send(json.encodeToString(msg))
    }

    private fun handleInviteTimeout(inviteKey: String, inviterId: String, targetId: String) {
        val removed = synchronized(lock) {
            val current = pendingInvites[inviteKey]
            if (current != null && current.createdAt <= System.currentTimeMillis() - 14_500L) {
                pendingInvites.remove(inviteKey)
            } else {
                null
            }
        } ?: return

        println("[ChallengeService] Invitation $inviteKey expired after 15s.")
        val inviterSession = connectionManager.getPlayerSession(inviterId)
        val result = InviteResultPayload(targetId = targetId, accepted = false, reason = "timeout")
        val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(result))
        inviterSession?.connection?.send(json.encodeToString(msg))

        val targetSession = connectionManager.getPlayerSession(targetId)
        val cancelPayload = CancelInvitePayload(fromId = inviterId, targetId = targetId)
        val cancelMsg = Message(type = "INVITE_CANCELLED", payload = json.encodeToString(cancelPayload))
        targetSession?.connection?.send(json.encodeToString(cancelMsg))
    }

    fun cancelInvite(inviterConnection: ClientConnection, payloadStr: String) {
        val inviterId = inviterConnection.authenticatedPlayerId ?: return
        val req = try {
            json.decodeFromString<CancelInvitePayload>(payloadStr)
        } catch (_: Exception) {
            return
        }
        cancelInvite(inviterId = inviterId, targetId = req.targetId)
    }

    fun cancelInvite(inviterId: String, targetId: String) {
        val inviteKey = "$inviterId->$targetId"
        val invite = synchronized(lock) {
            pendingInvites.remove(inviteKey)
        } ?: return

        invite.timeoutJob?.cancel()
        println("[ChallengeService] Invitation $inviteKey cancelled by inviter.")

        val inviterSession = connectionManager.getPlayerSession(inviterId)
        val result = InviteResultPayload(targetId = targetId, accepted = false, reason = "cancelled")
        val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(result))
        inviterSession?.connection?.send(json.encodeToString(msg))

        val targetSession = connectionManager.getPlayerSession(targetId)
        val cancelPayload = CancelInvitePayload(fromId = inviterId, targetId = targetId)
        val cancelMsg = Message(type = "INVITE_CANCELLED", payload = json.encodeToString(cancelPayload))
        targetSession?.connection?.send(json.encodeToString(cancelMsg))
    }

    fun respondInvite(targetConnection: ClientConnection, payloadStr: String) {
        val targetId = targetConnection.authenticatedPlayerId ?: return
        val req = try {
            json.decodeFromString<RespondInvitePayload>(payloadStr)
        } catch (_: Exception) {
            return
        }
        respondInvite(targetPlayerId = targetId, inviterPlayerId = req.fromId, accept = req.accept)
    }

    fun respondInvite(targetPlayerId: String, inviterPlayerId: String, accept: Boolean) {
        val inviteKey = "$inviterPlayerId->$targetPlayerId"

        synchronized(lock) {
            val invite = pendingInvites.remove(inviteKey) ?: return
            invite.timeoutJob?.cancel()

            if (!accept) {
                // Rejected
                val inviterSession = connectionManager.getPlayerSession(inviterPlayerId)
                val resultPayload = InviteResultPayload(
                    targetId = targetPlayerId,
                    accepted = false,
                    reason = "rejected"
                )
                val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(resultPayload))
                inviterSession?.connection?.send(json.encodeToString(msg))
                return
            }

            // Accepted: Atomically mark both players as busy
            val bothMarkedBusy = connectionManager.markPlayersBusyIfIdle(inviterPlayerId, targetPlayerId)
            if (!bothMarkedBusy) {
                val inviterSession = connectionManager.getPlayerSession(inviterPlayerId)
                val resultPayload = InviteResultPayload(
                    targetId = targetPlayerId,
                    accepted = false,
                    reason = "player_busy"
                )
                val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(resultPayload))
                inviterSession?.connection?.send(json.encodeToString(msg))
                return
            }

            // Clean up any other pending invitations involving either player
            cleanUpAllInvitesForPlayers(inviterPlayerId, targetPlayerId)

            // Broadcast presence update (both players are now "busy")
            connectionManager.broadcastOnlinePlayersUpdate()

            // Generate matchId
            val matchId = UUID.randomUUID().toString()

            val inviterSession = connectionManager.getPlayerSession(inviterPlayerId)
            val targetSession = connectionManager.getPlayerSession(targetPlayerId)

            if (inviterSession != null && targetSession != null) {
                // Send MATCH_READY to inviter
                val readyForInviter = MatchReadyPayload(
                    matchId = matchId,
                    opponent = OpponentDto(
                        id = targetSession.playerId,
                        username = targetSession.username,
                        totalScore = targetSession.totalScore
                    )
                )
                val msgForInviter = Message(type = "MATCH_READY", payload = json.encodeToString(readyForInviter))
                inviterSession.connection.send(json.encodeToString(msgForInviter))

                // Send MATCH_READY to target
                val readyForTarget = MatchReadyPayload(
                    matchId = matchId,
                    opponent = OpponentDto(
                        id = inviterSession.playerId,
                        username = inviterSession.username,
                        totalScore = inviterSession.totalScore
                    )
                )
                val msgForTarget = Message(type = "MATCH_READY", payload = json.encodeToString(readyForTarget))
                targetSession.connection.send(json.encodeToString(msgForTarget))

                matchSessionManager?.createMatch(
                    matchId = matchId,
                    playerAId = inviterSession.playerId,
                    playerAUsername = inviterSession.username,
                    playerATotalScore = inviterSession.totalScore,
                    playerBId = targetSession.playerId,
                    playerBUsername = targetSession.username,
                    playerBTotalScore = targetSession.totalScore
                )
            }
        }
    }

    private fun cleanUpAllInvitesForPlayers(playerAId: String, playerBId: String) {
        val iterator = pendingInvites.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val invite = entry.value
            val involvesA = (invite.inviterId == playerAId || invite.targetId == playerAId)
            val involvesB = (invite.inviterId == playerBId || invite.targetId == playerBId)
            if (involvesA || involvesB) {
                iterator.remove()
                invite.timeoutJob?.cancel()
                // If a third-party was waiting for player A or B
                if (invite.inviterId != playerAId && invite.inviterId != playerBId) {
                    val thirdPartySession = connectionManager.getPlayerSession(invite.inviterId)
                    val resultPayload = InviteResultPayload(
                        targetId = invite.targetId,
                        accepted = false,
                        reason = "target_busy"
                    )
                    val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(resultPayload))
                    thirdPartySession?.connection?.send(json.encodeToString(msg))
                }
            }
        }
    }

    fun onPlayerDisconnected(playerId: String) {
        synchronized(lock) {
            val iterator = pendingInvites.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                val invite = entry.value
                if (invite.inviterId == playerId) {
                    // Inviter disconnected: remove invite
                    iterator.remove()
                    invite.timeoutJob?.cancel()
                } else if (invite.targetId == playerId) {
                    // Target disconnected before responding
                    iterator.remove()
                    invite.timeoutJob?.cancel()
                    val inviterSession = connectionManager.getPlayerSession(invite.inviterId)
                    val resultPayload = InviteResultPayload(
                        targetId = playerId,
                        accepted = false,
                        reason = "target_disconnected"
                    )
                    val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(resultPayload))
                    inviterSession?.connection?.send(json.encodeToString(msg))
                }
            }
        }
    }

    fun cleanUpAllInvitesForPlayer(playerId: String) {
        synchronized(lock) {
            val iterator = pendingInvites.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                val invite = entry.value
                if (invite.targetId == playerId) {
                    iterator.remove()
                    invite.timeoutJob?.cancel()
                    val inviterSession = connectionManager.getPlayerSession(invite.inviterId)
                    val resultPayload = InviteResultPayload(
                        targetId = playerId,
                        accepted = false,
                        reason = "target_busy"
                    )
                    val msg = Message(type = "INVITE_RESULT", payload = json.encodeToString(resultPayload))
                    inviterSession?.connection?.send(json.encodeToString(msg))
                    println("[ChallengeService] Cleaned up pending invite for busy player $playerId; notified inviter ${invite.inviterId} with target_busy.")
                } else if (invite.inviterId == playerId) {
                    iterator.remove()
                    invite.timeoutJob?.cancel()
                    val targetSession = connectionManager.getPlayerSession(invite.targetId)
                    val cancelPayload = CancelInvitePayload(fromId = playerId, targetId = invite.targetId)
                    val cancelMsg = Message(type = "INVITE_CANCELLED", payload = json.encodeToString(cancelPayload))
                    targetSession?.connection?.send(json.encodeToString(cancelMsg))
                    println("[ChallengeService] Cancelled pending invite sent by player $playerId who is now busy.")
                }
            }
        }
    }
}
