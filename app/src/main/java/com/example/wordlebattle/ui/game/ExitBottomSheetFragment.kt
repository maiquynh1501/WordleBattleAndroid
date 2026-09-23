package com.example.wordlebattle.ui.game

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.example.wordlebattle.databinding.BottomSheetExitBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class ExitBottomSheetFragment(
    private val onContinue: () -> Unit,
    private val onForfeit: () -> Unit
) : BottomSheetDialogFragment() {

    private var _binding: BottomSheetExitBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetExitBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnContinueGame.setOnClickListener {
            dismiss()
            onContinue()
        }
        binding.btnConfirmForfeit.setOnClickListener {
            dismiss()
            onForfeit()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
