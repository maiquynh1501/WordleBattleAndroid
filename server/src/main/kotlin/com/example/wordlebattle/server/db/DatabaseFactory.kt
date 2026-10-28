package com.example.wordlebattle.server.db

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.lowerCase
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import java.security.MessageDigest

// Table names follow the textbook convention tblXxx (renamed from players / match_history, see renameLegacyTables)
object PlayersTable : Table("tblPlayer") {
    val id = varchar("id", 64)
    // Index and foreign key names are fixed so that renamed legacy tables keep their existing constraints
    val username = varchar("username", 32).uniqueIndex("players_username_unique")
    val passwordHash = varchar("password_hash", 128)
    val pvpScore = double("pvp_score").default(0.0)
    val pveScore = double("pve_score").default(0.0)

    override val primaryKey = PrimaryKey(id)
}

object MatchHistoryTable : Table("tblMatchHistory") {
    val id = varchar("id", 128)
    val matchId = varchar("match_id", 128)
    val playerId = varchar("player_id", 128).references(PlayersTable.id, fkName = "fk_match_history_player_id__id")
    val opponentId = varchar("opponent_id", 128)
    val opponentUsername = varchar("opponent_username", 128)
    val opponentTotalScore = double("opponent_total_score").default(0.0)
    val result = varchar("result", 16) // "win" | "draw" | "loss"
    val myGuesses = integer("my_guesses").default(0)
    val opponentGuesses = integer("opponent_guesses").default(0)
    val myTime = double("my_time").default(0.0)
    val opponentTime = double("opponent_time").default(0.0)
    val mode = varchar("mode", 16) // "pvp" | "pve"
    val secretWord = varchar("secret_word", 16).default("")
    val createdAt = long("created_at")

    override val primaryKey = PrimaryKey(id)

    init {
        // A player can have at most one record per match (prevents double scoring at the DB level)
        uniqueIndex("uq_match_history_match_player", matchId, playerId)
    }
}

object DatabaseFactory {
    // Old bot names (lowercase) -> current bot label, used only by the migration in init()
    private val LEGACY_BOT_RENAMES: Map<String, List<String>> = mapOf(
        "Bot - Dễ" to listOf("rookie99", "noobplayer"),
        "Bot - Trung bình" to listOf("lexibot", "alphaguesser"),
        "Bot - Khó" to listOf("wordmaster", "quicktyper")
    )

    // Connection shared by every DAO (see DAO.con); set once by init()
    lateinit var database: Database
        private set

    fun init(
        // AUTO_SERVER lets H2 Console / DBeaver open the same file while the game server is running
        jdbcUrl: String = System.getenv("DB_URL") ?: "jdbc:h2:file:./server_data/wordle_server_db;DB_CLOSE_DELAY=-1;AUTO_SERVER=TRUE",
        driver: String = if (jdbcUrl.startsWith("jdbc:postgresql")) "org.postgresql.Driver" else "org.h2.Driver",
        user: String = System.getenv("DB_USER") ?: "sa",
        pass: String = System.getenv("DB_PASS") ?: ""
    ) {
        if (jdbcUrl.contains("file:") || (!jdbcUrl.contains(":mem:") && jdbcUrl.startsWith("jdbc:h2:"))) {
            java.io.File("server_data").mkdirs()
        }
        database = Database.connect(
            url = jdbcUrl,
            driver = driver,
            user = user,
            password = pass
        )
        renameLegacyTables()
        // Create missing tables/columns first. Constraints that existing legacy data violates
        // are retried after the data migrations below.
        applySchemaChanges()
        // Legacy databases still have the derived columns: use them once, then drop them
        migrateLegacyTotalScore()
        dropDerivedColumns()
        transaction {
            // Also reconcile pvpScore with match_history if match_history has higher verified score
            try {
                val pvpHistoryTotals = MatchHistoryTable.selectAll()
                    .where { MatchHistoryTable.mode eq "pvp" }
                    .groupBy { it[MatchHistoryTable.playerId] }
                for ((playerId, records) in pvpHistoryTotals) {
                    val sumScore: Double = records.sumOf { row -> scoreForResult(row[MatchHistoryTable.result]) }
                    val playerRow = PlayersTable.selectAll().where { PlayersTable.id eq playerId }.singleOrNull()
                    if (playerRow != null) {
                        val curPvp = playerRow[PlayersTable.pvpScore]
                        if (sumScore > curPvp) {
                            PlayersTable.update({ PlayersTable.id eq playerId }) {
                                it[pvpScore] = sumScore
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                println("[Database] Match history reconciliation error: ${e.message}")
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

            // One-time rename: PvE history from the old named bots now uses the unnamed per-difficulty bots
            try {
                for ((newName, oldNames) in LEGACY_BOT_RENAMES) {
                    MatchHistoryTable.update({
                        (MatchHistoryTable.mode eq "pve") and (MatchHistoryTable.opponentUsername.lowerCase() inList oldNames)
                    }) {
                        it[opponentUsername] = newName
                    }
                }
            } catch (e: Exception) {
                println("[Database] Legacy bot rename error: ${e.message}")
            }
        }
        // Second pass: add constraints (FK, unique index) now that legacy rows are normalized
        applySchemaChanges()
        // score_audit_log was created by older builds but never written to
        transaction { exec("DROP TABLE IF EXISTS score_audit_log") }
        println("[Database] Connected to $jdbcUrl ($driver)")
    }

    /**
     * Older builds named the tables players / match_history. Rename them to the tblXxx names
     * before Exposed creates anything, so existing rows and constraints are kept.
     */
    private fun renameLegacyTables() {
        for ((old, table) in listOf("players" to PlayersTable, "match_history" to MatchHistoryTable)) {
            try {
                transaction { exec("ALTER TABLE $old RENAME TO ${table.nameInDatabaseCase()}") }
            } catch (_: Exception) {
                // Fresh database, or already renamed
            }
        }
    }

    /**
     * Older builds stored only total_score (competitive PvP points). Move it into pvp_score
     * for players whose split scores are still empty, before the column is dropped.
     */
    private fun migrateLegacyTotalScore() {
        try {
            transaction {
                exec("UPDATE ${PlayersTable.nameInDatabaseCase()} SET pvp_score = total_score WHERE total_score > 0 AND pvp_score = 0 AND pve_score = 0")
            }
        } catch (_: Exception) {
            // No legacy total_score column: nothing to migrate
        }
    }

    /**
     * total_score (= pvp_score + pve_score), match_history.score (from result) and
     * match_history.date (from created_at) are derived attributes, computed when rows are read.
     */
    private fun dropDerivedColumns() {
        val players = transaction { PlayersTable.nameInDatabaseCase() }
        val history = transaction { MatchHistoryTable.nameInDatabaseCase() }
        for (sql in listOf(
            "ALTER TABLE $players DROP COLUMN IF EXISTS total_score",
            "ALTER TABLE $history DROP COLUMN IF EXISTS score",
            "ALTER TABLE $history DROP COLUMN IF EXISTS date",
            // Exposed quoted these keyword names when it created them, so H2 stores them in lowercase
            "ALTER TABLE $history DROP COLUMN IF EXISTS \"date\"",
            "ALTER TABLE $history DROP COLUMN IF EXISTS \"score\""
        )) {
            try {
                transaction { exec(sql) }
            } catch (e: Exception) {
                println("[Database] Could not drop derived column: $sql (${e.message})")
            }
        }
    }

    /**
     * Runs each pending schema statement in its own transaction so that one constraint
     * rejected by legacy data (e.g. an orphan player_id) is logged instead of aborting startup.
     */
    private fun applySchemaChanges() {
        val statements = transaction {
            SchemaUtils.statementsRequiredToActualizeScheme(PlayersTable, MatchHistoryTable)
        }
        for (sql in statements) {
            try {
                transaction { exec(sql) }
            } catch (e: Exception) {
                // Exposed cannot always detect existing H2 unique constraints and re-proposes them
                if (e.message?.contains("already exists", ignoreCase = true) == true) continue
                println("[Database] Schema change skipped (existing data violates it): $sql (${e.message})")
            }
        }
    }

    fun hashPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(password.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}
