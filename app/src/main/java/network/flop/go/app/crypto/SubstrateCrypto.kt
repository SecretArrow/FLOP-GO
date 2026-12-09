package network.flop.go.app.crypto

/**
 * Pure-Kotlin implementation of the Substrate key derivation pipeline used by FLOP testnet.
 *
 * Pipeline: BIP39 mnemonic -> entropy -> miniSecret (PBKDF2-HMAC-SHA512, 2048 rounds,
 * salt "mnemonic"+password, first 32 bytes) -> Ed25519 keypair (RFC 8032) ->
 * SS58 address (prefix 42) + did:key (multicodec ed25519-pub).
 *
 * Matches @polkadot/util-crypto v14 semantics byte-for-byte; verified against
 * reference vectors in FaucetCryptoTest.
 */
object SubstrateCrypto {

    const val SS58_PREFIX = 42
    const val FLOP_GENESIS_HASH = "0x918abd58fb16306b30ef3886514cfaebffecb4de43e82b6f8ec4795c43cfd800"

    // ---------- BIP39 ----------
    fun mnemonicToEntropy(mnemonic: String, wordlist: List<String>): ByteArray {
        val words = mnemonic.trim().split(Regex("\\s+"))
        require(words.size % 3 == 0) { "Invalid mnemonic (word count)" }
        val totalBits = words.size * 11
        val entBits = totalBits * 32 / 33
        val entLen = entBits / 8
        val sb = StringBuilder(totalBits)
        for (w in words) {
            val idx = wordlist.indexOf(w)
            require(idx >= 0) { "Word not in wordlist: $w" }
            sb.append(Integer.toBinaryString(idx + 2048).substring(1)) // 11 bits
        }
        val bits = sb.toString()
        val entropyBits = bits.substring(0, entBits)
        val csBits = bits.substring(entBits)
        val entropy = bitsToBytes(entropyBits)
        val checksum = Sha512.sha256(entropy)
        val csLen = totalBits - entBits
        val chk = StringBuilder()
        for (i in 0 until csLen) {
            val v = (checksum[i / 8].toInt() shr (7 - (i % 8))) and 0x1
            chk.append(v)
        }
        require(chk.toString() == csBits) { "Invalid mnemonic checksum" }
        return entropy
    }

    fun mnemonicToMiniSecret(mnemonic: String, wordlist: List<String>, password: String = ""): ByteArray {
        val entropy = mnemonicToEntropy(mnemonic, wordlist)
        val salt = "mnemonic$password".toByteArray(Charsets.UTF_8)
        val dk = Pbkdf2.pbkdf2HmacSha512(entropy, salt, 2048, 64)
        return dk.copyOfRange(0, 32)
    }

    fun entropyToMnemonic(entropy: ByteArray, wordlist: List<String>): String {
        val csLen = entropy.size * 8 / 32
        val sb = StringBuilder(entropy.size * 8 + csLen)
        for (b in entropy) sb.append(Integer.toBinaryString((b.toInt() and 0xFF) or 0x100).substring(1))
        val checksum = Sha512.sha256(entropy)
        for (i in 0 until csLen) {
            val v = (checksum[i / 8].toInt() shr (7 - (i % 8))) and 0x1
            sb.append(v)
        }
        val all = sb.toString()
        return (0 until all.length / 11).joinToString(" ") { wordlist[all.substring(it * 11, it * 11 + 11).toInt(2)] }
    }

    // ---------- Ed25519 (RFC 8032) ----------
    /**
     * RFC 8032 public key derivation: H(seed)[0..31] clamped -> scalar mult base.
     * Implemented here because Tink does not expose the derived public key from a raw seed.
     */
    fun derivePublicKey(seed: ByteArray): ByteArray {
        require(seed.size == 32) { "seed must be 32 bytes" }
        val h = Sha512.sha512(seed)
        val s = h.copyOfRange(0, 32)
        s[0] = (s[0].toInt() and 248).toByte()
        s[31] = (s[31].toInt() and 63).toByte()
        s[31] = (s[31].toInt() or 64).toByte()
        return Ed25519Curve.scalarMultBase(s)
    }

    // ---------- SS58 ----------
    fun ss58Encode(publicKey: ByteArray, prefix: Int = SS58_PREFIX): String {
        require(prefix in 0..63) { "prefix must fit one byte" }
        val body = byteArrayOf(prefix.toByte()) + publicKey
        // checksum = blake2b-512("SS58PRE" || body)[0..1]
        val pre = "SS58PRE".toByteArray(Charsets.UTF_8) + body
        val hash = Blake2b.digest(pre, 64)
        return Base58.encode(body + hash.copyOfRange(0, 2))
    }

    fun ss58Decode(address: String): Triple<Int, ByteArray, Boolean> {
        val raw = Base58.decode(address)
        require(raw.size == 35) { "unexpected address length ${raw.size}" }
        val prefix = raw[0].toInt() and 0xFF
        val pubkey = raw.copyOfRange(1, 33)
        val chk = raw.copyOfRange(33, 35)
        val pre = "SS58PRE".toByteArray(Charsets.UTF_8) + raw.copyOfRange(0, 33)
        val hash = Blake2b.digest(pre, 64)
        val valid = chk.contentEquals(hash.copyOfRange(0, 2))
        return Triple(prefix, pubkey, valid)
    }

    // ---------- did:key ----------
    fun didKeyFromPublicKey(publicKey: ByteArray): String {
        // multicodec ed25519-pub = 0xed 0x01
        return "did:key:z" + Base58.encode(byteArrayOf(0xed.toByte(), 0x01.toByte()) + publicKey)
    }

    fun didKeyToPublicKey(did: String): ByteArray {
        require(did.startsWith("did:key:z")) { "not a did:key" }
        val raw = Base58.decode(did.removePrefix("did:key:z"))
        require(raw.size == 34 && raw[0].toInt() == 0xED && raw[1].toInt() == 0x01) { "not ed25519-pub multicodec" }
        return raw.copyOfRange(2, 34)
    }

    // ---------- faucet claim message ----------
    fun faucetClaimMessage(address: String, nonce: Long): String {
        // spec: flop-faucet-agent/v1|<genesis-hash>|<address>|<nonce>  (nonce decimal, <= 19 digits)
        require(nonce in 0..9999999999999999999L) { "nonce out of range" }
        return "flop-faucet-agent/v1|$FLOP_GENESIS_HASH|$address|$nonce"
    }

    // ---------- helpers ----------
    private fun bitsToBytes(bits: String): ByteArray {
        val bytes = ByteArray(bits.length / 8)
        for (i in bytes.indices) bytes[i] = bits.substring(i * 8, i * 8 + 8).toInt(2).toByte()
        return bytes
    }
}
