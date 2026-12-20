package com.mobitech.arrovexa.game.generator

/**
 * SplitMix64: a tiny, fast, platform-independent PRNG. The same seed produces the same puzzles on
 * every device and on any future port (e.g. iOS), which keeps daily challenges and level numbers
 * consistent everywhere.
 */
class SeededRandom(seed: Long) {
    private var state: Long = seed

    fun nextLong(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    /** Uniform in [0, bound). */
    fun nextInt(bound: Int): Int {
        require(bound > 0)
        return ((nextLong() ushr 1) % bound).toInt()
    }

    /** Uniform in [from, to] inclusive. */
    fun nextInt(from: Int, to: Int): Int = from + nextInt(to - from + 1)

    fun nextDouble(): Double = (nextLong() ushr 11) * (1.0 / (1L shl 53))

    fun chance(p: Double): Boolean = nextDouble() < p

    fun <T> shuffle(list: MutableList<T>) {
        for (i in list.size - 1 downTo 1) {
            val j = nextInt(i + 1)
            val t = list[i]; list[i] = list[j]; list[j] = t
        }
    }

    fun shuffle(arr: IntArray) {
        for (i in arr.size - 1 downTo 1) {
            val j = nextInt(i + 1)
            val t = arr[i]; arr[i] = arr[j]; arr[j] = t
        }
    }

    companion object {
        /** Mixes several values into a well-distributed seed. */
        fun mix(vararg parts: Long): Long {
            var h = 0x2545F4914F6CDD1DL
            for (p in parts) {
                h = h xor p
                h *= -0x4b47d5b1b5a6a5b5L
                h = h xor (h ushr 29)
            }
            return h
        }

        fun hashString(s: String): Long {
            var h = -0x340d631b7bdddcdbL
            for (ch in s) {
                h = h xor ch.code.toLong()
                h *= 0x100000001b3L
            }
            return h
        }
    }
}
