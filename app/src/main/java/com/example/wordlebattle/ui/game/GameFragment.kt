package com.example.wordlebattle.ui.game

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.wordlebattle.R
import com.example.wordlebattle.shared.model.BotPlayer
import com.example.wordlebattle.shared.model.GameOpponent
import com.example.wordlebattle.data.model.GameType
import com.example.wordlebattle.shared.model.OnlinePlayer
import com.example.wordlebattle.shared.model.SkillLevel
import com.example.wordlebattle.databinding.FragmentGameBinding
import android.widget.LinearLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale

class GameFragment : Fragment() {

    private var _binding: FragmentGameBinding? = null
    private val binding get() = _binding!!

    private val viewModel: GameViewModel by viewModels()

    /**
     * Số lượng guess đã được render (bao gồm cả các hàng đã flip).
     * Dùng để phân biệt:
     *   - Lần đầu collector nhận snapshot hiện tại (restore sau recreate) → không flip
     *   - Guess mới xuất hiện (size tăng thêm 1) → flip
     * Khởi tạo bằng -1 để lần nhận đầu tiên luôn là snapshot, không bao giờ flip.
     */
    private var lastRenderedGuessCount = -1

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGameBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val gameTypeStr = arguments?.getString("gameType") ?: "practice"
        val gameType = GameType.fromString(gameTypeStr)

        val oppId = arguments?.getString("opponentId")
        val oppName = arguments?.getString("opponentUsername")
        val oppScore = arguments?.getDouble("opponentScore") ?: 0.0
        val oppSkillStr = arguments?.getString("opponentSkill") ?: "medium"

        val opponent: GameOpponent? = if (oppId != null && oppName != null) {
            if (gameType == GameType.PVP) {
                OnlinePlayer(
                    id = oppId,
                    username = oppName,
                    totalScore = oppScore,
                    status = "idle"
                )
            } else {
                BotPlayer(
                    id = oppId,
                    username = oppName,
                    skillLevel = SkillLevel.fromString(oppSkillStr)
                )
            }
        } else null

        val matchId = arguments?.getString("matchId")
        val guessTimeoutSec = arguments?.getInt("guessTimeoutSeconds", 30) ?: 30

        setupUI(gameType, opponent)
        setupListeners()
        observeViewModel()

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val sheet = currentResultSheet
                if (sheet != null && sheet.isAdded && sheet.isVisible) {
                    sheet.dismissAllowingStateLoss()
                    currentResultSheet = null
                    if (viewModel.gameType == GameType.PVP) {
                        viewModel.leaveMatch()
                    }
                    findNavController().navigateUp()
                    return
                }
                val exitSheet = ExitBottomSheetFragment(
                    onContinue = {},
                    onForfeit = {
                        viewModel.handleForfeit()
                        findNavController().navigateUp()
                    }
                )
                exitSheet.show(parentFragmentManager, "ExitSheet")
            }
        })

        if (gameType == GameType.PVP && matchId != null) {
            viewModel.initPvpGame(matchId, opponent, guessTimeoutSec)
        } else {
            viewModel.initGame(gameType, opponent)
        }
    }

    private fun setupUI(type: GameType, opp: GameOpponent?) {
        val myName = viewModel.playerState.value?.username ?: "Bạn"

        when (type) {
            GameType.PRACTICE -> {
                binding.headerAvatarBox.visibility = View.GONE
                binding.tvGameMode.text = "LUYỆN TẬP"
                binding.tvGameMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.indigo_primary))
                binding.tvOpponentName.text = viewModel.playerState.value?.username ?: "Chơi đơn"
                binding.layoutOppContainer.visibility = View.GONE
                binding.dividerBoards.visibility = View.GONE
                binding.tvPlayerLabel.visibility = View.GONE
                binding.tvPlayerDoneStatus.visibility = View.GONE
                binding.layoutWaitingOpponent.visibility = View.GONE

                val playerLp = binding.layoutPlayerContainer.layoutParams as LinearLayout.LayoutParams
                playerLp.weight = 1f
                binding.layoutPlayerContainer.layoutParams = playerLp

                binding.boardPlayer.setCompactMode(compact = false, hide = false, practice = true)
            }
            GameType.PVE -> {
                binding.headerAvatarBox.visibility = View.VISIBLE
                val initial = (opp?.username?.firstOrNull() ?: 'B').uppercase().toString()
                binding.tvHeaderAvatarLetter.text = initial
                binding.tvGameMode.text = "PvE"
                binding.tvGameMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.yellow_primary))
                binding.tvOpponentName.text = "vs ${opp?.username ?: "Bot"}"
                binding.layoutOppContainer.visibility = View.VISIBLE
                binding.dividerBoards.visibility = View.VISIBLE

                val oppLp = binding.layoutOppContainer.layoutParams as LinearLayout.LayoutParams
                oppLp.weight = 3f
                binding.layoutOppContainer.layoutParams = oppLp

                val playerLp = binding.layoutPlayerContainer.layoutParams as LinearLayout.LayoutParams
                playerLp.weight = 5f
                binding.layoutPlayerContainer.layoutParams = playerLp

                binding.tvPlayerLabel.visibility = View.VISIBLE
                binding.tvPlayerLabel.text = "Bạn — $myName"
                binding.tvOppNameLabel.text = opp?.username ?: "Bot"
                binding.tvOppStatusBadge.visibility = View.GONE

                binding.boardOpponent.setCompactMode(compact = true, hide = true, practice = false)
                binding.boardPlayer.setCompactMode(compact = false, hide = false, practice = false)
            }
            GameType.PVP -> {
                binding.headerAvatarBox.visibility = View.VISIBLE
                val initial = (opp?.username?.firstOrNull() ?: 'Đ').uppercase().toString()
                binding.tvHeaderAvatarLetter.text = initial
                binding.tvGameMode.text = "PvP"
                binding.tvGameMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.green_primary))
                binding.tvOpponentName.text = "vs ${opp?.username ?: "Đối thủ"}"
                binding.layoutOppContainer.visibility = View.VISIBLE
                binding.dividerBoards.visibility = View.VISIBLE

                val oppLp = binding.layoutOppContainer.layoutParams as LinearLayout.LayoutParams
                oppLp.weight = 3f
                binding.layoutOppContainer.layoutParams = oppLp

                val playerLp = binding.layoutPlayerContainer.layoutParams as LinearLayout.LayoutParams
                playerLp.weight = 5f
                binding.layoutPlayerContainer.layoutParams = playerLp

                binding.tvPlayerLabel.visibility = View.VISIBLE
                binding.tvPlayerLabel.text = "Bạn — $myName"
                binding.tvOppNameLabel.text = opp?.username ?: "Đối thủ"
                binding.tvOppStatusBadge.visibility = View.GONE

                binding.boardOpponent.setCompactMode(compact = true, hide = true, practice = false)
                binding.boardPlayer.setCompactMode(compact = false, hide = false, practice = false)
            }
        }
    }

    private fun setupListeners() {
        binding.btnExit.setOnClickListener {
            val sheet = ExitBottomSheetFragment(
                onContinue = {},
                onForfeit = {
                    viewModel.handleForfeit()
                    findNavController().navigateUp()
                }
            )
            sheet.show(parentFragmentManager, "ExitSheet")
        }

        binding.keyboardView.onKeyClickListener = { key ->
            viewModel.handleKey(key)
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                // ── myGuesses: nguồn chính điều khiển flip vs snapshot restore ──
                launch {
                    viewModel.myGuesses.collect { guesses ->
                        val newCount = guesses.size

                        when {
                            // ① Lần nhận đầu tiên (lastRenderedGuessCount == -1):
                            //    Đây là snapshot hiện tại (có thể sau recreate).
                            //    Render ngay, KHÔNG flip — tránh replay animation các guess cũ.
                            lastRenderedGuessCount == -1 -> {
                                lastRenderedGuessCount = newCount
                                binding.boardPlayer.updateBoard(
                                    guesses,
                                    viewModel.currentInput.value,
                                    newCount
                                )
                            }

                            // ② Guess mới được thêm (tăng đúng 1):
                            //    Chạy flip reveal cho hàng vừa submit.
                            newCount == lastRenderedGuessCount + 1 -> {
                                val rowIndex = lastRenderedGuessCount
                                val newGuess = guesses[rowIndex]

                                // Cập nhật counter trước khi flip để collector currentInput
                                // biết row nào đang được reveal (boardPlayer.revealingRows)
                                lastRenderedGuessCount = newCount

                                binding.boardPlayer.revealRow(
                                    rowIndex = rowIndex,
                                    guess    = newGuess
                                ) {
                                    // onDone: chạy trên Main thread sau khi cả 5 tile xong.
                                    // Đồng bộ board về trạng thái cuối (empty input, row tiếp theo).
                                    val binding = _binding ?: return@revealRow
                                    binding.boardPlayer.updateBoard(
                                        guesses,
                                        viewModel.currentInput.value,
                                        newCount
                                    )
                                }
                            }

                            // ③ Trường hợp hiếm: delta > 1 (ví dụ rematch reset về 0 rồi
                            //    tăng nhanh). Render trực tiếp không flip.
                            else -> {
                                lastRenderedGuessCount = newCount
                                binding.boardPlayer.updateBoard(
                                    guesses,
                                    viewModel.currentInput.value,
                                    newCount
                                )
                            }
                        }
                    }
                }

                // ── currentInput: cập nhật hàng đang nhập ──
                // BoardView.updateBoard() tự bỏ qua các row đang flip (revealingRows),
                // nên collector này không cần logic đặc biệt.
                launch {
                    viewModel.currentInput.collect { input ->
                        binding.boardPlayer.updateBoard(
                            viewModel.myGuesses.value,
                            input,
                            viewModel.myGuesses.value.size
                        )
                    }
                }

                // ── playerState: cập nhật tên hiển thị ──
                launch {
                    viewModel.playerState.collect { p ->
                        if (p != null) {
                            if (viewModel.gameType == GameType.PRACTICE) {
                                binding.tvOpponentName.text = p.username
                            } else {
                                binding.tvPlayerLabel.text = "Bạn — ${p.username}"
                            }
                        }
                    }
                }

                // ── oppGuesses: board đối thủ (không flip, chỉ update trực tiếp) ──
                launch {
                    viewModel.oppGuesses.collect { guesses ->
                        binding.boardOpponent.updateBoard(guesses, "", guesses.size)
                    }
                }

                // ── oppStatusBadge: cập nhật badge trạng thái đối thủ ──
                launch {
                    combine(
                        viewModel.oppGuesses,
                        viewModel.oppDone,
                        viewModel.oppGuessCountState
                    ) { guesses, done, count ->
                        Triple(guesses, done, count)
                    }.collect { (guesses, done, count) ->
                        if (viewModel.gameType == GameType.PRACTICE) {
                            binding.tvOppStatusBadge.visibility = View.GONE
                            return@collect
                        }
                        if (done) {
                            binding.tvOppStatusBadge.visibility = View.VISIBLE
                            if (count > 0) {
                                binding.tvOppStatusBadge.text = "✓ $count"
                                binding.tvOppStatusBadge.setTextColor(
                                    ContextCompat.getColor(requireContext(), R.color.green_primary)
                                )
                            } else {
                                binding.tvOppStatusBadge.text = "✗"
                                binding.tvOppStatusBadge.setTextColor(
                                    ContextCompat.getColor(requireContext(), R.color.red_primary)
                                )
                            }
                        } else if (guesses.isNotEmpty()) {
                            binding.tvOppStatusBadge.visibility = View.VISIBLE
                            binding.tvOppStatusBadge.text = "đang đoán..."
                            binding.tvOppStatusBadge.setTextColor(
                                ContextCompat.getColor(requireContext(), R.color.yellow_primary)
                            )
                        } else {
                            binding.tvOppStatusBadge.visibility = View.GONE
                        }
                    }
                }

                // ── playerDoneStatus: tóm tắt kết quả của người chơi ──
                launch {
                    combine(
                        viewModel.myDone,
                        viewModel.myGuessCountState,
                        viewModel.myTotalTimeState
                    ) { done, count, time ->
                        Triple(done, count, time)
                    }.collect { (done, count, time) ->
                        if (done) {
                            binding.tvPlayerDoneStatus.visibility = View.VISIBLE
                            if (count > 0) {
                                binding.tvPlayerDoneStatus.text = "✓ $count lượt · ${String.format(Locale.US, "%.1f", time)}s"
                                binding.tvPlayerDoneStatus.setTextColor(
                                    ContextCompat.getColor(requireContext(), R.color.green_primary)
                                )
                            } else {
                                binding.tvPlayerDoneStatus.text = "✗ · ${String.format(Locale.US, "%.1f", time)}s"
                                binding.tvPlayerDoneStatus.setTextColor(
                                    ContextCompat.getColor(requireContext(), R.color.red_primary)
                                )
                            }
                        } else {
                            binding.tvPlayerDoneStatus.visibility = View.GONE
                        }
                    }
                }

                // ── PvE waiting for bot indicator ──
                launch {
                    combine(
                        viewModel.myDone,
                        viewModel.oppDone,
                        viewModel.gameResult
                    ) { myD, oppD, res ->
                        Triple(myD, oppD, res)
                    }.collect { (myD, oppD, res) ->
                        val showWaiting = (viewModel.gameType == GameType.PVE && myD && !oppD && res == null)
                        binding.layoutWaitingOpponent.visibility = if (showWaiting) View.VISIBLE else View.GONE
                    }
                }

                // ── letterStatus: màu phím keyboard ──
                launch {
                    viewModel.letterStatus.collect { statuses ->
                        binding.keyboardView.updateLetterStatuses(statuses)
                    }
                }

                // ── turnTimer: đồng hồ đếm ngược (PvE/PvP) ──
                launch {
                    viewModel.turnTimer.collect { time ->
                        if (viewModel.gameType != GameType.PRACTICE) {
                            binding.tvTimer.text = "${time}s"
                            val colorRes = when {
                                time <= 10 -> R.color.red_primary
                                time <= 20 -> R.color.yellow_primary
                                else       -> R.color.green_primary
                            }
                            binding.tvTimer.setTextColor(
                                ContextCompat.getColor(requireContext(), colorRes)
                            )
                        }
                    }
                }

                // ── elapsed: đồng hồ đếm lên (Practice) ──
                launch {
                    viewModel.elapsed.collect { sec ->
                        if (viewModel.gameType == GameType.PRACTICE) {
                            val m = sec / 60
                            val s = sec % 60
                            binding.tvTimer.text = String.format(Locale.US, "%02d:%02d", m, s)
                            binding.tvTimer.setTextColor(
                                ContextCompat.getColor(requireContext(), R.color.indigo_primary)
                            )
                        }
                    }
                }

                // ── errorMsg: toast + shake khi từ không hợp lệ ──
                launch {
                    viewModel.errorMsg.collect { msg ->
                        if (msg.isNotEmpty()) {
                            binding.tvToastMsg.text = msg
                            binding.tvToastMsg.visibility = View.VISIBLE
                            binding.boardPlayer.shakeCurrentRow(viewModel.myGuesses.value.size)
                        } else {
                            binding.tvToastMsg.visibility = View.GONE
                        }
                    }
                }

                // ── gameResult: kết thúc game ──
                launch {
                    viewModel.gameResult.collect { result ->
                        if (result != null) {
                            binding.keyboardView.setDisabled(true)
                            showResultSheet(result)
                        }
                    }
                }

                // ── incomingRematch: đối thủ yêu cầu tái đấu ──
                launch {
                    viewModel.incomingRematch.collect { rematch ->
                        rematchDialog?.dismiss()
                        rematchDialog = MaterialAlertDialogBuilder(requireContext())
                            .setTitle("⚔️ TÁI ĐẤU?")
                            .setMessage("${rematch.fromUsername} muốn tiếp tục đấu với bạn.")
                            .setPositiveButton("TÁI ĐẤU") { _, _ ->
                                viewModel.respondRematch(true)
                            }
                            .setNegativeButton("THOÁT") { _, _ ->
                                viewModel.respondRematch(false)
                                viewModel.leaveMatch()
                                currentResultSheet?.dismissAllowingStateLoss()
                                findNavController().navigateUp()
                            }
                            .setCancelable(false)
                            .show()
                    }
                }

                // ── rematchResultEvent: đối thủ hủy hoặc từ chối rematch ──
                launch {
                    viewModel.rematchResultEvent.collect { res ->
                        if (!res.accepted) {
                            rematchDialog?.dismiss()
                            rematchDialog = null
                            if (res.reason == "cancelled") {
                                android.widget.Toast.makeText(requireContext(), "Đối thủ đã hủy yêu cầu tái đấu.", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                // ── rematchNewGameStart: cả 2 đã đồng ý, server gửi GAME_START mới ──
                launch {
                    viewModel.rematchNewGameStart.collect { gameStart ->
                        rematchDialog?.dismiss()
                        rematchDialog = null
                        currentResultSheet?.dismissAllowingStateLoss()
                        currentResultSheet = null

                        lastRenderedGuessCount = -1
                        viewModel.initPvpGame(gameStart.matchId, viewModel.opponent, gameStart.guessTimeoutSeconds)
                        setupUI(GameType.PVP, viewModel.opponent)
                        binding.boardPlayer.updateBoard(emptyList(), "", 0)
                        binding.boardOpponent.updateBoard(emptyList(), "", 0)
                        binding.keyboardView.updateLetterStatuses(emptyMap())
                        binding.keyboardView.setDisabled(false)
                    }
                }
            }
        }
    }

    private var currentResultSheet: ResultBottomSheetFragment? = null
    private var rematchDialog: androidx.appcompat.app.AlertDialog? = null

    private fun showResultSheet(result: GameResultData) {
        currentResultSheet?.dismissAllowingStateLoss()
        val sheet = ResultBottomSheetFragment(
            resultData = result,
            myGuessesCount = viewModel.myGuesses.value.size,
            myTotalTime = viewModel.elapsed.value.toDouble(),
            isPractice = viewModel.gameType == GameType.PRACTICE,
            isPvp = viewModel.gameType == GameType.PVP,
            viewModel = viewModel,
            onRematch = {
                // Reset counter flip về -1 để lần nhận snapshot mới không flip
                lastRenderedGuessCount = -1
                // Re-initialize game with new secret word
                viewModel.initGame(viewModel.gameType, viewModel.opponent)
                setupUI(viewModel.gameType, viewModel.opponent)
                binding.keyboardView.setDisabled(false)
            },
            onBackToMenu = {
                findNavController().navigateUp()
            }
        )
        currentResultSheet = sheet
        sheet.show(parentFragmentManager, "ResultSheet")
    }

    /**
     * Bridge được gọi bởi MainActivity khi nhận KeyEvent từ bàn phím vật lý.
     * Chỉ chuyển tiếp vào logic hiện tại của ViewModel, không thêm bất kỳ xử lý nào khác.
     */
    fun onPhysicalKey(key: String) {
        viewModel.handleKey(key)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (viewModel.gameType == GameType.PVP) {
            viewModel.leaveMatch()
        }
        currentResultSheet?.dismissAllowingStateLoss()
        currentResultSheet = null
        rematchDialog?.dismiss()
        rematchDialog = null
        _binding = null
    }
}
