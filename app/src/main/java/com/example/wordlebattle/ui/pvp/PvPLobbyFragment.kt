package com.example.wordlebattle.ui.pvp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.wordlebattle.R
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.databinding.FragmentPvpLobbyBinding
import kotlinx.coroutines.launch
import java.util.Locale

class PvPLobbyFragment : Fragment() {

    private var _binding: FragmentPvpLobbyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PvPLobbyViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPvpLobbyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupListeners()
        observeViewModel()
        viewModel.loadData()
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
        binding.btnLeaderboard.setOnClickListener {
            findNavController().navigate(R.id.action_pvPLobbyFragment_to_leaderboardFragment)
        }
        binding.btnLogout.setOnClickListener {
            viewModel.logout()
            findNavController().navigate(R.id.action_pvPLobbyFragment_to_loginFragment)
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.playerState.collect { player ->
                        if (player != null) {
                            val pvpHistory = player.gameHistory.filter { it.mode == "pvp" || it.mode == "multiplayer" }
                            val wins = pvpHistory.filter { it.result == "win" }
                            val pvpScore = pvpHistory.sumOf { it.score }

                            binding.tvStatGames.text = pvpHistory.size.toString()
                            binding.tvStatWins.text = wins.size.toString()
                            binding.tvStatScore.text = String.format(Locale.US, "%.1f", pvpScore)

                            binding.tvHistoryHeader.text = if (pvpHistory.isNotEmpty()) {
                                "LỊCH SỬ ĐỐI KHÁNG (${pvpHistory.size} ván)"
                            } else {
                                "CHƯA CÓ LỊCH SỬ ĐỐI KHÁNG"
                            }

                            renderHistoryList(pvpHistory.reversed())
                        }
                    }
                }
                launch {
                    viewModel.onlinePlayers.collect { onlineList ->
                        binding.tvOnlineCount.text = "${onlineList.size} người trực tuyến"
                        renderOnlineList(onlineList)
                    }
                }
            }
        }
    }

    private fun renderOnlineList(list: List<com.example.wordlebattle.data.model.BotPlayer>) {
        binding.layoutOnlineList.removeAllViews()
        if (list.isEmpty()) {
            val emptyView = TextView(requireContext()).apply {
                text = "Chưa có người chơi online (Chờ Server kết nối)"
                setTextColor(requireContext().getColor(R.color.text_slate_600))
                textSize = 13f
                typeface = android.graphics.Typeface.MONOSPACE
                setPadding(0, 24, 0, 24)
                gravity = android.view.Gravity.CENTER
            }
            binding.layoutOnlineList.addView(emptyView)
            return
        }
    }

    private fun renderHistoryList(history: List<GameRecord>) {
        binding.layoutHistoryList.removeAllViews()
        if (history.isEmpty()) {
            val emptyView = TextView(requireContext()).apply {
                text = "Hãy thách đấu ai đó!"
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

            val badgeText = if (rec.result == "win") "THẮNG" else if (rec.result == "draw") "HÒA" else "THUA"
            val badgeColor = if (rec.result == "win") requireContext().getColor(R.color.green_primary)
            else if (rec.result == "draw") requireContext().getColor(R.color.yellow_primary)
            else requireContext().getColor(R.color.red_primary)

            val badge = TextView(requireContext()).apply {
                text = badgeText
                setTextColor(badgeColor)
                setBackgroundResource(
                    if (rec.result == "win") R.drawable.bg_badge_pvp
                    else if (rec.result == "draw") R.drawable.bg_badge_pve
                    else R.drawable.bg_error_box
                )
                textSize = 10f
                typeface = android.graphics.Typeface.MONOSPACE
                setPadding(12, 4, 12, 4)
            }

            val detailText = TextView(requireContext()).apply {
                text = " vs ${rec.opponentUsername}"
                setTextColor(requireContext().getColor(R.color.text_slate_400))
                textSize = 12f
                typeface = android.graphics.Typeface.MONOSPACE
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f).apply {
                    setMargins(12, 0, 0, 0)
                }
            }

            val scoreText = TextView(requireContext()).apply {
                text = String.format(Locale.US, "+%.1fđ", rec.score)
                setTextColor(requireContext().getColor(R.color.yellow_primary))
                textSize = 12f
                typeface = android.graphics.Typeface.MONOSPACE
            }

            card.addView(badge)
            card.addView(detailText)
            card.addView(scoreText)

            binding.layoutHistoryList.addView(card)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
