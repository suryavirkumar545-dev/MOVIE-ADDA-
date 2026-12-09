package com.lagradost.cloudstream3.utils

import kotlin.math.pow

class JsHunter(private val hunterJS: String?) {
    fun detect(): Boolean {
        val js = hunterJS ?: return false
        return HUNTER_REGEX.containsMatchIn(js)
    }

    fun dehunt(): String? {
        val js = hunterJS ?: return null
        return try {
            val match = HUNTER_REGEX.find(js) ?: return null
            val h = match.groupValues[1]
            val n = match.groupValues[3]
            val t = match.groupValues[4].toInt()
            val e = match.groupValues[5].toInt()

            val sb = StringBuilder()
            var i = 0
            while (i < h.length) {
                val s = StringBuilder()
                while (i < h.length && h[i] != n[e]) {
                    s.append(h[i])
                    i++
                }
                i++
                var str = s.toString()
                for (j in n.indices) {
                    str = str.replace(n[j].toString(), j.toString())
                }
                val code = decodeBase(str, e) - t
                if (code >= 0) {
                    sb.append(code.toChar())
                }
            }
            sb.toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeBase(str: String, base: Int): Int {
        val charset = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ+/"
        val sub = charset.substring(0, base)
        var result = 0
        val reversed = str.reversed()
        for (idx in reversed.indices) {
            val digit = sub.indexOf(reversed[idx])
            if (digit >= 0) {
                result += (digit * base.toDouble().pow(idx)).toInt()
            }
        }
        return result
    }

    companion object {
        private val HUNTER_REGEX = Regex(
            """eval\(function\(h,u,n,t,e,r\).*?\("([^"]+)",(\d+),"([^"]+)",(\d+),(\d+),(\d+)\)""",
            RegexOption.DOT_MATCHES_ALL
        )
    }
}
