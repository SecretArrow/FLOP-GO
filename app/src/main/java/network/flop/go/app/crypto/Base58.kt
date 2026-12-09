package network.flop.go.app.crypto

/** Bitcoin-style Base58 encoding (no checksum), used by SS58 and did:key. */
object Base58 {
    private const val ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    private val INDEX = IntArray(128) { -1 }.also { ALPHABET.forEachIndexed { i, c -> it[c.code] = i } }

    fun encode(input: ByteArray): String {
        if (input.isEmpty()) return ""
        var zeros = 0
        while (zeros < input.size && input[zeros] == 0.toByte()) zeros++
        // big-number base conversion (input -> base 58 digits)
        val digits = mutableListOf<Int>()
        for (i in zeros until input.size) {
            var carry = input[i].toInt() and 0xFF
            for (j in digits.indices) {
                carry += digits[j] shl 8
                digits[j] = carry % 58
                carry /= 58
            }
            while (carry > 0) {
                digits.add(carry % 58)
                carry /= 58
            }
        }
        val sb = StringBuilder()
        for (i in 0 until zeros) sb.append('1')
        // digits are little-endian; emit in reverse, skipping leading zero digits
        var start = digits.size
        while (start > 0 && digits[start - 1] == 0) start--
        for (i in start - 1 downTo 0) sb.append(ALPHABET[digits[i]])
        return sb.toString()
    }

    fun decode(input: String): ByteArray {
        require(input.isNotEmpty()) { "empty input" }
        var zeros = 0
        while (zeros < input.length && input[zeros] == '1') zeros++
        val bytes = mutableListOf<Int>(0)
        for (i in zeros until input.length) {
            val c = input[i]
            require(c.code < 128 && INDEX[c.code] >= 0) { "invalid base58 char" }
            var carry = INDEX[c.code]
            for (j in bytes.indices) {
                carry += bytes[j] * 58
                bytes[j] = carry and 0xFF
                carry = carry shr 8
            }
            while (carry > 0) {
                bytes.add(carry and 0xFF)
                carry = carry shr 8
            }
        }
        val out = ByteArray(zeros + bytes.size)
        // bytes little-endian -> reverse into big-endian
        for (i in bytes.indices) out[zeros + bytes.size - 1 - i] = bytes[i].toByte()
        return out
    }
}
