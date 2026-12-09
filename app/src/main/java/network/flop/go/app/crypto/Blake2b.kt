package network.flop.go.app.crypto

/** BLAKE2b (RFC 7693) — used for SS58 checksums ("SS58PRE" prefix). */
object Blake2b {
    private val IV = longArrayOf(
        7640891576956012808L, -4942790177534073029L, 4354685564936845355L, -6534734903238641935L,
        5840696475078001361L, -7276294671716946913L, 2270897969802886507L, 6620516959819538809L
    )
    private val SIGMA = arrayOf(
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
        intArrayOf(14, 10, 4, 8, 9, 15, 13, 6, 1, 12, 0, 2, 11, 7, 5, 3),
        intArrayOf(11, 8, 12, 0, 5, 2, 15, 13, 10, 14, 3, 6, 7, 1, 9, 4),
        intArrayOf(7, 9, 3, 1, 13, 12, 11, 14, 2, 6, 5, 10, 4, 0, 15, 8),
        intArrayOf(9, 0, 5, 7, 2, 4, 10, 15, 14, 1, 11, 12, 6, 8, 3, 13),
        intArrayOf(2, 12, 6, 10, 0, 11, 8, 3, 4, 13, 7, 5, 15, 14, 1, 9),
        intArrayOf(12, 5, 1, 15, 14, 13, 4, 10, 0, 7, 6, 3, 9, 2, 8, 11),
        intArrayOf(13, 11, 7, 14, 12, 1, 3, 9, 5, 0, 15, 4, 8, 6, 2, 10),
        intArrayOf(6, 15, 14, 9, 11, 3, 0, 8, 12, 2, 13, 7, 1, 4, 10, 5),
        intArrayOf(10, 2, 8, 4, 14, 13, 12, 15, 5, 7, 1, 6, 0, 3, 9, 11),
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
        intArrayOf(14, 10, 4, 8, 9, 15, 13, 6, 1, 12, 0, 2, 11, 7, 5, 3)
    )

    fun digest(input: ByteArray, digestLen: Int): ByteArray {
        require(digestLen in 1..64) { "digestLen out of range" }
        val h = IV.copyOf()
        // parameter block: digest_len | key_len=0 | fanout=1 | depth=1 | rest 0
        h[0] = h[0] xor (0x01010000L or digestLen.toLong())

        val len = input.size
        if (len == 0) {
            // single final block of zeros, counter t=0, f=true
            compress(h, ByteArray(128), 0L, true)
        } else {
            var pos = 0
            while (pos < len) {
                val end = minOf(pos + 128, len)
                val last = end == len
                val block = if (last && end - pos < 128) {
                    input.copyOfRange(pos, end) + ByteArray(128 - (end - pos))
                } else {
                    input.copyOfRange(pos, end)
                }
                compress(h, block, end.toLong(), last)
                pos = end
            }
        }
        val out = ByteArray(digestLen)
        for (i in 0 until digestLen) out[i] = (h[i / 8] shr ((i % 8) * 8)).toByte()
        return out
    }

    private fun compress(h: LongArray, block: ByteArray, count: Long, last: Boolean) {
        val m = LongArray(16)
        for (i in 0 until 16) m[i] = leLong(block, i * 8)
        val v = LongArray(16)
        System.arraycopy(h, 0, v, 0, 8)
        System.arraycopy(IV, 0, v, 8, 8)
        // t is folded BEFORE the round function
        v[12] = v[12] xor (count and 0xFFFFFFFFL)
        v[13] = v[13] xor (count ushr 32)
        if (last) v[14] = v[14] xor Long.MIN_VALUE.inv() // f = true -> invert all bits (0xFFFF...FFFF)
        for (r in 0 until 12) {
            val s = SIGMA[r]
            mixRound(v, m, s)
        }
        for (i in 0 until 8) h[i] = h[i] xor v[i] xor v[i + 8]
    }

    private fun mixRound(v: LongArray, m: LongArray, s: IntArray) {
        g(v, 0, 4, 8, 12, m[s[0]], m[s[1]])
        g(v, 1, 5, 9, 13, m[s[2]], m[s[3]])
        g(v, 2, 6, 10, 14, m[s[4]], m[s[5]])
        g(v, 3, 7, 11, 15, m[s[6]], m[s[7]])
        g(v, 0, 5, 10, 15, m[s[8]], m[s[9]])
        g(v, 1, 6, 11, 12, m[s[10]], m[s[11]])
        g(v, 2, 7, 8, 13, m[s[12]], m[s[13]])
        g(v, 3, 4, 9, 14, m[s[14]], m[s[15]])
    }

    private fun g(v: LongArray, a: Int, b: Int, c: Int, d: Int, mx: Long, my: Long) {
        v[a] = v[a] + v[b] + mx
        v[d] = (v[d] xor v[a]).rotateRight(32)
        v[c] = v[c] + v[d]
        v[b] = (v[b] xor v[c]).rotateRight(24)
        v[a] = v[a] + v[b] + my
        v[d] = (v[d] xor v[a]).rotateRight(16)
        v[c] = v[c] + v[d]
        v[b] = (v[b] xor v[c]).rotateRight(63)
    }

    private fun leLong(b: ByteArray, off: Int): Long {
        var r = 0L
        for (i in 7 downTo 0) r = (r shl 8) or (b[off + i].toLong() and 0xFF)
        return r
    }
}
