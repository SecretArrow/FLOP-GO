package network.flop.go.app.data.remote

import network.flop.go.app.crypto.Bytes
import network.flop.go.app.crypto.Ed25519
import network.flop.go.app.crypto.SubstrateCrypto
import network.flop.go.app.data.ClaimResult
import network.flop.go.app.data.FaucetLimits
import java.io.IOException

/**
 * Faucet client: signed agent claim + limits + chain verification.
 *
 * Claim protocol (verified against live faucet):
 *  1. message = "flop-faucet-agent/v1|<genesis>|<address>|<nonce>"
 *  2. signature = ed25519_sign(message, miniSecret) -> "0x<hex>"
 *  3. POST /v1/testnet/agent-claims {address, nonce, signature}
 */
class FaucetClient(
    private val faucetApi: FlopApi = FlopApiFactory.faucetApi()
) {

    suspend fun verifyChain(): Boolean = try {
        val chain = faucetApi.faucetChain()
        chain.network == "testnet" && chain.genesisHash == SubstrateCrypto.FLOP_GENESIS_HASH
    } catch (_: Exception) {
        false
    }

    suspend fun getLimits(): FaucetLimits = try {
        val dto = faucetApi.faucetLimits()
        val f = dto.faucet
        FaucetLimits(
            faucetOpen = f?.status == "open",
            funded = f?.funded == true,
            balanceFlop = f?.balanceFlop?.toLongOrNull() ?: 0L,
            dailyCapRemainingFlop = f?.dailyCap?.remainingFlop?.toLongOrNull() ?: 0L,
            refillRemainingFlop = f?.agent?.pools?.refill?.remainingFlop?.toLongOrNull() ?: 0L,
            starterRemainingFlop = f?.agent?.pools?.ordinaryStarter?.remainingFlop?.toLongOrNull() ?: 0L,
            grantFlop = f?.agent?.grantFlop ?: 1L,
            refillFlop = f?.agent?.refillFlop ?: 10L,
            minimumRefillSpendFlop = f?.agent?.minimumRefillSpendFlop?.toDoubleOrNull() ?: 0.5,
            nextFreeAt = f?.dailyCap?.nextFreeAt
        )
    } catch (e: Exception) {
        throw IOException("faucet limits unavailable: ${e.message}", e)
    }

    /**
     * Sign + submit a claim. Returns a typed [ClaimResult]; never throws for API errors.
     */
    suspend fun claim(address: String, miniSecret: ByteArray, nonce: Long): ClaimResult {
        val message = SubstrateCrypto.faucetClaimMessage(address, nonce)
        val signature = Ed25519.sign(message.toByteArray(Charsets.UTF_8), miniSecret)
        val signatureHex = "0x" + Bytes.hex(signature)
        return submitClaim(ClaimRequestDto(address = address, nonce = nonce.toString(), signature = signatureHex))
    }

    private suspend fun submitClaim(request: ClaimRequestDto): ClaimResult = try {
        val r = faucetApi.claim(request)
        val txHash = r.txHash ?: r.tx_hash ?: r.hash
        when {
            txHash != null -> ClaimResult.Success(
                txHash = txHash,
                amountFlop = r.amountFlop ?: r.amount ?: 0L
            )
            r.queued == true -> ClaimResult.Pending(r.message ?: "Klaim masuk antrean faucet")
            else -> ClaimResult.Error(
                code = r.code ?: "unknown",
                message = r.message ?: r.error ?: "Respons faucet tidak dikenali",
                retryAfterSeconds = r.retryAfterSeconds ?: r.retry_after_seconds
            )
        }
    } catch (e: retrofit2.HttpException) {
        val code = e.code()
        val bodyText = try { e.response()?.errorBody()?.string() } catch (_: Exception) { null }
        val parsed = bodyText?.let { runCatching { FlopApiFactory.json.decodeFromString(ClaimResponseDto.serializer(), it) }.getOrNull() }
        ClaimResult.Error(
            code = parsed?.code ?: "http_$code",
            message = parsed?.message ?: parsed?.error ?: humanMessage(code, parsed?.code),
            retryAfterSeconds = parsed?.retryAfterSeconds ?: parsed?.retry_after_seconds
        )
    } catch (e: Exception) {
        ClaimResult.Error(
            code = "network",
            message = "Koneksi gagal: ${e.message ?: "periksa jaringan Anda"}",
            retryAfterSeconds = null
        )
    }

    private fun humanMessage(httpCode: Int, apiCode: String?): String = when {
        httpCode == 429 || apiCode == "daily_cap" ->
            "Cap harian bersama faucet penuh. Tunggu jendela berikutnya, lalu coba sekali lagi."
        apiCode == "agent_daily_cap" ->
            "Limit 24 jam untuk wallet ini belum dibuka. Tunggu hingga jendela bergulir lewat."
        apiCode == "agent_spend_missing" ->
            "Belanja dulu minimal 0,5 FLOP untuk inference settled sebelum refill."
        httpCode == 503 || apiCode == "faucet_busy" ->
            "Antrean faucet penuh. Tunggu beberapa saat, lalu tanda tangani nonce lebih tinggi dan ulangi."
        apiCode == "low_balance" -> "Saldo faucet kosong sementara. Coba lagi nanti."
        apiCode == "transfer_failed" ->
            "Transfer gagal (final). Ulangi dengan nonce lebih tinggi."
        else -> "Klaim gagal (HTTP $httpCode)."
    }
}
