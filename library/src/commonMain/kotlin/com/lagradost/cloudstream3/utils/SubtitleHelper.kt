package com.lagradost.cloudstream3.utils

expect fun getCurrentLocale(): String

expect fun localizedLanguageName(ietfTag: String, localizedTo: String): String?

object SubtitleHelper {

    data class Language639(
        val languageName: String,
        val nativeName: String,
        val ISO_639_1: String,
        val ISO_639_2_T: String,
        val ISO_639_2_B: String,
        val ISO_639_3: String,
        val ISO_639_6: String,
    )

    data class LanguageMetadata(
        val languageName: String,
        val nativeName: String,
        val ISO_639_1: String,
        val ISO_639_2_B: String,
        val ISO_639_3: String,
        val IETF_tag: String,
        val openSubtitles: String,
    ) {
        fun localizedName(localizedTo: String = getCurrentLocale()): String {
            return localizedLanguageName(IETF_tag, localizedTo) ?: languageName
        }

        fun nameNextToFlagEmoji(localizedTo: String = getCurrentLocale()): String {
            val flag = getFlagFromIso(IETF_tag)
            val name = localizedName(localizedTo)
            return if (flag != null) "$flag $name" else name
        }
    }

    val languages: List<LanguageMetadata> = listOf(
        LanguageMetadata("Afrikaans", "Afrikaans", "af", "afr", "afr", "af", "afr"),
        LanguageMetadata("Albanian", "Shqip", "sq", "alb", "sqi", "sq", "alb"),
        LanguageMetadata("Amharic", "አማርኛ", "am", "amh", "amh", "am", "amh"),
        LanguageMetadata("Arabic", "العربية", "ar", "ara", "ara", "ar", "ara"),
        LanguageMetadata("Armenian", "Հայերեն", "hy", "arm", "hye", "hy", "arm"),
        LanguageMetadata("Assamese", "অসমীয়া", "as", "asm", "asm", "as", "asm"),
        LanguageMetadata("Azerbaijani", "Azərbaycanca", "az", "aze", "aze", "az", "aze"),
        LanguageMetadata("Basque", "Euskara", "eu", "baq", "eus", "eu", "baq"),
        LanguageMetadata("Belarusian", "Беларуская", "be", "bel", "bel", "be", "bel"),
        LanguageMetadata("Bengali", "বাংলা", "bn", "ben", "ben", "bn", "ben"),
        LanguageMetadata("Bosnian", "Bosanski", "bs", "bos", "bos", "bs", "bos"),
        LanguageMetadata("Bulgarian", "Български", "bg", "bul", "bul", "bg", "bul"),
        LanguageMetadata("Burmese", "ဗမာစာ", "my", "bur", "mya", "my", "bur"),
        LanguageMetadata("Catalan", "Català", "ca", "cat", "cat", "ca", "cat"),
        LanguageMetadata("Chinese", "中文", "zh", "chi", "zho", "zh", "chi"),
        LanguageMetadata("Chinese (simplified)", "汉语", "zh", "chi", "zho", "zh-hans", "zhs"),
        LanguageMetadata("Chinese (traditional)", "漢語", "zh", "chi", "zho", "zh-hant", "zht"),
        LanguageMetadata("Croatian", "Hrvatski", "hr", "hrv", "hrv", "hr", "hrv"),
        LanguageMetadata("Czech", "Čeština", "cs", "cze", "ces", "cs", "cze"),
        LanguageMetadata("Danish", "Dansk", "da", "dan", "dan", "da", "dan"),
        LanguageMetadata("Dutch", "Nederlands", "nl", "dut", "nld", "nl", "dut"),
        LanguageMetadata("English", "English", "en", "eng", "eng", "en", "eng"),
        LanguageMetadata("Esperanto", "Esperanto", "eo", "epo", "epo", "eo", "epo"),
        LanguageMetadata("Estonian", "Eesti", "et", "est", "est", "et", "est"),
        LanguageMetadata("Filipino", "Filipino", "tl", "tgl", "fil", "fil", "tgl"),
        LanguageMetadata("Finnish", "Suomi", "fi", "fin", "fin", "fi", "fin"),
        LanguageMetadata("French", "Français", "fr", "fre", "fra", "fr", "fre"),
        LanguageMetadata("Galician", "Galego", "gl", "glg", "glg", "gl", "glg"),
        LanguageMetadata("Georgian", "ქართული", "ka", "geo", "kat", "ka", "geo"),
        LanguageMetadata("German", "Deutsch", "de", "ger", "deu", "de", "ger"),
        LanguageMetadata("Greek", "Ελληνικά", "el", "gre", "ell", "el", "ell"),
        LanguageMetadata("Gujarati", "ગુજરાતી", "gu", "guj", "guj", "gu", "guj"),
        LanguageMetadata("Hebrew", "עברית", "he", "heb", "heb", "he", "heb"),
        LanguageMetadata("Hindi", "हिन्दी", "hi", "hin", "hin", "hi", "hin"),
        LanguageMetadata("Hungarian", "Magyar", "hu", "hun", "hun", "hu", "hun"),
        LanguageMetadata("Icelandic", "Íslenska", "is", "ice", "isl", "is", "ice"),
        LanguageMetadata("Indonesian", "Bahasa Indonesia", "id", "ind", "ind", "id", "ind"),
        LanguageMetadata("Irish", "Gaeilge", "ga", "gle", "gle", "ga", "gle"),
        LanguageMetadata("Italian", "Italiano", "it", "ita", "ita", "it", "ita"),
        LanguageMetadata("Japanese", "日本語", "ja", "jpn", "jpn", "ja", "jpn"),
        LanguageMetadata("Kannada", "ಕನ್ನಡ", "kn", "kan", "kan", "kn", "kan"),
        LanguageMetadata("Kazakh", "Қазақша", "kk", "kaz", "kaz", "kk", "kaz"),
        LanguageMetadata("Khmer", "ភាសាខ្មែរ", "km", "khm", "khm", "km", "khm"),
        LanguageMetadata("Korean", "한국어", "ko", "kor", "kor", "ko", "kor"),
        LanguageMetadata("Kurdish", "Kurdî", "ku", "kur", "kur", "ku", "kur"),
        LanguageMetadata("Lao", "ພາສາລາວ", "lo", "lao", "lao", "lo", "lao"),
        LanguageMetadata("Latvian", "Latviešu", "lv", "lav", "lav", "lv", "lav"),
        LanguageMetadata("Lithuanian", "Lietuvių", "lt", "lit", "lit", "lt", "lit"),
        LanguageMetadata("Macedonian", "Македонски", "mk", "mac", "mkd", "mk", "mac"),
        LanguageMetadata("Malay", "Bahasa Melayu", "ms", "may", "msa", "ms", "may"),
        LanguageMetadata("Malayalam", "മലയാളം", "ml", "mal", "mal", "ml", "mal"),
        LanguageMetadata("Marathi", "मराठी", "mr", "mar", "mar", "mr", "mar"),
        LanguageMetadata("Mongolian", "Монгол", "mn", "mon", "mon", "mn", "mon"),
        LanguageMetadata("Nepali", "नेपाली", "ne", "nep", "nep", "ne", "nep"),
        LanguageMetadata("Norwegian", "Norsk", "no", "nor", "nor", "no", "nor"),
        LanguageMetadata("Norwegian Bokmål", "Norsk bokmål", "nb", "nob", "nob", "nb", "nob"),
        LanguageMetadata("Odia", "ଓଡ଼ିଆ", "or", "ori", "ori", "or", "ori"),
        LanguageMetadata("Persian", "فارسی", "fa", "per", "fas", "fa", "per"),
        LanguageMetadata("Polish", "Polski", "pl", "pol", "pol", "pl", "pol"),
        LanguageMetadata("Portuguese", "Português", "pt", "por", "por", "pt", "por"),
        LanguageMetadata("Portuguese (Brazil)", "Português (Brasil)", "pt", "por", "por", "pt-br", "pob"),
        LanguageMetadata("Punjabi", "ਪੰਜਾਬੀ", "pa", "pan", "pan", "pa", "pan"),
        LanguageMetadata("Romanian", "Română", "ro", "rum", "ron", "ro", "rum"),
        LanguageMetadata("Russian", "Русский", "ru", "rus", "rus", "ru", "rus"),
        LanguageMetadata("Serbian", "Српски", "sr", "srp", "srp", "sr", "scc"),
        LanguageMetadata("Sinhala", "සිංහල", "si", "sin", "sin", "si", "sin"),
        LanguageMetadata("Slovak", "Slovenčina", "sk", "slo", "slk", "sk", "slo"),
        LanguageMetadata("Slovenian", "Slovenščina", "sl", "slv", "slv", "sl", "slv"),
        LanguageMetadata("Somali", "Soomaali", "so", "som", "som", "so", "som"),
        LanguageMetadata("Spanish", "Español", "es", "spa", "spa", "es", "spa"),
        LanguageMetadata("Spanish (Latin America)", "Español (Latinoamérica)", "es", "spa", "spa", "es-419", "spl"),
        LanguageMetadata("Swahili", "Kiswahili", "sw", "swa", "swa", "sw", "swa"),
        LanguageMetadata("Swedish", "Svenska", "sv", "swe", "swe", "sv", "swe"),
        LanguageMetadata("Tagalog", "Tagalog", "tl", "tgl", "tgl", "tl", "tgl"),
        LanguageMetadata("Tamil", "தமிழ்", "ta", "tam", "tam", "ta", "tam"),
        LanguageMetadata("Telugu", "తెలుగు", "te", "tel", "tel", "te", "tel"),
        LanguageMetadata("Thai", "ไทย", "th", "tha", "tha", "th", "tha"),
        LanguageMetadata("Turkish", "Türkçe", "tr", "tur", "tur", "tr", "tur"),
        LanguageMetadata("Ukrainian", "Українська", "uk", "ukr", "ukr", "uk", "ukr"),
        LanguageMetadata("Urdu", "اردو", "ur", "urd", "urd", "ur", "urd"),
        LanguageMetadata("Uzbek", "Oʻzbekcha", "uz", "uzb", "uzb", "uz", "uzb"),
        LanguageMetadata("Vietnamese", "Tiếng Việt", "vi", "vie", "vie", "vi", "vie"),
        LanguageMetadata("Welsh", "Cymraeg", "cy", "wel", "cym", "cy", "wel"),
    )

    val indexMapIETF_tag: Map<String, LanguageMetadata> =
        languages.associateBy { it.IETF_tag.lowercase() }

    val indexMapISO_639_1: Map<String, LanguageMetadata> =
        languages.distinctBy { it.ISO_639_1.lowercase() }.associateBy { it.ISO_639_1.lowercase() }

    val indexMapISO_639_2_B: Map<String, LanguageMetadata> =
        languages.distinctBy { it.ISO_639_2_B.lowercase() }.associateBy { it.ISO_639_2_B.lowercase() }

    val indexMapISO_639_3: Map<String, LanguageMetadata> =
        languages.distinctBy { it.ISO_639_3.lowercase() }.associateBy { it.ISO_639_3.lowercase() }

    val indexMapLanguageName: Map<String, LanguageMetadata> =
        languages.associateBy { it.languageName.lowercase() }

    val indexMapNativeName: Map<String, LanguageMetadata> =
        languages.associateBy { it.nativeName.lowercase() }

    val indexMapOpenSubtitles: Map<String, LanguageMetadata> =
        languages.distinctBy { it.openSubtitles.lowercase() }.associateBy { it.openSubtitles.lowercase() }

    private val langToCountryCode: Map<String, String> = mapOf(
        "af" to "ZA", "sq" to "AL", "am" to "ET", "ar" to "SA", "hy" to "AM",
        "as" to "IN", "az" to "AZ", "eu" to "ES", "be" to "BY", "bn" to "BD",
        "bs" to "BA", "bg" to "BG", "my" to "MM", "ca" to "ES", "zh" to "CN",
        "zh-hans" to "CN", "zh-hant" to "TW", "hr" to "HR", "cs" to "CZ", "da" to "DK",
        "nl" to "NL", "en" to "GB", "et" to "EE", "fil" to "PH", "fi" to "FI",
        "fr" to "FR", "gl" to "ES", "ka" to "GE", "de" to "DE", "el" to "GR",
        "gu" to "IN", "he" to "IL", "hi" to "IN", "hu" to "HU", "is" to "IS",
        "id" to "ID", "ga" to "IE", "it" to "IT", "ja" to "JP", "kn" to "IN",
        "kk" to "KZ", "km" to "KH", "ko" to "KR", "ku" to "IQ", "lo" to "LA",
        "lv" to "LV", "lt" to "LT", "mk" to "MK", "ms" to "MY", "ml" to "IN",
        "mr" to "IN", "mn" to "MN", "ne" to "NP", "no" to "NO", "nb" to "NO",
        "or" to "IN", "fa" to "IR", "pl" to "PL", "pt" to "PT", "pt-br" to "BR",
        "pa" to "IN", "ro" to "RO", "ru" to "RU", "sr" to "RS", "si" to "LK",
        "sk" to "SK", "sl" to "SI", "so" to "SO", "es" to "ES", "es-419" to "MX",
        "sw" to "KE", "sv" to "SE", "tl" to "PH", "ta" to "IN", "te" to "IN",
        "th" to "TH", "tr" to "TR", "uk" to "UA", "ur" to "PK", "uz" to "UZ",
        "vi" to "VN", "cy" to "GB",
    )

    private fun countryCodeToFlagEmoji(countryCode: String): String? {
        val code = countryCode.uppercase()
        if (code.length != 2 || !code.all { it in 'A'..'Z' }) return null
        val first = 0x1F1E6 + (code[0] - 'A')
        val second = 0x1F1E6 + (code[1] - 'A')
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    fun isWellFormedTagIETF(tag: String?): Boolean {
        if (tag.isNullOrBlank()) return false
        val normalized = tag.trim().replace('_', '-').lowercase()
        return indexMapIETF_tag.containsKey(normalized)
    }

    fun fromCodeToLangTagIETF(code: String?): String? {
        if (code.isNullOrBlank()) return null
        val norm = code.trim().replace('_', '-').lowercase()
        indexMapIETF_tag[norm]?.let { return it.IETF_tag }
        indexMapISO_639_1[norm]?.let { return it.IETF_tag }
        indexMapISO_639_2_B[norm]?.let { return it.IETF_tag }
        indexMapISO_639_3[norm]?.let { return it.IETF_tag }
        indexMapOpenSubtitles[norm]?.let { return it.IETF_tag }
        val base = norm.substringBefore('-')
        indexMapIETF_tag[base]?.let { return it.IETF_tag }
        return null
    }

    fun fromLanguageToTagIETF(input: String?, halfMatch: Boolean? = false): String? {
        if (input.isNullOrBlank()) return null
        val cleaned = input.trim().lowercase()
        fromCodeToLangTagIETF(cleaned)?.let { return it }
        indexMapLanguageName[cleaned]?.let { return it.IETF_tag }
        indexMapNativeName[cleaned]?.let { return it.IETF_tag }

        // Normalize punctuation like "Chinese - simplified" -> "chinese simplified"
        val normalizedWords = cleaned.replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        if (normalizedWords.isEmpty()) return null

        // Check exact normalized match first
        val sortedLangs = languages.sortedByDescending { it.languageName.length }
        for (lang in sortedLangs) {
            val langWords = lang.languageName.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
            if (normalizedWords == langWords) {
                return lang.IETF_tag
            }
        }

        if (halfMatch == true) {
            for (lang in sortedLangs) {
                val langWords = lang.languageName.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
                if (normalizedWords.startsWith("$langWords ") || normalizedWords.contains(langWords)) {
                    return lang.IETF_tag
                }
                val nativeLower = lang.nativeName.lowercase()
                if (nativeLower.length >= 2 && cleaned.contains(nativeLower)) {
                    return lang.IETF_tag
                }
            }

            val firstToken = normalizedWords.substringBefore(" ")
            if (firstToken.length >= 4) {
                var bestLang: LanguageMetadata? = null
                var bestScore = 0
                for (lang in languages) {
                    val target = lang.languageName.lowercase().substringBefore(" ")
                    val score = Levenshtein.ratio(firstToken, target)
                    if (score > bestScore && score >= 80) {
                        bestScore = score
                        bestLang = lang
                    }
                }
                if (bestLang != null) return bestLang.IETF_tag
            }
        }
        return null
    }

    fun fromTagToLanguageName(tag: String?, localizedTo: String = getCurrentLocale()): String? {
        if (tag.isNullOrBlank()) return null
        val resolved = fromCodeToLangTagIETF(tag) ?: tag.trim().lowercase()
        val meta = indexMapIETF_tag[resolved.lowercase()]
        return meta?.localizedName(localizedTo) ?: localizedLanguageName(resolved, localizedTo)
    }

    fun fromTagToEnglishLanguageName(tag: String?): String? {
        if (tag.isNullOrBlank()) return null
        val resolved = fromCodeToLangTagIETF(tag) ?: tag.trim().lowercase()
        return indexMapIETF_tag[resolved.lowercase()]?.languageName
            ?: localizedLanguageName(resolved, "en")
    }

    fun fromCodeToOpenSubtitlesTag(code: String?): String? {
        if (code.isNullOrBlank()) return null
        val resolved = fromCodeToLangTagIETF(code) ?: return null
        return indexMapIETF_tag[resolved.lowercase()]?.openSubtitles
    }

    fun fromTwoLettersToLanguage(input: String): String? {
        return indexMapISO_639_1[input.trim().lowercase()]?.languageName
    }

    fun fromThreeLettersToLanguage(input: String): String? {
        val norm = input.trim().lowercase()
        return (indexMapISO_639_2_B[norm] ?: indexMapISO_639_3[norm])?.languageName
    }

    fun fromLanguageToTwoLetters(input: String, isIso639_1: Boolean): String? {
        val tag = fromLanguageToTagIETF(input, true) ?: return null
        return indexMapIETF_tag[tag.lowercase()]?.ISO_639_1
    }

    fun fromLanguageToThreeLetters(input: String): String? {
        val tag = fromLanguageToTagIETF(input, true) ?: return null
        return indexMapIETF_tag[tag.lowercase()]?.ISO_639_2_B
    }

    fun getFlagFromIso(iso: String?): String? {
        if (iso.isNullOrBlank()) return null
        val norm = iso.trim().replace('_', '-').lowercase()
        if (norm == "universal" || norm == "all") return "\uD83C\uDF10"
        langToCountryCode[norm]?.let { return countryCodeToFlagEmoji(it) }
        val parts = norm.split('-')
        if (parts.size >= 2 && parts.last().length == 2) {
            countryCodeToFlagEmoji(parts.last())?.let { return it }
        }
        fromCodeToLangTagIETF(norm)?.lowercase()?.let { tag ->
            langToCountryCode[tag]?.let { return countryCodeToFlagEmoji(it) }
        }
        if (norm.length == 2) {
            return countryCodeToFlagEmoji(norm)
        }
        return null
    }

    fun getNameNextToFlagEmoji(tag: String?, localizedTo: String = getCurrentLocale()): String? {
        if (tag.isNullOrBlank()) return null
        val resolved = fromCodeToLangTagIETF(tag) ?: tag.trim()
        val meta = indexMapIETF_tag[resolved.lowercase()]
        if (meta != null) return meta.nameNextToFlagEmoji(localizedTo)
        val flag = getFlagFromIso(resolved)
        val name = fromTagToLanguageName(resolved, localizedTo) ?: resolved
        return if (flag != null) "$flag $name" else name
    }
}
