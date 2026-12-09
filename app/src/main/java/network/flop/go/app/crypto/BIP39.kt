package network.flop.go.app.crypto

import android.content.Context

/** Loads the BIP39 English wordlist from assets. */
object BIP39 {
    @Volatile private var cached: List<String>? = null

    fun wordlist(context: Context): List<String> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val words = context.assets.open("bip39_english.txt")
                .bufferedReader(Charsets.UTF_8)
                .readText()
                .split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            require(words.size == 2048) { "wordlist size ${words.size}" }
            cached = words
            return words
        }
    }
}
