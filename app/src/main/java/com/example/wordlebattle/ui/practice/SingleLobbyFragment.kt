package com.example.wordlebattle.ui.practice

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.wordlebattle.R
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.databinding.FragmentSingleLobbyBinding
import kotlinx.coroutines.launch
import java.util.Locale

class SingleLobbyFragment : Fragment() {

    private var _binding: FragmentSingleLobbyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SingleLobbyViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSingleLobbyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnPlay.setOnClickListener {
            com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().setPlayerStatus("busy")
            val args = bundleOf(
                "gameType" to "practice",
                "opponentId" to null
            )
            findNavController().navigate(R.id.action_singleLobbyFragment_to_gameFragment, args)
        }

        observeViewModel()
        viewModel.loadPlayer()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadPlayer()
        com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().setPlayerStatus("idle")
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.playerState.collect { player ->
                    if (player != null) {
                        val history = player.gameHistory.filter { it.mode == "practice" || it.mode == "singleplayer" }
                        val wins = history.filter { it.result == "win" }
                        val bestTime = if (wins.isNotEmpty()) wins.minOf { it.myTime } else null

                        binding.tvStatGames.text = history.size.toString()
                        binding.tvStatWins.text = wins.size.toString()
                        binding.tvStatBestTime.text = if (bestTime != null) formatTime(bestTime) else "—"

                        val avgGuesses = if (wins.isNotEmpty()) {
                            val validWins = wins.filter { it.myGuesses > 0 }
                            if (validWins.isNotEmpty()) {
                                String.format(Locale.US, "%.1f", validWins.sumOf { it.myGuesses }.toDouble() / wins.size)
                            } else null
                        } else null

                        if (avgGuesses != null) {
                            binding.cardAvgGuesses.visibility = View.VISIBLE
                            binding.tvAvgGuessesVal.text = avgGuesses
                        } else {
                            binding.cardAvgGuesses.visibility = View.GONE
                        }

                        binding.tvHistoryHeader.text = if (history.isNotEmpty()) {
                            "LỊCH SỬ GẦN ĐÂY (${history.size} ván)"
                        } else {
                            "CHƯA CÓ LỊCH SỬ"
                        }

                        renderHistoryList(history)
                    }
                }
            }
        }
    }

    private fun renderHistoryList(history: List<GameRecord>) {
        binding.layoutHistoryList.removeAllViews()
        if (history.isEmpty()) {
            val emptyView = TextView(requireContext()).apply {
                text = "Chưa có ván nào. Bắt đầu chơi!"
                setTextColor(requireContext().getColor(R.color.text_slate_600))
                textSize = 14f
                typeface = android.graphics.Typeface.MONOSPACE
                setPadding(0, 32, 0, 32)
                gravity = android.view.Gravity.CENTER
            }
            binding.layoutHistoryList.addView(emptyView)
            return
        }

        for (rec in history) {
            val card = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(32, 24, 32, 24)
                setBackgroundResource(R.drawable.bg_input_field)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, 16)
                }
            }

            val isWin = rec.result == "win"
            val badge = TextView(requireContext()).apply {
                text = if (isWin) "THẮNG" else "THUA"
                setTextColor(if (isWin) requireContext().getColor(R.color.indigo_primary) else requireContext().getColor(R.color.red_primary))
                setBackgroundResource(if (isWin) R.drawable.bg_badge_practice else R.drawable.bg_error_box)
                textSize = 10f
                typeface = android.graphics.Typeface.MONOSPACE
                setPadding(12, 4, 12, 4)
            }

            val guessesText = TextView(requireContext()).apply {
                text = if (rec.myGuesses > 0) " · ${rec.myGuesses} lượt" else ""
                setTextColor(requireContext().getColor(R.color.text_slate_400))
                textSize = 12f
                typeface = android.graphics.Typeface.MONOSPACE
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f).apply {
                    setMargins(12, 0, 0, 0)
                }
            }

            val timeText = TextView(requireContext()).apply {
                text = formatTime(rec.myTime)
                setTextColor(requireContext().getColor(R.color.yellow_primary))
                textSize = 12f
                typeface = android.graphics.Typeface.MONOSPACE
            }

            card.addView(badge)
            card.addView(guessesText)
            card.addView(timeText)

            binding.layoutHistoryList.addView(card)
        }
    }

    private fun formatTime(seconds: Double): String {
        val s = seconds.toInt()
        val m = s / 60
        val sec = s % 60
        return String.format(Locale.US, "%d:%02d", m, sec)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
