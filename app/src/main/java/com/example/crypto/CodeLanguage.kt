package com.example.crypto

import androidx.annotation.StringRes
import com.example.R

enum class CodeLanguage(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val descRes: Int,
    val badge: String
) {
    VAULT_TOKEN(
        id = "vault_token",
        nameRes = R.string.lang_base64_name,
        descRes = R.string.lang_base64_desc,
        badge = "CL1"
    ),
    MORSE(
        id = "morse",
        nameRes = R.string.lang_morse_name,
        descRes = R.string.lang_morse_desc,
        badge = "·−"
    ),
    BINARY(
        id = "binary",
        nameRes = R.string.lang_binary_name,
        descRes = R.string.lang_binary_desc,
        badge = "01"
    ),
    HEX(
        id = "hex",
        nameRes = R.string.lang_hex_name,
        descRes = R.string.lang_hex_desc,
        badge = "0x"
    ),
    EMOJI(
        id = "emoji",
        nameRes = R.string.lang_emoji_name,
        descRes = R.string.lang_emoji_desc,
        badge = "◈"
    ),
    RUNIC(
        id = "runic",
        nameRes = R.string.lang_runic_name,
        descRes = R.string.lang_runic_desc,
        badge = "ᚠᚲ"
    )
}
