@file:OptIn(ExperimentalUuidApi::class)

package com.lagradost.cloudstream3.utils

import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.takeFrom
import java.io.IOException
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

object HlsPlaylistParser {

    data class DrmInitData(
        val schemeType: String?,
        val schemeDatas: Array<SchemeData>
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is DrmInitData) return false
            return schemeType == other.schemeType && schemeDatas.contentEquals(other.schemeDatas)
        }

        override fun hashCode(): Int {
            var result = schemeType?.hashCode() ?: 0
            result = 31 * result + schemeDatas.contentHashCode()
            return result
        }
    }

    data class SchemeData(
        val uuid: Uuid,
        val licenseServerUrl: String? = null,
        val mimeType: String,
        val data: ByteArray? = null
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is SchemeData) return false
            return uuid == other.uuid &&
                licenseServerUrl == other.licenseServerUrl &&
                mimeType == other.mimeType &&
                data.contentEquals(other.data)
        }

        override fun hashCode(): Int {
            var result = uuid.hashCode()
            result = 31 * result + (licenseServerUrl?.hashCode() ?: 0)
            result = 31 * result + mimeType.hashCode()
            result = 31 * result + (data?.contentHashCode() ?: 0)
            return result
        }
    }

    data class Format(
        val id: String? = null,
        val label: String? = null,
        val language: String? = null,
        val selectionFlags: Int = 0,
        val roleFlags: Int = 0,
        val averageBitrate: Int = NO_VALUE,
        val peakBitrate: Int = NO_VALUE,
        val bitrate: Int = NO_VALUE,
        val codecs: String? = null,
        val containerMimeType: String? = null,
        val sampleMimeType: String? = null,
        val width: Int = NO_VALUE,
        val height: Int = NO_VALUE,
        val frameRate: Float = NO_VALUE.toFloat(),
        val rotationDegrees: Int = 0,
        val pixelWidthHeightRatio: Float = 1.0f,
        val channelCount: Int = NO_VALUE,
        val accessibilityChannel: Int = NO_VALUE,
    ) {
        companion object {
            const val NO_VALUE: Int = -1
        }
    }

    data class VariantInfo(
        val averageBitrate: Int = Format.NO_VALUE,
        val peakBitrate: Int = Format.NO_VALUE,
        val videoGroupId: String? = null,
        val audioGroupId: String? = null,
        val subtitleGroupId: String? = null,
        val captionGroupId: String? = null,
    )

    data class Variant(
        val url: Url,
        val format: Format,
        val videoGroupId: String?,
        val audioGroupId: String?,
        val subtitleGroupId: String?,
        val captionGroupId: String?,
    ) {
        fun isTrickPlay(): Boolean = false

        fun isPlayableStandalone(playlist: HlsMultivariantPlaylist): Boolean {
            if (audioGroupId == null) return true
            return playlist.audios.none { it.groupId == audioGroupId && it.url != null }
        }

        fun mustContainAudio(playlist: HlsMultivariantPlaylist): Boolean {
            return audioGroupId == null || playlist.audios.none { it.groupId == audioGroupId }
        }
    }

    data class Rendition(
        val url: Url?,
        val format: Format,
        val groupId: String,
        val name: String,
    )

    data class HlsMultivariantPlaylist(
        val baseUri: String,
        val tags: List<String> = emptyList(),
        val variants: List<Variant> = emptyList(),
        val videos: List<Rendition> = emptyList(),
        val audios: List<Rendition> = emptyList(),
        val subtitles: List<Rendition> = emptyList(),
        val closedCaptions: List<Rendition> = emptyList(),
        val muxedAudioFormat: Format? = null,
        val muxedCaptionFormats: List<Format>? = null,
        val variableDefinitions: Map<String, String> = emptyMap(),
        val sessionKeyDrmInitData: List<DrmInitData> = emptyList(),
        val hasIndependentSegments: Boolean = false,
    )

    data class ParserException(
        override val message: String?,
        override val cause: Throwable?,
        val contentIsMalformed: Boolean,
        val dataType: Int,
    ) : IOException(message, cause) {
        companion object {
            const val DATA_TYPE_MANIFEST: Int = 4

            fun createForMalformedManifest(message: String?, cause: Throwable?): ParserException {
                return ParserException(message, cause, true, DATA_TYPE_MANIFEST)
            }
        }
    }

    object Mp4Box {
        const val FULL_HEADER_SIZE: Int = 12
        const val TYPE_pssh: Int = 0x70737368
    }

    object PsshAtomUtil {
        fun buildPsshAtom(systemId: Uuid, keyIds: Array<Uuid>?, data: ByteArray?): ByteArray {
            return data ?: ByteArray(0)
        }
    }

    object UrlUtil {
        fun resolveToUrl(baseUri: String, referenceUri: String): Url {
            return if (referenceUri.startsWith("http://") || referenceUri.startsWith("https://")) {
                Url(referenceUri)
            } else {
                URLBuilder(Url(baseUri)).takeFrom(referenceUri).build()
            }
        }
    }

    object Util {
        fun split(value: String, regex: String): Array<String> = value.split(Regex(regex)).toTypedArray()

        fun splitAtFirst(value: String, regex: String): Array<String> = value.split(Regex(regex), limit = 2).toTypedArray()

        fun splitCodecs(codecs: String?): Array<String> {
            if (codecs.isNullOrBlank()) return emptyArray()
            return codecs.trim().split(Regex("(\\s*,\\s*)")).toTypedArray()
        }

        fun getCodecsOfType(codecs: String?, trackType: Int): String? {
            val list = splitCodecs(codecs).filter { MimeTypes.getTrackTypeOfCodec(it) == trackType }
            return if (list.isEmpty()) null else list.joinToString(",")
        }

        fun getCodecsWithoutType(codecs: String?, trackType: Int): String? {
            val list = splitCodecs(codecs).filter { MimeTypes.getTrackTypeOfCodec(it) != trackType }
            return if (list.isEmpty()) null else list.joinToString(",")
        }
    }

    object MimeTypes {
        const val BASE_TYPE_VIDEO = "video"
        const val BASE_TYPE_AUDIO = "audio"
        const val BASE_TYPE_TEXT = "text"
        const val BASE_TYPE_IMAGE = "image"
        const val BASE_TYPE_APPLICATION = "application"

        const val VIDEO_MP4 = "video/mp4"
        const val VIDEO_MATROSKA = "video/x-matroska"
        const val VIDEO_WEBM = "video/webm"
        const val VIDEO_H263 = "video/3gpp"
        const val VIDEO_H264 = "video/avc"
        const val VIDEO_H265 = "video/hevc"
        const val VIDEO_VP8 = "video/x-vnd.on2.vp8"
        const val VIDEO_VP9 = "video/x-vnd.on2.vp9"
        const val VIDEO_AV1 = "video/av01"
        const val VIDEO_APV = "video/apv"
        const val VIDEO_MP2T = "video/mp2t"
        const val VIDEO_MP4V = "video/mp4v-es"
        const val VIDEO_MPEG = "video/mpeg"
        const val VIDEO_PS = "video/mp2p"
        const val VIDEO_MPEG2 = "video/mpeg2"
        const val VIDEO_VC1 = "video/wvc1"
        const val VIDEO_DIVX = "video/divx"
        const val VIDEO_FLV = "video/x-flv"
        const val VIDEO_DOLBY_VISION = "video/dolby-vision"
        const val VIDEO_OGG = "video/ogg"
        const val VIDEO_AVI = "video/x-msvideo"
        const val VIDEO_MJPEG = "video/mjpeg"
        const val VIDEO_MP42 = "video/mp42"
        const val VIDEO_MP43 = "video/mp43"
        const val VIDEO_RAW = "video/raw"
        const val VIDEO_MV_HEVC = "video/mv-hevc"
        const val VIDEO_UNKNOWN = "video/x-unknown"

        const val AUDIO_MP4 = "audio/mp4"
        const val AUDIO_AAC = "audio/mp4a-latm"
        const val AUDIO_MATROSKA = "audio/x-matroska"
        const val AUDIO_WEBM = "audio/webm"
        const val AUDIO_MPEG = "audio/mpeg"
        const val AUDIO_MPEG_L1 = "audio/mpeg-L1"
        const val AUDIO_MPEG_L2 = "audio/mpeg-L2"
        const val AUDIO_MPEGH_MHA1 = "audio/mha1"
        const val AUDIO_MPEGH_MHM1 = "audio/mhm1"
        const val AUDIO_RAW = "audio/raw"
        const val AUDIO_ALAW = "audio/g711-alaw"
        const val AUDIO_MLAW = "audio/g711-mlaw"
        const val AUDIO_AC3 = "audio/ac3"
        const val AUDIO_E_AC3 = "audio/eac3"
        const val AUDIO_E_AC3_JOC = "audio/eac3-joc"
        const val AUDIO_AC4 = "audio/ac4"
        const val AUDIO_TRUEHD = "audio/true-hd"
        const val AUDIO_DTS = "audio/vnd.dts"
        const val AUDIO_DTS_HD = "audio/vnd.dts.hd"
        const val AUDIO_DTS_EXPRESS = "audio/vnd.dts.hd;profile=lbr"
        const val AUDIO_DTS_X = "audio/vnd.dts.uhd;profile=p2"
        const val AUDIO_VORBIS = "audio/vorbis"
        const val AUDIO_OPUS = "audio/opus"
        const val AUDIO_AMR = "audio/amr"
        const val AUDIO_AMR_NB = "audio/3gpp"
        const val AUDIO_AMR_WB = "audio/amr-wb"
        const val AUDIO_FLAC = "audio/flac"
        const val AUDIO_ALAC = "audio/alac"
        const val AUDIO_MSGSM = "audio/gsm"
        const val AUDIO_OGG = "audio/ogg"
        const val AUDIO_WAV = "audio/wav"
        const val AUDIO_MIDI = "audio/midi"
        const val AUDIO_EXOPLAYER_MIDI = "audio/x-exoplayer-midi"
        const val AUDIO_IAMF = "audio/iamf"
        const val AUDIO_UNKNOWN = "audio/x-unknown"

        const val TEXT_VTT = "text/vtt"
        const val TEXT_SSA = "text/x-ssa"
        const val TEXT_UNKNOWN = "text/x-unknown"

        const val APPLICATION_MP4 = "application/mp4"
        const val APPLICATION_WEBM = "application/webm"
        const val APPLICATION_MATROSKA = "application/x-matroska"
        const val APPLICATION_MPD = "application/dash+xml"
        const val APPLICATION_M3U8 = "application/x-mpegURL"
        const val APPLICATION_SS = "application/vnd.ms-sstr+xml"
        const val APPLICATION_ID3 = "application/id3"
        const val APPLICATION_CEA608 = "application/cea-608"
        const val APPLICATION_CEA708 = "application/cea-708"
        const val APPLICATION_SUBRIP = "application/x-subrip"
        const val APPLICATION_TTML = "application/ttml+xml"
        const val APPLICATION_TX3G = "application/x-quicktime-tx3g"
        const val APPLICATION_MP4VTT = "application/x-mp4-vtt"
        const val APPLICATION_MP4CEA608 = "application/x-mp4-cea-608"
        const val APPLICATION_VOBSUB = "application/vobsub"
        const val APPLICATION_PGS = "application/pgs"
        const val APPLICATION_SCTE35 = "application/x-scte35"
        const val APPLICATION_CAMERA_MOTION = "application/x-camera-motion"
        const val APPLICATION_EMSG = "application/x-emsg"
        const val APPLICATION_DVBSUBS = "application/dvbsubs"
        const val APPLICATION_EXIF = "application/x-exif"
        const val APPLICATION_ICY = "application/x-icy"
        const val APPLICATION_AIT = "application/vnd.dvb.ait"
        const val APPLICATION_RTSP = "application/x-rtsp"
        const val APPLICATION_MEDIA3_CUES = "application/x-media3-cues"
        const val APPLICATION_EXTERNALLY_LOADED_IMAGE = "application/x-image-uri"
        const val APPLICATION_DEPTH_METADATA = "application/x-depth-metadata"
        const val APPLICATION_SDP = "application/sdp"

        const val IMAGE_JPEG = "image/jpeg"
        const val IMAGE_JPEG_R = "image/jpeg_r"
        const val IMAGE_PNG = "image/png"
        const val IMAGE_HEIF = "image/heif"
        const val IMAGE_HEIC = "image/heic"
        const val IMAGE_AVIF = "image/avif"
        const val IMAGE_BMP = "image/bmp"
        const val IMAGE_WEBP = "image/webp"
        const val IMAGE_RAW = "image/raw"

        const val CODEC_E_AC3_JOC = "ec+3"

        data class Mp4aObjectType(val objectTypeIndication: Int, val audioObjectTypeIndication: Int)

        fun isAudio(mimeType: String?): Boolean = mimeType?.startsWith("$BASE_TYPE_AUDIO/") == true
        fun isVideo(mimeType: String?): Boolean = mimeType?.startsWith("$BASE_TYPE_VIDEO/") == true
        fun isText(mimeType: String?): Boolean = mimeType?.startsWith("$BASE_TYPE_TEXT/") == true
        fun isImage(mimeType: String?): Boolean = mimeType?.startsWith("$BASE_TYPE_IMAGE/") == true

        fun isDolbyVisionCodec(codec: String?, supplementalCodecs: String?): Boolean {
            return codec?.startsWith("dva1") == true || codec?.startsWith("dvav") == true ||
                codec?.startsWith("dvh1") == true || codec?.startsWith("dvhe") == true ||
                supplementalCodecs?.contains("dvh") == true
        }

        fun getMimeTypeFromMp4ObjectType(objectType: Int): String? = when (objectType) {
            0x20 -> VIDEO_MP4V
            0x21 -> VIDEO_H264
            0x23 -> VIDEO_H265
            0x40, 0x66, 0x67, 0x68 -> AUDIO_AAC
            0x69, 0x6B -> AUDIO_MPEG
            0xA5 -> AUDIO_AC3
            0xA6 -> AUDIO_E_AC3
            0xA9 -> AUDIO_DTS
            0xAD -> AUDIO_OPUS
            else -> null
        }

        fun getObjectTypeFromMp4aRFC6381CodecString(codec: String): Mp4aObjectType? {
            val match = Regex("""^mp4a\.([0-9a-fA-F]{2})(?:\.([0-9]+))?$""").find(codec) ?: return null
            val obj = match.groupValues[1].toIntOrNull(16) ?: return null
            val audioObj = match.groupValues[2].toIntOrNull() ?: 0
            return Mp4aObjectType(obj, audioObj)
        }

        fun getMediaMimeType(codec: String?): String? {
            val c = codec?.trim()?.lowercase() ?: return null
            return when {
                c.startsWith("avc1") || c.startsWith("avc3") -> VIDEO_H264
                c.startsWith("hev1") || c.startsWith("hvc1") -> VIDEO_H265
                c.startsWith("av01") -> VIDEO_AV1
                c.startsWith("vp9") || c.startsWith("vp09") -> VIDEO_VP9
                c.startsWith("vp8") || c.startsWith("vp08") -> VIDEO_VP8
                c.startsWith("mp4a") -> AUDIO_AAC
                c.startsWith("ac-3") || c.startsWith("dac3") -> AUDIO_AC3
                c.startsWith("ec-3") || c.startsWith("dec3") -> AUDIO_E_AC3
                c.startsWith("opus") -> AUDIO_OPUS
                c.startsWith("vorbis") -> AUDIO_VORBIS
                c.startsWith("flac") -> AUDIO_FLAC
                else -> null
            }
        }

        fun getTrackType(mimeType: String?): Int = when {
            mimeType == null -> -1
            isAudio(mimeType) -> 1
            isVideo(mimeType) -> 2
            isText(mimeType) -> 3
            isImage(mimeType) -> 4
            else -> -1
        }

        fun getTrackTypeOfCodec(codec: String?): Int = getTrackType(getMediaMimeType(codec))
    }

    private val ATTR_REGEX = Regex("""([A-Z0-9-]+)=("([^"]*)"|([^,]*))""")

    private fun parseAttributes(line: String): Map<String, String> {
        val colonIdx = line.indexOf(':')
        if (colonIdx == -1) return emptyMap()
        val attrs = line.substring(colonIdx + 1)
        val map = mutableMapOf<String, String>()
        for (m in ATTR_REGEX.findAll(attrs)) {
            val key = m.groupValues[1]
            val value = if (m.groupValues[3].isNotEmpty() || m.groupValues[2].startsWith("\"")) {
                m.groupValues[3]
            } else {
                m.groupValues[4]
            }
            map[key] = value
        }
        return map
    }

    fun parse(uri: String, content: String): HlsMultivariantPlaylist {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val variants = mutableListOf<Variant>()
        val audios = mutableListOf<Rendition>()
        val videos = mutableListOf<Rendition>()
        val subtitles = mutableListOf<Rendition>()
        val closedCaptions = mutableListOf<Rendition>()
        val tags = mutableListOf<String>()
        var hasIndependentSegments = false

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            when {
                line.startsWith("#EXT-X-INDEPENDENT-SEGMENTS") -> {
                    hasIndependentSegments = true
                    tags.add(line)
                }
                line.startsWith("#EXT-X-MEDIA:") -> {
                    tags.add(line)
                    val attrs = parseAttributes(line)
                    val type = attrs["TYPE"]
                    val groupId = attrs["GROUP-ID"] ?: ""
                    val name = attrs["NAME"] ?: ""
                    val mediaUri = attrs["URI"]?.let { runCatching { UrlUtil.resolveToUrl(uri, it) }.getOrNull() }
                    val format = Format(
                        id = "$groupId:$name",
                        label = name,
                        language = attrs["LANGUAGE"],
                    )
                    val rendition = Rendition(mediaUri, format, groupId, name)
                    when (type) {
                        "AUDIO" -> audios.add(rendition)
                        "VIDEO" -> videos.add(rendition)
                        "SUBTITLES" -> subtitles.add(rendition)
                        "CLOSED-CAPTIONS" -> closedCaptions.add(rendition)
                    }
                }
                line.startsWith("#EXT-X-STREAM-INF:") -> {
                    tags.add(line)
                    val attrs = parseAttributes(line)
                    val nextUrlLine = lines.getOrNull(i + 1)
                    if (nextUrlLine != null && !nextUrlLine.startsWith("#")) {
                        val res = attrs["RESOLUTION"]?.split("x")
                        val width = res?.getOrNull(0)?.toIntOrNull() ?: Format.NO_VALUE
                        val height = res?.getOrNull(1)?.toIntOrNull() ?: Format.NO_VALUE
                        val bandwidth = attrs["BANDWIDTH"]?.toIntOrNull() ?: Format.NO_VALUE
                        val avgBandwidth = attrs["AVERAGE-BANDWIDTH"]?.toIntOrNull() ?: Format.NO_VALUE
                        val frameRate = attrs["FRAME-RATE"]?.toFloatOrNull() ?: Format.NO_VALUE.toFloat()
                        val format = Format(
                            averageBitrate = avgBandwidth,
                            peakBitrate = bandwidth,
                            bitrate = bandwidth,
                            codecs = attrs["CODECS"],
                            width = width,
                            height = height,
                            frameRate = frameRate,
                        )
                        val resolvedUrl = runCatching { UrlUtil.resolveToUrl(uri, nextUrlLine) }.getOrNull()
                        if (resolvedUrl != null) {
                            variants.add(
                                Variant(
                                    url = resolvedUrl,
                                    format = format,
                                    videoGroupId = attrs["VIDEO"],
                                    audioGroupId = attrs["AUDIO"],
                                    subtitleGroupId = attrs["SUBTITLES"],
                                    captionGroupId = attrs["CLOSED-CAPTIONS"],
                                )
                            )
                        }
                        i++
                    }
                }
                line.startsWith("#") -> tags.add(line)
            }
            i++
        }

        return HlsMultivariantPlaylist(
            baseUri = uri,
            tags = tags,
            variants = variants,
            videos = videos,
            audios = audios,
            subtitles = subtitles,
            closedCaptions = closedCaptions,
            hasIndependentSegments = hasIndependentSegments,
        )
    }
}
