package com.ola.companion.sola

/**
 * UDS seed/key for Ola S1 ECUs, transcribed from Sola 1.0.5 `dev.sola.core.SeedKey`.
 * The whole point of the security demo: this key derivation lives entirely in the
 * client, so anyone with the app can unlock the ECU without a per-vehicle secret.
 */
object SeedKey {

    enum class Ecu(val label: String, val txId: Int, val rxId: Int, val vigLevel01: IntArray, val vigOther: IntArray) {
        BMS("BMS", 0x78E, 0x7B1, intArrayOf(54, 43, 79, 19), intArrayOf(77, 13, 53, 47)),
        VCU("VCU", 0x786, 0x7B0, intArrayOf(99, 61, 69, 19), intArrayOf(30, 43, 4, 62)),
        MCU("MCU", 0x7A6, 0x7B4, intArrayOf(39, 67, 2, 23), intArrayOf(39, 67, 2, 23));

        fun vig(level: String): IntArray = if (level == "01") vigLevel01 else vigOther
    }

    private val HEX = "0123456789ABCDEF".toCharArray()
    private val MOD255_MULT = intArrayOf(7, 5, 1, 8)
    private val XOR_CONST = intArrayOf(23, 67, 8, 45)

    fun generateKey(ecu: Ecu, level: String, seed: ByteArray): String {
        require(seed.isNotEmpty()) { "Seed must not be empty" }
        return if (seed.size == 8) modern(ecu.vig(level), seed) else legacy(level, seed)
    }

    /** Accepts a hex seed string ("3E8A1104" or 8-byte hex) and returns the hex key. */
    fun fromHex(ecu: Ecu, level: String, hexSeed: String): String {
        val clean = hexSeed.trim().removePrefix("0x").replace(" ", "")
        val bytes = ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return generateKey(ecu, level, bytes)
    }

    private fun asciiHexDigit(value: Int): Int = when (value) {
        in 48..57 -> value - 48
        in 65..70 -> value - 55
        else -> 0
    }

    private fun hexPair(first: Int, second: Int): Int = asciiHexDigit(second) * 16 + asciiHexDigit(first)

    private fun modern(vig: IntArray, seed: ByteArray): String {
        val s = IntArray(8) { seed[it].toInt() and 0xFF }
        val ordered = arrayOf(
            intArrayOf(s[2], s[1]), intArrayOf(s[4], s[3]),
            intArrayOf(s[6], s[5]), intArrayOf(s[0], s[7]),
        )
        val work = IntArray(4)
        for (i in 0 until 4) {
            var v = (hexPair(ordered[i][0], ordered[i][1]) - vig[i] + 127) % 127
            if (v < 0) v += 127
            work[i] = (((v * 91) + 75) % 127 * MOD255_MULT[i]) % 255 xor XOR_CONST[i]
        }
        val k = intArrayOf(work[0] xor work[1], work[1] xor work[2], work[2] xor work[3], work[0] xor work[3])
        val sb = StringBuilder(8)
        for (x in k) {
            sb.append(HEX[x and 0x0F])
            sb.append(HEX[(x ushr 4) and 0x0F])
        }
        return sb.toString()
    }

    private fun legacy(level: String, seed: ByteArray): String {
        if (level != "01" && level != "03") return "00".repeat(seed.size)
        return seed.joinToString("") { b ->
            val k = (((b.toInt() and 0xFF) xor 0x33) + 1 and 0xFF) xor 0x96
            "%02X".format(k)
        }
    }
}
