package com.taskflow.app.domain.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object PinHasher {
    private const val SALT_BYTES = 16
    private const val HASH_ITERATIONS = 10_000

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashPin(pin: String, salt: String): String {
        val saltBytes = Base64.getDecoder().decode(salt)
        val digest = MessageDigest.getInstance("SHA-256")
        var current = saltBytes + pin.toByteArray(Charsets.UTF_8)
        repeat(HASH_ITERATIONS) {
            digest.reset()
            current = digest.digest(current)
        }
        return Base64.getEncoder().encodeToString(current)
    }

    fun verifyPin(pin: String, storedHash: String, storedSalt: String): Boolean {
        val candidate = hashPin(pin, storedSalt)
        return MessageDigest.isEqual(
            candidate.toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }
}
