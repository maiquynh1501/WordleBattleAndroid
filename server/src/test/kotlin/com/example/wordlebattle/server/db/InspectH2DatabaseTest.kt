package com.example.wordlebattle.server.db

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.or
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.Test

class InspectH2DatabaseTest {

    @Test
    fun auditH2Database() {
        try {
            val jdbcUrl = "jdbc:h2:file:./server_data/wordle_server_db;AUTO_SERVER=TRUE;DB_CLOSE_DELAY=-1"
            Database.connect(url = jdbcUrl, driver = "org.h2.Driver", user = "sa", password = "")

            transaction {
                println("=== PLAYERS TABLE ===")
                PlayersTable.selectAll().forEach { row ->
                    val id = row[PlayersTable.id]
                    val uname = row[PlayersTable.username]
                    val pvp = row[PlayersTable.pvpScore]
                    val pve = row[PlayersTable.pveScore]
                    val total = row[PlayersTable.totalScore]
                    println("Player: id=$id, username=$uname, pvpScore=$pvp, pveScore=$pve, totalScore=$total")
                }

            println("\n=== ALL MATCH HISTORY ROWS IN DATABASE (NO DISTINCT) ===")
            var count = 0
            MatchHistoryTable.selectAll().orderBy(MatchHistoryTable.createdAt).forEach { row ->
                count++
                val id = row[MatchHistoryTable.id]
                val matchId = row[MatchHistoryTable.matchId]
                val pid = row[MatchHistoryTable.playerId]
                val oppId = row[MatchHistoryTable.opponentId]
                val oppUname = row[MatchHistoryTable.opponentUsername]
                val mode = row[MatchHistoryTable.mode]
                val result = row[MatchHistoryTable.result]
                val score = row[MatchHistoryTable.score]
                val date = row[MatchHistoryTable.date]
                val createdAt = row[MatchHistoryTable.createdAt]
                println("Row[$count]: id=$id | matchId=$matchId | pid=$pid | oppId=$oppId | opp=$oppUname | mode=$mode | res=$result | score=$score | date=$date | created=$createdAt")
            }
            println("Total rows in MatchHistoryTable: $count")

            println("\n=== MINH MATCH HISTORY AUDIT (ALL ROWS) ===")
            val minhRows = MatchHistoryTable.selectAll().where {
                (MatchHistoryTable.playerId eq "72b6e769-3ab1-4cb3-b15b-7feb9aa2abba") or
                (MatchHistoryTable.playerId eq "minh")
            }.orderBy(MatchHistoryTable.createdAt).toList()

            println("Minh total rows: ${minhRows.size}")
            var pvpSum = 0.0
            var pveSum = 0.0
            minhRows.forEachIndexed { idx, row ->
                val s = row[MatchHistoryTable.score]
                val m = row[MatchHistoryTable.mode]
                if (m == "pvp") pvpSum += s
                if (m == "pve") pveSum += s
                println("  Minh[$idx]: id=${row[MatchHistoryTable.id]}, matchId=${row[MatchHistoryTable.matchId]}, pid=${row[MatchHistoryTable.playerId]}, opp=${row[MatchHistoryTable.opponentUsername]}, mode=$m, res=${row[MatchHistoryTable.result]}, score=$s, date=${row[MatchHistoryTable.date]}, created=${row[MatchHistoryTable.createdAt]}")
            }
            println("Calculated pvpSum from history: $pvpSum, pveSum: $pveSum, totalCalculated: ${pvpSum + pveSum}")

            // Also check if minh appears as opponent in any matches where they might have played
            println("\n=== MATCHES WHERE MINH IS OPPONENT ===")
            MatchHistoryTable.selectAll().where {
                (MatchHistoryTable.opponentId eq "72b6e769-3ab1-4cb3-b15b-7feb9aa2abba") or
                (MatchHistoryTable.opponentUsername eq "minh")
            }.forEach { row ->
                println("Opponent-Minh: matchId=${row[MatchHistoryTable.matchId]}, playerId=${row[MatchHistoryTable.playerId]}, oppUsername=${row[MatchHistoryTable.opponentUsername]}, res=${row[MatchHistoryTable.result]}, score=${row[MatchHistoryTable.score]}")
            }

            // Print ScoreAuditTable
            println("\n=== SCORE AUDIT LOG TABLE ===")
            ScoreAuditTable.selectAll().forEach { row ->
                println("Audit: id=${row[ScoreAuditTable.id]}, user=${row[ScoreAuditTable.username]}, prevPvp=${row[ScoreAuditTable.previousPvpScore]}, prevTotal=${row[ScoreAuditTable.previousTotalScore]}, newPvp=${row[ScoreAuditTable.newPvpScore]}, newTotal=${row[ScoreAuditTable.newTotalScore]}, reason=${row[ScoreAuditTable.reason]}")
            }
        }
        } catch (e: Exception) {
            println("H2 database file is currently locked by a running process: ${e.message}")
        }
    }
}
