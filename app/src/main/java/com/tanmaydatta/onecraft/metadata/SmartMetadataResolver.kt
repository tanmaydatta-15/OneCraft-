package com.tanmaydatta.onecraft.metadata

import android.content.Context
import android.net.Uri
import com.tanmaydatta.onecraft.converter.FfmpegKitEngine
import com.tanmaydatta.onecraft.data.local.OneCraftDao
import com.tanmaydatta.onecraft.data.local.SmartMetadataCacheEntity
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class WikipediaSummaryResult(
    val title: String,
    val description: String,
    val extract: String,
    val thumbnailUrl: String?,
    val originalImageUrl: String?,
    val pageUrl: String?
)

/**
 * Pure Kotlin filename & media title cleaner that strips piracy/release tags, site prefixes,
 * codecs, languages, resolutions, and extensions to produce clean search queries for Wikipedia.
 */
object SmartTitleCleaner {

    private val FILE_EXTENSION_REGEX = Regex(
        """\.(mkv|mp4|webm|mov|avi|m4v|ts|flv|wmv|mp3|m4a|flac|opus|ogg|wav|aac|3gp)$""",
        RegexOption.IGNORE_CASE
    )

    // Leading site prefixes in parentheses/brackets e.g. "(Movies4u.Foo)", "[Vegamovies.NL]", "[1080p]"
    private val BRACKETED_TAG_REGEX = Regex("""[\(\[\{][^\)\]\}]*[\)\]\}]""")

    // Domain-like site watermark prefixes e.g. "Movies4u.Foo." or "www.SiteName.com -"
    private val DOMAIN_PREFIX_REGEX = Regex(
        """^(?:www\.)?[A-Za-z0-9\-]+\.(?:com|net|org|foo|in|nl|cc|to|me|ws|io|xyz|info|tv|co|uk|live|site|pro|fun|club)[\s.\-_]*""",
        RegexOption.IGNORE_CASE
    )

    // Catalog / episode prefixes like "M42 - ", "EP 04 - ", "01. "
    private val LEADING_CATALOG_PREFIX_REGEX = Regex(
        """^(?:[A-Za-z]{1,3}\d{1,4}|\d{1,3})\s*[-–:|.]\s+"""
    )

    // Release / technical / language cut-off tokens: everything from the first match onward is stripped
    private val RELEASE_CUTOFF_REGEX = Regex(
        """\b(?:2160p|1440p|1080p|720p|480p|360p|4k|8k|uhd|fhd|hdrip|web[\s\-]?dl|webrip|bluray|blu[\s\-]?ray|bdrip|brrip|dvdrip|camrip|hdcam|hdtc|predvd|10bit|8bit|10[\s\-]?bit|hevc|h\.?265|h\.?264|x265|x264|av1|vp9|xvid|divx|dual[\s\-]?audio|multi[\s\-]?audio|hindi|english|tamil|telugu|malayalam|kannada|punjabi|bengali|japanese|korean|spanish|french|german|esub|esubs|msub|msubs|hc[\s\-]?sub|subbed|dubbed|ddp?5\.?1|dd5\.?1|atmos|truehd|dts|aac|ac3|eac3|flac|opus|6ch|2ch|5\.1|60fps|hdr10\+?|hdr|dolby[\s\-]?vision|amzn|nf|dsnp|hmax|uncut|extended|remastered|director'?s[\s\-]?cut|official[\s\-]?(?:music[\s\-]?)?video|official[\s\-]?trailer|lyric[\s\-]?video|full[\s\-]?hd|onecraft)\b.*$""",
        RegexOption.IGNORE_CASE
    )

    // Standalone release year e.g. "Avengers Endgame 2019 ..." -> strip year and anything after it
    private val TRAILING_YEAR_REGEX = Regex("""\b(?:19\d{2}|20[0-3]\d)\b.*$""")

    private val LOCAL_EXPORT_SKIP_PREFIXES = listOf(
        "record_", "scan_", "doc_", "note_", "sheet_", "deck_", "vid_", "img_", "pxl_", "aud_", "voice_", "screen_", "screenshot_"
    )

    fun shouldSkipWikipediaLookup(rawTitle: String): Boolean =
        OneCraftCoreBridge.shouldSkipWikipediaLookup(rawTitle) {
            val trimmed = rawTitle.trim().lowercase()
            if (trimmed.length < 3) true
            else LOCAL_EXPORT_SKIP_PREFIXES.any { trimmed.startsWith(it) }
        }

    fun clean(rawTitle: String, fallbackArtist: String? = null): String =
        OneCraftCoreBridge.cleanMediaTitle(rawTitle, fallbackArtist) {
            cleanKotlin(rawTitle, fallbackArtist)
        }

    private fun cleanKotlin(rawTitle: String, fallbackArtist: String? = null): String {
        var working = rawTitle.trim()
        if (working.isEmpty()) return fallbackArtist?.trim().orEmpty()

        // 1. Strip extension
        working = FILE_EXTENSION_REGEX.replace(working, "")

        // 2. Remove bracketed/parenthesized tags like (Movies4u.Foo), [1080p], (Dual Audio), (2019)
        working = BRACKETED_TAG_REGEX.replace(working, " ")

        // 3. Remove bare domain prefixes like Movies4u.Foo.
        working = DOMAIN_PREFIX_REGEX.replace(working.trimStart('.', '_', '-', ' '), "")

        // 4. Remove catalog prefixes like "M42 - "
        working = LEADING_CATALOG_PREFIX_REGEX.replace(working.trim(), "")

        // 5. Replace dots and underscores with spaces
        working = working.replace('.', ' ').replace('_', ' ')

        // 6. Collapse whitespace
        working = working.replace(Regex("""\s+"""), " ").trim()

        // 7. Cut off at release/technical/language tags
        val cutAtRelease = RELEASE_CUTOFF_REGEX.replace(working, "").trim()
        if (cutAtRelease.length >= 2) {
            working = cutAtRelease
        }

        // 8. Strip trailing year + metadata if at least one word precedes it
        val yearMatch = TRAILING_YEAR_REGEX.find(working)
        if (yearMatch != null && yearMatch.range.first >= 3) {
            val beforeYear = working.substring(0, yearMatch.range.first).trim()
            if (beforeYear.length >= 2) {
                working = beforeYear
            }
        }

        // 9. Clean trailing separators
        working = working
            .replace(Regex("""[\s\-–:|•/]+$"""), "")
            .replace(Regex("""^[\s\-–:|•/]+"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (working.length < 2 && !fallbackArtist.isNullOrBlank()) {
            val cleanArtist = fallbackArtist
                .substringBefore("•")
                .trim()
            if (cleanArtist.isNotBlank() && !cleanArtist.equals("Local Media", ignoreCase = true)) {
                return cleanArtist
            }
        }

        return working.ifBlank { rawTitle.trim() }
    }
}

/**
 * Pure Kotlin JSON parsers for Wikipedia Search API and REST Page Summary API.
 */
object WikipediaJsonParser {

    @Suppress("UNCHECKED_CAST")
    fun parseTopSearchTitle(jsonString: String): String? {
        return runCatching {
            val root = SimpleJsonReader(jsonString).parseValue() as? Map<String, Any?> ?: return null
            val query = root["query"] as? Map<String, Any?> ?: return null
            val search = query["search"] as? List<Any?> ?: return null
            val first = search.firstOrNull() as? Map<String, Any?> ?: return null
            (first["title"] as? String)?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    @Suppress("UNCHECKED_CAST")
    fun parsePageSummary(jsonString: String): WikipediaSummaryResult? {
        return runCatching {
            val root = SimpleJsonReader(jsonString).parseValue() as? Map<String, Any?> ?: return null
            val title = (root["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null
            val description = (root["description"] as? String).orEmpty().trim()
            val extract = (root["extract"] as? String).orEmpty().trim()
            val thumbUrl = ((root["thumbnail"] as? Map<String, Any?>)?.get("source") as? String)?.takeIf { it.isNotBlank() }
            val originalUrl = ((root["originalimage"] as? Map<String, Any?>)?.get("source") as? String)?.takeIf { it.isNotBlank() }
            val contentUrls = root["content_urls"] as? Map<String, Any?>
            val desktopPage = ((contentUrls?.get("desktop") as? Map<String, Any?>)?.get("page") as? String)?.takeIf { it.isNotBlank() }
            val mobilePage = ((contentUrls?.get("mobile") as? Map<String, Any?>)?.get("page") as? String)?.takeIf { it.isNotBlank() }
            val pageUrl = desktopPage ?: mobilePage

            if (extract.isBlank() && thumbUrl == null && originalUrl == null) return null
            WikipediaSummaryResult(
                title = title,
                description = description,
                extract = extract,
                thumbnailUrl = thumbUrl,
                originalImageUrl = originalUrl,
                pageUrl = pageUrl
            )
        }.getOrNull()
    }

    private class SimpleJsonReader(private val input: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) return null
            return when (input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            pos++ // '{'
            skipWhitespace()
            if (pos < input.length && input[pos] == '}') {
                pos++
                return map
            }
            while (pos < input.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                if (pos < input.length && input[pos] == ':') pos++
                map[key] = parseValue()
                skipWhitespace()
                if (pos < input.length && input[pos] == ',') {
                    pos++
                } else if (pos < input.length && input[pos] == '}') {
                    pos++
                    break
                } else {
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            val list = ArrayList<Any?>()
            pos++ // '['
            skipWhitespace()
            if (pos < input.length && input[pos] == ']') {
                pos++
                return list
            }
            while (pos < input.length) {
                list += parseValue()
                skipWhitespace()
                if (pos < input.length && input[pos] == ',') {
                    pos++
                } else if (pos < input.length && input[pos] == ']') {
                    pos++
                    break
                } else {
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            val sb = StringBuilder()
            if (pos < input.length && input[pos] == '"') pos++
            while (pos < input.length) {
                val c = input[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) break
                        when (val esc = input[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 <= input.length) {
                                    val hex = input.substring(pos, pos + 4)
                                    pos += 4
                                    hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                }
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < input.length && input[pos] in "-+0123456789.eE") pos++
            val token = input.substring(start, pos)
            return token.toLongOrNull() ?: token.toDoubleOrNull() ?: 0
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }
    }
}

/**
 * Offline-cached Internet Thumbnail, Metadata & Wikipedia Info Engine.
 * Resolves messy local filenames and search terms against Wikipedia's free public API
 * (`User-Agent: OneCraft/3.0 (Android)`), persists posters & summaries to Room + internal storage,
 * and embeds cover artwork into local MP4/MKV media files via [FfmpegKitEngine].
 */
class SmartMetadataResolver(
    private val context: Context,
    private val dao: OneCraftDao
) {
    companion object {
        const val WIKIPEDIA_USER_AGENT = "OneCraft/3.0 (Android)"
        private const val WIKI_SEARCH_BASE =
            "https://en.wikipedia.org/w/api.php?action=query&list=search&format=json&srlimit=1&srsearch="
        private const val WIKI_SUMMARY_BASE =
            "https://en.wikipedia.org/api/rest_v1/page/summary/"

        fun queryCacheKey(query: String): String = "query:${query.trim().lowercase()}"
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val postersDir: File
        get() = File(context.filesDir, "posters").apply { if (!exists()) mkdirs() }

    suspend fun resolveForTrack(
        track: MediaTrack,
        forceRefresh: Boolean = false,
        customQuery: String? = null
    ): SmartMetadataCacheEntity? = withContext(Dispatchers.IO) {
        val existing = dao.getSmartMetadata(track.id)
        if (!forceRefresh && customQuery.isNullOrBlank() && existing != null && existing.extract.isNotBlank()) {
            return@withContext existing
        }

        if (customQuery.isNullOrBlank() && SmartTitleCleaner.shouldSkipWikipediaLookup(track.title)) {
            return@withContext existing
        }

        val cleanedQuery = customQuery?.trim()?.takeIf { it.isNotBlank() }
            ?: SmartTitleCleaner.clean(track.title, track.artist)
        if (cleanedQuery.length < 2) return@withContext existing

        val summary = fetchWikipediaWithFallback(cleanedQuery) ?: return@withContext existing
        val posterRemote = summary.originalImageUrl ?: summary.thumbnailUrl
        val localPoster = posterRemote?.let { downloadPosterToDisk(track.id, it) } ?: existing?.localPosterPath

        val entity = SmartMetadataCacheEntity(
            cacheKey = track.id,
            cleanedQuery = cleanedQuery,
            matchedTitle = summary.title,
            description = summary.description,
            extract = summary.extract,
            posterUrl = summary.thumbnailUrl ?: summary.originalImageUrl,
            originalImageUrl = summary.originalImageUrl ?: summary.thumbnailUrl,
            channelAvatarUrl = existing?.channelAvatarUrl,
            pageUrl = summary.pageUrl,
            localPosterPath = localPoster,
            source = if (customQuery.isNullOrBlank()) "WIKIPEDIA" else "MANUAL",
            fetchedAtMs = System.currentTimeMillis()
        )
        dao.upsertSmartMetadata(entity)
        entity
    }

    suspend fun searchWikipedia(
        rawQuery: String,
        forceRefresh: Boolean = false
    ): SmartMetadataCacheEntity? = withContext(Dispatchers.IO) {
        val cleaned = SmartTitleCleaner.clean(rawQuery)
        if (cleaned.length < 2) return@withContext null

        val key = queryCacheKey(cleaned)
        val cached = dao.getSmartMetadata(key)
        if (!forceRefresh && cached != null && cached.extract.isNotBlank()) {
            return@withContext cached
        }

        val summary = fetchWikipediaWithFallback(cleaned) ?: return@withContext cached
        val posterRemote = summary.originalImageUrl ?: summary.thumbnailUrl
        val localPoster = posterRemote?.let { downloadPosterToDisk(key, it) }

        val entity = SmartMetadataCacheEntity(
            cacheKey = key,
            cleanedQuery = cleaned,
            matchedTitle = summary.title,
            description = summary.description,
            extract = summary.extract,
            posterUrl = summary.thumbnailUrl ?: summary.originalImageUrl,
            originalImageUrl = summary.originalImageUrl ?: summary.thumbnailUrl,
            channelAvatarUrl = null,
            pageUrl = summary.pageUrl,
            localPosterPath = localPoster,
            source = "WIKIPEDIA",
            fetchedAtMs = System.currentTimeMillis()
        )
        dao.upsertSmartMetadata(entity)
        entity
    }

    suspend fun saveChannelAvatar(
        trackId: String,
        channelAvatarUrl: String?,
        uploaderName: String?,
        title: String,
        localThumbPath: String? = null
    ) = withContext(Dispatchers.IO) {
        if (channelAvatarUrl.isNullOrBlank() && localThumbPath.isNullOrBlank()) return@withContext
        val existing = dao.getSmartMetadata(trackId)
        val merged = (existing ?: SmartMetadataCacheEntity(
            cacheKey = trackId,
            cleanedQuery = SmartTitleCleaner.clean(title, uploaderName),
            matchedTitle = uploaderName?.takeIf { it.isNotBlank() } ?: title,
            source = "YOUTUBE"
        )).copy(
            channelAvatarUrl = channelAvatarUrl ?: existing?.channelAvatarUrl,
            localPosterPath = existing?.localPosterPath ?: localThumbPath,
            fetchedAtMs = System.currentTimeMillis()
        )
        dao.upsertSmartMetadata(merged)
    }

    /**
     * Applies a matched Wikipedia/Internet poster to a track in Room + local cache, and when the
     * track is a local file (MP4/MKV), also embeds the JPEG cover art into the media container via FFmpeg.
     */
    suspend fun applyAndEmbedPoster(
        track: MediaTrack,
        matched: SmartMetadataCacheEntity
    ): Result<SmartMetadataCacheEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = dao.getSmartMetadata(track.id)
            val remoteUrl = matched.originalImageUrl ?: matched.posterUrl
            val localFilePath = matched.localPosterPath?.takeIf { File(it).exists() }
                ?: remoteUrl?.let { downloadPosterToDisk(track.id, it) }
                ?: existing?.localPosterPath

            val savedEntity = matched.copy(
                cacheKey = track.id,
                channelAvatarUrl = existing?.channelAvatarUrl ?: matched.channelAvatarUrl,
                localPosterPath = localFilePath,
                source = "MANUAL",
                fetchedAtMs = System.currentTimeMillis()
            )
            dao.upsertSmartMetadata(savedEntity)

            val artworkUriString = localFilePath?.let { Uri.fromFile(File(it)).toString() }
                ?: savedEntity.posterUrl
            if (!artworkUriString.isNullOrBlank()) {
                dao.updateTrackArtwork(track.id, artworkUriString)
            }

            // Best-effort lossless container cover-art embed for direct file:// paths
            if (!localFilePath.isNullOrBlank()) {
                val posterFile = File(localFilePath)
                val targetMediaFile = resolveWritableFile(track.uriString)
                if (posterFile.exists() && targetMediaFile != null && targetMediaFile.canWrite()) {
                    val ext = targetMediaFile.extension.lowercase()
                    if (ext in setOf("mp4", "mkv", "m4v", "m4a")) {
                        val tempOut = File(
                            targetMediaFile.parentFile ?: context.cacheDir,
                            ".tmp_embed_${System.currentTimeMillis()}.$ext"
                        )
                        val embedRes = FfmpegKitEngine.embedThumbnailIntoMediaFile(
                            taskId = "embed_${track.id.take(12)}",
                            inputFile = targetMediaFile,
                            thumbnailFile = posterFile,
                            outputFile = tempOut
                        )
                        if (embedRes.isSuccess && tempOut.exists() && tempOut.length() > 1024L) {
                            runCatching {
                                tempOut.copyTo(targetMediaFile, overwrite = true)
                                tempOut.delete()
                            }
                        } else {
                            runCatching { tempOut.delete() }
                        }
                    }
                }
            }

            savedEntity
        }
    }

    private fun resolveWritableFile(uriString: String): File? {
        return runCatching {
            when {
                uriString.startsWith("file://") -> Uri.parse(uriString).path?.let { File(it) }
                uriString.startsWith("/") -> File(uriString)
                else -> null
            }?.takeIf { it.exists() && it.isFile }
        }.getOrNull()
    }

    private fun fetchWikipediaWithFallback(cleanedQuery: String): WikipediaSummaryResult? {
        fetchWikipediaExact(cleanedQuery)?.let { return it }
        // Retry with shorter leading phrase for long movie/episode titles (e.g. "Doraemon New Nobita Great Demon")
        val words = cleanedQuery.split(' ').filter { it.isNotBlank() }
        if (words.size > 3) {
            fetchWikipediaExact(words.take(3).joinToString(" "))?.let { return it }
        }
        if (words.size > 1) {
            fetchWikipediaExact(words.first())?.let { return it }
        }
        return null
    }

    private fun fetchWikipediaExact(query: String): WikipediaSummaryResult? {
        val encodedSearch = URLEncoder.encode(query, "UTF-8")
        val searchReq = Request.Builder()
            .url("$WIKI_SEARCH_BASE$encodedSearch")
            .header("User-Agent", WIKIPEDIA_USER_AGENT)
            .header("Accept", "application/json")
            .build()

        val resolvedTitle = runCatching {
            httpClient.newCall(searchReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                WikipediaJsonParser.parseTopSearchTitle(body)
            }
        }.getOrNull() ?: return null

        val encodedTitle = URLEncoder.encode(resolvedTitle.replace(' ', '_'), "UTF-8")
            .replace("+", "%20")
        val summaryReq = Request.Builder()
            .url("$WIKI_SUMMARY_BASE$encodedTitle")
            .header("User-Agent", WIKIPEDIA_USER_AGENT)
            .header("Accept", "application/json")
            .build()

        return runCatching {
            httpClient.newCall(summaryReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                WikipediaJsonParser.parsePageSummary(body)
            }
        }.getOrNull()
    }

    private fun downloadPosterToDisk(cacheKey: String, imageUrl: String): String? {
        return runCatching {
            val safeHash = cacheKey.hashCode().toUInt().toString(16)
            val dest = File(postersDir, "poster_$safeHash.jpg")
            val req = Request.Builder()
                .url(imageUrl)
                .header("User-Agent", WIKIPEDIA_USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                if (bytes.size < 256) return null
                dest.writeBytes(bytes)
                dest.absolutePath
            }
        }.getOrNull()
    }
}
