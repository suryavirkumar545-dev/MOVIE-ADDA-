package com.lagradost.cloudstream3.providers

import com.lagradost.cloudstream3.HomePageList
import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageData
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.newHomePageResponse
import com.lagradost.cloudstream3.newLiveSearchResponse
import com.lagradost.cloudstream3.newLiveStreamLoadResponse
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.newExtractorLink
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Dynamic MainAPI provider for any user-added M3U / M3U8 playlist URL in Settings -> Custom Websites.
 */
class CustomM3uWebsiteProvider(
    siteName: String,
    private val playlistUrl: String
) : MainAPI() {
    override var name: String = siteName
    override var mainUrl: String = playlistUrl
    override var lang: String = "en"
    override val hasMainPage: Boolean = true
    override val hasQuickSearch: Boolean = true
    override val hasDownloadSupport: Boolean = false
    override val hasChromecastSupport: Boolean = true
    override val supportedTypes: Set<TvType> = setOf(TvType.Live, TvType.Movie)

    override val mainPage: List<MainPageData> = listOf(
        MainPageData(name = siteName, data = playlistUrl, horizontalImages = true)
    )

    private data class PlaylistItem(
        val title: String,
        val streamUrl: String,
        val logoUrl: String?,
        val group: String
    )

    @Volatile
    private var cachedItems: List<PlaylistItem>? = null

    private fun encode(s: String): String = URLEncoder.encode(s, "UTF-8")
    private fun decode(s: String): String = URLDecoder.decode(s, "UTF-8")

    private fun buildItemUrl(item: PlaylistItem): String {
        val sb = StringBuilder("$playlistUrl#custom_m3u?name=${encode(item.title)}&stream=${encode(item.streamUrl)}&group=${encode(item.group)}")
        if (!item.logoUrl.isNullOrBlank()) sb.append("&logo=${encode(item.logoUrl)}")
        return sb.toString()
    }

    private fun parseItemUrl(url: String): PlaylistItem? {
        val query = url.substringAfter("?", "")
        if (query.isBlank()) return null
        val params = query.split("&").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null else part.substring(0, idx) to decode(part.substring(idx + 1))
        }.toMap()
        val title = params["name"]?.takeIf { it.isNotBlank() } ?: return null
        val stream = params["stream"]?.takeIf { it.startsWith("http://") || it.startsWith("https://") } ?: return null
        return PlaylistItem(
            title = title,
            streamUrl = stream,
            logoUrl = params["logo"]?.takeIf { it.startsWith("http://") || it.startsWith("https://") },
            group = params["group"]?.takeIf { it.isNotBlank() } ?: name
        )
    }

    private suspend fun loadPlaylist(): List<PlaylistItem> {
        cachedItems?.let { if (it.isNotEmpty()) return it }

        val text = app.get(playlistUrl, timeout = 20).text
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val logoRegex = Regex("""tvg-logo="([^"]+)"""")
        val groupRegex = Regex("""group-title="([^"]+)"""")
        val out = ArrayList<PlaylistItem>()

        // If the user pasted a direct single HLS master playlist (#EXT-X-STREAM-INF), expose it directly as 1 playable stream
        if (lines.any { it.startsWith("#EXT-X-STREAM-INF") || it.startsWith("#EXTINF:") && !it.contains(",") }) {
            val single = listOf(PlaylistItem(title = name, streamUrl = playlistUrl, logoUrl = null, group = name))
            cachedItems = single
            return single
        }

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXTINF")) {
                val logo = logoRegex.find(line)?.groupValues?.getOrNull(1)
                    ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
                val group = groupRegex.find(line)?.groupValues?.getOrNull(1)
                    ?.takeIf { it.isNotBlank() } ?: name
                val title = line.substringAfterLast(",").trim().ifBlank { "$name #${out.size + 1}" }
                var j = i + 1
                while (j < lines.size && lines[j].startsWith("#")) j++
                if (j < lines.size) {
                    val stream = lines[j]
                    if (stream.startsWith("http://") || stream.startsWith("https://")) {
                        out.add(PlaylistItem(title, stream, logo, group))
                    }
                    i = j + 1
                    continue
                }
            }
            i++
        }

        val distinct = out.distinctBy { it.streamUrl }
        if (distinct.isNotEmpty()) cachedItems = distinct
        return distinct
    }

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        if (page > 1) return newHomePageResponse(emptyList<HomePageList>(), hasNext = false)
        val items = loadPlaylist()
        val grouped = items.groupBy { it.group }
        val sections = grouped.entries.take(12).map { (groupName, list) ->
            HomePageList(
                name = groupName,
                list = list.take(40).map { ch ->
                    newLiveSearchResponse(name = ch.title, url = buildItemUrl(ch), type = TvType.Live, fix = false) {
                        this.posterUrl = ch.logoUrl
                    }
                },
                isHorizontalImages = true
            )
        }
        return newHomePageResponse(sections, hasNext = false)
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val needle = query.trim().lowercase()
        if (needle.isBlank()) return emptyList()
        return loadPlaylist()
            .filter { it.title.lowercase().contains(needle) || it.group.lowercase().contains(needle) }
            .take(40)
            .map { ch ->
                newLiveSearchResponse(name = ch.title, url = buildItemUrl(ch), type = TvType.Live, fix = false) {
                    this.posterUrl = ch.logoUrl
                }
            }
    }

    override suspend fun quickSearch(query: String): List<SearchResponse> {
        if (query.trim().length < 2) return emptyList()
        return search(query).take(12)
    }

    override suspend fun load(url: String): LoadResponse? {
        val item = parseItemUrl(url) ?: return null
        return newLiveStreamLoadResponse(name = item.title, url = url, dataUrl = item.streamUrl) {
            this.posterUrl = item.logoUrl
            this.backgroundPosterUrl = item.logoUrl
            this.plot = "Custom M3U source: ${this@CustomM3uWebsiteProvider.name} (${item.group})"
            this.tags = listOf(item.group)
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val streamUrl = if ((data.startsWith("http://") || data.startsWith("https://")) && !data.contains("#custom_m3u?")) {
            data
        } else {
            parseItemUrl(data)?.streamUrl ?: return false
        }
        val linkType = if (streamUrl.lowercase().contains(".m3u8")) ExtractorLinkType.M3U8 else ExtractorLinkType.VIDEO
        callback.invoke(
            newExtractorLink(
                source = this.name,
                name = "${this.name} Stream",
                url = streamUrl,
                type = linkType
            ) {
                this.quality = Qualities.Unknown.value
            }
        )
        return true
    }
}
