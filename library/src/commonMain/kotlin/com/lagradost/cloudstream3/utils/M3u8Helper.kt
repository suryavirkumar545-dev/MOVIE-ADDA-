package com.lagradost.cloudstream3.utils

import com.lagradost.cloudstream3.USER_AGENT
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.mvvm.logError

class M3u8Helper {
    data class M3u8Stream(
        val streamUrl: String,
        val quality: Int? = null,
        val headers: Map<String, String> = mapOf(),
    )

    suspend fun m3u8Generation(
        m3u8: M3u8Stream,
        returnThis: Boolean? = true,
    ): List<M3u8Stream> {
        return M3u8Helper2.m3u8Generation(m3u8, returnThis ?: true)
    }

    companion object {
        suspend fun generateM3u8(
            source: String,
            streamUrl: String,
            referer: String,
            quality: Int? = null,
            headers: Map<String, String> = mapOf(),
            name: String = source,
        ): List<ExtractorLink> {
            return M3u8Helper2.generateM3u8(source, streamUrl, referer, quality, headers, name)
        }
    }
}

object M3u8Helper2 {
    data class TsLink(
        val url: String,
        val time: Double?,
    )

    data class LazyHlsDownloadData(
        private val encryptionKey: ByteArray?,
        private val encryptionIv: ByteArray?,
        val isEncrypted: Boolean,
        val allTsLinks: List<TsLink>,
        val relativeUrl: String,
        val headers: Map<String, String>,
    ) {
        val size: Int get() = allTsLinks.size

        suspend fun resolveLink(index: Int): ByteArray {
            val ts = allTsLinks[index]
            val url = HlsPlaylistParser.UrlUtil.resolveToUrl(relativeUrl, ts.url).toString()
            val bytes = app.get(url, headers = headers).okhttpResponse.body.bytes()
            return if (isEncrypted && encryptionKey != null) {
                getDecrypted(encryptionKey, bytes, encryptionIv ?: ByteArray(16), index)
            } else {
                bytes
            }
        }

        suspend fun resolveLinkSafe(
            index: Int,
            tries: Int = 3,
            delayMs: Long = 1000L,
        ): ByteArray? = resolveLinkWhileSafe(index, tries, delayMs) { true }

        suspend fun resolveLinkWhileSafe(
            index: Int,
            tries: Int = 3,
            delayMs: Long = 1000L,
            predicate: () -> Boolean = { true },
        ): ByteArray? {
            var attempt = 0
            while (attempt < tries && predicate()) {
                try {
                    return resolveLink(index)
                } catch (e: Throwable) {
                    logError(e)
                    attempt++
                    if (attempt < tries) {
                        kotlinx.coroutines.delay(delayMs)
                    }
                }
            }
            return null
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is LazyHlsDownloadData) return false
            return encryptionKey.contentEquals(other.encryptionKey) &&
                encryptionIv.contentEquals(other.encryptionIv) &&
                isEncrypted == other.isEncrypted &&
                allTsLinks == other.allTsLinks &&
                relativeUrl == other.relativeUrl &&
                headers == other.headers
        }

        override fun hashCode(): Int {
            var result = encryptionKey?.contentHashCode() ?: 0
            result = 31 * result + (encryptionIv?.contentHashCode() ?: 0)
            result = 31 * result + isEncrypted.hashCode()
            result = 31 * result + allTsLinks.hashCode()
            result = 31 * result + relativeUrl.hashCode()
            result = 31 * result + headers.hashCode()
            return result
        }
    }

    fun getDecrypted(
        secretKey: ByteArray,
        data: ByteArray,
        iv: ByteArray = ByteArray(16),
        sequenceNumber: Int = 0,
    ): ByteArray {
        return try {
            val actualIv = if (iv.all { it == 0.toByte() } && sequenceNumber > 0) {
                ByteArray(16).apply {
                    this[12] = ((sequenceNumber shr 24) and 0xFF).toByte()
                    this[13] = ((sequenceNumber shr 16) and 0xFF).toByte()
                    this[14] = ((sequenceNumber shr 8) and 0xFF).toByte()
                    this[15] = (sequenceNumber and 0xFF).toByte()
                }
            } else {
                iv
            }
            val cipher = javax.crypto.Cipher.getInstance("AES/CBC/PKCS5Padding")
            val keySpec = javax.crypto.spec.SecretKeySpec(secretKey, "AES")
            val ivSpec = javax.crypto.spec.IvParameterSpec(actualIv)
            cipher.init(javax.crypto.Cipher.DECRYPT_MODE, keySpec, ivSpec)
            cipher.doFinal(data)
        } catch (e: Throwable) {
            logError(e)
            data
        }
    }

    suspend fun m3u8Generation(
        m3u8: M3u8Helper.M3u8Stream,
        returnThis: Boolean = true,
    ): List<M3u8Helper.M3u8Stream> {
        val list = mutableListOf<M3u8Helper.M3u8Stream>()
        if (returnThis) {
            list.add(m3u8)
        }
        try {
            val response = app.get(m3u8.streamUrl, headers = m3u8.headers)
            val text = response.text
            if (text.contains("#EXT-X-STREAM-INF")) {
                val parsed = HlsPlaylistParser.parse(m3u8.streamUrl, text)
                for (variant in parsed.variants) {
                    val q = variant.format.height.takeIf { it > 0 }
                    list.add(
                        M3u8Helper.M3u8Stream(
                            streamUrl = variant.url.toString(),
                            quality = q,
                            headers = m3u8.headers,
                        )
                    )
                }
            }
        } catch (e: Throwable) {
            logError(e)
        }
        return list.distinctBy { it.streamUrl }
    }

    suspend fun generateM3u8(
        source: String,
        streamUrl: String,
        referer: String,
        quality: Int? = null,
        headers: Map<String, String> = mapOf(),
        name: String = source,
    ): List<ExtractorLink> {
        val mergedHeaders = buildMap {
            put("User-Agent", USER_AGENT)
            putAll(headers)
            if (referer.isNotBlank() && keys.none { it.equals("referer", ignoreCase = true) }) {
                put("Referer", referer)
            }
        }
        val streams = m3u8Generation(
            M3u8Helper.M3u8Stream(streamUrl, quality, mergedHeaders),
            returnThis = true
        )
        return streams.map { stream ->
            newExtractorLink(
                source = source,
                name = name,
                url = stream.streamUrl,
                type = ExtractorLinkType.M3U8,
            ) {
                this.referer = referer
                this.quality = stream.quality ?: quality ?: Qualities.Unknown.value
                this.headers = stream.headers
            }
        }
    }

    suspend fun hslLazy(
        m3u8: M3u8Helper.M3u8Stream,
        selectBest: Boolean = true,
        requireAudio: Boolean = true,
        maxDepth: Int = 5,
    ): LazyHlsDownloadData {
        var currentUrl = m3u8.streamUrl
        var depth = 0
        var content = ""

        while (depth < maxDepth) {
            content = app.get(currentUrl, headers = m3u8.headers).text
            if (content.contains("#EXT-X-STREAM-INF")) {
                val parsed = HlsPlaylistParser.parse(currentUrl, content)
                val candidates = if (requireAudio) {
                    parsed.variants.filter { it.mustContainAudio(parsed) }.ifEmpty { parsed.variants }
                } else {
                    parsed.variants
                }
                val chosen = if (selectBest) {
                    candidates.maxByOrNull { it.format.height.coerceAtLeast(it.format.bitrate) }
                } else {
                    candidates.minByOrNull { it.format.height.takeIf { h -> h > 0 } ?: Int.MAX_VALUE }
                }
                if (chosen == null) break
                currentUrl = chosen.url.toString()
                depth++
            } else {
                break
            }
        }

        val lines = content.lines().map { it.trim() }
        val tsLinks = mutableListOf<TsLink>()
        var isEncrypted = false
        var keyBytes: ByteArray? = null
        var ivBytes: ByteArray? = null
        var currentDuration: Double? = null

        for (line in lines) {
            when {
                line.isEmpty() -> continue
                line.startsWith("#EXT-X-KEY:") -> {
                    if (line.contains("METHOD=AES-128")) {
                        isEncrypted = true
                        val uriMatch = Regex("""URI="([^"]+)"""").find(line)?.groupValues?.getOrNull(1)
                        if (uriMatch != null) {
                            val keyUrl = HlsPlaylistParser.UrlUtil.resolveToUrl(currentUrl, uriMatch).toString()
                            keyBytes = runCatching {
                                app.get(keyUrl, headers = m3u8.headers).okhttpResponse.body.bytes()
                            }.getOrNull()
                        }
                        val ivMatch = Regex("""IV=0x([0-9a-fA-F]+)""").find(line)?.groupValues?.getOrNull(1)
                        if (ivMatch != null) {
                            val padded = ivMatch.padStart(32, '0')
                            ivBytes = ByteArray(16) { idx ->
                                padded.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
                            }
                        }
                    }
                }
                line.startsWith("#EXTINF:") -> {
                    currentDuration = line.removePrefix("#EXTINF:")
                        .substringBefore(",")
                        .trim()
                        .toDoubleOrNull()
                }
                line.startsWith("#") -> continue
                else -> {
                    tsLinks.add(TsLink(url = line, time = currentDuration))
                    currentDuration = null
                }
            }
        }

        return LazyHlsDownloadData(
            encryptionKey = keyBytes,
            encryptionIv = ivBytes,
            isEncrypted = isEncrypted,
            allTsLinks = tsLinks,
            relativeUrl = currentUrl,
            headers = m3u8.headers,
        )
    }
}
