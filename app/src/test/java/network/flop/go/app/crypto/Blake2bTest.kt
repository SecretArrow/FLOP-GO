package network.flop.go.app.crypto

import org.junit.Assert.assertEquals
import org.junit.Test

/** BLAKE2b unit tests (RFC 7693) against hashlib-generated vectors. */
class Blake2bTest {

    @Test
    fun `ss58pre hash matches vector`() {
        // blake2b-512("SS58PRE" || 0x2A || pub) — SS58 checksum basis
        val pub = Bytes.fromHex("b6cfb9f44270cf02bb4bff8ffd0068ef2584a18c0d005ade844d2b4997538c35")
        val input = "SS58PRE".toByteArray() + byteArrayOf(42.toByte()) + pub
        val hash = Blake2b.digest(input, 64)
        assertEquals(
            "224d48288105434ed0f282d5c46fc155e0b04adf9a3b19a52c6fb0ef6e519f180bc82d76e72a77b6f4bb361d290fb536079d325dd82074669ce916eed6fcdf0b",
            Bytes.hex(hash)
        )
    }

    @Test
    fun `blake2b-512 of abc official rfc vector`() {
        // RFC 7693 Appendix A: BLAKE2b-512("abc")
        val h = Blake2b.digest("abc".toByteArray(), 64)
        assertEquals(
            "ba80a53f981c4d0d6a2797b69f12f6e94c212f14685ac4b74b12bb6fdbffa2d1" +
                "7d87c5392aab792dc252d5de4533cc9518d38aa8dbf1925ab92386edd4009923",
            Bytes.hex(h)
        )
    }
}
