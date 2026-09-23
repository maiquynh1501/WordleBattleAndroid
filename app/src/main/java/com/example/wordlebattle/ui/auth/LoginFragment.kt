package com.example.wordlebattle.ui.auth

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
import com.example.wordlebattle.databinding.FragmentLoginBinding
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LoginViewModel by viewModels()
    private var isLoginTab = true

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTabs()
        setupListeners()
        observeViewModel()

        viewModel.checkSession()
    }

    private fun setupTabs() {
        binding.btnTabLogin.setOnClickListener {
            isLoginTab = true
            updateTabStyle()
        }
        binding.btnTabRegister.setOnClickListener {
            isLoginTab = false
            updateTabStyle()
        }
        updateTabStyle()
    }

    private fun updateTabStyle() {
        val green = ContextCompat.getColor(requireContext(), R.color.green_primary)
        val darkBg = ContextCompat.getColor(requireContext(), R.color.bg_card_alt)
        val darkText = ContextCompat.getColor(requireContext(), R.color.bg_main)
        val mutedText = ContextCompat.getColor(requireContext(), R.color.text_slate_500)

        if (isLoginTab) {
            binding.btnTabLogin.setBackgroundColor(green)
            binding.btnTabLogin.setTextColor(darkText)
            binding.btnTabRegister.setBackgroundColor(darkBg)
            binding.btnTabRegister.setTextColor(mutedText)
            binding.btnSubmit.text = "VÀO TRẬN"
        } else {
            binding.btnTabRegister.setBackgroundColor(green)
            binding.btnTabRegister.setTextColor(darkText)
            binding.btnTabLogin.setBackgroundColor(darkBg)
            binding.btnTabLogin.setTextColor(mutedText)
            binding.btnSubmit.text = "TẠO TÀI KHOẢN"
        }
        binding.tvError.visibility = View.GONE
    }

    private fun setupListeners() {
        binding.btnSubmit.setOnClickListener {
            val username = binding.etUsername.text.toString()
            val password = binding.etPassword.text.toString()
            viewModel.submit(isLoginTab, username, password)
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is AuthUiState.Idle -> {
                            binding.tvError.visibility = View.GONE
                        }
                        is AuthUiState.Loading -> {
                            binding.tvError.visibility = View.GONE
                        }
                        is AuthUiState.Success -> {
                            findNavController().navigate(R.id.action_loginFragment_to_menuFragment)
                        }
                        is AuthUiState.Error -> {
                            binding.tvError.text = state.message
                            binding.tvError.visibility = View.VISIBLE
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
