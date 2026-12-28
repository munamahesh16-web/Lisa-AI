package com.lisa.ai.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure-JVM salted PBKDF2-HMAC-SHA256 PIN hasher and verifier for Voice Guardian fallback security.
 * Never stores plaintext PINs.
 */
object PinHasher {
    private const val ITERATIONS = 12_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun hashPin(pin: String): String {
        require(pin.length in 4..12 && pin.all { it.isDigit() }) {
            "PIN must be 4 to 12 digits"
        }
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = pbkdf2(pin.toCharArray(), salt)
        val encoder = Base64.getEncoder()
        return "${encoder.encodeToString(salt)}:${encoder.encodeToString(hash)}"
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank() || !storedHash.contains(":")) return false
        return runCatching {
            val (saltB64, hashB64) = storedHash.split(":", limit = 2)
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(saltB64)
            val expected = decoder.decode(hashB64)
            val actual = pbkdf2(pin.toCharArray(), salt)
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    fun maskApiKey(apiKey: String): String {
        if (apiKey.isBlank()) return "Not configured"
        return if (apiKey.length <= 8) "••••" else "${apiKey.take(4)}••••••••${apiKey.takeLast(4)}"
    }
}
