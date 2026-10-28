package com.example.wordlebattle.server.db

import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class SchemaConstraintsTest {

    private lateinit var playerDAO: PlayerDAO
    private lateinit var historyRepository: MatchHistoryDAO

    @Before
    fun setup() {
        DatabaseFactory.init("jdbc:h2:mem:schema_db_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1")
        playerDAO = PlayerDAO()
        historyRepository = MatchHistoryDAO()
    }

    private fun insertRaw(id: String, matchId: String, playerId: String) = transaction {
        MatchHistoryTable.insert {
            it[MatchHistoryTable.id] = id
            it[MatchHistoryTable.matchId] = matchId
            it[MatchHistoryTable.playerId] = playerId
            it[opponentId] = "opp"
            it[opponentUsername] = "Opponent"
            it[result] = "win"
            it[mode] = "pvp"
            it[createdAt] = System.currentTimeMillis()
        }
    }

    @Test
    fun testMatchHistoryRejectsUnknownPlayerId() {
        try {
            insertRaw("m-orphan-ghost", "m-orphan", "ghost-player")
            fail("Insert with a player_id not present in players must violate the foreign key")
        } catch (e: Exception) {
            // expected
        }
    }

    @Test
    fun testMatchHistoryRejectsDuplicateMatchForSamePlayer() {
        val p = playerDAO.createPlayer("uniq_user", "pass")
        insertRaw("row-1", "match-dup", p.id)
        try {
            insertRaw("row-2", "match-dup", p.id)
            fail("Second row with the same (match_id, player_id) must violate the unique index")
        } catch (e: Exception) {
            // expected
        }
        val rows = transaction { MatchHistoryTable.selectAll().where { MatchHistoryTable.matchId eq "match-dup" }.count() }
        assertEquals(1L, rows)
    }

    @Test
    fun testRecordMatchForExistingPlayersStillWorks() {
        val a = playerDAO.createPlayer("fk_a", "pass")
        val b = playerDAO.createPlayer("fk_b", "pass")
        assertTrue(historyRepository.recordMatch(
            matchId = "m-ok", playerId = a.id, opponentId = b.id, opponentUsername = "fk_b",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 3, opponentGuesses = 6,
            myTime = 30.0, opponentTime = 40.0, mode = "pvp"
        ))
        assertEquals(1, historyRepository.getHistoryForPlayer(a.id).size)
    }

    @Test
    fun testInitDropsLegacyQuotedDateColumn() {
        // Older builds created "date" quoted (it is an SQL keyword) and NOT NULL; inserts must still work after init
        val url = "jdbc:h2:mem:schema_legacy_date_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1"
        DatabaseFactory.init(url)
        transaction {
            exec("ALTER TABLE ${MatchHistoryTable.nameInDatabaseCase()} ADD COLUMN \"date\" VARCHAR(32) NOT NULL DEFAULT ''")
            exec("ALTER TABLE ${MatchHistoryTable.nameInDatabaseCase()} ALTER COLUMN \"date\" DROP DEFAULT")
        }
        DatabaseFactory.init(url)
        val p = PlayerDAO().createPlayer("legacy_date_user", "pass")
        assertTrue(MatchHistoryDAO().recordMatch(
            matchId = "m-legacy-date", playerId = p.id, opponentId = "bot", opponentUsername = "Bot - Dễ",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 3, opponentGuesses = 6,
            myTime = 20.0, opponentTime = 0.0, mode = "pve"
        ))
    }

    @Test
    fun testInitRenamesLegacyNamedBotsInPveHistory() {
        val url = "jdbc:h2:mem:schema_bots_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1"
        DatabaseFactory.init(url)
        val p = PlayerDAO().createPlayer("bot_hist_user", "pass")
        val repo = MatchHistoryDAO()
        repo.recordMatch(matchId = "pve-old-1", playerId = p.id, opponentId = "bot", opponentUsername = "WordMaster",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 3, opponentGuesses = 6,
            myTime = 20.0, opponentTime = 0.0, mode = "pve")
        repo.recordMatch(matchId = "pve-old-2", playerId = p.id, opponentId = "bot", opponentUsername = "Rookie99",
            opponentTotalScore = 0.0, result = "loss", score = 0.0, myGuesses = 6, opponentGuesses = 4,
            myTime = 90.0, opponentTime = 0.0, mode = "pve")

        DatabaseFactory.init(url)

        val names = MatchHistoryDAO().getHistoryForPlayer(p.id).associate { it.matchId to it.opponentUsername }
        assertEquals("Bot - Khó", names["pve-old-1"])
        assertEquals("Bot - Dễ", names["pve-old-2"])
    }

    @Test
    fun testReinitOnExistingDatabaseKeepsDataAndStarts() {
        val url = "jdbc:h2:mem:schema_reinit_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1"
        DatabaseFactory.init(url)
        val p = PlayerDAO().createPlayer("reinit_user", "pass")
        DatabaseFactory.init(url)
        assertNotNull(PlayerDAO().findById(p.id))
    }

    @Test
    fun testDerivedColumnsAreNotStoredButStillComputed() {
        val columns = transaction {
            exec("SELECT TABLE_NAME, COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE UPPER(TABLE_NAME) IN ('TBLPLAYER', 'TBLMATCHHISTORY')") { rs ->
                val list = mutableListOf<String>()
                while (rs.next()) list.add(rs.getString(1).lowercase() + "." + rs.getString(2).lowercase())
                list
            }!!
        }
        assertTrue(columns.contains("tblplayer.pvp_score"))
        assertFalse(columns.contains("tblplayer.total_score"))
        assertFalse(columns.contains("tblmatchhistory.score"))
        assertFalse(columns.contains("tblmatchhistory.date"))

        val a = playerDAO.createPlayer("derived_a", "pass", pvpScore = 2.0, pveScore = 1.5)
        assertEquals(3.5, playerDAO.findById(a.id)!!.totalScore, 0.001)

        val createdAt = java.util.Calendar.getInstance().apply { set(2026, 9, 26, 9, 5, 0) }.timeInMillis
        historyRepository.recordMatch(
            matchId = "m-derived", playerId = a.id, opponentId = "bot_easy", opponentUsername = "Bot - Dễ",
            opponentTotalScore = 0.0, result = "draw", score = 0.5, myGuesses = 6, opponentGuesses = 6,
            myTime = 60.0, opponentTime = 0.0, mode = "pve", createdAt = createdAt
        )
        val record = historyRepository.getHistoryForPlayer(a.id).single()
        assertEquals(0.5, record.score, 0.001)
        assertEquals("2026-10-26 09:05", record.date)
    }

    @Test
    fun testInitRenamesLegacyTablesAndKeepsRows() {
        val url = "jdbc:h2:mem:schema_legacy_names_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1"
        org.jetbrains.exposed.sql.Database.connect(url, driver = "org.h2.Driver", user = "sa", password = "")
        transaction {
            exec("CREATE TABLE players (id VARCHAR(64) PRIMARY KEY, username VARCHAR(32) NOT NULL, password_hash VARCHAR(128) NOT NULL, pvp_score DOUBLE DEFAULT 0 NOT NULL, pve_score DOUBLE DEFAULT 0 NOT NULL, total_score DOUBLE DEFAULT 0 NOT NULL)")
            exec("CREATE TABLE match_history (id VARCHAR(128) PRIMARY KEY, match_id VARCHAR(128) NOT NULL, player_id VARCHAR(128) NOT NULL, opponent_id VARCHAR(128) NOT NULL, opponent_username VARCHAR(128) NOT NULL, opponent_total_score DOUBLE DEFAULT 0 NOT NULL, \"result\" VARCHAR(16) NOT NULL, score DOUBLE DEFAULT 0 NOT NULL, my_guesses INT DEFAULT 0 NOT NULL, opponent_guesses INT DEFAULT 0 NOT NULL, my_time DOUBLE DEFAULT 0 NOT NULL, opponent_time DOUBLE DEFAULT 0 NOT NULL, mode VARCHAR(16) NOT NULL, secret_word VARCHAR(16) DEFAULT '' NOT NULL, created_at BIGINT NOT NULL, date VARCHAR(32) NOT NULL)")
            exec("INSERT INTO players VALUES ('old-1', 'old_user', 'hash', 2.0, 1.0, 3.0)")
            exec("INSERT INTO match_history VALUES ('m1-old-1', 'm1', 'old-1', 'bot_easy', 'Bot - Dễ', 0, 'win', 1.0, 3, 6, 20, 0, 'pve', 'CRANE', 1000, '1970-01-01 00:00')")
        }

        DatabaseFactory.init(url)

        val player = PlayerDAO().findById("old-1")
        assertNotNull(player)
        assertEquals(3.0, player!!.totalScore, 0.001)
        val history = MatchHistoryDAO().getHistoryForPlayer("old-1")
        assertEquals(1, history.size)
        assertEquals(1.0, history[0].score, 0.001)
        val tables = transaction {
            exec("SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC'") { rs ->
                val list = mutableListOf<String>()
                while (rs.next()) list.add(rs.getString(1).lowercase())
                list
            }!!
        }
        assertTrue(tables.containsAll(listOf("tblplayer", "tblmatchhistory")))
        assertFalse(tables.contains("players"))
        assertFalse(tables.contains("match_history"))
    }
}
