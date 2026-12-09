package network.flop.go.app.crypto

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** SHA-256 / SHA-512 / PBKDF2-HMAC-SHA512 via JDK. */
object Sha512 {
    fun sha256(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(b)
    fun sha512(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-512").digest(b)
}

object Pbkdf2 {
    fun pbkdf2HmacSha512(password: ByteArray, salt: ByteArray, rounds: Int, dkLen: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA512")
        mac.init(SecretKeySpec(password, "HmacSHA512"))
        val out = ByteArray(dkLen)
        var offset = 0
        var block = 1
        while (offset < dkLen) {
            val blockInput = salt + intTo4Bytes(block)
            var u = mac.doFinal(blockInput)
            val t = u.copyOf()
            var i = 1
            while (i < rounds) {
                u = mac.doFinal(u) // U_i = PRF(P, U_{i-1})
                for (j in t.indices) t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
                i++
            }
            val n = minOf(dkLen - offset, t.size)
            System.arraycopy(t, 0, out, offset, n)
            offset += n
            block++
        }
        return out
    }

    private fun intTo4Bytes(v: Int): ByteArray = byteArrayOf(
        (v ushr 24).toByte(), (v ushr 16).toByte(), (v ushr 8).toByte(), v.toByte()
    )
}
