package com.lagradost.cloudstream3.extractors

import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.utils.ExtractorApi
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.getQualityFromName
import com.lagradost.cloudstream3.utils.newExtractorLink
import com.lagradost.cloudstream3.utils.schemaStripRegex
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeStreamLinkHandlerFactory

actual open class YoutubeExtractor : ExtractorApi() {
    actual override val mainUrl = "https://www.youtube.com"
    actual override val requiresReferer = false
    actual override val name = "YouTube"

    companion object {
        private var ytVideos: MutableMap<String, String> = mutableMapOf()
    }

    actual override suspend fun getUrl(
        url: String,
        referer: String?,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit,
    ) {
        val link = YoutubeStreamLinkHandlerFactory.getInstance().fromUrl(
            url.replace(schemaStripRegex, "https://")
        )

        val extractor = object : YoutubeStreamExtractor(
            ServiceList.YouTube,
            link
        ) {}

        try {
            extractor.fetchPage()
        } catch (e: Exception) {
            logError(e)
            return
        }

        val hlsUrl = runCatching { extractor.hlsUrl }.getOrNull()
        if (!hlsUrl.isNullOrBlank()) {
            callback.invoke(
                newExtractorLink(
                    source = this.name,
                    name = this.name,
                    url = hlsUrl,
                    type = ExtractorLinkType.M3U8,
                )
            )
        }

        val dashUrl = runCatching { extractor.dashMpdUrl }.getOrNull()
        if (!dashUrl.isNullOrBlank()) {
            callback.invoke(
                newExtractorLink(
                    source = this.name,
                    name = "${this.name} DASH",
                    url = dashUrl,
                    type = ExtractorLinkType.DASH,
                )
            )
        }

        runCatching { extractor.videoStreams }.getOrNull()?.forEach { stream ->
            val streamUrl = stream.content
            if (!streamUrl.isNullOrBlank()) {
                callback.invoke(
                    newExtractorLink(
                        source = this.name,
                        name = "${this.name} ${stream.resolution ?: ""}".trim(),
                        url = streamUrl,
                        type = ExtractorLinkType.VIDEO,
                    ) {
                        this.quality = getQualityFromName(stream.resolution)
                    }
                )
            }
        }

        runCatching { extractor.subtitlesDefault }.getOrNull()?.forEach { sub ->
            val subUrl = sub.content
            if (!subUrl.isNullOrBlank()) {
                subtitleCallback.invoke(
                    SubtitleFile(
                        lang = sub.displayLanguageName ?: sub.languageTag ?: "Unknown",
                        url = subUrl
                    )
                )
            }
        }
    }
}
