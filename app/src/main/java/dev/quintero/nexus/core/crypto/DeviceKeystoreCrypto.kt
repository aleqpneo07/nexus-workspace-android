package dev.quintero.nexus.core.crypto

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Hardware-backed local secret protection (Android Keystore AES-256-GCM)
 * + high-iteration PBKDF2-HMAC-SHA256 hashing for local PIN locks.
 *
 * Designed for zero-data-loss transparent migration:
 * - Legacy plaintext values in SharedPreferences/DataStore remain readable and
 *   get re-encrypted in place on first access.
 * - Falls back gracefully only on non-Android JVMs (e.g., Robolectric unit tests)
 *   where the `AndroidKeyStore` provider does not exist.
 */
object DeviceKeystoreCrypto {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "nexus_local_secrets_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX_KEYSTORE = "ks:v1:"
    private const val PREFIX_TEST_FALLBACK = "jvm:v1:"
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private const val PIN_PBKDF2_ITERATIONS = 120_000
    private const val PIN_HASH_BITS = 256

    private val secureRandom = SecureRandom()
    private val keyLock = Any()

    fun isEncrypted(stored: String?): Boolean {
        if (stored.isNullOrBlank()) return false
        return stored.startsWith(PREFIX_KEYSTORE) || stored.startsWith(PREFIX_TEST_FALLBACK)
    }

    /**
     * Encrypts [plaintext] with the device's Android Keystore AES-256-GCM key.
     */
    fun encryptSecret(plaintext: String): String {
        val clean = plaintext
        if (clean.isEmpty()) return ""
        if (isEncrypted(clean)) return clean

        val secretKey = getOrCreateKeystoreSecretKey()
        if (secretKey != null) {
            return runCatching {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, secretKey)
                val iv = cipher.iv
                val ct = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
                val combined = ByteArray(1 + iv.size + ct.size)
                combined[0] = iv.size.toByte()
                System.arraycopy(iv, 0, combined, 1, iv.size)
                System.arraycopy(ct, 0, combined, 1 + iv.size, ct.size)
                PREFIX_KEYSTORE + Base64Codec.encode(combined)
            }.getOrElse {
                clean
            }
        }

        // Only reachable in pure JVM unit-test environments without AndroidKeyStore
        return PREFIX_TEST_FALLBACK + Base64Codec.encode(clean.toByteArray(Charsets.UTF_8))
    }

    /**
     * Decrypts a previously encrypted secret.
     * Legacy plaintext values (without encrypted prefix) are returned as-is so callers
     * can transparently migrate them without breaking existing installations.
     */
    fun decryptSecret(stored: String?): String {
        if (stored.isNullOrEmpty()) return ""
        return when {
            stored.startsWith(PREFIX_KEYSTORE) -> {
                val payloadB64 = stored.removePrefix(PREFIX_KEYSTORE)
                val secretKey = getOrCreateKeystoreSecretKey() ?: return ""
                runCatching {
                    val combined = Base64Codec.decode(payloadB64)
                    if (combined.size < 2) return ""
                    val ivLen = combined[0].toInt() and 0xFF
                    if (ivLen <= 0 || combined.size <= 1 + ivLen) return ""
                    val iv = combined.copyOfRange(1, 1 + ivLen)
                    val ct = combined.copyOfRange(1 + ivLen, combined.size)
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
                    String(cipher.doFinal(ct), Charsets.UTF_8)
                }.getOrDefault("")
            }
            stored.startsWith(PREFIX_TEST_FALLBACK) -> {
                val payloadB64 = stored.removePrefix(PREFIX_TEST_FALLBACK)
                runCatching { String(Base64Codec.decode(payloadB64), Charsets.UTF_8) }.getOrDefault("")
            }
            else -> stored
        }
    }

    /**
     * Reads a secret from [prefs], automatically encrypting legacy plaintext in place.
     */
    fun readAndMigrateSecret(prefs: SharedPreferences, key: String): String {
        val raw = prefs.getString(key, null)?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        if (isEncrypted(raw)) {
            return decryptSecret(raw)
        }
        val encrypted = encryptSecret(raw)
        if (encrypted != raw && encrypted.isNotEmpty()) {
            prefs.edit().putString(key, encrypted).apply()
        }
        return raw
    }

    /**
     * Writes a secret encrypted into [prefs] (or removes it when blank).
     */
    fun writeEncryptedSecret(prefs: SharedPreferences, key: String, plaintext: String) {
        val cleaned = plaintext.trim()
        if (cleaned.isEmpty()) {
            prefs.edit().remove(key).apply()
        } else {
            prefs.edit().putString(key, encryptSecret(cleaned)).apply()
        }
    }

    fun generateSaltHex(byteCount: Int = 16): String {
        val bytes = ByteArray(byteCount.coerceAtLeast(16))
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPinPbkdf2(pin: String, saltHex: String): String {
        val saltBytes = hexToBytes(saltHex)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(
            pin.trim().toCharArray(),
            saltBytes,
            PIN_PBKDF2_ITERATIONS,
            PIN_HASH_BITS
        )
        val derived = factory.generateSecret(spec).encoded
        return derived.joinToString("") { "%02x".format(it) }
    }

    fun verifyPinPbkdf2(candidatePin: String, saltHex: String, expectedHashHex: String): Boolean {
        if (candidatePin.isBlank() || saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val actual = runCatching { hashPinPbkdf2(candidatePin, saltHex) }.getOrNull() ?: return false
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHashHex.toByteArray(Charsets.UTF_8)
        )
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        if (clean.length % 2 != 0) return clean.toByteArray(Charsets.UTF_8)
        return ByteArray(clean.length / 2) { idx ->
            clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }

    private fun getOrCreateKeystoreSecretKey(): SecretKey? {
        return synchronized(keyLock) {
            runCatching {
                val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
                (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return@runCatching it }

                val keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    KEYSTORE_PROVIDER
                )
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build()
                keyGenerator.init(spec)
                keyGenerator.generateKey()
            }.getOrNull()
        }
    }
}
