package com.regina.quizisland.data

/**
 * SplitMix64, stepped exactly like the iOS `SeededGenerator`, plus Swift's own
 * `next(upperBound:)` (Lemire's method) and Fisher–Yates `shuffled(using:)`.
 * With the same seed this yields the same Daily Challenge set as the iPhone.
 */
class SwiftRandom(seed: Long) {
    private var state: ULong = seed.toULong()

    fun next(): ULong {
        state += 0x9E3779B97F4A7C15uL
        var z = state
        z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9uL
        z = (z xor (z shr 27)) * 0x94D049BB133111EBuL
        return z xor (z shr 31)
    }

    /** A value in 0 until [upperBound], like Swift's `next(upperBound:)`. */
    fun nextBelow(upperBound: Int): Int {
        require(upperBound > 0)
        val bound = upperBound.toULong()
        var random = next()
        var (high, low) = multiplyFull(random, bound)
        if (low < bound) {
            val t = (0uL - bound) % bound
            while (low < t) {
                random = next()
                val m = multiplyFull(random, bound)
                high = m.first
                low = m.second
            }
        }
        return high.toInt()
    }

    fun <T> shuffled(list: List<T>): List<T> {
        val out = list.toMutableList()
        var amount = out.size
        var index = 0
        while (amount > 1) {
            val r = nextBelow(amount)
            amount -= 1
            val other = index + r
            val tmp = out[index]; out[index] = out[other]; out[other] = tmp
            index += 1
        }
        return out
    }

    private fun multiplyFull(a: ULong, b: ULong): Pair<ULong, ULong> {
        val mask = 0xFFFFFFFFuL
        val aLo = a and mask
        val aHi = a shr 32
        val bLo = b and mask
        val bHi = b shr 32
        val ll = aLo * bLo
        val lh = aLo * bHi
        val hl = aHi * bLo
        val hh = aHi * bHi
        val mid = (ll shr 32) + (lh and mask) + (hl and mask)
        val high = hh + (lh shr 32) + (hl shr 32) + (mid shr 32)
        return high to a * b
    }
}
