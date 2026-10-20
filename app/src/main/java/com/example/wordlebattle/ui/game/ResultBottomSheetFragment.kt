package com.example.wordlebattle.ui.game

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import com.example.wordlebattle.R
import com.example.wordlebattle.databinding.BottomSheetResultBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.util.Locale

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ResultBottomSheetFragment(
    private val resultData: GameResultData,
    private val myGuessesCount: Int,
    private val myTotalTime: Double,
    private val isPractice: Boolean,
    private val isPvp: Boolean = false,
    private val viewModel: GameViewModel? = null,
    private val onRematch: () -> Unit,
    private val onBackToMenu: () -> Unit
) : BottomSheetDialogFragment() {

    private var _binding: BottomSheetResultBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        isCancelable = false

        val green = ContextCompat.getColor(requireContext(), R.color.green_primary)
        val yellow = ContextCompat.getColor(requireContext(), R.color.yellow_primary)
        val red = ContextCompat.getColor(requireContext(), R.color.red_primary)

        when (resultData.winner) {
            "me" -> {
                binding.tvResultEmoji.text = "🏆"
                binding.tvResultTitle.text = "CHIẾN THẮNG!"
                binding.tvResultTitle.setTextColor(green)
            }
            "draw" -> {
                binding.tvResultEmoji.text = "🤝"
                binding.tvResultTitle.text = "HÒA!"
                binding.tvResultTitle.setTextColor(yellow)
            }
            else -> {
                binding.tvResultEmoji.text = "💔"
                binding.tvResultTitle.text = "THUA!"
                binding.tvResultTitle.setTextColor(red)
            }
        }

        binding.tvSecretWord.text = "Từ bí mật: ${resultData.secretWord}"
        binding.tvResScore.text = String.format(Locale.US, "+%.1f", resultData.score)
        binding.tvResGuesses.text = if (myGuessesCount > 0) "$myGuessesCount/6" else "—"
        binding.tvResTime.text = "${myTotalTime.toInt()}s"

        if (isPractice) {
            binding.btnRematch.visibility = View.GONE
        } else if (isPvp && viewModel != null) {
            binding.btnRematch.setOnClickListener {
                println("[REMATCH_TRACE] A_CLICK_REMATCH playerId=${viewModel.getPlayerId()} matchId=${viewModel.matchId} opponentId=${viewModel.opponent?.id}")
                viewModel.requestRematch()
            }
            binding.btnCancelRematch.setOnClickListener {
                println("[REMATCH_TRACE] CANCEL_REMATCH_CLICK playerId=${viewModel.getPlayerId()} matchId=${viewModel.matchId}")
                viewModel.cancelRematch()
                viewModel.leaveMatch()
                dismissAllowingStateLoss()
                onBackToMenu()
            }
            observePvpRematch()
        } else {
            binding.btnRematch.setOnClickListener {
                dismiss()
                onRematch()
            }
        }

        binding.btnBackMenu.setOnClickListener {
            if (isPvp) {
                println("[REMATCH_TRACE] B_CLICK_BACK_MENU playerId=${viewModel?.getPlayerId()} matchId=${viewModel?.matchId}")
                viewModel?.leaveMatch()
            }
            dismiss()
            onBackToMenu()
        }
    }

    private fun observePvpRematch() {
        val vm = viewModel ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.rematchWaiting.collect { waiting ->
                        if (waiting) {
                            binding.layoutRematchWaiting.visibility = View.VISIBLE
                            binding.btnRematch.visibility = View.GONE
                            binding.btnBackMenu.visibility = View.GONE
                            binding.layoutRematchDeclined.visibility = View.GONE
                        } else if (vm.rematchDeclineMsg.value.isEmpty()) {
                            binding.layoutRematchWaiting.visibility = View.GONE
                            binding.btnRematch.visibility = View.VISIBLE
                            binding.btnBackMenu.visibility = View.VISIBLE
                        }
                    }
                }
                launch {
                    vm.rematchDeclineMsg.collect { msg ->
                        if (msg.isNotEmpty()) {
                            binding.layoutRematchWaiting.visibility = View.GONE
                            binding.btnRematch.visibility = View.GONE
                            binding.btnBackMenu.visibility = View.GONE
                            binding.tvRematchDeclineMsg.text = msg
                            binding.layoutRematchDeclined.visibility = View.VISIBLE

                            // Auto-navigate back to menu after 2s exactly like Figma
                            delay(2000)
                            dismissAllowingStateLoss()
                            onBackToMenu()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
