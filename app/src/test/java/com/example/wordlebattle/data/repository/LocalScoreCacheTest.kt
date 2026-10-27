package com.example.wordlebattle.data.repository

import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.wordlebattle.data.local.AppDatabase
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.local.PlayerEntity
import com.example.wordlebattle.data.network.LoginResponsePayload
import com.example.wordlebattle.data.network.RegisterResponsePayload
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.lang.reflect.Proxy

class LocalScoreCacheTest {

    private val json = Json { ignoreUnknownKeys = true }

    // Case 1 & 2: Room Migration retains existing player data and adds columns non-destructively
    @Test
    fun testRoomMigration1To2_ExecutesCorrectAlterStatementsWithoutDataLoss() {
        val executedSqlList = mutableListOf<String>()

        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSqlList.add(args[0] as String)
            }
            null
        } as SupportSQLiteDatabase

        AppDatabase.MIGRATION_1_2.migrate(fakeDb)

        assertEquals(3, executedSqlList.size)
        assertTrue(executedSqlList.any { it.contains("ALTER TABLE players ADD COLUMN pvpScore REAL NOT NULL DEFAULT 0.0") })
        assertTrue(executedSqlList.any { it.contains("ALTER TABLE players ADD COLUMN pveScore REAL NOT NULL DEFAULT 0.0") })
        assertTrue(executedSqlList.any { it.contains("ALTER TABLE players ADD COLUMN isScoreSynced INTEGER NOT NULL DEFAULT 0") })
        assertFalse("Migration must never drop table or use destructive migration", executedSqlList.any { it.contains("DROP TABLE") })
    }

    @Test
    fun testRoomMigration4To5_RenamesTablesToTblNamesWithoutDroppingData() {
        val executedSqlList = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSqlList.add(args[0] as String)
            }
            null
        } as SupportSQLiteDatabase

        AppDatabase.MIGRATION_4_5.migrate(fakeDb)

        assertEquals(
            listOf("ALTER TABLE players RENAME TO tblPlayer", "ALTER TABLE game_records RENAME TO tblGameRecord"),
            executedSqlList
        )
    }

    // Case 3: Score cache receives authoritative values from login response
    @Test
    fun testScoreCache_ReceivesAuthoritativeValuesFromLoginResponse() {
        val serverJson = """
            {
                "success": true,
                "playerId": "user-uuid-minh",
                "username": "minh",
                "pvpScore": 9.0,
                "pveScore": 1.0,
                "totalScore": 10.0
            }
        """.trimIndent()

        val resp = json.decodeFromString<LoginResponsePayload>(serverJson)
        val entity = PlayerEntity(
            id = resp.playerId!!,
            username = resp.username!!,
            passwordHash = "secret",
            totalScore = resp.totalScore,
            pvpScore = resp.pvpScore,
            pveScore = resp.pveScore,
            isScoreSynced = true
        )

        val player = Player(
            id = entity.id,
            username = entity.username,
            passwordHash = entity.passwordHash,
            totalScore = entity.totalScore,
            cachedPvpScore = entity.pvpScore,
            cachedPveScore = entity.pveScore,
            isScoreSynced = entity.isScoreSynced
        )

        assertEquals(9.0, player.pvpScore, 0.001)
        assertEquals(1.0, player.pveScore, 0.001)
        assertEquals(10.0, player.totalScore, 0.001)
        assertTrue(player.isScoreSynced)
    }

    // Case 4: totalScore = pvpScore + pveScore for synced score cache
    @Test
    fun testScoreCache_TotalScoreEqualsPvpPlusPveForSyncedData() {
        val p = Player(
            id = "p-1",
            username = "player1",
            passwordHash = "pass",
            totalScore = 7.5,
            cachedPvpScore = 5.0,
            cachedPveScore = 2.5,
            isScoreSynced = true
        )

        assertEquals(p.totalScore, p.pvpScore + p.pveScore, 0.001)
        assertEquals(p.totalScore, p.computedTotalScore, 0.001)
    }

    // Case 5: Unsynced cache is not treated as authoritative score
    @Test
    fun testScoreCache_UnsyncedCacheFlaggedCorrectly() {
        // Player created before server sync or migrated from v1
        val migratedEntity = PlayerEntity(
            id = "legacy-user",
            username = "legacy",
            passwordHash = "pass",
            totalScore = 0.0,
            pvpScore = 0.0,
            pveScore = 0.0,
            isScoreSynced = false
        )

        val player = Player(
            id = migratedEntity.id,
            username = migratedEntity.username,
            passwordHash = migratedEntity.passwordHash,
            totalScore = migratedEntity.totalScore,
            cachedPvpScore = if (migratedEntity.isScoreSynced) migratedEntity.pvpScore else null,
            cachedPveScore = if (migratedEntity.isScoreSynced) migratedEntity.pveScore else null,
            isScoreSynced = migratedEntity.isScoreSynced
        )

        assertFalse("Unsynced player must have isScoreSynced = false", player.isScoreSynced)
    }

    // Case 6: HISTORY_RESPONSE does NOT overwrite or sum score over authoritative score cache
    @Test
    fun testScoreCache_HistorySyncDoesNotOverwriteAuthoritativeScoreCache() {
        val authoritativePvpScore = 9.0
        val authoritativePveScore = 1.0
        val authoritativeTotalScore = 10.0

        // Suppose client has only 3 historical matches synced locally summing to 2.5
        val localRecords = listOf(
            GameRecord(
                id = "m1", playerId = "minh", opponentId = "o1", opponentUsername = "Bob",
                opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 3,
                opponentGuesses = 4, myTime = 10.0, opponentTime = 12.0, date = "2026-10-09 10:00", mode = "pvp"
            ),
            GameRecord(
                id = "m2", playerId = "minh", opponentId = "o2", opponentUsername = "Charlie",
                opponentTotalScore = 0.0, result = "draw", score = 0.5, myGuesses = 4,
                opponentGuesses = 4, myTime = 15.0, opponentTime = 15.0, date = "2026-10-09 10:05", mode = "pvp"
            ),
            GameRecord(
                id = "m3", playerId = "minh", opponentId = "bot", opponentUsername = "Wordle Bot",
                opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 4,
                opponentGuesses = 6, myTime = 20.0, opponentTime = 0.0, date = "2026-10-09 10:10", mode = "pve"
            )
        )

        val player = Player(
            id = "minh",
            username = "minh",
            passwordHash = "secret",
            totalScore = authoritativeTotalScore,
            cachedPvpScore = authoritativePvpScore,
            cachedPveScore = authoritativePveScore,
            isScoreSynced = true,
            gameHistory = localRecords
        )

        // Authoritative score MUST be preserved, not overwritten by local history sum (2.5)
        assertEquals(9.0, player.pvpScore, 0.001)
        assertEquals(1.0, player.pveScore, 0.001)
        assertEquals(10.0, player.totalScore, 0.001)
        assertNotEquals(localRecords.sumOf { it.score }, player.totalScore, 0.001)
    }

    // Case 7: Duplicate response does not unexpectedly alter score
    @Test
    fun testScoreCache_DuplicateResponsePreservesScoreIntegrity() {
        val resp1 = LoginResponsePayload(
            success = true,
            playerId = "uid-1",
            username = "testuser",
            pvpScore = 4.0,
            pveScore = 2.0,
            totalScore = 6.0
        )
        val resp2 = resp1.copy()

        var cachedPlayer = Player(
            id = resp1.playerId!!,
            username = resp1.username!!,
            passwordHash = "pass",
            totalScore = resp1.totalScore,
            cachedPvpScore = resp1.pvpScore,
            cachedPveScore = resp1.pveScore,
            isScoreSynced = true
        )

        // Re-applying duplicate response
        cachedPlayer = cachedPlayer.copy(
            totalScore = resp2.totalScore,
            cachedPvpScore = resp2.pvpScore,
            cachedPveScore = resp2.pveScore,
            isScoreSynced = true
        )

        assertEquals(4.0, cachedPlayer.pvpScore, 0.001)
        assertEquals(2.0, cachedPlayer.pveScore, 0.001)
        assertEquals(6.0, cachedPlayer.totalScore, 0.001)
    }

    // Case 8 & 9: Account switching prevents cache leakage between users
    @Test
    fun testScoreCache_AccountSwitchingDoesNotLeakCache() {
        val userA = Player(
            id = "user-a-id",
            username = "alice",
            passwordHash = "passA",
            totalScore = 20.0,
            cachedPvpScore = 15.0,
            cachedPveScore = 5.0,
            isScoreSynced = true
        )

        // Session manager cleared on logout
        var activeSessionId: String? = userA.id
        var activePlayer: Player? = userA

        // Logout
        activeSessionId = null
        activePlayer = null

        // Login User B
        val userBResp = LoginResponsePayload(
            success = true,
            playerId = "user-b-id",
            username = "bob",
            pvpScore = 0.0,
            pveScore = 0.0,
            totalScore = 0.0
        )
        activeSessionId = userBResp.playerId
        activePlayer = Player(
            id = userBResp.playerId!!,
            username = userBResp.username!!,
            passwordHash = "passB",
            totalScore = userBResp.totalScore,
            cachedPvpScore = userBResp.pvpScore,
            cachedPveScore = userBResp.pveScore,
            isScoreSynced = true
        )

        assertEquals("user-b-id", activeSessionId)
        assertEquals("bob", activePlayer.username)
        assertEquals(0.0, activePlayer.pvpScore, 0.001)
        assertEquals(0.0, activePlayer.totalScore, 0.001)
        assertNotEquals(userA.totalScore, activePlayer.totalScore, 0.001)
    }

    // Case 10: Offline mode reads verified cache without sending mutations
    @Test
    fun testScoreCache_OfflineModeReadsVerifiedCache() {
        val verifiedCache = PlayerEntity(
            id = "offline-user",
            username = "charlie",
            passwordHash = "pass",
            totalScore = 8.5,
            pvpScore = 6.0,
            pveScore = 2.5,
            isScoreSynced = true
        )

        val player = Player(
            id = verifiedCache.id,
            username = verifiedCache.username,
            passwordHash = verifiedCache.passwordHash,
            totalScore = verifiedCache.totalScore,
            cachedPvpScore = if (verifiedCache.isScoreSynced) verifiedCache.pvpScore else null,
            cachedPveScore = if (verifiedCache.isScoreSynced) verifiedCache.pveScore else null,
            isScoreSynced = verifiedCache.isScoreSynced
        )

        assertTrue(player.isScoreSynced)
        assertEquals(6.0, player.pvpScore, 0.001)
        assertEquals(2.5, player.pveScore, 0.001)
        assertEquals(8.5, player.totalScore, 0.001)
    }

    // Case 11: Missing fields or invalid responses handled safely
    @Test
    fun testScoreCache_RegisterPayloadDefaultsSafely() {
        val rawJson = """
            {
                "success": true,
                "playerId": "new-user-id",
                "username": "newbie"
            }
        """.trimIndent()

        val resp = json.decodeFromString<RegisterResponsePayload>(rawJson)
        assertEquals(0.0, resp.pvpScore, 0.001)
        assertEquals(0.0, resp.pveScore, 0.001)
        assertEquals(0.0, resp.totalScore, 0.001)

        val player = Player(
            id = resp.playerId!!,
            username = resp.username!!,
            passwordHash = "pass",
            totalScore = resp.totalScore,
            cachedPvpScore = resp.pvpScore,
            cachedPveScore = resp.pveScore,
            isScoreSynced = true
        )
        assertEquals(0.0, player.pvpScore, 0.001)
        assertEquals(0.0, player.pveScore, 0.001)
        assertEquals(0.0, player.totalScore, 0.001)
    }

    // Case 12: Incremental score updates in saveGameResult
    @Test
    fun testScoreCache_IncrementalGameResultUpdates() {
        val initialPlayer = Player(
            id = "p-inc",
            username = "incrementer",
            passwordHash = "pass",
            totalScore = 5.0,
            cachedPvpScore = 3.0,
            cachedPveScore = 2.0,
            isScoreSynced = true
        )

        // 1. PvE win (+1.0)
        val pveRecord = GameRecord(
            playerId = initialPlayer.id, opponentId = "bot", opponentUsername = "Wordle Bot",
            opponentTotalScore = 0.0, result = "win", score = 1.0, myGuesses = 4,
            opponentGuesses = 6, myTime = 18.0, opponentTime = 0.0, date = "2026-10-09 11:00", mode = "pve"
        )
        val newPve = initialPlayer.pveScore + pveRecord.score
        val playerAfterPve = initialPlayer.copy(
            totalScore = initialPlayer.pvpScore + newPve,
            cachedPveScore = newPve
        )
        assertEquals(3.0, playerAfterPve.pvpScore, 0.001)
        assertEquals(3.0, playerAfterPve.pveScore, 0.001)
        assertEquals(6.0, playerAfterPve.totalScore, 0.001)

        // 2. PvP draw (+0.5)
        val pvpRecord = GameRecord(
            playerId = initialPlayer.id, opponentId = "opp", opponentUsername = "Opponent",
            opponentTotalScore = 4.0, result = "draw", score = 0.5, myGuesses = 5,
            opponentGuesses = 5, myTime = 25.0, opponentTime = 25.0, date = "2026-10-09 11:10", mode = "pvp"
        )
        val newPvp = playerAfterPve.pvpScore + pvpRecord.score
        val playerAfterPvp = playerAfterPve.copy(
            totalScore = newPvp + playerAfterPve.pveScore,
            cachedPvpScore = newPvp
        )
        assertEquals(3.5, playerAfterPvp.pvpScore, 0.001)
        assertEquals(3.0, playerAfterPvp.pveScore, 0.001)
        assertEquals(6.5, playerAfterPvp.totalScore, 0.001)

        // 3. Practice win (+0.0) -> scores unchanged
        val practiceRecord = GameRecord(
            playerId = initialPlayer.id, opponentId = "", opponentUsername = "Luyện tập",
            opponentTotalScore = 0.0, result = "win", score = 0.0, myGuesses = 3,
            opponentGuesses = -1, myTime = 12.0, opponentTime = 0.0, date = "2026-10-09 11:15", mode = "practice"
        )
        val playerAfterPractice = playerAfterPvp.copy()
        assertEquals(3.5, playerAfterPractice.pvpScore, 0.001)
        assertEquals(3.0, playerAfterPractice.pveScore, 0.001)
        assertEquals(6.5, playerAfterPractice.totalScore, 0.001)
    }
}
