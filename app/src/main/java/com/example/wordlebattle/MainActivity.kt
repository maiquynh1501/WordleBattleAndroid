package com.example.wordlebattle

import com.example.wordlebattle.data.controller.ClientController
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.NavHostFragment
import com.example.wordlebattle.shared.protocol.GameStartPayload
import com.example.wordlebattle.shared.protocol.ReceiveInvitePayload
import com.example.wordlebattle.ui.game.GameFragment
import com.example.wordlebattle.ui.pvp.IncomingInviteDialog
import androidx.fragment.app.DialogFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private var currentInviteId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Use the server address saved from the login screen (before any auto-login connects)
        com.example.wordlebattle.data.local.SessionManager(this).getServerHost()?.let {
            com.example.wordlebattle.data.network.NetworkConfig.serverHost = it
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        supportFragmentManager.setFragmentResultListener(IncomingInviteDialog.REQUEST_KEY, this) { _, result ->
            if (currentInviteId == result.getString(IncomingInviteDialog.RESULT_FROM_ID)) currentInviteId = null
        }
        observeGlobalPvpEvents()
        setupDestinationPresenceListener()
    }

    private fun setupDestinationPresenceListener() {
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
        val navController = navHostFragment?.navController ?: return
        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.menuFragment,
                R.id.pvPLobbyFragment,
                R.id.pvELobbyFragment,
                R.id.singleLobbyFragment,
                R.id.leaderboardFragment -> {
                    ClientController.getInstance(applicationContext).setPlayerStatus("idle")
                }
                R.id.gameFragment -> {
                    ClientController.getInstance(applicationContext).setPlayerStatus("busy")
                }
            }
        }
    }

    private fun observeGlobalPvpEvents() {
        val pvpRepo = ClientController.getInstance(applicationContext)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    pvpRepo.incomingInvite.collect { invite ->
                        handleIncomingInvite(invite)
                    }
                }
                launch {
                    pvpRepo.incomingInviteCancelled.collect { cancelPayload ->
                        if (currentInviteId == cancelPayload.fromId) {
                            dismissInviteDialog()
                        }
                    }
                }
                launch {
                    pvpRepo.gameStart.collect { gameStart ->
                        handleGameStart(gameStart)
                    }
                }
            }
        }
    }

    private fun handleIncomingInvite(invite: ReceiveInvitePayload) {
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
        val currentDestId = navHostFragment?.navController?.currentDestination?.id

        if (currentDestId == R.id.loginFragment) {
            lifecycleScope.launch {
                ClientController.getInstance(applicationContext).rejectInvite(invite.fromId)
            }
            return
        }

        if (currentDestId == R.id.gameFragment) {
            println("[MainActivity] Incoming invite from ${invite.fromId} arrived while in gameFragment. Re-asserting busy.")
            lifecycleScope.launch {
                ClientController.getInstance(applicationContext).setPlayerStatus("busy")
                ClientController.getInstance(applicationContext).rejectInvite(invite.fromId)
            }
            return
        }

        dismissInviteDialog()
        currentInviteId = invite.fromId
        IncomingInviteDialog.newInstance(invite).show(supportFragmentManager, IncomingInviteDialog.TAG)
    }

    private fun dismissInviteDialog() {
        (supportFragmentManager.findFragmentByTag(IncomingInviteDialog.TAG) as? DialogFragment)?.dismissAllowingStateLoss()
        currentInviteId = null
    }

    private fun handleGameStart(gameStart: GameStartPayload) {
        dismissInviteDialog()

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
        val navController = navHostFragment?.navController ?: return

        // Nếu màn hình hiện tại đã là GameFragment (ví dụ do rematch):
        // KHÔNG navigate tạo GameFragment thứ hai!
        // GameFragment hiện tại đã lắng nghe rematchNewGameStart và tự reset in-place.
        if (navController.currentDestination?.id == R.id.gameFragment) {
            return
        }

        val overlay = findViewById<View>(R.id.layout_launching_overlay)
        overlay?.visibility = View.VISIBLE

        lifecycleScope.launch {
            delay(800)
            overlay?.visibility = View.GONE

            val bundle = Bundle().apply {
                putString("gameType", "pvp")
                putString("matchId", gameStart.matchId)
                putString("opponentId", gameStart.opponent.id)
                putString("opponentUsername", gameStart.opponent.username)
                putDouble("opponentScore", gameStart.opponent.totalScore)
                putInt("guessTimeoutSeconds", gameStart.guessTimeoutSeconds)
                putInt("maxGuesses", gameStart.maxGuesses)
            }

            navController.navigate(R.id.gameFragment, bundle)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Chỉ xử lý ACTION_DOWN để tránh xử lý phím hai lần
        if (event.action == KeyEvent.ACTION_DOWN) {
            val gameFragment = findActiveGameFragment()
            if (gameFragment != null) {
                val key = mapKeyEvent(event)
                if (key != null) {
                    gameFragment.onPhysicalKey(key)
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    /** Tìm GameFragment đang hiển thị trong NavHostFragment. */
    private fun findActiveGameFragment(): GameFragment? {
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
        return navHost?.childFragmentManager?.fragments
            ?.filterIsInstance<GameFragment>()
            ?.firstOrNull { it.isResumed }
    }

    /** Ánh xạ KeyEvent vật lý sang chuỗi key mà GameViewModel.handleKey() hiểu. */
    private fun mapKeyEvent(event: KeyEvent): String? {
        return when (event.keyCode) {
            KeyEvent.KEYCODE_ENTER -> "ENTER"
            KeyEvent.KEYCODE_DEL -> "⌫"
            else -> {
                // Lấy ký tự Unicode thực tế (hỗ trợ cả chữ hoa/thường)
                val unicode = event.unicodeChar
                if (unicode in 'A'.code..'Z'.code || unicode in 'a'.code..'z'.code) {
                    unicode.toChar().uppercaseChar().toString()
                } else null
            }
        }
    }
}