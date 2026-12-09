package network.flop.go.app.crypto

import com.google.crypto.tink.subtle.Ed25519Sign
import com.google.crypto.tink.subtle.Ed25519Verify

/**
 * Ed25519 facade over Tink (RFC 8032). Tink's Ed25519Sign(seed) derives the
 * public key from the 32-byte RFC 8032 seed internally (hash->clamp->scalarMult),
 * matching @polkadot/util-crypto ed25519PairFromSeed semantics exactly
 * (verified byte-for-byte against reference vectors in FaucetCryptoTest).
 */
object Ed25519 {
    fun sign(message: ByteArray, seed: ByteArray): ByteArray =
        Ed25519Sign(seed).sign(message)

    fun verify(message: ByteArray, signature: ByteArray, publicKey: ByteArray): Boolean =
        try {
            Ed25519Verify(publicKey).verify(signature, message)
            true
        } catch (_: Exception) {
            false
        }
}
