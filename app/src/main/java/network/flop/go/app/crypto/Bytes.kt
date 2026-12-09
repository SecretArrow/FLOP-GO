package network.flop.go.app.crypto

/** Hex helpers. */
object Bytes {
    fun hex(b: ByteArray): String = buildString(b.size * 2) {
        for (x in b) {
            append("0123456789abcdef"[(x.toInt() shr 4) and 0xF])
            append("0123456789abcdef"[x.toInt() and 0xF])
        }
    }

    fun fromHex(s: String): ByteArray {
        val h = if (s.startsWith("0x")) s.substring(2) else s
        require(h.length % 2 == 0) { "odd hex" }
        return ByteArray(h.length / 2) { Integer.parseInt(h.substring(it * 2, it * 2 + 2), 16).toByte() }
    }
}
