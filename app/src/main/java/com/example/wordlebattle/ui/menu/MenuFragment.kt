package com.example.wordlebattle.ui.menu

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.wordlebattle.R
import com.example.wordlebattle.databinding.FragmentMenuBinding
import kotlinx.coroutines.launch
import java.util.Locale

class MenuFragment : Fragment() {

    private var _binding: FragmentMenuBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MenuViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMenuBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupListeners()
        observeViewModel()

        viewModel.loadPlayer()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadPlayer()
        com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl.getInstance().setPlayerStatus("idle")
    }

    private fun setupListeners() {
        binding.cardPractice.setOnClickListener {
            findNavController().navigate(R.id.action_menuFragment_to_singleLobbyFragment)
        }
        binding.cardPve.setOnClickListener {
            findNavController().navigate(R.id.action_menuFragment_to_pvELobbyFragment)
        }
        binding.cardPvp.setOnClickListener {
            findNavController().navigate(R.id.action_menuFragment_to_pvPLobbyFragment)
        }
        binding.btnLeaderboard.setOnClickListener {
            findNavController().navigate(R.id.action_menuFragment_to_leaderboardFragment)
        }
        binding.btnLogout.setOnClickListener {
            viewModel.logout()
            findNavController().navigate(R.id.action_menuFragment_to_loginFragment)
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.playerState.collect { player ->
                    if (player != null) {
                        binding.tvWelcome.text = androidx.core.text.HtmlCompat.fromHtml(
                            "Xin chào, <font color='#ffffff'><b>${player.username}</b></font>",
                            androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY
                        )
                        val totalScore = player.totalScore
                        binding.tvTotalScore.text = if (player.isScoreSynced) {
                            String.format(Locale.US, "%.1f", totalScore)
                        } else {
                            "--"
                        }
                        binding.tvTotalGames.text = player.gameHistory.size.toString()
                        binding.tvTotalWins.text = player.gameHistory.count { it.result == "win" }.toString()

                        val practiceCount = player.gameHistory.count { it.mode == "practice" || it.mode == "singleplayer" }
                        val pveCount = player.gameHistory.count { it.mode == "pve" }
                        val pvpCount = player.gameHistory.count { it.mode == "pvp" || it.mode == "multiplayer" }

                        binding.tvPracticeSubtitle.text = "Không giới hạn thời gian · $practiceCount ván"
                        binding.tvPveSubtitle.text = "30s/lượt · $pveCount ván"
                        binding.tvPvpSubtitle.text = "30s/lượt · $pvpCount ván PvP"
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
