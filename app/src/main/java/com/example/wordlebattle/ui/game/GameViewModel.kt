package com.example.wordlebattle.ui.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.wordlebattle.data.dictionary.WordleDictionary
import com.example.wordlebattle.data.model.BotPlayer
import com.example.wordlebattle.data.model.GameOpponent
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.data.model.GameType
import com.example.wordlebattle.data.model.GuessResult
import com.example.wordlebattle.data.model.Player
import com.example.wordlebattle.data.model.SkillLevel
import com.example.wordlebattle.data.model.TileStatus
import com.example.wordlebattle.data.network.*
import com.example.wordlebattle.data.repository.AuthRepository
import com.example.wordlebattle.data.repository.GameRepository
import com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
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
    private val json = Json { ignoreUnknownKeys = true }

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
    val rematchWaiting = MutableStateFlow(false)
    val rematchDeclineMsg = MutableStateFlow("")
    val incomingRematch = MutableSharedFlow<ReceiveRematchPayload>(extraBufferCapacity = 16)
    val rematchLaunching = MutableStateFlow(false)
    val rematchNewGameStart = MutableSharedFlow<GameStartPayload>(extraBufferCapacity = 16)
    val rematchResultEvent = MutableSharedFlow<RematchResultPayload>(extraBufferCapacity = 16)

    val oppGuessCountState = MutableStateFlow(-1)
    val myGuessCountState = MutableStateFlow(-1)
    val myTotalTimeState = MutableStateFlow(0.0)

    private var myGuessCount = -1
    private var myTotalTime = 0.0
    private var oppGuessCount = -1
    private var oppTotalTime = 0.0

    private var turnStartTime = System.currentTimeMillis()
    private var gameStartTime = System.currentTimeMillis()
    private var resolved = false
    private var submitting = false
    private var resultFinalized = false

    private var timerJob: Job? = null
    private var practiceTimerJob: Job? = null
    private var botJob: Job? = null
    private var pvpTcpJob: Job? = null

    var gameType: GameType = GameType.PRACTICE
    var opponent: GameOpponent? = null
    var matchId: String? = null
    private var guessTimeoutSeconds: Int = 30

    fun initGame(type: GameType, opp: GameOpponent?) {
        this.gameType = type
        this.opponent = opp
        this.matchId = java.util.UUID.randomUUID().toString()

        resetState()

        this.gameStartTime = System.currentTimeMillis()
        this.turnStartTime = System.currentTimeMillis()

        viewModelScope.launch {
            _playerState.value = authRepository.getSessionPlayer()
        }

        if (gameType == GameType.PRACTICE) {
            TcpPvPRepositoryImpl.getInstance().setPlayerStatus("busy")
            startPracticeTimer()
        } else if (gameType == GameType.PVE) {
            TcpPvPRepositoryImpl.getInstance().setPlayerStatus("busy")
            startTurnTimer()
            startBotLoop()
        }
    }

    fun initPvpGame(matchId: String, opp: GameOpponent?, timeoutSeconds: Int = 30) {
        this.gameType = GameType.PVP
        this.opponent = opp
        this.matchId = matchId
        this.guessTimeoutSeconds = timeoutSeconds

        resetState()

        this.gameStartTime = System.currentTimeMillis()
        this.turnStartTime = System.currentTimeMillis()
        this.turnTimer.value = timeoutSeconds

        viewModelScope.launch {
            _playerState.value = authRepository.getSessionPlayer()
        }

        TcpPvPRepositoryImpl.getInstance().setPlayerStatus("busy")
        startPvpVisualTimer()
        listenToPvpNetworkMessages(matchId)
    }

    private fun resetState() {
        pvpTcpJob?.cancel()
        timerJob?.cancel()
        practiceTimerJob?.cancel()
        botJob?.cancel()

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
        gameResult.value   = null
        rematchWaiting.value = false
        rematchDeclineMsg.value = ""
        rematchLaunching.value = false
        resolved           = false
        submitting         = false
        resultFinalized    = false
        myGuessCount       = -1
        oppGuessCount      = -1
        myTotalTime        = 0.0
        oppTotalTime       = 0.0
        myGuessCountState.value = -1
        oppGuessCountState.value = -1
        myTotalTimeState.value = 0.0
    }

    private fun listenToPvpNetworkMessages(targetMatchId: String) {
        pvpTcpJob = viewModelScope.launch {
            TcpSocketClient.getInstance().incomingMessages.collect { msg ->
                handlePvpMessage(msg, targetMatchId)
            }
        }
    }

    private fun handlePvpMessage(msg: Message, targetMatchId: String) {
        try {
            when (msg.type) {
                "GUESS_RESULT" -> {
                    val payload = json.decodeFromString<GuessResultPayload>(msg.payload)
                    if (payload.matchId != targetMatchId) return

                    val tiles = payload.result.map {
                        when (it) {
                            "CORRECT" -> TileStatus.CORRECT
                            "PRESENT" -> TileStatus.PRESENT
                            else -> TileStatus.ABSENT
                        }
                    }

                    val updated = myGuesses.value + GuessResult(payload.guess, tiles)
                    val newLetterStatus = letterStatus.value.toMutableMap()
                    payload.guess.uppercase().forEachIndexed { i, ch ->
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

                    if (payload.isCorrect || payload.remainingGuesses <= 0) {
                        myGuessCount = if (payload.isCorrect) payload.guessNumber else -1
                        myGuessCountState.value = myGuessCount
                        myTotalTimeState.value = myTotalTime
                        myDone.value = true
                    } else {
                        startPvpVisualTimer()
                    }
                    submitting = false
                }

                "GUESS_ERROR" -> {
                    val payload = json.decodeFromString<GuessErrorPayload>(msg.payload)
                    if (payload.matchId != targetMatchId) return

                    submitting = false
                    val errorText = when (payload.reason) {
                        "invalid_word" -> "Từ không có trong từ điển!"
                        "invalid_length" -> "Cần đúng 5 chữ cái!"
                        "already_finished" -> "Bạn đã hoàn thành ván đấu!"
                        else -> "Lỗi đoán từ: ${payload.reason}"
                    }
                    triggerError(errorText)
                }

                "GUESS_TIMEOUT" -> {
                    val payload = json.decodeFromString<GuessTimeoutPayload>(msg.payload)
                    if (payload.matchId != targetMatchId) return

                    val updated = myGuesses.value + GuessResult("     ", List(5) { TileStatus.EMPTY })
                    myGuesses.value = updated
                    currentInput.value = ""
                    triggerError("Hết giờ!")

                    if (payload.remainingGuesses <= 0) {
                        myGuessCount = -1
                        myGuessCountState.value = -1
                        myTotalTimeState.value = myTotalTime
                        myDone.value = true
                    } else {
                        startPvpVisualTimer()
                    }
                    submitting = false
                }

                "OPPONENT_PROGRESS" -> {
                    val payload = json.decodeFromString<OpponentProgressPayload>(msg.payload)
                    println("[GameViewModel] OPPONENT_PROGRESS received: matchId=${payload.matchId} target=$targetMatchId resultSize=${payload.result.size} count=${payload.opponentGuessCount}")
                    if (payload.matchId != targetMatchId) return

                    if (payload.result.isNotEmpty()) {
                        // Render opponent tiles with real evaluation colors from server
                        val tiles = payload.result.map {
                            when (it) {
                                "CORRECT" -> TileStatus.CORRECT
                                "PRESENT" -> TileStatus.PRESENT
                                "ABSENT" -> TileStatus.ABSENT
                                else -> TileStatus.EMPTY
                            }
                        }
                        val maskedWord = if (payload.guess.isNotEmpty()) payload.guess else " ".repeat(tiles.size)
                        val updated = oppGuesses.value + GuessResult(maskedWord, tiles)
                        println("[GameViewModel] oppGuesses updated to size=${updated.size} tiles=${tiles.map { it.name }}")
                        oppGuesses.value = updated
                    } else {
                        // Fallback: pad with empty rows up to count (no result data)
                        println("[GameViewModel] OPPONENT_PROGRESS fallback branch: result empty — padding blank rows to ${payload.opponentGuessCount}")
                        var curList = oppGuesses.value
                        while (curList.size < payload.opponentGuessCount) {
                            curList = curList + GuessResult("     ", List(5) { TileStatus.EMPTY })
                        }
                        oppGuesses.value = curList
                    }

                    if (payload.opponentFinished) {
                        val oppWon = payload.result.isNotEmpty() && payload.result.all { it == "CORRECT" }
                        oppGuessCount = if (oppWon) payload.opponentGuessCount else -1
                        oppGuessCountState.value = oppGuessCount
                        oppDone.value = true
                    }
                }

                "RECEIVE_REMATCH" -> {
                    val payload = json.decodeFromString<ReceiveRematchPayload>(msg.payload)
                    incomingRematch.tryEmit(payload)
                }

                "REMATCH_RESULT" -> {
                    val payload = json.decodeFromString<RematchResultPayload>(msg.payload)
                    println("[REMATCH_TRACE] A_RECEIVE_REMATCH_RESULT matchId=${payload.matchId} reason=${payload.reason} accepted=${payload.accepted}")
                    val before = rematchWaiting.value
                    rematchWaiting.value = false
                    println("[REMATCH_TRACE] A_HANDLE_REMATCH_RESULT rematchWaitingBefore=$before rematchWaitingAfter=${rematchWaiting.value}")
                    rematchResultEvent.tryEmit(payload)
                    if (!payload.accepted) {
                        val oppName = payload.opponentUsername ?: opponent?.username ?: "Đối thủ"
                        val msgText = when (payload.reason) {
                            "opponent_disconnected" -> "$oppName đã ngắt kết nối."
                            "opponent_offline" -> "$oppName đã offline."
                            "opponent_busy" -> "$oppName đang bận."
                            "opponent_left" -> "$oppName đã rời trận."
                            "cancelled" -> "$oppName đã hủy yêu cầu tái đấu."
                            "match_not_found" -> "Trận đấu đã kết thúc."
                            else -> "$oppName đã từ chối tái đấu."
                        }
                        rematchDeclineMsg.value = msgText
                    }
                }

                "GAME_START" -> {
                    val payload = json.decodeFromString<GameStartPayload>(msg.payload)
                    if (payload.matchId != matchId) {
                        rematchWaiting.value = false
                        rematchLaunching.value = true
                        rematchNewGameStart.tryEmit(payload)
                    }
                }

                "MATCH_END" -> {
                    val payload = json.decodeFromString<MatchEndPayload>(msg.payload)
                    if (payload.matchId != targetMatchId) return

                    resolved = true
                    timerJob?.cancel()
                    secretWord = payload.secretWord

                    // Use server-assigned playerId from TcpPvPRepositoryImpl, NOT local Room ID
                    val serverMyId = com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().currentUserId
                    val winner = when {
                        payload.isDraw || payload.reason == "draw" -> "draw"
                        payload.reason == "you_win" || payload.reason == "opponent_disconnected" || payload.reason == "opponent_forfeited" -> "me"
                        payload.reason == "you_lose" || payload.reason == "you_disconnected" || payload.reason == "you_forfeited" -> "opponent"
                        serverMyId != null && payload.winnerId != null && payload.winnerId == serverMyId -> "me"
                        else -> "opponent"
                    }

                    myDone.value = true
                    oppDone.value = true

                    val myG = if (payload.yourSolved) payload.yourGuesses else -1
                    val oppG = if (payload.opponentSolved) payload.opponentGuesses else -1
                    val myT = myTotalTime
                    val oppT = oppTotalTime

                    myGuessCount = myG
                    oppGuessCount = oppG
                    myGuessCountState.value = myG
                    oppGuessCountState.value = oppG
                    myTotalTimeState.value = myT

                    saveResultAndFinalize(winner, myG, myT, oppG, oppT, payload.yourTotalScore)
                }
            }
        } catch (e: Exception) {
            println("[GameViewModel] PvP message error: ${e.message}")
        }
    }

    private fun startPvpVisualTimer() {
        timerJob?.cancel()
        turnTimer.value = guessTimeoutSeconds
        timerJob = viewModelScope.launch {
            while (turnTimer.value > 0 && !myDone.value && !resolved) {
                delay(1000)
                turnTimer.value -= 1
            }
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
        val bot = opponent as? BotPlayer ?: return
        botJob?.cancel()
        botJob = viewModelScope.launch {
            val skill = bot.skillLevel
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
                    oppGuessCountState.value = oppGuessCount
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

                if (gameType == GameType.PVP) {
                    if (submitting) return
                    submitting = true
                    val mId = matchId ?: return
                    TcpSocketClient.getInstance().send(
                        "SUBMIT_GUESS",
                        SubmitGuessPayload(matchId = mId, guess = input.uppercase())
                    )
                } else {
                    if (!WordleDictionary.isValidWord(input)) {
                        triggerError("Từ không hợp lệ!")
                        return
                    }
                    doSubmit(input)
                }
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
            myGuessCountState.value = myGuessCount
            myTotalTimeState.value = myTotalTime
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
            myGuessCountState.value = -1
            myTotalTimeState.value = myTotalTime
            myDone.value = true
            checkResolution()
        } else {
            submitting = false
        }
    }

    fun getPlayerId(): String = _playerState.value?.id ?: ""

    fun requestRematch() {
        val mid = matchId ?: return
        rematchWaiting.value = true
        rematchDeclineMsg.value = ""
        val payload = RematchRequestPayload(matchId = mid)
        println("[REMATCH_TRACE] SEND REMATCH_REQUEST matchId=$mid")
        TcpSocketClient.getInstance().send("REMATCH_REQUEST", payload)
    }

    fun cancelRematch() {
        val mid = matchId ?: return
        rematchWaiting.value = false
        val payload = CancelRematchPayload(matchId = mid)
        TcpSocketClient.getInstance().send("CANCEL_REMATCH", payload)
    }

    fun respondRematch(accept: Boolean) {
        val mid = matchId ?: return
        val payload = RematchResponsePayload(matchId = mid, accept = accept)
        TcpSocketClient.getInstance().send("REMATCH_RESPONSE", payload)
    }

    fun leaveMatch() {
        val mid = matchId ?: return
        if (gameType == GameType.PVP) {
            println("[REMATCH_TRACE] B_LEAVE_MATCH matchId=$mid")
            rematchWaiting.value = false
            val payload = LeaveMatchPayload(matchId = mid)
            println("[REMATCH_TRACE] SEND LEAVE_MATCH matchId=$mid")
            TcpSocketClient.getInstance().send("LEAVE_MATCH", payload)
        }
    }

    fun handleForfeit() {
        if (!resolved) {
            resolved = true
            val myG = if (myDone.value) myGuessCount else -1
            val myT = if (myDone.value) myTotalTime else 0.0
            val oppG = if (gameType != GameType.PRACTICE && oppDone.value) oppGuessCount else -1
            val oppT = if (gameType != GameType.PRACTICE && oppDone.value) oppTotalTime else 0.0

            if (gameType == GameType.PVP) {
                leaveMatch()
                saveResultAndFinalize("opponent", myG, myT, oppG, oppT)
            } else {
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
        val mySolved = myG > 0
        val oppSolved = oppG > 0

        return when {
            mySolved && !oppSolved -> "me"
            !mySolved && oppSolved -> "opponent"
            !mySolved && !oppSolved -> "draw"
            else -> {
                when {
                    myG < oppG -> "me"
                    myG > oppG -> "opponent"
                    else -> {
                        val diff = abs(myT - oppT)
                        when {
                            diff < 0.5 -> "draw"
                            myT < oppT -> "me"
                            else -> "opponent"
                        }
                    }
                }
            }
        }
    }

    private fun saveResultAndFinalize(
        winner: String,
        myG: Int,
        myT: Double,
        oppG: Int,
        oppT: Double,
        serverTotalScore: Double? = null
    ) {
        if (resultFinalized) {
            // Already finalized; if an authoritative serverTotalScore arrives subsequently, update score only
            if (serverTotalScore != null && gameType == GameType.PVP) {
                viewModelScope.launch {
                    val p = _playerState.value ?: authRepository.getSessionPlayer()
                    if (p != null) {
                        authRepository.syncServerScore(p.username, serverTotalScore)
                        _playerState.value = p.copy(totalScore = serverTotalScore)
                    }
                }
            }
            return
        }
        resultFinalized = true
        // Do NOT set player status to idle here: player is still viewing ResultBottomSheetFragment!
        // Transition to idle only happens when player explicitly leaves the result screen.

        val score = calculateScore(winner, myG, myT, oppG, oppT)
        val currentMatchId = matchId ?: java.util.UUID.randomUUID().toString().also { matchId = it }

        viewModelScope.launch {
            var player = _playerState.value
            if (player == null) {
                player = authRepository.getSessionPlayer()
                _playerState.value = player
            }
            if (player != null) {
                val recordId = "$currentMatchId-${player.id}"
                val record = GameRecord(
                    id = recordId,
                    playerId = player.id,
                    opponentId = opponent?.id ?: "",
                    opponentUsername = opponent?.username ?: (if (gameType == GameType.PRACTICE) "Luyện tập" else "Đối thủ"),
                    opponentTotalScore = opponent?.totalScore ?: 0.0,
                    result = if (winner == "me") "win" else if (winner == "draw") "draw" else "loss",
                    score = score,
                    myGuesses = if (myG > 0) myG else 6,
                    opponentGuesses = if (oppG > 0) oppG else 6,
                    myTime = myT,
                    opponentTime = oppT,
                    date = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date()),
                    mode = gameType.toGameMode().toValue(),
                    opponentSkillLevel = (opponent as? BotPlayer)?.skillLevel?.name?.lowercase()
                        ?: com.example.wordlebattle.data.repository.BotRepository.getDifficultyForBot(opponent?.username)?.name?.lowercase()
                        ?: "none",
                    syncStatus = if (gameType == GameType.PVE) "PENDING" else "SYNCED"
                )
                val authoritativeScore = if (gameType == GameType.PVP && serverTotalScore != null) {
                    serverTotalScore
                } else {
                    null
                }
                val updated = gameRepository.saveGameResult(player, record, authoritativeScore)
                _playerState.value = updated

                val pvp = updated.pvpScore
                if (gameType == GameType.PVE) {
                    val pveResult = if (winner == "me") "win" else if (winner == "draw") "draw" else "loss"
                    com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().sendPveMatchResult(
                        result = pveResult,
                        guesses = myG,
                        timeSeconds = myT,
                        opponentUsername = opponent?.username ?: "Wordle Bot",
                        matchId = currentMatchId
                    )
                } else if (gameType == GameType.PVP) {
                    com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().updateSelfScore(updated.totalScore)
                }
            }
        }

        gameResult.value = GameResultData(
            winner = winner,
            score = score,
            secretWord = secretWord
        )
    }

    private fun calculateScore(winner: String, myG: Int, myT: Double, oppG: Int, oppT: Double): Double {
        if (gameType == GameType.PRACTICE) {
            return 0.0
        }
        if (gameType == GameType.PVP || gameType == GameType.PVE) {
            return when (winner) {
                "me" -> 1.0
                "draw" -> 0.5
                else -> 0.0
            }
        }
        return 0.0
    }

    override fun onCleared() {
        super.onCleared()
        pvpTcpJob?.cancel()
        timerJob?.cancel()
        practiceTimerJob?.cancel()
        botJob?.cancel()
    }
}
