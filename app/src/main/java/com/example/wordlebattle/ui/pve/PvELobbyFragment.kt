package com.example.wordlebattle.ui.pve

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.wordlebattle.R
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.data.model.SkillLevel
import com.example.wordlebattle.databinding.FragmentPveLobbyBinding
import kotlinx.coroutines.launch
import java.util.Locale

class PvELobbyFragment : Fragment() {

    private var _binding: FragmentPveLobbyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PvELobbyViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPveLobbyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupListeners()
        observeViewModel()
        viewModel.loadPlayer()
        com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().fetchHistory()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadPlayer()
        com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().fetchHistory()
        com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().setPlayerStatus("idle")
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnDiffEasy.setOnClickListener { viewModel.setDifficulty(SkillLevel.EASY) }
        binding.btnDiffMedium.setOnClickListener { viewModel.setDifficulty(SkillLevel.MEDIUM) }
        binding.btnDiffHard.setOnClickListener { viewModel.setDifficulty(SkillLevel.HARD) }

        binding.btnPlay.setOnClickListener {
            val bot = viewModel.getRandomBotForSelectedDifficulty()
            if (bot != null) {
                com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().setPlayerStatus("busy")
                val args = bundleOf(
                    "gameType" to "pve",
                    "opponentId" to bot.id,
                    "opponentUsername" to bot.username,
                    "opponentScore" to bot.totalScore,
                    "opponentSkill" to bot.skillLevel.name
                )
                findNavController().navigate(R.id.action_pvELobbyFragment_to_gameFragment, args)
            }
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.difficulty.collect { diff ->
                        updateDifficultyUI(diff)
                    }
                }
                launch {
                    viewModel.pveHistory.collect { pveHistory ->
                        val wins = pveHistory.filter { it.result == "win" }
                        val bestTime = if (wins.isNotEmpty()) wins.minOf { it.myTime } else null

                        binding.tvStatGames.text = pveHistory.size.toString()
                        binding.tvStatWins.text = wins.size.toString()
                        binding.tvStatBestTime.text = if (bestTime != null) formatTime(bestTime) else "—"

                        binding.tvHistoryHeader.text = if (pveHistory.isNotEmpty()) {
                            "LỊCH SỬ PvE (${pveHistory.size} ván)"
                        } else {
                            "CHƯA CÓ LỊCH SỬ PvE"
                        }

                        renderHistoryList(pveHistory)
                    }
                }
            }
        }
    }

    private fun updateDifficultyUI(diff: SkillLevel) {
        when (diff) {
            SkillLevel.EASY -> {
                binding.btnDiffEasy.setBackgroundResource(R.drawable.bg_diff_easy_active)
                binding.btnDiffMedium.setBackgroundResource(R.drawable.bg_diff_med_inactive)
                binding.btnDiffHard.setBackgroundResource(R.drawable.bg_diff_hard_inactive)
                binding.tvDiffDesc.text = "Bot đoán chậm và ngẫu nhiên"
            }
            SkillLevel.MEDIUM -> {
                binding.btnDiffEasy.setBackgroundResource(R.drawable.bg_diff_easy_inactive)
                binding.btnDiffMedium.setBackgroundResource(R.drawable.bg_diff_med_active)
                binding.btnDiffHard.setBackgroundResource(R.drawable.bg_diff_hard_inactive)
                binding.tvDiffDesc.text = "Bot dùng chiến lược loại từ cơ bản"
            }
            SkillLevel.HARD -> {
                binding.btnDiffEasy.setBackgroundResource(R.drawable.bg_diff_easy_inactive)
                binding.btnDiffMedium.setBackgroundResource(R.drawable.bg_diff_med_inactive)
                binding.btnDiffHard.setBackgroundResource(R.drawable.bg_diff_hard_active)
                binding.tvDiffDesc.text = "Bot rất nhanh và chính xác"
            }
        }

        val hasBot = viewModel.getRandomBotForSelectedDifficulty() != null
        binding.btnPlay.isEnabled = hasBot
        binding.btnPlay.alpha = if (hasBot) 1.0f else 0.5f
    }

    private fun renderHistoryList(history: List<GameRecord>) {
        binding.layoutHistoryList.removeAllViews()
        if (history.isEmpty()) {
            val emptyView = TextView(requireContext()).apply {
                text = "Hãy thử đấu với Bot!"
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_slate_600))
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
            val badgeColor = if (rec.result == "win") ContextCompat.getColor(requireContext(), R.color.green_primary)
            else if (rec.result == "draw") ContextCompat.getColor(requireContext(), R.color.yellow_primary)
            else ContextCompat.getColor(requireContext(), R.color.red_primary)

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

            val botLabel = formatBotOpponentLabel(rec.opponentSkillLevel, rec.opponentUsername)
            val detailText = TextView(requireContext()).apply {
                text = "$botLabel${if (rec.myGuesses > 0) " · ${rec.myGuesses} lượt" else ""}"
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_slate_400))
                textSize = 12f
                typeface = android.graphics.Typeface.MONOSPACE
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f).apply {
                    setMargins(12, 0, 0, 0)
                }
            }

            val timeText = TextView(requireContext()).apply {
                text = formatTime(rec.myTime)
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_slate_400))
                textSize = 12f
                typeface = android.graphics.Typeface.MONOSPACE
            }

            val scoreText = TextView(requireContext()).apply {
                text = String.format(Locale.US, "+%.1fđ", rec.score)
                setTextColor(ContextCompat.getColor(requireContext(), R.color.yellow_primary))
                textSize = 12f
                typeface = android.graphics.Typeface.MONOSPACE
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(12, 0, 0, 0)
                }
            }

            card.addView(badge)
            card.addView(detailText)
            card.addView(timeText)
            card.addView(scoreText)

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

    companion object {
        fun formatBotOpponentLabel(skillLevel: String?, opponentUsername: String? = null): String {
            val normalizedSkill = skillLevel?.trim()?.takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }
            val effectiveSkillLevel = normalizedSkill ?: run {
                val botSkill = com.example.wordlebattle.data.repository.BotRepository.getDifficultyForBot(opponentUsername)?.name?.lowercase()
                if (botSkill != null) {
                    botSkill
                } else {
                    val uname = opponentUsername?.lowercase()?.trim() ?: ""
                    when {
                        uname.contains("khó") || uname.contains("hard") -> "hard"
                        uname.contains("trung bình") || uname.contains("medium") -> "medium"
                        uname.contains("dễ") || uname.contains("easy") -> "easy"
                        else -> null
                    }
                }
            }
            val botSkillLabel = when (effectiveSkillLevel?.lowercase()?.trim()) {
                "easy" -> "Dễ"
                "medium" -> "Trung bình"
                "hard" -> "Khó"
                else -> ""
            }
            return if (botSkillLabel.isNotEmpty()) "Bot - $botSkillLabel" else "Bot"
        }
    }
}
