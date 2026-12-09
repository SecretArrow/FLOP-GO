package network.flop.go.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import network.flop.go.app.crypto.SubstrateCrypto
import network.flop.go.app.data.FlopWallet
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Wallet storage: miniSecret + mnemonic encrypted with an Android Keystore AES-GCM key
 * (alias "flopgo_wallet"); ciphertext+IV persisted as base64 in DataStore.
 * The plaintext secret never touches disk; address/DID/publicKey are stored in the clear
 * (they are public data by design).
 */
class WalletStore(private val context: Context) {

    private val Context.walletDataStore by preferencesDataStore(name = "flopgo_wallet")

    private object Keys {
        val SECRET_CIPHER = stringPreferencesKey("secret_cipher")       // base64(iv || ciphertext)
        val MNEMONIC_CIPHER = stringPreferencesKey("mnemonic_cipher")  // base64(iv || ciphertext), optional
        val ADDRESS = stringPreferencesKey("address")
        val DID = stringPreferencesKey("did")
        val PUBKEY = stringPreferencesKey("pubkey_hex")
        val CREATED_AT = stringPreferencesKey("created_at")
        val LABEL = stringPreferencesKey("label")
    }

    private fun keystoreKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keystoreKey())
        val ct = cipher.doFinal(plain)
        return cipher.iv + ct
    }

    private fun decrypt(blob: ByteArray): ByteArray {
        require(blob.size > 12) { "corrupt blob" }
        val iv = blob.copyOfRange(0, 12)
        val ct = blob.copyOfRange(12, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keystoreKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ct)
    }

    suspend fun saveWallet(miniSecret: ByteArray, mnemonic: String?): FlopWallet = withContext(Dispatchers.IO) {
        require(miniSecret.size == 32) { "miniSecret must be 32 bytes" }
        val pub = SubstrateCrypto.derivePublicKey(miniSecret)
        val wallet = FlopWallet(
            address = SubstrateCrypto.ss58Encode(pub),
            did = SubstrateCrypto.didKeyFromPublicKey(pub),
            publicKeyHex = network.flop.go.app.crypto.Bytes.hex(pub),
            createdAtMillis = System.currentTimeMillis()
        )
        context.walletDataStore.edit { p ->
            p[Keys.SECRET_CIPHER] = Base64.encodeToString(encrypt(miniSecret), Base64.NO_WRAP)
            if (mnemonic != null) {
                p[Keys.MNEMONIC_CIPHER] = Base64.encodeToString(encrypt(mnemonic.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
            }
            p[Keys.ADDRESS] = wallet.address
            p[Keys.DID] = wallet.did
            p[Keys.PUBKEY] = wallet.publicKeyHex
            p[Keys.CREATED_AT] = wallet.createdAtMillis.toString()
            p[Keys.LABEL] = wallet.label
        }
        wallet
    }

    suspend fun loadWallet(): FlopWallet? = withContext(Dispatchers.IO) {
        val p = context.walletDataStore.data.first()
        val address = p[Keys.ADDRESS] ?: return@withContext null
        FlopWallet(
            address = address,
            did = p[Keys.DID] ?: "",
            publicKeyHex = p[Keys.PUBKEY] ?: "",
            createdAtMillis = p[Keys.CREATED_AT]?.toLongOrNull() ?: 0L,
            label = p[Keys.LABEL] ?: "Wallet FLOP"
        )
    }

    /** Transient in-memory secret; used for faucet signing only. */
    suspend fun loadMiniSecret(): ByteArray? = withContext(Dispatchers.IO) {
        val p = context.walletDataStore.data.first()
        val cipherB64 = p[Keys.SECRET_CIPHER] ?: return@withContext null
        runCatching { decrypt(Base64.decode(cipherB64, Base64.NO_WRAP)) }.getOrNull()
    }

    suspend fun loadMnemonic(): String? = withContext(Dispatchers.IO) {
        val p = context.walletDataStore.data.first()
        val cipherB64 = p[Keys.MNEMONIC_CIPHER] ?: return@withContext null
        runCatching {
            String(decrypt(Base64.decode(cipherB64, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrNull()
    }

    fun hasWallet(): Boolean =
        context.dataStoreFile().exists()

    private fun Context.dataStoreFile(): java.io.File =
        java.io.File(applicationContext.filesDir, "datastore/flopgo_wallet.preferences_pb")

    /** Sign the faucet message with the stored secret. Returns (address, "0x"+hex signature). */
    suspend fun signFaucetMessage(nonce: Long): Pair<String, String>? {
        val address = loadWallet()?.address ?: return null
        val secret = loadMiniSecret() ?: return null
        val message = SubstrateCrypto.faucetClaimMessage(address, nonce)
        val sig = network.flop.go.app.crypto.Ed25519.sign(message.toByteArray(Charsets.UTF_8), secret)
        return address to ("0x" + network.flop.go.app.crypto.Bytes.hex(sig))
    }

    suspend fun wipe() = withContext(Dispatchers.IO) {
        context.walletDataStore.edit { it.clear() }
    }

    companion object {
        private const val ALIAS = "flopgo_wallet"
    }
}
