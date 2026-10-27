package com.example.wordlebattle.data.local

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("wordle_battle_session", Context.MODE_PRIVATE)

    fun getSessionId(): String? {
        return prefs.getString(KEY_SESSION_ID, null)
    }

    fun setSessionId(id: String) {
        prefs.edit().putString(KEY_SESSION_ID, id).apply()
    }

    fun getServerHost(): String? = prefs.getString(KEY_SERVER_HOST, null)

    fun setServerHost(host: String) {
        prefs.edit().putString(KEY_SERVER_HOST, host).apply()
    }

    fun clearSession() {
        prefs.edit().remove(KEY_SESSION_ID).apply()
    }

    companion object {
        private const val KEY_SESSION_ID = "session_player_id"
        private const val KEY_SERVER_HOST = "server_host"
    }
}
