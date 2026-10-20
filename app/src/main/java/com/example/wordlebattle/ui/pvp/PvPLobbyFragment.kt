package com.example.wordlebattle.ui.pvp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.wordlebattle.R
import com.example.wordlebattle.data.model.GameRecord
import com.example.wordlebattle.data.model.OnlinePlayer
import com.example.wordlebattle.data.network.ConnectionStatus
import com.example.wordlebattle.databinding.FragmentPvpLobbyBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale

class PvPLobbyFragment : Fragment() {

    private var _binding: FragmentPvpLobbyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PvPLobbyViewModel by viewModels()
    private var toastJob: Job? = null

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

    override fun onResume() {
        super.onResume()
        viewModel.resetStatus()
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
        binding.btnCancelInvite.setOnClickListener {
            viewModel.cancelInvite()
            showCustomToast("Đã hủy lời mời.")
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.pvpHistory.collect { pvpHistory ->
                        val wins = pvpHistory.filter { it.result == "win" }
                        val serverPvp = viewModel.pvpRepository.selfPvpScore.value
                        val player = viewModel.playerState.value
                        val pvpScore = serverPvp ?: if (player?.isScoreSynced == true) player.pvpScore else null

                        binding.tvStatGames.text = pvpHistory.size.toString()
                        binding.tvStatWins.text = wins.size.toString()
                        binding.tvStatScore.text = if (pvpScore != null) String.format(Locale.US, "%.1f", pvpScore) else "--"

                        binding.tvHistoryHeader.text = if (pvpHistory.isNotEmpty()) {
                            "LỊCH SỬ ĐỐI KHÁNG (${pvpHistory.size} ván)"
                        } else {
                            "CHƯA CÓ LỊCH SỬ ĐỐI KHÁNG"
                        }

                        renderHistoryList(pvpHistory)
                    }
                }
                launch {
                    viewModel.pvpRepository.selfPvpScore.collect { serverPvp ->
                        if (serverPvp != null) {
                            binding.tvStatScore.text = String.format(Locale.US, "%.1f", serverPvp)
                        } else {
                            val player = viewModel.playerState.value
                            binding.tvStatScore.text = if (player?.isScoreSynced == true) String.format(Locale.US, "%.1f", player.pvpScore) else "--"
                        }
                    }
                }
                launch {
                    viewModel.playerState.collect { player ->
                        if (viewModel.pvpRepository.selfPvpScore.value == null) {
                            binding.tvStatScore.text = if (player?.isScoreSynced == true) String.format(Locale.US, "%.1f", player.pvpScore) else "--"
                        }
                    }
                }
                launch {
                    viewModel.connectionStatus.collect { status ->
                        when (status) {
                            ConnectionStatus.CONNECTED -> {
                                val onlineCount = viewModel.onlinePlayers.value.count { it.status != "offline" }
                                binding.tvOnlineCount.text = "$onlineCount người trực tuyến"
                            }
                            ConnectionStatus.CONNECTING -> {
                                binding.tvOnlineCount.text = "Đang kết nối Server..."
                            }
                            ConnectionStatus.DISCONNECTED -> {
                                binding.tvOnlineCount.text = "Chưa kết nối Server"
                            }
                        }
                    }
                }
                launch {
                    viewModel.onlinePlayers.collect { onlineList ->
                        if (viewModel.connectionStatus.value == ConnectionStatus.CONNECTED) {
                            val onlineCount = onlineList.count { it.status != "offline" }
                            binding.tvOnlineCount.text = "$onlineCount người trực tuyến"
                        }
                        renderOnlineList(onlineList)
                    }
                }
                launch {
                    combine(viewModel.lobbyStatus, viewModel.waitingTarget) { status, waiting ->
                        Pair(status, waiting)
                    }.collect { (status, waiting) ->
                        if (status == LobbyStatus.WAITING && waiting != null) {
                            binding.layoutWaitingBanner.visibility = View.VISIBLE
                            binding.tvWaitingOpponent.text = "Đối thủ: ${waiting.username}"
                        } else {
                            binding.layoutWaitingBanner.visibility = View.GONE
                        }
                        renderOnlineList(viewModel.onlinePlayers.value)
                    }
                }
                launch {
                    viewModel.inviteResult.collect { result ->
                        println("[PvPLobbyFragment] Received inviteResult: targetId=${result.targetId}, accepted=${result.accepted}, reason=${result.reason}")
                        if (!result.accepted) {
                            val reasonText = when (result.reason) {
                                "target_busy" -> "Đối thủ đang bận (trong trận đấu hoặc xem kết quả)."
                                "target_not_available" -> "Đối thủ hiện không sẵn sàng nhận lời mời."
                                "target_offline" -> "Đối thủ đã offline."
                                "target_disconnected" -> "Đối thủ đã ngắt kết nối."
                                "rejected" -> "Đối thủ đã từ chối lời mời."
                                "timeout" -> "Hết thời gian chờ phản hồi."
                                "cancelled" -> "Lời mời đã bị hủy."
                                else -> "Không thể bắt đầu thách đấu (${result.reason ?: ""})"
                            }
                            showCustomToast(reasonText)
                            viewModel.resetStatus()
                        }
                    }
                }
            }
        }
    }


    private fun showChallengeConfirmDialog(player: OnlinePlayer) {
        if (viewModel.lobbyStatus.value != LobbyStatus.IDLE) return

        val dialogView = layoutInflater.inflate(R.layout.dialog_challenge_confirm, null)
        val tvAvatar = dialogView.findViewById<TextView>(R.id.tv_confirm_avatar)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tv_confirm_title)
        val tvSubtitle = dialogView.findViewById<TextView>(R.id.tv_confirm_subtitle)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btn_confirm_cancel)
        val btnSend = dialogView.findViewById<TextView>(R.id.btn_confirm_send)

        tvAvatar.text = player.username.firstOrNull()?.uppercase() ?: "?"
        tvTitle.text = "Thách đấu ${player.username}?"

        val scoreFormatted = String.format(Locale.US, "%.1f", player.pvpScore)
        tvSubtitle.text = "${scoreFormatted}đ"
        tvSubtitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.green_primary))

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnSend.setOnClickListener {
            dialog.dismiss()
            showCustomToast("Đã gửi lời mời tới ${player.username}...")
            viewModel.sendInvite(player.id)
        }

        dialog.show()
    }

    private fun showCustomToast(message: String) {
        val toastContainer = binding.toastContainer
        val tvToast = binding.tvCustomToast
        tvToast.text = message
        toastContainer.visibility = View.VISIBLE
        toastContainer.alpha = 1.0f

        toastJob?.cancel()
        toastJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(3000)
            toastContainer.animate()
                .alpha(0.0f)
                .setDuration(250)
                .withEndAction { toastContainer.visibility = View.GONE }
                .start()
        }
    }

    private fun renderOnlineList(list: List<OnlinePlayer>) {
        binding.layoutOnlineList.removeAllViews()
        if (list.isEmpty()) {
            val emptyView = TextView(requireContext()).apply {
                text = "Chưa có người chơi khác trong hệ thống"
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_slate_600))
                textSize = 13f
                typeface = android.graphics.Typeface.MONOSPACE
                setPadding(0, 24, 0, 24)
                gravity = android.view.Gravity.CENTER
            }
            binding.layoutOnlineList.addView(emptyView)
            return
        }

        val lobbyStatus = viewModel.lobbyStatus.value
        val waitingTarget = viewModel.waitingTarget.value

        val inflater = LayoutInflater.from(requireContext())
        for (player in list) {
            val itemView = inflater.inflate(R.layout.item_online_player, binding.layoutOnlineList, false)
            val card = itemView.findViewById<View>(R.id.card_player)
            val dot = itemView.findViewById<View>(R.id.view_status_dot)
            val tvAvatar = itemView.findViewById<TextView>(R.id.tv_player_avatar)
            val tvUsername = itemView.findViewById<TextView>(R.id.tv_player_username)
            val tvSubtitle = itemView.findViewById<TextView>(R.id.tv_player_subtitle)
            val btnAction = itemView.findViewById<TextView>(R.id.btn_action)

            val isIdle = player.status == "idle"
            val isBusy = player.status == "busy"
            val isOffline = player.status == "offline"
            val isWaiting = lobbyStatus == LobbyStatus.WAITING && waitingTarget?.id == player.id
            val canChallenge = isIdle && lobbyStatus == LobbyStatus.IDLE

            card.alpha = if (isOffline) 0.55f else 1.0f

            // Dot indicator (green = idle, yellow = busy, gray = offline)
            dot.setBackgroundResource(
                when {
                    isOffline -> R.drawable.bg_dot_offline
                    isBusy -> R.drawable.bg_dot_busy
                    else -> R.drawable.bg_dot_live
                }
            )

            // Avatar box (36x36dp)
            tvAvatar.text = player.username.firstOrNull()?.uppercase() ?: "?"
            tvAvatar.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (isOffline) R.color.text_slate_600 else R.color.text_slate_400
                )
            )

            // Username
            tvUsername.text = player.username
            tvUsername.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (isOffline) R.color.text_slate_500 else R.color.text_white
                )
            )

            // Subtitle
            if (isOffline) {
                tvSubtitle.text = "Không trực tuyến"
                tvSubtitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_slate_600))
            } else if (isBusy) {
                val scoreFormatted = String.format(Locale.US, "%.1f", player.pvpScore)
                tvSubtitle.text = HtmlCompat.fromHtml(
                    "<font color='#f59e0b'>Đang bận</font> · <font color='#475569'>${scoreFormatted}đ</font>",
                    HtmlCompat.FROM_HTML_MODE_LEGACY
                )
            } else {
                val scoreFormatted = String.format(Locale.US, "%.1f", player.pvpScore)
                tvSubtitle.text = HtmlCompat.fromHtml(
                    "<font color='#22c55e'>${scoreFormatted}</font><font color='#475569'>đ</font>",
                    HtmlCompat.FROM_HTML_MODE_LEGACY
                )
            }

            // Action button
            when {
                isWaiting -> {
                    btnAction.text = "CHỜ..."
                    btnAction.setBackgroundResource(R.drawable.bg_btn_waiting_state)
                    btnAction.setTextColor(ContextCompat.getColor(requireContext(), R.color.yellow_primary))
                    btnAction.isEnabled = false
                    btnAction.setOnClickListener(null)
                }
                canChallenge -> {
                    btnAction.text = "MỜI"
                    btnAction.setBackgroundResource(R.drawable.bg_badge_pvp)
                    btnAction.setTextColor(ContextCompat.getColor(requireContext(), R.color.green_primary))
                    btnAction.isEnabled = true
                    btnAction.setOnClickListener {
                        showChallengeConfirmDialog(player)
                    }
                }
                isOffline -> {
                    btnAction.text = "OFFLINE"
                    btnAction.setBackgroundResource(R.drawable.bg_btn_offline_state)
                    btnAction.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_slate_700))
                    btnAction.isEnabled = false
                    btnAction.setOnClickListener(null)
                }
                else -> {
                    btnAction.text = "BẬN"
                    btnAction.setBackgroundResource(R.drawable.bg_header_btn)
                    btnAction.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_slate_600))
                    btnAction.isEnabled = false
                    btnAction.setOnClickListener(null)
                }
            }

            binding.layoutOnlineList.addView(itemView)
        }
    }

    private fun renderHistoryList(history: List<GameRecord>) {
        binding.layoutHistoryList.removeAllViews()
        if (history.isEmpty()) {
            val emptyView = TextView(requireContext()).apply {
                text = "Hãy thách đấu ai đó!"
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

            val detailText = TextView(requireContext()).apply {
                text = " vs ${rec.opponentUsername}"
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_slate_400))
                textSize = 12f
                typeface = android.graphics.Typeface.MONOSPACE
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f).apply {
                    setMargins(12, 0, 0, 0)
                }
            }

            val scoreText = TextView(requireContext()).apply {
                text = String.format(Locale.US, "+%.1fđ", rec.score)
                setTextColor(ContextCompat.getColor(requireContext(), R.color.yellow_primary))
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
        toastJob?.cancel()
        _binding = null
    }
}
