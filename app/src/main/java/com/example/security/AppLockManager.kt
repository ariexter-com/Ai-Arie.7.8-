package com.example.security

import java.security.MessageDigest

enum class LockReason {
    INITIAL_LAUNCH,
    TIMEOUT_20S,
    MANUAL_LOCK
}

data class AppLockState(
    val isUnlocked: Boolean = false,
    val lockReason: LockReason = LockReason.INITIAL_LAUNCH,
    val errorMessage: String? = null,
    val failedAttempts: Int = 0
)

object AppLockManager {
    const val AUTO_LOCK_TIMEOUT_MS: Long = 20_000L

    private const val SALT_PREFIX = "Arie78#LockSalt2026:"

    // Salted SHA-256 digests for the configured Arie.7.8 access credentials
    private const val EXPECTED_EMAIL_HASH =
        "38a68af0e70fea597e419ec85051f47e6e1ff16c0af462437368856ca79d4869"
    private val EXPECTED_PASSWORD_HASHES = listOf(
        "cbecbefd2b4ae4c9f0915e5e908d0d90ebaf4828dde2fbf4c339a56643997577",
        "8b3c1b6bf8bb5a7b3d3967ae81838f391f80ec843c35939dc1a9df564815ee23"
    )

    fun verifyCredentials(rawEmail: String, rawPassword: String): Boolean {
        val normalizedEmail = rawEmail.trim().lowercase()
        if (normalizedEmail.isEmpty() || rawPassword.isEmpty()) return false

        val emailDigest = sha256Bytes(SALT_PREFIX + normalizedEmail)
        val expectedEmailDigest = hexToBytes(EXPECTED_EMAIL_HASH)
        val emailMatches = MessageDigest.isEqual(emailDigest, expectedEmailDigest)

        val passwordDigest = sha256Bytes(SALT_PREFIX + rawPassword)
        val passwordMatches = EXPECTED_PASSWORD_HASHES.any { expectedHex ->
            MessageDigest.isEqual(passwordDigest, hexToBytes(expectedHex))
        }

        return emailMatches && passwordMatches
    }

    private fun sha256Bytes(input: String): ByteArray {
        return MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
    }

    private fun hexToBytes(hex: String): ByteArray {
        val len = hex.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(hex[i], 16) shl 4) +
                Character.digit(hex[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }
}
