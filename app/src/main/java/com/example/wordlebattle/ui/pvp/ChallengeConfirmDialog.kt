package com.example.wordlebattle.ui.pvp

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.example.wordlebattle.R
import com.example.wordlebattle.shared.model.OnlinePlayer
import com.example.wordlebattle.databinding.DialogChallengeConfirmBinding
import java.util.Locale

/**
 * "Thách đấu {tên}?" confirmation shown by PvPLobbyFragment before sending an invite.
 * The choice is returned to the lobby as a fragment result (REQUEST_KEY).
 */
class ChallengeConfirmDialog : DialogFragment() {

    private val player: OnlinePlayer by lazy {
        val args = requireArguments()
        OnlinePlayer(
            id = args.getString(ARG_ID).orEmpty(),
            username = args.getString(ARG_USERNAME).orEmpty(),
            totalScore = args.getDouble(ARG_TOTAL_SCORE),
            pvpScore = args.getDouble(ARG_PVP_SCORE),
            status = args.getString(ARG_STATUS) ?: "idle"
        )
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogChallengeConfirmBinding.inflate(layoutInflater)

        binding.tvConfirmAvatar.text = player.username.firstOrNull()?.uppercase() ?: "?"
        binding.tvConfirmTitle.text = "Thách đấu ${player.username}?"
        binding.tvConfirmSubtitle.text = "${String.format(Locale.US, "%.1f", player.pvpScore)}đ"
        binding.tvConfirmSubtitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.green_primary))

        binding.btnConfirmCancel.setOnClickListener { dismiss() }
        binding.btnConfirmSend.setOnClickListener {
            setFragmentResult(REQUEST_KEY, bundleOf(RESULT_PLAYER_ID to player.id, RESULT_USERNAME to player.username))
            dismiss()
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(binding.root)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        return dialog
    }

    companion object {
        const val TAG = "ChallengeConfirmDialog"
        const val REQUEST_KEY = "challenge_confirm"
        const val RESULT_PLAYER_ID = "playerId"
        const val RESULT_USERNAME = "username"

        private const val ARG_ID = "id"
        private const val ARG_USERNAME = "username"
        private const val ARG_TOTAL_SCORE = "totalScore"
        private const val ARG_PVP_SCORE = "pvpScore"
        private const val ARG_STATUS = "status"

        fun newInstance(player: OnlinePlayer) = ChallengeConfirmDialog().apply {
            arguments = bundleOf(
                ARG_ID to player.id,
                ARG_USERNAME to player.username,
                ARG_TOTAL_SCORE to player.totalScore,
                ARG_PVP_SCORE to player.pvpScore,
                ARG_STATUS to player.status
            )
        }
    }
}
