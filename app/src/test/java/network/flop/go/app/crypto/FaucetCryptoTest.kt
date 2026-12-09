package network.flop.go.app.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Vectors generated and cross-verified against @polkadot/util-crypto v14.0.3
 * (scripts/crypto_verify.py + scripts/node_check.js).
 */
class FaucetCryptoTest {

    private val mnemonic =
        "excite cream inside another twice express senior spot caution canoe firm marine"
    private val miniSecretHex = "83e62555d9151c29f6347fed4f93e548c1994161ebd3fd270a6553ce49266560"
    private val pubHex = "b6cfb9f44270cf02bb4bff8ffd0068ef2584a18c0d005ade844d2b4997538c35"
    private val address42 = "5GCQHBWMFwhA2GuZQG22BQvdBm8DUS355LivJQsaKhU4Nmtx"
    private val didStr = "did:key:z6MkrksxgBGbAhcjAzccCXU7uDoWxRasjngDu28hGabyMVfA"

    // guide vector: wallet + DID from the same ed25519 public key
    private val guideWallet = "5Cfd9bg5zaXA86EMmvqdjmKasP5pbpXULVRG9MZCLeaZxM1g"
    private val guideDid = "did:key:z6MkgFDgwpDU7hWTQjbJga7QnZAWQtRhZvCbHoNfCStd9LTW"
    private val guidePubHex = "1aa1bd81811bfb76f6a2b2607fbbe8eb2ae4781549239984b3aca49749e305cd"

    private val faucetMsg1 =
        "flop-faucet-agent/v1|0x918abd58fb16306b30ef3886514cfaebffecb4de43e82b6f8ec4795c43cfd800|5Cfd9bg5zaXA86EMmvqdjmKasP5pbpXULVRG9MZCLeaZxM1g|1"
    private val faucetSig1 =
        "8965ca53f7004cf5e812e087ae095b9f9d6b2ee8d4f3a60d0c0257a88b1a3050d27e04455cfe0838e460ff73c322c942c176d4cbe23d5a647d0a4620ff1ca806"

    private val wordlist: List<String> =
        ClassLoader.getSystemResourceAsStream("bip39_english.txt")!!
            .bufferedReader().readText().split("\n").map { it.trim() }.filter { it.isNotEmpty() }

    @Test
    fun `mnemonic derives miniSecret`() {
        val mini = SubstrateCrypto.mnemonicToMiniSecret(mnemonic, wordlist)
        assertEquals(miniSecretHex, Bytes.hex(mini))
    }

    @Test
    fun `miniSecret derives ed25519 public key`() {
        val mini = Bytes.fromHex(miniSecretHex)
        val pub = SubstrateCrypto.derivePublicKey(mini)
        assertEquals(pubHex, Bytes.hex(pub))
    }

    @Test
    fun `public key encodes to ss58 prefix 42`() {
        val pub = Bytes.fromHex(pubHex)
        assertEquals(address42, SubstrateCrypto.ss58Encode(pub))
        // round-trip
        val (prefix, decoded, ok) = SubstrateCrypto.ss58Decode(address42)
        assertEquals(42, prefix)
        assertTrue(ok)
        assertArrayEquals(pub, decoded)
    }

    @Test
    fun `public key encodes to did key`() {
        val pub = Bytes.fromHex(pubHex)
        assertEquals(didStr, SubstrateCrypto.didKeyFromPublicKey(pub))
        assertArrayEquals(pub, SubstrateCrypto.didKeyToPublicKey(didStr))
    }

    @Test
    fun `guide wallet and did decode to the same public key`() {
        val (_, walletPub, ok) = SubstrateCrypto.ss58Decode(guideWallet)
        assertTrue(ok)
        val didPub = SubstrateCrypto.didKeyToPublicKey(guideDid)
        assertEquals(guidePubHex, Bytes.hex(walletPub))
        assertArrayEquals(walletPub, didPub)
        assertEquals(guideWallet, SubstrateCrypto.ss58Encode(walletPub))
        assertEquals(guideDid, SubstrateCrypto.didKeyFromPublicKey(didPub))
    }

    @Test
    fun `faucet claim message matches spec`() {
        assertEquals(faucetMsg1, SubstrateCrypto.faucetClaimMessage(guideWallet, 1L))
    }

    @Test
    fun `ed25519 signs faucet message deterministically`() {
        val mini = Bytes.fromHex(miniSecretHex)
        val sig = Ed25519.sign(faucetMsg1.toByteArray(), mini)
        assertEquals(faucetSig1, Bytes.hex(sig))
        val pub = SubstrateCrypto.derivePublicKey(mini)
        assertTrue(Ed25519.verify(faucetMsg1.toByteArray(), sig, pub))
    }

    @Test
    fun `full wallet pipeline from mnemonic`() {
        val mini = SubstrateCrypto.mnemonicToMiniSecret(mnemonic, wordlist)
        val pub = SubstrateCrypto.derivePublicKey(mini)
        val addr = SubstrateCrypto.ss58Encode(pub)
        val did = SubstrateCrypto.didKeyFromPublicKey(pub)
        assertEquals(address42, addr)
        assertEquals(didStr, did)
    }

    @Test
    fun `rfc8032 test vector 1 scalar mult base`() {
        // seed 9d61... -> pub d75a... (RFC 8032 §7.1 TEST 1)
        val seed = Bytes.fromHex("9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60")
        val h = Sha512.sha512(seed)
        val s = h.copyOfRange(0, 32)
        s[0] = (s[0].toInt() and 248).toByte()
        s[31] = (s[31].toInt() and 63).toByte()
        s[31] = (s[31].toInt() or 64).toByte()
        val pub = Ed25519Curve.scalarMultBase(s)
        assertEquals(
            "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a",
            Bytes.hex(pub)
        )
    }

    @Test
    fun `entropy to mnemonic round trip`() {
        val entropy = Bytes.fromHex("00000000000000000000000000000000")
        val m = SubstrateCrypto.entropyToMnemonic(entropy, wordlist)
        assertEquals(
            "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about",
            m
        )
        assertArrayEquals(entropy, SubstrateCrypto.mnemonicToEntropy(m, wordlist))
    }

    @Test
    fun `invalid mnemonic rejected`() {
        val bad = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon"
        try {
            SubstrateCrypto.mnemonicToEntropy(bad, wordlist)
        } catch (_: IllegalArgumentException) {
            return // expected
        }
        error("checksum should have failed")
    }
}
