package com.example.wordlebattle.data.local

import android.content.Context
import android.content.SharedPreferences

/** Device setting only: the server address typed on the login screen. No player data is stored on the device. */
class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("wordle_battle_session", Context.MODE_PRIVATE)

    fun getServerHost(): String? = prefs.getString(KEY_SERVER_HOST, null)

    fun setServerHost(host: String) {
        prefs.edit().putString(KEY_SERVER_HOST, host).apply()
    }

    companion object {
        private const val KEY_SERVER_HOST = "server_host"
    }
}
