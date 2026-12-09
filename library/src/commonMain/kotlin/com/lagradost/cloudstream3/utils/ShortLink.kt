package com.lagradost.cloudstream3.utils

import com.lagradost.cloudstream3.app

object ShortLink {
    data class ShortUrl(
        val regex: Regex,
        val type: String,
        val function: suspend (String) -> String
    ) {
        constructor(
            regex: String,
            type: String,
            function: suspend (String) -> String
        ) : this(Regex(regex), type, function)
    }

    private val shortUrls: List<ShortUrl> = listOf(
        ShortUrl("https?://(www\\.)?uprot\\.net/.*", "uprot", ::unshortenUprot),
        ShortUrl("https?://(www\\.)?(vcrypt|isecure)\\..*", "isecure", ::unshortenIsecure),
        ShortUrl("https?://(www\\.)?linkup\\..*", "linkup", ::unshortenLinkup),
        ShortUrl("https?://(www\\.)?nuovoindirizzo\\..*", "nuovoindirizzo", ::unshortenNuovoIndirizzo),
        ShortUrl("https?://(www\\.)?nuovolink\\..*", "nuovolink", ::unshortenNuovoLink),
        ShortUrl("https?://(www\\.)?(adf\\.ly|j\\.gs|q\\.gs)/.*", "adfly", ::unshortenAdfly),
    )

    fun isShortLink(url: String): Boolean = shortUrls.any { it.regex.matches(url) }

    suspend fun unshorten(url: String, type: String = ""): String {
        val matched = if (type.isNotEmpty()) {
            shortUrls.firstOrNull { it.type == type }
        } else {
            shortUrls.firstOrNull { it.regex.matches(url) }
        }
        return matched?.function?.invoke(url) ?: url
    }

    suspend fun unshortenAdfly(url: String): String =
        runCatching { app.get(url, allowRedirects = true).url }.getOrDefault(url)

    fun unshortenDavisonbarker(url: String): String = url

    suspend fun unshortenIsecure(url: String): String =
        runCatching { app.get(url, allowRedirects = true).url }.getOrDefault(url)

    fun unshortenLinksafe(url: String): String = url

    suspend fun unshortenLinkup(url: String): String =
        runCatching { app.get(url, allowRedirects = true).url }.getOrDefault(url)

    suspend fun unshortenNuovoIndirizzo(url: String): String =
        runCatching { app.get(url, allowRedirects = true).url }.getOrDefault(url)

    suspend fun unshortenNuovoLink(url: String): String =
        runCatching { app.get(url, allowRedirects = true).url }.getOrDefault(url)

    suspend fun unshortenUprot(url: String): String =
        runCatching { app.get(url, allowRedirects = true).url }.getOrDefault(url)
}
