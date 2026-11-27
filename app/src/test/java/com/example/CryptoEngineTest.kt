package com.example

import com.example.crypto.CodeLanguage
import com.example.crypto.CodeTranslator
import com.example.crypto.CryptoEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CryptoEngineTest {

    @Test
    fun roundTripAllSixCodeLanguages_withAppVaultKey() {
        val original = "Hello, how are you? Meet at 19:30 🔐✨"
        val envelope = CryptoEngine.encrypt(original, customPassphrase = null)
        val encodedMap = CodeTranslator.encodeAll(envelope)

        assertEquals(6, encodedMap.size)

        for ((language, encoded) in encodedMap) {
            val detected = CodeTranslator.detectLanguage(encoded)
            assertEquals("Failed to auto-detect $language", language, detected)

            val (decodedLang, decodedBytes) = CodeTranslator.decode(encoded)
            assertEquals(language, decodedLang)
            assertTrue("Decoded bytes mismatch for $language", envelope.contentEquals(decodedBytes))

            val decrypted = CryptoEngine.decrypt(decodedBytes, customPassphrase = null)
            assertEquals("Decrypted plaintext mismatch for $language", original, decrypted)
        }
    }

    @Test
    fun roundTripAllSixCodeLanguages_withCustomPassphrase() {
        val original = "Top secret coordinates: 37.7749° N, 122.4194° W"
        val passphrase = "obsidian-emerald-falcon"
        val envelope = CryptoEngine.encrypt(original, customPassphrase = passphrase)

        for (language in CodeLanguage.entries) {
            val encoded = CodeTranslator.encode(envelope, language)
            val (_, decodedBytes) = CodeTranslator.decode(encoded)
            val decrypted = CryptoEngine.decrypt(decodedBytes, customPassphrase = passphrase)
            assertEquals(original, decrypted)
        }
    }

    @Test
    fun encryptProducesUniqueCiphertextEachTime() {
        val msg = "Hello, how are you?"
        val first = CodeTranslator.encode(CryptoEngine.encrypt(msg), CodeLanguage.VAULT_TOKEN)
        val second = CodeTranslator.encode(CryptoEngine.encrypt(msg), CodeLanguage.VAULT_TOKEN)
        assertNotEquals(first, second)
    }

    @Test
    fun wrongPassphraseOrTamperedPayloadFailsAuthentication() {
        val envelope = CryptoEngine.encrypt("Secret message", customPassphrase = "correct-key")
        try {
            CryptoEngine.decrypt(envelope, customPassphrase = "wrong-key")
            fail("Expected decryption to fail with wrong passphrase")
        } catch (_: Exception) {
            // Expected AEADBadTagException
        }

        val tampered = envelope.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        try {
            CryptoEngine.decrypt(tampered, customPassphrase = "correct-key")
            fail("Expected decryption to fail on tampered ciphertext")
        } catch (_: Exception) {
            // Expected AEADBadTagException
        }
    }

    @Test
    fun emojiAlphabetHas256UniqueCodePoints() {
        assertEquals(256, CodeTranslator.EMOJI_ALPHABET.size)
        assertEquals(256, CodeTranslator.EMOJI_ALPHABET.toSet().size)
    }
}
