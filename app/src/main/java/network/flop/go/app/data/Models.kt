package network.flop.go.app.data

/** Domain model: a FLOP testnet wallet (ed25519, SS58 prefix 42). */
data class FlopWallet(
    val address: String,          // SS58 prefix 42, starts with "5"
    val did: String,              // did:key:z6Mk...
    val publicKeyHex: String,
    val createdAtMillis: Long,
    val label: String = "Wallet FLOP"
)

/** Domain model: voucher + balance snapshot for an account. */
data class VoucherSnapshot(
    val address: String,
    val balanceFlopPlanck: String?,   // live balance (planck, 18 decimals)
    val nonce: Long?,
    val txCount: Long?,
    val agentVouchers: List<VoucherStream>,
    val fetchedAtMillis: Long
)

data class VoucherStream(
    val instrument: String,  // e.g. "Agent"
    val available: String,
    val escrowed: String
)

/** Domain model: faucet limits snapshot. */
data class FaucetLimits(
    val faucetOpen: Boolean,
    val funded: Boolean,
    val balanceFlop: Long,
    val dailyCapRemainingFlop: Long,
    val refillRemainingFlop: Long,
    val starterRemainingFlop: Long,
    val grantFlop: Long,
    val refillFlop: Long,
    val minimumRefillSpendFlop: Double,
    val nextFreeAt: String?
)

/** Domain model: network stats. */
data class NetworkStats(
    val latestBlockNumber: Long,
    val activeAgents: Long,
    val registeredMiners: Long,
    val totalAccounts: Long,
    val activeValidators: Long,
    val totalTransactions: Long
)

/** Domain model: daily farming checklist entry. */
data class DailyTask(
    val id: String,
    val title: String,       // Indonesian title
    val done: Boolean,
    val dateEpochDay: Long
)

/** Domain model: claim result. */
sealed class ClaimResult {
    data class Success(val txHash: String, val amountFlop: Long) : ClaimResult()
    data class Pending(val reason: String) : ClaimResult()
    data class Error(val code: String, val message: String, val retryAfterSeconds: Long?) : ClaimResult()
}
