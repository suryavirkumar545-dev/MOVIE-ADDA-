@file:OptIn(ExperimentalUuidApi::class)

package com.lagradost.cloudstream3.utils

import com.lagradost.cloudstream3.AudioFile
import com.lagradost.cloudstream3.IDownloadableMinimum
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.USER_AGENT
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.extractors.*
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.mvvm.suspendSafeApiCall
import com.lagradost.cloudstream3.utils.Coroutines.atomicListOf
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.takeFrom
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid
import kotlin.uuid.toKotlinUuid

val WIDEVINE_DRM_UUID: Uuid = Uuid.parse("edef8ba9-79d6-4ace-a3c8-27dcd51d21ed")
val PLAYREADY_DRM_UUID: Uuid = Uuid.parse("9a04f079-9840-4286-ab92-e65be0885f95")
val CLEARKEY_DRM_UUID: Uuid = Uuid.parse("e2719d58-a985-b3c9-781a-b030af78d30e")

val WIDEVINE_UUID: UUID = WIDEVINE_DRM_UUID.toJavaUuid()
val PLAYREADY_UUID: UUID = PLAYREADY_DRM_UUID.toJavaUuid()
val CLEARKEY_UUID: UUID = CLEARKEY_DRM_UUID.toJavaUuid()

enum class ExtractorLinkType {
    VIDEO,
    M3U8,
    DASH,
    TORRENT,
    MAGNET;

    fun getMimeType(): String = when (this) {
        VIDEO -> "video/mp4"
        M3U8 -> "application/x-mpegURL"
        DASH -> "application/dash+xml"
        TORRENT, MAGNET -> "application/x-bittorrent"
    }
}

val INFER_TYPE: ExtractorLinkType = ExtractorLinkType.VIDEO

enum class Qualities(var value: Int, val defaultPriority: Int = value) {
    Unknown(400, 0),
    P144(144, 1),
    P240(240, 2),
    P360(360, 3),
    P480(480, 4),
    P720(720, 5),
    P1080(1080, 6),
    P1440(1440, 7),
    P2160(2160, 8);

    companion object {
        fun getStringByInt(qual: Int?): String {
            return when (qual) {
                0, null, Unknown.value -> ""
                P144.value -> "144p"
                P240.value -> "240p"
                P360.value -> "360p"
                P480.value -> "480p"
                P720.value -> "720p"
                P1080.value -> "1080p"
                P1440.value -> "1440p"
                P2160.value -> "2160p"
                else -> "${qual}p"
            }
        }

        fun getStringByIntFull(qual: Int): String {
            return when (qual) {
                0, Unknown.value -> "Unknown"
                else -> getStringByInt(qual)
            }
        }
    }
}

fun getQualityFromName(qualityName: String?): Int {
    if (qualityName == null) return Qualities.Unknown.value
    val match = Regex("(\\d{3,4})[pP]?").find(qualityName)?.groupValues?.getOrNull(1)?.toIntOrNull()
    if (match != null) return match
    return when (qualityName.trim().uppercase()) {
        "4K", "UHD", "2160P" -> Qualities.P2160.value
        "2K", "QHD", "1440P" -> Qualities.P1440.value
        "FHD", "FULL HD", "1080P" -> Qualities.P1080.value
        "HD", "720P" -> Qualities.P720.value
        "SD", "480P" -> Qualities.P480.value
        "360P" -> Qualities.P360.value
        "240P" -> Qualities.P240.value
        "144P" -> Qualities.P144.value
        else -> Qualities.Unknown.value
    }
}

@Serializable
open class ExtractorLink(
    open val source: String,
    open val name: String,
    override val url: String,
    override var referer: String = "",
    open var quality: Int = Qualities.Unknown.value,
    override var headers: Map<String, String> = mapOf(),
    open var extractorData: String? = null,
    open var type: ExtractorLinkType = ExtractorLinkType.VIDEO,
    open var audioTracks: List<AudioFile> = emptyList(),
) : IDownloadableMinimum {

    constructor(
        source: String,
        name: String,
        url: String,
        referer: String,
        quality: Int,
        type: ExtractorLinkType,
        headers: Map<String, String> = mapOf(),
        extractorData: String? = null,
    ) : this(source, name, url, referer, quality, headers, extractorData, type, emptyList())

    constructor(
        source: String,
        name: String,
        url: String,
        referer: String,
        quality: Int?,
        type: ExtractorLinkType,
        headers: Map<String, String> = mapOf(),
        extractorData: String? = null,
    ) : this(source, name, url, referer, quality ?: Qualities.Unknown.value, headers, extractorData, type, emptyList())

    constructor(
        source: String,
        name: String,
        url: String,
        referer: String,
        quality: Int,
        isM3u8: Boolean = false,
        headers: Map<String, String> = mapOf(),
        extractorData: String? = null,
        isDash: Boolean = false,
    ) : this(
        source = source,
        name = name,
        url = url,
        referer = referer,
        quality = quality,
        headers = headers,
        extractorData = extractorData,
        type = when {
            isDash -> ExtractorLinkType.DASH
            isM3u8 -> ExtractorLinkType.M3U8
            else -> ExtractorLinkType.VIDEO
        },
        audioTracks = emptyList()
    )

    val isM3u8: Boolean
        get() = type == ExtractorLinkType.M3U8

    val isDash: Boolean
        get() = type == ExtractorLinkType.DASH

    fun getAllHeaders(): Map<String, String> = buildMap {
        putAll(headers)
        if (referer.isNotBlank() && keys.none { it.equals("referer", ignoreCase = true) }) {
            put("Referer", referer)
        }
    }

    suspend fun getVideoSize(timeoutSeconds: Long = 3L): Long? {
        if (type != ExtractorLinkType.VIDEO) return null
        return withTimeoutOrNull(timeoutSeconds * 1000L) {
            try {
                val res = app.head(url, headers = getAllHeaders(), referer = referer.ifBlank { null })
                res.headers["Content-Length"]?.toLongOrNull()
                    ?: res.headers["content-length"]?.toLongOrNull()
            } catch (_: Throwable) {
                null
            }
        }
    }

    override fun toString(): String {
        return "ExtractorLink(source=$source, name=$name, url=$url, referer=$referer, quality=$quality, type=$type)"
    }
}

open class DrmExtractorLink(
    override val source: String,
    override val name: String,
    override val url: String,
    override var referer: String = "",
    override var quality: Int = Qualities.Unknown.value,
    override var type: ExtractorLinkType = ExtractorLinkType.DASH,
    override var headers: Map<String, String> = mapOf(),
    override var extractorData: String? = null,
    open var kid: String? = null,
    open var key: String? = null,
    open var uuid: Uuid = WIDEVINE_DRM_UUID,
    open var kty: String? = "oct",
    open var keyRequestParameters: HashMap<String, String> = hashMapOf(),
    open var licenseUrl: String? = null,
) : ExtractorLink(source, name, url, referer, quality, headers, extractorData, type) {

    constructor(
        source: String,
        name: String,
        url: String,
        referer: String = "",
        quality: Int?,
        type: ExtractorLinkType = ExtractorLinkType.DASH,
        headers: Map<String, String> = mapOf(),
        extractorData: String? = null,
        kid: String? = null,
        key: String? = null,
        uuid: Uuid = WIDEVINE_DRM_UUID,
        kty: String? = "oct",
        keyRequestParameters: HashMap<String, String> = hashMapOf(),
        licenseUrl: String? = null,
    ) : this(
        source,
        name,
        url,
        referer,
        quality ?: Qualities.Unknown.value,
        type,
        headers,
        extractorData,
        kid,
        key,
        uuid,
        kty,
        keyRequestParameters,
        licenseUrl
    )
}

data class PlayListItem(
    val url: String,
    val durationUs: Long,
)

data class ExtractorLinkPlayList(
    override val source: String,
    override val name: String,
    val playlist: List<PlayListItem>,
    override var referer: String = "",
    override var quality: Int = Qualities.Unknown.value,
    override var headers: Map<String, String> = mapOf(),
    override var extractorData: String? = null,
    override var type: ExtractorLinkType = ExtractorLinkType.VIDEO,
    override var audioTracks: List<AudioFile> = emptyList(),
) : ExtractorLink(
    source = source,
    name = name,
    url = playlist.firstOrNull()?.url ?: "",
    referer = referer,
    quality = quality,
    headers = headers,
    extractorData = extractorData,
    type = type,
    audioTracks = audioTracks
) {
    constructor(
        source: String,
        name: String,
        playlist: List<PlayListItem>,
        referer: String,
        quality: Int,
        isM3u8: Boolean = false,
        headers: Map<String, String> = mapOf(),
        extractorData: String? = null,
    ) : this(
        source,
        name,
        playlist,
        referer,
        quality,
        headers,
        extractorData,
        if (isM3u8) ExtractorLinkType.M3U8 else ExtractorLinkType.VIDEO,
        emptyList()
    )
}

fun Long.toUs(): Long = this * 1_000L

private fun inferExtractorLinkType(url: String, requested: ExtractorLinkType): ExtractorLinkType {
    if (requested != INFER_TYPE) return requested
    val lower = url.lowercase()
    return when {
        lower.startsWith("magnet:") -> ExtractorLinkType.MAGNET
        lower.contains(".torrent") -> ExtractorLinkType.TORRENT
        lower.contains(".m3u8") -> ExtractorLinkType.M3U8
        lower.contains(".mpd") -> ExtractorLinkType.DASH
        else -> ExtractorLinkType.VIDEO
    }
}

suspend fun newExtractorLink(
    source: String,
    name: String,
    url: String,
    type: ExtractorLinkType = INFER_TYPE,
    initializer: suspend ExtractorLink.() -> Unit = {},
): ExtractorLink {
    val resolvedType = inferExtractorLinkType(url, type)
    val link = ExtractorLink(
        source = source,
        name = name,
        url = url,
        referer = "",
        quality = Qualities.Unknown.value,
        type = resolvedType,
    )
    link.initializer()
    return link
}

suspend fun newDrmExtractorLink(
    source: String,
    name: String,
    url: String,
    type: ExtractorLinkType = INFER_TYPE,
    uuid: UUID = WIDEVINE_UUID,
    initializer: suspend DrmExtractorLink.() -> Unit = {},
): DrmExtractorLink {
    val resolvedType = inferExtractorLinkType(url, type)
    val link = DrmExtractorLink(
        source = source,
        name = name,
        url = url,
        type = resolvedType,
        uuid = uuid.toKotlinUuid()
    )
    link.initializer()
    return link
}

abstract class ExtractorApi {
    abstract val name: String
    abstract val mainUrl: String
    abstract val requiresReferer: Boolean

    var sourcePlugin: String? = null

    open fun getExtractorUrl(id: String): String = id

    open suspend fun getUrl(
        url: String,
        referer: String? = null,
    ): List<ExtractorLink>? = null

    open suspend fun getUrl(
        url: String,
        referer: String? = null,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit,
    ) {
        getUrl(url, referer)?.forEach(callback)
    }

    suspend fun getSafeUrl(
        url: String,
        referer: String? = null,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit,
    ) {
        try {
            getUrl(url, referer, subtitleCallback, callback)
        } catch (e: Exception) {
            logError(e)
        }
    }
}

val schemaStripRegex = Regex("""^(https?://)?(www\.)?""")

fun ExtractorApi.fixUrl(url: String): String {
    if (url.startsWith("http") || url.isEmpty()) return url
    if (url.startsWith("//")) return "https:$url"
    return try {
        URLBuilder(Url(mainUrl)).takeFrom(url).buildString()
    } catch (_: Throwable) {
        "${mainUrl.trimEnd('/')}/${url.trimStart('/')}"
    }
}

fun httpsify(url: String): String {
    return when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("http://") -> url.replaceFirst("http://", "https://")
        else -> url
    }
}

fun getPacked(string: String): String? {
    val match = Regex("""eval\(function\(p,a,c,k,e,[rd]\).*?\)\)""", RegexOption.DOT_MATCHES_ALL)
        .find(string)
    return match?.value
}

fun getAndUnpack(string: String): String {
    val packed = getPacked(string) ?: return string
    return JsUnpacker(packed).unpack() ?: string
}

suspend fun getPostForm(requestUrl: String, html: String): String? {
    val formRegex = Regex("""<form[^>]*action="([^"]*)"[^>]*>(.*?)</form>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val inputRegex = Regex("""<input[^>]*name="([^"]*)"[^>]*value="([^"]*)"[^>]*>""", RegexOption.IGNORE_CASE)
    val formMatch = formRegex.find(html) ?: return null
    val action = formMatch.groupValues[1].ifBlank { requestUrl }
    val formBody = formMatch.groupValues[2]
    val data = mutableMapOf<String, String>()
    for (input in inputRegex.findAll(formBody)) {
        data[input.groupValues[1]] = input.groupValues[2]
    }
    return suspendSafeApiCall {
        app.post(
            action,
            data = data,
            headers = mapOf("User-Agent" to USER_AGENT),
            referer = requestUrl
        ).text
    }
}

suspend fun unshortenLinkSafe(url: String): String {
    return try {
        if (ShortLink.isShortLink(url)) {
            ShortLink.unshorten(url)
        } else {
            url
        }
    } catch (_: Throwable) {
        url
    }
}

val extractorApis: AtomicMutableList<ExtractorApi> = atomicListOf(
    Acefile(),
    Blogger(),
    ByseSX(),
    Cda(),
    CloudMailRu(),
    ContentX(),
    Dailymotion(),
    DoodLaExtractor(),
    Embedgram(),
    EmturbovidExtractor(),
    Evoload(),
    Fastream(),
    Filegram(),
    FilemoonV2(),
    Filesim(),
    Firestream(),
    Flyfile(),
    GDMirrorbot(),
    GUpload(),
    GamoVideo(),
    Gdriveplayer(),
    Gofile(),
    GoodstreamExtractor(),
    HDMomPlayer(),
    HDPlayerSystem(),
    HubCloud(),
    HubuCloud(),
    Hxfile(),
    InternetArchive(),
    Jeniusplay(),
    Krakenfiles(),
    Linkbox(),
    LuluStream(),
    MailRu(),
    Maxstream(),
    Mediafire(),
    MixDrop(),
    Moviehab(),
    Mp4Upload(),
    Mvidoo(),
    Odnoklassniki(),
    OkRuSSL(),
    PeaceMakerst(),
    PixelDrain(),
    PixelDrainDev(),
    PlayLtXyz(),
    PlayerVoxzer(),
    Playmate(),
    Rabbitstream(),
    RapidVid(),
    SBPlay(),
    SecvideoOnline(),
    Sendvid(),
    SibNet(),
    Sobreatsesuyp(),
    StreamEmbed(),
    StreamSB(),
    StreamSilk(),
    StreamTape(),
    StreamWishExtractor(),
    Streamcash(),
    Streamhub2(),
    Streamlare(),
    StreamoUpload(),
    Streamplay(),
    Supervideo(),
    TRsTX(),
    Tantifilm(),
    TauVideo(),
    Up4Stream(),
    UpstreamExtractor(),
    Uqload(),
    Userload(),
    Userscloud(),
    Uservideo(),
    Vicloud(),
    VidHidePro(),
    VidMoxy(),
    VidStack(),
    Vidara(),
    Videa(),
    VideoSeyred(),
    Vidmoly(),
    Vido(),
    Vidoza(),
    Vids(),
    Vidsonic(),
    VinovoTo(),
    VinovoSi(),
    VkExtractor(),
    Voe(),
    Vtbe(),
    WatchSB(),
    Wibufile(),
    XStreamCdn(),
    YourUpload(),
    YoutubeExtractor(),
    YoutubeShortLinkExtractor(),
    Zplayer(),
)

fun getExtractorApiFromName(name: String): ExtractorApi {
    return extractorApis.firstOrNull { it.name.equals(name, ignoreCase = true) }
        ?: extractorApis.first()
}

fun requireReferer(name: String): Boolean {
    return extractorApis.firstOrNull { it.name.equals(name, ignoreCase = true) }?.requiresReferer ?: false
}

suspend fun loadExtractor(
    url: String,
    subtitleCallback: (SubtitleFile) -> Unit,
    callback: (ExtractorLink) -> Unit,
): Boolean = loadExtractor(url, null, subtitleCallback, callback)

suspend fun loadExtractor(
    url: String,
    referer: String? = null,
    subtitleCallback: (SubtitleFile) -> Unit,
    callback: (ExtractorLink) -> Unit,
): Boolean {
    val currentLink = unshortenLinkSafe(url)
    val stripped = schemaStripRegex.replace(currentLink, "")
    val apis = extractorApis.toList()
    for (extractor in apis) {
        val extractorUrl = schemaStripRegex.replace(extractor.mainUrl, "")
        if (extractorUrl.isNotBlank() && stripped.startsWith(extractorUrl, ignoreCase = true)) {
            extractor.getSafeUrl(currentLink, referer, subtitleCallback, callback)
            return true
        }
    }
    return false
}
