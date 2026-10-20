package com.example.wordlebattle.server.db

import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.or
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction

data class ServerMatchRecord(
    val id: String,
    val matchId: String,
    val playerId: String,
    val opponentId: String,
    val opponentUsername: String,
    val opponentTotalScore: Double,
    val result: String,
    val score: Double,
    val myGuesses: Int,
    val opponentGuesses: Int,
    val myTime: Double,
    val opponentTime: Double,
    val mode: String,
    val secretWord: String = "",
    val createdAt: Long,
    val date: String
)

interface MatchHistoryRepository {
    fun recordMatch(record: ServerMatchRecord): Boolean
    fun recordMatch(
        matchId: String,
        playerId: String,
        opponentId: String,
        opponentUsername: String,
        opponentTotalScore: Double,
        result: String,
        score: Double,
        myGuesses: Int,
        opponentGuesses: Int,
        myTime: Double,
        opponentTime: Double,
        mode: String,
        secretWord: String = "",
        date: String = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date()),
        createdAt: Long = System.currentTimeMillis()
    ): Boolean = recordMatch(
        ServerMatchRecord(
            id = "$matchId-$playerId",
            matchId = matchId,
            playerId = playerId,
            opponentId = opponentId,
            opponentUsername = opponentUsername,
            opponentTotalScore = opponentTotalScore,
            result = result,
            score = score,
            myGuesses = myGuesses,
            opponentGuesses = opponentGuesses,
            myTime = myTime,
            opponentTime = opponentTime,
            mode = mode,
            secretWord = secretWord,
            createdAt = createdAt,
            date = date
        )
    )
    fun getHistoryForPlayer(playerId: String, username: String? = null): List<ServerMatchRecord>
    fun getAllCompetitiveRecords(): List<ServerMatchRecord>
}

class PostgresMatchHistoryRepository : MatchHistoryRepository {
    override fun recordMatch(record: ServerMatchRecord): Boolean = transaction {
        val exists = MatchHistoryTable.selectAll()
            .where { 
                (MatchHistoryTable.id eq record.id) or 
                ((MatchHistoryTable.matchId eq record.matchId) and (MatchHistoryTable.playerId eq record.playerId))
            }
            .count() > 0
        if (exists) {
            return@transaction false
        }
        MatchHistoryTable.insert {
            it[id] = record.id
            it[matchId] = record.matchId
            it[playerId] = record.playerId
            it[opponentId] = record.opponentId
            it[opponentUsername] = record.opponentUsername
            it[opponentTotalScore] = record.opponentTotalScore
            it[result] = record.result
            it[score] = record.score
            it[myGuesses] = record.myGuesses
            it[opponentGuesses] = record.opponentGuesses
            it[myTime] = record.myTime
            it[opponentTime] = record.opponentTime
            it[mode] = record.mode
            it[secretWord] = record.secretWord
            it[createdAt] = record.createdAt
            it[date] = record.date
        }
        true
    }

    override fun getHistoryForPlayer(playerId: String, username: String?): List<ServerMatchRecord> = transaction {
        val query = if (username != null && username != playerId) {
            MatchHistoryTable.selectAll()
                .where { (MatchHistoryTable.playerId eq playerId) or (MatchHistoryTable.playerId eq username) }
        } else {
            MatchHistoryTable.selectAll()
                .where { MatchHistoryTable.playerId eq playerId }
        }
        val results = query.orderBy(MatchHistoryTable.createdAt, SortOrder.DESC)
            .map { mapRow(it) }
            .distinctBy { if (it.matchId.isNotBlank()) it.matchId else it.id }
        println("[DB MatchHistoryRepo] getHistoryForPlayer($playerId, $username) returned ${results.size} records")
        results.forEachIndexed { i, r ->
            println("[DB MatchHistoryRepo]   DB[$i]: matchId=${r.matchId}, opp=${r.opponentUsername}, res=${r.result}, score=${r.score}, date=${r.date}, mode=${r.mode}")
        }
        results
    }

    override fun getAllCompetitiveRecords(): List<ServerMatchRecord> = transaction {
        MatchHistoryTable.selectAll()
            .where { (MatchHistoryTable.mode eq "pvp") or (MatchHistoryTable.mode eq "pve") }
            .orderBy(MatchHistoryTable.createdAt, SortOrder.DESC)
            .map { mapRow(it) }
    }

    private fun mapRow(it: org.jetbrains.exposed.sql.ResultRow): ServerMatchRecord {
        return ServerMatchRecord(
            id = it[MatchHistoryTable.id],
            matchId = it[MatchHistoryTable.matchId],
            playerId = it[MatchHistoryTable.playerId],
            opponentId = it[MatchHistoryTable.opponentId],
            opponentUsername = it[MatchHistoryTable.opponentUsername],
            opponentTotalScore = it[MatchHistoryTable.opponentTotalScore],
            result = it[MatchHistoryTable.result],
            score = it[MatchHistoryTable.score],
            myGuesses = it[MatchHistoryTable.myGuesses],
            opponentGuesses = it[MatchHistoryTable.opponentGuesses],
            myTime = it[MatchHistoryTable.myTime],
            opponentTime = it[MatchHistoryTable.opponentTime],
            mode = it[MatchHistoryTable.mode],
            secretWord = it[MatchHistoryTable.secretWord],
            createdAt = it[MatchHistoryTable.createdAt],
            date = it[MatchHistoryTable.date]
        )
    }
}
