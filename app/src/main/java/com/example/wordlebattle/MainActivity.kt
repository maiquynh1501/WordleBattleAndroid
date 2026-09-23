package com.example.wordlebattle

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.wordlebattle.ui.game.GameFragment

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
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