package com.example.wordlebattle.server.model

import kotlinx.coroutines.Job
import java.util.UUID

data class PendingInvitation(
    val id: String = UUID.randomUUID().toString(),
    val inviter: PlayerSession,
    val target: PlayerSession,
    val createdAt: Long = System.currentTimeMillis(),
    var timeoutJob: Job? = null
) {
    val inviterId: String get() = inviter.playerId
    val targetId: String get() = target.playerId
}
