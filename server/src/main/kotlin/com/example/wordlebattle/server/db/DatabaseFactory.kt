package com.example.wordlebattle.server.db

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import java.security.MessageDigest
import java.util.UUID

object PlayersTable : Table("players") {
    val id = varchar("id", 64)
    val username = varchar("username", 32).uniqueIndex()
    val passwordHash = varchar("password_hash", 128)
    val pvpScore = double("pvp_score").default(0.0)
    val pveScore = double("pve_score").default(0.0)
    val totalScore = double("total_score").default(0.0)

    override val primaryKey = PrimaryKey(id)
}

object MatchHistoryTable : Table("match_history") {
    val id = varchar("id", 128)
    val matchId = varchar("match_id", 128)
    val playerId = varchar("player_id", 128)
    val opponentId = varchar("opponent_id", 128)
    val opponentUsername = varchar("opponent_username", 128)
    val opponentTotalScore = double("opponent_total_score").default(0.0)
    val result = varchar("result", 16) // "win" | "draw" | "loss"
    val score = double("score").default(0.0)
    val myGuesses = integer("my_guesses").default(0)
    val opponentGuesses = integer("opponent_guesses").default(0)
    val myTime = double("my_time").default(0.0)
    val opponentTime = double("opponent_time").default(0.0)
    val mode = varchar("mode", 16) // "pvp" | "pve"
    val secretWord = varchar("secret_word", 16).default("")
    val createdAt = long("created_at")
    val date = varchar("date", 32)

    override val primaryKey = PrimaryKey(id)
}

object ScoreAuditTable : Table("score_audit_log") {
    val id = varchar("id", 64)
    val playerId = varchar("player_id", 64)
    val username = varchar("username", 32)
    val previousPvpScore = double("previous_pvp_score")
    val previousPveScore = double("previous_pve_score")
    val previousTotalScore = double("previous_total_score")
    val newPvpScore = double("new_pvp_score")
    val newPveScore = double("new_pve_score")
    val newTotalScore = double("new_total_score")
    val reason = varchar("reason", 255)
    val timestamp = long("timestamp")

    override val primaryKey = PrimaryKey(id)
}

object DatabaseFactory {
    fun init(
        jdbcUrl: String = System.getenv("DB_URL") ?: "jdbc:h2:file:./server_data/wordle_server_db;DB_CLOSE_DELAY=-1",
        driver: String = if (jdbcUrl.startsWith("jdbc:postgresql")) "org.postgresql.Driver" else "org.h2.Driver",
        user: String = System.getenv("DB_USER") ?: "sa",
        pass: String = System.getenv("DB_PASS") ?: ""
    ) {
        if (jdbcUrl.contains("file:") || (!jdbcUrl.contains(":mem:") && jdbcUrl.startsWith("jdbc:h2:"))) {
            java.io.File("server_data").mkdirs()
        }
        Database.connect(
            url = jdbcUrl,
            driver = driver,
            user = user,
            password = pass
        )
        transaction {
            SchemaUtils.createMissingTablesAndColumns(PlayersTable, MatchHistoryTable, ScoreAuditTable)
            // Database migration for existing player data:
            // If a player has legacy total_score > 0, but pvp_score and pve_score are 0.0,
            // migrate the legacy score to pvp_score (since legacy server only tracked competitive PvP).
            PlayersTable.update({
                (PlayersTable.totalScore greater 0.0) and (PlayersTable.pvpScore eq 0.0) and (PlayersTable.pveScore eq 0.0)
            }) {
                it[pvpScore] = PlayersTable.totalScore
            }

            // Also reconcile pvpScore with match_history if match_history has higher verified score
            try {
                val pvpHistoryTotals = MatchHistoryTable.selectAll()
                    .where { MatchHistoryTable.mode eq "pvp" }
                    .groupBy { it[MatchHistoryTable.playerId] }
                for ((playerId, records) in pvpHistoryTotals) {
                    val sumScore: Double = records.map { row -> row[MatchHistoryTable.score] }.sum()
                    val playerRow = PlayersTable.selectAll().where { PlayersTable.id eq playerId }.singleOrNull()
                    if (playerRow != null) {
                        val curPvp = playerRow[PlayersTable.pvpScore]
                        if (sumScore > curPvp) {
                            val pve = playerRow[PlayersTable.pveScore]
                            PlayersTable.update({ PlayersTable.id eq playerId }) {
                                it[pvpScore] = sumScore
                                it[totalScore] = sumScore + pve
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                println("[Database] Match history reconciliation error: ${e.message}")
            }

            // Safe audit & reconciliation specifically for player 'minh':
            // Verify all actual PvP records in MatchHistoryTable. If pvpScore in PlayersTable
            // has an unverified ghost baseline (e.g. 9.0 vs verified 5.5 from 9 real matches),
            // reconcile pvpScore to match verified match history, log previous values in ScoreAuditTable for rollback,
            // and update totalScore = pvpScore + pveScore without touching any other players.
            try {
                val minhRow = PlayersTable.selectAll().where { PlayersTable.username eq "minh" }.singleOrNull()
                if (minhRow != null) {
                    val pid = minhRow[PlayersTable.id]
                    val curPvp = minhRow[PlayersTable.pvpScore]
                    val curPve = minhRow[PlayersTable.pveScore]
                    val curTotal = minhRow[PlayersTable.totalScore]

                    val minhPvpRecords = MatchHistoryTable.selectAll()
                        .where { (MatchHistoryTable.playerId eq pid) and (MatchHistoryTable.mode eq "pvp") }
                        .toList()
                    val pvpSum = minhPvpRecords.map { it[MatchHistoryTable.score] }.sum()

                    // Only reconcile if minh has verified PvP history and curPvp exceeds pvpSum (due to unverified ghost baseline 3.5)
                    if (minhPvpRecords.isNotEmpty() && curPvp > pvpSum) {
                        val newTotal = pvpSum + curPve
                        ScoreAuditTable.insert {
                            it[id] = UUID.randomUUID().toString()
                            it[playerId] = pid
                            it[username] = "minh"
                            it[previousPvpScore] = curPvp
                            it[previousPveScore] = curPve
                            it[previousTotalScore] = curTotal
                            it[newPvpScore] = pvpSum
                            it[newPveScore] = curPve
                            it[newTotalScore] = newTotal
                            it[reason] = "Reconcile pvpScore to match verified history (${minhPvpRecords.size} matches = $pvpSum). Deduct unverified legacy ghost baseline (${curPvp - pvpSum})."
                            it[timestamp] = System.currentTimeMillis()
                        }
                        PlayersTable.update({ PlayersTable.id eq pid }) {
                            it[pvpScore] = pvpSum
                            it[totalScore] = newTotal
                        }
                        println("[DatabaseFactory] Reconciled 'minh': pvpScore $curPvp -> $pvpSum, totalScore $curTotal -> $newTotal (backup saved in ScoreAuditTable)")
                    }
                }
            } catch (e: Exception) {
                println("[DatabaseFactory] Minh score reconciliation error: ${e.message}")
            }

            // Also normalize legacy MatchHistoryTable records where playerId was stored as username instead of UUID
            try {
                PlayersTable.selectAll().forEach { pRow ->
                    val actualId = pRow[PlayersTable.id]
                    val uname = pRow[PlayersTable.username]
                    MatchHistoryTable.update({ MatchHistoryTable.playerId eq uname }) {
                        it[playerId] = actualId
                    }
                }
            } catch (e: Exception) {
                println("[Database] Match history player ID normalization error: ${e.message}")
            }

            // Ensure total_score = pvp_score + pve_score for all players
            PlayersTable.selectAll().forEach { row ->
                val pid = row[PlayersTable.id]
                val pvp = row[PlayersTable.pvpScore]
                val pve = row[PlayersTable.pveScore]
                val expectedTotal = pvp + pve
                if (row[PlayersTable.totalScore] != expectedTotal) {
                    PlayersTable.update({ PlayersTable.id eq pid }) {
                        it[totalScore] = expectedTotal
                    }
                }
            }
        }
        println("[Database] Connected to $jdbcUrl ($driver)")
    }

    fun hashPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(password.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}
