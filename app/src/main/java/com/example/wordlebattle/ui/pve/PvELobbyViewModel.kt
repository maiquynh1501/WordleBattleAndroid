package com.example.wordlebattle.ui.pve

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.model.BotPlayer
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.model.SkillLevel
import com.example.wordlebattle.data.repository.AuthRepository
import com.example.wordlebattle.data.repository.BotRepository
import com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class PvELobbyViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = AuthRepository(application)
    private val pvpRepository = TcpPvPRepositoryImpl.getInstance()

    private val _playerState = MutableStateFlow<Player?>(null)
    val playerState: StateFlow<Player?> = _playerState

    private val _difficulty = MutableStateFlow(SkillLevel.MEDIUM)
    val difficulty: StateFlow<SkillLevel> = _difficulty

    private val _pveHistory = MutableStateFlow<List<GameRecord>>(emptyList())
    val pveHistory: StateFlow<List<GameRecord>> = _pveHistory

    companion object {
        fun extractMatchKey(id: String): String {
            if (id.length >= 36 && id[8] == '-' && id[13] == '-' && id[18] == '-' && id[23] == '-') {
                return id.substring(0, 36)
            }
            return id
        }

        private val DATE_PATTERNS = arrayOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm",
            "dd/MM/yyyy HH:mm:ss",
            "dd/MM/yyyy HH:mm",
            "yyyy/MM/dd HH:mm:ss",
            "yyyy/MM/dd HH:mm"
        )

        fun parseDateMillis(dateStr: String?): Long {
            if (dateStr.isNullOrBlank()) return 0L
            val trimmed = dateStr.trim()
            val asMillis = trimmed.toLongOrNull()
            if (asMillis != null && asMillis > 1000000000L) {
                return asMillis
            }
            for (pattern in DATE_PATTERNS) {
                try {
                    val sdf = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
                    sdf.isLenient = false
                    val parsed = sdf.parse(trimmed)
                    if (parsed != null) return parsed.time
                } catch (_: Exception) {
                }
            }
            try {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                val parsed = sdf.parse(trimmed)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
            return 0L
        }

        fun sortHistoryRecords(records: List<GameRecord>): List<GameRecord> {
            return records.sortedWith { a, b ->
                val timeA = parseDateMillis(a.date)
                val timeB = parseDateMillis(b.date)
                val cmp = timeB.compareTo(timeA)
                if (cmp != 0) cmp else a.id.compareTo(b.id)
            }
        }

        fun combineAndDeduplicatePvE(
            serverRecs: List<GameRecord>,
            localRecs: List<GameRecord>
        ): List<GameRecord> {
            val serverPve = serverRecs.filter { it.mode == "pve" }
            val localPve = localRecs.filter { it.mode == "pve" }
            val serverMatchKeys = serverPve.map { extractMatchKey(it.id) }.toSet()
            val unsyncedLocal = localPve.filter { extractMatchKey(it.id) !in serverMatchKeys }

            // Map local records by match key so we can preserve opponentSkillLevel
            val localMap = localPve.associateBy { extractMatchKey(it.id) }

            val enrichedServerPve = serverPve.map { sRec ->
                val matchKey = extractMatchKey(sRec.id)
                val localMatch = localMap[matchKey]
                val bestSkill = localMatch?.opponentSkillLevel?.takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }
                    ?: sRec.opponentSkillLevel?.takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }
                    ?: com.example.wordlebattle.data.repository.BotRepository.getDifficultyForBot(sRec.opponentUsername)?.name?.lowercase()
                    ?: com.example.wordlebattle.data.repository.BotRepository.getDifficultyForBot(localMatch?.opponentUsername)?.name?.lowercase()
                sRec.copy(
                    opponentSkillLevel = bestSkill
                )
            }

            val enrichedUnsyncedLocal = unsyncedLocal.map { lRec ->
                val bestSkill = lRec.opponentSkillLevel?.takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }
                    ?: com.example.wordlebattle.data.repository.BotRepository.getDifficultyForBot(lRec.opponentUsername)?.name?.lowercase()
                if (bestSkill != lRec.opponentSkillLevel) lRec.copy(opponentSkillLevel = bestSkill) else lRec
            }

            val merged = (enrichedUnsyncedLocal + enrichedServerPve)
                .distinctBy { extractMatchKey(it.id) }

            return sortHistoryRecords(merged)
        }
    }

    init {
        viewModelScope.launch {
            combine(_playerState, pvpRepository.serverHistory) { player, serverRecs ->
                val localRecs = player?.gameHistory ?: emptyList()
                combineAndDeduplicatePvE(serverRecs, localRecs)
            }.collect { list ->
                _pveHistory.value = list
            }
        }
        viewModelScope.launch {
            pvpRepository.serverHistory.collect {
                val refreshed = authRepository.getSessionPlayer()
                if (refreshed != null) {
                    _playerState.value = refreshed
                }
            }
        }
    }

    fun setDifficulty(level: SkillLevel) {
        _difficulty.value = level
    }

    fun loadPlayer() {
        viewModelScope.launch {
            val player = authRepository.getSessionPlayer()
            _playerState.value = player
            if (player != null && (pvpRepository.currentUserId == null || !pvpRepository.isConnected())) {
                pvpRepository.login(
                    username = player.username,
                    password = player.passwordHash
                )
            } else {
                pvpRepository.ensureConnected()
                pvpRepository.fetchHistory()
                pvpRepository.syncPendingPveMatches()
            }
        }
    }

    fun getRandomBotForSelectedDifficulty(): BotPlayer? {
        val botsAtDiff = BotRepository.BOTS.filter { it.skillLevel == _difficulty.value }
        return if (botsAtDiff.isNotEmpty()) {
            botsAtDiff.random()
        } else {
            null
        }
    }
}
