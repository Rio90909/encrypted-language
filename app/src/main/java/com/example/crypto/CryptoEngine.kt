package com.example.crypto

import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographically authentic AES-256-GCM encryption engine using RFC 2898
 * PBKDF2-HMAC-SHA256 key derivation. Byte-for-byte compatible with the
 * bundled HTML5 Web Crypto API (SubtleCrypto) companion web decoder.
 *
 * Envelope binary layout:
 * [0]       : Version byte (0x01)
 * [1..16]   : 16-byte random PBKDF2 salt
 * [17..28]  : 12-byte random AES-GCM IV
 * [29..end] : AES-256-GCM ciphertext + 16-byte authentication tag
 */
object CryptoEngine {

    const val VERSION_BYTE: Byte = 0x01
    private const val SALT_LENGTH = 16
    private const val IV_LENGTH = 12
    private const val GCM_TAG_BITS = 128
    private const val KEY_LENGTH_BYTES = 32
    private const val PBKDF2_ITERATIONS = 100_000

    private const val APP_VAULT_SECRET = "CipherLoom::v1::ObsidianVault::2026"
    private const val CUSTOM_KEY_PREFIX = "CipherLoom::v1::User::"

    private val secureRandom = SecureRandom()

    fun encrypt(plaintext: String, customPassphrase: String? = null): ByteArray {
        val secret = resolveSecretMaterial(customPassphrase)
        val salt = ByteArray(SALT_LENGTH).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_LENGTH).also { secureRandom.nextBytes(it) }
        val keyBytes = pbkdf2HmacSha256(
            password = secret.toByteArray(StandardCharsets.UTF_8),
            salt = salt,
            iterations = PBKDF2_ITERATIONS,
            dkLen = KEY_LENGTH_BYTES
        )

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val gcmSpec = GCMParameterSpec(GCM_TAG_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)

        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))

        val envelope = ByteArray(1 + SALT_LENGTH + IV_LENGTH + ciphertext.size)
        envelope[0] = VERSION_BYTE
        System.arraycopy(salt, 0, envelope, 1, SALT_LENGTH)
        System.arraycopy(iv, 0, envelope, 1 + SALT_LENGTH, IV_LENGTH)
        System.arraycopy(ciphertext, 0, envelope, 1 + SALT_LENGTH + IV_LENGTH, ciphertext.size)
        return envelope
    }

    fun decrypt(envelope: ByteArray, customPassphrase: String? = null): String {
        val minLength = 1 + SALT_LENGTH + IV_LENGTH + (GCM_TAG_BITS / 8)
        require(envelope.size >= minLength) { "Encrypted payload is incomplete." }
        require(envelope[0] == VERSION_BYTE) { "Unsupported cipher version." }

        val salt = envelope.copyOfRange(1, 1 + SALT_LENGTH)
        val iv = envelope.copyOfRange(1 + SALT_LENGTH, 1 + SALT_LENGTH + IV_LENGTH)
        val ciphertext = envelope.copyOfRange(1 + SALT_LENGTH + IV_LENGTH, envelope.size)

        val secret = resolveSecretMaterial(customPassphrase)
        val keyBytes = pbkdf2HmacSha256(
            password = secret.toByteArray(StandardCharsets.UTF_8),
            salt = salt,
            iterations = PBKDF2_ITERATIONS,
            dkLen = KEY_LENGTH_BYTES
        )

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val gcmSpec = GCMParameterSpec(GCM_TAG_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)

        val plaintextBytes = cipher.doFinal(ciphertext)
        return String(plaintextBytes, StandardCharsets.UTF_8)
    }

    private fun resolveSecretMaterial(customPassphrase: String?): String {
        val trimmed = customPassphrase?.trim().orEmpty()
        return if (trimmed.isEmpty()) APP_VAULT_SECRET else CUSTOM_KEY_PREFIX + trimmed
    }

    /**
     * Pure RFC 2898 PBKDF2-HMAC-SHA256 implementation using standard JCA HmacSHA256.
     * Guarantees consistent behavior across API 24+, JVM tests, and Web Crypto SubtleCrypto.
     */
    internal fun pbkdf2HmacSha256(
        password: ByteArray,
        salt: ByteArray,
        iterations: Int,
        dkLen: Int
    ): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))
        val hLen = mac.macLength
        val blockCount = (dkLen + hLen - 1) / hLen
        val output = ByteArray(blockCount * hLen)

        val saltWithIndex = ByteArray(salt.size + 4)
        System.arraycopy(salt, 0, saltWithIndex, 0, salt.size)

        for (block in 1..blockCount) {
            saltWithIndex[salt.size] = ((block ushr 24) and 0xFF).toByte()
            saltWithIndex[salt.size + 1] = ((block ushr 16) and 0xFF).toByte()
            saltWithIndex[salt.size + 2] = ((block ushr 8) and 0xFF).toByte()
            saltWithIndex[salt.size + 3] = (block and 0xFF).toByte()

            var u = mac.doFinal(saltWithIndex)
            val t = u.copyOf()
            for (i in 2..iterations) {
                u = mac.doFinal(u)
                for (j in t.indices) {
                    t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
                }
            }
            System.arraycopy(t, 0, output, (block - 1) * hLen, hLen)
        }

        return output.copyOf(dkLen)
    }
}
