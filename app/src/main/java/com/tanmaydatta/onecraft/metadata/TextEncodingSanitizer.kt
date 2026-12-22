package com.tanmaydatta.onecraft.metadata

/**
 * Repairs common UTF-8 mojibake (when UTF-8 bytes were mistakenly decoded as Windows-1252 / ISO-8859-1)
 * and cleans trailing YouTube video ID suffixes from downloaded media filenames.
 */
object TextEncodingSanitizer {

    private val RAW_YT_ID_SUFFIX_REGEX = Regex("""\s*[-–—]\s*[A-Za-z0-9_-]{11}$""")
    private val BRACKETED_YT_ID_REGEX = Regex("""\s*\[[A-Za-z0-9_-]{11}]$""")

    private val MOJIBAKE_MAP = listOf(
        "â€™" to "’",
        "â€˜" to "‘",
        "â€œ" to "“",
        "â€\u009d" to "”",
        "â€”" to "—",
        "â€“" to "–",
        "â€¦" to "…",
        "â€¢" to "•",
        "â€" to "”",
        "Â " to " ",
        "Â" to "",
        "Ã©" to "é",
        "Ã¨" to "è",
        "Ãª" to "ê",
        "Ã¡" to "á",
        "Ã " to "à",
        "Ã³" to "ó",
        "Ã±" to "ñ",
        "Ã¼" to "ü",
        "Ã¶" to "ö",
        "Ã¤" to "ä",
        "Ã§" to "ç",
        "Ã­" to "í",
        "Ãº" to "ú",
        "ï¼š" to ":",
        "ï¼Ÿ" to "?",
        "ï¼\u0081" to "!",
        "â\u009d¤" to "❤",
        "ðŸŽµ" to "🎵"
    )

    fun fixMojibake(raw: String): String {
        if (raw.isEmpty()) return raw
        var out = raw
        // Attempt targeted replacements first
        if (out.contains('â') || out.contains('Ã') || out.contains('Â') || out.contains('ï') || out.contains('ð')) {
            for ((bad, good) in MOJIBAKE_MAP) {
                if (out.contains(bad)) {
                    out = out.replace(bad, good)
                }
            }
        }
        return out.replace('\u0000', ' ').trim()
    }

    fun cleanMediaTitle(raw: String, fallback: String): String {
        val fixed = fixMojibake(raw)
        if (fixed.isBlank() || fixed.equals("<unknown>", ignoreCase = true)) {
            return fallback
        }
        val stripped = fixed
            .replace(BRACKETED_YT_ID_REGEX, "")
            .replace(RAW_YT_ID_SUFFIX_REGEX, "")
            .trim()
        return stripped.ifBlank { fixed }
    }

    fun looksLikeRawFilenameOrId(title: String): Boolean {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return true
        return RAW_YT_ID_SUFFIX_REGEX.containsMatchIn(trimmed) ||
            BRACKETED_YT_ID_REGEX.containsMatchIn(trimmed) ||
            trimmed.endsWith(".mp4", ignoreCase = true) ||
            trimmed.endsWith(".mkv", ignoreCase = true) ||
            trimmed.endsWith(".webm", ignoreCase = true) ||
            trimmed.endsWith(".m4a", ignoreCase = true) ||
            trimmed.endsWith(".mp3", ignoreCase = true) ||
            trimmed.startsWith("VID_", ignoreCase = true) ||
            trimmed.startsWith("AUD_", ignoreCase = true)
    }
}
