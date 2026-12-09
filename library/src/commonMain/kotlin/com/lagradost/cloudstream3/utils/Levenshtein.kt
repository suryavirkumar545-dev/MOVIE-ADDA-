package com.lagradost.cloudstream3.utils

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object Levenshtein {
    private fun distance(s1: String, s2: String): Int {
        if (s1 == s2) return 0
        if (s1.isEmpty()) return s2.length
        if (s2.isEmpty()) return s1.length

        var prev = IntArray(s2.length + 1) { it }
        var curr = IntArray(s2.length + 1)

        for (i in 1..s1.length) {
            curr[0] = i
            val c1 = s1[i - 1]
            for (j in 1..s2.length) {
                val cost = if (c1 == s2[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[s2.length]
    }

    fun ratio(s1: String, s2: String, processor: (String) -> String = { it }): Int {
        val a = processor(s1)
        val b = processor(s2)
        val totalLen = a.length + b.length
        if (totalLen == 0) return 100
        val dist = distance(a, b)
        val maxLen = max(a.length, b.length)
        return (((maxLen - dist).toDouble() / maxLen.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    }

    fun partialRatio(s1: String, s2: String, processor: (String) -> String = { it }): Int {
        val a = processor(s1)
        val b = processor(s2)
        if (a.isEmpty() && b.isEmpty()) return 100
        if (a.isEmpty() || b.isEmpty()) return 0

        val (shorter, longer) = if (a.length <= b.length) a to b else b to a
        val windowLen = shorter.length
        var best = 0
        for (i in 0..(longer.length - windowLen)) {
            val sub = longer.substring(i, i + windowLen)
            val score = ratio(shorter, sub)
            if (score > best) best = score
            if (best == 100) return 100
        }
        return best
    }
}
