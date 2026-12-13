package com.tanmaydatta.onecraft

import com.tanmaydatta.onecraft.docs.BatesStampConfig
import com.tanmaydatta.onecraft.docs.DiffLineKind
import com.tanmaydatta.onecraft.docs.OfflineQrMatrixEncoder
import com.tanmaydatta.onecraft.docs.StirlingPdfEngine
import com.tanmaydatta.onecraft.ui.screens.BrowserUrlHelper
import com.tanmaydatta.onecraft.ui.sheets.BrowserDownloadFlagBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StirlingAndBrowserDownloaderTest {

    @Test
    fun browserDownloadFlagBuilder_buildsQualityOptionsWithThumbnailAndChannelMetadata() {
        val options = BrowserDownloadFlagBuilder.buildQualityOptions(inspected = null)
        assertEquals(4, options.size)
        assertEquals(listOf("1080P", "720P", "480P", "M4A Audio"), options.map { it.badgeLabel })

        val videoOptions = options.filterNot { it.isAudioOnly }
        assertEquals(3, videoOptions.size)
        videoOptions.forEach { opt ->
            assertTrue("Expected mp4 merge flag in ${opt.ytDlpFlags}", opt.ytDlpFlags.contains("--merge-output-format mp4"))
            assertTrue(opt.ytDlpFlags.contains("--embed-thumbnail"))
            assertTrue(opt.ytDlpFlags.contains("--convert-thumbnails jpg"))
            assertTrue(opt.ytDlpFlags.contains("--embed-metadata"))
            assertTrue(opt.ytDlpFlags.contains("--parse-metadata \"channel:%(meta_artist)s\""))
        }

        val audioOpt = options.first { it.isAudioOnly }
        assertTrue(audioOpt.ytDlpFlags.contains("--extract-audio"))
        assertTrue(audioOpt.ytDlpFlags.contains("--audio-format m4a"))
        assertTrue(audioOpt.ytDlpFlags.contains("--embed-thumbnail"))
        assertTrue(audioOpt.ytDlpFlags.contains("--parse-metadata \"channel:%(meta_artist)s\""))
    }

    @Test
    fun browserUrlHelper_normalizesAddressesAndDetectsMediaStreams() {
        assertEquals("https://m.youtube.com", BrowserUrlHelper.normalizeAddressInput(""))
        assertEquals("https://example.com/watch", BrowserUrlHelper.normalizeAddressInput("example.com/watch"))
        assertEquals("https://vimeo.com/123456", BrowserUrlHelper.normalizeAddressInput("https://vimeo.com/123456"))
        assertTrue(
            BrowserUrlHelper.normalizeAddressInput("lofi hip hop")
                .startsWith("https://www.google.com/search?q=")
        )
        assertTrue(
            BrowserUrlHelper.normalizeAddressInput("lofi hip hop", "DuckDuckGo")
                .startsWith("https://duckduckgo.com/?q=")
        )
        assertTrue(
            BrowserUrlHelper.normalizeAddressInput("lofi hip hop", "Brave")
                .startsWith("https://search.brave.com/search?q=")
        )

        assertTrue(BrowserUrlHelper.isDetectableMediaUrl("https://cdn.example.com/video/clip.mp4?token=abc"))
        assertTrue(BrowserUrlHelper.isDetectableMediaUrl("https://stream.example.com/live/master.m3u8"))
        assertTrue(BrowserUrlHelper.isDetectableMediaUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(BrowserUrlHelper.isDetectableMediaUrl("https://www.instagram.com/reel/Cx12345/"))
        assertFalse(BrowserUrlHelper.isDetectableMediaUrl("https://example.com/about"))
    }

    @Test
    fun offlineQrMatrixEncoder_generatesValidQrWithThreeFinderPatterns() {
        val matrix = OfflineQrMatrixEncoder.encode("https://onecraft.local/doc/42")
        assertTrue("Expected standard QR size 25, 29, or 33", matrix.size in setOf(25, 29, 33))
        assertEquals(matrix.size * matrix.size, matrix.modules.size)

        fun assertFinderCorner(originX: Int, originY: Int) {
            // Outer 7x7 dark border + center 3x3 dark square
            for (d in 0 until 7) {
                assertTrue(matrix.get(originX + d, originY))
                assertTrue(matrix.get(originX + d, originY + 6))
                assertTrue(matrix.get(originX, originY + d))
                assertTrue(matrix.get(originX + 6, originY + d))
            }
            for (dy in 2..4) {
                for (dx in 2..4) {
                    assertTrue(matrix.get(originX + dx, originY + dy))
                }
            }
        }

        assertFinderCorner(0, 0)
        assertFinderCorner(matrix.size - 7, 0)
        assertFinderCorner(0, matrix.size - 7)

        // Long strings safely truncate without throwing
        val longMatrix = OfflineQrMatrixEncoder.encode("A".repeat(200))
        assertEquals(33, longMatrix.size)
    }

    @Test
    fun stirlingPdfEngine_formatsBatesNumbersWithPrefixPaddingAndSuffix() {
        val cfg = BatesStampConfig(
            prefix = "EXH-",
            suffix = "-CONF",
            startNumber = 100,
            zeroPadDigits = 6
        )
        assertEquals("EXH-000100-CONF", StirlingPdfEngine.formatBatesNumber(cfg, pageIndex = 0))
        assertEquals("EXH-000105-CONF", StirlingPdfEngine.formatBatesNumber(cfg, pageIndex = 5))
    }

    @Test
    fun stirlingPdfEngine_interleavesOddEvenPagesForStandardAndReversedDuplexScans() {
        val forward = StirlingPdfEngine.buildOddEvenInterleaveOrder(oddCount = 3, evenCount = 3, reverseEven = false)
        assertEquals(
            listOf(true to 0, false to 0, true to 1, false to 1, true to 2, false to 2),
            forward
        )

        val reversed = StirlingPdfEngine.buildOddEvenInterleaveOrder(oddCount = 3, evenCount = 2, reverseEven = true)
        assertEquals(
            listOf(true to 0, false to 1, true to 1, false to 0, true to 2),
            reversed
        )
    }

    @Test
    fun stirlingPdfEngine_computesAccurateLcsTextDiff() {
        val before = listOf("Header", "Clause 1: Original", "Clause 2: Keep", "Footer")
        val after = listOf("Header", "Clause 1: Amended", "Clause 2: Keep", "Clause 3: New", "Footer")
        val diff = StirlingPdfEngine.computeLineDiff(before, after)

        assertTrue(diff.any { it.kind == DiffLineKind.REMOVED && it.text == "Clause 1: Original" })
        assertTrue(diff.any { it.kind == DiffLineKind.ADDED && it.text == "Clause 1: Amended" })
        assertTrue(diff.any { it.kind == DiffLineKind.ADDED && it.text == "Clause 3: New" })
        assertEquals(3, diff.count { it.kind == DiffLineKind.UNCHANGED })
    }
}
