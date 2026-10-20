package com.example.wordlebattle.data.repository

import com.example.wordlebattle.data.model.OnlinePlayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface PvPRepository {
    fun getOnlinePlayers(): Flow<List<OnlinePlayer>>
    suspend fun sendInvite(targetId: String): Result<Unit>
    suspend fun cancelInvite(targetId: String)
    suspend fun acceptInvite(fromId: String): Result<Unit>
    suspend fun rejectInvite(fromId: String)
}

class LocalPvPRepositoryImpl : PvPRepository {
    override fun getOnlinePlayers(): Flow<List<OnlinePlayer>> {
        // Pure clean interface stub for local prototype without mock network or fake bots.
        // Will be swapped for TcpPvPRepositoryImpl when TCP Server is integrated.
        return flowOf(emptyList())
    }

    override suspend fun sendInvite(targetId: String): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun cancelInvite(targetId: String) {}

    override suspend fun acceptInvite(fromId: String): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun rejectInvite(fromId: String) {}
}
