package com.lagradost.cloudstream3.utils

class JsUnpacker(private val packedJS: String?) {
    fun detect(): Boolean {
        val js = packedJS?.replace(" ", "") ?: return false
        val regex = Regex("eval\\(function\\(p,a,c,k,e,[rd]")
        return regex.containsMatchIn(js)
    }

    fun unpack(): String? {
        val js = packedJS ?: return null
        return try {
            val regex = Regex(
                """\}\s*\('(.*)',\s*(\d+),\s*(\d+),\s*'(.*?)'\.split\('\|'\)""",
                RegexOption.DOT_MATCHES_ALL
            )
            val match = regex.find(js) ?: return null
            val payload = match.groupValues[1].replace("\\'", "'")
            val radix = match.groupValues[2].toIntOrNull() ?: return null
            val count = match.groupValues[3].toIntOrNull() ?: return null
            val symtab = match.groupValues[4].split("|")
            if (symtab.size < count) return null

            val unbaser = Unbaser(radix)
            Regex("""\b\w+\b""").replace(payload) { m ->
                val word = m.value
                val idx = unbaser.unbase(word)
                if (idx in symtab.indices && symtab[idx].isNotEmpty()) symtab[idx] else word
            }
        } catch (_: Exception) {
            null
        }
    }

    private class Unbaser(private val base: Int) {
        private val alphabet: String? = when (base) {
            in 2..36 -> null
            in 37..61 -> "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ".substring(0, base)
            62 -> "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
            95 -> " !\"#\$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~"
            else -> null
        }

        fun unbase(value: String): Int {
            if (alphabet == null) {
                return value.toIntOrNull(base) ?: -1
            }
            var result = 0
            for (ch in value) {
                val idx = alphabet.indexOf(ch)
                if (idx < 0) return -1
                result = result * base + idx
            }
            return result
        }
    }

    companion object {
        val c: List<String> = emptyList()
        val z: List<String> = emptyList()

        fun String.load(): String = this
    }
}
