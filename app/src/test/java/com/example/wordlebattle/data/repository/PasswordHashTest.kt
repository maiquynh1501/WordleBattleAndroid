package com.example.wordlebattle.data.repository

import com.example.wordlebattle.data.controller.ClientController
import org.junit.Assert.assertEquals
import org.junit.Test

class PasswordHashTest {

    @Test
    fun testHashMatchesServerSha256Format() {
        // Known SHA-256 test vector; the server's DatabaseFactory.hashPassword() produces the same lowercase hex
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            ClientController.hashPassword("abc")
        )
    }
}
