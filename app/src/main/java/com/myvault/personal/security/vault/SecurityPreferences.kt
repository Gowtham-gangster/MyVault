package com.myvault.personal.security.vault

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Manages security settings, PIN hashing (PBKDF2 with constant-time verification),
 * Biometrics toggle, Auto Lock preferences, and reactive Theme mode.
 */
class SecurityPreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "myvault_security_prefs"
        private const val KEY_PIN_HASH = "key_pin_hash"
        private const val KEY_PIN_SALT = "key_pin_salt"
        private const val KEY_BIOMETRIC_ENABLED = "key_biometric_enabled"
        private const val KEY_AUTO_LOCK_TIMEOUT = "key_auto_lock_timeout"
        private const val KEY_THEME_MODE = "key_theme_mode"

        const val AUTO_LOCK_IMMEDIATELY = 0L
        const val AUTO_LOCK_1_MIN = 60_000L
        const val AUTO_LOCK_5_MIN = 300_000L
        const val AUTO_LOCK_15_MIN = 900_000L
        const val AUTO_LOCK_NEVER = -1L

        private const val KEY_FAILED_PIN_ATTEMPTS = "key_failed_pin_attempts"
        private const val KEY_LOCKOUT_UNTIL = "key_lockout_until"

        const val LOCKOUT_TIER_1_ATTEMPTS = 5
        const val LOCKOUT_TIER_1_DURATION_MS = 30_000L // 30 seconds

        const val LOCKOUT_TIER_2_ATTEMPTS = 6 // 6 to 9 attempts
        const val LOCKOUT_TIER_2_DURATION_MS = 60_000L // 60 seconds

        const val LOCKOUT_TIER_3_ATTEMPTS = 10 // 10 or more attempts
        const val LOCKOUT_TIER_3_DURATION_MS = 300_000L // 5 minutes

        private const val PBKDF2_ITERATIONS = 12_000
        private const val KEY_LENGTH_BITS = 256
        private const val SALT_LENGTH_BYTES = 16
    }

    private val _themeModeFlow = MutableStateFlow(prefs.getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM")
    val themeModeFlow: StateFlow<String> = _themeModeFlow.asStateFlow()

    val isPinCreated: Boolean
        get() = prefs.contains(KEY_PIN_HASH) && prefs.contains(KEY_PIN_SALT)

    val failedPinAttempts: Int
        get() = prefs.getInt(KEY_FAILED_PIN_ATTEMPTS, 0)

    val lockoutUntilTimestamp: Long
        get() = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)

    fun isLockedOut(): Boolean {
        return System.currentTimeMillis() < lockoutUntilTimestamp
    }

    fun getRemainingLockoutSeconds(): Long {
        val remainingMs = lockoutUntilTimestamp - System.currentTimeMillis()
        return if (remainingMs > 0L) (remainingMs + 999L) / 1000L else 0L
    }

    /**
     * Records a failed PIN attempt with progressive lockout policy:
     * - 5 attempts: 30s lockout
     * - 6-9 attempts: 60s lockout
     * - 10+ attempts: 300s (5 min) lockout
     * Returns remaining lockout seconds if locked out, or 0 if not locked out yet.
     */
    fun recordFailedPinAttempt(): Long {
        val newCount = failedPinAttempts + 1
        val now = System.currentTimeMillis()
        var lockoutDuration = 0L

        if (newCount >= LOCKOUT_TIER_3_ATTEMPTS) {
            lockoutDuration = LOCKOUT_TIER_3_DURATION_MS
        } else if (newCount >= LOCKOUT_TIER_2_ATTEMPTS) {
            lockoutDuration = LOCKOUT_TIER_2_DURATION_MS
        } else if (newCount >= LOCKOUT_TIER_1_ATTEMPTS) {
            lockoutDuration = LOCKOUT_TIER_1_DURATION_MS
        }

        val lockoutUntil = if (lockoutDuration > 0L) now + lockoutDuration else 0L

        prefs.edit()
            .putInt(KEY_FAILED_PIN_ATTEMPTS, newCount)
            .putLong(KEY_LOCKOUT_UNTIL, lockoutUntil)
            .apply()

        return if (lockoutDuration > 0L) lockoutDuration / 1000L else 0L
    }

    /**
     * Clears failed attempts counter and active lockout upon successful authentication.
     */
    fun resetFailedPinAttempts() {
        if (failedPinAttempts != 0 || lockoutUntilTimestamp != 0L) {
            prefs.edit()
                .putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, 0L)
                .apply()
        }
    }

    fun setPin(pin: String) {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LENGTH_BYTES).also { random.nextBytes(it) }
        val hash = hashPin(pin, salt)

        resetFailedPinAttempts()

        prefs.edit()
            .putString(KEY_PIN_SALT, bytesToHex(salt))
            .putString(KEY_PIN_HASH, bytesToHex(hash))
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        val saltHex = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val hashHex = prefs.getString(KEY_PIN_HASH, null) ?: return false

        val salt = hexToBytes(saltHex)
        val expectedHash = hexToBytes(hashHex)
        val computedHash = hashPin(pin, salt)

        // Constant time comparison to prevent timing side channels
        return MessageDigest.isEqual(expectedHash, computedHash)
    }

    var isBiometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, value).apply()

    var autoLockTimeoutMs: Long
        get() = prefs.getLong(KEY_AUTO_LOCK_TIMEOUT, AUTO_LOCK_IMMEDIATELY)
        set(value) = prefs.edit().putLong(KEY_AUTO_LOCK_TIMEOUT, value).apply()

    var themeMode: String
        get() = _themeModeFlow.value
        set(value) {
            _themeModeFlow.value = value
            prefs.edit().putString(KEY_THEME_MODE, value).apply()
        }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    private fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray {
        val result = ByteArray(hex.length / 2)
        for (i in result.indices) {
            val index = i * 2
            result[i] = hex.substring(index, index + 2).toInt(16).toByte()
        }
        return result
    }
}
