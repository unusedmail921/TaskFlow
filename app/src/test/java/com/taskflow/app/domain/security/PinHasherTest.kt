package com.taskflow.app.domain.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun `hashPin produces consistent salted hash and verifies correctly`() {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin("1234", salt)

        assertNotEquals("1234", hash)
        assertTrue(PinHasher.verifyPin("1234", hash, salt))
        assertFalse(PinHasher.verifyPin("9999", hash, salt))
    }

    @Test
    fun `different salts produce different hashes for same pin`() {
        val salt1 = PinHasher.generateSalt()
        val salt2 = PinHasher.generateSalt()

        val hash1 = PinHasher.hashPin("4321", salt1)
        val hash2 = PinHasher.hashPin("4321", salt2)

        assertNotEquals(hash1, hash2)
    }
}
