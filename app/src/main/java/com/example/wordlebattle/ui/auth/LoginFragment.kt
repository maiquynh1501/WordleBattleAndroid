package com.example.wordlebattle.ui.auth

import com.example.wordlebattle.data.controller.ClientController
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
import com.example.wordlebattle.data.local.SessionManager
import com.example.wordlebattle.data.network.NetworkConfig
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

        binding.etServerHost.setText(NetworkConfig.serverHost)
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
        val darkText = ContextCompat.getColor(requireContext(), R.color.bg_main)
        val mutedText = ContextCompat.getColor(requireContext(), R.color.text_slate_500)

        if (isLoginTab) {
            binding.btnTabLogin.setBackgroundResource(R.drawable.bg_tab_active)
            binding.btnTabLogin.setTextColor(darkText)
            binding.btnTabRegister.setBackgroundResource(R.drawable.bg_tab_inactive)
            binding.btnTabRegister.setTextColor(mutedText)
            binding.btnSubmit.text = "VÀO TRẬN"
        } else {
            binding.btnTabRegister.setBackgroundResource(R.drawable.bg_tab_active)
            binding.btnTabRegister.setTextColor(darkText)
            binding.btnTabLogin.setBackgroundResource(R.drawable.bg_tab_inactive)
            binding.btnTabLogin.setTextColor(mutedText)
            binding.btnSubmit.text = "TẠO TÀI KHOẢN"
        }
        binding.tvError.visibility = View.GONE
    }

    private fun setupListeners() {
        binding.btnSubmit.setOnClickListener {
            val host = binding.etServerHost.text.toString().trim()
            if (host.isEmpty() || host.contains(' ')) {
                binding.tvError.text = "Địa chỉ server không hợp lệ."
                binding.tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }
            if (host != NetworkConfig.serverHost) {
                // Switch servers: drop the old connection so the next request connects to the new host
                NetworkConfig.serverHost = host
                SessionManager(requireContext()).setServerHost(host)
                ClientController.getInstance(requireContext()).disconnect()
            }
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
