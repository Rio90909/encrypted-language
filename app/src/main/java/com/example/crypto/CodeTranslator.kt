package com.example.crypto

/**
 * Lossless bidirectional translator between raw AES-GCM encrypted envelopes and
 * 6 visually distinct secret code languages, with automatic language detection.
 */
object CodeTranslator {

    private const val VAULT_PREFIX = "CL1:"
    private val HEX_CHARS = "0123456789ABCDEF".toCharArray()
    private val RUNIC_ALPHABET = charArrayOf(
        'ᚠ', 'ᚢ', 'ᚦ', 'ᚨ', 'ᚱ', 'ᚲ', 'ᚷ', 'ᚹ',
        'ᚺ', 'ᚾ', 'ᛁ', 'ᛃ', 'ᛇ', 'ᛈ', 'ᛉ', 'ᛊ'
    )
    private val RUNIC_TO_NIBBLE: Map<Char, Int> = RUNIC_ALPHABET.withIndex().associate { (i, c) -> c to i }

    private val HEX_TO_MORSE: Map<Char, String> = mapOf(
        '0' to "-----",
        '1' to ".----",
        '2' to "..---",
        '3' to "...--",
        '4' to "....-",
        '5' to ".....",
        '6' to "-....",
        '7' to "--...",
        '8' to "---..",
        '9' to "----.",
        'A' to ".-",
        'B' to "-...",
        'C' to "-.-.",
        'D' to "-..",
        'E' to ".",
        'F' to "..-."
    )
    private val MORSE_TO_HEX: Map<String, Char> = HEX_TO_MORSE.entries.associate { (k, v) -> v to k }

    /**
     * 256 unique single-codepoint Unicode emojis (strictly no ZWJ or variation selectors)
     * so both Kotlin and JavaScript Array.from() map each byte 0..255 with 100% fidelity.
     */
    val EMOJI_ALPHABET: List<Int> = listOf(
        // 0..31 Celestial & Nature
        0x1F300, 0x1F301, 0x1F302, 0x1F303, 0x1F304, 0x1F305, 0x1F306, 0x1F307,
        0x1F308, 0x1F309, 0x1F30A, 0x1F30B, 0x1F30C, 0x1F30D, 0x1F30E, 0x1F30F,
        0x1F310, 0x1F311, 0x1F312, 0x1F313, 0x1F314, 0x1F315, 0x1F316, 0x1F317,
        0x1F318, 0x1F319, 0x1F31A, 0x1F31B, 0x1F31C, 0x1F31D, 0x1F31E, 0x1F31F,
        // 32..63 Flora & Harvest
        0x1F330, 0x1F331, 0x1F332, 0x1F333, 0x1F334, 0x1F335, 0x1F337, 0x1F338,
        0x1F339, 0x1F33A, 0x1F33B, 0x1F33C, 0x1F33D, 0x1F33E, 0x1F33F, 0x1F340,
        0x1F341, 0x1F342, 0x1F343, 0x1F344, 0x1F345, 0x1F346, 0x1F347, 0x1F348,
        0x1F349, 0x1F34A, 0x1F34B, 0x1F34C, 0x1F34D, 0x1F34E, 0x1F34F, 0x1F350,
        // 64..95 Cuisine & Treats
        0x1F351, 0x1F352, 0x1F353, 0x1F354, 0x1F355, 0x1F356, 0x1F357, 0x1F358,
        0x1F359, 0x1F35A, 0x1F35B, 0x1F35C, 0x1F35D, 0x1F35E, 0x1F35F, 0x1F360,
        0x1F361, 0x1F362, 0x1F363, 0x1F364, 0x1F365, 0x1F366, 0x1F367, 0x1F368,
        0x1F369, 0x1F36A, 0x1F36B, 0x1F36C, 0x1F36D, 0x1F36E, 0x1F36F, 0x1F370,
        // 96..127 Arts, Sport & Objects
        0x1F380, 0x1F381, 0x1F382, 0x1F383, 0x1F384, 0x1F385, 0x1F386, 0x1F387,
        0x1F388, 0x1F389, 0x1F38A, 0x1F38B, 0x1F38C, 0x1F38D, 0x1F38E, 0x1F38F,
        0x1F390, 0x1F391, 0x1F392, 0x1F393, 0x1F3A0, 0x1F3A1, 0x1F3A2, 0x1F3A3,
        0x1F3A4, 0x1F3A5, 0x1F3A6, 0x1F3A7, 0x1F3A8, 0x1F3A9, 0x1F3AA, 0x1F3AB,
        // 128..159 Creatures
        0x1F400, 0x1F401, 0x1F402, 0x1F403, 0x1F404, 0x1F405, 0x1F406, 0x1F407,
        0x1F408, 0x1F409, 0x1F40A, 0x1F40B, 0x1F40C, 0x1F40D, 0x1F40E, 0x1F40F,
        0x1F410, 0x1F411, 0x1F412, 0x1F413, 0x1F414, 0x1F415, 0x1F416, 0x1F417,
        0x1F418, 0x1F419, 0x1F41A, 0x1F41B, 0x1F41C, 0x1F41D, 0x1F41E, 0x1F41F,
        // 160..191 Marine & Wild
        0x1F420, 0x1F421, 0x1F422, 0x1F423, 0x1F424, 0x1F425, 0x1F426, 0x1F427,
        0x1F428, 0x1F429, 0x1F42A, 0x1F42B, 0x1F42C, 0x1F42D, 0x1F42E, 0x1F42F,
        0x1F430, 0x1F431, 0x1F432, 0x1F433, 0x1F434, 0x1F435, 0x1F436, 0x1F437,
        0x1F438, 0x1F439, 0x1F43A, 0x1F43B, 0x1F43C, 0x1F43D, 0x1F43E, 0x1F440,
        // 192..223 Artifacts & Gems
        0x1F48E, 0x1F48F, 0x1F490, 0x1F491, 0x1F492, 0x1F493, 0x1F494, 0x1F495,
        0x1F496, 0x1F497, 0x1F498, 0x1F499, 0x1F49A, 0x1F49B, 0x1F49C, 0x1F49D,
        0x1F4A0, 0x1F4A1, 0x1F4A2, 0x1F4A3, 0x1F4A4, 0x1F4A5, 0x1F4A6, 0x1F4A7,
        0x1F4A8, 0x1F4A9, 0x1F4AA, 0x1F4AB, 0x1F4AC, 0x1F4AD, 0x1F4AE, 0x1F4AF,
        // 224..255 Tech, Locks & Space
        0x1F50D, 0x1F50E, 0x1F50F, 0x1F510, 0x1F511, 0x1F512, 0x1F513, 0x1F514,
        0x1F515, 0x1F516, 0x1F517, 0x1F518, 0x1F525, 0x1F526, 0x1F527, 0x1F528,
        0x1F529, 0x1F52A, 0x1F52B, 0x1F52C, 0x1F52D, 0x1F52E, 0x1F52F, 0x1F680,
        0x1F681, 0x1F682, 0x1F683, 0x1F684, 0x1F685, 0x1F686, 0x1F687, 0x1F688
    )

    private val EMOJI_TO_BYTE: Map<Int, Int> = EMOJI_ALPHABET.withIndex().associate { (i, cp) -> cp to i }

    fun encode(bytes: ByteArray, language: CodeLanguage): String = when (language) {
        CodeLanguage.VAULT_TOKEN -> encodeVaultToken(bytes)
        CodeLanguage.MORSE -> encodeMorse(bytes)
        CodeLanguage.BINARY -> encodeBinary(bytes)
        CodeLanguage.HEX -> encodeHex(bytes)
        CodeLanguage.EMOJI -> encodeEmoji(bytes)
        CodeLanguage.RUNIC -> encodeRunic(bytes)
    }

    fun encodeAll(bytes: ByteArray): Map<CodeLanguage, String> =
        CodeLanguage.entries.associateWith { encode(bytes, it) }

    fun detectLanguage(input: String): CodeLanguage? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.startsWith(VAULT_PREFIX, ignoreCase = false)) {
            return CodeLanguage.VAULT_TOKEN
        }

        // Check Runic
        val nonWs = trimmed.filterNot { it.isWhitespace() }
        if (nonWs.isNotEmpty() && nonWs.all { it in RUNIC_TO_NIBBLE }) {
            return CodeLanguage.RUNIC
        }

        // Check Emoji
        val emojiCodePoints = extractNonWhitespaceCodePoints(trimmed)
        if (emojiCodePoints.isNotEmpty() && emojiCodePoints.all { it in EMOJI_TO_BYTE }) {
            return CodeLanguage.EMOJI
        }

        // Check Binary (only 0, 1, whitespace, length multiple of 8)
        if (nonWs.isNotEmpty() && nonWs.all { it == '0' || it == '1' } && nonWs.length >= 8) {
            return CodeLanguage.BINARY
        }

        // Check Morse (., -, /, ·, •, −, —, whitespace)
        val morseChars = setOf('.', '-', '/', '·', '•', '−', '—')
        if (nonWs.isNotEmpty() && nonWs.all { it in morseChars }) {
            return CodeLanguage.MORSE
        }

        // Check Hex (0-9, A-F, optional 0x prefix, whitespace)
        val cleanedHex = trimmed.removePrefix("0x").removePrefix("0X").filterNot { it.isWhitespace() }
        if (cleanedHex.length >= 2 && cleanedHex.length % 2 == 0 && cleanedHex.all { it.isDigit() || it.uppercaseChar() in 'A'..'F' }) {
            return CodeLanguage.HEX
        }

        // Fallback: raw URL-safe Base64 token without prefix
        if (nonWs.length >= 40 && nonWs.all { it.isLetterOrDigit() || it == '-' || it == '_' || it == '=' }) {
            return CodeLanguage.VAULT_TOKEN
        }

        return null
    }

    fun decode(input: String, language: CodeLanguage? = null): Pair<CodeLanguage, ByteArray> {
        val detected = language ?: detectLanguage(input)
            ?: throw IllegalArgumentException("Unrecognized cipher language format.")
        val bytes = when (detected) {
            CodeLanguage.VAULT_TOKEN -> decodeVaultToken(input)
            CodeLanguage.MORSE -> decodeMorse(input)
            CodeLanguage.BINARY -> decodeBinary(input)
            CodeLanguage.HEX -> decodeHex(input)
            CodeLanguage.EMOJI -> decodeEmoji(input)
            CodeLanguage.RUNIC -> decodeRunic(input)
        }
        return detected to bytes
    }

    private val BASE64URL_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".toCharArray()

    private val BASE64URL_DECODE_TABLE = IntArray(128) { -1 }.apply {
        BASE64URL_ALPHABET.forEachIndexed { idx, ch -> this[ch.code] = idx }
        this['+'.code] = 62
        this['/'.code] = 63
    }

    private fun encodeVaultToken(bytes: ByteArray): String {
        val sb = StringBuilder(VAULT_PREFIX.length + ((bytes.size + 2) / 3) * 4)
        sb.append(VAULT_PREFIX)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

            sb.append(BASE64URL_ALPHABET[b0 ushr 2])
            sb.append(BASE64URL_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasB1) {
                sb.append(BASE64URL_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            }
            if (hasB2) {
                sb.append(BASE64URL_ALPHABET[b2 and 0x3F])
            }
            i += 3
        }
        return sb.toString()
    }

    private fun decodeVaultToken(input: String): ByteArray {
        val cleaned = input.trim()
            .removePrefix(VAULT_PREFIX)
            .filterNot { it.isWhitespace() || it == '=' }
        require(cleaned.isNotEmpty() && cleaned.length % 4 != 1) { "Invalid Vault Token Base64 length." }

        val outLen = (cleaned.length * 3) / 4
        val out = ByteArray(outLen)
        var inIdx = 0
        var outIdx = 0
        while (inIdx < cleaned.length) {
            val c0 = decodeB64Char(cleaned[inIdx])
            val c1 = decodeB64Char(cleaned[inIdx + 1])
            val hasC2 = inIdx + 2 < cleaned.length
            val hasC3 = inIdx + 3 < cleaned.length
            val c2 = if (hasC2) decodeB64Char(cleaned[inIdx + 2]) else 0
            val c3 = if (hasC3) decodeB64Char(cleaned[inIdx + 3]) else 0

            out[outIdx++] = ((c0 shl 2) or (c1 ushr 4)).toByte()
            if (hasC2 && outIdx < outLen) {
                out[outIdx++] = (((c1 and 0x0F) shl 4) or (c2 ushr 2)).toByte()
            }
            if (hasC3 && outIdx < outLen) {
                out[outIdx++] = (((c2 and 0x03) shl 6) or c3).toByte()
            }
            inIdx += 4
        }
        return out
    }

    private fun decodeB64Char(ch: Char): Int {
        val code = ch.code
        val value = if (code in 0..127) BASE64URL_DECODE_TABLE[code] else -1
        require(value >= 0) { "Invalid Vault Token character: $ch" }
        return value
    }

    private fun encodeHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 3)
        bytes.forEachIndexed { index, b ->
            val v = b.toInt() and 0xFF
            sb.append(HEX_CHARS[v ushr 4])
            sb.append(HEX_CHARS[v and 0x0F])
            if (index < bytes.lastIndex) sb.append(' ')
        }
        return sb.toString()
    }

    private fun decodeHex(input: String): ByteArray {
        val cleaned = input.trim().removePrefix("0x").removePrefix("0X").filterNot { it.isWhitespace() }.uppercase()
        require(cleaned.length % 2 == 0 && cleaned.isNotEmpty()) { "Invalid hexadecimal length." }
        return ByteArray(cleaned.length / 2) { i ->
            val hi = Character.digit(cleaned[i * 2], 16)
            val lo = Character.digit(cleaned[i * 2 + 1], 16)
            require(hi >= 0 && lo >= 0) { "Invalid hexadecimal digit." }
            ((hi shl 4) or lo).toByte()
        }
    }

    private fun encodeBinary(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 9)
        bytes.forEachIndexed { index, b ->
            val v = b.toInt() and 0xFF
            for (bit in 7 downTo 0) {
                sb.append(if (((v ushr bit) and 1) == 1) '1' else '0')
            }
            if (index < bytes.lastIndex) sb.append(' ')
        }
        return sb.toString()
    }

    private fun decodeBinary(input: String): ByteArray {
        val bits = input.filterNot { it.isWhitespace() }
        require(bits.isNotEmpty() && bits.length % 8 == 0) { "Binary stream must be a multiple of 8 bits." }
        return ByteArray(bits.length / 8) { byteIndex ->
            var value = 0
            for (bit in 0 until 8) {
                val ch = bits[byteIndex * 8 + bit]
                require(ch == '0' || ch == '1') { "Invalid binary bit." }
                value = (value shl 1) or (if (ch == '1') 1 else 0)
            }
            value.toByte()
        }
    }

    private fun encodeMorse(bytes: ByteArray): String {
        val tokens = ArrayList<String>(bytes.size * 2)
        bytes.forEachIndexed { idx, b ->
            val v = b.toInt() and 0xFF
            val hi = HEX_CHARS[v ushr 4]
            val lo = HEX_CHARS[v and 0x0F]
            tokens.add(HEX_TO_MORSE.getValue(hi))
            tokens.add(HEX_TO_MORSE.getValue(lo))
            if ((idx + 1) % 4 == 0 && idx < bytes.lastIndex) {
                tokens.add("/")
            }
        }
        return tokens.joinToString(" ")
    }

    private fun decodeMorse(input: String): ByteArray {
        val normalized = input
            .replace('·', '.')
            .replace('•', '.')
            .replace('−', '-')
            .replace('—', '-')
            .replace("/", " ")
            .trim()
        val tokens = normalized.split(Regex("\\s+")).filter { it.isNotEmpty() }
        require(tokens.isNotEmpty() && tokens.size % 2 == 0) { "Incomplete Morse cipher sequence." }
        val hexBuilder = StringBuilder(tokens.size)
        for (token in tokens) {
            val hexChar = MORSE_TO_HEX[token]
                ?: throw IllegalArgumentException("Unknown Morse code symbol: $token")
            hexBuilder.append(hexChar)
        }
        return decodeHex(hexBuilder.toString())
    }

    private fun encodeEmoji(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        bytes.forEachIndexed { idx, b ->
            val cp = EMOJI_ALPHABET[b.toInt() and 0xFF]
            sb.appendCodePoint(cp)
            if ((idx + 1) % 8 == 0 && idx < bytes.lastIndex) {
                sb.append(' ')
            }
        }
        return sb.toString()
    }

    private fun decodeEmoji(input: String): ByteArray {
        val codePoints = extractNonWhitespaceCodePoints(input)
        require(codePoints.isNotEmpty()) { "Empty Emoji cipher." }
        return ByteArray(codePoints.size) { i ->
            val byteVal = EMOJI_TO_BYTE[codePoints[i]]
                ?: throw IllegalArgumentException("Unrecognized emoji glyph in cipher.")
            byteVal.toByte()
        }
    }

    private fun encodeRunic(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2 + bytes.size / 2)
        bytes.forEachIndexed { idx, b ->
            val v = b.toInt() and 0xFF
            sb.append(RUNIC_ALPHABET[v ushr 4])
            sb.append(RUNIC_ALPHABET[v and 0x0F])
            if ((idx + 1) % 2 == 0 && idx < bytes.lastIndex) {
                sb.append(' ')
            }
        }
        return sb.toString()
    }

    private fun decodeRunic(input: String): ByteArray {
        val runes = input.filterNot { it.isWhitespace() }
        require(runes.isNotEmpty() && runes.length % 2 == 0) { "Incomplete Runic cipher." }
        return ByteArray(runes.length / 2) { i ->
            val hi = RUNIC_TO_NIBBLE[runes[i * 2]]
                ?: throw IllegalArgumentException("Invalid rune character.")
            val lo = RUNIC_TO_NIBBLE[runes[i * 2 + 1]]
                ?: throw IllegalArgumentException("Invalid rune character.")
            ((hi shl 4) or lo).toByte()
        }
    }

    private fun extractNonWhitespaceCodePoints(text: String): List<Int> {
        val result = ArrayList<Int>()
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            if (!Character.isWhitespace(cp)) {
                result.add(cp)
            }
            i += Character.charCount(cp)
        }
        return result
    }
}
