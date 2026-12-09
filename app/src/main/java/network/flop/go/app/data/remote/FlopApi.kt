package network.flop.go.app.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

/** DTOs for faucet.flop.network (verified live 2026-12-09). */

@Serializable
data class ChainInfoDto(
    val network: String? = null,
    val chain: String? = null,
    val genesisHash: String? = null,
    val ss58Format: Int? = null,
    val decimals: Int? = null,
    val tokenSymbol: String? = null,
    val rpc: String? = null
)

@Serializable
data class DailyCapDto(
    val limitFlop: String? = null,
    val usedFlop: String? = null,
    val remainingFlop: String? = null,
    val window: String? = null,
    val nextFreeAt: String? = null
)

@Serializable
data class PoolDto(
    val limitFlop: String? = null,
    val usedFlop: String? = null,
    val remainingFlop: String? = null,
    val nextFreeAt: String? = null
)

@Serializable
data class AgentPoolsDto(
    val ordinaryStarter: PoolDto? = null,
    val refill: PoolDto? = null,
    val chatStarter: PoolDto? = null
)

@Serializable
data class AgentDto(
    val pools: AgentPoolsDto? = null,
    val minimumRefillSpendFlop: String? = null,
    val grantFlop: Long? = null,
    val claimPath: String? = null,
    val refillFlop: Long? = null,
    val rolling24HourCapFlop: Long? = null
)

@Serializable
data class FaucetDto(
    val status: String? = null,
    val funded: Boolean? = null,
    val balanceFlop: String? = null,
    val dailyCap: DailyCapDto? = null,
    val agent: AgentDto? = null
)

@Serializable
data class LimitsDto(
    val network: String? = null,
    val faucet: FaucetDto? = null
)

/** Claim request / response. */

@Serializable
data class ClaimRequestDto(
    val address: String,
    val nonce: String,
    val signature: String
)

@Serializable
data class ClaimResponseDto(
    val txHash: String? = null,
    val tx_hash: String? = null,
    val hash: String? = null,
    val amountFlop: Long? = null,
    val amount: Long? = null,
    val queued: Boolean? = null,
    val code: String? = null,
    val error: String? = null,
    val message: String? = null,
    val retryAfterSeconds: Long? = null,
    val retry_after_seconds: Long? = null,
    val details: ClaimDetailsDto? = null
)

@Serializable
data class ClaimDetailsDto(
    val nextFreeAt: String? = null
)

/** FLOPScan DTOs (verified live). */

@Serializable
data class AccountDto(
    val address: String? = null,
    val balance: String? = null,
    val nonce: Long? = null,
    val createdAt: Long? = null,
    val txCount: Long? = null,
    val liveBalance: Boolean? = null
)

@Serializable
data class VoucherStreamDto(
    val instrument: String? = null,
    val kind: String? = null,
    val available: String? = null,
    val escrowed: String? = null,
    val total: String? = null
)

@Serializable
data class AccountVouchersDto(
    val address: String? = null,
    val head: String? = null,
    val finalizedBlock: Long? = null,
    val streams: List<VoucherStreamDto> = emptyList(),
    val recent: List<kotlinx.serialization.json.JsonElement> = emptyList()
)

@Serializable
data class StatsDto(
    val latestBlockNumber: Long? = null,
    val totalBlocks: Long? = null,
    val tps: Double? = null,
    val activeHTLCs: Long? = null,
    val totalHTLCs: Long? = null,
    val activeOperators: Long? = null,
    val totalTransactions: Long? = null,
    val totalAccounts: Long? = null,
    val registeredMiners: Long? = null,
    val activeValidators: Long? = null,
    val activeAgents: Long? = null,
    val totalSupply: String? = null
)

/** Retrofit interface for all FLOP testnet endpoints. */
interface FlopApi {

    // faucet.flop.network
    @GET("chain")
    suspend fun faucetChain(): ChainInfoDto

    @GET("limits")
    suspend fun faucetLimits(): LimitsDto

    @POST("v1/testnet/agent-claims")
    suspend fun claim(@Body body: ClaimRequestDto): ClaimResponseDto

    // testnet.flopscan.io
    @GET("api/accounts/{address}")
    suspend fun account(@retrofit2.http.Path("address") address: String): AccountDto

    @GET("api/accounts/{address}/vouchers")
    suspend fun accountVouchers(@retrofit2.http.Path("address") address: String): AccountVouchersDto

    @GET("api/stats")
    suspend fun stats(): StatsDto
}

object FlopApiFactory {

    const val BASE_FAUCET = "https://faucet.flop.network/"
    const val BASE_SCAN = "https://testnet.flopscan.io/"
    const val BASE_GATEWAY = "https://gateway.testnet.flop.network/"

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    fun okHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "FLOP-GO/1.0 (Android; airdrop-companion)")
                    .build()
            )
        }
        .build()

    /** Single API instance per base URL; faucet + scan merged via full-path calls. */
    fun create(baseUrl: String = BASE_FAUCET, client: OkHttpClient = okHttp()): FlopApi =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(FlopApi::class.java)

    /** Faucet API (faucet.flop.network). */
    fun faucetApi(): FlopApi = create(BASE_FAUCET)

    /** Explorer API (testnet.flopscan.io). */
    fun scanApi(): FlopApi = create(BASE_SCAN)
}
