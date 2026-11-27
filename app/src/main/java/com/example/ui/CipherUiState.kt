package com.example.ui

import com.example.crypto.CodeLanguage

enum class CipherTab {
    ENCRYPT,
    DECRYPT,
    WEB_PORTAL
}

sealed interface DecryptResult {
    data object Idle : DecryptResult
    data object Decrypting : DecryptResult
    data class Success(
        val plaintext: String,
        val detectedLanguage: CodeLanguage
    ) : DecryptResult
    data class Error(val isFormatError: Boolean) : DecryptResult
}

data class WebPayloadRequest(
    val code: String,
    val passphrase: String,
    val requestId: Long
)

data class CipherUiState(
    val activeTab: CipherTab = CipherTab.ENCRYPT,
    val darkTheme: Boolean = true,

    // Encrypt state
    val plaintextInput: String = "",
    val useCustomPassphrase: Boolean = false,
    val encryptPassphrase: String = "",
    val isEncrypting: Boolean = false,
    val encryptErrorPassphraseRequired: Boolean = false,
    val encryptedByteCount: Int = 0,
    val encryptedOutputs: Map<CodeLanguage, String> = emptyMap(),
    val selectedLanguageFilter: CodeLanguage? = null,
    val lastEncryptedWithPassphrase: String = "",

    // Decrypt state
    val decryptInput: String = "",
    val decryptDetectedLanguage: CodeLanguage? = null,
    val decryptPassphrase: String = "",
    val decryptResult: DecryptResult = DecryptResult.Idle,

    // Web portal handoff state
    val pendingWebPayload: WebPayloadRequest? = null
)
