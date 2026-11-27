package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.crypto.CodeLanguage
import com.example.crypto.CodeTranslator
import com.example.crypto.CryptoEngine
import com.example.data.CipherPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CipherViewModel(
    private val preferencesRepository: CipherPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CipherUiState())
    val uiState: StateFlow<CipherUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        darkTheme = prefs.darkTheme,
                        useCustomPassphrase = prefs.useCustomPassphrase
                    )
                }
            }
        }
    }

    fun selectTab(tab: CipherTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleDarkTheme() {
        val next = !_uiState.value.darkTheme
        _uiState.update { it.copy(darkTheme = next) }
        viewModelScope.launch {
            preferencesRepository.setDarkTheme(next)
        }
    }

    fun onPlaintextChange(text: String) {
        _uiState.update {
            it.copy(
                plaintextInput = text,
                encryptErrorPassphraseRequired = false
            )
        }
    }

    fun clearPlaintext() {
        _uiState.update {
            it.copy(
                plaintextInput = "",
                encryptedOutputs = emptyMap(),
                encryptedByteCount = 0,
                encryptErrorPassphraseRequired = false
            )
        }
    }

    fun setUseCustomPassphrase(useCustom: Boolean) {
        _uiState.update {
            it.copy(
                useCustomPassphrase = useCustom,
                encryptErrorPassphraseRequired = false
            )
        }
        viewModelScope.launch {
            preferencesRepository.setUseCustomPassphrase(useCustom)
        }
    }

    fun onEncryptPassphraseChange(passphrase: String) {
        _uiState.update {
            it.copy(
                encryptPassphrase = passphrase,
                encryptErrorPassphraseRequired = false
            )
        }
    }

    fun selectLanguageFilter(language: CodeLanguage?) {
        _uiState.update { it.copy(selectedLanguageFilter = language) }
    }

    fun encryptMessage() {
        val current = _uiState.value
        val text = current.plaintextInput
        if (text.isBlank()) return

        if (current.useCustomPassphrase && current.encryptPassphrase.isBlank()) {
            _uiState.update { it.copy(encryptErrorPassphraseRequired = true) }
            return
        }

        val passphrase = if (current.useCustomPassphrase) current.encryptPassphrase.trim() else null

        viewModelScope.launch {
            _uiState.update { it.copy(isEncrypting = true, encryptErrorPassphraseRequired = false) }
            val result = withContext(Dispatchers.Default) {
                val envelope = CryptoEngine.encrypt(text, passphrase)
                val translations = CodeTranslator.encodeAll(envelope)
                envelope.size to translations
            }
            _uiState.update {
                it.copy(
                    isEncrypting = false,
                    encryptedByteCount = result.first,
                    encryptedOutputs = result.second,
                    lastEncryptedWithPassphrase = passphrase.orEmpty()
                )
            }
        }
    }

    fun onDecryptInputChange(input: String) {
        val detected = CodeTranslator.detectLanguage(input)
        _uiState.update {
            it.copy(
                decryptInput = input,
                decryptDetectedLanguage = detected,
                decryptResult = if (input.isBlank()) DecryptResult.Idle else it.decryptResult
            )
        }
    }

    fun clearDecryptInput() {
        _uiState.update {
            it.copy(
                decryptInput = "",
                decryptDetectedLanguage = null,
                decryptPassphrase = "",
                decryptResult = DecryptResult.Idle
            )
        }
    }

    fun onDecryptPassphraseChange(passphrase: String) {
        _uiState.update { it.copy(decryptPassphrase = passphrase) }
    }

    fun decryptMessage() {
        val current = _uiState.value
        val raw = current.decryptInput.trim()
        if (raw.isEmpty()) return

        val passphrase = current.decryptPassphrase.trim().ifEmpty { null }

        viewModelScope.launch {
            _uiState.update { it.copy(decryptResult = DecryptResult.Decrypting) }
            val outcome = withContext(Dispatchers.Default) {
                val decoded = try {
                    CodeTranslator.decode(raw)
                } catch (_: Exception) {
                    return@withContext DecryptResult.Error(isFormatError = true)
                }

                try {
                    val plaintext = CryptoEngine.decrypt(decoded.second, passphrase)
                    DecryptResult.Success(
                        plaintext = plaintext,
                        detectedLanguage = decoded.first
                    )
                } catch (_: Exception) {
                    DecryptResult.Error(isFormatError = false)
                }
            }
            _uiState.update {
                it.copy(
                    decryptResult = outcome,
                    decryptDetectedLanguage = (outcome as? DecryptResult.Success)?.detectedLanguage
                        ?: it.decryptDetectedLanguage
                )
            }
        }
    }

    fun sendCodeToDecrypt(code: String) {
        val pass = _uiState.value.lastEncryptedWithPassphrase
        val detected = CodeTranslator.detectLanguage(code)
        _uiState.update {
            it.copy(
                activeTab = CipherTab.DECRYPT,
                decryptInput = code,
                decryptDetectedLanguage = detected,
                decryptPassphrase = pass
            )
        }
        decryptMessage()
    }

    fun sendCodeToWebPortal(code: String) {
        val pass = _uiState.value.lastEncryptedWithPassphrase
        _uiState.update {
            it.copy(
                activeTab = CipherTab.WEB_PORTAL,
                pendingWebPayload = WebPayloadRequest(
                    code = code,
                    passphrase = pass,
                    requestId = System.currentTimeMillis()
                )
            )
        }
    }

    fun loadLatestIntoWebPortal() {
        val state = _uiState.value
        val preferred = state.selectedLanguageFilter ?: CodeLanguage.VAULT_TOKEN
        val code = state.encryptedOutputs[preferred]
            ?: state.encryptedOutputs.values.firstOrNull()
            ?: return
        _uiState.update {
            it.copy(
                pendingWebPayload = WebPayloadRequest(
                    code = code,
                    passphrase = state.lastEncryptedWithPassphrase,
                    requestId = System.currentTimeMillis()
                )
            )
        }
    }

    fun markWebPayloadConsumed() {
        _uiState.update { it.copy(pendingWebPayload = null) }
    }

    class Factory(
        private val preferencesRepository: CipherPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CipherViewModel(preferencesRepository) as T
        }
    }
}
