package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

data class HashedPin(val hashBase64: String, val saltBase64: String)

sealed class PinValidationResult {
    data object Valid : PinValidationResult()
    data class Invalid(val message: String) : PinValidationResult()
}

/**
 * Handles secure salted PBKDF2WithHmacSHA256 PIN hashing, optional Android Keystore
 * envelope wrapping, constant-time comparison, and failed-attempt delay policy.
 * Never stores or logs raw PIN digits.
 */
object PinSecurityManager {

    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "save_yourself_pin_wrapper_v1"
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()

    fun validatePinFormat(pin: String): PinValidationResult {
        if (pin.length !in 4..6) {
            return PinValidationResult.Invalid("PIN must be between 4 and 6 digits.")
        }
        if (!pin.all { it.isDigit() }) {
            return PinValidationResult.Invalid("PIN must contain only numbers (0-9).")
        }
        if (pin.toSet().size == 1) {
            return PinValidationResult.Invalid("Avoid repeating the same digit for better security.")
        }
        val sequential = listOf("0123", "1234", "2345", "3456", "4567", "5678", "6789", "9876", "8765", "7654", "6543", "5432", "4321", "3210")
        if (sequential.any { pin.contains(it) }) {
            return PinValidationResult.Invalid("Avoid simple sequential digits like 1234.")
        }
        return PinValidationResult.Valid
    }

    fun hashPin(pin: String): HashedPin {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val rawHash = deriveKey(pin.toCharArray(), salt)
        val wrapped = tryEncryptWithKeystore(rawHash)
        return HashedPin(
            hashBase64 = Base64.encodeToString(wrapped, Base64.NO_WRAP),
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        )
    }

    fun verifyPin(pin: String, storedHashBase64: String, storedSaltBase64: String): Boolean {
        if (storedHashBase64.isBlank() || storedSaltBase64.isBlank()) return false
        return runCatching {
            val salt = Base64.decode(storedSaltBase64, Base64.NO_WRAP)
            val storedBlob = Base64.decode(storedHashBase64, Base64.NO_WRAP)
            val expectedHash = tryDecryptWithKeystore(storedBlob)
            val candidateHash = deriveKey(pin.toCharArray(), salt)
            val equal = MessageDigest.isEqual(expectedHash, candidateHash)
            expectedHash.fill(0)
            candidateHash.fill(0)
            equal
        }.getOrDefault(false)
    }

    /**
     * Progressive lockout delay in milliseconds:
     * 1-2 failures: no delay
     * 3 failures: 15s
     * 4 failures: 30s
     * 5 failures: 60s
     * 6+ failures: 5m
     */
    fun computeLockoutDurationMs(failedAttempts: Int): Long = when {
        failedAttempts < 3 -> 0L
        failedAttempts == 3 -> 15_000L
        failedAttempts == 4 -> 30_000L
        failedAttempts == 5 -> 60_000L
        else -> 5 * 60_000L
    }

    private fun deriveKey(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private fun tryEncryptWithKeystore(plain: ByteArray): ByteArray {
        val key = getOrCreateKeystoreKey() ?: return plain
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherText = cipher.doFinal(plain)
            // Prefix 0x01 marker + 1-byte IV len + IV + ciphertext
            ByteArray(2 + iv.size + cipherText.size).also { out ->
                out[0] = 0x01
                out[1] = iv.size.toByte()
                System.arraycopy(iv, 0, out, 2, iv.size)
                System.arraycopy(cipherText, 0, out, 2 + iv.size, cipherText.size)
            }
        }.getOrDefault(plain)
    }

    private fun tryDecryptWithKeystore(blob: ByteArray): ByteArray {
        if (blob.size > 2 && blob[0] == 0x01.toByte()) {
            val key = getOrCreateKeystoreKey() ?: return blob
            val ivLen = blob[1].toInt() and 0xFF
            if (blob.size > 2 + ivLen) {
                val iv = blob.copyOfRange(2, 2 + ivLen)
                val cipherText = blob.copyOfRange(2 + ivLen, blob.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                return cipher.doFinal(cipherText)
            }
        }
        return blob
    }

    private fun getOrCreateKeystoreKey(): SecretKey? = runCatching {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        if (keyStore.containsAlias(KEYSTORE_ALIAS)) {
            keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        } else {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEYSTORE_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            generator.generateKey()
        }
    }.getOrNull()
}
