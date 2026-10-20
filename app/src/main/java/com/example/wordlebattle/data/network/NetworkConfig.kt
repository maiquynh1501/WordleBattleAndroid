package com.example.wordlebattle.data.network

object NetworkConfig {
    /**
     * Default host:
     * - "10.0.2.2" for standard Android Emulator to connect to PC host localhost.
     * - "127.0.0.1" for on-device testing or adb reverse port forwarding.
     */
    @Volatile
    var serverHost: String = "10.0.2.2"

    @Volatile
    var serverPort: Int = 9090

    const val TIMEOUT_MS: Int = 5000
}
