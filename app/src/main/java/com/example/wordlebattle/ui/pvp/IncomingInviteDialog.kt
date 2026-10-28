package com.example.wordlebattle.ui.pvp

import com.example.wordlebattle.data.controller.ClientController
import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.text.HtmlCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.lifecycleScope
import com.example.wordlebattle.shared.protocol.ReceiveInvitePayload
import com.example.wordlebattle.databinding.DialogIncomingInviteBinding
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * "{tên} muốn thách đấu bạn!" shown on the invited player's device. MainActivity opens it when
 * RECEIVE_INVITE arrives; the answer is sent to the server and reported back as a fragment result.
 */
class IncomingInviteDialog : DialogFragment() {

    private val invite: ReceiveInvitePayload by lazy {
        val args = requireArguments()
        ReceiveInvitePayload(
            fromId = args.getString(ARG_FROM_ID).orEmpty(),
            fromUsername = args.getString(ARG_FROM_USERNAME).orEmpty(),
            fromScore = args.getDouble(ARG_FROM_SCORE)
        )
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        isCancelable = false
        val binding = DialogIncomingInviteBinding.inflate(layoutInflater)

        binding.tvInviteAvatar.text = invite.fromUsername.firstOrNull()?.uppercase() ?: "?"
        binding.tvInviteTitle.text = "${invite.fromUsername} muốn thách đấu bạn!"
        val scoreFormatted = String.format(Locale.US, "%.1f", invite.fromScore)
        binding.tvInviteSubtitle.text = HtmlCompat.fromHtml(
            "Điểm: <font color='#22c55e'><b>$scoreFormatted</b></font>",
            HtmlCompat.FROM_HTML_MODE_LEGACY
        )

        binding.btnInviteReject.setOnClickListener { answer(accept = false) }
        binding.btnInviteAccept.setOnClickListener { answer(accept = true) }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(binding.root)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        return dialog
    }

    private fun answer(accept: Boolean) {
        val fromId = invite.fromId
        // Activity scope: the request must still be sent after this dialog is dismissed
        requireActivity().lifecycleScope.launch {
            val repo = ClientController.getInstance()
            if (accept) repo.acceptInvite(fromId) else repo.rejectInvite(fromId)
        }
        setFragmentResult(REQUEST_KEY, bundleOf(RESULT_FROM_ID to fromId))
        dismiss()
    }

    companion object {
        const val TAG = "IncomingInviteDialog"
        const val REQUEST_KEY = "incoming_invite_answered"
        const val RESULT_FROM_ID = "fromId"

        private const val ARG_FROM_ID = "fromId"
        private const val ARG_FROM_USERNAME = "fromUsername"
        private const val ARG_FROM_SCORE = "fromScore"

        fun newInstance(invite: ReceiveInvitePayload) = IncomingInviteDialog().apply {
            arguments = bundleOf(
                ARG_FROM_ID to invite.fromId,
                ARG_FROM_USERNAME to invite.fromUsername,
                ARG_FROM_SCORE to invite.fromScore
            )
        }
    }
}
