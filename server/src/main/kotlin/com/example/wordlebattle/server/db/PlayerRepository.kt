package com.example.wordlebattle.server.db

import com.example.wordlebattle.shared.model.Player
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import java.util.UUID

interface PlayerRepository {
    fun findByUsername(username: String): Player?
    fun findById(id: String): Player?
    fun createPlayer(
        username: String,
        plainPassword: String,
        pvpScore: Double = 0.0,
        pveScore: Double = 0.0
    ): Player
    fun addScore(playerId: String, scoreDelta: Double): Double
    fun addPvpScore(playerId: String, scoreDelta: Double): Player
    fun recordPveResult(playerId: String, result: String): Player
    fun getAllPlayers(): List<Player>
}

class ExposedPlayerRepository : DAO(), PlayerRepository {
    private fun mapRow(it: org.jetbrains.exposed.sql.ResultRow): Player {
        val pvp = it[PlayersTable.pvpScore]
        val pve = it[PlayersTable.pveScore]
        return Player(
            id = it[PlayersTable.id],
            username = it[PlayersTable.username],
            passwordHash = it[PlayersTable.passwordHash],
            pvpScore = pvp,
            pveScore = pve,
            totalScore = pvp + pve
        )
    }

    override fun getAllPlayers(): List<Player> = transaction(con) {
        PlayersTable.selectAll().map { mapRow(it) }
    }

    override fun findByUsername(username: String): Player? = transaction(con) {
        PlayersTable.selectAll()
            .where { PlayersTable.username eq username }
            .map { mapRow(it) }
            .singleOrNull()
    }

    override fun findById(id: String): Player? = transaction(con) {
        PlayersTable.selectAll()
            .where { PlayersTable.id eq id }
            .map { mapRow(it) }
            .singleOrNull()
    }

    override fun createPlayer(
        username: String,
        plainPassword: String,
        pvpScore: Double,
        pveScore: Double
    ): Player = transaction(con) {
        val newId = UUID.randomUUID().toString()
        val hash = DatabaseFactory.hashPassword(plainPassword)
        val total = pvpScore + pveScore
        PlayersTable.insert {
            it[id] = newId
            it[PlayersTable.username] = username
            it[passwordHash] = hash
            it[PlayersTable.pvpScore] = pvpScore
            it[PlayersTable.pveScore] = pveScore
        }
        Player(newId, username, hash, pvpScore, pveScore, total)
    }

    override fun addScore(playerId: String, scoreDelta: Double): Double {
        return addPvpScore(playerId, scoreDelta).totalScore
    }

    override fun addPvpScore(playerId: String, scoreDelta: Double): Player = transaction(con) {
        val current = findById(playerId)
        val curPvp = current?.pvpScore ?: 0.0
        val curPve = current?.pveScore ?: 0.0
        val newPvp = curPvp + scoreDelta
        val newTotal = newPvp + curPve

        PlayersTable.update({ PlayersTable.id eq playerId }) {
            it[pvpScore] = newPvp
        }
        Player(
            id = playerId,
            username = current?.username ?: "",
            passwordHash = current?.passwordHash ?: "",
            pvpScore = newPvp,
            pveScore = curPve,
            totalScore = newTotal
        )
    }

    override fun recordPveResult(playerId: String, result: String): Player = transaction(con) {
        val delta = scoreForResult(result)
        val current = findById(playerId)
        val curPvp = current?.pvpScore ?: 0.0
        val curPve = current?.pveScore ?: 0.0
        val newPve = curPve + delta
        val newTotal = curPvp + newPve

        PlayersTable.update({ PlayersTable.id eq playerId }) {
            it[PlayersTable.pveScore] = newPve
        }
        Player(
            id = playerId,
            username = current?.username ?: "",
            passwordHash = current?.passwordHash ?: "",
            pvpScore = curPvp,
            pveScore = newPve,
            totalScore = newTotal
        )
    }
}
