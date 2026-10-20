package com.example.wordlebattle

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.text.HtmlCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.NavHostFragment
import com.example.wordlebattle.data.network.GameStartPayload
import com.example.wordlebattle.data.network.ReceiveInvitePayload
import com.example.wordlebattle.data.repository.TcpPvPRepositoryImpl
import com.example.wordlebattle.ui.game.GameFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var inviteDialog: AlertDialog? = null
    private var currentInviteId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        observeGlobalPvpEvents()
        setupDestinationPresenceListener()
    }

    private fun setupDestinationPresenceListener() {
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
        val navController = navHostFragment?.navController ?: return
        navController.addOnDestinationChangedListener { _, destination, _ ->
            try {
                val entryName = resources.getResourceEntryName(destination.id)
                println("[MainActivity] Navigation destination changed to: $entryName")
            } catch (_: Exception) {}
            when (destination.id) {
                R.id.menuFragment,
                R.id.pvPLobbyFragment,
                R.id.pvELobbyFragment,
                R.id.singleLobbyFragment,
                R.id.leaderboardFragment -> {
                    TcpPvPRepositoryImpl.getInstance().setPlayerStatus("idle")
                }
                R.id.gameFragment -> {
                    TcpPvPRepositoryImpl.getInstance().setPlayerStatus("busy")
                }
            }
        }
    }

    private fun observeGlobalPvpEvents() {
        val pvpRepo = TcpPvPRepositoryImpl.getInstance()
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
                            inviteDialog?.dismiss()
                            inviteDialog = null
                            currentInviteId = null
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
                TcpPvPRepositoryImpl.getInstance().rejectInvite(invite.fromId)
            }
            return
        }

        if (currentDestId == R.id.gameFragment) {
            println("[MainActivity] Incoming invite from ${invite.fromId} arrived while in gameFragment. Re-asserting busy.")
            lifecycleScope.launch {
                TcpPvPRepositoryImpl.getInstance().setPlayerStatus("busy")
                TcpPvPRepositoryImpl.getInstance().rejectInvite(invite.fromId)
            }
            return
        }

        inviteDialog?.dismiss()
        currentInviteId = invite.fromId

        val dialogView = layoutInflater.inflate(R.layout.dialog_incoming_invite, null)
        val tvAvatar = dialogView.findViewById<TextView>(R.id.tv_invite_avatar)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tv_invite_title)
        val tvSubtitle = dialogView.findViewById<TextView>(R.id.tv_invite_subtitle)
        val btnReject = dialogView.findViewById<TextView>(R.id.btn_invite_reject)
        val btnAccept = dialogView.findViewById<TextView>(R.id.btn_invite_accept)

        tvAvatar.text = invite.fromUsername.firstOrNull()?.uppercase() ?: "?"
        tvTitle.text = "${invite.fromUsername} muốn thách đấu bạn!"
        val scoreFormatted = String.format(Locale.US, "%.1f", invite.fromScore)
        tvSubtitle.text = HtmlCompat.fromHtml(
            "Điểm: <font color='#22c55e'><b>$scoreFormatted</b></font>",
            HtmlCompat.FROM_HTML_MODE_LEGACY
        )

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnReject.setOnClickListener {
            dialog.dismiss()
            currentInviteId = null
            lifecycleScope.launch {
                TcpPvPRepositoryImpl.getInstance().rejectInvite(invite.fromId)
            }
        }

        btnAccept.setOnClickListener {
            dialog.dismiss()
            currentInviteId = null
            lifecycleScope.launch {
                TcpPvPRepositoryImpl.getInstance().acceptInvite(invite.fromId)
            }
        }

        inviteDialog = dialog
        dialog.show()
    }

    private fun handleGameStart(gameStart: GameStartPayload) {
        inviteDialog?.dismiss()
        inviteDialog = null
        currentInviteId = null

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

    override fun onDestroy() {
        super.onDestroy()
        inviteDialog?.dismiss()
        inviteDialog = null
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