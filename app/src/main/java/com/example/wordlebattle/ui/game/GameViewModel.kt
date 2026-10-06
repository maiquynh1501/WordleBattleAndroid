package com.example.wordlebattle.ui.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.dictionary.WordleDictionary
import com.example.wordlebattle.data.model.BotPlayer
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.data.model.GameType
import com.example.wordlebattle.data.model.GuessResult
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.model.SkillLevel
import com.example.wordlebattle.data.model.TileStatus
import com.example.wordlebattle.data.repository.AuthRepository
import com.example.wordlebattle.data.repository.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs
import kotlin.random.Random

data class GameResultData(
    val winner: String, // "me" | "opponent" | "draw"
    val score: Double,
    val secretWord: String
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = AuthRepository(application)
    private val gameRepository = GameRepository(application)

    private val _playerState = MutableStateFlow<Player?>(null)
    val playerState: StateFlow<Player?> = _playerState

    var secretWord: String = WordleDictionary.getRandomWord()
    val myGuesses = MutableStateFlow<List<GuessResult>>(emptyList())
    val oppGuesses = MutableStateFlow<List<GuessResult>>(emptyList())
    val currentInput = MutableStateFlow("")
    val letterStatus = MutableStateFlow<Map<String, TileStatus>>(emptyMap())

    val myDone = MutableStateFlow(false)
    val oppDone = MutableStateFlow(false)
    val turnTimer = MutableStateFlow(30)
    val elapsed = MutableStateFlow(0)
    val errorMsg = MutableStateFlow("")

    val gameResult = MutableStateFlow<GameResultData?>(null)

    private var myGuessCount = -1
    private var myTotalTime = 0.0
    private var oppGuessCount = -1
    private var oppTotalTime = 0.0

    private var turnStartTime = System.currentTimeMillis()
    private var gameStartTime = System.currentTimeMillis()
    private var resolved = false
    private var submitting = false

    private var timerJob: Job? = null
    private var practiceTimerJob: Job? = null
    private var botJob: Job? = null

    var gameType: GameType = GameType.PRACTICE
    var opponent: BotPlayer? = null

    fun initGame(type: GameType, opp: BotPlayer?) {
        this.gameType = type
        this.opponent = opp

        // ── Reset toàn bộ state game cũ ──────────────────────────────────
        // Bắt buộc phải reset TRƯỚC khi start timer/bot để các điều kiện
        // while (myDone / resolved) trong coroutine được đánh giá đúng.
        secretWord         = WordleDictionary.getRandomWord()
        myGuesses.value    = emptyList()
        oppGuesses.value   = emptyList()
        currentInput.value = ""
        letterStatus.value = emptyMap()
        myDone.value       = false
        oppDone.value      = false
        turnTimer.value    = 30
        elapsed.value      = 0
        errorMsg.value     = ""
        gameResult.value   = null   // tránh collector gameResult fire lại sheet kết quả
        resolved           = false
        submitting         = false
        myGuessCount       = -1
        oppGuessCount      = -1
        myTotalTime        = 0.0
        oppTotalTime       = 0.0
        // ─────────────────────────────────────────────────────────────────

        this.gameStartTime = System.currentTimeMillis()
        this.turnStartTime = System.currentTimeMillis()

        viewModelScope.launch {
            _playerState.value = authRepository.getSessionPlayer()
        }

        if (gameType == GameType.PRACTICE) {
            startPracticeTimer()
        } else {
            startTurnTimer()
            startBotLoop()
        }
    }

    private fun startPracticeTimer() {
        practiceTimerJob?.cancel()
        practiceTimerJob = viewModelScope.launch {
            while (!myDone.value) {
                delay(500)
                elapsed.value = ((System.currentTimeMillis() - gameStartTime) / 1000).toInt()
            }
        }
    }

    private fun startTurnTimer() {
        timerJob?.cancel()
        turnTimer.value = 30
        timerJob = viewModelScope.launch {
            while (turnTimer.value > 0 && !myDone.value && !resolved) {
                delay(1000)
                turnTimer.value -= 1
            }
            if (turnTimer.value <= 0 && !myDone.value && !resolved) {
                val input = currentInput.value
                if (input.length == 5 && WordleDictionary.isValidWord(input)) {
                    doSubmit(input)
                } else {
                    skipTurn()
                }
            }
        }
    }

    private fun startBotLoop() {
        if (gameType == GameType.PRACTICE || opponent == null) return
        botJob?.cancel()
        botJob = viewModelScope.launch {
            val skill = opponent!!.skillLevel
            while (!oppDone.value && !resolved && oppGuesses.value.size < 6) {
                val botDelayMs = getBotDelayMs(skill)
                delay(botDelayMs)
                if (resolved) break

                val word = WordleDictionary.botPickWord(
                    oppGuesses.value,
                    WordleDictionary.VALID_GUESSES,
                    skill
                )
                val tiles = WordleDictionary.checkGuess(word, secretWord)
                val won = tiles.all { it == TileStatus.CORRECT }
                oppTotalTime += botDelayMs / 1000.0

                val updatedOpp = oppGuesses.value + GuessResult(word, tiles)
                oppGuesses.value = updatedOpp

                if (won || updatedOpp.size >= 6) {
                    oppGuessCount = if (won) updatedOpp.size else -1
                    oppDone.value = true
                    checkResolution()
                    break
                }
            }
        }
    }

    private fun getBotDelayMs(skill: SkillLevel): Long {
        return when (skill) {
            SkillLevel.HARD -> (3000 + Random.nextDouble() * 5000).toLong()
            SkillLevel.MEDIUM -> (8000 + Random.nextDouble() * 7000).toLong()
            SkillLevel.EASY -> (15000 + Random.nextDouble() * 10000).toLong()
        }
    }

    fun handleKey(key: String) {
        if (myDone.value || resolved) return
        errorMsg.value = ""

        when (key) {
            "⌫" -> {
                if (currentInput.value.isNotEmpty()) {
                    currentInput.value = currentInput.value.dropLast(1)
                }
            }
            "ENTER" -> {
                val input = currentInput.value
                if (input.length < 5) {
                    triggerError("Cần đủ 5 chữ cái!")
                    return
                }
                if (!WordleDictionary.isValidWord(input)) {
                    triggerError("Từ không hợp lệ!")
                    return
                }
                doSubmit(input)
            }
            else -> {
                if (key.matches(Regex("^[A-Z]$")) && currentInput.value.length < 5) {
                    currentInput.value += key
                }
            }
        }
    }

    private fun triggerError(msg: String) {
        viewModelScope.launch {
            errorMsg.value = msg
            delay(900)
            if (errorMsg.value == msg) {
                errorMsg.value = ""
            }
        }
    }

    private fun doSubmit(word: String) {
        if (submitting) return
        submitting = true
        myTotalTime += (System.currentTimeMillis() - turnStartTime) / 1000.0

        val tiles = WordleDictionary.checkGuess(word, secretWord)
        val updated = myGuesses.value + GuessResult(word.uppercase(), tiles)

        val newLetterStatus = letterStatus.value.toMutableMap()
        word.uppercase().forEachIndexed { i, ch ->
            val strCh = ch.toString()
            val cur = newLetterStatus[strCh]
            val nxt = tiles[i]
            if (cur == null || nxt == TileStatus.CORRECT || (nxt == TileStatus.PRESENT && cur == TileStatus.ABSENT)) {
                newLetterStatus[strCh] = nxt
            }
        }

        letterStatus.value = newLetterStatus
        myGuesses.value = updated
        currentInput.value = ""

        if (gameType != GameType.PRACTICE) {
            startTurnTimer()
        }
        turnStartTime = System.currentTimeMillis()

        val won = tiles.all { it == TileStatus.CORRECT }
        if (won || updated.size >= 6) {
            myGuessCount = if (won) updated.size else -1
            myDone.value = true
            checkResolution()
        } else {
            submitting = false
        }
    }

    private fun skipTurn() {
        if (submitting) return
        submitting = true
        myTotalTime += (System.currentTimeMillis() - turnStartTime) / 1000.0

        val updated = myGuesses.value + GuessResult("     ", List(5) { TileStatus.EMPTY })
        myGuesses.value = updated
        currentInput.value = ""

        startTurnTimer()
        turnStartTime = System.currentTimeMillis()
        triggerError("Hết giờ!")

        if (updated.size >= 6) {
            myGuessCount = -1
            myDone.value = true
            checkResolution()
        } else {
            submitting = false
        }
    }

    fun handleForfeit() {
        if (!resolved) {
            resolved = true
            val myG = if (myDone.value) myGuessCount else -1
            val myT = if (myDone.value) myTotalTime else 0.0
            val oppG = if (gameType != GameType.PRACTICE && oppDone.value) oppGuessCount else -1
            val oppT = if (gameType != GameType.PRACTICE && oppDone.value) oppTotalTime else 0.0

            val winner = if (!myDone.value) {
                "opponent"
            } else if (gameType == GameType.PRACTICE) {
                if (myG > 0) "me" else "opponent"
            } else {
                determineWinner(myG, myT, oppG, oppT)
            }
            saveResultAndFinalize(winner, myG, myT, oppG, oppT)
        }
    }

    private fun checkResolution() {
        if (resolved) return
        val myWon = myDone.value && myGuessCount > 0
        val oppWon = oppDone.value && oppGuessCount > 0
        var go = false

        if (gameType == GameType.PRACTICE) {
            if (myDone.value) go = true
        } else {
            if (myWon || oppWon || (myDone.value && oppDone.value)) go = true
        }

        if (!go) return
        resolved = true

        val myG = myGuessCount
        val myT = myTotalTime
        val oppG = if (gameType != GameType.PRACTICE) oppGuessCount else -1
        val oppT = if (gameType != GameType.PRACTICE) oppTotalTime else 0.0

        val winner = if (gameType == GameType.PRACTICE) {
            if (myG > 0) "me" else "opponent"
        } else {
            determineWinner(myG, myT, oppG, oppT)
        }

        saveResultAndFinalize(winner, myG, myT, oppG, oppT)
    }

    private fun determineWinner(myG: Int, myT: Double, oppG: Int, oppT: Double): String {
        if (myG < 0 && oppG < 0) return "draw"
        if (myG < 0) return "opponent"
        if (oppG < 0) return "me"
        if (myG != oppG) return if (myG < oppG) "me" else "opponent"
        if (abs(myT - oppT) < 0.01) return "draw"
        return if (myT < oppT) "me" else "opponent"
    }

    private fun saveResultAndFinalize(winner: String, myG: Int, myT: Double, oppG: Int, oppT: Double) {
        val score = if (gameType == GameType.PRACTICE) {
            0.0
        } else {
            if (winner == "me") 1.0 else if (winner == "draw") 0.5 else 0.0
        }
        val currentPlayer = _playerState.value

        if (currentPlayer != null) {
            val record = GameRecord(
                id = UUID.randomUUID().toString(),
                playerId = currentPlayer.id,
                opponentId = opponent?.id ?: "solo",
                opponentUsername = opponent?.username ?: "Luyện tập",
                opponentTotalScore = opponent?.totalScore ?: 0.0,
                result = if (winner == "me") "win" else if (winner == "draw") "draw" else "loss",
                score = score,
                myGuesses = myG,
                opponentGuesses = oppG,
                myTime = myT,
                opponentTime = oppT,
                date = java.time.Instant.now().toString(),
                mode = gameType.toGameMode().toValue(),
                opponentSkillLevel = opponent?.skillLevel?.name?.lowercase()
            )

            viewModelScope.launch {
                val updatedPlayer = gameRepository.saveGameResult(currentPlayer, record)
                _playerState.value = updatedPlayer
                myDone.value = true
                oppDone.value = true
                gameResult.value = GameResultData(winner, score, secretWord)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        practiceTimerJob?.cancel()
        botJob?.cancel()
    }
}
