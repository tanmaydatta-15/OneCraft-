package com.tanmaydatta.onecraft

import com.tanmaydatta.onecraft.data.model.LyricLine
import com.tanmaydatta.onecraft.metadata.AudioMetadataEngine
import com.tanmaydatta.onecraft.updater.AppUpdateManager
import com.tanmaydatta.onecraft.updater.DeltaPatchInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class OneCraftFinalizationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun sanitizeFileNameSegment_stripsForbiddenCharsAndCollapsesSpaces() {
        assertEquals(
            "AC DC Back In Black live",
            AudioMetadataEngine.sanitizeFileNameSegment("""AC/DC: Back*In? "Black" <live> | ...""")
        )
        assertEquals("Clean Title", AudioMetadataEngine.sanitizeFileNameSegment("  Clean   Title.. "))
    }

    @Test
    fun buildTargetFileName_formatsArtistDashTitleAndFallback() {
        assertEquals(
            "Daft Punk - Instant Crush.mp3",
            AudioMetadataEngine.buildTargetFileName("Daft Punk", "Instant Crush", ".MP3")
        )
        assertEquals(
            "Solo Track.flac",
            AudioMetadataEngine.buildTargetFileName("", "Solo Track", "flac")
        )
        assertEquals(
            "Artist - Track.m4a",
            AudioMetadataEngine.buildTargetFileName("Artist", "", "m4a")
        )
    }

    @Test
    fun resolveNonCollidingFile_appendsNumericSuffixOnCollision() {
        val dir = tempFolder.newFolder("music")
        val existing0 = File(dir, "Artist - Song.mp3").apply { writeText("a") }
        val existing1 = File(dir, "Artist - Song (1).mp3").apply { writeText("b") }

        val candidate = AudioMetadataEngine.resolveNonCollidingFile(
            directory = dir,
            desiredBaseName = "Artist - Song",
            extension = "mp3"
        )
        assertEquals("Artist - Song (2).mp3", candidate.name)

        // When target equals currentFile itself, it should keep the same path without suffix
        val sameFile = AudioMetadataEngine.resolveNonCollidingFile(
            directory = dir,
            desiredBaseName = "Artist - Song",
            extension = "mp3",
            currentFile = existing0
        )
        assertEquals(existing0.absolutePath, sameFile.absolutePath)

        val sameSuffix = AudioMetadataEngine.resolveNonCollidingFile(
            directory = dir,
            desiredBaseName = "Artist - Song (1)",
            extension = "mp3",
            currentFile = existing1
        )
        assertEquals(existing1.absolutePath, sameSuffix.absolutePath)
    }

    @Test
    fun parseLyricsText_handlesMultiTimestampMetaTagsAndOffset() {
        val raw = """
            [ti:Starlight]
            [ar:OneCraft]
            [al:Test Album]
            [offset:500]
            [00:10.50][00:45.125]Chorus line
            [00:05.2]Opening verse
            [01:00]Closing line
        """.trimIndent()

        val parsed = AudioMetadataEngine.parseLyricsText(raw, durationMs = 120_000L)
        assertEquals(4, parsed.size)
        assertEquals(LyricLine(5_700L, "Opening verse"), parsed[0])
        assertEquals(LyricLine(11_000L, "Chorus line"), parsed[1])
        assertEquals(LyricLine(45_625L, "Chorus line"), parsed[2])
        assertEquals(LyricLine(60_500L, "Closing line"), parsed[3])
    }

    @Test
    fun findActiveLyricIndex_returnsExpectedIndexForPosition() {
        val lines = listOf(
            LyricLine(1_000L, "Line 1"),
            LyricLine(5_000L, "Line 2"),
            LyricLine(10_000L, "Line 3")
        )
        assertEquals(-1, AudioMetadataEngine.findActiveLyricIndex(emptyList(), 2_000L))
        assertEquals(-1, AudioMetadataEngine.findActiveLyricIndex(lines, 500L))
        assertEquals(0, AudioMetadataEngine.findActiveLyricIndex(lines, 1_000L))
        assertEquals(0, AudioMetadataEngine.findActiveLyricIndex(lines, 4_999L))
        assertEquals(1, AudioMetadataEngine.findActiveLyricIndex(lines, 5_000L))
        assertEquals(2, AudioMetadataEngine.findActiveLyricIndex(lines, 99_000L))
    }

    @Test
    fun selectMatchingPatch_validatesVersionHashAbiAndSizeGuard() {
        val patch = DeltaPatchInfo(
            fromVersionCode = 22L,
            fromBaseSha256 = "abcdef123456",
            patchUrl = "https://example.com/22-to-23.patch",
            patchSize = 4_000_000L,
            patchSha256 = "deadbeef"
        )

        // Exact match under 70% threshold
        val (selected, reason) = AppUpdateManager.selectMatchingPatch(
            patches = listOf(patch),
            installedVersionCode = 22L,
            installedBaseSha256 = "ABCDEF123456",
            fullApkSizeBytes = 20_000_000L,
            supportedAbis = listOf("arm64-v8a")
        )
        assertNotNull(selected)
        assertNull(reason)
        assertEquals(patch.patchUrl, selected?.patchUrl)

        // Mismatched SHA-256 falls back cleanly
        val (wrongHash, wrongHashReason) = AppUpdateManager.selectMatchingPatch(
            patches = listOf(patch),
            installedVersionCode = 22L,
            installedBaseSha256 = "999999999999",
            fullApkSizeBytes = 20_000_000L,
            supportedAbis = listOf("arm64-v8a")
        )
        assertNull(wrongHash)
        assertNotNull(wrongHashReason)

        // Patch >= 70% of full APK size rejected
        val bigPatch = patch.copy(patchSize = 14_000_000L)
        val (tooBig, tooBigReason) = AppUpdateManager.selectMatchingPatch(
            patches = listOf(bigPatch),
            installedVersionCode = 22L,
            installedBaseSha256 = "abcdef123456",
            fullApkSizeBytes = 20_000_000L,
            supportedAbis = listOf("arm64-v8a")
        )
        assertNull(tooBig)
        assertTrue(tooBigReason.orEmpty().contains("70%"))

        // Unsupported ABI rejected
        val (badAbi, badAbiReason) = AppUpdateManager.selectMatchingPatch(
            patches = listOf(patch),
            installedVersionCode = 22L,
            installedBaseSha256 = "abcdef123456",
            fullApkSizeBytes = 20_000_000L,
            supportedAbis = listOf("x86_64")
        )
        assertNull(badAbi)
        assertTrue(badAbiReason.orEmpty().contains("ABI"))

        assertFalse(
            AppUpdateManager.shouldUseDeltaPatch(
                baseVersionCode = 22L,
                installedVersionCode = 22L,
                patchUrl = "https://example.com/p.patch",
                supportedAbis = listOf("arm64-v8a"),
                patchSizeBytes = 15_000_000L,
                fullApkSizeBytes = 20_000_000L
            )
        )
    }

    @Test
    fun cleanSearchTerms_stripsMovieNoiseExtensionsAndSelectsPrimaryArtist() {
        val sample = """Sargam Jassu , Nakash Aziz - Chaap Tilak (From "Dark 7 White")"""
        val cleaned = com.tanmaydatta.onecraft.metadata.AutoTagEngine.cleanSearchTerms(sample, "")
        assertEquals("Chaap Tilak", cleaned.cleanTitle)
        assertEquals("Sargam Jassu, Nakash Aziz", cleaned.cleanArtist)
        assertEquals("Sargam Jassu", cleaned.primaryArtist)
        assertEquals("Chaap Tilak Sargam Jassu", cleaned.query)

        val noisy = """SpotiDown.App - Arijit Singh , Shreya Ghoshal - Tum Hi Ho [Official Video] (Remix).m4a"""
        val cleanedNoisy = com.tanmaydatta.onecraft.metadata.AutoTagEngine.cleanSearchTerms(noisy, "<unknown>")
        assertEquals("Arijit Singh, Shreya Ghoshal", cleanedNoisy.cleanArtist)
        assertEquals("Tum Hi Ho", cleanedNoisy.cleanTitle)
        assertEquals("Arijit Singh", cleanedNoisy.primaryArtist)
        assertEquals("Tum Hi Ho Arijit Singh", cleanedNoisy.query)
    }

    @Test
    fun selectBestCandidate_prefersClosestDurationSyncedThenPlain() {
        val farSynced = com.tanmaydatta.onecraft.metadata.LyricsRepository.LrcLibCandidate(
            durationSec = 250.0,
            result = com.tanmaydatta.onecraft.metadata.LyricsFetchResult(
                provider = com.tanmaydatta.onecraft.metadata.LyricsProvider.LRCLIB,
                isSynced = true,
                lines = listOf(LyricLine(1_000L, "Far")),
                plainText = "Far"
            )
        )
        val closeSynced = com.tanmaydatta.onecraft.metadata.LyricsRepository.LrcLibCandidate(
            durationSec = 182.0,
            result = com.tanmaydatta.onecraft.metadata.LyricsFetchResult(
                provider = com.tanmaydatta.onecraft.metadata.LyricsProvider.LRCLIB,
                isSynced = true,
                lines = listOf(LyricLine(1_000L, "Close")),
                plainText = "Close"
            )
        )
        val exactPlain = com.tanmaydatta.onecraft.metadata.LyricsRepository.LrcLibCandidate(
            durationSec = 180.0,
            result = com.tanmaydatta.onecraft.metadata.LyricsFetchResult(
                provider = com.tanmaydatta.onecraft.metadata.LyricsProvider.LRCLIB,
                isSynced = false,
                lines = listOf(LyricLine(0L, "Plain")),
                plainText = "Plain"
            )
        )
        val chosen = com.tanmaydatta.onecraft.metadata.LyricsRepository.selectBestCandidate(
            listOf(farSynced, exactPlain, closeSynced),
            durationMs = 180_000L
        )
        assertEquals("Close", chosen?.plainText)
        assertTrue(chosen?.isSynced == true)

        val plainOnly = com.tanmaydatta.onecraft.metadata.LyricsRepository.selectBestCandidate(
            listOf(exactPlain),
            durationMs = 180_000L
        )
        assertEquals("Plain", plainOnly?.plainText)
        assertFalse(plainOnly?.isSynced == true)
    }

    @Test
    fun parseLyricsText_parsesLrcLibCentisecondsAndMilliseconds() {
        val lrc = """
            [00:12.34]First synced line
            [01:05.678]Second synced line
        """.trimIndent()
        val lines = AudioMetadataEngine.parseLyricsText(lrc, durationMs = 200_000L)
        assertEquals(2, lines.size)
        assertEquals(LyricLine(12_340L, "First synced line"), lines[0])
        assertEquals(LyricLine(65_678L, "Second synced line"), lines[1])
    }
}
