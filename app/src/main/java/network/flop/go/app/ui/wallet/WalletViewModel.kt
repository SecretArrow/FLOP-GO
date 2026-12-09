package network.flop.go.app.ui.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import network.flop.go.app.crypto.SubstrateCrypto
import network.flop.go.app.data.FlopRepository
import network.flop.go.app.data.FlopWallet
import java.security.SecureRandom

/** Wallet screen states. */
sealed interface WalletUiState {
    /** No wallet yet: offer create / import. */
    data object NoWallet : WalletUiState
    /** A wallet exists. */
    data class HasWallet(val wallet: FlopWallet) : WalletUiState
}

/** Creation flow sub-states (when no wallet yet). */
sealed interface CreateFlow {
    data object Idle : CreateFlow
    data class GeneratePrompt(val mnemonic: String) : CreateFlow
    data class ImportPrompt(val text: String, val wordCount: Int, val valid: Boolean) : CreateFlow
    data object Saving : CreateFlow
}

/** Revealed mnemonic display (after confirm dialog). */
data class RevealState(val mnemonic: String)

/**
 * Wallet ViewModel: generates mnemonics, creates/imports wallets via repository,
 * reveals the backup mnemonic, deletes the wallet.
 *
 * Mnemonic generation needs the BIP39 wordlist which is context-backed; the
 * [wordlistProvider] lambda (supplied by the Activity from applicationContext)
 * resolves it off the main thread.
 */
class WalletViewModel(
    private val repository: FlopRepository,
    private val wordlistProvider: suspend () -> List<String>
) : ViewModel() {

    private val _wallet = MutableStateFlow<WalletUiState>(WalletUiState.NoWallet)
    val wallet: StateFlow<WalletUiState> = _wallet.asStateFlow()

    private val _createFlow = MutableStateFlow<CreateFlow>(CreateFlow.Idle)
    val createFlow: StateFlow<CreateFlow> = _createFlow.asStateFlow()

    private val _reveal = MutableStateFlow<RevealState?>(null)
    val reveal: StateFlow<RevealState?> = _reveal.asStateFlow()

    private val _importError = MutableStateFlow<String?>(null)
    val importError: StateFlow<String?> = _importError.asStateFlow()

    /** freshly generated mnemonic, or null while generating. */
    private val _generated = MutableStateFlow<String?>(null)
    val generated: StateFlow<String?> = _generated.asStateFlow()

    init {
        viewModelScope.launch {
            repository.state.collect { s ->
                _wallet.value = if (s.wallet != null) WalletUiState.HasWallet(s.wallet) else WalletUiState.NoWallet
            }
        }
    }

    /** Generates a fresh 12-word mnemonic (16 bytes entropy) off the main thread. */
    fun generateMnemonic() {
        viewModelScope.launch {
            _generated.value = withContext(Dispatchers.Default) {
                val entropy = ByteArray(16)
                SecureRandom().nextBytes(entropy)
                val wordlist = wordlistProvider()
                SubstrateCrypto.entropyToMnemonic(entropy, wordlist)
            }
            _generated.value?.let { _createFlow.value = CreateFlow.GeneratePrompt(it) }
        }
    }

    /** User confirmed backup -> persist wallet via repository (validates again). */
    fun confirmCreate(mnemonic: String) {
        _createFlow.value = CreateFlow.Saving
        viewModelScope.launch {
            val w = repository.createWallet(mnemonic)
            _createFlow.value = if (w != null) CreateFlow.Idle else CreateFlow.GeneratePrompt(mnemonic)
        }
    }

    fun startImport() {
        _importError.value = null
        _createFlow.value = CreateFlow.ImportPrompt("", 0, valid = false)
    }

    fun updateImportText(text: String) {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        _importError.value = null
        _createFlow.value = CreateFlow.ImportPrompt(text, words.size, words.size == 12 || words.size == 24)
    }

    fun confirmImport() {
        val flow = _createFlow.value as? CreateFlow.ImportPrompt ?: return
        if (!flow.valid) return
        _createFlow.value = CreateFlow.Saving
        viewModelScope.launch {
            val w = repository.importMnemonic(flow.text.trim())
            if (w != null) {
                _createFlow.value = CreateFlow.Idle
            } else {
                _createFlow.value = flow
                _importError.value = "Mnemonic tidak valid — periksa ejaan kata dan urutannya."
            }
        }
    }

    fun dismissCreateFlow() {
        _createFlow.value = CreateFlow.Idle
        _generated.value = null
    }

    fun revealMnemonic() {
        viewModelScope.launch {
            val m = repository.mnemonic()
            _reveal.value = m?.let { RevealState(it) }
        }
    }

    fun dismissReveal() {
        _reveal.value = null
    }

    fun deleteWallet() {
        viewModelScope.launch {
            repository.deleteWallet()
            _createFlow.value = CreateFlow.Idle
            _reveal.value = null
            _generated.value = null
        }
    }

    class Factory(
        private val repository: FlopRepository,
        private val wordlistProvider: suspend () -> List<String>
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WalletViewModel::class.java)) {
                return WalletViewModel(repository, wordlistProvider) as T
            }
            throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
