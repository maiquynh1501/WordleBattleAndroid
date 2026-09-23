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
import com.example.wordlebattle.data.model.BotPlayer
import com.example.wordlebattle.data.model.GameType
import com.example.wordlebattle.data.model.SkillLevel
import com.example.wordlebattle.databinding.FragmentGameBinding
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

        val opponent = if (oppId != null && oppName != null) {
            BotPlayer(
                id = oppId,
                username = oppName,
                totalScore = oppScore,
                status = "idle",
                skillLevel = SkillLevel.fromString(oppSkillStr),
                avgOpponentScore = 0.0,
                avgGuessesWin = 0.0,
                avgTimeWin = 0.0,
                gamesPlayed = 0
            )
        } else null

        setupUI(gameType, opponent)
        setupListeners()
        observeViewModel()

        viewModel.initGame(gameType, opponent)
    }

    private fun setupUI(type: GameType, opp: BotPlayer?) {
        when (type) {
            GameType.PRACTICE -> {
                binding.tvGameMode.text = "LUYỆN TẬP"
                binding.tvGameMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.indigo_primary))
                binding.tvOpponentName.text = "Chơi đơn"
                binding.layoutOppContainer.visibility = View.GONE
                binding.tvPlayerStatus.visibility = View.GONE
                binding.boardPlayer.setCompactMode(compact = false, hide = false)
            }
            GameType.PVE -> {
                binding.tvGameMode.text = "PvE"
                binding.tvGameMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.yellow_primary))
                binding.tvOpponentName.text = "vs ${opp?.username ?: "Bot"}"
                binding.layoutOppContainer.visibility = View.VISIBLE
                binding.tvPlayerStatus.visibility = View.VISIBLE
                binding.tvOppStatus.text = opp?.username ?: "Bot"
                binding.boardOpponent.setCompactMode(compact = true, hide = true)
                binding.boardPlayer.setCompactMode(compact = true, hide = false)
            }
            GameType.PVP -> {
                binding.tvGameMode.text = "PvP"
                binding.tvGameMode.setTextColor(ContextCompat.getColor(requireContext(), R.color.green_primary))
                binding.tvOpponentName.text = "vs ${opp?.username ?: "Đối thủ"}"
                binding.layoutOppContainer.visibility = View.VISIBLE
                binding.tvPlayerStatus.visibility = View.VISIBLE
                binding.tvOppStatus.text = opp?.username ?: "Đối thủ"
                binding.boardOpponent.setCompactMode(compact = true, hide = true)
                binding.boardPlayer.setCompactMode(compact = true, hide = false)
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

                // ── oppGuesses: board đối thủ (không flip, chỉ update trực tiếp) ──
                launch {
                    viewModel.oppGuesses.collect { guesses ->
                        binding.boardOpponent.updateBoard(guesses, "", guesses.size)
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
            }
        }
    }

    private fun showResultSheet(result: GameResultData) {
        val sheet = ResultBottomSheetFragment(
            resultData = result,
            myGuessesCount = viewModel.myGuesses.value.size,
            myTotalTime = viewModel.elapsed.value.toDouble(),
            isPractice = viewModel.gameType == GameType.PRACTICE,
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
        _binding = null
    }
}
