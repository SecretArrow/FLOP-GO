package network.flop.go.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import network.flop.go.app.data.local.ChecklistStore
import network.flop.go.app.data.local.WalletStore
import network.flop.go.app.data.remote.FaucetClient
import network.flop.go.app.data.remote.FlopApiFactory
import network.flop.go.app.crypto.SubstrateCrypto
import java.io.IOException

/** Voucher campaign end (90 days from block 448896, 2026-11-30T06:51:13Z). */
const val CAMPAIGN_ENDS_AT_MILLIS: Long = 1803797473000L

/** Per-feature UI states. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

/** Aggregate app state for the dashboard. */
data class AppState(
    val wallet: FlopWallet? = null,
    val limits: UiState<FaucetLimits> = UiState.Loading,
    val vouchers: UiState<VoucherSnapshot> = UiState.Loading,
    val stats: UiState<NetworkStats> = UiState.Loading,
    val checklist: List<Pair<String, Boolean>> = emptyList(),
    val streak: Int = 0,
    val last7: List<Pair<java.time.LocalDate, Int>> = emptyList(),
    val chainVerified: Boolean? = null,
    val lastSyncAt: Long = 0
)

/**
 * Facade over faucet client, explorer API, wallet/checklist stores.
 * Exposes [state] as StateFlow; refresh functions are safe to call repeatedly.
 */
class FlopRepository(
    private val context: Context,
    private val faucetClient: FaucetClient = FaucetClient(),
    private val walletStore: WalletStore = WalletStore(context),
    private val checklistStore: ChecklistStore = ChecklistStore(context),
    private val scanApi: network.flop.go.app.data.remote.FlopApi = FlopApiFactory.scanApi(),
    private val scope: kotlinx.coroutines.CoroutineScope = kotlinx.coroutines.MainScope()
) {
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val mutex = Mutex()

    init {
        // restore local data immediately (no network)
        scope.launch { refreshLocal() }
    }

    suspend fun refreshLocal() {
        val wallet = walletStore.loadWallet()
        val today = java.time.LocalDate.now().toEpochDay()
        val tasks = checklistStore.loadTasks(today)
        val streak = checklistStore.streak()
        val last7 = checklistStore.last7DaysCounts()
        _state.value = _state.value.copy(wallet = wallet, checklist = tasks, streak = streak, last7 = last7)
    }

    private suspend fun update(transform: (AppState) -> AppState) = mutex.withLock {
        _state.value = transform(_state.value)
    }

    suspend fun refreshLimits() = withContext(Dispatchers.IO) {
        try {
            val limits = faucetClient.getLimits()
            update { it.copy(limits = UiState.Success(limits), lastSyncAt = System.currentTimeMillis()) }
        } catch (e: Exception) {
            update { it.copy(limits = UiState.Error(messageOf(e))) }
        }
    }

    suspend fun refreshVouchers() = withContext(Dispatchers.IO) {
        val wallet = walletStore.loadWallet() ?: run {
            update { it.copy(vouchers = UiState.Error("Belum ada wallet")) }
            return@withContext
        }
        try {
            val account = scanApi.account(wallet.address)
            val vouchers = scanApi.accountVouchers(wallet.address)
            val streams = vouchers.streams.mapNotNull { s ->
                VoucherStream(
                    instrument = s.instrument ?: s.kind ?: "?",
                    available = s.available ?: s.total ?: "0",
                    escrowed = s.escrowed ?: "0"
                )
            }
            val snap = VoucherSnapshot(
                address = wallet.address,
                balanceFlopPlanck = account.balance,
                nonce = account.nonce,
                txCount = account.txCount,
                agentVouchers = streams,
                fetchedAtMillis = System.currentTimeMillis()
            )
            update { it.copy(vouchers = UiState.Success(snap), lastSyncAt = System.currentTimeMillis()) }
        } catch (e: Exception) {
            update { it.copy(vouchers = UiState.Error(messageOf(e))) }
        }
    }

    suspend fun refreshStats() = withContext(Dispatchers.IO) {
        try {
            val s = scanApi.stats()
            val stats = NetworkStats(
                latestBlockNumber = s.latestBlockNumber ?: 0,
                activeAgents = s.activeAgents ?: 0,
                registeredMiners = s.registeredMiners ?: 0,
                totalAccounts = s.totalAccounts ?: 0,
                activeValidators = s.activeValidators ?: 0,
                totalTransactions = s.totalTransactions ?: 0
            )
            update { it.copy(stats = UiState.Success(stats), lastSyncAt = System.currentTimeMillis()) }
        } catch (e: Exception) {
            update { it.copy(stats = UiState.Error(messageOf(e))) }
        }
    }

    suspend fun verifyChain() = withContext(Dispatchers.IO) {
        val ok = faucetClient.verifyChain()
        update { it.copy(chainVerified = ok) }
        ok
    }

    suspend fun claimFaucet(nonce: Long): ClaimResult = withContext(Dispatchers.IO) {
        val wallet = walletStore.loadWallet()
            ?: return@withContext ClaimResult.Error("no_wallet", "Buat wallet dulu sebelum klaim", null)
        val secret = walletStore.loadMiniSecret()
            ?: return@withContext ClaimResult.Error("locked", "Secret wallet tidak bisa dibuka", null)
        val result = faucetClient.claim(wallet.address, secret, nonce)
        // ensure limits refresh after a claim attempt
        refreshLimits()
        result
    }

    // ---- wallet management ----
    suspend fun createWallet(mnemonic: String): FlopWallet? = withContext(Dispatchers.IO) {
        val wordlist = network.flop.go.app.crypto.BIP39.wordlist(context)
        val mini = try {
            SubstrateCrypto.mnemonicToMiniSecret(mnemonic, wordlist)
        } catch (e: IllegalArgumentException) {
            return@withContext null
        }
        val wallet = walletStore.saveWallet(mini, mnemonic)
        refreshLocal()
        wallet
    }

    suspend fun importMnemonic(mnemonic: String): FlopWallet? = createWallet(mnemonic)

    suspend fun deleteWallet() = withContext(Dispatchers.IO) {
        walletStore.wipe()
        _state.value = AppState()
    }

    suspend fun mnemonic(): String? = walletStore.loadMnemonic()

    suspend fun setTaskDone(taskId: String, done: Boolean) {
        checklistStore.setTaskDone(taskId, done, java.time.LocalDate.now().toEpochDay())
        refreshLocal()
    }

    fun checklistFlow(epochDay: Long) = checklistStore.tasksFlow(epochDay)

    private fun messageOf(e: Exception): String = when (e) {
        is IOException -> "Offline — tidak bisa menghubungi jaringan FLOP"
        else -> "Gagal memuat: ${e.message ?: "kesalahan tak diketahui"}"
    }
}
