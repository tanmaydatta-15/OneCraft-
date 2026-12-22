package com.tanmaydatta.onecraft.data.lyrics

import android.content.Context
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.data.model.Song
import com.tanmaydatta.onecraft.data.settings.LyricsSource
import com.tanmaydatta.onecraft.metadata.AudioMetadataEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.withContext

const val VOICE_SECOND = 2
const val VOICE_TOGETHER = 3

@Immutable
data class LyricWord(
    val text: String,
    val startMs: Long,
    val endMs: Long,
)

@Immutable
data class LyricLine(
    val text: String,
    val startMs: Long,
    val endMs: Long = startMs + 3000L,
    val words: List<LyricWord> = emptyList(),
    val voice: Int = 1,
    val translation: String? = null,
    val background: String? = null,
) {
    val wordSynced: Boolean get() = words.isNotEmpty()
    fun sungUntilMs(): Long = words.lastOrNull()?.endMs ?: endMs
    fun sungUntilMs(positionMs: Long): Long =
        if (words.isEmpty()) positionMs.coerceIn(startMs, endMs)
        else words.lastOrNull { it.startMs <= positionMs }?.endMs ?: startMs
}

@Immutable
data class LyricGap(
    val afterIndex: Int,
    val startMs: Long,
    val endMs: Long,
)

sealed interface Lyrics {
    val source: String

    @Immutable
    data class Plain(
        val text: String,
        override val source: String = "",
    ) : Lyrics

    @Immutable
    data class Synced(
        val lines: List<LyricLine>,
        override val source: String = "",
        val autoOffsetMs: Long = 0L,
    ) : Lyrics {
        val wordSynced: Boolean get() = lines.any { it.wordSynced }
    }
}

fun String.readsRightToLeft(): Boolean =
    any { it in '\u0590'..'\u08FF' }

fun readsRightToLeft(line: LyricLine): Boolean = line.text.readsRightToLeft()

fun List<LyricLine>.instrumentalGaps(minGapMs: Long = 8000L): List<LyricGap> {
    if (size < 2) return emptyList()
    val out = mutableListOf<LyricGap>()
    for (i in 0 until lastIndex) {
        val start = this[i].endMs
        val end = this[i + 1].startMs
        if (end - start >= minGapMs) {
            out += LyricGap(afterIndex = i, startMs = start, endMs = end)
        }
    }
    return out
}

fun sungUntilMs(line: LyricLine, positionMs: Long): Long = line.sungUntilMs(positionMs)

fun lyricsOffset(videoId: String): Long =
    com.tanmaydatta.onecraft.data.settings.AppSettings.lyrics.value.offsets[videoId] ?: 0L

fun lyricsOffset(savedOffset: Long?, @Suppress("UNUSED_PARAMETER") lyrics: Lyrics?): Long =
    savedOffset ?: 0L

object JapaneseReadings {
    fun wanted(@Suppress("UNUSED_PARAMETER") texts: List<String>): Boolean = false
    suspend fun lines(@Suppress("UNUSED_PARAMETER") texts: List<String>): List<String?>? = null
}

object SongParts {
    fun marks(@Suppress("UNUSED_PARAMETER") lyrics: Lyrics.Synced): List<Long> = emptyList()
    fun choruses(@Suppress("UNUSED_PARAMETER") lyrics: Lyrics.Synced): List<Long> = emptyList()
    fun nextChorus(choruses: List<Long>, positionMs: Long): Long? = choruses.firstOrNull { it > positionMs }
    fun chorusMs(@Suppress("UNUSED_PARAMETER") videoId: String, @Suppress("UNUSED_PARAMETER") lines: List<LyricLine>): Long? = null
    fun sectionAt(@Suppress("UNUSED_PARAMETER") ms: Long): String? = null
    fun parts(@Suppress("UNUSED_PARAMETER") videoId: String): List<Long> = emptyList()
}

object LyricsRepository {
    /**
     * Reads embedded USLT / SYLT / MP4 ©lyr tags first via OneCraft's AudioMetadataEngine
     * off the main thread before falling back to remote sources.
     */
    suspend fun loadEmbeddedFirst(
        context: Context,
        song: Song,
        durationMs: Long = 0L,
    ): Lyrics? = withContext(Dispatchers.IO) {
        try {
            val uri = song.videoId.takeIf { it.startsWith("content://") || it.startsWith("file://") } ?: return@withContext null
            val track = MediaTrack(
                id = song.videoId,
                title = song.title,
                artist = song.artist,
                album = song.albumName.orEmpty(),
                durationMs = durationMs,
                uriString = uri,
                mediaType = MediaType.AUDIO,
            )
            val inspected = AudioMetadataEngine.inspectTrack(context, track)
            val raw = inspected.tags.embeddedLyrics.trim()
            if (raw.isBlank()) return@withContext null
            val parsed = AudioMetadataEngine.parseLyricsText(raw, durationMs)
            if (parsed.isEmpty()) return@withContext null
            val lines = parsed.mapIndexed { idx, line ->
                val end = parsed.getOrNull(idx + 1)?.timeMs ?: (line.timeMs + 3500L)
                LyricLine(text = line.text, startMs = line.timeMs, endMs = end.coerceAtLeast(line.timeMs + 400L))
            }
            if (raw.contains(Regex("""\[\d{1,2}:\d{2}"""))) {
                Lyrics.Synced(lines = lines, source = "Embedded")
            } else {
                Lyrics.Plain(text = lines.joinToString("\n") { it.text }, source = "Embedded")
            }
        } catch (_: Throwable) {
            null
        }
    }

    internal var everySourceProvider: ((String, String, String, Long) -> Flow<Pair<LyricsSource, Result<Lyrics?>>>)? = null

    fun everySource(
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
    ): Flow<Pair<LyricsSource, Result<Lyrics?>>> =
        everySourceProvider?.invoke(videoId, title, artist, durationMs) ?: emptyFlow()

    fun problemWith(
        @Suppress("UNUSED_PARAMETER") lyrics: Lyrics,
        @Suppress("UNUSED_PARAMETER") durationMs: Long,
    ): String? = null

    suspend fun getOrNull(
        @Suppress("UNUSED_PARAMETER") song: Song,
        @Suppress("UNUSED_PARAMETER") source: String? = null,
    ): Lyrics? = null
}

object LyricsTranslator {
    @Immutable
    data class Language(val code: String, val name: String)

    val LANGUAGES: List<Language> = listOf(
        Language("en", "English"),
        Language("hi", "Hindi"),
        Language("es", "Spanish"),
        Language("fr", "French"),
        Language("de", "German"),
        Language("ja", "Japanese"),
        Language("ko", "Korean"),
        Language("pt", "Portuguese"),
        Language("zh-CN", "Chinese"),
    )

    fun languageName(code: String): String? = LANGUAGES.firstOrNull { it.code == code }?.name

    suspend fun translate(
        lines: List<String>,
        @Suppress("UNUSED_PARAMETER") targetLang: String,
    ): Result<List<String>> = Result.success(lines)
}

object Romanizer {
    val available: Boolean = true
    fun lines(texts: List<String>): List<String?> = texts.map { line ->
        if (com.tanmaydatta.onecraft.metadata.LyricsTransliterator.hasNonLatinScript(line)) {
            com.tanmaydatta.onecraft.metadata.LyricsTransliterator.romanize(line)
        } else null
    }
    fun romanize(text: String): String =
        com.tanmaydatta.onecraft.metadata.LyricsTransliterator.romanize(text)
    fun needsRomanization(text: String): Boolean =
        com.tanmaydatta.onecraft.metadata.LyricsTransliterator.hasNonLatinScript(text)
}
